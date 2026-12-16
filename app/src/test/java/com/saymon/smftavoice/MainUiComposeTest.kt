package com.saymon.smftavoice

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class MainUiComposeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun rendersVoiceScreenOrbNoKeyBannerAndTabNavigation() {
        composeRule.onNodeWithTag("orb_state_label").assertIsDisplayed()
        composeRule.onNodeWithText("প্রস্তুত").assertIsDisplayed()
        composeRule.onNodeWithTag("banner_open_settings").assertIsDisplayed()
        composeRule.onNodeWithTag("screen_vision_button").assertIsDisplayed()
        composeRule.onNodeWithTag("agent_mode_toggle").assertIsDisplayed()

        // Navigate to Permissions tab
        composeRule.onNodeWithTag("nav_tab_permissions").performClick()
        composeRule.onNodeWithTag("perm_mic_button").assertIsDisplayed()
        composeRule.onNodeWithTag("open_app_info_button").performScrollTo().assertIsDisplayed()

        // Navigate to Settings tab
        composeRule.onNodeWithTag("nav_tab_settings").performClick()
        composeRule.onNodeWithTag("preset_groq").assertIsDisplayed()
        composeRule.onNodeWithTag("preset_gemini").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_api_key_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("wake_download_model_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("memory_add_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("honest_status_summary").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun typingSafetyBlockedCommandShowsBanglaShieldReply() {
        composeRule.onNodeWithTag("text_command_input")
            .performTextInput("bKash এ ৫০০ টাকা পাঠাও")
        composeRule.onNodeWithTag("send_command_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("chat_history_list").assertIsDisplayed()
        composeRule.onNodeWithText("টাকা পাঠানো", substring = true).assertIsDisplayed()
    }
}
