/**
 * Convx Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.convx.music.lyrics.bitchord

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Lyrics from LastWaveLyricsAPI (`https://clashgram.org/v1/lyrics`), supporting
 * genuine word-level timestamps (`lines[].words`) and line-synced fallback.
 */
object LastWaveLyrics {

    private const val BASE = "https://clashgram.org/v1/lyrics"
    private const val AGENT = "Convx (https://github.com/cosmictaserdev-creator/Convx)"

    private val json = Json { ignoreUnknownKeys = true }

    private val leadingVoiceTag = Regex(
        """^(?:[\[\(\{<]?\s*[vV]\d{1,2}\s*[\]\)\}>]?\s*[:\-–—]\s*|[\[\(\{<]\s*[vV]\d{1,2}\s*[\]\)\}>]\s*|voice\s*\d{1,2}\s*[:\-–—]\s*)""",
        RegexOption.IGNORE_CASE,
    )
    private val inlineVoiceTag = Regex(
        """(\s)(?:[\[\(\{<]\s*[vV]\d{1,2}\s*[\]\)\}>]\s*|[vV]\d{1,2}\s*[:\-–—]\s*|voice\s*\d{1,2}\s*[:\-–—]\s*)""",
        RegexOption.IGNORE_CASE,
    )
    private val closingVoiceTag = Regex("""</?v[^>]*>""", RegexOption.IGNORE_CASE)
    private val multiSpace = Regex("""[ \t]{2,}""")

    /** Word- or line-synced lyrics for a track, or null when unavailable. */
    suspend fun lyrics(title: String, artist: String, durationMs: Long): List<LyricLine>? =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.trim()
            val cleanArtist = artist.trim()
            if (cleanTitle.isEmpty()) return@withContext null

            val seconds = (durationMs / 1000L).takeIf { it > 0L }
            val url = BASE.toHttpUrl().newBuilder()
                .addQueryParameter("title", cleanTitle)
                .apply {
                    if (cleanArtist.isNotEmpty()) addQueryParameter("artist", cleanArtist)
                    if (seconds != null) addQueryParameter("duration", seconds.toString())
                }
                .build()

            val body = providerGet(url.toString(), mapOf("User-Agent" to AGENT)) ?: return@withContext null
            parseResponse(body)?.takeIf { it.isNotEmpty() }
        }

    internal fun parseResponse(body: String): List<LyricLine>? {
        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
        val arr = root["lines"] as? JsonArray ?: return null
        val out = ArrayList<LyricLine>(arr.size)
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val start = obj["start"]?.jsonPrimitive?.longOrNull ?: continue
            val end = obj["end"]?.jsonPrimitive?.longOrNull
            val wordsArr = obj["words"] as? JsonArray
            val words = wordsArr?.mapNotNull { wEl ->
                val wObj = wEl as? JsonObject ?: return@mapNotNull null
                val raw = wObj["text"]?.jsonPrimitive?.contentOrNull?.trim() ?: return@mapNotNull null
                val wText = stripVoiceMarkers(raw)
                val ws = wObj["start"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                val we = wObj["end"]?.jsonPrimitive?.longOrNull ?: (ws + 200L)
                if (wText.isEmpty()) null else LyricWord(ws, maxOf(ws, we), wText)
            }.orEmpty()
            val rawLine = obj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
                .ifBlank { words.joinToString(" ") { it.text } }
            val text = stripVoiceMarkers(rawLine)
            if (text.isEmpty()) continue
            out.add(
                LyricLine(
                    timeMs = start,
                    text = text,
                    words = words,
                    sungUntilMs = end?.takeIf { it >= start },
                ),
            )
        }
        return out.sortedBy { it.timeMs }.takeIf { it.isNotEmpty() }
    }

    private fun stripVoiceMarkers(input: String): String {
        var cleaned = closingVoiceTag.replace(input, "").trim()
        while (true) {
            val next = leadingVoiceTag.replaceFirst(cleaned.trim(), "")
            if (next == cleaned || next.isEmpty()) {
                cleaned = next
                break
            }
            cleaned = next
        }
        return multiSpace.replace(inlineVoiceTag.replace(cleaned, "$1"), " ").trim()
    }
}
