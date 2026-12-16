package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.saymon.smftavoice.AppSettings
import com.saymon.smftavoice.ChatMessage
import com.saymon.smftavoice.ChatRole
import com.saymon.smftavoice.Prefs
import com.saymon.smftavoice.VoiceGender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun appNameMatchesSmftaVoice() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("SMFTA Voice", context.getString(R.string.app_name))
    }

    @Test
    fun prefsSavesAndRestoresSettingsAndChatHistory() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = Prefs(context)

        val custom = AppSettings(
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            model = "gemini-2.5-flash",
            visionModel = "gemini-2.5-flash",
            language = "en-US",
            personaName = "SMFTA Pro",
            ttsEnabled = false,
            ttsVoiceGender = VoiceGender.MALE,
            floatingHudEnabled = false
        )
        prefs.saveSettings(custom)
        assertEquals(custom, prefs.loadSettings())

        val messages = listOf(
            ChatMessage(role = ChatRole.USER, text = "একটা joke বলো"),
            ChatMessage(role = ChatRole.ASSISTANT, text = "এখানে একটা মজার জোক আছে।")
        )
        prefs.saveChatHistory(messages)
        val loaded = prefs.loadChatHistory()
        assertEquals(2, loaded.size)
        assertEquals("একটা joke বলো", loaded[0].text)

        val exported = prefs.exportChatHistoryText()
        assertTrue(exported.contains("SMFTA Voice Chat History"))
        assertTrue(exported.contains("একটা joke বলো"))

        prefs.clearChatHistory()
        assertTrue(prefs.loadChatHistory().isEmpty())
    }

    @Test
    fun actionLogsRedactsSecretsAndLoadsMostRecentFirst() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = Prefs(context)
        prefs.clearActionLogs()

        prefs.appendActionLog("OPEN_APP", true, "WhatsApp খুলছি।")
        prefs.appendActionLog("AI_CHAT", false, "Bearer gsk_secret_token_12345 failed")

        val logs = prefs.loadActionLogs()
        assertEquals(2, logs.size)
        assertTrue(logs[0].contains("[REDACTED]"))
        assertTrue(!logs[0].contains("gsk_secret_token_12345"))
        assertTrue(logs[1].contains("OPEN_APP"))

        prefs.clearActionLogs()
        assertTrue(prefs.loadActionLogs().isEmpty())
    }
}
