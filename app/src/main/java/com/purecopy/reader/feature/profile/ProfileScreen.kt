package com.purecopy.reader.feature.profile

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.purecopy.reader.core.database.ReadingHistoryEntity
import com.purecopy.reader.core.datastore.AppPreferencesRepository
import com.purecopy.reader.core.datastore.AppSettings
import com.purecopy.reader.core.datastore.ThemeMode
import com.purecopy.reader.core.text.ConversionMenu
import com.purecopy.reader.core.text.ConversionMode
import com.purecopy.reader.core.text.shownIn
import com.purecopy.reader.core.ui.components.ConfirmDialog
import com.purecopy.reader.core.ui.components.CoverImage
import com.purecopy.reader.data.repository.LibraryRepository
import com.purecopy.reader.domain.model.ContentType
import com.purecopy.reader.domain.source.ContentSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val isLoggingIn: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val prefs: AppPreferencesRepository,
    private val source: ContentSource,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = prefs.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val history: StateFlow<List<ReadingHistoryEntity>> = libraryRepository.observeHistory(null)
        .combine(prefs.settings.map { it.titleMode }.distinctUntilChanged()) { list, mode -> list.map { it.shownIn(mode) } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun loginWithPassword(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true) }
            runCatching { source.login(username, password, preferWebChannel = true) }
                .onSuccess { profile ->
                    prefs.saveAccount(profile.token, profile.username, profile.nickname, profile.avatar)
                    _uiState.update { it.copy(isLoggingIn = false, message = "登入成功：${profile.nickname.ifBlank { profile.username }}") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoggingIn = false, message = "登入失敗：${err.localizedMessage}") }
                }
        }
    }

    fun loginWithToken(token: String) {
        if (token.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingIn = true) }
            runCatching { source.verifyToken(token) }
                .onSuccess { profile ->
                    prefs.saveAccount(profile.token, profile.username, profile.nickname, profile.avatar)
                    _uiState.update { it.copy(isLoggingIn = false, message = "Token 驗證通過") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoggingIn = false, message = "Token 無效：${err.localizedMessage}") }
                }
        }
    }

    fun syncCollections() {
        viewModelScope.launch {
            runCatching { libraryRepository.syncRemoteCollections() }
                .onSuccess { count ->
                    _uiState.update { it.copy(message = "已從拷貝帳號匯入 $count 部收藏") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(message = err.localizedMessage ?: "同步失敗") }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefs.clearAccount()
            _uiState.update { it.copy(message = "已登出拷貝帳號，書架都還在") }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            libraryRepository.clearHistory()
            _uiState.update { it.copy(message = "閱讀紀錄已清空") }
        }
    }

    fun setTheme(mode: ThemeMode, dynamicColor: Boolean) {
        viewModelScope.launch { prefs.updateTheme(mode, dynamicColor) }
    }

    fun setT2S(global: ConversionMode, novel: ConversionMode) {
        viewModelScope.launch { prefs.updateT2S(global, novel) }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onOpenDownloads: () -> Unit,
    onOpenNetworkToolbox: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenDetail: (ContentType, String) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsState()
    val history by viewModel.history.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showLoginDialog by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    if (confirmClear) {
        ConfirmDialog(
            title = "清空閱讀紀錄？",
            text = "讀到哪一話的紀錄會全部刪除，不能復原。書架上的作品不受影響。",
            confirmLabel = "清空",
            onConfirm = viewModel::clearHistory,
            onDismiss = { confirmClear = false },
        )
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { TopAppBar(title = { Text("我的") }) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Account card
            item(key = "account") {
                Group(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.isLoggedIn) {
                                    settings.copyNickname.ifBlank { settings.copyUsername.ifBlank { "已登入拷貝帳號" } }
                                } else {
                                    "未登入"
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (settings.isLoggedIn) "可以匯入雲端的漫畫和小說收藏" else "不登入也能看，登入後可匯入收藏",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (settings.isLoggedIn) {
                            IconButton(onClick = viewModel::syncCollections) {
                                Icon(Icons.Rounded.Sync, contentDescription = "匯入收藏")
                            }
                            IconButton(onClick = viewModel::logout) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "登出")
                            }
                        } else {
                            Button(onClick = { showLoginDialog = true }, enabled = !uiState.isLoggingIn) {
                                Text("登入")
                            }
                        }
                    }
                }
            }

            // 工具
            item(key = "tools") {
                Group(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    ToolRow(Icons.Rounded.Download, "下載", "已存到手機的章節", onOpenDownloads)
                    ToolRow(Icons.Rounded.Hub, "網路工具箱", "目前節點 ${settings.apiHost}", onOpenNetworkToolbox)
                    ToolRow(Icons.Rounded.Backup, "備份與同步", "匯出備份檔，或同步到 WebDAV", onOpenBackup)
                }
            }

            // 外觀與簡轉繁
            item(key = "prefs") {
                Group(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("外觀", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ThemeMode.DARK to "夕暮",
                                ThemeMode.LIGHT to "淺色",
                                ThemeMode.SYSTEM to "跟隨系統",
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { viewModel.setTheme(mode, settings.dynamicColor) },
                                    label = { Text(label) },
                                )
                            }
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("改用手機桌布配色", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "打開後不使用夕暮書庫的配色",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = settings.dynamicColor,
                                    onCheckedChange = { viewModel.setTheme(settings.themeMode, it) },
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))
                        Text("簡轉繁", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        ConversionRow("書名、簡介和目錄", settings.titleMode) {
                            viewModel.setT2S(it, settings.bodyMode)
                        }
                        ConversionRow("小說內文", settings.bodyMode) {
                            viewModel.setT2S(settings.titleMode, it)
                        }
                    }
                }
            }

            // 閱讀紀錄
            item(key = "history_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("閱讀紀錄", style = MaterialTheme.typography.titleMedium)
                    }
                    if (history.isNotEmpty()) {
                        TextButton(onClick = { confirmClear = true }) {
                            Text("清空")
                        }
                    }
                }
            }

            items(history.take(20), key = { "${it.contentType}_${it.pathWord}" }) { item ->
                val type = runCatching { ContentType.valueOf(item.contentType) }.getOrDefault(ContentType.MANGA)
                ListItem(
                    leadingContent = {
                        CoverImage(
                            url = item.cover,
                            title = item.title,
                            modifier = Modifier
                                .size(width = 46.dp, height = 64.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                    },
                    headlineContent = {
                        Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    supportingContent = {
                        Text(
                            "${if (type == ContentType.MANGA) "漫畫" else "輕小說"}　讀到 ${item.chapterName}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.clickable { onOpenDetail(type, item.pathWord) },
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showLoginDialog) {
        CopyLoginDialog(
            onDismiss = { showLoginDialog = false },
            onPasswordLogin = { u, p ->
                showLoginDialog = false
                viewModel.loginWithPassword(u, p)
            },
            onTokenLogin = { t ->
                showLoginDialog = false
                viewModel.loginWithToken(t)
            },
        )
    }
}

@Composable
private fun Group(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        content = content,
    )
}

@Composable
private fun ToolRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun ConversionRow(label: String, mode: ConversionMode, onChange: (ConversionMode) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        ConversionMenu(mode, onChange)
    }
}

@Composable
private fun CopyLoginDialog(
    onDismiss: () -> Unit,
    onPasswordLogin: (String, String) -> Unit,
    onTokenLogin: (String) -> Unit,
) {
    var useToken by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var token by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("登入拷貝漫畫帳號") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !useToken, onClick = { useToken = false }, label = { Text("帳號密碼") })
                    FilterChip(selected = useToken, onClick = { useToken = true }, label = { Text("Token 匯入") })
                }
                if (!useToken) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("使用者名稱") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("密碼") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                } else {
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("貼上拷貝 Token") },
                        maxLines = 3,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (useToken) onTokenLogin(token) else onPasswordLogin(username, password)
                },
            ) { Text("確認登入") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
