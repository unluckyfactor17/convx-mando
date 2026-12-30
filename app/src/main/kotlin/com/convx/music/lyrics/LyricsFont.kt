package com.convx.music.lyrics

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Imported and bundled variable faces are loaded once, away from the UI thread, and reused by every line. */
@OptIn(ExperimentalTextApi::class)
@Composable
fun rememberLyricsFont(selection: String): FontFamily {
    val context = LocalContext.current
    val family by produceState<FontFamily>(FontFamily.Default, selection) {
        value = when (selection) {
            "google_sans_flex" -> withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open("fonts/google_sans_flex.ttf").close()
                    FontFamily(
                        listOf(200, 300, 400, 500, 600, 700, 800).map { weightValue ->
                            Font(
                                path = "fonts/google_sans_flex.ttf",
                                assetManager = context.assets,
                                weight = FontWeight(weightValue),
                                variationSettings = FontVariation.Settings(
                                    FontVariation.weight(weightValue),
                                ),
                            )
                        },
                    )
                }.getOrDefault(FontFamily.Default)
            }
            "serif" -> FontFamily.Serif
            "monospace" -> FontFamily.Monospace
            "rounded" -> FontFamily(Typeface.create("sans-serif-rounded", Typeface.NORMAL))
            else -> if (selection.startsWith("custom-")) withContext(Dispatchers.IO) {
                runCatching {
                    require(selection.matches(Regex("custom-\\d+\\.font")))
                    FontFamily(Typeface.createFromFile(context.filesDir.resolve("lyrics-fonts").resolve(selection)))
                }.getOrDefault(FontFamily.Default)
            } else FontFamily.Default
        }
    }
    return family
}
