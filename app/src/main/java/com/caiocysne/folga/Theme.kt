package com.caiocysne.folga

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Paleta Folga
val Cobalto = Color(0xFF1F3BFF)
val Lima = Color(0xFFC8F031)
val LimaTinta = Color(0xFF1B2400)
val Tangerina = Color(0xFFFF8A1F)
val TangerinaTinta = Color(0xFF3A1A00)
val Coral = Color(0xFFFF4B5C)
val Grafite = Color(0xFF12141C)
val Nevoa = Color(0xFFF3F4F8)
val Branco = Color(0xFFFFFFFF)

/** Cores que mudam entre modo claro e escuro. */
data class Paleta(
    val fundo: Color,
    val superficie: Color,
    val superficie2: Color,
    val tinta: Color,
    val suave: Color,
    val linha: Color,
    val azulTexto: Color,
    val vermelhoTexto: Color,
    val azulClaro: Color,
)

val PaletaClara = Paleta(
    fundo = Nevoa,
    superficie = Branco,
    superficie2 = Nevoa,
    tinta = Grafite,
    suave = Color(0xFF5A5F73),
    linha = Color(0xFFE3E5EC),
    azulTexto = Cobalto,
    vermelhoTexto = Color(0xFFE5303F),
    azulClaro = Color(0xFFE2E6FF),
)

val PaletaEscura = Paleta(
    fundo = Grafite,
    superficie = Color(0xFF1A1D28),
    superficie2 = Color(0xFF262A38),
    tinta = Nevoa,
    suave = Color(0xFFA8ADC2),
    linha = Color(0xFF2A2E3D),
    azulTexto = Color(0xFF8C9BFF),
    vermelhoTexto = Color(0xFFFF6B78),
    azulClaro = Color(0xFF252C5C),
)

val LocalPaleta = staticCompositionLocalOf { PaletaClara }

@Composable
fun FolgaTheme(content: @Composable () -> Unit) {
    val escuro = isSystemInDarkTheme()
    val p = if (escuro) PaletaEscura else PaletaClara
    val scheme = if (escuro) {
        darkColorScheme(
            primary = p.azulTexto,
            onPrimary = Grafite,
            secondary = Lima,
            onSecondary = LimaTinta,
            background = p.fundo,
            onBackground = p.tinta,
            surface = p.superficie,
            onSurface = p.tinta,
            onSurfaceVariant = p.suave,
            surfaceContainerHigh = p.superficie,
            outline = p.linha,
            error = Coral,
        )
    } else {
        lightColorScheme(
            primary = Cobalto,
            onPrimary = Branco,
            secondary = Lima,
            onSecondary = LimaTinta,
            background = p.fundo,
            onBackground = p.tinta,
            surface = p.superficie,
            onSurface = p.tinta,
            onSurfaceVariant = p.suave,
            surfaceContainerHigh = p.superficie,
            outline = p.linha,
            error = Coral,
        )
    }
    CompositionLocalProvider(LocalPaleta provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
