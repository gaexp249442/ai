package com.purecopy.reader.feature.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.purecopy.reader.core.database.DownloadTaskEntity
import com.purecopy.reader.core.datastore.AppPreferencesRepository
import com.purecopy.reader.core.text.shownIn
import com.purecopy.reader.core.ui.components.ConfirmDialog
import com.purecopy.reader.core.ui.components.EmptyStateView
import com.purecopy.reader.domain.model.ContentType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DownloadViewModel @Inject constructor(
    private val downloadManager: DownloadManager,
    prefs: AppPreferencesRepository,
) : ViewModel() {

    val tasks: StateFlow<List<DownloadTaskEntity>> = downloadManager.observeAll()
        .combine(prefs.settings.map { it.titleMode }.distinctUntilChanged()) { list, mode -> list.map { it.shownIn(mode) } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun retry(task: DownloadTaskEntity) {
        viewModelScope.launch { downloadManager.retryTask(task) }
    }

    fun delete(task: DownloadTaskEntity) {
        viewModelScope.launch { downloadManager.cancelAndDelete(task) }
    }

    fun clearAll() {
        viewModelScope.launch { downloadManager.clearAllDownloads() }
    }

    fun totalBytes(): Long = downloadManager.computeTotalStorageBytes()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadScreen(
    onBack: () -> Unit,
    onOpenReader: (ContentType, String, String, String, String) -> Unit,
    viewModel: DownloadViewModel = hiltViewModel(),
) {
    val tasks by viewModel.tasks.collectAsState()
    var storageBytes by remember(tasks.size, tasks.count { it.status == "COMPLETED" }) {
        mutableLongStateOf(viewModel.totalBytes())
    }

    var confirmClear by remember { mutableStateOf(false) }
    if (confirmClear) {
        ConfirmDialog(
            title = "刪除全部下載？",
            text = "${tasks.size} 個章節會從手機移除，書架和閱讀進度不受影響。",
            confirmLabel = "全部刪除",
            onConfirm = {
                viewModel.clearAll()
                storageBytes = 0L
            },
            onDismiss = { confirmClear = false },
        )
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
                    Column {
                        Text("下載")
                        Text(
                            text = "${tasks.count { it.status == "COMPLETED" }}/${tasks.size} 完成，用了 ${formatBytes(storageBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    if (tasks.isNotEmpty()) {
                        IconButton(
                            onClick = { confirmClear = true },
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "刪除全部下載")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (tasks.isEmpty()) {
            EmptyStateView(
                title = "還沒有下載",
                subtitle = "在作品頁按右上角的下載，選好章節，沒有網路也能看",
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                items(tasks, key = { it.taskId }) { task ->
                    val type = runCatching { ContentType.valueOf(task.contentType) }.getOrDefault(ContentType.MANGA)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.workTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${if (type == ContentType.MANGA) "漫畫" else "輕小說"}　${task.chapterName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (task.status == "COMPLETED") {
                                    IconButton(
                                        onClick = {
                                            onOpenReader(type, task.pathWord, task.chapterId, task.workTitle, task.cover)
                                        },
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "開始閱讀")
                                    }
                                } else if (task.status == "FAILED") {
                                    IconButton(onClick = { viewModel.retry(task) }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "重試")
                                    }
                                }
                                IconButton(onClick = { viewModel.delete(task) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "刪除")
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            val progress = if (task.totalCount > 0) {
                                (task.downloadedCount.toFloat() / task.totalCount).coerceIn(0f, 1f)
                            } else {
                                if (task.status == "COMPLETED") 1f else 0f
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = if (task.status == "COMPLETED") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = when (task.status) {
                                        "QUEUED" -> "排隊中"
                                        "DOWNLOADING" -> "下載中 ${task.downloadedCount}/${task.totalCount}"
                                        "COMPLETED" -> "已下載"
                                        "FAILED" -> "失敗：${task.errorMessage}"
                                        else -> task.status
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (task.status == "FAILED") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024L -> "${bytes}B"
        bytes < 1024L * 1024L -> "${bytes / 1024L}KB"
        else -> String.format("%.1fMB", bytes / (1024.0 * 1024.0))
    }
}
