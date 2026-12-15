package com.saymon.smftavoice

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ActionResult(
    val success: Boolean,
    val messageBn: String,
    val needsAccessibilitySettings: Boolean = false
)

/**
 * Executes verified Phase 1 local Android system actions without AI.
 * - Uses <queries> (ACTION_MAIN + CATEGORY_LAUNCHER) for app launching on Android 11–15.
 * - Uses CameraManager.setTorchMode() WITHOUT requiring CAMERA permission (minSdk 26).
 * - Uses Intent.ACTION_DIAL ONLY (never ACTION_CALL).
 */
class DeviceActions(private val context: Context) {

    private var jokeIndex = 0

    fun openApp(appQuery: String): ActionResult {
        val normalizedQuery = normalizeAppQuery(appQuery)
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val exact = resolveInfos.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase(Locale.ROOT)
            label == normalizedQuery
        }
        val contains = exact ?: resolveInfos.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase(Locale.ROOT)
            val pkg = info.activityInfo.packageName.lowercase(Locale.ROOT)
            label.contains(normalizedQuery) || normalizedQuery.contains(label) || pkg.contains(normalizedQuery)
        }

        if (contains == null) {
            return ActionResult(
                success = false,
                messageBn = "\"$appQuery\" এই app-টি ফোনে পাইনি।"
            )
        }

        val packageName = contains.activityInfo.packageName
        val label = contains.loadLabel(pm).toString()
        val launchIntent = pm.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return ActionResult(
            success = false,
            messageBn = "$label খোলার জন্য launch intent পাওয়া যায়নি।"
        )

        return runCatching {
            context.startActivity(launchIntent)
            ActionResult(true, "$label খুলছি।")
        }.getOrElse {
            ActionResult(false, "$label খোলা যায়নি: ${it.localizedMessage ?: "অজানা ত্রুটি"}")
        }
    }

    fun youtubeSearch(query: String): ActionResult {
        val encoded = Uri.encode(query)
        val ytAppIntent = Intent(Intent.ACTION_SEARCH).apply {
            setPackage("com.google.android.youtube")
            putExtra("query", query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/results?search_query=$encoded")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            val pm = context.packageManager
            if (ytAppIntent.resolveActivity(pm) != null) {
                context.startActivity(ytAppIntent)
            } else {
                context.startActivity(webIntent)
            }
            ActionResult(true, "YouTube-এ \"$query\" খুঁজছি।")
        }.getOrElse {
            ActionResult(false, "YouTube খোলা যায়নি।")
        }
    }

    fun webSearch(query: String): ActionResult {
        val encoded = Uri.encode(query)
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=$encoded")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionResult(true, "Google-এ \"$query\" খুঁজছি।")
        }.getOrElse {
            ActionResult(false, "Browser খোলা যায়নি।")
        }
    }

    /**
     * Toggles flashlight using CameraManager.setTorchMode() without CAMERA permission.
     */
    fun setFlashlight(turnOn: Boolean): ActionResult {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ActionResult(false, "এই ফোনে flashlight service পাওয়া যায়নি।")

        return runCatching {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }

            if (cameraId == null) {
                ActionResult(false, "এই ডিভাইসে flash hardware পাওয়া যায়নি।")
            } else {
                cameraManager.setTorchMode(cameraId, turnOn)
                if (turnOn) {
                    ActionResult(true, "টর্চ জ্বালিয়ে দিয়েছি।")
                } else {
                    ActionResult(true, "টর্চ বন্ধ করেছি।")
                }
            }
        }.getOrElse { e ->
            ActionResult(false, "টর্চ নিয়ন্ত্রণ করা যায়নি: ${e.localizedMessage ?: "ডিভাইস ব্যস্ত"}")
        }
    }

    fun adjustVolume(action: VolumeAction): ActionResult {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionResult(false, "Audio service পাওয়া যায়নি।")

        return runCatching {
            when (action) {
                VolumeAction.UP -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE,
                        AudioManager.FLAG_SHOW_UI
                    )
                    ActionResult(true, "আওয়াজ বাড়িয়েছি।")
                }
                VolumeAction.DOWN -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER,
                        AudioManager.FLAG_SHOW_UI
                    )
                    ActionResult(true, "আওয়াজ কমিয়েছি।")
                }
                VolumeAction.MUTE -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_MUTE,
                        AudioManager.FLAG_SHOW_UI
                    )
                    ActionResult(true, "আওয়াজ mute করেছি।")
                }
            }
        }.getOrElse {
            ActionResult(false, "আওয়াজ পরিবর্তন করা যায়নি।")
        }
    }

    fun setAlarm(hour24: Int, minute: Int, label: String): ActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour24)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            val display = String.format(Locale.US, "%02d:%02d", hour24, minute)
            ActionResult(true, "$display টায় alarm সেট করার স্ক্রিন খুলেছি।")
        }.getOrElse {
            ActionResult(false, "ফোনে Clock/Alarm app পাওয়া যায়নি।")
        }
    }

    fun setTimer(seconds: Int, label: String): ActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            val formatted = when {
                seconds >= 3600 -> "${seconds / 3600} ঘণ্টা"
                seconds >= 60 -> "${seconds / 60} মিনিট"
                else -> "$seconds সেকেন্ড"
            }
            ActionResult(true, "$formatted-এর timer সেট করার স্ক্রিন খুলেছি।")
        }.getOrElse {
            ActionResult(false, "ফোনে Timer app পাওয়া যায়নি।")
        }
    }

    /**
     * Safety rule (Section 4.4 / 15.4): ONLY opens dial screen with ACTION_DIAL.
     * Direct calling (ACTION_CALL) is strictly prohibited.
     */
    fun dialNumber(phoneNumber: String): ActionResult {
        val sanitized = phoneNumber.filter { it.isDigit() || it == '+' }
        if (sanitized.length < 3) {
            return ActionResult(false, "সঠিক ফোন নম্বর পাওয়া যায়নি।")
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionResult(true, "$sanitized নম্বরের dial screen খুলেছি। কল করতে আপনি নিজে কল বাটন চাপুন।")
        }.getOrElse {
            ActionResult(false, "Dialer app খোলা যায়নি।")
        }
    }

    fun openWifiSettings(): ActionResult {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionResult(true, "Wi-Fi settings খুলেছি।")
        }.getOrElse {
            ActionResult(false, "Wi-Fi settings খোলা যায়নি।")
        }
    }

    fun openBluetoothSettings(): ActionResult {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            ActionResult(true, "Bluetooth settings খুলেছি।")
        }.getOrElse {
            ActionResult(false, "Bluetooth settings খোলা যায়নি।")
        }
    }

    fun getCurrentTime(language: String): ActionResult {
        val now = Date()
        return if (language.startsWith("en", ignoreCase = true)) {
            val fmt = SimpleDateFormat("h:mm a", Locale.US)
            ActionResult(true, "It is currently ${fmt.format(now)}.")
        } else {
            val fmt = SimpleDateFormat("h:mm a", Locale("bn", "BD"))
            ActionResult(true, "এখন সময় ${fmt.format(now)}।")
        }
    }

    fun getCurrentDate(language: String): ActionResult {
        val now = Date()
        return if (language.startsWith("en", ignoreCase = true)) {
            val fmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.US)
            ActionResult(true, "Today is ${fmt.format(now)}.")
        } else {
            val fmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("bn", "BD"))
            ActionResult(true, "আজ ${fmt.format(now)}।")
        }
    }

    fun getLocalJoke(language: String): ActionResult {
        val jokes = if (language.startsWith("en", ignoreCase = true)) {
            ENGLISH_JOKES
        } else {
            BANGLA_JOKES
        }
        val selected = jokes[jokeIndex % jokes.size]
        jokeIndex++
        return ActionResult(true, selected)
    }

    private fun normalizeAppQuery(raw: String): String {
        val lower = raw.trim().lowercase(Locale.ROOT)
        return BANGLA_APP_ALIASES[lower] ?: lower
    }

    companion object {
        private val BANGLA_APP_ALIASES = mapOf(
            "হোয়াটসঅ্যাপ" to "whatsapp",
            "হোয়াটসঅ্যাপ" to "whatsapp",
            "ইউটিউব" to "youtube",
            "ফেসবুক" to "facebook",
            "মেসেঞ্জার" to "messenger",
            "ইনস্টাগ্রাম" to "instagram",
            "সেটিংস" to "settings",
            "ক্যামেরা" to "camera",
            "ক্রোম" to "chrome",
            "গ্যালারি" to "gallery",
            "ক্যালকুলেটর" to "calculator",
            "ক্যালেন্ডার" to "calendar",
            "জিমেইল" to "gmail",
            "ম্যাপস" to "maps",
            "গুগল ম্যাপ" to "maps",
            "প্লে স্টোর" to "play store",
            "ক্লক" to "clock",
            "ঘড়ি" to "clock",
            "ফোন" to "phone",
            "মেসেজ" to "messages"
        )

        private val BANGLA_JOKES = listOf(
            "একদিন এক প্রোগ্রামার বাজারে গেল। বউ বলল, এক লিটার দুধ এনো, আর ডিম থাকলে ছয়টা এনো। প্রোগ্রামার ছয় লিটার দুধ নিয়ে ফিরল — কারণ দোকানে ডিম ছিল!",
            "শিক্ষক বললেন, বলো তো পৃথিবী ঘুরছে কেন? ছাত্র বলল, স্যার, দাঁড়িয়ে থাকতে থাকতে পা ব্যথা হয়ে যায় তো তাই!",
            "বন্ধু বলল, তোর ফোনের ব্যাটারি এত তাড়াতাড়ি শেষ হয় কেন? আমি বললাম, আমার মতো ওরও ধৈর্য কম!",
            "ডাক্তার বললেন, রাতে ভালো ঘুম হয়? রোগী বলল, হ্যাঁ ডাক্তার সাহেব, শুধু ফোনটা চার্জে দিলে ঘুম আসে না, মনে হয় ও একা একা কষ্ট পাচ্ছে!"
        )

        private val ENGLISH_JOKES = listOf(
            "Why do programmers prefer dark mode? Because light attracts bugs!",
            "A programmer's wife says, get a loaf of bread, and if they have eggs, get a dozen. He comes home with twelve loaves of bread.",
            "Why did the smartphone need glasses? Because it lost all its contacts!"
        )
    }
}
