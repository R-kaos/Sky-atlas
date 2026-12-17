package com.atlassky.app

import android.Manifest
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.atlassky.app.vision.VisionPhase
import com.atlassky.app.vision.VisionSession
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AssistantTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun switchingModesNeverGrantsMicrophoneOrProjection() {
        val permission = compose.activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
        compose.onNodeWithText("Conversar").assertIsSelected()
        compose.onNodeWithText("Visão").performClick().assertIsSelected()
        compose.onNodeWithText("Compartilhar tela com autorização").assertIsDisplayed()
        compose.onNodeWithText("Copiloto").performClick().assertIsSelected()
        assertEquals(VisionPhase.IDLE, VisionSession.state.value.phase)
        assertEquals(permission, compose.activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO))
    }

    @Test fun draftAndModeSurviveActivityRecreationWithoutAction() {
        compose.onNodeWithText("Copiloto").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("abrir Mapas")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Copiloto").assertIsSelected()
        compose.onNode(hasSetTextAction()).assertTextContains("abrir Mapas")
        compose.onNodeWithText("Aguardando confirmação").assertDoesNotExist()
    }

    @Test fun noGatewayKeepsLocalHelpAvailable() {
        compose.onNode(hasSetTextAction()).performTextInput("Olá")
        compose.onNodeWithContentDescription("Enviar").performClick()
        compose.onNodeWithText("IA indisponível", substring = true).assertExists()
        compose.onNode(hasSetTextAction()).performTextInput("ajuda")
        compose.onNodeWithContentDescription("Enviar").performClick()
        compose.onNodeWithText("Tente “abrir Mapas”", substring = true).assertExists()
    }
}
