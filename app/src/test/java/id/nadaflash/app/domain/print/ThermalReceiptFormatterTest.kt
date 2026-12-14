package id.nadaflash.app.domain.print

import id.nadaflash.app.domain.receipt.Receipt
import id.nadaflash.app.domain.receipt.ReceiptKind
import id.nadaflash.app.domain.receipt.ReceiptRow
import id.nadaflash.app.domain.receipt.ReceiptSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThermalReceiptFormatterTest {

    private fun receipt(
        kind: ReceiptKind = ReceiptKind.INVOICE,
        shopName: String = "Nada Flash.id Service HP Kota Baru Sejahtera",
        signatures: List<String> = emptyList(),
        footer: String? = "Terima kasih sudah percaya Nada Flash.id"
    ) = Receipt(
        kind = kind,
        shopName = shopName,
        shopContact = listOf("Jl. Mawar No. 1, Kota X", "Telp. 0812-0000"),
        sections = listOf(
            ReceiptSection(
                null,
                listOf(
                    ReceiptRow.KeyValue("No. Service", "SRV-20261213-001", bold = true),
                    ReceiptRow.KeyValue("Pelanggan", "Budi Santoso")
                )
            ),
            ReceiptSection(
                "Rincian biaya",
                listOf(
                    ReceiptRow.KeyValue("Jasa service", "Rp 50.000"),
                    ReceiptRow.KeyValue("Layar LCD Samsung A12 (1 x Rp 350.000)", "Rp 350.000"),
                    ReceiptRow.Divider,
                    ReceiptRow.KeyValue("TOTAL", "Rp 400.000", bold = true)
                )
            ),
            ReceiptSection(
                "Perangkat",
                listOf(
                    ReceiptRow.Note("Keluhan", "Layar pecah dan tidak bisa menyala sama sekali setelah jatuh dari meja"),
                    ReceiptRow.Paragraph("Syarat: garansi tidak berlaku bila segel rusak.", small = true)
                )
            )
        ),
        signatures = signatures,
        footer = footer
    )

    @Test
    fun semuaBarisMuatDiKolomKertas() {
        for (paper in ThermalPaper.entries) {
            val lines = ThermalReceiptFormatter.format(receipt(), paper)
            assertTrue(lines.isNotEmpty())
            assertTrue("${paper.label} ada baris terlalu lebar", lines.all { it.text.length <= paper.columns })
        }
    }

    @Test
    fun semuaTeksAscii() {
        val lines = ThermalReceiptFormatter.format(
            receipt(shopName = "Café Ñandú 😀", footer = "Terima kasih — sampai jumpa"),
            ThermalPaper.MM_58
        )
        assertTrue(lines.all { line -> line.text.all { it.code in 0x20..0x7E } })
    }

    @Test
    fun namaTokoPalingAtasTebalDanBesar() {
        val lines = ThermalReceiptFormatter.format(receipt(), ThermalPaper.MM_58)
        val first = lines.first()
        assertTrue(first.bold)
        assertTrue(first.large)
        // Nama 43 karakter tidak muat satu baris 32 kolom, jadi dipecah dan tetap besar.
        assertTrue(lines.take(2).all { it.large })
        assertTrue(lines.take(2).joinToString(" ") { it.text.trim() }.contains("Nada Flash.id Service HP"))
    }

    @Test
    fun namaTokoDiTengah() {
        val lines = ThermalReceiptFormatter.format(receipt(shopName = "Nada Flash.id"), ThermalPaper.MM_58)
        val name = lines.first().text
        assertEquals((32 - "Nada Flash.id".length) / 2, name.indexOf('N'))
    }

    @Test
    fun judulDanKontakTokoTercetak() {
        val text = ThermalReceiptFormatter.format(receipt(), ThermalPaper.MM_58).joinToString("\n") { it.text }
        assertTrue(text.contains("NOTA SERVICE"))
        assertTrue(text.contains("Jl. Mawar No. 1, Kota X"))
        assertTrue(text.contains("Telp. 0812-0000"))
    }

    @Test
    fun totalRataKananDanTebal() {
        for (paper in ThermalPaper.entries) {
            val lines = ThermalReceiptFormatter.format(receipt(), paper)
            val total = lines.firstOrNull { it.text.startsWith("TOTAL") }
            assertNotNull(total)
            assertTrue(total!!.bold)
            assertEquals(paper.columns, total.text.length)
            assertTrue(total.text.endsWith("Rp 400.000"))
        }
    }

    @Test
    fun pembatasMengisiPenuhSatuBaris() {
        val lines = ThermalReceiptFormatter.format(receipt(), ThermalPaper.MM_58)
        assertTrue(lines.any { it.text == "-".repeat(32) })
    }

    @Test
    fun judulBagianHurufBesarDanTebal() {
        val lines = ThermalReceiptFormatter.format(receipt(), ThermalPaper.MM_58)
        val title = lines.firstOrNull { it.text == "RINCIAN BIAYA" }
        assertNotNull(title)
        assertTrue(title!!.bold)
    }

    @Test
    fun antarBagianAdaBarisKosong() {
        val lines = ThermalReceiptFormatter.format(receipt(), ThermalPaper.MM_58)
        assertTrue(lines.count { it.text.isEmpty() } >= 2)
    }

    @Test
    fun catatanPanjangDipecahDenganLabelDiAtas() {
        val lines = ThermalReceiptFormatter.format(receipt(), ThermalPaper.MM_58).map { it.text }
        val index = lines.indexOf("Keluhan:")
        assertTrue(index >= 0)
        assertTrue(lines[index + 1].isNotBlank())
        assertTrue(lines[index + 2].isNotBlank())
    }

    @Test
    fun kertasLebarMemakaiLebihSedikitBaris() {
        val narrow = ThermalReceiptFormatter.format(receipt(), ThermalPaper.MM_58).size
        val wide = ThermalReceiptFormatter.format(receipt(), ThermalPaper.MM_80).size
        assertTrue(wide < narrow)
    }

    @Test
    fun tandaTanganDuaKolomDenganRuangKosong() {
        val lines = ThermalReceiptFormatter.format(
            receipt(kind = ReceiptKind.INTAKE, signatures = listOf("Pelanggan", "Penerima")),
            ThermalPaper.MM_58
        ).map { it.text }
        val names = lines.indexOfFirst { it.contains("Pelanggan") && it.contains("Penerima") }
        assertTrue(names >= 0)
        // Tiga baris kosong untuk tanda tangan, lalu garis di bawah masing-masing nama.
        assertTrue(lines.subList(names + 1, names + 4).all { it.isEmpty() })
        assertEquals(2, Regex("_+").findAll(lines[names + 4]).count())
        assertTrue(lines.all { it.length <= 32 })
    }

    @Test
    fun tanpaTandaTanganTidakAdaGaris() {
        val lines = ThermalReceiptFormatter.format(receipt(), ThermalPaper.MM_58)
        assertFalse(lines.any { it.text.contains("___") })
    }

    @Test
    fun footerDiAkhirDanDiTengah() {
        val lines = ThermalReceiptFormatter.format(receipt(footer = "Terima kasih"), ThermalPaper.MM_58)
        val last = lines.last().text
        assertEquals("Terima kasih", last.trim())
        assertTrue(last.startsWith(" "))
    }

    @Test
    fun tanpaFooterTidakAdaBarisFooter() {
        val withFooter = ThermalReceiptFormatter.format(receipt(footer = "Terima kasih"), ThermalPaper.MM_58)
        val without = ThermalReceiptFormatter.format(receipt(footer = null), ThermalPaper.MM_58)
        assertTrue(without.size < withFooter.size)
        assertFalse(without.any { it.text.contains("Terima kasih") })
    }

    @Test
    fun tidakAdaSpasiSisaDiUjungBaris() {
        val lines = ThermalReceiptFormatter.format(receipt(), ThermalPaper.MM_58)
        assertTrue(lines.all { it.text == it.text.trimEnd() })
    }

    // ---------- halaman uji

    @Test
    fun halamanUji_memuatNamaPrinterDanPenggaris() {
        for (paper in ThermalPaper.entries) {
            val lines = ThermalReceiptFormatter.testPage(paper, "RPP02N")
            assertTrue(lines.all { it.text.length <= paper.columns })
            val joined = lines.joinToString("\n") { it.text }
            assertTrue(joined.contains("TES CETAK"))
            assertTrue(joined.contains("RPP02N"))
            assertTrue(joined.contains(paper.label))
            // Penggaris angka selebar kolom kertas.
            assertTrue(lines.any { line -> line.text.length == paper.columns && line.text.all { it.isDigit() } })
        }
    }

    @Test
    fun halamanUji_penggarisBerurutan() {
        val ruler = ThermalReceiptFormatter.testPage(ThermalPaper.MM_58, "X")
            .first { line -> line.text.length == 32 && line.text.all { it.isDigit() } }
            .text
        assertEquals("12345678911234567892123456789312", ruler)
    }
}
