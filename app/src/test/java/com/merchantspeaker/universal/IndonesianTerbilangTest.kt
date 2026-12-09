package com.merchantspeaker.universal

import com.merchantspeaker.universal.core.IndonesianTerbilang
import org.junit.Assert.assertEquals
import org.junit.Test

class IndonesianTerbilangTest {

    @Test
    fun `converts Indonesian amounts accurately`() {
        assertEquals("nol", IndonesianTerbilang.convert(0))
        assertEquals("seribu", IndonesianTerbilang.convert(1_000))
        assertEquals("lima puluh ribu", IndonesianTerbilang.convert(50_000))
        assertEquals(
            "satu juta tiga puluh tiga ribu tujuh ratus tujuh puluh tujuh",
            IndonesianTerbilang.convert(1_033_777)
        )
    }
}
