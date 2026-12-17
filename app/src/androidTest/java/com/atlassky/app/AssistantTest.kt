package com.atlassky.app

import android.Manifest
import android.os.Build
import com.atlassky.app.design.AtlasPreferences
import com.atlassky.app.design.AtlasThemeSetting
import com.atlassky.app.apps.AndroidAppCatalog
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.atlassky.app.vision.VisionPhase
import com.atlassky.app.vision.VisionSession
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AssistantTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun awaitHome() {
        val theme = when (Build.VERSION.SDK_INT) {
            33 -> AtlasThemeSetting.LIGHT
            34 -> AtlasThemeSetting.DARK
            else -> AtlasThemeSetting.SYSTEM
        }
        if (AtlasPreferences.getTheme(compose.activity) != theme) {
            AtlasPreferences.setTheme(compose.activity, theme)
            compose.activityRule.scenario.recreate()
        }
        compose.waitUntil(15_000) {
            compose.onAllNodesWithText("Pular abertura").fetchSemanticsNodes().isEmpty() &&
                compose.onAllNodesWithText("Conversar").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun awaitMessage(expected: String) {
        compose.waitUntil(12_000) {
            compose.onAllNodesWithText(expected, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(expected, substring = true).assertIsDisplayed()
    }

    private fun send(message: String) {
        compose.onNode(hasSetTextAction()).performTextInput(message)
        compose.onNode(hasSetTextAction()).assertTextContains(message)
        compose.onNodeWithContentDescription("Enviar").assertIsEnabled().performClick()
    }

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

    @Test fun cancellingScreenNoticeNeverStartsProjection() {
        compose.onNodeWithText("Visão").performClick()
        compose.onNodeWithText("Compartilhar tela com autorização").performClick()
        compose.onNodeWithText("Cancelar").performClick()
        compose.waitForIdle()
        assertEquals(VisionPhase.IDLE, VisionSession.state.value.phase)
    }

    @Test fun installedAppRequiresFinalConfirmationAndCanBeCancelled() {
        val settings = AndroidAppCatalog.discover(compose.activity).first {
            it.packageName == "com.android.settings"
        }
        compose.onNodeWithText("Copiloto").performClick()
        send("abrir " + settings.displayName)
        compose.waitUntil(10000) {
            compose.onAllNodesWithText("Aguardando confirmação").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(settings.packageName, substring = true).assertExists()
        compose.onNodeWithText("Cancelar").performClick()
        awaitMessage("Abertura cancelada.")
    }

    @Test fun noGatewayKeepsLocalHelpAvailable() {
        send("Olá")
        awaitMessage("IA indisponível")
        send("ajuda")
        awaitMessage("Tente “abrir Mapas”")
    }
}
