package com.saymon.smftavoice

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LicenseManagerTest {

    private lateinit var manager: LicenseManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        manager = LicenseManager(context)
        manager.deactivateKey()
        manager.setMode(LicenseMode.OWNER_PERSONAL)
    }

    @Test
    fun ownerPersonalModeAllowsFullAccessWithoutKey() {
        val status = manager.getStatus(nowYyyyMm = 202612)
        assertEquals(LicenseMode.OWNER_PERSONAL, status.mode)
        assertTrue(status.isLicensed)
        assertTrue(manager.isAccessAllowed(nowYyyyMm = 202612))
    }

    @Test
    fun commercialModeBlocksUnlicensedAndAcceptsValidSignedKey() {
        manager.setMode(LicenseMode.COMMERCIAL)
        assertFalse(manager.isAccessAllowed(nowYyyyMm = 202612))

        val validKey = LicenseManager.generateSignedKey(
            tier = LicenseTier.PRO,
            holderCode = "SAYM",
            expiryYyyyMm = "202812"
        )
        val activation = manager.activateKey(validKey, nowYyyyMm = 202612)
        assertTrue(activation.isSuccess)
        assertTrue(manager.isAccessAllowed(nowYyyyMm = 202612))
        assertEquals(LicenseTier.PRO, activation.getOrThrow().tier)
        assertTrue(activation.getOrThrow().maskedKey.contains("••••"))

        manager.deactivateKey()
        assertFalse(manager.isAccessAllowed(nowYyyyMm = 202612))
    }

    @Test
    fun rejectsTamperedMalformedAndExpiredKeys() {
        val valid = LicenseManager.generateSignedKey(LicenseTier.STANDARD, "USER", "202801")
        val tampered = valid.dropLast(1) + if (valid.last() == 'A') 'B' else 'A'
        assertTrue(LicenseManager.validateKey(tampered, nowYyyyMm = 202612).isFailure)

        assertTrue(LicenseManager.validateKey("INVALID-KEY-123", nowYyyyMm = 202612).isFailure)

        val expired = LicenseManager.generateSignedKey(LicenseTier.PRO, "OLD1", "202512")
        assertTrue(LicenseManager.validateKey(expired, nowYyyyMm = 202612).isFailure)
    }
}
