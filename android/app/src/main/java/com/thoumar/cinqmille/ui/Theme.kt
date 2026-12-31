package com.thoumar.cinqmille.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.thoumar.cinqmille.domain.Player
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/** « Feutre de table » : les teintes de app/globals.css et lib/colors.ts. */
object Palette {
    val Felt950 = Color(0xFF06170F)
    val Felt900 = Color(0xFF0A2317)
    val Felt800 = Color(0xFF0F2E1F)
    val Felt600 = Color(0xFF1A4832)
    val Paper = Color(0xFFF1EAD7)
    val PaperLine = Color(0xFFD3C8AC)
    val Ink = Color(0xFF221D15)
    val InkSoft = Color(0xFF6B6151)
    val InkBrick = Color(0xFFB3402F)
    val Cream = Color(0xFFF2EEE2)
    val CreamDim = Color(0xFFA3BBAC)
    val Brass = Color(0xFFD9A441)
    val BrassBright = Color(0xFFF0C76A)
    val Brick = Color(0xFFEA7A6D)
    val Teal = Color(0xFF4FBFAE)

    private val players = listOf(
        Color(0xFFE8B44A), Color(0xFF6FC3E8), Color(0xFF74D69A), Color(0xFFF08A7A),
        Color(0xFFB39AE0), Color(0xFFF2D06B), Color(0xFFEA8FB4), Color(0xFF4FBFAE),
    )

    fun of(player: Player): Color = players[player.colorIndex % players.size]
}

val EmojiChoices = listOf(
    "🐻", "🦊", "🐸", "🦉", "🦁", "🐧", "🐙", "🦄",
    "🐳", "🦖", "🐝", "🦩", "🐺", "🦔", "🐨", "🐼",
    "🦝", "🐢", "🦑", "🦒", "🐡", "🦋", "🐌", "🦜",
)

@Composable
fun CinqMilleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Brass,
            onPrimary = Palette.Felt950,
            background = Palette.Felt900,
            onBackground = Palette.Cream,
            surface = Palette.Felt800,
            onSurface = Palette.Cream,
            onSurfaceVariant = Palette.CreamDim,
            error = Palette.Brick,
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides Palette.Cream, content = content)
    }
}

/** « 4 900 », avec l'espace française des milliers. */
fun Int.points(): String = NumberFormat.getIntegerInstance(Locale.FRANCE).format(this)

fun Int.counted(singular: String): String = "$this $singular${if (this > 1) "s" else ""}"

fun Long.gameDuration(): String {
    val minutes = (this / 60_000.0).roundToInt()
    return if (minutes < 60) "$minutes min" else "${minutes / 60} h ${"%02d".format(minutes % 60)}"
}
