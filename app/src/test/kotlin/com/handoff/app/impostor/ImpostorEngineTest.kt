package com.handoff.app.impostor

import com.handoff.app.core.data.banks.ImpostorBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ImpostorEngineTest {

    @Test
    fun createRoundAssignsExactImpostorCountAndValidStarter() {
        val round = ImpostorEngine.createRound(
            playerCount = 7,
            impostorCount = 2,
            candidatePacks = ImpostorBank.allPacks,
            categoryHintEnabled = true,
            random = Random(123),
        )
        assertEquals(7, round.roles.size)
        assertEquals(2, round.impostorNumbers.size)
        assertTrue(round.startingPlayerNumber in 1..7)
        assertTrue(round.secretWord.isNotBlank())
        assertTrue(round.packTitle.isNotBlank())
    }

    @Test
    fun impostorCountIsClampedBelowPlayerCountAndWithinOneToThree() {
        assertEquals(2, ImpostorEngine.maxImpostorsFor(3))
        assertEquals(3, ImpostorEngine.maxImpostorsFor(4))
        assertEquals(3, ImpostorEngine.maxImpostorsFor(12))
        assertEquals(2, ImpostorEngine.clampImpostorCount(playerCount = 3, requestedImpostors = 3))
        assertEquals(1, ImpostorEngine.clampImpostorCount(playerCount = 5, requestedImpostors = 0))
    }

    @Test
    fun createRoundAvoidsRepeatingPreviousWordWhenPossible() {
        val singlePack = listOf(ImpostorBank.classicPacks.first())
        val firstWord = singlePack.first().items.first()
        repeat(20) { seed ->
            val round = ImpostorEngine.createRound(
                playerCount = 4,
                impostorCount = 1,
                candidatePacks = singlePack,
                categoryHintEnabled = false,
                previousWord = firstWord,
                random = Random(seed),
            )
            assertNotEquals(firstWord, round.secretWord)
        }
    }

    @Test
    fun discussionTimerFormatsMinutesAndSecondsCleanly() {
        assertEquals("3:00", ImpostorEngine.formatDiscussionTimer(180_000L))
        assertEquals("0:09", ImpostorEngine.formatDiscussionTimer(8_100L))
        assertEquals("0:00", ImpostorEngine.formatDiscussionTimer(0L))
    }
}
