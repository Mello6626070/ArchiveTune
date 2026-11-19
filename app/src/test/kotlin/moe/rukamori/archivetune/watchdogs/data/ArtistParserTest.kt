package moe.rukamori.archivetune.watchdogs.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistParserTest {

    @Test
    fun returnsSingleArtistWhenNoDelimitersPresent() {
        val result = ArtistParser.parse("Daft Punk")
        assertEquals(listOf("Daft Punk"), result)
    }

    @Test
    fun splitsOnSemicolonSlashCommaAndAmpersand() {
        assertEquals(listOf("Artist A", "Artist B"), ArtistParser.parse("Artist A; Artist B"))
        assertEquals(listOf("Artist A", "Artist B"), ArtistParser.parse("Artist A / Artist B"))
        assertEquals(listOf("Artist A", "Artist B"), ArtistParser.parse("Artist A, Artist B"))
        assertEquals(listOf("Artist A", "Artist B"), ArtistParser.parse("Artist A & Artist B"))
        assertEquals(listOf("Artist A", "Artist B"), ArtistParser.parse("Artist A + Artist B"))
    }

    @Test
    fun splitsOnFeaturedCreditKeywords() {
        assertEquals(listOf("Daft Punk", "Pharrell Williams"), ArtistParser.parse("Daft Punk feat. Pharrell Williams"))
        assertEquals(listOf("Daft Punk", "Pharrell Williams"), ArtistParser.parse("Daft Punk feat Pharrell Williams"))
        assertEquals(listOf("Artist", "Guest"), ArtistParser.parse("Artist ft. Guest"))
        assertEquals(listOf("Artist", "Guest"), ArtistParser.parse("Artist ft Guest"))
        assertEquals(listOf("Artist", "Guest"), ArtistParser.parse("Artist featuring Guest"))
        assertEquals(listOf("Artist", "Rival"), ArtistParser.parse("Artist vs. Rival"))
        assertEquals(listOf("Artist", "Rival"), ArtistParser.parse("Artist vs Rival"))
        assertEquals(listOf("Artist", "Rival"), ArtistParser.parse("Artist versus Rival"))
    }

    @Test
    fun extractsFeaturedArtistInsideParenthesesOrBrackets() {
        assertEquals(listOf("Main Artist", "Guest"), ArtistParser.parse("Main Artist (feat. Guest)"))
        assertEquals(listOf("Main Artist", "Guest"), ArtistParser.parse("Main Artist [ft. Guest]"))
        assertEquals(listOf("Main Artist", "Guest 1", "Guest 2"), ArtistParser.parse("Main Artist (feat. Guest 1 & Guest 2)"))
        assertEquals(listOf("The Who (Live)"), ArtistParser.parse("The Who (Live)"))
    }

    @Test
    fun preservesProtectedBandNames() {
        assertEquals(listOf("AC/DC"), ArtistParser.parse("AC/DC"))
        assertEquals(listOf("AC/DC", "Axl Rose"), ArtistParser.parse("AC/DC feat. Axl Rose"))
        assertEquals(listOf("AC/DC", "Slash"), ArtistParser.parse("AC/DC & Slash"))
        assertEquals(listOf("Shirebound & Busking"), ArtistParser.parse("Shirebound & Busking"))
        assertEquals(listOf("Shirebound & Busking", "Coeli"), ArtistParser.parse("Shirebound & Busking feat. Coeli"))
        assertEquals(listOf("Simon & Garfunkel"), ArtistParser.parse("Simon & Garfunkel"))
        assertEquals(listOf("Florence + The Machine"), ArtistParser.parse("Florence + The Machine"))
    }

    @Test
    fun handlesComplexChainedCollaborators() {
        val input = "Daft Punk feat. Pharrell Williams & Nile Rodgers"
        val expected = listOf("Daft Punk", "Pharrell Williams", "Nile Rodgers")
        assertEquals(expected, ArtistParser.parse(input))
    }

    @Test
    fun handlesEmptyBlankAndUnknownValues() {
        assertEquals(listOf("Unknown Artist"), ArtistParser.parse(""))
        assertEquals(listOf("Unknown Artist"), ArtistParser.parse("   "))
        assertEquals(listOf("Unknown Artist"), ArtistParser.parse("<unknown>"))
        assertEquals(listOf("Unknown Artist"), ArtistParser.parse("Unknown Artist"))
    }

    @Test
    fun deduplicatesAndTrimsEntries() {
        assertEquals(listOf("Artist A"), ArtistParser.parse("Artist A & Artist A"))
        assertEquals(listOf("Artist A", "Artist B"), ArtistParser.parse("  Artist A  ;   Artist B   "))
    }
}
