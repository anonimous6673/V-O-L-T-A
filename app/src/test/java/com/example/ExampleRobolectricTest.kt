package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BillingType
import com.example.data.model.ServiceListing
import com.example.data.model.SkillLevel
import com.example.ui.components.ServiceCard
import com.example.ui.components.SkillScoreMeter
import com.example.ui.screens.AuthLandingScreen
import com.example.ui.theme.SkillUpTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app resources configure SKILLUP identity and firestore database`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("SKILLUP", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
        assertTrue(context.getString(R.string.default_web_client_id).isNotBlank())
    }

    @Test
    fun `serviceCard displays service metadata and handles favorite click`() {
        var favoriteToggled = false
        var cardOpened = false
        val sampleService = ServiceListing(
            id = "svc_test_1",
            providerId = "prov_1",
            providerName = "Ana Paula",
            providerUsername = "anapaula",
            title = "Identidade Visual Completa",
            description = "Logotipo, paleta e manual da marca.",
            categoryId = "design_grafico",
            priceBrl = 450.0,
            billingType = BillingType.PACKAGE.name,
            deliveryDays = 5L,
            ratingAvg = 4.9,
            ratingCount = 12L
        )

        composeTestRule.setContent {
            SkillUpTheme {
                ServiceCard(
                    service = sampleService,
                    isFavorite = false,
                    onFavoriteClick = { favoriteToggled = true },
                    onClick = { cardOpened = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("service_card_svc_test_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Identidade Visual Completa").assertIsDisplayed()
        composeTestRule.onNodeWithText("por Ana Paula (@anapaula)").assertIsDisplayed()
        composeTestRule.onNodeWithText("5 dias • Pacote fechado").assertIsDisplayed()

        composeTestRule.onNodeWithTag("favorite_btn_svc_test_1").performClick()
        composeTestRule.waitForIdle()
        assertTrue(favoriteToggled)

        composeTestRule.onNodeWithTag("service_card_svc_test_1").performClick()
        composeTestRule.waitForIdle()
        assertTrue(cardOpened)
    }

    @Test
    fun `skillScoreMeter renders level and next threshold`() {
        composeTestRule.setContent {
            SkillUpTheme {
                SkillScoreMeter(
                    score = 720,
                    level = SkillLevel.OURO,
                    progress = 0.35f
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("720 / 1000").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nível Ouro").assertIsDisplayed()
        composeTestRule.onNodeWithText("Próximo nível em 850 pontos").assertIsDisplayed()
    }

    @Test
    fun `authLandingScreen renders hero branding and login CTA`() {
        composeTestRule.setContent {
            SkillUpTheme {
                AuthLandingScreen(onAuthSuccess = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("header_login_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Suas habilidades podem mudar seu futuro.")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
