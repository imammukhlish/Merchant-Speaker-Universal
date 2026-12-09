package com.merchantspeaker.universal

import com.merchantspeaker.universal.core.MerchantRegistry
import com.merchantspeaker.universal.core.UniversalNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UniversalNotificationParserTest {

    private val gopay = MerchantRegistry.builtInMerchants.first { it.id == "gopay" }
    private val grab = MerchantRegistry.builtInMerchants.first { it.id == "grab" }
    private val dana = MerchantRegistry.builtInMerchants.first { it.id == "dana" }

    @Test
    fun `parses GoPay static QRIS notification`() {
        val parsed = UniversalNotificationParser.parse(
            merchant = gopay,
            title = "Pembayaran QRIS statis diterima",
            text = "Rp 50.000 di Toko Kalonta, Kb. Jeruk.",
            bigText = null
        )
        assertNotNull(parsed)
        assertEquals(50_000L, parsed!!.amount)
        assertEquals("GoPay", parsed.merchantSpokenName)
        assertEquals("Toko Kalonta, Kb. Jeruk", parsed.outletOrSender)
    }

    @Test
    fun `parses GrabMerchant and DANA Bisnis incoming payment notifications`() {
        val grabParsed = UniversalNotificationParser.parse(
            merchant = grab,
            title = "Pembayaran diterima",
            text = "Anda menerima pembayaran sebesar Rp 35.000 melalui GrabFood.",
            bigText = null
        )
        assertNotNull(grabParsed)
        assertEquals(35_000L, grabParsed!!.amount)
        assertEquals("Grab", grabParsed.merchantSpokenName)

        val danaParsed = UniversalNotificationParser.parse(
            merchant = dana,
            title = "Uang masuk Rp 120.000",
            text = "Kamu menerima pembayaran QRIS Rp 120.000 dari Budi.",
            bigText = null
        )
        assertNotNull(danaParsed)
        assertEquals(120_000L, danaParsed!!.amount)
        assertEquals("DANA", danaParsed.merchantSpokenName)
        assertEquals("Budi", danaParsed.outletOrSender)
    }

    @Test
    fun `rejects payouts, promos, refunds, and failures across merchants`() {
        assertNull(
            UniversalNotificationParser.parse(
                merchant = gopay,
                title = "Pencairan dana berhasil",
                text = "Proses pencairan dana sebesar Rp1.033.777 telah selesai.",
                bigText = null
            )
        )
        assertNull(
            UniversalNotificationParser.parse(
                merchant = dana,
                title = "Promo Cashback Rp 25.000",
                text = "Klaim voucher diskon sekarang!",
                bigText = null
            )
        )
        assertNull(
            UniversalNotificationParser.parse(
                merchant = grab,
                title = "Pengembalian dana berhasil",
                text = "Refund Rp 18.000 diproses.",
                bigText = null
            )
        )
    }
}
