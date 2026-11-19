package moe.rukamori.archivetune.watchdogs.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LrcParserTest {
    @Test
    fun parse_supportsTwoDigitThreeDigitAndMultiTimestampLinesSorted() {
        val raw = """
            [ti:Play N Go]
            [00:12.50]First line
            [00:05.125][00:25.00]Repeated chorus
            [01:02.00]Final verse
        """.trimIndent()

        val lines = LrcParser.parse(raw)
        assertEquals(4, lines.size)
        assertEquals(5_125L, lines[0].timestampMs)
        assertEquals("Repeated chorus", lines[0].text)
        assertEquals(12_500L, lines[1].timestampMs)
        assertEquals("First line", lines[1].text)
        assertEquals(25_000L, lines[2].timestampMs)
        assertEquals("Repeated chorus", lines[2].text)
        assertEquals(62_000L, lines[3].timestampMs)
        assertEquals("Final verse", lines[3].text)
    }

    @Test
    fun parse_andStripFormatting_removesMarkdownInlineTimingsAndHtmlTags() {
        val raw = """
            ```lrc
            [00:01.00]<00:01.00>**Bold** *chorus* [link](https://example.com)
            [00:04:50]<span>Clean &amp; clear</span> `note`
            ```
        """.trimIndent()

        val lines = LrcParser.parse(raw)
        assertEquals(2, lines.size)
        assertEquals("Bold chorus link", lines[0].text)
        assertEquals(4_500L, lines[1].timestampMs)
        assertEquals("Clean & clear note", lines[1].text)
        assertEquals("Heading", LrcParser.stripFormatting("## _Heading_"))
    }

    @Test
    fun findActiveIndex_usesBoundaryTimestampsAndLeadMsCorrectly() {
        val lines = listOf(
            LyricLine(5_000L, "Line A"),
            LyricLine(10_000L, "Line B"),
            LyricLine(15_000L, "Line C"),
        )
        assertEquals(-1, LrcParser.findActiveIndex(lines, 4_999L))
        assertEquals(0, LrcParser.findActiveIndex(lines, 5_000L))
        assertEquals(0, LrcParser.findActiveIndex(lines, 9_999L))
        assertEquals(1, LrcParser.findActiveIndex(lines, 10_000L))
        assertEquals(2, LrcParser.findActiveIndex(lines, 99_000L))

        // With 300ms lead, line A activates at 4_700ms and line B at 9_700ms.
        assertEquals(-1, LrcParser.findActiveIndex(lines, 4_699L, leadMs = 300L))
        assertEquals(0, LrcParser.findActiveIndex(lines, 4_700L, leadMs = 300L))
        assertEquals(1, LrcParser.findActiveIndex(lines, 9_700L, leadMs = 300L))

        val plainLines = listOf(
            LyricLine(-1L, "Plain verse 1", isSynced = false),
            LyricLine(-1L, "Plain verse 2", isSynced = false),
        )
        assertEquals(-1, LrcParser.findActiveIndex(plainLines, 10_000L, leadMs = 300L))
    }
}
