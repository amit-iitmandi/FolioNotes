package com.folionotes.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.folionotes.app.data.model.NoteColor
import com.folionotes.app.data.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF2D5B4E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDE5DB),
    onPrimaryContainer = Color(0xFF0A281F),
    secondary = Color(0xFF53635C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6E6DE),
    onSecondaryContainer = Color(0xFF111F19),
    tertiary = Color(0xFFC4644B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDAD0),
    onTertiaryContainer = Color(0xFF3E0F04),
    background = Color(0xFFF6F4EE),
    onBackground = Color(0xFF1A1D1B),
    surface = Color(0xFFF6F4EE),
    onSurface = Color(0xFF1A1D1B),
    surfaceVariant = Color(0xFFE7E4DC),
    onSurfaceVariant = Color(0xFF454B47),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDFCF9),
    surfaceContainer = Color(0xFFEFEDE6),
    surfaceContainerHigh = Color(0xFFE9E6DF),
    surfaceContainerHighest = Color(0xFFE3E0D8),
    outline = Color(0xFF747B76),
    outlineVariant = Color(0xFFD4D0C7),
    error = Color(0xFFBA1A1A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF91CBB6),
    onPrimary = Color(0xFF04382B),
    primaryContainer = Color(0xFF1B4F40),
    onPrimaryContainer = Color(0xFFADE8D2),
    secondary = Color(0xFFB8C9C0),
    onSecondary = Color(0xFF23342D),
    secondaryContainer = Color(0xFF394A43),
    onSecondaryContainer = Color(0xFFD4E5DC),
    tertiary = Color(0xFFF5B29E),
    onTertiary = Color(0xFF542012),
    tertiaryContainer = Color(0xFF703624),
    onTertiaryContainer = Color(0xFFFFDAD0),
    background = Color(0xFF121614),
    onBackground = Color(0xFFE2E6E3),
    surface = Color(0xFF121614),
    onSurface = Color(0xFFE2E6E3),
    surfaceVariant = Color(0xFF2A312D),
    onSurfaceVariant = Color(0xFFC1C9C4),
    surfaceContainerLowest = Color(0xFF0D110F),
    surfaceContainerLow = Color(0xFF191F1C),
    surfaceContainer = Color(0xFF1E2421),
    surfaceContainerHigh = Color(0xFF262D29),
    surfaceContainerHighest = Color(0xFF303834),
    outline = Color(0xFF8B938E),
    outlineVariant = Color(0xFF3E4641),
    error = Color(0xFFFFB4AB)
)

private val FolioTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.5.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    )
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun noteContainerColor(colorKey: String): Color {
    val isDark = LocalIsDarkTheme.current
    val noteColor = NoteColor.fromKey(colorKey)
    return if (noteColor == NoteColor.DEFAULT) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        Color(if (isDark) noteColor.darkBgHex else noteColor.lightBgHex)
    }
}

@Composable
fun FolioTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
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
        darkTheme -> DarkColors
        else -> LightColors
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FolioTypography,
            content = content
        )
    }
}
