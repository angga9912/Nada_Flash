package id.nadaflash.app.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class ServiceNumberTest {

    private val jakarta = ZoneId.of("Asia/Jakarta")

    @Test
    fun prefix_usesDateInGivenZone() {
        val noonUtc = Instant.parse("2026-11-30T05:00:00Z").toEpochMilli()
        assertEquals("SRV-20261130", ServiceNumber.prefixFor(noonUtc, jakarta))
    }

    @Test
    fun prefix_rollsOverToNextDayNearMidnightLocalTime() {
        // 17:30 UTC = 00:30 WIB hari berikutnya
        val lateUtc = Instant.parse("2026-11-30T17:30:00Z").toEpochMilli()
        assertEquals("SRV-20261201", ServiceNumber.prefixFor(lateUtc, jakarta))
    }

    @Test
    fun format_padsToThreeDigits() {
        assertEquals("SRV-20261130-001", ServiceNumber.format("SRV-20261130", 1))
        assertEquals("SRV-20261130-042", ServiceNumber.format("SRV-20261130", 42))
    }

    @Test
    fun format_growsBeyond999() {
        assertEquals("SRV-20261130-1000", ServiceNumber.format("SRV-20261130", 1000))
    }
}
