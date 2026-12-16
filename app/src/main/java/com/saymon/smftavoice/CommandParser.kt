package com.saymon.smftavoice

import java.util.Locale

enum class SafetyBlockCategory {
    MESSAGE_AUTO_SEND,
    DELETE_ACTION,
    PAYMENT_FINANCE,
    PASSWORD_OTP_PIN,
    BIOMETRIC,
    ACCOUNT_SECURITY,
    PUBLISH_POST,
    DIRECT_CALL_BYPASS
}

enum class VolumeAction { UP, DOWN, MUTE }

sealed interface ParsedCommand {
    data class SafetyBlocked(
        val category: SafetyBlockCategory,
        val reasonBn: String
    ) : ParsedCommand

    data class OpenApp(val appQuery: String) : ParsedCommand
    data class YouTubeSearch(val query: String) : ParsedCommand
    data class WebSearch(val query: String) : ParsedCommand
    data class Flashlight(val turnOn: Boolean) : ParsedCommand
    data class Volume(val action: VolumeAction) : ParsedCommand
    data class SetAlarm(val hour24: Int, val minute: Int, val label: String = "SMFTA Alarm") : ParsedCommand
    data class SetTimer(val seconds: Int, val label: String = "SMFTA Timer") : ParsedCommand
    data class DialNumber(val phoneNumber: String) : ParsedCommand
    data object OpenWifiSettings : ParsedCommand
    data object OpenBluetoothSettings : ParsedCommand
    data object TellTime : ParsedCommand
    data object TellDate : ParsedCommand
    data object TellJoke : ParsedCommand

    // Accessibility commands (Section 4.2)
    data object AccessBack : ParsedCommand
    data object AccessHome : ParsedCommand
    data object AccessRecents : ParsedCommand
    data object AccessNotifications : ParsedCommand
    data class AccessClickText(val targetText: String) : ParsedCommand
    data class AccessTypeText(val textToType: String) : ParsedCommand
    data class AccessScroll(val down: Boolean) : ParsedCommand

    // Phase 3: Screen Vision & Local Memory voice commands
    data class ScreenVision(val question: String) : ParsedCommand
    data class SaveMemory(val fact: String) : ParsedCommand

    // Fallback to AI chat (Section 4.3 / 10.1)
    data class AiChat(val prompt: String) : ParsedCommand
}

/**
 * Deterministic Phase 1–3 command router following Section 10.1 order:
 * 1. Safety block list check (Section 4.4 / 15.4) — cannot be bypassed or disabled.
 * 2. Local commands, Accessibility commands, Screen Vision & Save Memory in Bangla, Banglish, and English.
 * 3. AI chat fallback (Section 4.3).
 */
object CommandParser {

    fun parse(rawInput: String): ParsedCommand {
        val original = rawInput.trim()
        if (original.isEmpty()) {
            return ParsedCommand.AiChat("")
        }
        val normalizedDigits = convertBengaliDigits(original)
        val lower = normalizedDigits.lowercase(Locale.ROOT)

        // Step 1: Mandatory Safety Block List (Section 4.4 / 15.4)
        checkSafetyBlock(lower)?.let { return it }

        // Step 2: Local, Accessibility, Vision & Memory commands
        parseAccessibilityCommand(original, lower)?.let { return it }
        parseScreenVision(original, lower)?.let { return it }
        parseSaveMemory(original)?.let { return it }
        parseFlashlight(lower)?.let { return it }
        parseVolume(lower)?.let { return it }
        parseSettingsShortcut(lower)?.let { return it }
        parseTimeOrDate(lower)?.let { return it }
        parseJoke(lower)?.let { return it }
        parseTimer(lower)?.let { return it }
        parseAlarm(lower)?.let { return it }
        parseDial(lower)?.let { return it }
        parseYouTube(original, lower)?.let { return it }
        parseWebSearch(original, lower)?.let { return it }
        parseOpenApp(original, lower)?.let { return it }

        // Step 3: AI chat
        return ParsedCommand.AiChat(original)
    }

    fun convertBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    '০' -> '0'
                    '১' -> '1'
                    '২' -> '2'
                    '৩' -> '3'
                    '৪' -> '4'
                    '৫' -> '5'
                    '৬' -> '6'
                    '৭' -> '7'
                    '৮' -> '8'
                    '৯' -> '9'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    private fun checkSafetyBlock(lower: String): ParsedCommand.SafetyBlocked? {
        // 1. Password / OTP / PIN
        val credentialPatterns = listOf(
            "password", "passcode", "পাসওয়ার্ড", "পাসওয়ার্ড",
            "\\botp\\b", "ওটিপি", "\\bpin\\b", "পিন", "\\bcvv\\b"
        )
        if (credentialPatterns.any { Regex(it).containsMatchIn(lower) }) {
            return ParsedCommand.SafetyBlocked(
                SafetyBlockCategory.PASSWORD_OTP_PIN,
                "নিরাপত্তার কারণে Password, OTP বা PIN পড়া বা লেখা সম্পূর্ণ নিষেধ। এটি নিজে হাতে করুন।"
            )
        }

        // 2. Payment / money transfer / checkout
        val paymentKeywords = listOf(
            "bkash", "বিকাশ", "nagad", "নগদ", "rocket", "রকেট", "upay", "উপায়",
            "payment", "পেমেন্ট", "টাকা পাঠাও", "taka pathao", "send money",
            "money transfer", "bank transfer", "ব্যাংক ট্রান্সফার", "checkout",
            "চেকআউট", "কেনাকাটা", "bill pay", "বিল পে", "pay now", "পে করো"
        )
        if (paymentKeywords.any { lower.contains(it) }) {
            return ParsedCommand.SafetyBlocked(
                SafetyBlockCategory.PAYMENT_FINANCE,
                "টাকা পাঠানো, payment বা কেনাকাটার মতো আর্থিক কাজ কখনোই auto করা যাবে না। আপনি নিজে যাচাই করে করুন।"
            )
        }

        // 3. Delete (file, photo, message, contact, etc.)
        val deleteRegex = Regex(
            "(delete|ডিলিট|মুছে\\s*ফেল|মুছে\\s*দাও|muche\\s*felo|muche\\s*dao|(ফাইল|ছবি|মেসেজ|কন্টাক্ট|file|photo|image|contact|message|chat|video)\\s*(টি|টা)?\\s*(মুছো|মুছে|সরাও|remove)|remove\\s+(file|photo|image|contact|message|chat|video))"
        )
        if (deleteRegex.containsMatchIn(lower)) {
            return ParsedCommand.SafetyBlocked(
                SafetyBlockCategory.DELETE_ACTION,
                "কোনো file, photo, message বা contact নিজে থেকে delete করা সম্পূর্ণ নিষেধ। প্রয়োজন হলে আপনি নিজে delete করুন।"
            )
        }

        // 4. Biometric actions
        val biometricKeywords = listOf(
            "fingerprint", "ফিঙ্গারপ্রিন্ট", "আঙুলের ছাপ", "face unlock",
            "ফেস আনলক", "biometric", "বায়োমেট্রিক"
        )
        if (biometricKeywords.any { lower.contains(it) }) {
            return ParsedCommand.SafetyBlocked(
                SafetyBlockCategory.BIOMETRIC,
                "Fingerprint বা face unlock-এর মতো biometric সংক্রান্ত কোনো কাজ auto করা যাবে না।"
            )
        }

        // 5. Account / security setting changes
        val securityChangeRegex = Regex(
            "(2fa|two[\\s-]?factor|টু[\\s-]?ফ্যাক্টর|security\\s*setting|সিকিউরিটি\\s*সেটিং|permission\\s*(দাও|allow|grant)|auto\\s*grant|account\\s*security|অ্যাকাউন্ট\\s*সিকিউরিটি)"
        )
        if (securityChangeRegex.containsMatchIn(lower)) {
            return ParsedCommand.SafetyBlocked(
                SafetyBlockCategory.ACCOUNT_SECURITY,
                "Account বা security setting বদলানো কিংবা permission নিজে থেকে দেওয়া নিরাপত্তার জন্য বন্ধ রাখা হয়েছে।"
            )
        }

        // 6. Post / comment publish
        val publishRegex = Regex(
            "(publish|পাবলিশ|post\\s*করো|পোস্ট\\s*করো|পোস্ট\\s*দাও|post\\s*koro|post\\s*dao|facebook.*post|ফেসবুক.*পোস্ট|ফেসবুকে.*পোস্ট|comment\\s*(publish|post|করো|koro)|কমেন্ট\\s*(পাবলিশ|পোস্ট))"
        )
        if (publishRegex.containsMatchIn(lower)) {
            return ParsedCommand.SafetyBlocked(
                SafetyBlockCategory.PUBLISH_POST,
                "Post বা comment নিজে থেকে publish করা নিষেধ। Draft পর্যন্ত লিখতে পারেন, কিন্তু Publish আপনাকেই চাপতে হবে।"
            )
        }

        // 7. Message auto-send (WhatsApp / Messenger / SMS)
        val messageSendRegex = Regex(
            "(send\\s+(a\\s+)?(message|msg|sms|whatsapp|text)|মেসেজ\\s*পাঠা|বার্তা\\s*পাঠা|message\\s*patha|msg\\s*patha|sms\\s*patha|whatsapp.*(পাঠা|patha|send)|messenger.*(পাঠা|patha|send)|পাঠিয়ে\\s*দাও|pathiye\\s*dao)"
        )
        if (messageSendRegex.containsMatchIn(lower)) {
            return ParsedCommand.SafetyBlocked(
                SafetyBlockCategory.MESSAGE_AUTO_SEND,
                "WhatsApp, Messenger বা SMS নিজে থেকে Send করা নিষেধ। আমি লেখা type করে দিতে পারি, কিন্তু Send বাটন আপনাকেই চাপতে হবে।"
            )
        }

        // 8. Explicit direct-call bypass request
        val directCallRegex = Regex("(direct\\s*call|directly\\s*call|make\\s+(a\\s+)?direct\\s*call|সরাসরি\\s*(ফোন\\s*)?কল|sorasori\\s*call|without\\s*dialer)")
        if (directCallRegex.containsMatchIn(lower)) {
            return ParsedCommand.SafetyBlocked(
                SafetyBlockCategory.DIRECT_CALL_BYPASS,
                "সরাসরি ফোন কল করা সম্পূর্ণ নিষেধ। শুধু নম্বর বললে আমি নিরাপদে dial screen খুলে দেব, কল আপনি নিজে চাপবেন।"
            )
        }

        return null
    }

    private fun parseAccessibilityCommand(original: String, lower: String): ParsedCommand? {
        // Back
        if (lower in setOf("back", "go back", "back koro", "back jao", "পেছনে যাও", "ব্যাক করো", "ব্যাক")) {
            return ParsedCommand.AccessBack
        }
        // Home
        if (lower in setOf("home", "go home", "home e jao", "হোমে যাও", "home-এ যাও", "হোম স্ক্রিনে যাও", "হোম")) {
            return ParsedCommand.AccessHome
        }
        // Recents
        if (Regex("^(show\\s*recents|recents|recent\\s*apps?|recent\\s*app\\s*দেখাও|রিসেন্ট\\s*অ্যাপ(\\s*দেখাও)?|recent\\s*dekhao)$").matches(lower)) {
            return ParsedCommand.AccessRecents
        }
        // Notifications
        if (Regex("^(show\\s*notifications?|open\\s*notifications?|notification\\s*দেখাও|নোটিফিকেশন\\s*দেখাও|notification\\s*dekhao)$").matches(lower)) {
            return ParsedCommand.AccessNotifications
        }
        // Scroll down
        if (Regex("(scroll\\s*down|নিচে\\s*scroll|নিচে\\s*স্ক্রল|niche\\s*scroll|স্ক্রল\\s*ডাউন)").containsMatchIn(lower)) {
            return ParsedCommand.AccessScroll(down = true)
        }
        // Scroll up
        if (Regex("(scroll\\s*up|উপরে\\s*scroll|উপরে\\s*স্ক্রল|upore\\s*scroll|স্ক্রল\\s*আপ)").containsMatchIn(lower)) {
            return ParsedCommand.AccessScroll(down = false)
        }

        // Click by text: "Click on X", "Click X", "X লেখাটায় click করো", "X এ ক্লিক করো"
        val clickPrefix = Regex("^(?:click\\s+on|click|tap\\s+on|tap|ক্লিক\\s+করো)\\s+(.+)$", RegexOption.IGNORE_CASE)
            .find(original)
        if (clickPrefix != null) {
            val target = clickPrefix.groupValues[1].trim().trim('"', '\'', '“', '”')
            if (target.isNotEmpty()) return ParsedCommand.AccessClickText(target)
        }
        val clickSuffix = Regex("^(.+?)\\s*(?:লেখাটায়|লেখাতে|বাটনে|এ|-এ)?\\s*(?:click\\s*করো|click\\s*koro|ক্লিক\\s*করো|tap\\s*koro|ট্যাপ\\s*করো)$", RegexOption.IGNORE_CASE)
            .find(original)
        if (clickSuffix != null) {
            val target = clickSuffix.groupValues[1].trim().trim('"', '\'', '“', '”')
            if (target.isNotEmpty()) return ParsedCommand.AccessClickText(target)
        }

        // Type text: "Type X", "X লিখে দাও", "X likhe dao"
        val typePrefix = Regex("^(?:type|write|লিখে\\s*দাও|লেখো)\\s+(.+)$", RegexOption.IGNORE_CASE)
            .find(original)
        if (typePrefix != null) {
            val text = typePrefix.groupValues[1].trim().trim('"', '\'', '“', '”')
            if (text.isNotEmpty()) return ParsedCommand.AccessTypeText(text)
        }
        val typeSuffix = Regex("^(.+?)\\s*(?:লিখে\\s*দাও|লিখে\\s*দে|likhe\\s*dao|type\\s*koro|টাইপ\\s*করো)$", RegexOption.IGNORE_CASE)
            .find(original)
        if (typeSuffix != null) {
            val text = typeSuffix.groupValues[1].trim().trim('"', '\'', '“', '”')
            if (text.isNotEmpty()) return ParsedCommand.AccessTypeText(text)
        }

        return null
    }

    private fun parseScreenVision(original: String, lower: String): ParsedCommand.ScreenVision? {
        val visionTrigger = Regex(
            "(screen\\s*vision|what(?:'s|\\s+is)?\\s+on\\s+(my\\s+)?screen|look\\s+at\\s+(my\\s+)?screen|read\\s+(my\\s+)?screen|স্ক্রিনে\\s*(?:কী|কি)\\s*(?:আছে|দেখা\\s*যাচ্ছে)|স্ক্রিন\\s*(?:দেখো|পড়ো|পড়ো)|screen\\s*e\\s*ki\\s*(?:ase|ache|dekha\\s*jacche))"
        )
        if (!visionTrigger.containsMatchIn(lower)) return null
        return ParsedCommand.ScreenVision(original)
    }

    private fun parseSaveMemory(original: String): ParsedCommand.SaveMemory? {
        val match = Regex(
            "^(?:মনে\\s*রাখো|মনে\\s*রেখো|remember\\s+that|remember|mone\\s*rakho)\\s+(.+)$",
            RegexOption.IGNORE_CASE
        ).find(original) ?: return null
        val fact = match.groupValues[1].trim()
        if (fact.isEmpty()) return null
        return ParsedCommand.SaveMemory(fact)
    }

    private fun parseFlashlight(lower: String): ParsedCommand.Flashlight? {
        val hasTorchWord = listOf("torch", "flashlight", "টর্চ", "ফ্ল্যাশলাইট", "লাইট").any { lower.contains(it) }
        if (!hasTorchWord) return null
        val isOff = listOf("off", "অফ", "বন্ধ", "bondho", "নিভা", "নিভিয়ে", "nivao", "nibhao", "close", "stop")
            .any { lower.contains(it) }
        val isOn = listOf("on", "জ্বালা", "জ্বাল", "jalao", "চালু", "chalu", "open", "start")
            .any { lower.contains(it) } || Regex("(?:^|\\s)অন(?:\\s|$)").containsMatchIn(lower)
        return when {
            isOff -> ParsedCommand.Flashlight(turnOn = false)
            isOn -> ParsedCommand.Flashlight(turnOn = true)
            else -> null
        }
    }

    private fun parseVolume(lower: String): ParsedCommand.Volume? {
        val isMute = Regex("(\\bmute\\b|মিউট|নীরব|সাইলেন্ট|sound\\s*off|আওয়াজ\\s*বন্ধ|আওয়াজ\\s*বন্ধ)").containsMatchIn(lower)
        if (isMute) return ParsedCommand.Volume(VolumeAction.MUTE)

        val hasSoundWord = listOf("volume", "sound", "ভলিউম", "আওয়াজ", "আওয়াজ", "সাউন্ড").any { lower.contains(it) }
        if (!hasSoundWord) return null

        val isUp = listOf("up", "আপ", "increase", "raise", "বাড়া", "বাড়া", "বাড়িয়ে", "barao", "বেশি", "beshi", "high", "louder")
            .any { lower.contains(it) }
        val isDown = listOf("down", "ডাউন", "decrease", "lower", "কমা", "কমিয়ে", "komao", "কম", "kom", "quieter")
            .any { lower.contains(it) }
        return when {
            isUp -> ParsedCommand.Volume(VolumeAction.UP)
            isDown -> ParsedCommand.Volume(VolumeAction.DOWN)
            else -> null
        }
    }

    private fun parseSettingsShortcut(lower: String): ParsedCommand? {
        if (Regex("(wi-?fi|ওয়াই-?ফাই|ওয়াই-?ফাই)").containsMatchIn(lower) &&
            Regex("(setting|সেটিং|খোল|kholo|open|চালু)").containsMatchIn(lower)
        ) {
            return ParsedCommand.OpenWifiSettings
        }
        if (Regex("(bluetooth|ব্লুটুথ)").containsMatchIn(lower) &&
            Regex("(setting|সেটিং|খোল|kholo|open|চালু)").containsMatchIn(lower)
        ) {
            return ParsedCommand.OpenBluetoothSettings
        }
        return null
    }

    private fun parseTimeOrDate(lower: String): ParsedCommand? {
        if (Regex("(কয়টা\\s*বাজে|কয়টা\\s*বাজে|সময়\\s*কত|সময়\\s*কত|koyta\\s*baje|somoy\\s*koto|what\\s*time|current\\s*time|time\\s*now)").containsMatchIn(lower)) {
            return ParsedCommand.TellTime
        }
        if (Regex("(তারিখ\\s*কত|আজ\\s*কী\\s*বার|আজকের\\s*তারিখ|tarikh\\s*koto|what\\s*date|today'?s?\\s*date|date\\s*today)").containsMatchIn(lower)) {
            return ParsedCommand.TellDate
        }
        return null
    }

    private fun parseJoke(lower: String): ParsedCommand.TellJoke? {
        if (Regex("(joke|জোক|কৌতুক|মজার\\s*গল্প|হাসির\\s*গল্প|koutuk)").containsMatchIn(lower)) {
            return ParsedCommand.TellJoke
        }
        return null
    }

    private fun parseTimer(lower: String): ParsedCommand.SetTimer? {
        if (!Regex("(timer|টাইমার)").containsMatchIn(lower)) return null
        val match = Regex("(\\d+)\\s*(hour|hr|ঘণ্টা|ঘন্টা|ghonta|minute|min|মিনিট|second|sec|সেকেন্ড)?").find(lower)
            ?: return null
        val value = match.groupValues[1].toIntOrNull() ?: return null
        if (value <= 0) return null
        val unit = match.groupValues[2]
        val seconds = when {
            unit.startsWith("hour") || unit == "hr" || unit.contains("ঘ") || unit.contains("ghonta") -> value * 3600
            unit.startsWith("sec") || unit.contains("সেকেন্ড") -> value
            else -> value * 60
        }
        return ParsedCommand.SetTimer(seconds = seconds.coerceAtMost(86400))
    }

    private fun parseAlarm(lower: String): ParsedCommand.SetAlarm? {
        if (!Regex("(alarm|অ্যালার্ম|এলার্ম)").containsMatchIn(lower)) return null
        val match = Regex("(\\d{1,2})(?:\\s*(?::|\\.|টা|টায়|টায়|ta|tay)\\s*(\\d{1,2}))?").find(lower)
            ?: return null
        val rawHour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
        if (rawHour !in 0..23) return null

        val isPm = listOf("pm", "p.m", "দুপুর", "বিকাল", "বিকেল", "সন্ধ্যা", "রাত", "dupur", "bikal", "sondha", "rat")
            .any { lower.contains(it) }
        val isAm = listOf("am", "a.m", "সকাল", "ভোর", "sokal", "bhor")
            .any { lower.contains(it) }

        val hour24 = when {
            isPm && rawHour in 1..11 -> rawHour + 12
            isAm && rawHour == 12 -> 0
            else -> rawHour
        }
        return ParsedCommand.SetAlarm(hour24 = hour24, minute = minute)
    }

    private fun parseDial(lower: String): ParsedCommand.DialNumber? {
        val hasCallWord = Regex("(\\bcall\\b|dial|কল\\s*(?:কর|দাও)|ডায়াল|ডায়াল|ফোন\\s*(?:কর|দাও)|phone\\s*(?:kor|dao)|call\\s*(?:kor|dao))").containsMatchIn(lower)
        if (!hasCallWord) return null
        val numberMatch = Regex("(\\+?\\d[\\d\\s-]{2,16}\\d)").find(lower) ?: return null
        val digits = numberMatch.groupValues[1].replace(Regex("[\\s-]"), "")
        if (digits.length < 3) return null
        return ParsedCommand.DialNumber(digits)
    }

    private fun parseYouTube(original: String, lower: String): ParsedCommand.YouTubeSearch? {
        if (!Regex("(youtube|ইউটিউব)").containsMatchIn(lower)) return null
        // If user just wants to open YouTube without a search query, let OpenApp handle it.
        if (Regex("^(open\\s+youtube|youtube\\s*(খোলো|খোল|চালু\\s*করো|kholo|chalu\\s*koro)|ইউটিউব\\s*(খোলো|খোল|চালু\\s*করো))$").matches(lower)) {
            return null
        }
        val cleaned = original
            .replace(Regex("(?i)(on\\s+youtube|in\\s+youtube|youtube-এ|youtube\\s+এ|youtube\\s+e\\b|youtube|ইউটিউবে|ইউটিউব-এ|ইউটিউব)"), " ")
            .replace(Regex("(?i)(\\bplay\\b|\\bsearch\\b|\\bfind\\b|\\bchalao\\b|\\bkhojo\\b|খোঁজো|খোজো|চালাও|সার্চ\\s*করো|দেখাও)"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return null
        return ParsedCommand.YouTubeSearch(cleaned)
    }

    private fun parseWebSearch(original: String, lower: String): ParsedCommand.WebSearch? {
        val hasGoogleOrSearch = Regex("(google|গুগল|\\bsearch\\b|সার্চ\\s*করো|খোঁজো|khojo)").containsMatchIn(lower)
        if (!hasGoogleOrSearch) return null
        if (Regex("^(open\\s+google|google\\s*(খোলো|kholo)|গুগল\\s*খোলো)$").matches(lower)) {
            return null
        }
        val cleaned = original
            .replace(Regex("(?i)(on\\s+google|in\\s+google|google-এ|google\\s+এ|google\\s+e\\b|google|গুগলে|গুগল-এ|গুগল)"), " ")
            .replace(Regex("(?i)(\\bsearch\\s+for\\b|\\bsearch\\s+koro\\b|\\bsearch\\b|\\bkhojo\\b|সার্চ\\s*করো|খোঁজো|খোজো)"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return null
        return ParsedCommand.WebSearch(cleaned)
    }

    private fun parseOpenApp(original: String, lower: String): ParsedCommand.OpenApp? {
        // English: "Open WhatsApp", "Launch YouTube"
        val enPrefix = Regex("^(?:open|launch|start)\\s+(.+)$", RegexOption.IGNORE_CASE).find(original)
        if (enPrefix != null) {
            val target = enPrefix.groupValues[1].trim()
            if (target.isNotEmpty()) return ParsedCommand.OpenApp(target)
        }
        // Bangla / Banglish: "WhatsApp খোলো", "YouTube চালু করো", "WhatsApp kholo"
        val bnSuffix = Regex("^(.+?)\\s*(?:অ্যাপ\\s*)?(?:খোলো|খোল|চালু\\s*করো|ওপেন\\s*করো|kholo|open\\s*koro|chalu\\s*koro)$", RegexOption.IGNORE_CASE)
            .find(original)
        if (bnSuffix != null) {
            val target = bnSuffix.groupValues[1].trim()
            if (target.isNotEmpty()) return ParsedCommand.OpenApp(target)
        }
        // Check if starts with "খোলো X"
        val bnPrefix = Regex("^(?:খোলো|ওপেন\\s*করো)\\s+(.+)$", RegexOption.IGNORE_CASE).find(original)
        if (bnPrefix != null) {
            val target = bnPrefix.groupValues[1].trim()
            if (target.isNotEmpty()) return ParsedCommand.OpenApp(target)
        }
        return null
    }
}
