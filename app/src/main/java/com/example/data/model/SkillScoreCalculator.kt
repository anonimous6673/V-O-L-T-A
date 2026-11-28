package com.example.data.model

import kotlin.math.roundToInt

data class SkillScoreBreakdown(
    val score: Int,
    val level: SkillLevel,
    val baseTrustPoints: Int,
    val ratingPoints: Int,
    val volumePoints: Int,
    val completionRatePoints: Int,
    val punctualityPoints: Int,
    val profileQualityPoints: Int,
    val completionRatePercent: Int,
    val punctualityPercent: Int,
    val averageRating: Double,
    val completedOrders: Int,
    val progressToNextLevel: Float
)

object SkillScoreCalculator {
    /**
     * Transparent, auditable, non-purchasable SkillScore engine (0..1000).
     * Newcomers start with a fair baseline (100 pts) and profile completeness bonus (up to +100 pts),
     * avoiding harsh penalties just for starting recently.
     */
    fun calculate(
        profile: UserProfile,
        providerOrders: List<ServiceOrder>,
        providerReviews: List<ServiceReview>,
        portfolioCount: Int
    ): SkillScoreBreakdown {
        val completedOrders = providerOrders.count { it.status == OrderStatus.COMPLETED.name }
        val cancelledOrRejectedByProvider = providerOrders.count { it.status == OrderStatus.REJECTED.name }
        val totalResolved = completedOrders + cancelledOrRejectedByProvider

        // Newcomers without resolved orders yet maintain a fair 100% baseline
        val completionRate = if (totalResolved == 0) 100 else ((completedOrders * 100.0) / totalResolved).roundToInt().coerceIn(0, 100)

        val validReviews = providerReviews.filter { !it.reported }
        val avgRating = if (validReviews.isEmpty()) 0.0 else validReviews.map { it.overallRating }.average()
        val avgPunctuality = if (validReviews.isEmpty()) 5.0 else validReviews.map { it.punctualityRating }.average()
        val punctualityPercent = ((avgPunctuality / 5.0) * 100.0).roundToInt().coerceIn(0, 100)

        // 1. Base starting fairness points (100 pts)
        val baseTrustPoints = 100

        // 2. Profile & portfolio completeness (up to 100 pts)
        var profileQualityPoints = 0
        if (!profile.bio.isNullOrBlank()) profileQualityPoints += 25
        if (profile.skills.isNotEmpty()) profileQualityPoints += 25
        if (profile.categories.isNotEmpty()) profileQualityPoints += 20
        if (portfolioCount > 0) profileQualityPoints += 20
        if (profile.verified) profileQualityPoints += 10

        // 3. Reviews quality & communication (up to 350 pts; proportional confidence ramp)
        val ratingPoints = if (validReviews.isEmpty()) {
            0
        } else {
            val confidence = (validReviews.size.coerceAtMost(5) / 5.0)
            ((avgRating / 5.0) * 350.0 * (0.5 + 0.5 * confidence)).roundToInt()
        }

        // 4. Completed orders experience (up to 250 pts)
        val volumePoints = (completedOrders * 25).coerceAtMost(250)

        // 5. Completion rate & punctuality (up to 200 pts total)
        val completionRatePoints = if (totalResolved == 0) 50 else ((completionRate / 100.0) * 100.0).roundToInt()
        val punctualityPoints = if (validReviews.isEmpty()) 50 else ((punctualityPercent / 100.0) * 100.0).roundToInt()

        val totalScore = (baseTrustPoints + profileQualityPoints + ratingPoints + volumePoints + completionRatePoints + punctualityPoints)
            .coerceIn(0, 1000)
        val level = SkillLevel.fromScore(totalScore)

        val progress = level.nextThreshold?.let { next ->
            val span = (next - level.minScore).coerceAtLeast(1)
            ((totalScore - level.minScore).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        } ?: 1f

        return SkillScoreBreakdown(
            score = totalScore,
            level = level,
            baseTrustPoints = baseTrustPoints,
            ratingPoints = ratingPoints,
            volumePoints = volumePoints,
            completionRatePoints = completionRatePoints,
            punctualityPoints = punctualityPoints,
            profileQualityPoints = profileQualityPoints,
            completionRatePercent = completionRate,
            punctualityPercent = punctualityPercent,
            averageRating = avgRating,
            completedOrders = completedOrders,
            progressToNextLevel = progress
        )
    }
}
