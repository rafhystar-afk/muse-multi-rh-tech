package id.rhtech.musemulti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v4.0.9: mode Notifikasi selalu aktif (layanan latar depan). */
class NotificationWatchLogicTest {

    @Test
    fun runsOnlyWhenBothSwitchesOn() {
        assertTrue(NotificationWatchLogic.shouldRun(true, true))
        assertFalse(NotificationWatchLogic.shouldRun(false, true))
        assertFalse(NotificationWatchLogic.shouldRun(true, false))
        assertFalse(NotificationWatchLogic.shouldRun(false, false))
    }

    @Test
    fun normalPollIntervalIs45Seconds() {
        assertEquals(45_000L, NotificationWatchLogic.POLL_INTERVAL_MS)
        assertEquals(45_000L, NotificationWatchLogic.nextDelayMs(0))
        assertEquals(45_000L, NotificationWatchLogic.nextDelayMs(-1))
    }

    @Test
    fun failuresBackOffWithCap() {
        assertEquals(90_000L, NotificationWatchLogic.nextDelayMs(1))
        assertEquals(180_000L, NotificationWatchLogic.nextDelayMs(2))
        assertEquals(300_000L, NotificationWatchLogic.nextDelayMs(3))
        assertEquals(300_000L, NotificationWatchLogic.nextDelayMs(10))
        assertTrue(
            NotificationWatchLogic.nextDelayMs(100) <=
                NotificationWatchLogic.MAX_BACKOFF_MS
        )
    }
}
