package id.nadaflash.app.domain.report

import id.nadaflash.app.data.local.relation.ActivityCounts
import id.nadaflash.app.data.local.relation.BrandCount
import id.nadaflash.app.data.local.relation.MethodTotal
import id.nadaflash.app.data.local.relation.PartUsage
import id.nadaflash.app.data.local.relation.PaymentExportRow
import id.nadaflash.app.data.local.relation.PaymentTotals
import id.nadaflash.app.data.local.relation.RealizedTotals
import id.nadaflash.app.data.local.relation.ServiceReportRow
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.ui.common.formatDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ReportDocumentBuilderTest {

    private val jakarta: ZoneId = ZoneId.of("Asia/Jakarta")
    private val range = ReportRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 13), jakarta)

    private fun summary(
        payments: PaymentTotals = PaymentTotals(received = 1_000_000, refunded = 150_000, paymentCount = 6),
        topParts: List<PartUsage> = listOf(PartUsage("LCD A12", 3, 900_000, 600_000)),
        topBrands: List<BrandCount> = listOf(BrandCount("Samsung", 4))
    ) = ReportSummary(
        range = range,
        payments = payments,
        methods = ReportLogic.completeMethods(listOf(MethodTotal(PaymentMethod.CASH, 700_000))),
        income = IncomeSeries(BucketGranularity.DAY, emptyList()),
        realized = RealizedTotals(serviceCount = 2, laborNet = 300_000, partsSell = 700_000, partsCost = 400_000),
        activity = ActivityCounts(received = 5, completed = 3, pickedUp = 2),
        topParts = topParts,
        topBrands = topBrands
    )

    private val paymentRows = listOf(
        PaymentExportRow(1_000, "SRV-1", "Budi", PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 200_000, null),
        PaymentExportRow(2_000, "SRV-1", "Budi", PaymentType.SETTLEMENT, PaymentMethod.QRIS, 800_000, "lunas"),
        PaymentExportRow(3_000, "SRV-2", "Sari", PaymentType.REFUND, PaymentMethod.CASH, -150_000, "batal")
    )

    private val serviceRows = listOf(
        ServiceReportRow("SRV-1", "Budi", "Samsung", "A12", 10, 20, 100_000, 10_000, 250_000, 180_000),
        ServiceReportRow("SRV-2", "Sari", "Oppo", "A5", 11, 21, 200_000, 0, 450_000, 220_000)
    )

    private fun build(
        summary: ReportSummary = summary(),
        payments: List<PaymentExportRow> = paymentRows,
        services: List<ServiceReportRow> = serviceRows,
        shop: String = "Nada Flash.id"
    ) = ReportDocumentBuilder.build(shop, summary, payments, services, generatedAt = 123L)

    private fun ReportDocument.block(title: String): ReportBlock = blocks.first { it.title == title }

    @Test
    fun judulDanUrutanBlok() {
        val doc = build()
        assertEquals(ReportDocumentBuilder.TITLE, doc.title)
        assertEquals(123L, doc.generatedAt)
        assertEquals(
            listOf(
                "Pendapatan (kas)", "Pendapatan per metode bayar", "Laba service diambil", "Aktivitas service",
                "Sparepart terlaris", "Merek terbanyak", "Rincian pembayaran", "Rincian service diambil"
            ),
            doc.blocks.map { it.title }
        )
    }

    @Test
    fun labelPeriode() {
        val expected = "${formatDate(range.fromMillis, jakarta)} – ${formatDate(range.toMillis - 1, jakarta)}"
        assertEquals(expected, build().periodLabel)
        val single = ReportRange(LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 13), jakarta)
        assertEquals(formatDate(single.fromMillis, jakarta), ReportDocumentBuilder.periodLabel(single))
    }

    @Test
    fun namaTokoKosongMemakaiNamaBawaan() {
        assertEquals("Nada Flash.id", build(shop = "   ").shopName)
        assertEquals("Toko Saya", build(shop = "Toko Saya").shopName)
    }

    @Test
    fun blokPendapatan_barisPengembalianHanyaBilaAda() {
        val withRefund = build().block("Pendapatan (kas)") as ReportBlock.KeyValues
        assertEquals(
            listOf("Uang masuk", "Pengembalian", "Pendapatan bersih", "Jumlah transaksi"),
            withRefund.rows.map { it.label }
        )
        assertEquals(ReportCell.Money(-150_000), withRefund.rows[1].value)
        assertEquals(ReportCell.Money(850_000), withRefund.rows[2].value)
        assertTrue(withRefund.rows[2].emphasize)
        assertEquals(ReportCell.Count(6), withRefund.rows[3].value)

        val noRefund = build(summary = summary(payments = PaymentTotals(500_000, 0, 2)))
            .block("Pendapatan (kas)") as ReportBlock.KeyValues
        assertEquals(listOf("Uang masuk", "Pendapatan bersih", "Jumlah transaksi"), noRefund.rows.map { it.label })
    }

    @Test
    fun blokMetode_semuaMetodeBerurutan() {
        val block = build().block("Pendapatan per metode bayar") as ReportBlock.KeyValues
        assertEquals(PaymentMethod.entries.map { it.label }, block.rows.map { it.label })
        assertEquals(ReportCell.Money(700_000), block.rows.first { it.label == PaymentMethod.CASH.label }.value)
        assertEquals(ReportCell.Money(0), block.rows.first { it.label == PaymentMethod.QRIS.label }.value)
    }

    @Test
    fun blokLaba_angkaDanMargin() {
        val block = build().block("Laba service diambil") as ReportBlock.KeyValues
        val byLabel = block.rows.associateBy { it.label }
        assertEquals(ReportCell.Count(2), byLabel.getValue("Service diambil").value)
        assertEquals(ReportCell.Money(1_000_000), byLabel.getValue("Omzet").value)
        assertEquals(ReportCell.Money(-400_000), byLabel.getValue("Modal sparepart").value)
        assertEquals(ReportCell.Money(600_000), byLabel.getValue("Laba kotor").value)
        assertEquals(ReportCell.Percent(60.0), byLabel.getValue("Margin laba").value)
        assertTrue(byLabel.getValue("Omzet").emphasize)
        assertTrue(byLabel.getValue("Laba kotor").emphasize)
    }

    @Test
    fun blokAktivitas() {
        val block = build().block("Aktivitas service") as ReportBlock.KeyValues
        assertEquals(
            listOf(ReportCell.Count(5), ReportCell.Count(3), ReportCell.Count(2)),
            block.rows.map { it.value }
        )
    }

    @Test
    fun tabelRincianPembayaran_barisDanTotalBersih() {
        val table = build().block("Rincian pembayaran") as ReportBlock.Table
        assertTrue(table.ownSheet)
        assertEquals("Pembayaran", table.sheetName)
        assertEquals(3, table.rows.size)
        assertEquals(table.columns.size, table.rows.first().size)
        assertEquals(table.columns.size, table.footer!!.size)
        assertEquals(ReportCell.Text("DP"), table.rows[0][3])
        assertEquals(ReportCell.Text("QRIS"), table.rows[1][4])
        assertEquals(ReportCell.Money(-150_000), table.rows[2][5])
        assertEquals(ReportCell.Text(""), table.rows[0][6])
        assertEquals(ReportCell.Text("lunas"), table.rows[1][6])
        // 200.000 + 800.000 - 150.000
        assertEquals(ReportCell.Money(850_000), table.footer!![5])
        // Catatan hanya di Excel.
        assertEquals(listOf(false), table.columns.filter { !it.inPdf }.map { it.inPdf })
        assertEquals("Catatan", table.columns.single { !it.inPdf }.title)
    }

    @Test
    fun tabelRincianService_barisDanTotal() {
        val table = build().block("Rincian service diambil") as ReportBlock.Table
        assertEquals("Service diambil", table.sheetName)
        assertEquals(2, table.rows.size)
        assertEquals(table.columns.size, table.rows.first().size)
        assertEquals(table.columns.size, table.footer!!.size)
        val first = table.rows[0]
        assertEquals(ReportCell.Text("Samsung A12"), first[3])
        assertEquals(ReportCell.Money(90_000), first[5])   // jasa - diskon
        assertEquals(ReportCell.Money(250_000), first[6])  // penjualan sparepart
        assertEquals(ReportCell.Money(340_000), first[7])  // total
        assertEquals(ReportCell.Money(180_000), first[8])  // modal
        assertEquals(ReportCell.Money(160_000), first[9])  // laba
        val footer = table.footer!!
        assertEquals(ReportCell.Money(290_000), footer[5])
        assertEquals(ReportCell.Money(700_000), footer[6])
        assertEquals(ReportCell.Money(990_000), footer[7])
        assertEquals(ReportCell.Money(400_000), footer[8])
        assertEquals(ReportCell.Money(590_000), footer[9])
    }

    @Test
    fun tabelKosongDilewati() {
        val doc = build(
            summary = summary(topParts = emptyList(), topBrands = emptyList()),
            payments = emptyList(),
            services = emptyList()
        )
        assertEquals(
            listOf("Pendapatan (kas)", "Pendapatan per metode bayar", "Laba service diambil", "Aktivitas service"),
            doc.blocks.map { it.title }
        )
        assertNull(doc.blocks.firstOrNull { it is ReportBlock.Table })
    }

    @Test
    fun kolomPdfCukupSedikitAgarMuatDiHalamanTegak() {
        val tables = build().blocks.filterIsInstance<ReportBlock.Table>()
        tables.forEach { table ->
            assertTrue("${table.title} punya kolom PDF", table.columns.count { it.inPdf } in 2..7)
            assertEquals(table.columns.size, table.rows.first().size)
        }
    }
}
