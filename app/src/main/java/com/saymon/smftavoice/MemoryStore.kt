package com.saymon.smftavoice

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID

enum class MemoryCategory(val labelBn: String) {
    NAME("নাম"),
    PROJECT("প্রজেক্ট"),
    PREFERENCE("পছন্দ"),
    NOTE("অন্যান্য");

    companion object {
        fun fromName(raw: String?): MemoryCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOTE
    }
}

data class MemoryItem(
    val id: String = UUID.randomUUID().toString(),
    val category: MemoryCategory,
    val key: String,
    val value: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * Phase 3: Local personal memory store (filesDir/local_memory.json).
 * - Stores user's name, projects, preferences, and notes strictly on-device.
 * - Rejects sensitive secrets (password, OTP, PIN, CVV, API keys).
 * - Feeds concise context into AI system prompt while remaining fully viewable/editable/deletable.
 */
class MemoryStore(context: Context) {

    private val memoryFile = File(context.applicationContext.filesDir, MEMORY_FILE_NAME)

    fun loadAll(): List<MemoryItem> {
        if (!memoryFile.exists()) return emptyList()
        return runCatching {
            val raw = memoryFile.readText(Charsets.UTF_8)
            if (raw.isBlank()) return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val key = obj.optString("key", "").trim()
                    val value = obj.optString("value", "").trim()
                    if (key.isEmpty() || value.isEmpty()) continue
                    add(
                        MemoryItem(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            category = MemoryCategory.fromName(obj.optString("category", MemoryCategory.NOTE.name)),
                            key = key,
                            value = value,
                            updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun add(category: MemoryCategory, key: String, value: String): Result<MemoryItem> {
        val cleanKey = key.trim()
        val cleanVal = value.trim()
        if (cleanKey.isEmpty() || cleanVal.isEmpty()) {
            return Result.failure(IllegalArgumentException("শিরোনাম ও তথ্য দুটোই পূরণ করুন।"))
        }
        if (containsSensitiveSecret("$cleanKey $cleanVal")) {
            return Result.failure(
                SecurityException("নিরাপত্তার কারণে Password, OTP, PIN বা API key Memory-তে সংরক্ষণ করা যাবে না।")
            )
        }

        val current = loadAll().toMutableList()
        val item = MemoryItem(category = category, key = cleanKey, value = cleanVal)
        current.add(0, item)
        persist(current)
        return Result.success(item)
    }

    fun update(id: String, category: MemoryCategory, key: String, value: String): Result<MemoryItem> {
        val cleanKey = key.trim()
        val cleanVal = value.trim()
        if (cleanKey.isEmpty() || cleanVal.isEmpty()) {
            return Result.failure(IllegalArgumentException("শিরোনাম ও তথ্য দুটোই পূরণ করুন।"))
        }
        if (containsSensitiveSecret("$cleanKey $cleanVal")) {
            return Result.failure(
                SecurityException("নিরাপত্তার কারণে Password, OTP, PIN বা API key Memory-তে সংরক্ষণ করা যাবে না।")
            )
        }

        val current = loadAll().toMutableList()
        val idx = current.indexOfFirst { it.id == id }
        if (idx < 0) {
            return Result.failure(NoSuchElementException("Memory আইটেমটি পাওয়া যায়নি।"))
        }
        val updated = current[idx].copy(
            category = category,
            key = cleanKey,
            value = cleanVal,
            updatedAtMs = System.currentTimeMillis()
        )
        current[idx] = updated
        persist(current)
        return Result.success(updated)
    }

    fun delete(id: String): Boolean {
        val current = loadAll().toMutableList()
        val removed = current.removeAll { it.id == id }
        if (removed) persist(current)
        return removed
    }

    fun clearAll() {
        runCatching {
            if (memoryFile.exists()) memoryFile.delete()
        }
    }

    fun buildPromptContext(): String {
        val items = loadAll()
        if (items.isEmpty()) return ""
        return buildString {
            appendLine("User-এর সংরক্ষিত local memory (ব্যক্তিগত প্রসঙ্গ হিসেবে ব্যবহার করো):")
            items.take(MAX_PROMPT_MEMORIES).forEach { item ->
                appendLine("- [${item.category.labelBn}] ${item.key}: ${item.value}")
            }
        }.trim()
    }

    private fun persist(items: List<MemoryItem>) {
        runCatching {
            val arr = JSONArray()
            items.take(MAX_STORED_MEMORIES).forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("category", item.category.name)
                        put("key", item.key)
                        put("value", item.value)
                        put("updatedAtMs", item.updatedAtMs)
                    }
                )
            }
            memoryFile.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    companion object {
        private const val MEMORY_FILE_NAME = "local_memory.json"
        private const val MAX_STORED_MEMORIES = 100
        private const val MAX_PROMPT_MEMORIES = 20

        fun containsSensitiveSecret(text: String): Boolean {
            val lower = text.lowercase(Locale.ROOT)
            val blockedTerms = listOf(
                "password", "পাসওয়ার্ড", "পাসওয়ার্ড", "\\botp\\b", "ওটিপি",
                "\\bpin\\b", "পিন", "\\bcvv\\b", "sk-[a-z0-9_\\-]{8,}",
                "gsk_[a-z0-9_\\-]{8,}", "aiza[a-z0-9_\\-]{12,}"
            )
            return blockedTerms.any { Regex(it).containsMatchIn(lower) }
        }
    }
}
