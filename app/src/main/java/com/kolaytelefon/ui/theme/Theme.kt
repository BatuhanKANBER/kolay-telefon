package com.kolaytelefon.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

private val Colors = lightColorScheme(
    primary = Color(0xFF0B57D0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF041E49),
    secondary = Color(0xFF1B7F3B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7F5DD),
    onSecondaryContainer = Color(0xFF00210B),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    surfaceVariant = Color(0xFFF1F0F4),
)

val SuccessGreen = Color(0xFF1B7F3B)
val SuccessContainer = Color(0xFFDDF4E2)

/**
 * Uygulama teması.
 *
 * [maxFontScale]: Telefonun yazı boyutu çok büyütüldüğünde (ör. %200) kendi ekranlarımızın
 * taşmaması için uygulama içindeki yazı ölçeğini sınırlar. Diğer uygulamalar etkilenmez.
 */
@Composable
fun KolayTheme(maxFontScale: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val capped = Density(density.density, density.fontScale.coerceAtMost(maxFontScale))
    CompositionLocalProvider(LocalDensity provides capped) {
        MaterialTheme(colorScheme = Colors, content = content)
    }
}
