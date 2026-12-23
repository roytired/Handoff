package com.handoff.app.core.data

import com.handoff.app.core.data.banks.ForeheadBank
import com.handoff.app.core.data.banks.ImpostorBank
import com.handoff.app.core.data.banks.RapidFireBank
import com.handoff.app.core.data.banks.SpectrumBank

class WordRepository(
    private val preferencesRepository: PreferencesRepository? = null,
) {
    val builtInRapidFireCategories: List<RapidFireCategory> = RapidFireBank.allBuiltIn
    val impostorPacks: List<WordPack> = ImpostorBank.allPacks
    val foreheadPacks: List<WordPack> = ForeheadBank.allPacks
    val spectrumPairs: List<SpectrumPair> = SpectrumBank.allPairs

    fun rapidFireCategoriesWithCustom(customNames: List<String>): List<RapidFireCategory> {
        val customItems = customNames
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .mapIndexed { index, name ->
                RapidFireCategory(
                    id = "custom_${index}_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                    title = name,
                    tag = ContentTag.CUSTOM,
                )
            }
        return customItems + builtInRapidFireCategories
    }

    fun currentRapidFireCategories(): List<RapidFireCategory> =
        rapidFireCategoriesWithCustom(preferencesRepository?.preferences?.value?.customCategories.orEmpty())

    fun addCustomCategory(name: String): Boolean =
        preferencesRepository?.addCustomCategory(name) ?: false

    fun removeCustomCategory(name: String) {
        preferencesRepository?.removeCustomCategory(name)
    }

    fun filterSpectrumPairs(filter: ContentFilter): List<SpectrumPair> = when (filter) {
        ContentFilter.ALL -> spectrumPairs
        ContentFilter.CLASSIC -> spectrumPairs.filter { it.tag == ContentTag.CLASSIC }
        ContentFilter.UNIQUE -> spectrumPairs.filter { it.tag == ContentTag.UNIQUE }
    }
}
