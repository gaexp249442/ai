package com.purecopy.reader.feature.bookshelf

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.purecopy.reader.core.database.BookshelfEntity
import com.purecopy.reader.core.database.ReadingHistoryEntity
import com.purecopy.reader.core.datastore.AppPreferencesRepository
import com.purecopy.reader.core.text.shownIn
import com.purecopy.reader.core.ui.components.ContentTypeSegmentedBar
import com.purecopy.reader.core.ui.components.ContinueReadingCard
import com.purecopy.reader.core.ui.components.CoverGrid
import com.purecopy.reader.core.ui.components.EmptyStateView
import com.purecopy.reader.core.ui.components.LoadingCovers
import com.purecopy.reader.core.ui.components.WorkGridCard
import com.purecopy.reader.data.repository.LibraryRepository
import com.purecopy.reader.domain.model.ContentType
import com.purecopy.reader.domain.model.WorkSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookshelfUiState(
    val contentType: ContentType = ContentType.MANGA,
    val isCheckingUpdates: Boolean = false,
    val isSyncingRemote: Boolean = false,
    val message: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BookshelfViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val prefs: AppPreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookshelfUiState())
    val uiState: StateFlow<BookshelfUiState> = _uiState.asStateFlow()

    private val selectedType = MutableStateFlow(ContentType.MANGA)

    private val titleMode = prefs.settings.map { it.titleMode }.distinctUntilChanged()

    /** null 代表還在讀資料庫，避免一進來就閃過「書架是空的」。 */
    val items: StateFlow<List<BookshelfEntity>?> = selectedType
        .flatMapLatest { type -> libraryRepository.observeBookshelf(type) }
        .combine(titleMode) { list, mode -> list.map { it.shownIn(mode) } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 目前分頁最後讀到的那一本。 */
    val lastRead: StateFlow<ReadingHistoryEntity?> = selectedType
        .flatMapLatest { type -> libraryRepository.observeHistory(type) }
        .combine(titleMode) { list, mode -> list.maxByOrNull { it.readAt }?.shownIn(mode) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val isLoggedIn: StateFlow<Boolean> = prefs.settings
        .flatMapLatest { MutableStateFlow(it.isLoggedIn) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun selectType(type: ContentType) {
        selectedType.value = type
        _uiState.update { it.copy(contentType = type) }
    }

    fun checkUpdates() {
        if (_uiState.value.isCheckingUpdates) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdates = true, message = null) }
            val summary = libraryRepository.checkBookshelfUpdates(_uiState.value.contentType)
            _uiState.update {
                it.copy(
                    isCheckingUpdates = false,
                    message = "檢查了 ${summary.checkedCount} 部，${summary.updatedCount} 部有更新" +
                        if (summary.failedCount > 0) "（${summary.failedCount} 部檢查失敗）" else "",
                )
            }
        }
    }

    fun syncRemoteCollections() {
        if (_uiState.value.isSyncingRemote) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingRemote = true, message = null) }
            runCatching { libraryRepository.syncRemoteCollections() }
                .onSuccess { count ->
                    _uiState.update {
                        it.copy(
                            isSyncingRemote = false,
                            message = if (count > 0) "已從拷貝帳號匯入 $count 部收藏" else "雲端收藏都已經在書架上了",
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSyncingRemote = false,
                            message = err.localizedMessage ?: "同步雲端收藏失敗",
                        )
                    }
                }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookshelfScreen(
    onOpenDetail: (ContentType, String) -> Unit,
    onOpenReader: (ContentType, String, String, String, String) -> Unit,
    onFindBooks: () -> Unit,
    viewModel: BookshelfViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val loaded by viewModel.items.collectAsState()
    val lastRead by viewModel.lastRead.collectAsState()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    ContentTypeSegmentedBar(
                        selected = state.contentType,
                        onSelect = viewModel::selectType,
                    )
                },
                actions = {
                    if (isLoggedIn) {
                        IconButton(
                            onClick = viewModel::syncRemoteCollections,
                            enabled = !state.isSyncingRemote,
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = "匯入拷貝收藏")
                        }
                    }
                    IconButton(
                        onClick = viewModel::checkUpdates,
                        enabled = !state.isCheckingUpdates,
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "檢查更新")
                    }
                },
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isCheckingUpdates || state.isSyncingRemote,
            onRefresh = viewModel::checkUpdates,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val items = loaded
            val resume = lastRead?.takeIf { it.contentType == state.contentType.name && it.chapterId.isNotBlank() }
            if (items == null) {
                LoadingCovers()
                return@PullToRefreshBox
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = CoverGrid.MinCell),
                contentPadding = CoverGrid.Padding,
                horizontalArrangement = Arrangement.spacedBy(CoverGrid.Spacing),
                verticalArrangement = Arrangement.spacedBy(CoverGrid.Spacing),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (resume != null) {
                    item(key = "resume", span = { GridItemSpan(maxLineSpan) }) {
                        ContinueReadingCard(
                            title = resume.title,
                            chapterName = resume.chapterName,
                            cover = resume.cover,
                            onContinue = {
                                onOpenReader(state.contentType, resume.pathWord, resume.chapterId, resume.title, resume.cover)
                            },
                            onOpenDetail = { onOpenDetail(state.contentType, resume.pathWord) },
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                if (items.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        EmptyStateView(
                            title = if (state.contentType == ContentType.MANGA) "漫畫書架還是空的" else "小說書架還是空的",
                            subtitle = if (isLoggedIn) {
                                "點右上角的雲朵匯入拷貝收藏，或在作品頁加入書架"
                            } else {
                                "在作品頁按「加入書架」就會放到這裡，不用登入"
                            },
                            modifier = Modifier.height(if (resume != null) 300.dp else 460.dp),
                            action = { Button(onClick = onFindBooks) { Text("去首頁找書") } },
                        )
                    }
                } else {
                    items(items, key = { "${it.sourceId}_${it.contentType}_${it.pathWord}" }) { item ->
                        val type = runCatching { ContentType.valueOf(item.contentType) }.getOrDefault(ContentType.MANGA)
                        val progressCaption = when {
                            item.lastReadChapterName.isNotBlank() -> "讀到 ${item.lastReadChapterName}"
                            item.remoteLatestChapterName.isNotBlank() -> "最新 ${item.remoteLatestChapterName}"
                            else -> ""
                        }
                        WorkGridCard(
                            work = WorkSummary(
                                sourceId = item.sourceId,
                                contentType = type,
                                pathWord = item.pathWord,
                                uuid = item.uuid,
                                title = item.title,
                                cover = item.cover,
                                authors = item.authors.split(" / ").filter { it.isNotBlank() },
                                lastChapterName = progressCaption.ifBlank { null },
                            ),
                            showUpdateDot = item.hasUpdate,
                            onClick = { onOpenDetail(type, item.pathWord) },
                        )
                    }
                }
            }
        }
    }
}
