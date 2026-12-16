package com.saymon.smftavoice

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class AgentActionType(val wireName: String) {
    OPEN_APP("open_app"),
    CLICK_TEXT("click_text"),
    TYPE_TEXT("type_text"),
    SCROLL("scroll"),
    BACK("back"),
    HOME("home"),
    NONE("none");

    companion object {
        fun fromWire(value: String?): AgentActionType? =
            entries.firstOrNull { it.wireName.equals(value?.trim(), ignoreCase = true) }
    }
}

enum class AgentRisk(val wireName: String) {
    LOW("low"),
    MEDIUM("medium"),
    HIGH("high");

    companion object {
        fun fromWire(value: String?): AgentRisk? =
            entries.firstOrNull { it.wireName.equals(value?.trim(), ignoreCase = true) }
    }
}

data class AgentStep(
    val action: AgentActionType,
    val target: String = "",
    val text: String = "",
    val risk: AgentRisk = AgentRisk.LOW,
    val reason: String = ""
) {
    fun requiresConfirmation(): Boolean =
        risk == AgentRisk.MEDIUM || risk == AgentRisk.HIGH || action == AgentActionType.TYPE_TEXT

    fun summaryBn(): String = when (action) {
        AgentActionType.OPEN_APP -> "App খোলা: $target"
        AgentActionType.CLICK_TEXT -> "Click: \"$target\""
        AgentActionType.TYPE_TEXT -> "Type: \"$text\""
        AgentActionType.SCROLL -> if (target.equals("up", true)) "উপরে scroll" else "নিচে scroll"
        AgentActionType.BACK -> "Back"
        AgentActionType.HOME -> "Home"
        AgentActionType.NONE -> reason.ifBlank { "কোনো phone action নেই" }
    }
}

enum class StepRunStatus { PENDING, RUNNING, AWAITING_CONFIRM, DONE, BLOCKED, FAILED, STOPPED }

data class AgentStepLogItem(
    val index: Int,
    val step: AgentStep,
    val status: StepRunStatus,
    val detailBn: String = ""
)

data class AgentExecutionState(
    val isActive: Boolean = false,
    val goal: String = "",
    val steps: List<AgentStepLogItem> = emptyList(),
    val pendingConfirmStep: AgentStep? = null,
    val pendingConfirmPromptBn: String = "",
    val finalSummaryBn: String = ""
)

/**
 * Abstraction for executing each validated schema step (enables deterministic JVM testing).
 */
interface AgentActionRunner {
    fun detectSensitiveScreenReason(): String?
    fun openApp(appQuery: String): ActionResult
    fun clickText(targetText: String): ActionResult
    fun typeText(text: String): ActionResult
    fun scroll(down: Boolean): ActionResult
    fun back(): ActionResult
    fun home(): ActionResult
}

class AndroidAgentActionRunner(
    private val deviceActions: DeviceActions
) : AgentActionRunner {
    override fun detectSensitiveScreenReason(): String? =
        VoiceAccessibilityService.instance?.detectSensitiveScreenReason()

    override fun openApp(appQuery: String): ActionResult = deviceActions.openApp(appQuery)

    override fun clickText(targetText: String): ActionResult =
        VoiceAccessibilityService.instance?.clickByText(targetText)
            ?: VoiceAccessibilityService.disabledMessage()

    override fun typeText(text: String): ActionResult =
        VoiceAccessibilityService.instance?.typeText(text)
            ?: VoiceAccessibilityService.disabledMessage()

    override fun scroll(down: Boolean): ActionResult =
        VoiceAccessibilityService.instance?.scroll(down)
            ?: VoiceAccessibilityService.disabledMessage()

    override fun back(): ActionResult =
        VoiceAccessibilityService.instance?.performBack()
            ?: VoiceAccessibilityService.disabledMessage()

    override fun home(): ActionResult =
        VoiceAccessibilityService.instance?.performHome()
            ?: VoiceAccessibilityService.disabledMessage()
}

/**
 * Phase 3: Multi-Step Agent Executor conforming strictly to Section 10.2 & 10.3.
 * - Accepts ONLY the 7-action strict JSON schema (rejects any unknown action).
 * - Enforces Section 4.4 safety block list on every step AND sensitive screen hard-stop before each step.
 * - Requires explicit user confirmation ("হ্যাঁ" voice or button) for medium/high risk steps.
 * - Supports immediate Stop at any point.
 */
class AgentExecutor(
    private val runner: AgentActionRunner,
    private val logCallback: (action: String, success: Boolean, detail: String) -> Unit = { _, _, _ -> },
    private val stepDelayMs: Long = 850L
) {

    private val _state = MutableStateFlow(AgentExecutionState())
    val state: StateFlow<AgentExecutionState> = _state.asStateFlow()

    @Volatile
    private var stopRequested = false
    @Volatile
    private var confirmationDeferred: CompletableDeferred<Boolean>? = null

    fun confirmPendingStep(approved: Boolean) {
        confirmationDeferred?.complete(approved)
    }

    fun stop() {
        stopRequested = true
        confirmationDeferred?.complete(false)
        _state.update { current ->
            current.copy(
                isActive = false,
                pendingConfirmStep = null,
                pendingConfirmPromptBn = "",
                finalSummaryBn = "User-এর নির্দেশে Agent থামানো হয়েছে।"
            )
        }
    }

    fun reset() {
        stopRequested = false
        confirmationDeferred = null
        _state.value = AgentExecutionState()
    }

    suspend fun executePlan(
        goal: String,
        steps: List<AgentStep>,
        onSpeak: (String) -> Unit = {}
    ): AgentExecutionState {
        stopRequested = false
        if (steps.isEmpty()) {
            val emptyState = AgentExecutionState(
                isActive = false,
                goal = goal,
                finalSummaryBn = "কোনো বৈধ action ধাপ পাওয়া যায়নি।"
            )
            _state.value = emptyState
            return emptyState
        }

        val initialLogs = steps.mapIndexed { idx, step ->
            AgentStepLogItem(index = idx, step = step, status = StepRunStatus.PENDING)
        }
        _state.value = AgentExecutionState(
            isActive = true,
            goal = goal,
            steps = initialLogs
        )

        for (index in steps.indices) {
            if (stopRequested) {
                markRemainingStopped(index)
                break
            }

            val step = steps[index]

            // 1. Hard Safety Block check on step fields (Section 4.4 / 15.4)
            val safetyBlockReason = checkStepSafetyBlock(step)
            if (safetyBlockReason != null) {
                updateStep(index, StepRunStatus.BLOCKED, safetyBlockReason)
                logCallback("AGENT_SAFETY_BLOCK", false, safetyBlockReason)
                finishWithSummary(safetyBlockReason, onSpeak)
                return _state.value
            }

            // 2. Hard-stop if Password / OTP / PIN / Payment screen is currently visible
            val sensitiveScreen = runner.detectSensitiveScreenReason()
            if (sensitiveScreen != null) {
                updateStep(index, StepRunStatus.BLOCKED, sensitiveScreen)
                logCallback("AGENT_SENSITIVE_SCREEN_STOP", false, sensitiveScreen)
                finishWithSummary(sensitiveScreen, onSpeak)
                return _state.value
            }

            // 3. Confirmation gate for medium / high risk steps (Section 10.3)
            if (step.requiresConfirmation() && step.action != AgentActionType.NONE) {
                val prompt = "আমি কি এই ধাপটি করব? (${step.summaryBn()} — ${step.reason.ifBlank { "ঝুঁকি: ${step.risk.wireName}" }})। চালাতে “হ্যাঁ” বলুন বা বাটনে চাপুন।"
                updateStep(index, StepRunStatus.AWAITING_CONFIRM, "ব্যবহারকারীর অনুমোদনের অপেক্ষায়…")
                val deferred = CompletableDeferred<Boolean>()
                confirmationDeferred = deferred
                _state.update {
                    it.copy(
                        pendingConfirmStep = step,
                        pendingConfirmPromptBn = prompt
                    )
                }
                onSpeak(prompt)

                val approved = deferred.await()
                confirmationDeferred = null
                _state.update { it.copy(pendingConfirmStep = null, pendingConfirmPromptBn = "") }

                if (stopRequested || !approved) {
                    val msg = if (stopRequested) "Agent থামানো হয়েছে।" else "আপনি বাতিল করেছেন — ধাপটি চালানো হয়নি।"
                    updateStep(index, StepRunStatus.STOPPED, msg)
                    markRemainingStopped(index + 1)
                    logCallback("AGENT_CONFIRM_DENIED", false, step.summaryBn())
                    finishWithSummary(msg, onSpeak)
                    return _state.value
                }
            }

            // 4. Execute single validated schema step
            updateStep(index, StepRunStatus.RUNNING, "চলছে…")
            val result = when (step.action) {
                AgentActionType.OPEN_APP -> runner.openApp(step.target)
                AgentActionType.CLICK_TEXT -> runner.clickText(step.target)
                AgentActionType.TYPE_TEXT -> runner.typeText(step.text)
                AgentActionType.SCROLL -> runner.scroll(!step.target.equals("up", ignoreCase = true))
                AgentActionType.BACK -> runner.back()
                AgentActionType.HOME -> runner.home()
                AgentActionType.NONE -> ActionResult(true, step.reason.ifBlank { "কোনো phone action প্রয়োজন হয়নি।" })
            }

            logCallback("AGENT_${step.action.name}", result.success, result.messageBn)
            if (result.success) {
                updateStep(index, StepRunStatus.DONE, result.messageBn)
            } else {
                updateStep(index, StepRunStatus.FAILED, result.messageBn)
                finishWithSummary("ধাপ ${index + 1} ব্যর্থ হয়েছে: ${result.messageBn}", onSpeak)
                return _state.value
            }

            if (index < steps.lastIndex && stepDelayMs > 0L && !stopRequested) {
                val delayMs = if (step.action == AgentActionType.OPEN_APP) maxOf(stepDelayMs, 1_500L) else stepDelayMs
                delay(delayMs)
            }
        }

        if (!stopRequested) {
            finishWithSummary("Agent-এর সব ${steps.size}টি ধাপ সম্পন্ন হয়েছে।", onSpeak)
        }
        return _state.value
    }

    private fun updateStep(index: Int, status: StepRunStatus, detailBn: String) {
        _state.update { current ->
            val updated = current.steps.map { item ->
                if (item.index == index) item.copy(status = status, detailBn = detailBn) else item
            }
            current.copy(steps = updated)
        }
    }

    private fun markRemainingStopped(startIndex: Int) {
        _state.update { current ->
            val updated = current.steps.map { item ->
                if (item.index >= startIndex && item.status == StepRunStatus.PENDING) {
                    item.copy(status = StepRunStatus.STOPPED, detailBn = "থামানো হয়েছে")
                } else {
                    item
                }
            }
            current.copy(steps = updated)
        }
    }

    private fun finishWithSummary(summaryBn: String, onSpeak: (String) -> Unit) {
        _state.update {
            it.copy(
                isActive = false,
                pendingConfirmStep = null,
                pendingConfirmPromptBn = "",
                finalSummaryBn = summaryBn
            )
        }
        onSpeak(summaryBn)
    }

    companion object {
        private val AFFIRMATIVE_CONFIRMATIONS = setOf(
            "হ্যাঁ", "হ্যা", "হা", "জ্বি", "জি", "ঠিক আছে", "করো", "চালান",
            "ha", "haa", "haan", "yes", "yeah", "ok", "okay", "confirm", "proceed"
        )

        fun isVoiceConfirmationApproved(spokenText: String): Boolean {
            val lower = spokenText.trim().lowercase(Locale.ROOT)
            return AFFIRMATIVE_CONFIRMATIONS.any { lower == it || lower.startsWith("$it ") }
        }

        /**
         * Strictly parses single-step or multi-step JSON adhering to Section 10.2 schema.
         * Rejects any action outside the 7-action allowlist.
         */
        fun parsePlanJson(rawResponse: String): Result<List<AgentStep>> {
            val cleaned = stripMarkdownFences(rawResponse).trim()
            if (cleaned.isEmpty()) {
                return Result.failure(IllegalArgumentException("Agent JSON উত্তর খালি।"))
            }

            return runCatching {
                val steps = mutableListOf<AgentStep>()
                when {
                    cleaned.startsWith("{") -> {
                        val obj = JSONObject(cleaned)
                        if (obj.has("steps")) {
                            val arr = obj.getJSONArray("steps")
                            for (i in 0 until arr.length()) {
                                steps.add(parseSingleStep(arr.getJSONObject(i)))
                            }
                        } else {
                            steps.add(parseSingleStep(obj))
                        }
                    }
                    cleaned.startsWith("[") -> {
                        val arr = JSONArray(cleaned)
                        for (i in 0 until arr.length()) {
                            steps.add(parseSingleStep(arr.getJSONObject(i)))
                        }
                    }
                    else -> throw IllegalArgumentException("JSON object বা array পাওয়া যায়নি।")
                }

                if (steps.isEmpty()) {
                    throw IllegalArgumentException("কোনো action ধাপ পাওয়া যায়নি।")
                }
                steps.take(5)
            }
        }

        private fun parseSingleStep(obj: JSONObject): AgentStep {
            val rawAction = obj.optString("action", "")
            val action = AgentActionType.fromWire(rawAction)
                ?: throw SecurityException("অননুমোদিত action schema প্রত্যাখ্যান করা হয়েছে: \"$rawAction\"")

            val rawRisk = obj.optString("risk", "low")
            val risk = AgentRisk.fromWire(rawRisk) ?: AgentRisk.MEDIUM

            val target = obj.optString("target", "").trim()
            val text = obj.optString("text", "").trim()
            val reason = obj.optString("reason", "").trim()

            if (action == AgentActionType.OPEN_APP && target.isEmpty()) {
                throw IllegalArgumentException("open_app-এর জন্য target আবশ্যক।")
            }
            if (action == AgentActionType.CLICK_TEXT && target.isEmpty()) {
                throw IllegalArgumentException("click_text-এর জন্য target আবশ্যক।")
            }
            if (action == AgentActionType.TYPE_TEXT && text.isEmpty()) {
                throw IllegalArgumentException("type_text-এর জন্য text আবশ্যক।")
            }

            return AgentStep(
                action = action,
                target = target,
                text = text,
                risk = risk,
                reason = reason
            )
        }

        fun checkStepSafetyBlock(step: AgentStep): String? {
            if (step.action == AgentActionType.NONE) return null

            // Check combined fields against Section 4.4 Safety Block List
            val combined = "${step.target} ${step.text} ${step.reason}".trim()
            val parsed = CommandParser.parse(combined)
            if (parsed is ParsedCommand.SafetyBlocked) {
                return parsed.reasonBn
            }

            // Extra click guard: never auto-click Send / Publish / Delete / Pay buttons
            if (step.action == AgentActionType.CLICK_TEXT) {
                val targetLower = step.target.lowercase(Locale.ROOT)
                val forbiddenButtons = listOf(
                    "send", "পাঠান", "publish", "পাবলিশ", "post", "পোস্ট",
                    "delete", "ডিলিট", "মুছুন", "pay", "পে করুন", "confirm payment",
                    "transfer", "call", "কল করুন"
                )
                if (forbiddenButtons.any { targetLower == it || targetLower.contains(it) }) {
                    return "নিরাপত্তার কারণে \"$targetLower\" বাটনে Agent auto-click করা নিষেধ। আপনি নিজে চাপুন।"
                }
            }
            return null
        }

        private fun stripMarkdownFences(raw: String): String {
            var s = raw.trim()
            if (s.startsWith("```")) {
                s = s.substringAfter('\n', s)
                if (s.endsWith("```")) {
                    s = s.removeSuffix("```")
                }
            }
            val firstBrace = s.indexOf('{')
            val firstBracket = s.indexOf('[')
            val start = listOf(firstBrace, firstBracket).filter { it >= 0 }.minOrNull() ?: return s
            val end = maxOf(s.lastIndexOf('}'), s.lastIndexOf(']'))
            return if (end >= start) s.substring(start, end + 1) else s
        }
    }
}
