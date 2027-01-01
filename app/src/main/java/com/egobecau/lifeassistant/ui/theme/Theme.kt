package com.egobecau.lifeassistant.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val RhineLightMaterialScheme = lightColorScheme(
    primary = RhineLightAccent,
    onPrimary = RhineOnAccent,
    primaryContainer = RhineLightAccentSoft,
    onPrimaryContainer = RhineLightAccent,
    secondary = RhineLightTextSecondary,
    onSecondary = RhineLightSurface,
    secondaryContainer = RhineLightInset,
    onSecondaryContainer = RhineLightTextPrimary,
    background = RhineLightCanvas,
    onBackground = RhineLightTextPrimary,
    surface = RhineLightSurface,
    onSurface = RhineLightTextPrimary,
    surfaceVariant = RhineLightInset,
    onSurfaceVariant = RhineLightTextSecondary,
    outline = RhineLightBorder,
    outlineVariant = RhineLightBorderSubtle,
    error = RhineLightDanger,
    onError = RhineLightSurface,
    errorContainer = RhineLightDangerBg,
    onErrorContainer = RhineLightDanger,
)

private val RhineDarkMaterialScheme = darkColorScheme(
    primary = RhineDarkAccent,
    onPrimary = RhineOnAccent,
    primaryContainer = RhineDarkAccentSoft,
    onPrimaryContainer = RhineDarkAccent,
    secondary = RhineDarkTextSecondary,
    onSecondary = RhineDarkCanvas,
    secondaryContainer = RhineDarkInset,
    onSecondaryContainer = RhineDarkTextPrimary,
    background = RhineDarkCanvas,
    onBackground = RhineDarkTextPrimary,
    surface = RhineDarkSurface,
    onSurface = RhineDarkTextPrimary,
    surfaceVariant = RhineDarkInset,
    onSurfaceVariant = RhineDarkTextSecondary,
    outline = RhineDarkBorder,
    outlineVariant = RhineDarkBorderSubtle,
    error = RhineDarkDanger,
    onError = RhineDarkCanvas,
    errorContainer = RhineDarkDangerBg,
    onErrorContainer = RhineDarkDanger,
)

/** Signature cut corners of the inverted slabs and the fee sheet. */
val SlabBottomShape = CutCornerShape(bottomEnd = 26.dp)
val SlabTopShape = CutCornerShape(topStart = 26.dp)

val RhineShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

object RhineTheme {
    val colors: RhineColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRhineColors.current
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun LifeAssistantTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    lightStatusIcons: Boolean = darkTheme,
    content: @Composable () -> Unit,
) {
    val rhineColors = if (darkTheme) DarkRhineColors else LightRhineColors
    val colorScheme = if (darkTheme) RhineDarkMaterialScheme else RhineLightMaterialScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !lightStatusIcons
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalRhineColors provides rhineColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = RhineShapes,
            content = content,
        )
    }
}
