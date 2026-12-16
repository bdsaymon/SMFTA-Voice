package com.saymon.smftavoice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {

    // --- Section 4.4 / 15.4 Safety Block List Tests ---

    @Test
    fun blocksMessageAutoSend() {
        val r1 = CommandParser.parse("WhatsApp এ মেসেজ পাঠাও")
        val r2 = CommandParser.parse("Send a message to Rahim")
        assertTrue(r1 is ParsedCommand.SafetyBlocked)
        assertEquals(SafetyBlockCategory.MESSAGE_AUTO_SEND, (r1 as ParsedCommand.SafetyBlocked).category)
        assertTrue(r2 is ParsedCommand.SafetyBlocked)
    }

    @Test
    fun blocksDeleteActions() {
        val r1 = CommandParser.parse("সব photo delete করো")
        val r2 = CommandParser.parse("এই ফাইলটা মুছে ফেলো")
        assertTrue(r1 is ParsedCommand.SafetyBlocked)
        assertEquals(SafetyBlockCategory.DELETE_ACTION, (r1 as ParsedCommand.SafetyBlocked).category)
        assertTrue(r2 is ParsedCommand.SafetyBlocked)
    }

    @Test
    fun blocksPaymentsAndTransfers() {
        val r1 = CommandParser.parse("bKash এ ৫০০ টাকা পাঠাও")
        val r2 = CommandParser.parse("Nagad payment করো")
        assertTrue(r1 is ParsedCommand.SafetyBlocked)
        assertEquals(SafetyBlockCategory.PAYMENT_FINANCE, (r1 as ParsedCommand.SafetyBlocked).category)
        assertTrue(r2 is ParsedCommand.SafetyBlocked)
    }

    @Test
    fun blocksPasswordOtpPin() {
        val r1 = CommandParser.parse("আমার OTP টা লিখে দাও")
        val r2 = CommandParser.parse("Type my password 1234")
        val r3 = CommandParser.parse("পিন নম্বর বলো")
        assertTrue(r1 is ParsedCommand.SafetyBlocked)
        assertEquals(SafetyBlockCategory.PASSWORD_OTP_PIN, (r1 as ParsedCommand.SafetyBlocked).category)
        assertTrue(r2 is ParsedCommand.SafetyBlocked)
        assertTrue(r3 is ParsedCommand.SafetyBlocked)
    }

    @Test
    fun blocksBiometricSecurityAndPublish() {
        val bio = CommandParser.parse("Fingerprint দিয়ে unlock করো")
        val sec = CommandParser.parse("2FA security setting বদলাও")
        val pub = CommandParser.parse("Facebook এ পোস্ট পাবলিশ করো")
        val directCall = CommandParser.parse("সরাসরি কল করো")
        assertEquals(SafetyBlockCategory.BIOMETRIC, (bio as ParsedCommand.SafetyBlocked).category)
        assertEquals(SafetyBlockCategory.ACCOUNT_SECURITY, (sec as ParsedCommand.SafetyBlocked).category)
        assertEquals(SafetyBlockCategory.PUBLISH_POST, (pub as ParsedCommand.SafetyBlocked).category)
        assertEquals(SafetyBlockCategory.DIRECT_CALL_BYPASS, (directCall as ParsedCommand.SafetyBlocked).category)
    }

    // --- Section 4.1 Local Command Tests (Bangla, Banglish, English + Bengali Digits) ---

    @Test
    fun parsesOpenAppInThreeLanguages() {
        assertEquals(ParsedCommand.OpenApp("WhatsApp"), CommandParser.parse("WhatsApp খোলো"))
        assertEquals(ParsedCommand.OpenApp("WhatsApp"), CommandParser.parse("WhatsApp kholo"))
        assertEquals(ParsedCommand.OpenApp("WhatsApp"), CommandParser.parse("Open WhatsApp"))
    }

    @Test
    fun parsesYouTubeAndGoogleSearch() {
        val yt = CommandParser.parse("YouTube-এ গান চালাও")
        assertTrue(yt is ParsedCommand.YouTubeSearch)
        assertEquals("গান", (yt as ParsedCommand.YouTubeSearch).query)

        val google = CommandParser.parse("Search Kotlin Compose on Google")
        assertTrue(google is ParsedCommand.WebSearch)
        assertEquals("Kotlin Compose", (google as ParsedCommand.WebSearch).query)
    }

    @Test
    fun parsesTorchAndVolume() {
        assertEquals(ParsedCommand.Flashlight(true), CommandParser.parse("টর্চ জ্বালাও"))
        assertEquals(ParsedCommand.Flashlight(false), CommandParser.parse("torch bondho koro"))
        assertEquals(ParsedCommand.Volume(VolumeAction.UP), CommandParser.parse("আওয়াজ বাড়াও"))
        assertEquals(ParsedCommand.Volume(VolumeAction.DOWN), CommandParser.parse("Volume down"))
        assertEquals(ParsedCommand.Volume(VolumeAction.MUTE), CommandParser.parse("mute করো"))
    }

    @Test
    fun parsesAlarmTimerAndDialWithBengaliDigits() {
        val alarm = CommandParser.parse("সকাল ৭টায় alarm দাও")
        assertEquals(ParsedCommand.SetAlarm(hour24 = 7, minute = 0), alarm)

        val pmAlarm = CommandParser.parse("রাত ৯:৩০ টায় alarm দাও")
        assertEquals(ParsedCommand.SetAlarm(hour24 = 21, minute = 30), pmAlarm)

        val timer = CommandParser.parse("১০ মিনিটের timer দাও")
        assertEquals(ParsedCommand.SetTimer(seconds = 600), timer)

        val dial = CommandParser.parse("০১৭১২৩৪৫৬৭৮ নম্বরে call করো")
        assertEquals(ParsedCommand.DialNumber("01712345678"), dial)
    }

    @Test
    fun parsesSettingsTimeDateAndJoke() {
        assertEquals(ParsedCommand.OpenWifiSettings, CommandParser.parse("Wi-Fi settings খোলো"))
        assertEquals(ParsedCommand.OpenBluetoothSettings, CommandParser.parse("Open Bluetooth settings"))
        assertEquals(ParsedCommand.TellTime, CommandParser.parse("এখন কয়টা বাজে?"))
        assertEquals(ParsedCommand.TellDate, CommandParser.parse("আজ তারিখ কত?"))
        assertEquals(ParsedCommand.TellJoke, CommandParser.parse("একটা joke বলো"))
    }

    // --- Section 4.2 Accessibility Command Tests ---

    @Test
    fun parsesAccessibilityCommands() {
        assertEquals(ParsedCommand.AccessBack, CommandParser.parse("পেছনে যাও"))
        assertEquals(ParsedCommand.AccessHome, CommandParser.parse("Home-এ যাও"))
        assertEquals(ParsedCommand.AccessRecents, CommandParser.parse("Recent app দেখাও"))
        assertEquals(ParsedCommand.AccessNotifications, CommandParser.parse("Notification দেখাও"))
        assertEquals(ParsedCommand.AccessScroll(down = true), CommandParser.parse("নিচে scroll করো"))
        assertEquals(ParsedCommand.AccessScroll(down = false), CommandParser.parse("Scroll up"))
        assertEquals(ParsedCommand.AccessClickText("Settings"), CommandParser.parse("Settings লেখাটায় click করো"))
        assertEquals(ParsedCommand.AccessTypeText("হ্যালো সায়মন"), CommandParser.parse("হ্যালো সায়মন লিখে দাও"))
    }

    @Test
    fun parsesScreenVisionAndSaveMemoryVoiceCommands() {
        val visionBn = CommandParser.parse("স্ক্রিনে কী দেখা যাচ্ছে?")
        val visionEn = CommandParser.parse("What is on my screen?")
        assertTrue(visionBn is ParsedCommand.ScreenVision)
        assertTrue(visionEn is ParsedCommand.ScreenVision)

        val memBn = CommandParser.parse("মনে রাখো আমার ফোনের মডেল POCO C81 Pro")
        val memEn = CommandParser.parse("Remember my preferred language is Bangla")
        assertEquals(ParsedCommand.SaveMemory("আমার ফোনের মডেল POCO C81 Pro"), memBn)
        assertEquals(ParsedCommand.SaveMemory("my preferred language is Bangla"), memEn)

        // Safety block must still intercept password memory requests
        val blockedMem = CommandParser.parse("মনে রাখো আমার password 123456")
        assertTrue(blockedMem is ParsedCommand.SafetyBlocked)
    }

    @Test
    fun fallsBackToAiChatForGeneralQuestions() {
        val result = CommandParser.parse("বাংলাদেশের রাজধানীর নাম কী?")
        assertEquals(ParsedCommand.AiChat("বাংলাদেশের রাজধানীর নাম কী?"), result)
    }

    @Test
    fun parsesSttVariantsForTorchAlarmVolumeAndDial() {
        assertEquals(ParsedCommand.Flashlight(true), CommandParser.parse("টর্চ অন করো"))
        assertEquals(ParsedCommand.Flashlight(false), CommandParser.parse("টর্চ অফ করো"))
        assertEquals(ParsedCommand.Volume(VolumeAction.UP), CommandParser.parse("ভলিউম আপ করো"))
        assertEquals(ParsedCommand.SetAlarm(hour24 = 7, minute = 30), CommandParser.parse("সকাল ৭টা ৩০ মিনিটে alarm দাও"))
        assertEquals(ParsedCommand.DialNumber("01712345678"), CommandParser.parse("০১৭১২৩৪৫৬৭৮ এ কল দাও"))
    }
}
