package com.handoff.app.core

import com.handoff.app.core.data.ContentFilter
import com.handoff.app.core.data.ContentTag
import com.handoff.app.core.data.WordRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordRepositoryTest {
    private val repository = WordRepository()

    @Test
    fun rapidFirePoolMeetsCountsAndUniqueness() {
        val categories = repository.builtInRapidFireCategories
        val classic = categories.filter { it.tag == ContentTag.CLASSIC }
        val unique = categories.filter { it.tag == ContentTag.UNIQUE }

        assertTrue("Expected >= 36 categories, got ${categories.size}", categories.size >= 36)
        assertEquals(16, classic.size)
        assertEquals(20, unique.size)
        assertEquals(categories.size, categories.map { it.id }.distinct().size)
        assertEquals(categories.size, categories.map { it.title.lowercase() }.distinct().size)
        assertTrue(categories.all { it.title.isNotBlank() })
    }

    @Test
    fun customCategoriesPrependWithoutCaseInsensitiveDuplicates() {
        val merged = repository.rapidFireCategoriesWithCustom(
            listOf("  Board Games  ", "board games", "90s Sitcoms", ""),
        )
        assertEquals(ContentTag.CUSTOM, merged[0].tag)
        assertEquals("Board Games", merged[0].title)
        assertEquals("90s Sitcoms", merged[1].title)
        assertEquals(repository.builtInRapidFireCategories.size + 2, merged.size)
    }

    @Test
    fun customCategoriesDeduplicateLocaleSafelyAndKeepStableIdsOnDeletion() {
        val deduped = repository.rapidFireCategoriesWithCustom(listOf("ICE CREAM", "ice cream"))
            .filter { it.tag == ContentTag.CUSTOM }
        assertEquals(1, deduped.size)

        val punctuationDistinct = repository.rapidFireCategoriesWithCustom(listOf("C++", "C#"))
            .filter { it.tag == ContentTag.CUSTOM }
        assertEquals(2, punctuationDistinct.size)
        assertEquals(2, punctuationDistinct.map { it.id }.distinct().size)

        val beforeDelete = repository.rapidFireCategoriesWithCustom(listOf("Alpha", "Beta", "Gamma"))
            .filter { it.tag == ContentTag.CUSTOM }
            .associate { it.title to it.id }
        val afterDelete = repository.rapidFireCategoriesWithCustom(listOf("Beta", "Gamma"))
            .filter { it.tag == ContentTag.CUSTOM }
            .associate { it.title to it.id }

        assertEquals(beforeDelete["Beta"], afterDelete["Beta"])
        assertEquals(beforeDelete["Gamma"], afterDelete["Gamma"])
    }

    @Test
    fun impostorPacksMeetCountsAndUniqueness() {
        val packs = repository.impostorPacks
        assertEquals(12, packs.size)
        assertEquals(6, packs.count { it.tag == ContentTag.CLASSIC })
        assertEquals(6, packs.count { it.tag == ContentTag.UNIQUE })
        assertEquals(12, packs.map { it.id }.distinct().size)

        var totalWords = 0
        packs.forEach { pack ->
            assertTrue("Pack ${pack.title} has < 25 words (${pack.items.size})", pack.items.size >= 25)
            assertEquals(
                "Duplicate word inside Impostor pack ${pack.title}",
                pack.items.size,
                pack.items.map { it.trim().lowercase() }.distinct().size,
            )
            assertTrue(pack.items.all { it.isNotBlank() })
            totalWords += pack.items.size
        }
        assertTrue("Expected >= 300 Impostor words, got $totalWords", totalWords >= 300)
    }

    @Test
    fun foreheadPacksMeetCountsAndUniqueness() {
        val packs = repository.foreheadPacks
        assertEquals(12, packs.size)
        assertEquals(6, packs.count { it.tag == ContentTag.CLASSIC })
        assertEquals(6, packs.count { it.tag == ContentTag.UNIQUE })
        assertEquals(12, packs.map { it.id }.distinct().size)

        var totalPrompts = 0
        packs.forEach { pack ->
            assertTrue("Pack ${pack.title} has < 30 prompts (${pack.items.size})", pack.items.size >= 30)
            assertEquals(
                "Duplicate prompt inside Forehead pack ${pack.title}",
                pack.items.size,
                pack.items.map { it.trim().lowercase() }.distinct().size,
            )
            assertTrue(pack.items.all { it.isNotBlank() })
            totalPrompts += pack.items.size
        }
        assertTrue("Expected >= 360 Forehead prompts, got $totalPrompts", totalPrompts >= 360)
    }

    @Test
    fun spectrumPairsMeetCountsFiltersAndUniqueness() {
        val pairs = repository.spectrumPairs
        assertTrue("Expected >= 80 Spectrum pairs, got ${pairs.size}", pairs.size >= 80)
        assertEquals(pairs.size, pairs.map { it.id }.distinct().size)
        assertEquals(
            pairs.size,
            pairs.map { "${it.leftLabel.lowercase()}|${it.rightLabel.lowercase()}" }.distinct().size,
        )
        assertTrue(pairs.all { it.leftLabel.isNotBlank() && it.rightLabel.isNotBlank() })
        assertTrue(repository.filterSpectrumPairs(ContentFilter.CLASSIC).isNotEmpty())
        assertTrue(repository.filterSpectrumPairs(ContentFilter.UNIQUE).isNotEmpty())
        assertEquals(
            pairs.size,
            repository.filterSpectrumPairs(ContentFilter.CLASSIC).size +
                repository.filterSpectrumPairs(ContentFilter.UNIQUE).size,
        )
    }
}
