package com.example.gymtrack.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF6EA8FE),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF0D2746),
    secondary = androidx.compose.ui.graphics.Color(0xFF6BD3A4),
    tertiary = androidx.compose.ui.graphics.Color(0xFF8BC5F8),
    background = androidx.compose.ui.graphics.Color(0xFF0E1A2A),
    surface = androidx.compose.ui.graphics.Color(0xFF132136),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF1A2C46)
)

private val LightColorScheme = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF3B82F6),
    secondary = androidx.compose.ui.graphics.Color(0xFF27AE60),
    tertiary = androidx.compose.ui.graphics.Color(0xFF6AB6F3),
    background = androidx.compose.ui.graphics.Color(0xFFF7FBFF),
    surface = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFEDF6FF)
)

@Composable
fun GymTrackTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
