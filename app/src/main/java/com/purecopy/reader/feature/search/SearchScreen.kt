package com.purecopy.reader.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.purecopy.reader.core.text.ChineseConverter
import com.purecopy.reader.core.ui.components.ContentTypeSegmentedBar
import com.purecopy.reader.core.ui.components.CoverGrid
import com.purecopy.reader.core.ui.components.EmptyStateView
import com.purecopy.reader.core.ui.components.ErrorRetryView
import com.purecopy.reader.core.ui.components.LoadingCovers
import com.purecopy.reader.core.ui.components.LoadingMoreRow
import com.purecopy.reader.core.ui.components.WorkGridCard
import com.purecopy.reader.domain.model.ContentType
import com.purecopy.reader.domain.model.PagedResult
import com.purecopy.reader.domain.model.WorkSummary
import com.purecopy.reader.domain.source.ContentSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val contentType: ContentType = ContentType.MANGA,
    val query: String = "",
    val hasSearched: Boolean = false,
    val items: List<WorkSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val source: ContentSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    fun initType(type: ContentType) {
        if (!_uiState.value.hasSearched && _uiState.value.query.isEmpty()) {
            _uiState.update { it.copy(contentType = type) }
        }
    }

    fun updateQuery(q: String) {
        _uiState.update { it.copy(query = q) }
    }

    fun selectType(type: ContentType) {
        if (_uiState.value.contentType == type) return
        _uiState.update { it.copy(contentType = type) }
        if (_uiState.value.query.isNotBlank()) submitSearch()
    }

    /** 實際送出的關鍵字。書名在畫面上已轉成繁體，來源可能只認得簡體。 */
    private var keyword = ""

    fun submitSearch() {
        val q = _uiState.value.query.trim()
        if (q.isEmpty()) return
        keyword = q
        load(reset = true)
    }

    private suspend fun find(type: ContentType, offset: Int): PagedResult<WorkSummary> {
        val found = source.search(type, keyword, offset = offset, limit = 20)
        if (offset > 0 || found.items.isNotEmpty()) return found
        val simplified = ChineseConverter.toSimplified(keyword)
        if (simplified == keyword) return found
        val retry = source.search(type, simplified, offset = 0, limit = 20)
        if (retry.items.isNotEmpty()) keyword = simplified
        return retry
    }

    fun loadMore() {
        val s = _uiState.value
        if (s.isLoading || s.isLoadingMore || !s.hasMore) return
        load(reset = false)
    }

    private fun load(reset: Boolean) {
        val s = _uiState.value
        val offset = if (reset) 0 else s.items.size
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    hasSearched = true,
                    isLoading = reset,
                    isLoadingMore = !reset,
                    error = null,
                )
            }
            runCatching {
                find(s.contentType, offset)
            }.onSuccess { paged ->
                _uiState.update { cur ->
                    val merged = if (reset) paged.items else (cur.items + paged.items).distinctBy { it.pathWord }
                    cur.copy(
                        items = merged,
                        hasMore = paged.hasMore,
                        isLoading = false,
                        isLoadingMore = false,
                        error = null,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = err.localizedMessage ?: "搜尋失敗",
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    initialType: ContentType,
    onBack: () -> Unit,
    onOpenDetail: (ContentType, String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val keyboard = LocalSoftwareKeyboardController.current
    val gridState = rememberLazyGridState()
    val focus = remember { FocusRequester() }

    LaunchedEffect(initialType) {
        viewModel.initType(initialType)
    }

    // 進來就是要找書，直接把鍵盤叫出來；從作品頁返回時不打擾
    LaunchedEffect(Unit) {
        if (!viewModel.uiState.value.hasSearched) focus.requestFocus()
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 6
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                title = {
                    ContentTypeSegmentedBar(
                        selected = state.contentType,
                        onSelect = viewModel::selectType,
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = state.query,
                    onValueChange = viewModel::updateQuery,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focus),
                    singleLine = true,
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = {
                        Text(if (state.contentType == ContentType.MANGA) "漫畫名稱或作者" else "小說名稱")
                    },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateQuery("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "清空")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        keyboard?.hide()
                        viewModel.submitSearch()
                    }),
                )
                TextButton(
                    onClick = {
                        keyboard?.hide()
                        viewModel.submitSearch()
                    },
                    enabled = state.query.isNotBlank(),
                ) {
                    Text("搜尋")
                }
            }

            when {
                !state.hasSearched -> EmptyStateView("想找哪一本", "上方可以切換漫畫和輕小說", icon = Icons.Rounded.Search)
                state.isLoading -> LoadingCovers()
                state.error != null && state.items.isEmpty() -> {
                    ErrorRetryView(message = state.error!!, onRetry = viewModel::submitSearch)
                }
                state.items.isEmpty() -> EmptyStateView("找不到「${state.query.trim()}」", "換個關鍵字試試，或只打書名的前幾個字", icon = Icons.Rounded.Search)
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = CoverGrid.MinCell),
                        state = gridState,
                        contentPadding = CoverGrid.Padding,
                        horizontalArrangement = Arrangement.spacedBy(CoverGrid.Spacing),
                        verticalArrangement = Arrangement.spacedBy(CoverGrid.Spacing),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(state.items, key = { "${it.contentType}_${it.pathWord}" }) { work ->
                            WorkGridCard(
                                work = work,
                                onClick = { onOpenDetail(work.contentType, work.pathWord) },
                            )
                        }
                        if (state.isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                LoadingMoreRow()
                            }
                        }
                    }
                }
            }
        }
    }
}
