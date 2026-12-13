package id.nadaflash.app.data.report

import id.nadaflash.app.domain.report.ColumnAlign
import id.nadaflash.app.domain.report.KeyValueRow
import id.nadaflash.app.domain.report.ReportBlock
import id.nadaflash.app.domain.report.ReportCell
import id.nadaflash.app.domain.report.ReportColumn
import id.nadaflash.app.domain.report.ReportDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class ReportXlsxTest {

    private val jakarta: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun ms(zone: ZoneId, y: Int, m: Int, d: Int, h: Int = 0, min: Int = 0): Long =
        ZonedDateTime.of(y, m, d, h, min, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun excelSerial_acuanEpochUnix() {
        // 1 Jan 1970 adalah nomor hari 25569 di Excel.
        assertEquals(25569.0, ReportXlsx.excelSerial(0, ZoneOffset.UTC), 0.0)
        assertEquals(25569L, ReportXlsx.excelDay(0, ZoneOffset.UTC))
        assertEquals(25569.5, ReportXlsx.excelSerial(12 * 3_600_000L, ZoneOffset.UTC), 1e-9)
    }

    @Test
    fun excelSerial_tanggalSekarangDanZonaWaktu() {
        assertEquals(46369L, ReportXlsx.excelDay(ms(jakarta, 2026, 12, 13, 15), jakarta))
        assertEquals(46369.5, ReportXlsx.excelSerial(ms(jakarta, 2026, 12, 13, 12), jakarta), 1e-9)
        // 00:30 Jakarta tanggal 13 masih tanggal 12 di UTC.
        val instant = ms(jakarta, 2026, 12, 13, 0, 30)
        assertEquals(46369L, ReportXlsx.excelDay(instant, jakarta))
        assertEquals(46368L, ReportXlsx.excelDay(instant, ZoneOffset.UTC))
    }

    @Test
    fun cell_jenisSel() {
        val z = jakarta
        assertEquals(XlsxCell.Blank, ReportXlsx.cell(ReportCell.Text(""), false, z))
        assertEquals(XlsxCell.Str("a"), ReportXlsx.cell(ReportCell.Text("a"), false, z))
        assertEquals(XlsxCell.Str("a", XlsxStyle.BOLD), ReportXlsx.cell(ReportCell.Text("a"), true, z))
        assertEquals(XlsxCell.Num("-150000", XlsxStyle.MONEY), ReportXlsx.cell(ReportCell.Money(-150_000), false, z))
        assertEquals(XlsxCell.Num("700", XlsxStyle.MONEY_BOLD), ReportXlsx.cell(ReportCell.Money(700), true, z))
        assertEquals(XlsxCell.Num("7", XlsxStyle.DEFAULT), ReportXlsx.cell(ReportCell.Count(7), false, z))
        assertEquals(XlsxCell.Num("0.6", XlsxStyle.PERCENT), ReportXlsx.cell(ReportCell.Percent(60.0), false, z))
        assertEquals(XlsxCell.Str("-"), ReportXlsx.cell(ReportCell.Percent(null), false, z))
        assertEquals(
            XlsxCell.Num("46369", XlsxStyle.DATE),
            ReportXlsx.cell(ReportCell.Day(ms(jakarta, 2026, 12, 13, 9)), false, z)
        )
        assertEquals(
            XlsxCell.Num("46369.5", XlsxStyle.DATE_TIME),
            ReportXlsx.cell(ReportCell.Moment(ms(jakarta, 2026, 12, 13, 12)), false, z)
        )
    }

    private val document = ReportDocument(
        shopName = "Nada Flash.id",
        title = "Laporan Pendapatan dan Laba",
        periodLabel = "1 Des 2026 – 13 Des 2026",
        generatedAt = ms(jakarta, 2026, 12, 13, 12),
        blocks = listOf(
            ReportBlock.KeyValues(
                "Pendapatan (kas)",
                listOf(
                    KeyValueRow("Uang masuk", ReportCell.Money(1_000_000)),
                    KeyValueRow("Pendapatan bersih", ReportCell.Money(850_000), emphasize = true)
                )
            ),
            ReportBlock.Table(
                title = "Merek terbanyak",
                columns = listOf(ReportColumn("Merek"), ReportColumn("Service masuk", ColumnAlign.RIGHT)),
                rows = listOf(listOf(ReportCell.Text("Samsung"), ReportCell.Count(4)))
            ),
            ReportBlock.Table(
                title = "Rincian pembayaran",
                sheetName = "Pembayaran",
                ownSheet = true,
                columns = listOf(
                    ReportColumn("Tanggal", weight = 1.7f),
                    ReportColumn("Jumlah", ColumnAlign.RIGHT, 1.4f),
                    ReportColumn("Catatan", weight = 0.4f)
                ),
                rows = listOf(listOf(ReportCell.Moment(ms(jakarta, 2026, 12, 13, 12)), ReportCell.Money(100), ReportCell.Text(""))),
                footer = listOf(ReportCell.Text("Total"), ReportCell.Money(100), ReportCell.Text(""))
            )
        )
    )

    @Test
    fun toSheets_ringkasanDanLembarTabelSendiri() {
        val sheets = ReportXlsx.toSheets(document, jakarta)
        assertEquals(listOf("Ringkasan", "Pembayaran"), sheets.map { it.name })
        assertFalse(sheets[0].freezeHeader)
        assertTrue(sheets[1].freezeHeader)
    }

    @Test
    fun toSheets_isiRingkasan() {
        val rows = ReportXlsx.toSheets(document, jakarta)[0].rows
        assertEquals(listOf<XlsxCell>(XlsxCell.Str("Nada Flash.id", XlsxStyle.TITLE)), rows[0])
        assertEquals(listOf<XlsxCell>(XlsxCell.Str("Laporan Pendapatan dan Laba", XlsxStyle.BOLD)), rows[1])
        assertEquals(listOf<XlsxCell>(XlsxCell.Str("Periode: 1 Des 2026 – 13 Des 2026")), rows[2])
        assertTrue((rows[3].single() as XlsxCell.Str).value.startsWith("Dibuat: "))
        assertTrue(rows[4].isEmpty())
        // Blok pertama: judul tebal, baris biasa, baris tebal.
        assertEquals(listOf<XlsxCell>(XlsxCell.Str("Pendapatan (kas)", XlsxStyle.BOLD)), rows[5])
        assertEquals(
            listOf(XlsxCell.Str("Uang masuk"), XlsxCell.Num("1000000", XlsxStyle.MONEY)),
            rows[6]
        )
        assertEquals(
            listOf(XlsxCell.Str("Pendapatan bersih", XlsxStyle.BOLD), XlsxCell.Num("850000", XlsxStyle.MONEY_BOLD)),
            rows[7]
        )
        assertTrue(rows[8].isEmpty())
        // Tabel kecil ikut di Ringkasan: judul, judul kolom, isi.
        assertEquals(listOf<XlsxCell>(XlsxCell.Str("Merek terbanyak", XlsxStyle.BOLD)), rows[9])
        assertEquals(
            listOf(XlsxCell.Str("Merek", XlsxStyle.HEADER), XlsxCell.Str("Service masuk", XlsxStyle.HEADER)),
            rows[10]
        )
        assertEquals(listOf(XlsxCell.Str("Samsung"), XlsxCell.Num("4")), rows[11])
    }

    @Test
    fun toSheets_lebarKolomRingkasan() {
        val widths = ReportXlsx.toSheets(document, jakarta)[0].columnWidths
        assertEquals(listOf(34, 18), widths)
    }

    @Test
    fun toSheets_lembarTabelPunyaJudulIsiDanTotal() {
        val sheet = ReportXlsx.toSheets(document, jakarta)[1]
        assertEquals(3, sheet.rows.size)
        assertEquals(
            listOf<XlsxCell>(
                XlsxCell.Str("Tanggal", XlsxStyle.HEADER),
                XlsxCell.Str("Jumlah", XlsxStyle.HEADER),
                XlsxCell.Str("Catatan", XlsxStyle.HEADER)
            ),
            sheet.rows[0]
        )
        // Sel teks kosong tidak ditulis; tanggal menjadi angka bergaya tanggal-jam.
        assertEquals(
            listOf(XlsxCell.Num("46369.5", XlsxStyle.DATE_TIME), XlsxCell.Num("100", XlsxStyle.MONEY), XlsxCell.Blank),
            sheet.rows[1]
        )
        assertEquals(
            listOf(XlsxCell.Str("Total", XlsxStyle.BOLD), XlsxCell.Num("100", XlsxStyle.MONEY_BOLD), XlsxCell.Blank),
            sheet.rows[2]
        )
        // Lebar = bobot x 12, minimal 10.
        assertEquals(listOf(20, 17, 10), sheet.columnWidths)
    }

    @Test
    fun toSheets_bisaDitulisKeBerkasXlsx() {
        val out = java.io.ByteArrayOutputStream()
        XlsxWriter.write(ReportXlsx.toSheets(document, jakarta), out)
        assertTrue(out.size() > 0)
        // Tanda tangan ZIP "PK".
        val bytes = out.toByteArray()
        assertEquals('P'.code, bytes[0].toInt())
        assertEquals('K'.code, bytes[1].toInt())
    }
}
