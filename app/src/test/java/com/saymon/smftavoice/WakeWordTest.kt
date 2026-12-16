package com.saymon.smftavoice

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WakeWordTest {

    @Test
    fun buildsExactCustomPhoneticGrammarJson() {
        val json = WakeWordService.buildGrammarJson()
        val arr = JSONArray(json)
        val items = (0 until arr.length()).map { arr.getString(it) }
        assertEquals(listOf("hey smfta", "hey simfta", "hey smifta", "[unk]"), items)
    }

    @Test
    fun detectsWakeWordVariantsAndIgnoresUnknownSpeech() {
        assertTrue(WakeWordService.detectWakePhraseInHypothesis("""{"partial":"hey smfta"}""", "partial"))
        assertTrue(WakeWordService.detectWakePhraseInHypothesis("""{"text":"hey simfta"}""", "text"))
        assertTrue(WakeWordService.detectWakePhraseInHypothesis("""{"text":"hey smifta"}""", "text"))
        assertFalse(WakeWordService.detectWakePhraseInHypothesis("""{"text":"[unk]"}""", "text"))
        assertFalse(WakeWordService.detectWakePhraseInHypothesis("""{"partial":"hello world"}""", "partial"))
        assertFalse(WakeWordService.detectWakePhraseInHypothesis("not-json", "text"))
    }

    @Test
    fun enforcesHttpsAllowlistedModelUrl() {
        assertTrue(VoskModelManager.isAllowedModelUrl(VoskModelManager.MODEL_URL))
        assertFalse(VoskModelManager.isAllowedModelUrl("http://alphacephei.com/vosk/models/model.zip"))
        assertFalse(VoskModelManager.isAllowedModelUrl("https://evil.example.com/model.zip"))
    }

    @Test
    fun blocksZipSlipAndExecutableEntriesDuringModelExtraction() {
        val tempDir = Files.createTempDirectory("vosk_sec_test").toFile()
        try {
            val dest = File(tempDir, "dest").apply { mkdirs() }

            // 1. Zip-Slip attack entry
            val slipZip = File(tempDir, "slip.zip")
            ZipOutputStream(FileOutputStream(slipZip)).use { zos ->
                zos.putNextEntry(ZipEntry("model/../../evil.txt"))
                zos.write("bad".toByteArray())
                zos.closeEntry()
            }
            try {
                VoskModelManager.extractZipSafely(slipZip, dest)
                fail("Expected SecurityException for Zip-Slip path")
            } catch (e: SecurityException) {
                assertTrue(e.message.orEmpty().contains("Zip-Slip"))
            }

            // 2. Executable binary entry (.so) blocked for Play DCL compliance
            val execZip = File(tempDir, "exec.zip")
            ZipOutputStream(FileOutputStream(execZip)).use { zos ->
                zos.putNextEntry(ZipEntry("model/libevil.so"))
                zos.write("elf".toByteArray())
                zos.closeEntry()
            }
            try {
                VoskModelManager.extractZipSafely(execZip, dest)
                fail("Expected SecurityException for .so executable entry")
            } catch (e: SecurityException) {
                assertTrue(e.message.orEmpty().contains("Executable"))
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun calculatesFalseTriggerRatePercentageAccurately() {
        val empty = WakeWordStats(triggerCount = 0, falseTriggerCount = 0)
        assertEquals(0, empty.falseTriggerRatePercent())

        val stats = WakeWordStats(triggerCount = 10, falseTriggerCount = 2)
        assertEquals(20, stats.falseTriggerRatePercent())

        val capped = WakeWordStats(triggerCount = 2, falseTriggerCount = 5)
        assertEquals(100, capped.falseTriggerRatePercent())
    }
}
