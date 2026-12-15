package com.saymon.smftavoice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AiClientTest {

    @Test
    fun normalizesBaseUrlWithAndWithoutTrailingSlash() {
        assertEquals(
            "https://api.groq.com/openai/v1/chat/completions",
            AiClient.normalizeEndpoint("https://api.groq.com/openai/v1")
        )
        assertEquals(
            "https://api.groq.com/openai/v1/chat/completions",
            AiClient.normalizeEndpoint("https://api.groq.com/openai/v1///")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
            AiClient.normalizeEndpoint("https://generativelanguage.googleapis.com/v1beta/openai/")
        )
    }

    @Test
    fun extractsSseDeltaContentAndNonStreamingFallback() {
        val sse = """{"choices":[{"delta":{"content":"একদিন "}}]}"""
        assertEquals("একদিন ", AiClient.extractSseDeltaContent(sse))

        val nonStream = """{"choices":[{"message":{"role":"assistant","content":"হ্যালো সায়মন!"}}]}"""
        assertEquals("হ্যালো সায়মন!", AiClient.extractNonStreamingContent(nonStream))

        assertNull(AiClient.extractSseDeltaContent("invalid json"))
    }

    @Test
    fun drainsCompletedSentencesAcrossBanglaAndEnglishPunctuation() {
        val sentences = mutableListOf<String>()
        val buffer = StringBuilder()

        AiClient.drainCompletedSentences("হ্যালো সায়মন। কেমন ", buffer) { sentences.add(it) }
        AiClient.drainCompletedSentences("আছো? Great!", buffer) { sentences.add(it) }

        assertEquals(listOf("হ্যালো সায়মন।", "কেমন আছো?", "Great!"), sentences)
        assertEquals("", buffer.toString())
    }

    @Test
    fun mapsHttpErrorsToHonestBanglaMessages() {
        assertEquals(AiClient.MSG_401, AiClient.mapHttpErrorToBangla(401))
        assertEquals(AiClient.MSG_404, AiClient.mapHttpErrorToBangla(404))
        assertEquals(AiClient.MSG_429, AiClient.mapHttpErrorToBangla(429))
        assertTrue(AiClient.mapHttpErrorToBangla(502).contains("502"))
    }

    @Test
    fun capsHistoryContextAtTenMessages() {
        val history = (1..15).map { idx ->
            ChatMessage(
                role = if (idx % 2 == 1) ChatRole.USER else ChatRole.ASSISTANT,
                text = "msg-$idx"
            )
        }
        val payload = AiClient.buildRequestPayload(
            model = "openai/gpt-oss-20b",
            personaName = "SMFTA Voice",
            recentHistory = history,
            userPrompt = "new question"
        )
        val messages = payload.getJSONArray("messages")
        // 1 system + 10 recent + 1 new prompt = 12
        assertEquals(12, messages.length())
        assertEquals("system", messages.getJSONObject(0).getString("role"))
        assertEquals(true, payload.getBoolean("stream"))
    }
}
