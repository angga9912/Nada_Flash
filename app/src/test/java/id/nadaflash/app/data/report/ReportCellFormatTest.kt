package id.nadaflash.app.data.report

import id.nadaflash.app.domain.report.ReportCell
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatDateTime
import id.nadaflash.app.ui.common.formatRupiah
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class ReportCellFormatTest {

    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val millis = 1_796_000_000_000L

    private fun text(cell: ReportCell) = ReportCellFormat.text(cell, zone)

    @Test
    fun teksDanAngka() {
        assertEquals("Budi", text(ReportCell.Text("Budi")))
        assertEquals("7", text(ReportCell.Count(7)))
        assertEquals(formatRupiah(1_500_000), text(ReportCell.Money(1_500_000)))
        assertEquals(formatRupiah(-150_000), text(ReportCell.Money(-150_000)))
    }

    @Test
    fun persen() {
        assertEquals("60,0%", text(ReportCell.Percent(60.0)))
        assertEquals("-50,0%", text(ReportCell.Percent(-50.0)))
        assertEquals("-", text(ReportCell.Percent(null)))
    }

    @Test
    fun tanggalMemakaiZonaWaktu() {
        assertEquals(formatDateTime(millis, zone), text(ReportCell.Moment(millis)))
        assertEquals(formatDate(millis, zone), text(ReportCell.Day(millis)))
    }
}
