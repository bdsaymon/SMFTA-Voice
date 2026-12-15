package com.saymon.smftavoice

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MemoryStoreTest {

    private lateinit var store: MemoryStore

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        store = MemoryStore(context)
        store.clearAll()
    }

    @Test
    fun supportsFullCrudAndPromptContextInjection() {
        val added1 = store.add(MemoryCategory.NAME, "নাম", "Saymon Hasan")
        val added2 = store.add(MemoryCategory.PROJECT, "মূল অ্যাপ", "SMFTA Voice Android")
        assertTrue(added1.isSuccess)
        assertTrue(added2.isSuccess)
        assertEquals(2, store.loadAll().size)

        val itemId = added2.getOrThrow().id
        val updated = store.update(itemId, MemoryCategory.PROJECT, "মূল অ্যাপ", "SMFTA Voice (POCO C81 Pro)")
        assertTrue(updated.isSuccess)
        assertEquals("SMFTA Voice (POCO C81 Pro)", store.loadAll().first { it.id == itemId }.value)

        val promptCtx = store.buildPromptContext()
        assertTrue(promptCtx.contains("Saymon Hasan"))
        assertTrue(promptCtx.contains("SMFTA Voice (POCO C81 Pro)"))

        val systemPrompt = AiClient.buildSystemPrompt("SMFTA Voice", promptCtx)
        assertTrue(systemPrompt.contains("Saymon Hasan"))

        assertTrue(store.delete(itemId))
        assertEquals(1, store.loadAll().size)

        store.clearAll()
        assertTrue(store.loadAll().isEmpty())
    }

    @Test
    fun blocksStoringPasswordsOtpsAndApiKeysInMemory() {
        assertTrue(store.add(MemoryCategory.NOTE, "Gmail password", "secret123").isFailure)
        assertTrue(store.add(MemoryCategory.NOTE, "Bank OTP", "458912").isFailure)
        assertTrue(store.add(MemoryCategory.NOTE, "Groq key", "gsk_1234567890abcdef").isFailure)
        assertTrue(store.loadAll().isEmpty())
    }
}
