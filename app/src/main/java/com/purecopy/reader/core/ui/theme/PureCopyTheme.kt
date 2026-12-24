package com.purecopy.reader.core.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.purecopy.reader.core.datastore.ThemeMode

/**
 * 夕暮書庫的配色：沒有日夜，只有燈。
 * 胡桃木的牆、暖橘色的燈（主色）、書皮的深綠（讀過、已下載）、琥珀金（名次）。
 */
private val DuskColorScheme = darkColorScheme(
    primary = Color(0xFFF5A65B),
    onPrimary = Color(0xFF42200A),
    primaryContainer = Color(0xFF7A3B17),
    onPrimaryContainer = Color(0xFFFFDCC0),
    inversePrimary = Color(0xFFA8481C),
    secondary = Color(0xFFE2BEA2),
    onSecondary = Color(0xFF402A1A),
    secondaryContainer = Color(0xFF5C3A26),
    onSecondaryContainer = Color(0xFFFFDCC2),
    tertiary = Color(0xFFA6CDB4),
    onTertiary = Color(0xFF123524),
    tertiaryContainer = Color(0xFF2F4F3E),
    onTertiaryContainer = Color(0xFFCBEAD6),
    background = Color(0xFF1F1613),
    onBackground = Color(0xFFF3E4D6),
    surface = Color(0xFF1F1613),
    onSurface = Color(0xFFF3E4D6),
    surfaceVariant = Color(0xFF45352B),
    onSurfaceVariant = Color(0xFFCDB8A6),
    surfaceTint = Color(0xFFF5A65B),
    inverseSurface = Color(0xFFF3E4D6),
    inverseOnSurface = Color(0xFF33261F),
    error = Color(0xFFFFB4A5),
    onError = Color(0xFF5F150A),
    errorContainer = Color(0xFF7F2A1C),
    onErrorContainer = Color(0xFFFFDAD3),
    outline = Color(0xFF98836F),
    outlineVariant = Color(0xFF54433A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF473830),
    surfaceDim = Color(0xFF1F1613),
    surfaceContainerLowest = Color(0xFF17100D),
    surfaceContainerLow = Color(0xFF281D18),
    surfaceContainer = Color(0xFF2E221C),
    surfaceContainerHigh = Color(0xFF392B23),
    surfaceContainerHighest = Color(0xFF45352B),
)

/** 淺色：燈下攤開的書頁。 */
private val PageColorScheme = lightColorScheme(
    primary = Color(0xFFA8481C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBC6),
    onPrimaryContainer = Color(0xFF3A1503),
    inversePrimary = Color(0xFFF5A65B),
    secondary = Color(0xFF7A5540),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDFC7),
    onSecondaryContainer = Color(0xFF3F2212),
    tertiary = Color(0xFF35604A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC9E8D5),
    onTertiaryContainer = Color(0xFF0A2F1E),
    background = Color(0xFFFCF4EC),
    onBackground = Color(0xFF2C1D15),
    surface = Color(0xFFFCF4EC),
    onSurface = Color(0xFF2C1D15),
    surfaceVariant = Color(0xFFEFDDCE),
    onSurfaceVariant = Color(0xFF6A5446),
    surfaceTint = Color(0xFFA8481C),
    inverseSurface = Color(0xFF3A2B23),
    inverseOnSurface = Color(0xFFFCEEE2),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD5),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF8F7766),
    outlineVariant = Color(0xFFDCC7B6),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFAF5),
    surfaceDim = Color(0xFFE5D5C7),
    surfaceContainerLowest = Color(0xFFFFFAF5),
    surfaceContainerLow = Color(0xFFF9EEE3),
    surfaceContainer = Color(0xFFF5E8DB),
    surfaceContainerHigh = Color(0xFFF0E0D1),
    surfaceContainerHighest = Color(0xFFE9D6C5),
)

/** Material 色票以外的顏色。 */
object Dusk {
    /** 書皮與陰影的深色，壓在封面上、閱讀器的工具列用。 */
    val Ink = Color(0xFF17100D)
    val Lamp = Color(0xFFF5A65B)
    val Paper = Color(0xFFF3E4D6)
}

private val base = Typography()

/** 書名與標題用明體，其餘維持系統黑體，小字比較好讀。 */
private val DuskTypography = base.copy(
    headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
    titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp),
)

private val DuskShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val LocalDarkTheme = staticCompositionLocalOf { true }

@Composable
fun PureCopyTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DuskColorScheme
        else -> PageColorScheme
    }

    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        SystemBarIcons(light = darkTheme)
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DuskTypography,
            shapes = DuskShapes,
            content = content,
        )
    }
}

/** 狀態列與導覽列的圖示顏色跟著畫面走，離開時還給主題。 */
@Composable
fun SystemBarIcons(light: Boolean) {
    val view = LocalView.current
    val themeDark = LocalDarkTheme.current
    DisposableEffect(view, light, themeDark) {
        val window = view.context.findActivity()?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        bars?.isAppearanceLightStatusBars = !light
        bars?.isAppearanceLightNavigationBars = !light
        onDispose {
            bars?.isAppearanceLightStatusBars = !themeDark
            bars?.isAppearanceLightNavigationBars = !themeDark
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
