package com.saymon.smftavoice

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class ProviderPreset(
    val label: String,
    val baseUrl: String,
    val defaultModel: String,
    val defaultVisionModel: String,
    val noteBn: String
) {
    GROQ(
        label = "Groq",
        baseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "openai/gpt-oss-20b",
        defaultVisionModel = "gemini-2.5-flash",
        noteBn = "Default (দ্রুত, text-only)"
    ),
    GEMINI(
        label = "Gemini",
        baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
        defaultModel = "gemini-2.5-flash",
        defaultVisionModel = "gemini-2.5-flash",
        noteBn = "Chat ও Vision (Phase 3) সাপোর্ট"
    ),
    CUSTOM(
        label = "Custom",
        baseUrl = "",
        defaultModel = "",
        defaultVisionModel = "",
        noteBn = "যেকোনো OpenAI-compatible server"
    )
}

enum class VoiceGender(val key: String, val labelBn: String) {
    FEMALE("female", "Female"),
    MALE("male", "Male");

    companion object {
        fun fromKey(value: String?): VoiceGender =
            entries.firstOrNull { it.key.equals(value, ignoreCase = true) } ?: FEMALE
    }
}

data class AppSettings(
    val baseUrl: String = ProviderPreset.GROQ.baseUrl,
    val model: String = ProviderPreset.GROQ.defaultModel,
    val visionModel: String = "gemini-2.5-flash",
    val language: String = "bn-BD",
    val personaName: String = "SMFTA Voice",
    val ttsEnabled: Boolean = true,
    val ttsVoiceGender: VoiceGender = VoiceGender.FEMALE,
    val floatingHudEnabled: Boolean = false,
    val wakeWordEnabled: Boolean = false
)

enum class ChatRole { USER, ASSISTANT, SYSTEM_BLOCK, SYSTEM_INFO }

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: ChatRole,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

class Prefs(context: Context) {

    private val appContext = context.applicationContext
    private val sp: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val chatHistoryFile = File(appContext.filesDir, CHAT_HISTORY_FILE)
    private val actionLogFile = File(appContext.filesDir, ACTION_LOG_FILE)

    fun loadSettings(): AppSettings = AppSettings(
        baseUrl = sp.getString(KEY_BASE_URL, ProviderPreset.GROQ.baseUrl)
            ?.ifBlank { ProviderPreset.GROQ.baseUrl }
            ?: ProviderPreset.GROQ.baseUrl,
        model = sp.getString(KEY_MODEL, ProviderPreset.GROQ.defaultModel)
            ?.ifBlank { ProviderPreset.GROQ.defaultModel }
            ?: ProviderPreset.GROQ.defaultModel,
        visionModel = sp.getString(KEY_VISION_MODEL, "gemini-2.5-flash") ?: "gemini-2.5-flash",
        language = sp.getString(KEY_LANGUAGE, "bn-BD") ?: "bn-BD",
        personaName = sp.getString(KEY_PERSONA_NAME, "SMFTA Voice")
            ?.ifBlank { "SMFTA Voice" }
            ?: "SMFTA Voice",
        ttsEnabled = sp.getBoolean(KEY_TTS_ENABLED, true),
        ttsVoiceGender = VoiceGender.fromKey(sp.getString(KEY_TTS_VOICE_GENDER, VoiceGender.FEMALE.key)),
        floatingHudEnabled = sp.getBoolean(KEY_FLOATING_HUD_ENABLED, false),
        wakeWordEnabled = sp.getBoolean(KEY_WAKE_WORD_ENABLED, false)
    )

    fun saveSettings(settings: AppSettings) {
        sp.edit()
            .putString(KEY_BASE_URL, settings.baseUrl.trim())
            .putString(KEY_MODEL, settings.model.trim())
            .putString(KEY_VISION_MODEL, settings.visionModel.trim())
            .putString(KEY_LANGUAGE, settings.language)
            .putString(KEY_PERSONA_NAME, settings.personaName.trim().ifBlank { "SMFTA Voice" })
            .putBoolean(KEY_TTS_ENABLED, settings.ttsEnabled)
            .putString(KEY_TTS_VOICE_GENDER, settings.ttsVoiceGender.key)
            .putBoolean(KEY_FLOATING_HUD_ENABLED, settings.floatingHudEnabled)
            .putBoolean(KEY_WAKE_WORD_ENABLED, settings.wakeWordEnabled)
            .apply()
    }

    fun setFloatingHudEnabled(enabled: Boolean) {
        sp.edit().putBoolean(KEY_FLOATING_HUD_ENABLED, enabled).apply()
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        sp.edit().putBoolean(KEY_WAKE_WORD_ENABLED, enabled).apply()
    }

    fun setLanguage(language: String) {
        sp.edit().putString(KEY_LANGUAGE, language).apply()
    }

    /**
     * Encrypts and stores the BYO API key using Android Keystore AES/GCM/NoPadding.
     * Never writes plaintext keys to SharedPreferences or logs.
     */
    fun saveApiKey(plainKey: String): Result<Unit> {
        val trimmed = plainKey.trim()
        if (trimmed.isEmpty()) {
            clearApiKey()
            return Result.success(Unit)
        }
        return runCatching {
            val secretKey = getOrCreateAesKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))

            val payload = ByteArray(1 + iv.size + cipherBytes.size)
            payload[0] = iv.size.toByte()
            System.arraycopy(iv, 0, payload, 1, iv.size)
            System.arraycopy(cipherBytes, 0, payload, 1 + iv.size, cipherBytes.size)

            val encoded = Base64.encodeToString(payload, Base64.NO_WRAP)
            val suffix = if (trimmed.length >= 4) trimmed.takeLast(4) else ""
            sp.edit()
                .putString(KEY_API_KEY_ENC, encoded)
                .putString(KEY_API_KEY_SUFFIX, suffix)
                .apply()
        }
    }

    fun getApiKey(): String {
        val encoded = sp.getString(KEY_API_KEY_ENC, null) ?: return ""
        return runCatching {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            if (payload.size < 2) return ""
            val ivLen = payload[0].toInt() and 0xFF
            if (ivLen <= 0 || payload.size <= 1 + ivLen) return ""
            val iv = payload.copyOfRange(1, 1 + ivLen)
            val cipherBytes = payload.copyOfRange(1 + ivLen, payload.size)

            val secretKey = getExistingAesKey() ?: return ""
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun hasApiKey(): Boolean = !sp.getString(KEY_API_KEY_ENC, null).isNullOrBlank()

    fun getMaskedApiKey(): String {
        if (!hasApiKey()) return ""
        val suffix = sp.getString(KEY_API_KEY_SUFFIX, "").orEmpty()
        return if (suffix.isNotEmpty()) "••••••••$suffix" else "••••••••"
    }

    fun clearApiKey() {
        sp.edit()
            .remove(KEY_API_KEY_ENC)
            .remove(KEY_API_KEY_SUFFIX)
            .apply()
    }

    fun loadChatHistory(): List<ChatMessage> {
        if (!chatHistoryFile.exists()) return emptyList()
        return runCatching {
            val raw = chatHistoryFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) return emptyList()
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val roleName = obj.optString("role", ChatRole.ASSISTANT.name)
                    val role = ChatRole.entries.firstOrNull { it.name == roleName } ?: ChatRole.ASSISTANT
                    add(
                        ChatMessage(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            role = role,
                            text = obj.optString("text", ""),
                            timestampMs = obj.optLong("timestampMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveChatHistory(messages: List<ChatMessage>) {
        runCatching {
            val trimmed = if (messages.size > MAX_SAVED_MESSAGES) {
                messages.takeLast(MAX_SAVED_MESSAGES)
            } else {
                messages
            }
            val array = JSONArray()
            trimmed.forEach { msg ->
                array.put(
                    JSONObject().apply {
                        put("id", msg.id)
                        put("role", msg.role.name)
                        put("text", msg.text)
                        put("timestampMs", msg.timestampMs)
                    }
                )
            }
            chatHistoryFile.writeText(array.toString(), Charsets.UTF_8)
        }
    }

    fun clearChatHistory() {
        runCatching {
            if (chatHistoryFile.exists()) chatHistoryFile.delete()
        }
    }

    fun exportChatHistoryText(): String {
        val messages = loadChatHistory()
        if (messages.isEmpty()) return ""
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return buildString {
            appendLine("=== SMFTA Voice Chat History ===")
            appendLine()
            messages.forEach { msg ->
                val time = fmt.format(Date(msg.timestampMs))
                val speaker = when (msg.role) {
                    ChatRole.USER -> "You"
                    ChatRole.ASSISTANT -> "SMFTA Voice"
                    ChatRole.SYSTEM_BLOCK -> "Safety Block"
                    ChatRole.SYSTEM_INFO -> "System"
                }
                appendLine("[$time] $speaker: ${msg.text}")
            }
        }
    }

    fun appendActionLog(action: String, success: Boolean, detail: String) {
        // Never write secrets, passwords, or OTPs into action logs.
        val safeDetail = detail
            .replace(Regex("(?i)(bearer\\s+\\S+|sk-[A-Za-z0-9_\\-]+|gsk_[A-Za-z0-9_\\-]+|AIza[A-Za-z0-9_\\-]+)"), "[REDACTED]")
            .take(180)
        runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            val status = if (success) "OK" else "FAIL"
            val line = "${fmt.format(Date())} | $status | $action | $safeDetail\n"
            actionLogFile.appendText(line, Charsets.UTF_8)
            if (actionLogFile.length() > MAX_LOG_BYTES) {
                val tail = actionLogFile.readLines().takeLast(120).joinToString("\n") + "\n"
                actionLogFile.writeText(tail, Charsets.UTF_8)
            }
        }
    }

    fun loadActionLogs(limit: Int = 30): List<String> {
        if (!actionLogFile.exists()) return emptyList()
        return runCatching {
            actionLogFile.readLines(Charsets.UTF_8)
                .filter { it.isNotBlank() }
                .takeLast(limit)
                .asReversed()
        }.getOrDefault(emptyList())
    }

    fun clearActionLogs() {
        runCatching {
            if (actionLogFile.exists()) actionLogFile.delete()
        }
    }

    private fun getExistingAesKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateAesKey(): SecretKey {
        getExistingAesKey()?.let { return it }
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "smfta_voice_prefs"
        private const val CHAT_HISTORY_FILE = "chat_history.json"
        private const val ACTION_LOG_FILE = "action_log.txt"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "smfta_voice_api_key_aes_gcm"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val MAX_SAVED_MESSAGES = 200
        private const val MAX_LOG_BYTES = 64 * 1024L

        private const val KEY_BASE_URL = "base_url"
        private const val KEY_MODEL = "model"
        private const val KEY_VISION_MODEL = "vision_model"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_PERSONA_NAME = "persona_name"
        private const val KEY_TTS_ENABLED = "tts_enabled"
        private const val KEY_TTS_VOICE_GENDER = "tts_voice_gender"
        private const val KEY_FLOATING_HUD_ENABLED = "floating_hud_enabled"
        private const val KEY_WAKE_WORD_ENABLED = "wake_word_enabled"
        private const val KEY_API_KEY_ENC = "api_key_enc_v1"
        private const val KEY_API_KEY_SUFFIX = "api_key_suffix"
    }
}
