package com.dojo.aisomedo.onboarding

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.dojo.aisomedo.api.ConsentOut
import com.dojo.aisomedo.ui.DojoTheme
import org.junit.*

class OnboardingTest {
    @get:Rule val compose = createComposeRule()
    @Test fun policyStartsUncheckedAndVersionChangeRequiresNewAcknowledgement() {
        val policy = mutableStateOf(ConsentOut(null, "Politika tam metni", 1))
        var posted: Int? = null
        compose.setContent { DojoTheme { ConsentStep(policy.value, false) { posted = it } } }
        compose.onNodeWithText("Politika tam metni").assertExists()
        compose.onNodeWithTag("consent-acknowledgement").assertIsOff()
        compose.onNodeWithText("Bu sürümü kabul et").assertIsNotEnabled()
        compose.onNodeWithTag("consent-acknowledgement").performClick()
        compose.runOnIdle { policy.value = ConsentOut(null, "Yeni metin", 2) }
        compose.onNodeWithTag("consent-acknowledgement").assertIsOff().performClick()
        compose.onNodeWithText("Bu sürümü kabul et").performClick()
        Assert.assertEquals(2, posted)
    }
    @Test fun inheritedAcceptanceHasNoSecondSubmit() {
        compose.setContent { DojoTheme { ConsentStep(ConsentOut("2026-10-05T12:00:00Z", "Politika", 1), false) {} } }
        compose.onNodeWithTag("consent-acknowledgement").assertDoesNotExist()
        compose.onNodeWithText("Bu sürümü kabul et").assertDoesNotExist()
    }
    // Password fields expose the masked text; an empty value proves the token itself was cleared.
    private val emptyField = SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.EditableText, androidx.compose.ui.text.AnnotatedString(""))
    @Test fun manualTokenClearsOnSubmissionAndBackground() {
        val active = mutableStateOf(true)
        var token = ""
        compose.setContent { DojoTheme { InstagramTokenForm(false, active.value) { token = it } } }
        compose.onNodeWithText("Instagram erişim tokenı").performTextInput("SYNTHETIC")
        compose.onNodeWithContentDescription("Token ile bağlan").performClick()
        Assert.assertEquals("SYNTHETIC", token)
        compose.onNodeWithTag("instagram-token").assert(emptyField)
        compose.onNodeWithTag("instagram-token").performTextInput("BACKGROUND")
        compose.runOnIdle { active.value = false }
        compose.onNodeWithTag("instagram-token").assert(emptyField)
    }
    @Test fun offlineConsentAcknowledgementAndTokenInputsAreDisabled() {
        compose.setContent { DojoTheme { androidx.compose.foundation.layout.Column {
            ConsentStep(ConsentOut(null, "Politika", 1), false, {}, canMutate = false)
            InstagramTokenForm(false, true, { Assert.fail("Offline token submission") }, canMutate = false)
        } } }
        compose.onNodeWithTag("consent-acknowledgement").assertIsNotEnabled()
        compose.onNodeWithText("Bu sürümü kabul et").assertIsNotEnabled()
        compose.onNodeWithTag("instagram-token").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Token ile bağlan").assertIsNotEnabled()
    }
}
