package com.purecopy.reader.core.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.purecopy.reader.core.ui.theme.Dusk
import com.purecopy.reader.domain.model.ContentType
import com.purecopy.reader.domain.model.WorkSummary

/** 封面的格狀清單共用尺寸：一般手機一排三本。 */
object CoverGrid {
    val MinCell = 100.dp
    val Spacing = 12.dp
    val Padding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)
    const val Ratio = 0.72f
}

/** 頂端的「漫畫／輕小說」切換。 */
@Composable
fun ContentTypeSegmentedBar(
    selected: ContentType,
    onSelect: (ContentType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        ContentType.MANGA to "漫畫",
        ContentType.NOVEL to "輕小說",
    )
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        options.forEachIndexed { index, (type, label) ->
            val active = selected == type
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(type) })
                    .heightIn(min = 48.dp)
                    .padding(start = if (index == 0) 0.dp else 12.dp, end = 12.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    },
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    Modifier
                        .size(width = 18.dp, height = 3.dp)
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent),
                )
            }
        }
    }
}

/** 封面圖。載入中是素色書皮，讀不到時顯示破圖圖示。 */
@Composable
fun CoverImage(
    url: String,
    title: String,
    modifier: Modifier = Modifier,
) {
    var failed by remember(url) { mutableStateOf(false) }
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = url,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            onState = { failed = it is AsyncImagePainter.State.Error },
            modifier = Modifier.fillMaxSize(),
        )
        if (failed) {
            Icon(
                imageVector = Icons.Rounded.BrokenImage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        }
    }
}

@Composable
fun WorkGridCard(
    work: WorkSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showUpdateDot: Boolean = false,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CoverGrid.Ratio)
                .clip(RoundedCornerShape(10.dp)),
        ) {
            CoverImage(url = work.cover, title = work.title, modifier = Modifier.fillMaxSize())

            if (showUpdateDot) {
                Text(
                    text = "有更新",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(bottomStart = 10.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }

            val caption = work.lastChapterName ?: work.statusDisplay
            if (caption.isNotBlank()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = Dusk.Paper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Dusk.Ink.copy(alpha = 0.88f))))
                        .padding(start = 7.dp, end = 7.dp, top = 16.dp, bottom = 5.dp),
                )
            }
        }

        // 三行字的高度先留好，同一排的卡片才會齊
        val textHeight = with(LocalDensity.current) { 48.sp.toDp() } + 10.dp
        Column(
            modifier = Modifier
                .heightIn(min = textHeight)
                .padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 4.dp),
        ) {
            Text(
                text = work.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (work.authors.isNotEmpty()) {
                Text(
                    text = work.authors.joinToString("、"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 「接著讀」：書庫裡只有一盞燈，照在您讀到一半的那本上。
 */
@Composable
fun ContinueReadingCard(
    title: String,
    chapterName: String,
    cover: String,
    onContinue: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glow = MaterialTheme.colorScheme.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .background(
                Brush.radialGradient(
                    0f to glow.copy(alpha = 0.34f),
                    1f to Color.Transparent,
                    center = androidx.compose.ui.geometry.Offset(130f, 0f),
                    radius = 760f,
                ),
            )
            .clickable(onClick = onOpenDetail)
            .padding(12.dp),
    ) {
        CoverImage(
            url = cover,
            title = title,
            modifier = Modifier
                .width(76.dp)
                .aspectRatio(CoverGrid.Ratio)
                .clip(RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "讀到 $chapterName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onContinue,
                contentPadding = PaddingValues(horizontal = 18.dp),
                modifier = Modifier.height(38.dp),
            ) {
                Text("接著讀")
            }
        }
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

/** 清單還沒回來時，先擺一架空白書皮。 */
@Composable
fun LoadingCovers(modifier: Modifier = Modifier) {
    val pulse by rememberInfiniteTransition(label = "covers").animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "covers_alpha",
    )
    val shade = MaterialTheme.colorScheme.surfaceContainerHigh
    LazyVerticalGrid(
        columns = GridCells.Adaptive(CoverGrid.MinCell),
        contentPadding = CoverGrid.Padding,
        horizontalArrangement = Arrangement.spacedBy(CoverGrid.Spacing),
        verticalArrangement = Arrangement.spacedBy(CoverGrid.Spacing),
        userScrollEnabled = false,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = pulse },
    ) {
        items(12) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(CoverGrid.Ratio)
                        .clip(RoundedCornerShape(10.dp))
                        .background(shade),
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth(0.8f)
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(shade),
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
fun ErrorRetryView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Notice(
        icon = Icons.Rounded.CloudOff,
        title = "載入失敗",
        subtitle = message,
        modifier = modifier,
    ) {
        Button(onClick = onRetry) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("重試")
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String = "",
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.AutoStories,
    action: (@Composable () -> Unit)? = null,
) {
    Notice(icon = icon, title = title, subtitle = subtitle, modifier = modifier, action = action)
}

@Composable
private fun Notice(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier,
    action: (@Composable () -> Unit)?,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}

/** 不能復原的動作先問一次。 */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
            ) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

/** 清單底部「載入更多」時的轉圈。 */
@Composable
fun LoadingMoreRow(size: Dp = 26.dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(size), strokeWidth = 3.dp)
    }
}
