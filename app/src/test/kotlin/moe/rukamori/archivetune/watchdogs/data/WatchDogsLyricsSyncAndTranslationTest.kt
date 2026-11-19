package moe.rukamori.archivetune.watchdogs.data

import com.google.common.collect.ImmutableList
import moe.rukamori.archivetune.ai.AiLyricsDocumentParser
import moe.rukamori.archivetune.lyrics.LyricsLineAlignment
import moe.rukamori.archivetune.lyrics.LyricsRenderingPreferences
import moe.rukamori.archivetune.lyrics.LyricsRomanizationPreferences
import moe.rukamori.archivetune.lyrics.LyricsSourceFormat
import moe.rukamori.archivetune.lyrics.LyricsSyncType
import moe.rukamori.archivetune.lyrics.LyricsTextDirection
import moe.rukamori.archivetune.lyrics.LyricsUtils
import moe.rukamori.archivetune.lyrics.PreparedLyrics
import moe.rukamori.archivetune.lyrics.PreparedLyricsLine
import moe.rukamori.archivetune.lyrics.PreparedLyricsTrack
import moe.rukamori.archivetune.lyrics.PreparedLyricsWord
import moe.rukamori.archivetune.watchdogs.ui.screens.computeSyllableProgress
import moe.rukamori.archivetune.watchdogs.ui.toWatchDogsLyricLines
import moe.rukamori.archivetune.watchdogs.ui.parseWatchDogsLyricsLines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchDogsLyricsSyncAndTranslationTest {
    @Test
    fun parseWatchDogsLyricsLines_preservesEnhancedLrcSyllableTimingsAndTranslation() {
        val raw = """
            [00:10.00]<00:10.00>Hel<00:10.40>lo <00:10.80>world
            [00:10.00]Hola mundo
        """.trimIndent()

        val lines = parseWatchDogsLyricsLines(raw)
        assertEquals(1, lines.size)
        val line = lines.first()
        assertEquals(10_000L, line.timestampMs)
        assertEquals("Hello world", line.text)
        assertEquals("Hola mundo", line.translation)
        assertTrue(line.words.size >= 3)
        assertEquals("Hel", line.words[0].text)
        assertEquals(10_000L, line.words[0].startMs)
        assertEquals(10_400L, line.words[0].endMs)
    }

    @Test
    fun aiLyricsDocumentParser_stripsInlineWordTimingsFromEnhancedLrcAndPreservesSyllablesOnRebuild() {
        val raw = "[00:10.00]<00:10.00>Hel<00:10.40>lo <00:10.80>world"
        val doc = AiLyricsDocumentParser.parse(raw)
        assertEquals(1, doc.segments.size)
        assertEquals("Hello world", doc.segments[0].text)

        val rebuilt = doc.rebuild(mapOf(0 to "Hola mundo"))
        val lines = parseWatchDogsLyricsLines(rebuilt)
        assertEquals(1, lines.size)
        assertEquals("Hello world", lines[0].text)
        assertEquals("Hola mundo", lines[0].translation)
        assertTrue(lines[0].words.isNotEmpty())
        assertEquals(10_000L, lines[0].words[0].startMs)
    }

    @Test
    fun qrcWithTranslatedLine_preservesSyllableWordsAndTranslation() {
        val raw = """
            [1000,1600]Hel(1000,400,0)lo (1400,550,0)world(1950,650,0)
            [1000,1600]Hola mundo
        """.trimIndent()

        val entries = LyricsUtils.parseLyrics(raw)
        assertEquals(1, entries.size)
        assertEquals("Hola mundo", entries[0].providerTranslationText)
        assertEquals(3, entries[0].words?.size)

        val wdLines = parseWatchDogsLyricsLines(raw)
        assertEquals(1, wdLines.size)
        assertEquals("Hola mundo", wdLines[0].translation)
        assertEquals(3, wdLines[0].words.size)
    }

    @Test
    fun parseWatchDogsLyricsLines_preservesTtmlWordsAndTranslations() {
        val ttml = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:ttm="http://www.w3.org/ns/ttml#metadata">
              <head>
                <metadata>
                  <translation data-archivetune="translation">
                    <text for="L1">Buenos dias</text>
                  </translation>
                </metadata>
              </head>
              <body>
                <div>
                  <p begin="00:01.000" end="00:03.000" key="L1"><span begin="00:01.000" end="00:02.000">Good </span><span begin="00:02.000" end="00:03.000">morning</span></p>
                </div>
              </body>
            </tt>
        """.trimIndent()

        val lines = parseWatchDogsLyricsLines(ttml)
        assertEquals(1, lines.size)
        assertEquals("Good morning", lines[0].text)
        assertEquals("Buenos dias", lines[0].translation)
        assertTrue(lines[0].isTtml)
        assertEquals(2, lines[0].words.size)
        assertEquals(1_000L, lines[0].words[0].startMs)
        assertEquals(2_000L, lines[0].words[0].endMs)
    }

    @Test
    fun preparedLyricsToWatchDogsLyricLines_respectsShowTranslationsAndWordTimings() {
        val baseLine = PreparedLyricsLine(
            id = "1",
            startMs = 1_000L,
            endMs = 3_000L,
            text = "Hello world",
            alignment = LyricsLineAlignment.START,
            direction = LyricsTextDirection.LTR,
            main = PreparedLyricsTrack(
                text = "Hello world",
                language = "en",
                words = ImmutableList.of(
                    PreparedLyricsWord("Hello ", 1_000L, 2_000L),
                    PreparedLyricsWord("world", 2_000L, 3_000L),
                ),
            ),
            backgrounds = ImmutableList.of(),
            translation = "Hola mundo",
            romanizedText = null,
            phonetics = ImmutableList.of(),
            isInstrumental = false,
        )
        val prefsShown = LyricsRenderingPreferences(
            clickEnabled = true,
            scrollEnabled = true,
            textSizeSp = 24f,
            lineSpacing = 1.3f,
            lineBlurEnabled = true,
            v2BounceFactor = 1f,
            v2GlowFactor = 1f,
            v2FillTransitionWidthDp = 8f,
            v2LrcBounceEnabled = true,
            romanization = LyricsRomanizationPreferences(false, false, false, false, false),
            showTranslations = true,
        )
        val shown = PreparedLyrics(
            sourceFormat = LyricsSourceFormat.TTML,
            syncType = LyricsSyncType.WORD,
            lines = ImmutableList.of(baseLine),
            preferences = prefsShown,
        ).toWatchDogsLyricLines()

        assertEquals(1, shown.size)
        assertEquals("Hola mundo", shown[0].translation)
        assertEquals(2, shown[0].words.size)

        val hidden = PreparedLyrics(
            sourceFormat = LyricsSourceFormat.TTML,
            syncType = LyricsSyncType.WORD,
            lines = ImmutableList.of(baseLine),
            preferences = prefsShown.copy(showTranslations = false),
        ).toWatchDogsLyricLines()

        assertNull(hidden[0].translation)
        assertEquals(2, hidden[0].words.size)
    }

    @Test
    fun computeSyllableProgress_clampsAndInterpolatesLinearly() {
        assertEquals(0f, computeSyllableProgress(positionMs = 500L, startMs = 1_000L, endMs = 2_000L), 0.001f)
        assertEquals(0f, computeSyllableProgress(positionMs = 1_000L, startMs = 1_000L, endMs = 2_000L), 0.001f)
        assertEquals(0.5f, computeSyllableProgress(positionMs = 1_500L, startMs = 1_000L, endMs = 2_000L), 0.001f)
        assertEquals(1f, computeSyllableProgress(positionMs = 2_000L, startMs = 1_000L, endMs = 2_000L), 0.001f)
        assertEquals(1f, computeSyllableProgress(positionMs = 2_500L, startMs = 1_000L, endMs = 2_000L), 0.001f)
        assertEquals(1f, computeSyllableProgress(positionMs = 1_000L, startMs = 1_000L, endMs = 1_000L), 0.001f)
    }
}
