package com.merchantspeaker.universal

import com.merchantspeaker.universal.core.CatchUpPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatchUpPolicyTest {

    @Test
    fun `ignores first setup and catches missed notifications on reconnect`() {
        assertFalse(CatchUpPolicy.shouldCatchUp(1_000_000L, 0L, 1_005_000L))
        assertTrue(CatchUpPolicy.shouldCatchUp(1_120_000L, 1_000_000L, 1_180_000L))
        assertFalse(CatchUpPolicy.shouldCatchUp(1_000_000L, 990_000L, 2_000_000L))
    }
}
