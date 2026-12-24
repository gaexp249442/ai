package com.purecopy.reader.feature.profile

import com.purecopy.reader.core.text.ConversionMode

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.purecopy.reader.core.database.ReadingHistoryEntity
import com.purecopy.reader.core.datastore.AppPreferencesRepository
import com.purecopy.reader.core.datastore.AppSettings
import com.purecopy.reader.core.datastore.ThemeMode
import com.purecopy.reader.data.repository.LibraryRepository
import com.purecopy.reader.domain.model.ContentType
import com.purecopy.reader.domain.source.ContentSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
                    _uiState.update { it.copy(isLoggingIn = false, message = "登录成功：${profile.nickname.ifBlank { profile.username }}") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoggingIn = false, message = "登录失败：${err.localizedMessage}") }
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
                    _uiState.update { it.copy(isLoggingIn = false, message = "Token 校验通过") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isLoggingIn = false, message = "Token 无效：${err.localizedMessage}") }
                }
        }
    }

    fun syncCollections() {
        viewModelScope.launch {
            runCatching { libraryRepository.syncRemoteCollections() }
                .onSuccess { count ->
                    _uiState.update { it.copy(message = "已从拷贝账号同步导入 $count 部收藏") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(message = err.localizedMessage ?: "同步失败") }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefs.clearAccount()
            _uiState.update { it.copy(message = "已退出拷贝账号（本地书架完整保留）") }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            libraryRepository.clearHistory()
            _uiState.update { it.copy(message = "阅读历史已清空") }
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

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { TopAppBar(title = { Text("我的 · CopyCopy TW") }) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Account card
            item(key = "account") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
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
                                    settings.copyNickname.ifBlank { settings.copyUsername.ifBlank { "已登录拷贝账号" } }
                                } else {
                                    "游客模式（本地书架）"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (settings.isLoggedIn) "可一键导入云端漫画/轻小说收藏" else "可选登录拷贝账号同步收藏夹",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (settings.isLoggedIn) {
                            IconButton(onClick = viewModel::syncCollections) {
                                Icon(Icons.Rounded.Sync, contentDescription = "同步收藏")
                            }
                            IconButton(onClick = viewModel::logout) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "退出")
                            }
                        } else {
                            Button(onClick = { showLoginDialog = true }, enabled = !uiState.isLoggingIn) {
                                Text("登入")
                            }
                        }
                    }
                }
            }

            // Core tools
            item(key = "tools") {
                ListItem(
                    headlineContent = { Text("離線下載與快取管理") },
                    supportingContent = { Text("管理已快取的漫畫章節與輕小說分卷") },
                    leadingContent = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenDownloads),
                )
                ListItem(
                    headlineContent = { Text("網路工具箱") },
                    supportingContent = { Text("當前節點：${settings.apiHost} · ${settings.proxyMode.label}") },
                    leadingContent = { Icon(Icons.Rounded.Hub, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenNetworkToolbox),
                )
                ListItem(
                    headlineContent = { Text("本地備份與 WebDAV 同步") },
                    supportingContent = { Text("JSON 匯入匯出 · 堅果雲/Alist/Nextcloud 雲端合併") },
                    leadingContent = { Icon(Icons.Rounded.Backup, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenBackup),
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            // Appearance & T2S settings
            item(key = "prefs") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text("外觀與閱讀偏好", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.SYSTEM to "跟隨系統",
                            ThemeMode.LIGHT to "淺色",
                            ThemeMode.DARK to "深色",
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setTheme(mode, settings.dynamicColor) },
                                label = { Text(label) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Material You 動態取色 (Android 12+)")
                        Switch(
                            checked = settings.dynamicColor,
                            onCheckedChange = { viewModel.setTheme(settings.themeMode, it) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("書名、簡介與目錄", modifier = Modifier.weight(1f))
                        com.purecopy.reader.core.text.ConversionMenu(settings.titleMode) {
                            viewModel.setT2S(it, settings.bodyMode)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("輕小說正文", modifier = Modifier.weight(1f))
                        com.purecopy.reader.core.text.ConversionMenu(settings.bodyMode) {
                            viewModel.setT2S(settings.titleMode, it)
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            // Recent history header
            item(key = "history_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("最近閱讀歷史（${history.size}）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    if (history.isNotEmpty()) {
                        TextButton(onClick = viewModel::clearHistory) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("清空")
                        }
                    }
                }
            }

            items(history.take(20), key = { "${it.contentType}_${it.pathWord}" }) { item ->
                val type = runCatching { ContentType.valueOf(item.contentType) }.getOrDefault(ContentType.MANGA)
                ListItem(
                    leadingContent = {
                        AsyncImage(
                            model = item.cover,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 44.dp, height = 60.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                    },
                    headlineContent = {
                        Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    supportingContent = {
                        Text(
                            "${if (type == ContentType.MANGA) "漫畫" else "輕小說"} · 讀至 ${item.chapterName}",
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
