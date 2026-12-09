package com.merchantspeaker.universal.core

data class ParsedPayment(
    val merchantId: String,
    val merchantName: String,
    val merchantSpokenName: String,
    val amount: Long,
    val formattedAmount: String,
    val outletOrSender: String?,
    val title: String,
    val body: String
)

/**
 * Multi-merchant notification parser that filters out payouts, promos, refunds, and failures
 * while accurately extracting Rupiah amounts and outlet/sender details.
 */
object UniversalNotificationParser {

    private val blacklistKeywords = listOf(
        "pencairan",
        "tarik dana",
        "penarikan",
        "withdraw",
        "settlement",
        "refund",
        "pengembalian",
        "gagal",
        "dibatalkan",
        "batal",
        "kadaluarsa",
        "expired",
        "promo",
        "cashback",
        "voucher",
        "diskon",
        "cicilan",
        "tagihan",
        "kirim uang",
        "transfer keluar"
    )

    private val amountRegex = Regex("""(?i)(?:Rp\.?|IDR)\s*([\d.]+)(?:,(\d{1,2}))?""")
    private val outletRegex = Regex("""(?i)\b(?:di|dari)\s+(.+?)\.?\s*$""")

    fun parse(
        merchant: MerchantProfile,
        title: String?,
        text: String?,
        bigText: String?,
        strictKeywordFilter: Boolean = true
    ): ParsedPayment? {
        val cleanTitle = title?.trim().orEmpty()
        val body = bigText?.trim()?.takeIf { it.isNotEmpty() } ?: text?.trim().orEmpty()

        if (cleanTitle.isEmpty() && body.isEmpty()) {
            return null
        }

        val combinedLower = "$cleanTitle $body".lowercase()

        if (blacklistKeywords.any { combinedLower.contains(it) }) {
            return null
        }

        if (strictKeywordFilter && !matchesIncomingPaymentKeywords(combinedLower)) {
            return null
        }

        val amount = extractAmount(body) ?: extractAmount(cleanTitle) ?: return null
        if (amount <= 0L) {
            return null
        }

        val outlet = outletRegex.find(body)?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.isNotEmpty() }

        return ParsedPayment(
            merchantId = merchant.id,
            merchantName = merchant.displayName,
            merchantSpokenName = merchant.spokenName,
            amount = amount,
            formattedAmount = IndonesianTerbilang.formatCurrency(amount),
            outletOrSender = outlet,
            title = cleanTitle,
            body = body
        )
    }

    private fun matchesIncomingPaymentKeywords(combinedLower: String): Boolean {
        val hasPembayaran = combinedLower.contains("pembayaran") &&
            (combinedLower.contains("diterima") || combinedLower.contains("berhasil") ||
                combinedLower.contains("masuk") || combinedLower.contains("sukses"))
        val hasQris = combinedLower.contains("qris") &&
            (combinedLower.contains("diterima") || combinedLower.contains("berhasil") ||
                combinedLower.contains("masuk") || combinedLower.contains("sukses") ||
                combinedLower.contains("pembayaran"))
        val hasTransaksi = combinedLower.contains("transaksi") &&
            (combinedLower.contains("diterima") || combinedLower.contains("berhasil") ||
                combinedLower.contains("masuk") || combinedLower.contains("sukses"))
        val directPhrases = listOf(
            "uang masuk",
            "dana masuk",
            "saldo masuk",
            "transfer masuk",
            "kamu menerima",
            "anda menerima",
            "menerima pembayaran",
            "payment received",
            "order paid"
        )
        return hasPembayaran || hasQris || hasTransaksi || directPhrases.any { combinedLower.contains(it) }
    }

    private fun extractAmount(source: String): Long? {
        val match = amountRegex.find(source) ?: return null
        val digitsOnly = match.groupValues[1].replace(".", "")
        return digitsOnly.toLongOrNull()
    }
}
