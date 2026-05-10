package com.example.gymtrack.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF7A7CFF),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF12143A),
    secondary = androidx.compose.ui.graphics.Color(0xFF36D6C0),
    tertiary = androidx.compose.ui.graphics.Color(0xFFFF8A65),
    background = androidx.compose.ui.graphics.Color(0xFF090F1D),
    surface = androidx.compose.ui.graphics.Color(0xFF111A2E),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF17243A)
)

private val LightColorScheme = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF5056E8),
    secondary = androidx.compose.ui.graphics.Color(0xFF1FAE99),
    tertiary = androidx.compose.ui.graphics.Color(0xFFFF7A59),
    background = androidx.compose.ui.graphics.Color(0xFFF3F6FF),
    surface = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFEAF0FF)
)

@Composable
fun GymTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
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
