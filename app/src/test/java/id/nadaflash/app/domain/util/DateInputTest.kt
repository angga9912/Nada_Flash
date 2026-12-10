package id.nadaflash.app.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class DateInputTest {

    private val jakarta = ZoneId.of("Asia/Jakarta") // UTC+7
    private val losAngeles = ZoneId.of("America/Los_Angeles") // UTC-8 di Desember
    private val auckland = ZoneId.of("Pacific/Auckland") // UTC+13 di Desember

    /** Nilai yang dikembalikan DatePicker untuk sebuah tanggal: tengah malam UTC. */
    private fun pickerValue(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun localMillis(zone: ZoneId, year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun endOfDayMillis_tanggalDipilihTetapSamaDiZonaMana_pun() {
        val picked = pickerValue(2026, 12, 5)

        assertEquals(localMillis(jakarta, 2026, 12, 5, 23, 59), DateInput.endOfDayMillis(picked, jakarta))
        assertEquals(localMillis(losAngeles, 2026, 12, 5, 23, 59), DateInput.endOfDayMillis(picked, losAngeles))
        assertEquals(localMillis(auckland, 2026, 12, 5, 23, 59), DateInput.endOfDayMillis(picked, auckland))
    }

    @Test
    fun endOfDayMillis_tidakMengubahTanggalMenjadiHariSebelumnya() {
        // Tengah malam UTC 5 Des = 4 Des 16.00 di Los Angeles; hasilnya tetap harus 5 Des.
        val result = DateInput.endOfDayMillis(pickerValue(2026, 12, 5), losAngeles)

        val date = java.time.Instant.ofEpochMilli(result).atZone(losAngeles).toLocalDate()
        assertEquals(LocalDate.of(2026, 12, 5), date)
    }

    @Test
    fun toPickerMillis_memakaiTanggalLokalBukanTanggalUtc() {
        // 5 Des 2026 06.00 WIB = 4 Des 23.00 UTC; tanggal lokalnya tetap 5 Des.
        val epoch = localMillis(jakarta, 2026, 12, 5, 6, 0)

        assertEquals(pickerValue(2026, 12, 5), DateInput.toPickerMillis(epoch, jakarta))
    }

    @Test
    fun bolakBalik_nilaiPickerKembaliSama() {
        val picked = pickerValue(2026, 12, 31)

        for (zone in listOf(jakarta, losAngeles, auckland, ZoneOffset.UTC)) {
            val stored = DateInput.endOfDayMillis(picked, zone)
            assertEquals("zona $zone", picked, DateInput.toPickerMillis(stored, zone))
        }
    }

    // --- atTimeOf ---

    @Test
    fun atTimeOf_tanggalDariPickerJamDariSumberWaktu() {
        val picked = pickerValue(2026, 12, 5)
        val source = localMillis(jakarta, 2026, 12, 10, 14, 35)

        val result = DateInput.atTimeOf(picked, source, jakarta)

        assertEquals(localMillis(jakarta, 2026, 12, 5, 14, 35), result)
    }

    @Test
    fun atTimeOf_tanggalTidakBergeserDiZonaBarat() {
        val picked = pickerValue(2026, 12, 5)
        val source = localMillis(losAngeles, 2026, 12, 10, 9, 5)

        val result = DateInput.atTimeOf(picked, source, losAngeles)

        val local = java.time.Instant.ofEpochMilli(result).atZone(losAngeles)
        assertEquals(LocalDate.of(2026, 12, 5), local.toLocalDate())
        assertEquals(9, local.hour)
        assertEquals(5, local.minute)
    }
}
