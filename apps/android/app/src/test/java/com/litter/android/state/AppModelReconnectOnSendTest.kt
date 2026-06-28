package com.litter.android.state

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppModelReconnectOnSendTest {
    @Test
    fun retriesOperationOnceAfterDisconnectedTransport() = runBlocking {
        var attempts = 0
        var reconnects = 0

        val result = runWithSingleReconnectOnDisconnected(
            operation = {
                attempts += 1
                if (attempts == 1) {
                    throw IllegalStateException("transport error: disconnected")
                }
                "sent"
            },
            reconnect = {
                reconnects += 1
            },
        )

        assertEquals("sent", result)
        assertEquals(2, attempts)
        assertEquals(1, reconnects)
    }

    @Test
    fun doesNotReconnectForNonTransportErrors() = runBlocking {
        var attempts = 0
        var reconnects = 0

        try {
            runWithSingleReconnectOnDisconnected(
                operation = {
                    attempts += 1
                    throw IllegalArgumentException("permission denied")
                },
                reconnect = {
                    reconnects += 1
                },
            )
        } catch (error: IllegalArgumentException) {
            assertEquals("permission denied", error.message)
        }

        assertEquals(1, attempts)
        assertEquals(0, reconnects)
    }

    @Test
    fun detectsWrappedDisconnectedTransportErrors() {
        val wrapped = RuntimeException(
            "server request failed",
            IllegalStateException("transport error: disconnected"),
        )

        assertTrue(isReconnectableDisconnectedTransport(wrapped))
        assertFalse(isReconnectableDisconnectedTransport(RuntimeException("mic disconnected")))
    }
}
