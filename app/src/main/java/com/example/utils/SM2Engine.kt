package com.example.utils

import com.example.data.model.CardStatus
import com.example.data.model.ReviewRating
import kotlin.math.roundToInt

data class SM2Result(
    val intervalDays: Int,
    val easeFactor: Float,
    val repetitions: Int,
    val nextReviewTime: Long,
    val status: CardStatus,
    val isFailed: Boolean
)

object SM2Engine {
    /**
     * Rating mapping:
     * AGAIN -> grade 0
     * HARD  -> grade 2
     * GOOD  -> grade 3
     * EASY  -> grade 4
     */
    fun calculate(
        rating: ReviewRating,
        currentEaseFactor: Float,
        currentIntervalDays: Int,
        currentRepetitions: Int,
        now: Long = System.currentTimeMillis()
    ): SM2Result {
        val grade = when (rating) {
            ReviewRating.AGAIN -> 0
            ReviewRating.HARD -> 2
            ReviewRating.GOOD -> 3
            ReviewRating.EASY -> 4
        }

        var repetitions = currentRepetitions
        var intervalDays = currentIntervalDays
        var easeFactor = currentEaseFactor
        val isFailed = grade < 3

        if (grade < 3) { // Again or Hard (Failed/Unsuccessful recall)
            repetitions = 0
            intervalDays = 1
        } else { // Good or Easy
            if (repetitions == 0) {
                intervalDays = 1
            } else if (repetitions == 1) {
                intervalDays = 6
            } else {
                intervalDays = (intervalDays * easeFactor).roundToInt()
            }
            repetitions += 1
        }

        // SM-2 Ease Factor formula:
        // EF' = EF + (0.1 - (5 - grade) * (0.08 + (5 - grade) * 0.02))
        easeFactor = easeFactor + (0.1f - (5 - grade) * (0.08f + (5 - grade) * 0.02f))
        if (easeFactor < 1.3f) easeFactor = 1.3f

        // Calculate next review timestamp (dueDate = now + intervalDays * 1 day)
        val nextReviewTime = now + (intervalDays * 86_400_000L)

        val status = if (repetitions >= 3) CardStatus.LEARNED else CardStatus.IN_PROGRESS

        return SM2Result(
            intervalDays = intervalDays,
            easeFactor = easeFactor,
            repetitions = repetitions,
            nextReviewTime = nextReviewTime,
            status = status,
            isFailed = isFailed
        )
    }
}
