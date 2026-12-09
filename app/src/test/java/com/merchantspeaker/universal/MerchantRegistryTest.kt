package com.merchantspeaker.universal

import com.merchantspeaker.universal.core.MerchantProfile
import com.merchantspeaker.universal.core.MerchantRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MerchantRegistryTest {

    @Test
    fun `matches enabled built-in merchant packages`() {
        val enabled = setOf("gopay", "grab", "dana")
        val gopay = MerchantRegistry.findEnabledMerchantForPackage("com.gojek.gopaymerchant", enabled, emptyList())
        val grab = MerchantRegistry.findEnabledMerchantForPackage("com.grab.merchant", enabled, emptyList())
        val shopeeDisabled = MerchantRegistry.findEnabledMerchantForPackage("com.shopee.mitra.id", enabled, emptyList())

        assertNotNull(gopay)
        assertEquals("GoPay", gopay!!.spokenName)
        assertNotNull(grab)
        assertEquals("Grab", grab!!.spokenName)
        assertNull(shopeeDisabled)
    }

    @Test
    fun `matches custom merchant when enabled`() {
        val custom = listOf(
            MerchantProfile(
                id = "custom_kasir",
                displayName = "Kasirku",
                spokenName = "Kasirku",
                packageNames = listOf("com.toko.kasirku"),
                brandColorHex = 0xFF6366F1,
                isCustom = true
            )
        )
        val found = MerchantRegistry.findEnabledMerchantForPackage(
            packageName = "com.toko.kasirku",
            enabledIds = setOf("custom_kasir"),
            customMerchants = custom
        )
        assertNotNull(found)
        assertEquals("Kasirku", found!!.displayName)
    }
}
