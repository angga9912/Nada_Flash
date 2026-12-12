package id.nadaflash.app.domain.dashboard

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant
import java.time.ZoneId

/**
 * Batas waktu yang dipakai Beranda, semuanya dalam epoch ms UTC dan dihitung menurut zona
 * waktu perangkat. Rentang selalu mulai dari batas awal dan berakhir tepat sebelum batas akhir.
 */
data class DayWindow(
    val dayStart: Long,
    val dayEnd: Long,
    val monthStart: Long,
    val monthEnd: Long,
    /** Milidetik terakhir dari hari ke-[DashboardRanges.WARRANTY_REMINDER_DAYS] setelah hari ini. */
    val warrantyUntil: Long
)

object DashboardRanges {

    /** Garansi yang berakhir dalam sekian hari ke depan (termasuk hari ini) diingatkan. */
    const val WARRANTY_REMINDER_DAYS = 3L

    /** Jeda kecil setelah tengah malam agar jam perangkat yang sedikit lambat tetap lewat hari. */
    const val MIDNIGHT_GRACE_MILLIS = 500L

    fun windowAt(now: Long, zone: ZoneId = ZoneId.systemDefault()): DayWindow {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val firstOfMonth = today.withDayOfMonth(1)

        fun startOf(date: java.time.LocalDate): Long = date.atStartOfDay(zone).toInstant().toEpochMilli()

        return DayWindow(
            dayStart = startOf(today),
            dayEnd = startOf(today.plusDays(1)),
            monthStart = startOf(firstOfMonth),
            monthEnd = startOf(firstOfMonth.plusMonths(1)),
            warrantyUntil = startOf(today.plusDays(WARRANTY_REMINDER_DAYS + 1)) - 1
        )
    }

    /**
     * Mengeluarkan jendela hari ini, lalu jendela baru setiap kali lewat tengah malam, supaya
     * Beranda yang dibiarkan terbuka tidak menampilkan "hari ini" yang sudah kemarin.
     * [pause] bisa diganti pada pengujian agar tidak menunggu sungguhan.
     */
    fun windows(
        clock: () -> Long,
        zone: ZoneId = ZoneId.systemDefault(),
        pause: suspend (Long) -> Unit = { delay(it) }
    ): Flow<DayWindow> = flow {
        while (true) {
            val now = clock()
            val window = windowAt(now, zone)
            emit(window)
            pause((window.dayEnd - now).coerceAtLeast(1_000L) + MIDNIGHT_GRACE_MILLIS)
        }
    }
}
