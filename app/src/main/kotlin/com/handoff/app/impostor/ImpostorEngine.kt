package com.handoff.app.impostor

import com.handoff.app.core.data.WordPack
import kotlin.random.Random

data class ImpostorPlayerRole(
    val playerNumber: Int,
    val isImpostor: Boolean,
)

data class ImpostorRound(
    val secretWord: String,
    val packTitle: String,
    val categoryHintEnabled: Boolean,
    val roles: List<ImpostorPlayerRole>,
    val startingPlayerNumber: Int,
) {
    val impostorNumbers: List<Int>
        get() = roles.filter { it.isImpostor }.map { it.playerNumber }
}

/**
 * Pure Kotlin rules engine for Impostor (zero Android imports).
 */
object ImpostorEngine {
    const val MIN_PLAYERS = 3
    const val MAX_PLAYERS = 12
    const val MIN_IMPOSTORS = 1
    const val MAX_IMPOSTORS = 3
    const val DEFAULT_DISCUSSION_MS = 180_000L

    fun maxImpostorsFor(playerCount: Int): Int {
        val safePlayers = playerCount.coerceIn(MIN_PLAYERS, MAX_PLAYERS)
        return (safePlayers - 1).coerceIn(MIN_IMPOSTORS, MAX_IMPOSTORS)
    }

    fun clampImpostorCount(playerCount: Int, requestedImpostors: Int): Int =
        requestedImpostors.coerceIn(MIN_IMPOSTORS, maxImpostorsFor(playerCount))

    fun createRound(
        playerCount: Int,
        impostorCount: Int,
        candidatePacks: List<WordPack>,
        categoryHintEnabled: Boolean,
        previousWord: String? = null,
        random: Random = Random.Default,
    ): ImpostorRound {
        val safePlayers = playerCount.coerceIn(MIN_PLAYERS, MAX_PLAYERS)
        val safeImpostors = clampImpostorCount(safePlayers, impostorCount)
        val nonEmptyPacks = candidatePacks.filter { it.items.isNotEmpty() }
        require(nonEmptyPacks.isNotEmpty()) { "At least one non-empty WordPack is required." }

        val chosenPack = nonEmptyPacks[random.nextInt(nonEmptyPacks.size)]
        val pool = chosenPack.items.filter { it != previousWord }.ifEmpty { chosenPack.items }
        val secretWord = pool[random.nextInt(pool.size)]

        // Unbiased role assignment via shuffled player indices
        val indices = (0 until safePlayers).shuffled(random)
        val impostorSet = indices.take(safeImpostors).toSet()
        val roles = (0 until safePlayers).map { idx ->
            ImpostorPlayerRole(
                playerNumber = idx + 1,
                isImpostor = idx in impostorSet,
            )
        }
        val startingPlayer = random.nextInt(1, safePlayers + 1)

        return ImpostorRound(
            secretWord = secretWord,
            packTitle = chosenPack.title,
            categoryHintEnabled = categoryHintEnabled,
            roles = roles,
            startingPlayerNumber = startingPlayer,
        )
    }

    fun formatDiscussionTimer(remainingMs: Long): String {
        val clamped = remainingMs.coerceAtLeast(0L)
        val totalSeconds = (clamped + 999L) / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val secStr = if (seconds < 10L) "0$seconds" else "$seconds"
        return "$minutes:$secStr"
    }
}
