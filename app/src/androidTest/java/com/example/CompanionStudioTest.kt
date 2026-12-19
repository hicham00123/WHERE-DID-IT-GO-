package com.example

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.components.CompanionConfig
import com.example.ui.components.CompanionSpecies
import com.example.ui.screens.CompanionStudio
import com.example.util.AssistantLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class CompanionStudioTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun restoreDraftAndPreviewWithoutChangingListeningMode() {
        val initial = CompanionConfig(ultraMode = false)
        var applied: CompanionConfig? = null
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            CompanionStudio(initial, AssistantLanguage.ENGLISH, emptyList(),
                onPreviewVoice = {}, onApply = { applied = it }, onDismiss = {})
        }
        compose.onNodeWithText("Preview power").performScrollTo().performClick()
        compose.onNodeWithText("Choose a 2D companion").performScrollTo()
        compose.onNodeWithText("Bird").performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Power off").assertExists()
        compose.runOnIdle { assertNull(applied) }
        compose.onNodeWithText("Apply").performClick()
        compose.runOnIdle { assertEquals(initial.copy(species = CompanionSpecies.BIRD), applied) }
    }
}
