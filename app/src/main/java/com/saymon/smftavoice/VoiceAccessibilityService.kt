package com.saymon.smftavoice

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.ArrayDeque
import java.util.Locale

/**
 * Accessibility Service for Phase 1 voice phone control (Section 4.2):
 * - Global actions: Back, Home, Recents, Notifications
 * - Click by visible screen text / content description
 * - Type text into focused input field — STRICTLY BLOCKED on password/OTP/PIN fields (Section 4.4)
 * - Scroll forward (down) / backward (up)
 */
class VoiceAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Active node inspection is performed on-demand when a voice command executes.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
    }

    fun performBack(): ActionResult {
        val ok = performGlobalAction(GLOBAL_ACTION_BACK)
        return if (ok) ActionResult(true, "পেছনে গেছি।")
        else ActionResult(false, "Back কাজ করেনি।")
    }

    fun performHome(): ActionResult {
        val ok = performGlobalAction(GLOBAL_ACTION_HOME)
        return if (ok) ActionResult(true, "Home স্ক্রিনে গেছি।")
        else ActionResult(false, "Home স্ক্রিনে যাওয়া যায়নি।")
    }

    fun performRecents(): ActionResult {
        val ok = performGlobalAction(GLOBAL_ACTION_RECENTS)
        return if (ok) ActionResult(true, "Recent app তালিকা দেখিয়েছি।")
        else ActionResult(false, "Recent app খোলা যায়নি।")
    }

    fun performNotifications(): ActionResult {
        val ok = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        return if (ok) ActionResult(true, "Notification প্যানেল খুলেছি।")
        else ActionResult(false, "Notification প্যানেল খোলা যায়নি।")
    }

    fun clickByText(targetText: String): ActionResult {
        val query = targetText.trim()
        if (query.isEmpty()) {
            return ActionResult(false, "কোন লেখায় click করতে হবে তা বুঝতে পারিনি।")
        }
        val root = rootInActiveWindow
            ?: return ActionResult(false, "বর্তমান স্ক্রিনের লেখা পড়া যাচ্ছে না।")

        val matched = findNodeByText(root, query)
        if (matched == null) {
            return ActionResult(false, "স্ক্রিনে \"$query\" লেখাটি পাইনি।")
        }

        // Prevent clicking sensitive password/OTP inputs via click command
        if (isSensitiveCredentialNode(matched)) {
            return ActionResult(
                false,
                "নিরাপত্তার কারণে password বা OTP ফিল্ডে auto-click করা নিষেধ।"
            )
        }

        val clickableTarget = findNearestClickable(matched)
        if (clickableTarget == null) {
            return ActionResult(false, "\"$query\" পাওয়া গেছে, কিন্তু এটি click করার মতো বাটন নয়।")
        }

        val clicked = clickableTarget.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        return if (clicked) {
            ActionResult(true, "\"$query\"-এ click করেছি।")
        } else {
            ActionResult(false, "\"$query\"-এ click করা যায়নি।")
        }
    }

    /**
     * Types text into the currently focused editable field.
     * Hard safety enforcement (Section 4.2 / 4.4): NEVER types into password, OTP, PIN, or CVV fields.
     */
    fun typeText(text: String): ActionResult {
        val root = rootInActiveWindow
            ?: return ActionResult(false, "বর্তমান স্ক্রিনের input field পাওয়া যাচ্ছে না।")

        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findFirstEditableNode(root)
            ?: return ActionResult(false, "কোনো active লেখার বক্স (input field) খুঁজে পাইনি। আগে বক্সে tap করুন।")

        if (isSensitiveCredentialNode(focused)) {
            return ActionResult(
                false,
                "নিরাপত্তার কারণে Password, OTP বা PIN বক্সে কখনোই auto-type করা যাবে না। এটি নিজে হাতে লিখুন।"
            )
        }

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val success = focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        return if (success) {
            ActionResult(true, "\"$text\" লিখে দিয়েছি।")
        } else {
            ActionResult(false, "এই বক্সে লেখা বসানো যায়নি।")
        }
    }

    fun scroll(down: Boolean): ActionResult {
        val root = rootInActiveWindow
            ?: return ActionResult(false, "বর্তমান স্ক্রিন scroll করা যাচ্ছে না।")

        val scrollable = findFirstScrollableNode(root)
            ?: return ActionResult(false, "এই স্ক্রিনে scroll করার মতো কোনো অংশ পাইনি।")

        val action = if (down) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        val ok = scrollable.performAction(action)
        return if (ok) {
            if (down) ActionResult(true, "নিচে scroll করেছি।")
            else ActionResult(true, "উপরে scroll করেছি।")
        } else {
            ActionResult(false, "আর scroll করা যাচ্ছে না।")
        }
    }

    private fun findNodeByText(root: AccessibilityNodeInfo, query: String): AccessibilityNodeInfo? {
        val lowerQuery = query.lowercase(Locale.ROOT)
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var partialMatch: AccessibilityNodeInfo? = null

        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isVisibleToUser) {
                val text = node.text?.toString()?.trim().orEmpty()
                val desc = node.contentDescription?.toString()?.trim().orEmpty()
                if (text.equals(query, ignoreCase = true) || desc.equals(query, ignoreCase = true)) {
                    return node
                }
                if (partialMatch == null &&
                    (text.lowercase(Locale.ROOT).contains(lowerQuery) ||
                        desc.lowercase(Locale.ROOT).contains(lowerQuery))
                ) {
                    partialMatch = node
                }
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return partialMatch
    }

    private fun findNearestClickable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 6) {
            if (current.isClickable && current.isEnabled) return current
            current = current.parent
            depth++
        }
        return null
    }

    private fun findFirstEditableNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isVisibleToUser && node.isEditable && node.isFocusable) {
                return node
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun findFirstScrollableNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isVisibleToUser && node.isScrollable) {
                return node
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    /**
     * Scans visible nodes on the active screen for password, OTP, PIN, or financial/payment screens.
     * Used by Phase 3 Screen Vision and Multi-Step Agent for immediate hard-stop (Section 3.3 / 4.4).
     */
    fun detectSensitiveScreenReason(): String? {
        val root = rootInActiveWindow ?: return null
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var inspected = 0

        while (queue.isNotEmpty() && inspected < 180) {
            val node = queue.removeFirst()
            inspected++
            if (node.isVisibleToUser) {
                if (isSensitiveCredentialNode(node)) {
                    return "Password, OTP বা PIN স্ক্রিন শনাক্ত হয়েছে — নিরাপত্তার জন্য কাজ থামানো হলো।"
                }
                val combined = listOfNotNull(
                    node.packageName?.toString(),
                    node.viewIdResourceName,
                    node.text?.toString(),
                    node.contentDescription?.toString()
                ).joinToString(" ").lowercase(Locale.ROOT)

                if (PAYMENT_SCREEN_KEYWORDS.any { combined.contains(it) }) {
                    return "Payment বা ব্যাংকিং স্ক্রিন শনাক্ত হয়েছে — নিরাপত্তার জন্য কাজ সাথে সাথে থামানো হলো।"
                }
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun isSensitiveCredentialNode(node: AccessibilityNodeInfo): Boolean {
        if (node.isPassword) return true

        val inputType = node.inputType
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val isTextPassword = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        if (isTextPassword) return true

        val metadata = listOfNotNull(
            node.viewIdResourceName,
            node.hintText?.toString(),
            node.contentDescription?.toString(),
            node.text?.toString()
        ).joinToString(" ").lowercase(Locale.ROOT)

        return SENSITIVE_FIELD_KEYWORDS.any { metadata.contains(it) }
    }

    companion object {
        private val SENSITIVE_FIELD_KEYWORDS = listOf(
            "password", "passwd", "passcode", "পাসওয়ার্ড", "পাসওয়ার্ড",
            "otp", "ওটিপি", "verification code", "verify code",
            "pin", "পিন", "cvv", "secret", "mpin", "tpin"
        )

        private val PAYMENT_SCREEN_KEYWORDS = listOf(
            "com.bKash.customerapp", "bkash", "বিকাশ",
            "com.konasl.nagad", "nagad", "নগদ",
            "rocket", "রকেট", "upay", "উপায়",
            "send money", "cash out", "make payment", "টাকা পাঠান", "পেমেন্ট করুন",
            "card number", "expiry date", "checkout"
        ).map { it.lowercase(Locale.ROOT) }

        @Volatile
        var instance: VoiceAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun isServiceEnabled(context: Context): Boolean {
            if (instance != null) return true
            val expectedComponent = ComponentName(context, VoiceAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            return enabledServices.split(':').any { entry ->
                ComponentName.unflattenFromString(entry) == expectedComponent ||
                    entry.equals(expectedComponent.flattenToString(), ignoreCase = true) ||
                    entry.equals(expectedComponent.flattenToShortString(), ignoreCase = true)
            }
        }

        fun disabledMessage(): ActionResult = ActionResult(
            success = false,
            messageBn = "Accessibility service চালু নেই। Permissions tab-এ গিয়ে \"SMFTA Voice Control\" চালু করুন (sideload করলে আগে Allow restricted settings দিন)।",
            needsAccessibilitySettings = true
        )
    }
}
