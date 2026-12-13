package id.nadaflash.app.domain.print

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EscPosEncoderTest {

    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    private val init = intArrayOf(0x1B, 0x40)
    private val feed = intArrayOf(0x1B, 0x64, 0x04)
    private val cut = intArrayOf(0x1D, 0x56, 0x01)

    @Test
    fun baris_biasaDicetakDenganPindahBaris() {
        val result = EscPosEncoder.encode(listOf(ThermalLine("AB")), ThermalPaper.MM_58)
        assertArrayEquals(bytes(*init, 0x41, 0x42, 0x0A, *feed), result)
    }

    @Test
    fun tebal_dihidupkanLaluDimatikanPadaBarisBerikutnya() {
        val lines = listOf(ThermalLine("A", bold = true), ThermalLine("B"))
        val result = EscPosEncoder.encode(lines, ThermalPaper.MM_58)
        assertArrayEquals(
            bytes(*init, 0x1B, 0x45, 0x01, 0x41, 0x0A, 0x1B, 0x45, 0x00, 0x42, 0x0A, *feed),
            result
        )
    }

    @Test
    fun tebal_dimatikanDiAkhirBilaBarisTerakhirTebal() {
        val result = EscPosEncoder.encode(listOf(ThermalLine("A", bold = true)), ThermalPaper.MM_58)
        assertArrayEquals(
            bytes(*init, 0x1B, 0x45, 0x01, 0x41, 0x0A, 0x1B, 0x45, 0x00, *feed),
            result
        )
    }

    @Test
    fun tinggiGanda_dihidupkanDanDikembalikanDiAkhir() {
        val result = EscPosEncoder.encode(listOf(ThermalLine("A", large = true)), ThermalPaper.MM_58)
        assertArrayEquals(
            bytes(*init, 0x1D, 0x21, 0x01, 0x41, 0x0A, 0x1D, 0x21, 0x00, *feed),
            result
        )
    }

    @Test
    fun kertas80_dipotongDiAkhir() {
        val result = EscPosEncoder.encode(listOf(ThermalLine("A")), ThermalPaper.MM_80)
        assertArrayEquals(bytes(*init, 0x41, 0x0A, *feed, *cut), result)
    }

    @Test
    fun kertas58_tidakAdaPerintahPotong() {
        val result = EscPosEncoder.encode(listOf(ThermalLine("A")), ThermalPaper.MM_58)
        assertTrue(result.toList().windowed(3).none { it == cut.map { c -> c.toByte() } })
    }

    @Test
    fun teksNonAsciiDibersihkanSebelumDikirim() {
        val result = EscPosEncoder.encode(listOf(ThermalLine("Café €")), ThermalPaper.MM_58)
        assertTrue(result.all { it.toInt() in 0..0x7E })
        val text = String(result, Charsets.US_ASCII)
        assertTrue(text.contains("Cafe ?"))
    }

    @Test
    fun daftarKosong_hanyaInisialisasiDanMajuKertas() {
        val result = EscPosEncoder.encode(emptyList(), ThermalPaper.MM_58)
        assertArrayEquals(bytes(*init, *feed), result)
    }
}
