package com.purecopy.reader.feature.reader.novel

import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import com.purecopy.reader.core.datastore.AppPreferencesRepository
import com.purecopy.reader.core.datastore.AppSettings
import com.purecopy.reader.core.datastore.NovelPageMode
import com.purecopy.reader.core.datastore.NovelThemePreset
import com.purecopy.reader.core.text.ConversionMenu
import com.purecopy.reader.core.text.ConversionMode
import com.purecopy.reader.core.text.Traditional
import com.purecopy.reader.core.ui.components.EmptyStateView
import com.purecopy.reader.core.ui.components.ErrorRetryView
import com.purecopy.reader.core.ui.components.LoadingBox
import com.purecopy.reader.core.ui.theme.SystemBarIcons
import com.purecopy.reader.data.repository.LibraryRepository
import com.purecopy.reader.domain.model.ContentType
import com.purecopy.reader.domain.model.NovelBlock
import com.purecopy.reader.domain.model.NovelChapterContent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.math.abs

data class NovelReaderUiState(
    val isLoading: Boolean = true,
    val content: NovelChapterContent? = null,
    val charOffset: Int = 0,
    val error: String? = null,
)

@HiltViewModel
class NovelReaderViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val prefs: AppPreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NovelReaderUiState())
    val uiState: StateFlow<NovelReaderUiState> = _uiState.asStateFlow()

    val settings: StateFlow<AppSettings> = prefs.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private var pathWord: String = ""
    private var workTitle: String = ""
    private var workCover: String = ""

    fun openVolume(pathWord: String, volumeId: String, title: String, cover: String) {
        this.pathWord = pathWord
        this.workTitle = title
        this.workCover = cover
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val history = libraryRepository.getHistoryItem(ContentType.NOVEL, pathWord)
            val resumeOffset = if (history?.chapterId == volumeId) history.position else 0

            runCatching { libraryRepository.loadNovelVolumeOfflineFirst(pathWord, volumeId) }
                .onSuccess { vol ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            content = vol,
                            charOffset = resumeOffset,
                            error = null,
                        )
                    }
                    persistProgress(vol, resumeOffset)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = err.localizedMessage ?: "小說載入失敗",
                        )
                    }
                }
        }
    }

    fun onCharOffsetChanged(offset: Int) {
        val vol = _uiState.value.content ?: return
        val safe = offset.coerceAtLeast(0)
        if (_uiState.value.charOffset == safe) return
        _uiState.update { it.copy(charOffset = safe) }
        persistProgress(vol, safe)
    }

    fun goPrevVolume() {
        val prev = _uiState.value.content?.prevVolumeId ?: return
        openVolume(pathWord, prev, workTitle, workCover)
    }

    fun goNextVolume() {
        val next = _uiState.value.content?.nextVolumeId ?: return
        openVolume(pathWord, next, workTitle, workCover)
    }

    fun updateNovelSettings(
        pageMode: NovelPageMode = settings.value.novelPageMode,
        theme: NovelThemePreset = settings.value.novelTheme,
        fontSizeSp: Float = settings.value.novelFontSizeSp,
        lineHeight: Float = settings.value.novelLineHeightMultiplier,
        paragraphSpacingDp: Float = settings.value.novelParagraphSpacingDp,
        horizontalPaddingDp: Float = settings.value.novelHorizontalPaddingDp,
        useSerifFont: Boolean = settings.value.novelUseSerifFont,
        convertT2S: ConversionMode = settings.value.bodyMode,
        customFontPath: String = settings.value.novelCustomFontPath,
        volumeKeyTurn: Boolean = settings.value.novelVolumeKeyTurn,
    ) {
        viewModelScope.launch {
            prefs.updateNovelReader(
                pageMode = pageMode,
                theme = theme,
                fontSizeSp = fontSizeSp,
                lineHeight = lineHeight,
                paragraphSpacingDp = paragraphSpacingDp,
                horizontalPaddingDp = horizontalPaddingDp,
                useSerifFont = useSerifFont,
                convertT2S = convertT2S,
                customFontPath = customFontPath,
                volumeKeyTurn = volumeKeyTurn,
            )
        }
    }

    private fun persistProgress(vol: NovelChapterContent, offset: Int) {
        viewModelScope.launch {
            libraryRepository.recordReadProgress(
                type = ContentType.NOVEL,
                pathWord = pathWord,
                title = workTitle,
                cover = workCover,
                chapterId = vol.volumeId,
                chapterName = vol.volumeName,
                position = offset,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovelReaderScreen(
    pathWord: String,
    volumeId: String,
    workTitle: String,
    workCover: String,
    onBack: () -> Unit,
    viewModel: NovelReaderViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showControls by remember { mutableStateOf(false) }
    var showTypographySheet by remember { mutableStateOf(false) }
    var showTocSheet by remember { mutableStateOf(false) }
    var zoomedIllustration by remember { mutableStateOf<Any?>(null) }
    var jumpToBlock by remember { mutableStateOf<Int?>(null) }
    val keyFocus = remember { FocusRequester() }

    // 音量鍵翻頁要有焦點才收得到；選單關掉後把焦點拿回來
    LaunchedEffect(showTypographySheet, showTocSheet, zoomedIllustration) {
        if (!showTypographySheet && !showTocSheet && zoomedIllustration == null) {
            runCatching { keyFocus.requestFocus() }
        }
    }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val outFile = File(context.filesDir, "custom_novel_font.ttf")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
                viewModel.updateNovelSettings(customFontPath = outFile.absolutePath)
            }
        }
    }

    LaunchedEffect(pathWord, volumeId) {
        viewModel.openVolume(pathWord, volumeId, workTitle, workCover)
    }

    val bgColor = Color(settings.novelTheme.backgroundHex)
    val textColor = Color(settings.novelTheme.textHex)
    SystemBarIcons(light = if (showControls) MaterialTheme.colorScheme.surface.luminance() < 0.5f else bgColor.luminance() < 0.5f)
    val fontFamily = remember(settings.novelUseSerifFont, settings.novelCustomFontPath) {
        val customFile = settings.novelCustomFontPath.takeIf { it.isNotBlank() }?.let { File(it) }
        if (customFile != null && customFile.exists()) {
            runCatching { FontFamily(Typeface.createFromFile(customFile)) }
                .getOrDefault(if (settings.novelUseSerifFont) FontFamily.Serif else FontFamily.SansSerif)
        } else {
            if (settings.novelUseSerifFont) FontFamily.Serif else FontFamily.SansSerif
        }
    }

    val rawContent = state.content
    // Retain source offsets and raw text. Recompute the displayed copy off the UI thread.
    val bodyMode = settings.bodyMode
    val rendered = remember(rawContent, bodyMode) {
        mutableStateOf<List<NovelBlock>?>(null)
    }
    LaunchedEffect(rawContent, bodyMode) {
        val blocks = rawContent?.blocks.orEmpty()
        rendered.value = if (bodyMode == ConversionMode.ORIGINAL) blocks else
            withContext(Dispatchers.Default) {
                // 先看整卷本來是簡體還是繁體，台版掃校的書就不會被二次轉換弄壞
                val fromTraditional = blocks.sumOf { b ->
                    if (b is NovelBlock.Paragraph) Traditional.score(b.text) else 0
                } < 0
                blocks.map { b ->
                    when (b) {
                        is NovelBlock.Heading -> b.copy(title = bodyMode.convert(b.title, fromTraditional))
                        is NovelBlock.Paragraph -> b.copy(text = bodyMode.convert(b.text, fromTraditional))
                        is NovelBlock.Illustration -> b.copy(caption = bodyMode.convert(b.caption, fromTraditional))
                    }
                }
            }
    }
    val displayedBlocks = rendered.value.orEmpty()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        val vpWidthDp = maxWidth.value
        // 扣掉狀態列與導覽列，最後一行才不會被切掉
        val bars = WindowInsets.systemBars.asPaddingValues()
        val vpHeightDp = (maxHeight - bars.calculateTopPadding() - bars.calculateBottomPadding()).value
        val density = LocalDensity.current
        // 手機把字放大時，版面也要跟著算
        val fontSizeDp = with(density) { settings.novelFontSizeSp.sp.toDp().value }
        // 頁首、頁尾和上下留白的高度
        val chromeDp = with(density) { 32.sp.toDp().value } + PAGE_MARGIN_DP * 2 + PAGE_HEADER_GAP_DP + PAGE_FOOTER_GAP_DP

        val typeface = LocalFontFamilyResolver.current.resolve(fontFamily).value as? Typeface
        val font = remember(typeface, settings.novelFontSizeSp, density) {
            NovelFont(typeface, with(density) { settings.novelFontSizeSp.sp.toPx() }, density.density)
        }
        val layoutBlocks = remember(displayedBlocks, font) { displayedBlocks.map(font::polish) }
        val contentWidthDp = remember(vpWidthDp, settings.novelHorizontalPaddingDp, font) {
            NovelTypesetter.measureWidth(vpWidthDp - settings.novelHorizontalPaddingDp * 2f, font.em)
        }

        val scrolling = settings.novelPageMode == NovelPageMode.SCROLL
        var pages by remember(rawContent?.volumeId) { mutableStateOf(emptyList<NovelPageSlice>()) }
        LaunchedEffect(
            layoutBlocks,
            vpWidthDp,
            vpHeightDp,
            chromeDp,
            scrolling,
            settings.novelLineHeightMultiplier,
            settings.novelParagraphSpacingDp,
            settings.novelHorizontalPaddingDp,
        ) {
            if (scrolling || layoutBlocks.isEmpty()) return@LaunchedEffect
            pages = withContext(Dispatchers.Default) {
                NovelPaginator.paginate(
                    blocks = layoutBlocks,
                    viewportWidthDp = vpWidthDp,
                    viewportHeightDp = vpHeightDp,
                    fontSizeSp = fontSizeDp,
                    lineHeightMultiplier = settings.novelLineHeightMultiplier,
                    paragraphSpacingDp = settings.novelParagraphSpacingDp,
                    horizontalPaddingDp = settings.novelHorizontalPaddingDp,
                    chromeHeightDp = chromeDp,
                    checkCancelled = { ensureActive() },
                    charWidths = font,
                )
            }
        }

        val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })
        val scrollState = rememberLazyListState()
        var currentPageIdx by remember { mutableIntStateOf(0) }

        // 翻頁模式：先回到讀到的那一頁，之後才開始記進度
        LaunchedEffect(pages, scrolling) {
            if (scrolling || pages.isEmpty()) return@LaunchedEffect
            val target = NovelPaginator.findPageIndexForOffset(pages, state.charOffset)
            pagerState.scrollToPage(target)
            currentPageIdx = target
            snapshotFlow { pagerState.currentPage }
                .distinctUntilChanged()
                .drop(1)
                .collect { pageIdx ->
                    currentPageIdx = pageIdx
                    pages.getOrNull(pageIdx)?.let { viewModel.onCharOffsetChanged(it.startCharOffset) }
                }
        }

        // 捲動模式：開書時回到上次的位置，之後邊讀邊記
        LaunchedEffect(displayedBlocks, scrolling) {
            if (!scrolling || displayedBlocks.isEmpty()) return@LaunchedEffect
            val resume = displayedBlocks.indexOfLast { (it.offset ?: Int.MAX_VALUE) <= state.charOffset }
            scrollState.scrollToItem(resume.coerceAtLeast(0))
            snapshotFlow { scrollState.firstVisibleItemIndex }
                .distinctUntilChanged()
                .drop(1)
                .collect { index ->
                    displayedBlocks.drop(index).firstNotNullOfOrNull { it.offset }?.let(viewModel::onCharOffsetChanged)
                }
        }

        // 從卷內目錄跳過來
        LaunchedEffect(jumpToBlock) {
            val index = jumpToBlock ?: return@LaunchedEffect
            if (scrolling) {
                scrollState.scrollToItem(index.coerceIn(0, (displayedBlocks.size - 1).coerceAtLeast(0)))
            } else {
                val heading = layoutBlocks.getOrNull(index)
                val page = pages.indexOfFirst { p -> p.items.any { it.block === heading } }
                if (page >= 0) pagerState.scrollToPage(page)
            }
            jumpToBlock = null
        }

        fun stepPage(delta: Int) {
            if (scrolling) {
                val target = (scrollState.firstVisibleItemIndex + delta * 3)
                    .coerceIn(0, (displayedBlocks.size - 1).coerceAtLeast(0))
                scope.launch { scrollState.animateScrollToItem(target) }
                return
            }
            val next = pagerState.currentPage + delta
            when {
                next < 0 -> viewModel.goPrevVolume()
                next >= pages.size -> viewModel.goNextVolume()
                else -> scope.launch { pagerState.animateScrollToPage(next) }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onKeyEvent { event ->
                    if (settings.novelVolumeKeyTurn && event.type == KeyEventType.KeyDown) {
                        when (event.key) {
                            Key.VolumeUp -> {
                                stepPage(-1)
                                true
                            }
                            Key.VolumeDown -> {
                                stepPage(1)
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .focusRequester(keyFocus)
                .focusable(),
        ) {
            when {
                state.isLoading || (rawContent != null && rendered.value == null) -> LoadingBox()
                state.error != null && rawContent == null -> {
                    ErrorRetryView(
                        message = state.error!!,
                        onRetry = { viewModel.openVolume(pathWord, volumeId, workTitle, workCover) },
                    )
                }
                rawContent != null && rawContent.isLocked -> {
                    EmptyStateView(
                        title = "這一卷被拷貝漫畫鎖住了",
                        subtitle = "可以試試登入拷貝漫畫帳號、切換線路，或到「網路工具箱」打開網頁備援讀取",
                    )
                }
                rawContent != null && displayedBlocks.isEmpty() -> {
                    EmptyStateView("這一卷沒有可以顯示的內文")
                }
                rawContent != null -> {
                    if (scrolling) {
                        LazyColumn(
                            state = scrollState,
                            contentPadding = PaddingValues(
                                top = bars.calculateTopPadding() + 24.dp,
                                bottom = bars.calculateBottomPadding() + 64.dp,
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTapGestures(onTap = { showControls = !showControls })
                                },
                        ) {
                            items(layoutBlocks) { block ->
                                val item = remember(block, font, contentWidthDp) { font.typeset(block, contentWidthDp) }
                                NovelBlockView(
                                    item = item,
                                    em = font.em,
                                    textColor = textColor,
                                    fontFamily = fontFamily,
                                    fontSizeSp = settings.novelFontSizeSp,
                                    lineHeightMultiplier = settings.novelLineHeightMultiplier,
                                    paragraphSpacingDp = settings.novelParagraphSpacingDp,
                                    onZoomImage = { zoomedIllustration = it },
                                    modifier = Modifier.width(contentWidthDp.dp),
                                )
                            }
                            item(key = "vol_footer") {
                                Row(
                                    modifier = Modifier
                                        .width(contentWidthDp.dp)
                                        .padding(top = 32.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = viewModel::goPrevVolume,
                                        enabled = rawContent.prevVolumeId != null,
                                        modifier = Modifier.weight(1f),
                                    ) { Text("上一卷") }
                                    Button(
                                        onClick = viewModel::goNextVolume,
                                        enabled = rawContent.nextVolumeId != null,
                                        modifier = Modifier.weight(1f),
                                    ) { Text("下一卷") }
                                }
                            }
                        }
                    } else if (pages.isEmpty()) {
                        LoadingBox()
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                        ) { pageIndex ->
                            val slice = pages.getOrNull(pageIndex)
                            val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                            val coverMod = if (settings.novelPageMode == NovelPageMode.COVER) {
                                Modifier.graphicsLayer {
                                    alpha = 1f - (abs(pageOffset) * 0.25f).coerceIn(0f, 0.35f)
                                    shadowElevation = if (pageOffset < 0f) 16f else 0f
                                }
                            } else {
                                Modifier
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(coverMod)
                                    .background(bgColor)
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .pointerInput(pageIndex, pages.size) {
                                        detectTapGestures(
                                            onTap = { tap ->
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val r = tap.x / w
                                                when {
                                                    r < 0.30f -> stepPage(-1)
                                                    r > 0.70f -> stepPage(1)
                                                    else -> showControls = !showControls
                                                }
                                            },
                                        )
                                    }
                                    .padding(vertical = PAGE_MARGIN_DP.dp)
                                    .wrapContentWidth(Alignment.CenterHorizontally)
                                    .width(contentWidthDp.dp),
                            ) {
                                Text(
                                    text = rawContent.volumeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textColor.copy(alpha = 0.55f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(PAGE_HEADER_GAP_DP.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    slice?.items?.forEach { item ->
                                        NovelBlockView(
                                            item = item,
                                            em = font.em,
                                            textColor = textColor,
                                            fontFamily = fontFamily,
                                            fontSizeSp = settings.novelFontSizeSp,
                                            lineHeightMultiplier = settings.novelLineHeightMultiplier,
                                            paragraphSpacingDp = settings.novelParagraphSpacingDp,
                                            onZoomImage = { zoomedIllustration = it },
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = workTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor.copy(alpha = 0.5f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${pageIndex + 1} / ${pages.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = textColor.copy(alpha = 0.6f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 捲動時內文不要跟狀態列的時間疊在一起
            if (scrolling) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(bars.calculateTopPadding())
                        .background(bgColor),
                )
            }

            // Top HUD
            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(workTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            rawContent?.volumeName.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!rawContent?.sectionTitles.isNullOrEmpty()) {
                        IconButton(onClick = { showTocSheet = true }) {
                            Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "卷內目錄")
                        }
                    }
                    IconButton(onClick = { showTypographySheet = true }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "排版設定")
                    }
                }
            }

            // Bottom HUD
            AnimatedVisibility(
                visible = showControls && rawContent != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    if (!scrolling && pages.size > 1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${currentPageIdx + 1}", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = currentPageIdx.toFloat(),
                                onValueChange = { v ->
                                    val target = v.toInt().coerceIn(0, pages.lastIndex)
                                    currentPageIdx = target
                                    scope.launch { pagerState.scrollToPage(target) }
                                },
                                valueRange = 0f..pages.lastIndex.toFloat(),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp),
                            )
                            Text("${pages.size}", style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (scrolling && layoutBlocks.size > 1) {
                        val last = layoutBlocks.lastIndex
                        val position by remember(scrollState, last) {
                            derivedStateOf { if (scrollState.canScrollForward) scrollState.firstVisibleItemIndex.coerceAtMost(last) else last }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("已讀 ${position * 100 / last}%", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = position.toFloat(),
                                onValueChange = { v -> scope.launch { scrollState.scrollToItem(v.toInt().coerceIn(0, last)) } },
                                valueRange = 0f..last.toFloat(),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = viewModel::goPrevVolume, enabled = rawContent?.prevVolumeId != null) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                            Text("上一卷")
                        }
                        TextButton(onClick = { showTypographySheet = true }) {
                            Text("排版與主題")
                        }
                        TextButton(onClick = viewModel::goNextVolume, enabled = rawContent?.nextVolumeId != null) {
                            Text("下一卷")
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                        }
                    }
                }
            }
        }
    }

    if (showTocSheet && rawContent != null) {
        ModalBottomSheet(onDismissRequest = { showTocSheet = false }) {
            Text(
                text = "卷內目錄",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            LazyColumn(modifier = Modifier.fillMaxWidth().height(360.dp)) {
                items(rawContent.sectionTitles) { (secTitle, blockIdx) ->
                    ListItem(
                        headlineContent = { Text(settings.bodyMode.convert(secTitle)) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable {
                            showTocSheet = false
                            showControls = false
                            jumpToBlock = blockIdx
                        },
                    )
                }
            }
        }
    }

    if (showTypographySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTypographySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("排版與主題", style = MaterialTheme.typography.titleLarge)

                // Theme presets
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(NovelThemePreset.entries) { preset ->
                        val selected = settings.novelTheme == preset
                        Surface(
                            onClick = { viewModel.updateNovelSettings(theme = preset) },
                            shape = CircleShape,
                            color = Color(preset.backgroundHex),
                            border = BorderStroke(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .semantics { contentDescription = preset.label },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("文", color = Color(preset.textHex), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }

                Text(
                    text = "目前是「${settings.novelTheme.label}」",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Page mode
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovelPageMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.novelPageMode == mode,
                            onClick = { viewModel.updateNovelSettings(pageMode = mode) },
                            label = { Text(mode.label) },
                        )
                    }
                }

                // 一鍵版面
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovelLayoutPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = preset.matches(settings),
                            onClick = {
                                viewModel.updateNovelSettings(
                                    lineHeight = preset.lineHeight,
                                    paragraphSpacingDp = preset.paragraphSpacingDp,
                                    horizontalPaddingDp = preset.horizontalPaddingDp,
                                )
                            },
                            label = { Text(preset.label) },
                        )
                    }
                }

                // Font size
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("字級 ${settings.novelFontSizeSp.toInt()}sp", modifier = Modifier.width(84.dp))
                    Slider(
                        value = settings.novelFontSizeSp,
                        onValueChange = { viewModel.updateNovelSettings(fontSizeSp = it) },
                        valueRange = 13f..30f,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Line height
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("行距 ${String.format("%.2f", settings.novelLineHeightMultiplier)}", modifier = Modifier.width(84.dp))
                    Slider(
                        value = settings.novelLineHeightMultiplier,
                        onValueChange = { viewModel.updateNovelSettings(lineHeight = it) },
                        valueRange = 1.25f..2.3f,
                        modifier = Modifier.weight(1f),
                    )
                }

                // 段距
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("段距 ${settings.novelParagraphSpacingDp.toInt()}dp", modifier = Modifier.width(84.dp))
                    Slider(
                        value = settings.novelParagraphSpacingDp,
                        onValueChange = { viewModel.updateNovelSettings(paragraphSpacingDp = it) },
                        valueRange = 0f..24f,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Horizontal margin
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("邊距 ${settings.novelHorizontalPaddingDp.toInt()}dp", modifier = Modifier.width(84.dp))
                    Slider(
                        value = settings.novelHorizontalPaddingDp,
                        onValueChange = { viewModel.updateNovelSettings(horizontalPaddingDp = it) },
                        valueRange = 8f..36f,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Font & T2S
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = !settings.novelUseSerifFont && settings.novelCustomFontPath.isBlank(),
                        onClick = { viewModel.updateNovelSettings(useSerifFont = false, customFontPath = "") },
                        label = { Text("黑體") },
                    )
                    FilterChip(
                        selected = settings.novelUseSerifFont && settings.novelCustomFontPath.isBlank(),
                        onClick = { viewModel.updateNovelSettings(useSerifFont = true, customFontPath = "") },
                        label = { Text("明體") },
                    )
                    OutlinedButton(onClick = { fontPicker.launch(arrayOf("font/*", "application/octet-stream", "*/*")) }) {
                        Icon(Icons.Rounded.FontDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("匯入字型")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("簡轉繁")
                    ConversionMenu(settings.bodyMode) {
                        viewModel.updateNovelSettings(convertT2S = it)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (zoomedIllustration != null) {
        ZoomableIllustrationDialog(
            model = zoomedIllustration!!,
            onDismiss = { zoomedIllustration = null },
        )
    }
}

private val NovelBlock.offset: Int?
    get() = when (this) {
        is NovelBlock.Paragraph -> charOffset
        is NovelBlock.Illustration -> charOffset
        is NovelBlock.Heading -> null
    }

/** 每行都占滿行高，頁面高度才算得準。 */
private val NovelLineStyle = TextStyle(
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

private const val PAGE_MARGIN_DP = 14f
private const val PAGE_HEADER_GAP_DP = 14f
private const val PAGE_FOOTER_GAP_DP = 14f

/** 行距、段距、邊距配好的三組版面。 */
private enum class NovelLayoutPreset(
    val label: String,
    val lineHeight: Float,
    val paragraphSpacingDp: Float,
    val horizontalPaddingDp: Float,
) {
    COMPACT("緊湊", 1.5f, 3f, 16f),
    STANDARD("標準", 1.7f, 7f, 22f),
    LOOSE("寬鬆", 1.95f, 13f, 28f),
    ;

    fun matches(s: AppSettings) = abs(s.novelLineHeightMultiplier - lineHeight) < 0.01f &&
        abs(s.novelParagraphSpacingDp - paragraphSpacingDp) < 0.5f &&
        abs(s.novelHorizontalPaddingDp - horizontalPaddingDp) < 0.5f
}

/** 用實際顯示的字型量字寬，單位換成 dp。 */
private class NovelFont(typeface: Typeface?, textSizePx: Float, private val density: Float) : CharWidths {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = textSizePx
    }

    val em: Float = measure("國").first()

    /** 有些字型的「…」沿用英文字形，又窄又貼底；字型裡有置中的「⋯」就改用它。 */
    private val centeredEllipsis = paint.hasGlyph("⋯") && abs(measure("⋯").first() - em) < em * 0.2f

    @Synchronized
    override fun measure(text: String): FloatArray {
        val widths = FloatArray(text.length)
        paint.getTextWidths(text, widths)
        for (i in widths.indices) widths[i] /= density
        return widths
    }

    fun polish(block: NovelBlock): NovelBlock =
        if (centeredEllipsis && block is NovelBlock.Paragraph && block.text.contains('…')) {
            block.copy(text = block.text.replace('…', '⋯'))
        } else {
            block
        }

    fun typeset(block: NovelBlock, widthDp: Float): NovelPageItem {
        if (block !is NovelBlock.Paragraph) return NovelPageItem(block)
        val text = NovelPaginator.INDENT + block.text
        return NovelPageItem(block, text, NovelTypesetter.typeset(text, widthDp, em, measure(text)))
    }
}

@Composable
private fun NovelBlockView(
    item: NovelPageItem,
    em: Float,
    textColor: Color,
    fontFamily: FontFamily,
    fontSizeSp: Float,
    lineHeightMultiplier: Float,
    paragraphSpacingDp: Float,
    onZoomImage: (Any) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (val block = item.block) {
        is NovelBlock.Heading -> {
            val size = fontSizeSp * NovelPaginator.HEADING_SCALE
            Text(
                text = block.title,
                color = textColor,
                fontFamily = fontFamily,
                fontSize = size.sp,
                lineHeight = (size * NovelPaginator.HEADING_LINE_HEIGHT).sp,
                letterSpacing = 0.sp,
                fontWeight = FontWeight.Bold,
                modifier = modifier.padding(vertical = NovelPaginator.HEADING_GAP_DP.dp),
            )
        }
        is NovelBlock.Paragraph -> {
            // 行已經排好，這裡照著斷行，並用字距把每行撐齊
            val text = remember(item, em) {
                buildAnnotatedString {
                    item.lines.forEachIndexed { index, line ->
                        if (index > 0) append('\n')
                        val from = length
                        append(item.text, line.start, line.end)
                        if (line.extra != 0f) addStyle(SpanStyle(letterSpacing = (line.extra / em).em), from, length)
                    }
                }
            }
            val endsHere = item.lines.lastOrNull()?.end == item.text.length
            Text(
                text = text,
                color = textColor,
                fontFamily = fontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * lineHeightMultiplier).sp,
                letterSpacing = 0.sp,
                softWrap = false,
                overflow = TextOverflow.Visible,
                style = NovelLineStyle,
                modifier = modifier.padding(bottom = if (endsHere) paragraphSpacingDp.dp else 0.dp),
            )
        }
        is NovelBlock.Illustration -> {
            val model: Any = remember(block.localPath, block.imageUrl) {
                block.localPath?.let { File(it) } ?: block.imageUrl
            }
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AsyncImage(
                    model = model,
                    contentDescription = block.caption.ifBlank { "小說插圖" },
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onZoomImage(model) },
                )
                if (block.caption.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${block.caption}（點一下放大）",
                        color = textColor.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomableIllustrationDialog(
    model: Any,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (scale * zoom).coerceIn(1f, 5f)
                        scale = next
                        offset = if (next > 1f) Offset(offset.x + pan.x, offset.y + pan.y) else Offset.Zero
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.5f
                            }
                        },
                    )
                },
        ) {
            AsyncImage(
                model = model,
                contentDescription = "插圖全螢幕預覽",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                    ),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "關閉", tint = Color.White)
            }
        }
    }
}
