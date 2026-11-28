package com.example

import com.example.data.model.OrderStatus
import com.example.data.model.PlanTier
import com.example.data.model.ServiceOrder
import com.example.data.model.ServiceReview
import com.example.data.model.SkillLevel
import com.example.data.model.SkillScoreCalculator
import com.example.data.model.SkillUpCategories
import com.example.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `skillScore newcomer gets fair starting baseline without penalty`() {
        val profile = UserProfile(
            userId = "u1",
            fullName = "Marina Costa",
            username = "marinacosta"
        )
        val breakdown = SkillScoreCalculator.calculate(
            profile = profile,
            providerOrders = emptyList(),
            providerReviews = emptyList(),
            portfolioCount = 0
        )
        assertEquals(200, breakdown.score)
        assertEquals(SkillLevel.INICIANTE, breakdown.level)
        assertEquals(100, breakdown.completionRatePercent)
        assertEquals(100, breakdown.punctualityPercent)
    }

    @Test
    fun `skillScore complete profile and portfolio reaches Bronze fairly`() {
        val profile = UserProfile(
            userId = "u2",
            fullName = "Lucas Alves",
            username = "lucasalves",
            bio = "Designer especialista em UI/UX",
            skills = listOf("Figma", "Design System"),
            categories = listOf("design_grafico"),
            verified = true
        )
        val breakdown = SkillScoreCalculator.calculate(
            profile = profile,
            providerOrders = emptyList(),
            providerReviews = emptyList(),
            portfolioCount = 2
        )
        assertEquals(100, breakdown.profileQualityPoints)
        assertEquals(300, breakdown.score)
        assertEquals(SkillLevel.BRONZE, breakdown.level)
    }

    @Test
    fun `skillScore reaches Diamante with completed orders and 5-star reviews`() {
        val profile = UserProfile(
            userId = "u3",
            fullName = "Carla Mendes",
            username = "carlamendes",
            bio = "Engenheira de Software",
            skills = listOf("Kotlin", "Firebase"),
            categories = listOf("programacao"),
            verified = true
        )
        val orders = (1..10).map { idx ->
            ServiceOrder(id = "ord_$idx", status = OrderStatus.COMPLETED.name)
        }
        val reviews = (1..5).map { idx ->
            ServiceReview(
                id = "rev_$idx",
                qualityRating = 5L,
                communicationRating = 5L,
                punctualityRating = 5L,
                overallRating = 5L,
                reported = false
            )
        }
        val breakdown = SkillScoreCalculator.calculate(
            profile = profile,
            providerOrders = orders,
            providerReviews = reviews,
            portfolioCount = 3
        )
        assertEquals(1000, breakdown.score)
        assertEquals(SkillLevel.DIAMANTE, breakdown.level)
        assertEquals(1f, breakdown.progressToNextLevel, 0.001f)
    }

    @Test
    fun `skillScore excludes reported reviews and counts rejected orders`() {
        val profile = UserProfile(userId = "u4", fullName = "Rafael Dias", username = "rafadias")
        val orders = listOf(
            ServiceOrder(id = "o1", status = OrderStatus.COMPLETED.name),
            ServiceOrder(id = "o2", status = OrderStatus.REJECTED.name)
        )
        val reviews = listOf(
            ServiceReview(id = "r1", overallRating = 5L, punctualityRating = 5L, reported = false),
            ServiceReview(id = "r2", overallRating = 1L, punctualityRating = 1L, reported = true)
        )
        val breakdown = SkillScoreCalculator.calculate(
            profile = profile,
            providerOrders = orders,
            providerReviews = reviews,
            portfolioCount = 0
        )
        assertEquals(50, breakdown.completionRatePercent)
        assertEquals(5.0, breakdown.averageRating, 0.01)
    }

    @Test
    fun `categories contain all 15 unique marketplace categories`() {
        val categories = SkillUpCategories.all
        assertEquals(15, categories.size)
        assertEquals(15, categories.map { it.id }.toSet().size)
        assertEquals(15, categories.map { it.slug }.toSet().size)
        assertTrue(categories.all { it.name.isNotBlank() && it.subcategories.isNotEmpty() })
    }

    @Test
    fun `plans enforce BRL pricing and service limits`() {
        assertEquals(0.0, PlanTier.FREE.priceBrl, 0.001)
        assertEquals(3, PlanTier.FREE.maxActiveServices)
        assertEquals(19.90, PlanTier.PRO.priceBrl, 0.001)
        assertEquals(12, PlanTier.PRO.maxActiveServices)
        assertEquals(39.90, PlanTier.PREMIUM.priceBrl, 0.001)
        assertEquals(50, PlanTier.PREMIUM.maxActiveServices)
    }

    @Test
    fun `orderStatus distinguishes terminal and active states`() {
        assertEquals(7, OrderStatus.entries.size)
        assertFalse(OrderStatus.PENDING.isTerminal())
        assertFalse(OrderStatus.ACCEPTED.isTerminal())
        assertFalse(OrderStatus.IN_PROGRESS.isTerminal())
        assertFalse(OrderStatus.AWAITING_APPROVAL.isTerminal())
        assertTrue(OrderStatus.COMPLETED.isTerminal())
        assertTrue(OrderStatus.REJECTED.isTerminal())
        assertTrue(OrderStatus.CANCELLED.isTerminal())
    }
}
