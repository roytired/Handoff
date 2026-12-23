package com.handoff.app.spectrum

import com.handoff.app.core.data.SpectrumPair
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.random.Random

/**
 * Pure Kotlin zero-repeat shuffled Spectrum pair queue.
 */
class SpectrumPairQueue(
    pairs: List<SpectrumPair>,
    private val random: Random = Random.Default,
) {
    private val source = pairs.distinctBy { it.id }
    private val queue = ArrayDeque<SpectrumPair>()
    private var lastDeliveredId: String? = null

    init {
        require(source.isNotEmpty()) { "SpectrumPairQueue requires at least one pair." }
        refill()
    }

    fun next(): SpectrumPair {
        if (queue.isEmpty()) refill()
        val item = queue.removeFirst()
        lastDeliveredId = item.id
        return item
    }

    private fun refill() {
        val shuffled = source.shuffled(random).toMutableList()
        if (shuffled.size > 1 && shuffled.first().id == lastDeliveredId) {
            val swapIdx = shuffled.indexOfFirst { it.id != lastDeliveredId }
            if (swapIdx > 0) {
                val tmp = shuffled[0]
                shuffled[0] = shuffled[swapIdx]
                shuffled[swapIdx] = tmp
            }
        }
        queue.addAll(shuffled)
    }
}

/**
 * Pure Kotlin math & scoring engine for Spectrum (zero Android imports).
 *
 * Angle convention on the top semicircle:
 * - 0°   = Far Left (Left Prompt)
 * - 90°  = Straight Up (Neutral center)
 * - 180° = Far Right (Right Prompt)
 */
object SpectrumEngine {
    const val MIN_ANGLE_DEG = 0f
    const val MAX_ANGLE_DEG = 180f
    const val TARGET_MIN_DEG = 18f
    const val TARGET_MAX_DEG = 162f

    const val BAND_4_PTS_HALF_DEG = 6f
    const val BAND_3_PTS_HALF_DEG = 16f
    const val BAND_2_PTS_HALF_DEG = 26f
    const val DETENT_STEP_DEG = 5f

    fun generateTargetAngleDeg(random: Random = Random.Default): Float {
        val span = TARGET_MAX_DEG - TARGET_MIN_DEG
        return TARGET_MIN_DEG + random.nextFloat() * span
    }

    /**
     * Converts pointer offset (dx = x - pivotX, dy = y - pivotY in screen coordinates where +y is down)
     * into a semicircular dial angle clamped strictly to [0°, 180°].
     */
    fun pointerToAngleDeg(dx: Float, dy: Float): Float {
        // Above the pivot: dy <= 0 -> upwardY >= 0.
        if (dy > 0f) {
            return if (dx < 0f) MIN_ANGLE_DEG else MAX_ANGLE_DEG
        }
        // Guard against IEEE-754 -0.0 when dy == 0f (atan2(-0.0, -x) would return -PI instead of +PI)
        val upwardY = if (dy == 0f) 0.0 else (-dy).toDouble()
        val negatedX = if (dx == 0f) 0.0 else (-dx).toDouble()
        val rad = atan2(upwardY, negatedX)
        val deg = (rad * 180.0 / PI).toFloat()
        return deg.coerceIn(MIN_ANGLE_DEG, MAX_ANGLE_DEG)
    }

    fun scoreGuess(targetAngleDeg: Float, guessAngleDeg: Float): Int {
        val diff = abs(targetAngleDeg - guessAngleDeg)
        return when {
            diff <= BAND_4_PTS_HALF_DEG -> 4
            diff <= BAND_3_PTS_HALF_DEG -> 3
            diff <= BAND_2_PTS_HALF_DEG -> 2
            else -> 0
        }
    }

    fun detentStep(angleDeg: Float): Int =
        (angleDeg.coerceIn(MIN_ANGLE_DEG, MAX_ANGLE_DEG) / DETENT_STEP_DEG).toInt()
}
