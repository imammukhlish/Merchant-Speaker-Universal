package com.merchantspeaker.universal

import com.merchantspeaker.universal.core.SpeechTemplateFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechTemplateFormatterTest {

    @Test
    fun `renders merchant and nominal variables`() {
        val text = SpeechTemplateFormatter.render(
            template = "Pembayaran {merchant} masuk, {nominal} dari {pengirim} jam {waktu}",
            merchantSpokenName = "DANA",
            amount = 75_000L,
            senderOrOutlet = "Budi",
            timeText = "10:15"
        )
        assertEquals("Pembayaran DANA masuk, tujuh puluh lima ribu rupiah dari Budi jam 10:15", text)
    }

    @Test
    fun `falls back gracefully when template is blank`() {
        val text = SpeechTemplateFormatter.render(
            template = "  ",
            merchantSpokenName = "Grab",
            amount = 20_000L,
            senderOrOutlet = null,
            timeText = "10:15"
        )
        assertEquals("Pembayaran Grab masuk, dua puluh ribu rupiah.", text)
    }
}
