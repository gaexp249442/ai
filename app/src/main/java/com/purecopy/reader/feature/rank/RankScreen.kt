package com.purecopy.reader.feature.rank

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.purecopy.reader.core.ui.components.ContentTypeSegmentedBar
import com.purecopy.reader.core.ui.components.CoverGrid
import com.purecopy.reader.core.ui.components.CoverImage
import com.purecopy.reader.core.ui.components.EmptyStateView
import com.purecopy.reader.core.ui.components.ErrorRetryView
import com.purecopy.reader.core.ui.components.LoadingBox
import com.purecopy.reader.core.ui.components.LoadingMoreRow
import com.purecopy.reader.domain.model.AudienceType
import com.purecopy.reader.domain.model.ContentType
import com.purecopy.reader.domain.model.RankDateType
import com.purecopy.reader.domain.model.WorkSummary
import com.purecopy.reader.domain.source.ContentSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RankUiState(
    val contentType: ContentType = ContentType.MANGA,
    val dateType: RankDateType = RankDateType.DAY,
    val audienceType: AudienceType = AudienceType.MALE,
    val items: List<WorkSummary> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class RankViewModel @Inject constructor(
    private val source: ContentSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RankUiState())
    val uiState: StateFlow<RankUiState> = _uiState.asStateFlow()

    init {
        load(reset = true)
    }

    fun selectType(type: ContentType) {
        if (_uiState.value.contentType == type) return
        _uiState.update { it.copy(contentType = type) }
        load(reset = true)
    }

    fun selectDate(dateType: RankDateType) {
        if (_uiState.value.dateType == dateType) return
        _uiState.update { it.copy(dateType = dateType) }
        load(reset = true)
    }

    fun selectAudience(audience: AudienceType) {
        if (_uiState.value.audienceType == audience) return
        _uiState.update { it.copy(audienceType = audience) }
        load(reset = true)
    }

    fun loadMore() {
        val s = _uiState.value
        if (s.isLoading || s.isLoadingMore || !s.hasMore) return
        load(reset = false)
    }

    fun retry() = load(reset = _uiState.value.items.isEmpty())

    private fun load(reset: Boolean) {
        val s = _uiState.value
        val offset = if (reset) 0 else s.items.size
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = reset, isLoadingMore = !reset, error = null) }
            runCatching {
                source.getRanks(
                    type = s.contentType,
                    dateType = s.dateType,
                    audienceType = s.audienceType,
                    offset = offset,
                    limit = 21,
                )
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
                        error = err.localizedMessage ?: "排行載入失敗",
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankScreen(
    onOpenDetail: (ContentType, String) -> Unit,
    viewModel: RankViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 6
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    Scaffold(
        topBar = {
            TopAppBar(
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
                .padding(innerPadding),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(RankDateType.entries) { dt ->
                    FilterChip(
                        selected = state.dateType == dt,
                        onClick = { viewModel.selectDate(dt) },
                        label = { Text(dt.label) },
                    )
                }
                if (state.contentType == ContentType.MANGA) {
                    items(AudienceType.entries) { aud ->
                        FilterChip(
                            selected = state.audienceType == aud,
                            onClick = { viewModel.selectAudience(aud) },
                            label = { Text(aud.label) },
                        )
                    }
                }
            }

            when {
                state.isLoading -> LoadingBox()
                state.error != null && state.items.isEmpty() -> {
                    ErrorRetryView(message = state.error!!, onRetry = viewModel::retry)
                }
                state.items.isEmpty() -> EmptyStateView("這個榜還沒有資料", "換一個榜看看")
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(state.items, key = { _, w -> "${w.contentType}_${w.pathWord}" }) { idx, work ->
                            RankRow(
                                rank = idx + 1,
                                work = work,
                                onClick = { onOpenDetail(work.contentType, work.pathWord) },
                            )
                        }
                        if (state.isLoadingMore) {
                            item { LoadingMoreRow() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankRow(rank: Int, work: WorkSummary, onClick: () -> Unit) {
    val top = rank <= 3
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(end = 16.dp, top = 6.dp, bottom = 6.dp),
    ) {
        Text(
            text = "$rank",
            style = if (top) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
            color = if (top) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(56.dp),
        )
        CoverImage(
            url = work.cover,
            title = work.title,
            modifier = Modifier
                .width(if (top) 72.dp else 56.dp)
                .aspectRatio(CoverGrid.Ratio)
                .clip(RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = work.title,
                style = if (top) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (work.authors.isNotEmpty()) {
                Text(
                    text = work.authors.joinToString("、"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val latest = work.lastChapterName ?: work.statusDisplay
            if (latest.isNotBlank()) {
                Text(
                    text = latest,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
