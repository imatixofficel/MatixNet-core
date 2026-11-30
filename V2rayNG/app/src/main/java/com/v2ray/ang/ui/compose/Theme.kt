package com.v2ray.ang.ui.compose

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// MatixNET: a simple neutral look, white and near-black, with one accent: sky blue.
private val LightColor = lightColorScheme(
    primary = Color(0xFF0F8EE0), // Sky blue
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDF0FC),
    onPrimaryContainer = Color(0xFF001E31),
    secondary = Color(0xFF29A8F5), // Light sky blue
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1F3FE),
    onSecondaryContainer = Color(0xFF00243A),
    tertiary = Color(0xFF009966),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFA0F2D0),
    onTertiaryContainer = Color(0xFF00201A),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF14181D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14181D),
    surfaceVariant = Color(0xFFEEF1F4),
    onSurfaceVariant = Color(0xFF4A5560),
    outline = Color(0xFF7B8794),
    outlineVariant = Color(0xFFDDE2E7),
    inverseSurface = Color(0xFF2A2F36),
    inverseOnSurface = Color(0xFFF1F4F7),
    inversePrimary = Color(0xFF8FD0FA),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF0F8EE0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFF1F3F5),
    surfaceContainerHigh = Color(0xFFEBEEF1),
    surfaceContainerHighest = Color(0xFFE5E8EC),
)

private val DarkColor = darkColorScheme(
    primary = Color(0xFF4FB6FF), // Sky blue
    onPrimary = Color(0xFF00263D),
    primaryContainer = Color(0xFF0B3A59),
    onPrimaryContainer = Color(0xFFD3ECFF),
    secondary = Color(0xFF7CC8FF),
    onSecondary = Color(0xFF00263D),
    secondaryContainer = Color(0xFF0F3E5E),
    onSecondaryContainer = Color(0xFFD3ECFF),
    tertiary = Color(0xFF83D6B5),
    onTertiary = Color(0xFF00382E),
    tertiaryContainer = Color(0xFF005143),
    onTertiaryContainer = Color(0xFFA0F2D0),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onError = Color(0xFF690005),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E0F12),
    onBackground = Color(0xFFDCE9F5),
    surface = Color(0xFF121316),
    onSurface = Color(0xFFDCE9F5),
    surfaceVariant = Color(0xFF23272D),
    onSurfaceVariant = Color(0xFFA9B8C6),
    outline = Color(0xFF8794A1),
    outlineVariant = Color(0xFF2E333A),
    inverseSurface = Color(0xFFDCE9F5),
    inverseOnSurface = Color(0xFF121316),
    inversePrimary = Color(0xFF0F8EE0),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF4FB6FF),
    surfaceContainerLowest = Color(0xFF0A0B0D),
    surfaceContainerLow = Color(0xFF141519),
    surfaceContainer = Color(0xFF181A1E),
    surfaceContainerHigh = Color(0xFF202328),
    surfaceContainerHighest = Color(0xFF2A2D33),
)

// Semantic Colors
val colorPing = Color(0xFF009966) // Green
val colorPingRed = Color(0xFFFF0099) // Pink Red
val colorConfigType = Color(0xFF29A8F5) // Sky blue
val colorFabActive = Color(0xFF1E9BEA) // Sky blue
val colorFabInactiveLight = Color(0xFF9C9C9C) // Gray
val colorFabInactiveDark = Color(0xFF646464) // Dark Gray
val dividerColorLight = Color(0xFFE0E0E0) // Light Gray
val dividerColorDark = Color(0xFF424242) // Dark Gray

object ThemeManager {
    private val _themeMode = MutableStateFlow(
        MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "1") ?: "1"
    )
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(
        MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    )
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    fun setThemeMode(mode: String) {
        MmkvManager.encodeSettings(AppConfig.PREF_UI_MODE_NIGHT, mode)
        _themeMode.value = mode
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_DYNAMIC_COLOR, enabled)
        _dynamicColorEnabled.value = enabled
    }

    fun refresh() {
        _themeMode.value =
            MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "1") ?: "1"
        _dynamicColorEnabled.value =
            MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    }
}

@Composable
fun resolveDarkTheme(): Boolean {
    val mode by ThemeManager.themeMode.collectAsState()
    return when (mode) {
        "1" -> false
        "2" -> true
        else -> isSystemInDarkTheme()
    }
}

val LocalDarkTheme = compositionLocalOf { false }

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveDarkTheme(),
    content: @Composable () -> Unit
) {
    val dynamicColor by ThemeManager.dynamicColorEnabled.collectAsState()
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColor
        else -> LightColor
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalAppNotification provides AppNotificationManager
    ) {
        MaterialTheme(
            colorScheme = colorScheme
        ) {
            // Icons and texts that name no colour take the theme's, not Compose's default black, which would be
            // invisible on the night theme.
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppNotificationBridge()
                    content()
                }
            }
        }
    }
}
