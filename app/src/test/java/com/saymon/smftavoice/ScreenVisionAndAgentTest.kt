package com.saymon.smftavoice

import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ScreenVisionAndAgentTest {

    // --- Phase 3: Screen Vision Model Validation & Payload ---

    @Test
    fun rejectsTextOnlyModelsAndAcceptsVisionModels() {
        val groqTextErr = ScreenVisionManager.validateVisionModel("openai/gpt-oss-20b")
        assertNotNull(groqTextErr)
        assertTrue(groqTextErr!!.contains("ছবি পড়তে পারে না"))

        val mismatchErr = ScreenVisionManager.validateVisionConfig(
            baseUrl = ProviderPreset.GROQ.baseUrl,
            visionModel = "gemini-2.5-flash"
        )
        assertNotNull(mismatchErr)
        assertTrue(mismatchErr!!.contains("Groq"))

        val blankErr = ScreenVisionManager.validateVisionModel("   ")
        assertNotNull(blankErr)

        assertNull(ScreenVisionManager.validateVisionConfig(ProviderPreset.GEMINI.baseUrl, "gemini-2.5-flash"))
        assertNull(ScreenVisionManager.validateVisionConfig(ProviderPreset.GROQ.baseUrl, "meta-llama/llama-4-scout-17b-16e-instruct"))
    }

    @Test
    fun buildsMultimodalVisionPayloadWithBase64ImageUrl() {
        val payload = AiClient.buildVisionRequestPayload(
            visionModel = "gemini-2.5-flash",
            personaName = "SMFTA Voice",
            base64Jpeg = "QUJDRA==",
            userQuestion = "এই স্ক্রিনে কী আছে?"
        )
        assertEquals("gemini-2.5-flash", payload.getString("model"))
        val userMsg = payload.getJSONArray("messages").getJSONObject(1)
        val contentArr = userMsg.getJSONArray("content")
        assertEquals("text", contentArr.getJSONObject(0).getString("type"))
        val imageUrl = contentArr.getJSONObject(1).getJSONObject("image_url").getString("url")
        assertEquals("data:image/jpeg;base64,QUJDRA==", imageUrl)
    }

    // --- Phase 3: Multi-Step Agent Strict JSON Schema ---

    @Test
    fun parsesStrictJsonSchemaAndRejectsUnknownActions() {
        val validJson = """
            ```json
            {
              "steps": [
                {"action": "open_app", "target": "YouTube", "text": "", "risk": "low", "reason": "YouTube খোলা"},
                {"action": "click_text", "target": "Search", "text": "", "risk": "low", "reason": "Search খোলা"},
                {"action": "type_text", "target": "", "text": "Bangla news", "risk": "medium", "reason": "সার্চ লেখা"}
              ]
            }
            ```
        """.trimIndent()
        val parsed = AgentExecutor.parsePlanJson(validJson)
        assertTrue(parsed.isSuccess)
        val steps = parsed.getOrThrow()
        assertEquals(3, steps.size)
        assertEquals(AgentActionType.OPEN_APP, steps[0].action)
        assertEquals(AgentRisk.MEDIUM, steps[2].risk)

        // Unknown action outside the 7-action allowlist MUST fail
        val illegalJson = """{"steps":[{"action":"delete_all_files","target":"/sdcard","risk":"low","reason":"clean"}]}"""
        val rejected = AgentExecutor.parsePlanJson(illegalJson)
        assertTrue(rejected.isFailure)
    }

    @Test
    fun executesConfirmationGateAndRequiresApprovalForMediumRisk() = runTest {
        val executed = mutableListOf<String>()
        val fakeRunner = FakeAgentRunner(onAction = { executed.add(it) })
        val executor = AgentExecutor(runner = fakeRunner, stepDelayMs = 0L)

        val steps = listOf(
            AgentStep(AgentActionType.OPEN_APP, target = "Notes", risk = AgentRisk.LOW, reason = "Open Notes"),
            AgentStep(AgentActionType.TYPE_TEXT, text = "Hello Saymon", risk = AgentRisk.MEDIUM, reason = "Type note")
        )

        val job = async { executor.executePlan("Write note", steps) }
        testScheduler.advanceUntilIdle()

        // Must pause awaiting confirmation on step 2
        assertNotNull(executor.state.value.pendingConfirmStep)
        assertEquals(listOf("open_app:Notes"), executed)

        // Approve via voice check helper
        assertTrue(AgentExecutor.isVoiceConfirmationApproved("হ্যাঁ"))
        executor.confirmPendingStep(true)
        val finalState = job.await()

        assertEquals(listOf("open_app:Notes", "type_text:Hello Saymon"), executed)
        assertTrue(finalState.steps.all { it.status == StepRunStatus.DONE })
    }

    @Test
    fun hardStopsOnSafetyBlockAndSensitiveScreen() = runTest {
        val executed = mutableListOf<String>()
        val normalRunner = FakeAgentRunner(onAction = { executed.add(it) })
        val executor1 = AgentExecutor(runner = normalRunner, stepDelayMs = 0L)

        // Attempt to click "Send" button (Section 4.4 auto-send block)
        val sendPlan = listOf(
            AgentStep(AgentActionType.CLICK_TEXT, target = "Send", risk = AgentRisk.LOW, reason = "মেসেজ পাঠাও")
        )
        val blockedState = executor1.executePlan("Send WhatsApp", sendPlan)
        assertTrue(executed.isEmpty())
        assertEquals(StepRunStatus.BLOCKED, blockedState.steps.first().status)

        // Sensitive screen (OTP/bKash) visible -> immediate hard-stop before executing
        val sensitiveRunner = FakeAgentRunner(
            sensitiveReason = "Payment বা ব্যাংকিং স্ক্রিন শনাক্ত হয়েছে — নিরাপত্তার জন্য কাজ সাথে সাথে থামানো হলো।",
            onAction = { executed.add(it) }
        )
        val executor2 = AgentExecutor(runner = sensitiveRunner, stepDelayMs = 0L)
        val safeLookingStep = listOf(
            AgentStep(AgentActionType.CLICK_TEXT, target = "Next", risk = AgentRisk.LOW, reason = "পরবর্তী")
        )
        val stoppedState = executor2.executePlan("Tap Next", safeLookingStep)
        assertTrue(executed.isEmpty())
        assertEquals(StepRunStatus.BLOCKED, stoppedState.steps.first().status)
    }

    private class FakeAgentRunner(
        private val sensitiveReason: String? = null,
        private val onAction: (String) -> Unit
    ) : AgentActionRunner {
        override fun detectSensitiveScreenReason(): String? = sensitiveReason
        override fun openApp(appQuery: String): ActionResult {
            onAction("open_app:$appQuery")
            return ActionResult(true, "Opened $appQuery")
        }
        override fun clickText(targetText: String): ActionResult {
            onAction("click_text:$targetText")
            return ActionResult(true, "Clicked $targetText")
        }
        override fun typeText(text: String): ActionResult {
            onAction("type_text:$text")
            return ActionResult(true, "Typed $text")
        }
        override fun scroll(down: Boolean): ActionResult {
            onAction("scroll:$down")
            return ActionResult(true, "Scrolled")
        }
        override fun back(): ActionResult {
            onAction("back")
            return ActionResult(true, "Back")
        }
        override fun home(): ActionResult {
            onAction("home")
            return ActionResult(true, "Home")
        }
    }
}
