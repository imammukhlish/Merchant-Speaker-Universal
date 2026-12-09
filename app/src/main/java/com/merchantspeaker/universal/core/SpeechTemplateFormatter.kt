package com.merchantspeaker.universal.core

/**
 * Renders customizable TTS announcement templates with dynamic variables:
 * {merchant}, {nominal}, {pengirim}, {waktu}, {aplikasi}, {pesan}.
 */
object SpeechTemplateFormatter {

    const val DEFAULT_TEMPLATE = "Pembayaran {merchant} masuk, {nominal}"

    fun render(
        template: String,
        merchantSpokenName: String,
        amount: Long,
        senderOrOutlet: String?,
        timeText: String,
        appName: String = merchantSpokenName,
        rawBody: String = ""
    ): String {
        val base = template.trim()
        if (base.isEmpty()) {
            return IndonesianTerbilang.buildSpokenText(amount, merchantSpokenName)
        }

        val nominalWords = "${IndonesianTerbilang.convert(amount)} rupiah"
        val pengirim = senderOrOutlet?.trim()?.takeIf { it.isNotEmpty() } ?: "pelanggan"

        val rendered = base
            .replace("{merchant}", merchantSpokenName.trim(), ignoreCase = true)
            .replace("{nominal}", nominalWords, ignoreCase = true)
            .replace("{pengirim}", pengirim, ignoreCase = true)
            .replace("{waktu}", timeText.trim(), ignoreCase = true)
            .replace("{aplikasi}", appName.trim(), ignoreCase = true)
            .replace("{pesan}", rawBody.trim(), ignoreCase = true)
            .replace(Regex("\\s+"), " ")
            .trim()

        return if (rendered.isEmpty()) {
            IndonesianTerbilang.buildSpokenText(amount, merchantSpokenName)
        } else {
            rendered
        }
    }
}
