package com.merchantspeaker.universal.core

/**
 * Defines a supported merchant or custom app whose payment notifications can be monitored.
 */
data class MerchantProfile(
    val id: String,
    val displayName: String,
    val spokenName: String,
    val packageNames: List<String>,
    val brandColorHex: Long,
    val isCustom: Boolean = false
)

object MerchantRegistry {

    val builtInMerchants: List<MerchantProfile> = listOf(
        MerchantProfile(
            id = "gopay",
            displayName = "GoPay Merchant",
            spokenName = "GoPay",
            packageNames = listOf("com.gojek.gopaymerchant"),
            brandColorHex = 0xFF009CDE
        ),
        MerchantProfile(
            id = "grab",
            displayName = "GrabMerchant",
            spokenName = "Grab",
            packageNames = listOf("com.grab.merchant"),
            brandColorHex = 0xFF00B14F
        ),
        MerchantProfile(
            id = "dana",
            displayName = "DANA / DANA Bisnis",
            spokenName = "DANA",
            packageNames = listOf("id.dana"),
            brandColorHex = 0xFF118EEA
        ),
        MerchantProfile(
            id = "shopee",
            displayName = "Shopee / Mitra Shopee",
            spokenName = "ShopeePay",
            packageNames = listOf("com.shopee.partner.id", "com.shopee.mitra.id", "com.shopee.id"),
            brandColorHex = 0xFFEE4D2D
        ),
        MerchantProfile(
            id = "ovo",
            displayName = "OVO / OVO Merchant",
            spokenName = "OVO",
            packageNames = listOf("id.ovo.merchant", "ovo.id"),
            brandColorHex = 0xFF4C3494
        ),
        MerchantProfile(
            id = "bca",
            displayName = "BCA Merchant",
            spokenName = "BCA",
            packageNames = listOf("com.bca.merchant"),
            brandColorHex = 0xFF00529C
        ),
        MerchantProfile(
            id = "bri",
            displayName = "BRI Merchant",
            spokenName = "BRI",
            packageNames = listOf("id.co.bri.merchant"),
            brandColorHex = 0xFF00529C
        ),
        MerchantProfile(
            id = "mandiri",
            displayName = "Livin' Merchant",
            spokenName = "Mandiri",
            packageNames = listOf("id.bmri.livinmerchant"),
            brandColorHex = 0xFFD97706
        ),
        MerchantProfile(
            id = "bni",
            displayName = "BNI Merchant",
            spokenName = "BNI",
            packageNames = listOf("id.co.bni.merchant"),
            brandColorHex = 0xFFF15A22
        )
    )

    fun allMerchants(customMerchants: List<MerchantProfile>): List<MerchantProfile> {
        return builtInMerchants + customMerchants
    }

    fun findById(id: String, customMerchants: List<MerchantProfile>): MerchantProfile? {
        return allMerchants(customMerchants).firstOrNull { it.id == id }
    }

    fun findEnabledMerchantForPackage(
        packageName: String,
        enabledIds: Set<String>,
        customMerchants: List<MerchantProfile>
    ): MerchantProfile? {
        return allMerchants(customMerchants).firstOrNull { merchant ->
            merchant.id in enabledIds &&
                merchant.packageNames.any { pkg -> pkg.equals(packageName, ignoreCase = true) }
        }
    }
}
