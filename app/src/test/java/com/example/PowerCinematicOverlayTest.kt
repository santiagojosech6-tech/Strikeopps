package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.game.model.AnimePower
import com.example.game.model.CharacterId
import com.example.game.model.GameMode
import com.example.game.model.PowerCinematicState
import com.example.ui.components.PowerCinematicOverlay
import com.example.ui.components.coverVisual
import com.example.ui.theme.StrikeOpsTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w840dp-h400dp-land")
class PowerCinematicOverlayTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `power cinematic overlay renders anime cut-in ability name and voice callout`() {
        val state = PowerCinematicState(
            casterCharacterId = CharacterId.GOJO,
            casterName = "Satoru Gojo",
            power = AnimePower.VACIO_PURPURA,
            casterPhrase = "¡Expansión de Dominio: Vacío Púrpura!",
            isAlly = true,
            progress = 0.45f
        )

        composeRule.setContent {
            StrikeOpsTheme {
                PowerCinematicOverlay(cinematic = state)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("power_cinematic_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("¡VACÍO PÚRPURA!").assertIsDisplayed()
        composeRule.onNodeWithText("Satoru Gojo").assertIsDisplayed()
    }

    @Test
    fun `every game mode provides non-empty cover art visual and player badge`() {
        for (mode in GameMode.entries) {
            val visual = mode.coverVisual()
            assertTrue("Missing drawable for ${mode.name}", visual.coverResId != 0)
            assertTrue("Missing badge for ${mode.name}", visual.playerLabel.isNotBlank())
        }
    }
}
