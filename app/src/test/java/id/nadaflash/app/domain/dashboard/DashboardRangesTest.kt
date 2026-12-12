package id.nadaflash.app.domain.dashboard

import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DashboardRangesTest {

    private val jakarta: ZoneId = ZoneId.of("Asia/Jakarta")
    private val newYork: ZoneId = ZoneId.of("America/New_York")

    private fun ms(zone: ZoneId, y: Int, m: Int, d: Int, h: Int = 0, min: Int = 0, s: Int = 0): Long =
        ZonedDateTime.of(y, m, d, h, min, s, 0, zone).toInstant().toEpochMilli()

    private fun window(now: Long, zone: ZoneId = jakarta) = DashboardRanges.windowAt(now, zone)

    @Test
    fun windowAt_batasHariDanBulan() {
        val w = window(ms(jakarta, 2026, 12, 12, 15, 30))
        assertEquals(ms(jakarta, 2026, 12, 12), w.dayStart)
        assertEquals(ms(jakarta, 2026, 12, 13), w.dayEnd)
        assertEquals(ms(jakarta, 2026, 12, 1), w.monthStart)
        assertEquals(ms(jakarta, 2027, 1, 1), w.monthEnd)
    }

    @Test
    fun windowAt_tepatTengahMalamMasukHariBaru() {
        val start = ms(jakarta, 2026, 12, 12)
        assertEquals(start, window(start).dayStart)
        assertEquals(start, window(start + 24 * 3_600_000L - 1).dayStart)
        assertEquals(start + 24 * 3_600_000L, window(start + 24 * 3_600_000L).dayStart)
    }

    @Test
    fun windowAt_garansiMencakupHariIniSampaiTigaHariKeDepan() {
        val w = window(ms(jakarta, 2026, 12, 12, 15, 30))
        // Berakhir 15 Des pukul 23:59:59.999 (hari ini + 3), bukan 16 Des 00:00.
        assertEquals(ms(jakarta, 2026, 12, 16) - 1, w.warrantyUntil)
    }

    @Test
    fun windowAt_akhirBulanDanGantiTahun() {
        val w = window(ms(jakarta, 2026, 12, 31, 23, 0))
        assertEquals(ms(jakarta, 2027, 1, 1), w.dayEnd)
        assertEquals(ms(jakarta, 2027, 1, 1), w.monthEnd)
        assertEquals(ms(jakarta, 2026, 12, 1), w.monthStart)
    }

    @Test
    fun windowAt_februariBiasaDanKabisat() {
        assertEquals(ms(jakarta, 2027, 3, 1), window(ms(jakarta, 2027, 2, 10)).monthEnd)
        assertEquals(ms(jakarta, 2028, 3, 1), window(ms(jakarta, 2028, 2, 10)).monthEnd)
    }

    @Test
    fun windowAt_aman_saatPergantianJamMusimPanas() {
        // Zona dengan DST: hari bisa 23 atau 25 jam; awal & akhir hari tetap tengah malam lokal.
        val spring = window(ms(newYork, 2026, 3, 8, 12), newYork)
        assertEquals(23 * 3_600_000L, spring.dayEnd - spring.dayStart)
        val fall = window(ms(newYork, 2026, 11, 1, 12), newYork)
        assertEquals(25 * 3_600_000L, fall.dayEnd - fall.dayStart)
    }

    @Test
    fun windows_keluarkanHariBaruSetelahTengahMalam() = runBlocking {
        val first = ms(jakarta, 2026, 12, 12, 23, 59, 0)
        val dayEnd = ms(jakarta, 2026, 12, 13)
        val clocks = listOf(first, dayEnd + DashboardRanges.MIDNIGHT_GRACE_MILLIS).iterator()
        val pauses = mutableListOf<Long>()

        val result = DashboardRanges.windows(
            clock = { clocks.next() },
            zone = jakarta,
            pause = { pauses.add(it) }
        ).take(2).toList()

        assertEquals(ms(jakarta, 2026, 12, 12), result[0].dayStart)
        assertEquals(ms(jakarta, 2026, 12, 13), result[1].dayStart)
        // Jeda pertama = sisa waktu sampai tengah malam + jeda pengaman.
        assertEquals(1, pauses.size)
        assertEquals(dayEnd - first + DashboardRanges.MIDNIGHT_GRACE_MILLIS, pauses[0])
    }

    @Test
    fun windows_jedaSelaluPositifWalauJamTepatSebelumTengahMalam() = runBlocking {
        val dayEnd = ms(jakarta, 2026, 12, 13)
        val pauses = mutableListOf<Long>()
        DashboardRanges.windows(
            clock = { dayEnd - 1 },
            zone = jakarta,
            pause = { pauses.add(it) }
        ).take(2).toList()
        assertEquals(1, pauses.size)
        assertTrue(pauses[0] > DashboardRanges.MIDNIGHT_GRACE_MILLIS)
    }
}
