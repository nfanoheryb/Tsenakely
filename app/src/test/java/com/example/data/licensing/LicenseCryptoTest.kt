package com.example.data.licensing

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LicenseCryptoTest {

    private fun generateTestKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"))
        return kpg.generateKeyPair()
    }

    private fun signToken(
        kp: KeyPair,
        deviceId: String,
        plan: LicensePlan,
        maxUses: Int,
        nonce: Int
    ): String {
        val payload = ByteArray(11)
        payload[0] = 0x01
        System.arraycopy(LicenseCrypto.deviceHash4(deviceId), 0, payload, 1, 4)
        payload[5] = plan.code.toByte()
        payload[6] = maxUses.toByte()
        payload[7] = ((nonce ushr 24) and 0xFF).toByte()
        payload[8] = ((nonce ushr 16) and 0xFF).toByte()
        payload[9] = ((nonce ushr 8) and 0xFF).toByte()
        payload[10] = (nonce and 0xFF).toByte()

        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(kp.private)
        signer.update(payload)
        val raw64 = LicenseCrypto.derEcdsaToRaw64(signer.sign())
        return LicenseCrypto.TOKEN_PREFIX + LicenseCrypto.encodeBase64Url(payload + raw64)
    }

    @Test
    fun `trial expires after 7 days and unlocks with 1-month 1x code that dies after 1 use`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_lic_1", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val kp = generateTestKeyPair()
        val pubB64 = java.util.Base64.getEncoder().encodeToString(kp.public.encoded)
        val deviceId = "TSK-4F8A-9C21"
        var now = 1_700_000_000_000L

        val manager = LicenseManager.createForTesting(prefs, deviceId, pubB64) { now }
        assertTrue(manager.state.value.isUnlocked)
        assertEquals(LicenseStatus.TRIAL_ACTIVE, manager.state.value.status)
        assertEquals(7, manager.state.value.daysRemaining)

        // Day 8 -> expired
        now += 7 * LicenseManager.DAY_MS + 1000L
        manager.refreshStatus(now)
        assertFalse(manager.state.value.isUnlocked)
        assertEquals(LicenseStatus.EXPIRED, manager.state.value.status)

        // Wrong device code rejected
        val wrongDeviceToken = signToken(kp, "TSK-9999-AAAA", LicensePlan.ONE_MONTH, 1, 0x1001)
        val wrongRes = manager.activateCode(wrongDeviceToken, now)
        assertFalse(wrongRes.success)

        // Valid 1-month 1x code unlocks
        val oneTimeToken = signToken(kp, deviceId, LicensePlan.ONE_MONTH, 1, 0x1002)
        val okRes = manager.activateCode(oneTimeToken, now)
        assertTrue(okRes.success)
        assertTrue(manager.state.value.isUnlocked)
        assertEquals(LicenseStatus.PAID_ACTIVE, manager.state.value.status)
        assertEquals(30, manager.state.value.daysRemaining)

        // Reusing 1x code fails ("maty")
        val reuseRes = manager.activateCode(oneTimeToken, now + 1000L)
        assertFalse(reuseRes.success)
    }

    @Test
    fun `3x code works three times and dies on fourth and permanent unlocks forever`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_lic_2", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val kp = generateTestKeyPair()
        val pubB64 = java.util.Base64.getEncoder().encodeToString(kp.public.encoded)
        val deviceId = "TSK-7K9P-3M2X"
        var now = 1_700_000_000_000L

        val manager = LicenseManager.createForTesting(prefs, deviceId, pubB64) { now }
        val threeUseToken = signToken(kp, deviceId, LicensePlan.ONE_MONTH, 3, 0x2002)

        assertTrue(manager.activateCode(threeUseToken, now).success)
        assertTrue(manager.activateCode(threeUseToken, now).success)
        assertTrue(manager.activateCode(threeUseToken, now).success)
        assertFalse(manager.activateCode(threeUseToken, now).success)

        // Clock rollback blocks timed license until clock returns
        val futureNow = now + 2 * LicenseManager.DAY_MS
        manager.refreshStatus(futureNow)
        assertTrue(manager.state.value.isUnlocked)
        manager.refreshStatus(now) // rolled back 2 days
        assertFalse(manager.state.value.isUnlocked)
        assertEquals(LicenseStatus.CLOCK_TAMPERED, manager.state.value.status)

        // Return clock to normal -> unlocks again, then activate permanent
        manager.refreshStatus(futureNow)
        assertTrue(manager.state.value.isUnlocked)

        val permToken = signToken(kp, deviceId, LicensePlan.PERMANENT, 1, 0x3003)
        assertTrue(manager.activateCode(permToken, futureNow).success)
        assertEquals(LicenseStatus.PERMANENT_ACTIVE, manager.state.value.status)
        assertTrue(manager.state.value.isUnlocked)

        // Shop name update persists
        manager.updateShopName("Tsena Ravaka")
        assertEquals("Tsena Ravaka", manager.state.value.shopName)
    }
}
