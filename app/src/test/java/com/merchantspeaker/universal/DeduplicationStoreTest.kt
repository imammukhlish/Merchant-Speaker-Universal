package com.merchantspeaker.universal

import com.merchantspeaker.universal.core.DeduplicationStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeduplicationStoreTest {

    @Test
    fun `blocks duplicates and rapid updates`() {
        val store = DeduplicationStore(rapidWindowMs = 3_000L)
        assertTrue(store.shouldProcess("k1", 1000L, 10, 50_000L, 10_000L))
        assertFalse(store.shouldProcess("k1", 1000L, 10, 50_000L, 20_000L))
        assertFalse(store.shouldProcess("k2", 1200L, 10, 50_000L, 11_000L))
        assertTrue(store.shouldProcess("k3", 5000L, 10, 50_000L, 15_000L))
    }
}
