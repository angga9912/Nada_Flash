package id.nadaflash.app.domain.report

import id.nadaflash.app.data.local.relation.PaymentExportRow
import id.nadaflash.app.data.local.relation.ServiceReportRow
import id.nadaflash.app.domain.report.ReportCell.Count
import id.nadaflash.app.domain.report.ReportCell.Day
import id.nadaflash.app.domain.report.ReportCell.Money
import id.nadaflash.app.domain.report.ReportCell.Moment
import id.nadaflash.app.domain.report.ReportCell.Percent
import id.nadaflash.app.domain.report.ReportCell.Text
import id.nadaflash.app.ui.common.formatDate

/** Menyusun [ReportDocument] dari angka ringkasan dan rincian transaksi. Murni, tanpa Android. */
object ReportDocumentBuilder {

    const val TITLE = "Laporan Pendapatan dan Laba"

    /** "13 Des 2026" untuk satu hari, atau "1 Des 2026 – 13 Des 2026" untuk rentang. */
    fun periodLabel(range: ReportRange): String {
        val start = formatDate(range.fromMillis, range.zone)
        return if (range.isSingleDay) start else "$start – ${formatDate(range.toMillis - 1, range.zone)}"
    }

    fun build(
        shopName: String,
        summary: ReportSummary,
        payments: List<PaymentExportRow>,
        services: List<ServiceReportRow>,
        generatedAt: Long
    ): ReportDocument {
        val blocks = mutableListOf<ReportBlock>()
        blocks.add(paymentsBlock(summary))
        blocks.add(methodsBlock(summary))
        blocks.add(profitBlock(summary))
        blocks.add(activityBlock(summary))
        topPartsBlock(summary)?.let { blocks.add(it) }
        topBrandsBlock(summary)?.let { blocks.add(it) }
        paymentDetailBlock(payments)?.let { blocks.add(it) }
        serviceDetailBlock(services)?.let { blocks.add(it) }
        return ReportDocument(
            shopName = shopName.ifBlank { "Nada Flash.id" },
            title = TITLE,
            periodLabel = periodLabel(summary.range),
            generatedAt = generatedAt,
            blocks = blocks
        )
    }

    private fun paymentsBlock(summary: ReportSummary): ReportBlock {
        val p = summary.payments
        val rows = mutableListOf(KeyValueRow("Uang masuk", Money(p.received)))
        if (p.refunded > 0) rows.add(KeyValueRow("Pengembalian", Money(-p.refunded)))
        rows.add(KeyValueRow("Pendapatan bersih", Money(p.net), emphasize = true))
        rows.add(KeyValueRow("Jumlah transaksi", Count(p.paymentCount.toLong())))
        return ReportBlock.KeyValues("Pendapatan (kas)", rows)
    }

    private fun methodsBlock(summary: ReportSummary): ReportBlock =
        ReportBlock.KeyValues(
            "Pendapatan per metode bayar",
            summary.methods.map { KeyValueRow(it.method.label, Money(it.total)) }
        )

    private fun profitBlock(summary: ReportSummary): ReportBlock {
        val r = summary.realized
        return ReportBlock.KeyValues(
            "Laba service diambil",
            listOf(
                KeyValueRow("Service diambil", Count(r.serviceCount.toLong())),
                KeyValueRow("Jasa (setelah diskon)", Money(r.laborNet)),
                KeyValueRow("Penjualan sparepart", Money(r.partsSell)),
                KeyValueRow("Omzet", Money(r.revenue), emphasize = true),
                KeyValueRow("Modal sparepart", Money(-r.partsCost)),
                KeyValueRow("Laba kotor", Money(r.grossProfit), emphasize = true),
                KeyValueRow("Margin laba", Percent(r.marginPercent))
            )
        )
    }

    private fun activityBlock(summary: ReportSummary): ReportBlock {
        val a = summary.activity
        return ReportBlock.KeyValues(
            "Aktivitas service",
            listOf(
                KeyValueRow("Service masuk", Count(a.received.toLong())),
                KeyValueRow("Service selesai dikerjakan", Count(a.completed.toLong())),
                KeyValueRow("Service diambil", Count(a.pickedUp.toLong()))
            )
        )
    }

    private fun topPartsBlock(summary: ReportSummary): ReportBlock? {
        if (summary.topParts.isEmpty()) return null
        return ReportBlock.Table(
            title = "Sparepart terlaris",
            columns = listOf(
                ReportColumn("Sparepart", weight = 3f),
                ReportColumn("Jumlah", ColumnAlign.RIGHT, 1f),
                ReportColumn("Penjualan", ColumnAlign.RIGHT, 1.6f),
                ReportColumn("Modal", ColumnAlign.RIGHT, 1.6f)
            ),
            rows = summary.topParts.map {
                listOf(Text(it.name), Count(it.totalQuantity.toLong()), Money(it.revenue), Money(it.cost))
            }
        )
    }

    private fun topBrandsBlock(summary: ReportSummary): ReportBlock? {
        if (summary.topBrands.isEmpty()) return null
        return ReportBlock.Table(
            title = "Merek terbanyak",
            columns = listOf(
                ReportColumn("Merek", weight = 3f),
                ReportColumn("Service masuk", ColumnAlign.RIGHT, 1.6f)
            ),
            rows = summary.topBrands.map { listOf(Text(it.brand), Count(it.total.toLong())) }
        )
    }

    private fun paymentDetailBlock(payments: List<PaymentExportRow>): ReportBlock? {
        if (payments.isEmpty()) return null
        return ReportBlock.Table(
            title = "Rincian pembayaran",
            sheetName = "Pembayaran",
            ownSheet = true,
            columns = listOf(
                ReportColumn("Tanggal", weight = 1.7f),
                ReportColumn("No. Service", weight = 1.7f),
                ReportColumn("Pelanggan", weight = 2f),
                ReportColumn("Jenis", weight = 1.1f),
                ReportColumn("Metode", weight = 1.1f),
                ReportColumn("Jumlah", ColumnAlign.RIGHT, 1.4f),
                ReportColumn("Catatan", weight = 2.5f, inPdf = false)
            ),
            rows = payments.map {
                listOf(
                    Moment(it.paidAt),
                    Text(it.serviceNumber),
                    Text(it.customerName),
                    Text(it.type.label),
                    Text(it.method.label),
                    Money(it.amount),
                    Text(it.note.orEmpty())
                )
            },
            footer = listOf(
                Text("Total bersih"), Text(""), Text(""), Text(""), Text(""),
                Money(payments.sumOf { it.amount }), Text("")
            )
        )
    }

    private fun serviceDetailBlock(services: List<ServiceReportRow>): ReportBlock? {
        if (services.isEmpty()) return null
        return ReportBlock.Table(
            title = "Rincian service diambil",
            sheetName = "Service diambil",
            ownSheet = true,
            columns = listOf(
                ReportColumn("Diambil", weight = 1.3f),
                ReportColumn("No. Service", weight = 1.7f),
                ReportColumn("Pelanggan", weight = 2f),
                ReportColumn("Perangkat", weight = 2f),
                ReportColumn("Masuk", weight = 1.3f, inPdf = false),
                ReportColumn("Jasa", ColumnAlign.RIGHT, 1.3f, inPdf = false),
                ReportColumn("Sparepart", ColumnAlign.RIGHT, 1.3f, inPdf = false),
                ReportColumn("Total", ColumnAlign.RIGHT, 1.4f),
                ReportColumn("Modal", ColumnAlign.RIGHT, 1.3f, inPdf = false),
                ReportColumn("Laba", ColumnAlign.RIGHT, 1.4f)
            ),
            rows = services.map {
                listOf(
                    Day(it.pickedUpAt),
                    Text(it.serviceNumber),
                    Text(it.customerName),
                    Text("${it.brand} ${it.model}".trim()),
                    Day(it.createdAt),
                    Money(it.laborCost - it.discount),
                    Money(it.partsSell),
                    Money(it.revenue),
                    Money(it.partsCost),
                    Money(it.profit)
                )
            },
            footer = listOf(
                Text("Total"), Text(""), Text(""), Text(""), Text(""),
                Money(services.sumOf { it.laborCost - it.discount }),
                Money(services.sumOf { it.partsSell }),
                Money(services.sumOf { it.revenue }),
                Money(services.sumOf { it.partsCost }),
                Money(services.sumOf { it.profit })
            )
        )
    }
}
