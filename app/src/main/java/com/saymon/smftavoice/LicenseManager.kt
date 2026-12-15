package com.saymon.smftavoice

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale

enum class LicenseMode(val key: String, val labelBn: String) {
    OWNER_PERSONAL("owner_personal", "Owner / Personal (License ছাড়া)"),
    COMMERCIAL("commercial", "Commercial (Activation Gate)");

    companion object {
        fun fromKey(raw: String?): LicenseMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: OWNER_PERSONAL
    }
}

enum class LicenseTier(val code: String) {
    STANDARD("STD"),
    PRO("PRO");

    companion object {
        fun fromCode(code: String): LicenseTier? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

data class LicenseStatus(
    val mode: LicenseMode = LicenseMode.OWNER_PERSONAL,
    val isLicensed: Boolean = true,
    val tier: LicenseTier? = null,
    val expiryYyyyMm: String = "",
    val maskedKey: String = "",
    val statusMessageBn: String = "Owner/Personal mode সক্রিয় — কোনো license ছাড়াই সব ফিচার চলবে (BYO API key নীতি প্রযোজ্য)।"
)

/**
 * Phase 4: Optional commercial activation gate with Owner/Personal bypass (Section 3.4 & 15.5).
 * - Owner/Personal mode requires NO license key.
 * - Commercial mode enforces offline signed key validation (SMFTA-<TIER>-<CODE4>-<YYYYMM>-<SIG8>).
 * - API cost policy (mandatory): BYO API key always applies; never embeds or unlocks any shared provider API key.
 */
class LicenseManager(context: Context) {

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getMode(): LicenseMode = LicenseMode.fromKey(sp.getString(KEY_MODE, LicenseMode.OWNER_PERSONAL.key))

    fun setMode(mode: LicenseMode): LicenseStatus {
        sp.edit().putString(KEY_MODE, mode.key).apply()
        return getStatus()
    }

    fun getStatus(nowYyyyMm: Int = currentYearMonth()): LicenseStatus {
        val mode = getMode()
        if (mode == LicenseMode.OWNER_PERSONAL) {
            return LicenseStatus(
                mode = LicenseMode.OWNER_PERSONAL,
                isLicensed = true,
                statusMessageBn = "Owner / Personal mode চালু — license ছাড়াই সব ফিচার ব্যবহার করা যাবে (নিজের BYO API key ব্যবহার হবে)।"
            )
        }

        val savedKey = sp.getString(KEY_ACTIVATED_LICENSE, "").orEmpty()
        if (savedKey.isBlank()) {
            return LicenseStatus(
                mode = LicenseMode.COMMERCIAL,
                isLicensed = false,
                statusMessageBn = "Commercial mode-এ app ব্যবহার করতে বৈধ license key দিয়ে activate করুন। (BYO API key সবসময় আলাদা।)"
            )
        }

        val validation = validateKey(savedKey, nowYyyyMm)
        return if (validation.isSuccess) {
            val info = validation.getOrThrow()
            LicenseStatus(
                mode = LicenseMode.COMMERCIAL,
                isLicensed = true,
                tier = info.tier,
                expiryYyyyMm = info.expiryYyyyMm,
                maskedKey = maskLicenseKey(savedKey),
                statusMessageBn = "Commercial License সক্রিয় (${info.tier.code}, মেয়াদ: ${formatExpiry(info.expiryYyyyMm)})। BYO API key নীতি প্রযোজ্য।"
            )
        } else {
            LicenseStatus(
                mode = LicenseMode.COMMERCIAL,
                isLicensed = false,
                maskedKey = maskLicenseKey(savedKey),
                statusMessageBn = validation.exceptionOrNull()?.message
                    ?: "License key বৈধ নয় বা মেয়াদ শেষ হয়েছে।"
            )
        }
    }

    fun isAccessAllowed(nowYyyyMm: Int = currentYearMonth()): Boolean = getStatus(nowYyyyMm).isLicensed

    fun activateKey(rawKey: String, nowYyyyMm: Int = currentYearMonth()): Result<LicenseStatus> {
        val normalized = rawKey.trim().uppercase(Locale.ROOT)
        val validation = validateKey(normalized, nowYyyyMm)
        if (validation.isFailure) {
            return Result.failure(validation.exceptionOrNull() ?: IllegalArgumentException("ভুল license key।"))
        }
        sp.edit()
            .putString(KEY_MODE, LicenseMode.COMMERCIAL.key)
            .putString(KEY_ACTIVATED_LICENSE, normalized)
            .apply()
        return Result.success(getStatus(nowYyyyMm))
    }

    fun deactivateKey(): LicenseStatus {
        sp.edit().remove(KEY_ACTIVATED_LICENSE).apply()
        return getStatus()
    }

    data class ValidatedKeyInfo(
        val tier: LicenseTier,
        val holderCode: String,
        val expiryYyyyMm: String
    )

    companion object {
        private const val PREFS_NAME = "smfta_license_prefs"
        private const val KEY_MODE = "license_mode"
        private const val KEY_ACTIVATED_LICENSE = "activated_license_key"
        private const val SIGNATURE_DOMAIN = "SMFTA-VOICE-LICENSE-V1-BYO-KEY"

        fun currentYearMonth(): Int {
            val cal = Calendar.getInstance()
            return cal.get(Calendar.YEAR) * 100 + (cal.get(Calendar.MONTH) + 1)
        }

        fun generateSignedKey(
            tier: LicenseTier,
            holderCode: String,
            expiryYyyyMm: String
        ): String {
            val cleanHolder = holderCode.uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }.padEnd(4, 'X').take(4)
            val cleanExpiry = expiryYyyyMm.filter { it.isDigit() }.take(6)
            require(cleanExpiry.length == 6) { "Expiry must be YYYYMM" }
            val sig = computeSignatureHex(tier.code, cleanHolder, cleanExpiry)
            return "SMFTA-${tier.code}-$cleanHolder-$cleanExpiry-$sig"
        }

        fun validateKey(
            rawKey: String,
            nowYyyyMm: Int = currentYearMonth()
        ): Result<ValidatedKeyInfo> {
            val normalized = rawKey.trim().uppercase(Locale.ROOT)
            val parts = normalized.split("-")
            if (parts.size != 5 || parts[0] != "SMFTA") {
                return Result.failure(IllegalArgumentException("License key-এর ফরম্যাট সঠিক নয় (SMFTA-PRO-XXXX-YYYYMM-SIG8)।"))
            }
            val tier = LicenseTier.fromCode(parts[1])
                ?: return Result.failure(IllegalArgumentException("অজানা license tier: ${parts[1]}"))
            val holder = parts[2]
            if (!Regex("^[A-Z0-9]{4}$").matches(holder)) {
                return Result.failure(IllegalArgumentException("Holder code অবৈধ।"))
            }
            val expiryStr = parts[3]
            val expiryInt = expiryStr.toIntOrNull()
            if (expiryStr.length != 6 || expiryInt == null || (expiryInt % 100) !in 1..12) {
                return Result.failure(IllegalArgumentException("License মেয়াদের ফরম্যাট সঠিক নয়।"))
            }
            val providedSig = parts[4]
            val expectedSig = computeSignatureHex(tier.code, holder, expiryStr)
            if (!constantTimeEquals(providedSig, expectedSig)) {
                return Result.failure(SecurityException("License key signature যাচাই ব্যর্থ হয়েছে।"))
            }
            if (expiryInt < nowYyyyMm) {
                return Result.failure(IllegalStateException("এই License key-এর মেয়াদ ($expiryStr) শেষ হয়ে গেছে।"))
            }
            return Result.success(ValidatedKeyInfo(tier = tier, holderCode = holder, expiryYyyyMm = expiryStr))
        }

        fun maskLicenseKey(rawKey: String): String {
            val parts = rawKey.trim().uppercase(Locale.ROOT).split("-")
            return if (parts.size == 5) {
                "${parts[0]}-${parts[1]}-••••-${parts[3]}-••••${parts[4].takeLast(4)}"
            } else {
                "••••••••"
            }
        }

        private fun formatExpiry(yyyyMm: String): String =
            if (yyyyMm.length == 6) "${yyyyMm.substring(0, 4)}-${yyyyMm.substring(4, 6)}" else yyyyMm

        private fun computeSignatureHex(tierCode: String, holder: String, expiry: String): String {
            val input = "$SIGNATURE_DOMAIN|$tierCode|$holder|$expiry"
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return digest.take(4).joinToString("") { "%02X".format(it) }
        }

        private fun constantTimeEquals(a: String, b: String): Boolean {
            if (a.length != b.length) return false
            var diff = 0
            for (i in a.indices) {
                diff = diff or (a[i].code xor b[i].code)
            }
            return diff == 0
        }
    }
}
