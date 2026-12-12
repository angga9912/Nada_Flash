package id.nadaflash.app.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.nadaflash.app.data.local.relation.BrandCount
import id.nadaflash.app.data.local.relation.PartUsage
import id.nadaflash.app.domain.report.BucketGranularity
import id.nadaflash.app.domain.report.ReportSummary
import id.nadaflash.app.ui.common.formatRupiah
import id.nadaflash.app.ui.home.DashboardCard
import id.nadaflash.app.ui.service.InfoRow

/** Deretan baris label-nilai di dalam kartu, dengan jarak kiri-kanan yang sama seperti judul kartu. */
@Composable
private fun CardRows(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

@Composable
private fun ReportNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
internal fun EmptyReportCard() {
    DashboardCard(title = "Belum ada data") {
        ReportNote("Tidak ada pembayaran atau service pada periode ini. Coba pilih periode lain.")
    }
}

@Composable
internal fun PaymentsCard(summary: ReportSummary) {
    val payments = summary.payments
    DashboardCard(title = "Pendapatan", trailing = "${payments.paymentCount} transaksi") {
        Text(
            text = formatRupiah(payments.net),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        ReportNote("Uang yang benar-benar diterima pada periode ini, setelah dikurangi pengembalian.")
        CardRows {
            InfoRow("Uang masuk", formatRupiah(payments.received))
            if (payments.refunded > 0) {
                InfoRow(
                    label = "Pengembalian",
                    value = formatRupiah(-payments.refunded),
                    valueColor = MaterialTheme.colorScheme.error
                )
            }
            HorizontalDivider()
            summary.methods.forEach { InfoRow(it.method.label, formatRupiah(it.total)) }
        }
    }
}

@Composable
internal fun IncomeChartCard(summary: ReportSummary) {
    val series = summary.income
    DashboardCard(
        title = "Grafik pendapatan",
        trailing = if (series.granularity == BucketGranularity.DAY) "per hari" else "per bulan"
    ) {
        IncomeBarChart(series = series, modifier = Modifier.padding(horizontal = 16.dp))
        series.peak?.let { peak ->
            ReportNote("Tertinggi ${formatBucketLabel(peak.startDate, series.granularity)}: ${formatRupiah(peak.total)}")
        }
    }
}

@Composable
internal fun ProfitCard(summary: ReportSummary) {
    val realized = summary.realized
    DashboardCard(title = "Laba service diambil", trailing = "${realized.serviceCount} service") {
        CardRows {
            InfoRow("Jasa (setelah diskon)", formatRupiah(realized.laborNet))
            InfoRow("Penjualan sparepart", formatRupiah(realized.partsSell))
            InfoRow("Omzet", formatRupiah(realized.revenue), emphasize = true)
            InfoRow("Modal sparepart", formatRupiah(-realized.partsCost))
            HorizontalDivider()
            InfoRow(
                label = "Laba kotor",
                value = formatRupiah(realized.grossProfit),
                emphasize = true,
                valueColor = if (realized.grossProfit < 0) MaterialTheme.colorScheme.error else Color.Unspecified
            )
            InfoRow("Margin laba", formatMargin(realized.marginPercent))
        }
        ReportNote(
            "Dihitung dari service yang diambil pelanggan pada periode ini, memakai harga beli dan " +
                "harga jual saat sparepart dipasang. Berbeda dengan Pendapatan di atas, yang dihitung " +
                "dari tanggal pembayaran."
        )
    }
}

@Composable
internal fun ActivityCard(summary: ReportSummary) {
    val activity = summary.activity
    DashboardCard(title = "Aktivitas service") {
        CardRows {
            InfoRow("Service masuk", "${activity.received}")
            InfoRow("Service selesai dikerjakan", "${activity.completed}")
            InfoRow("Service diambil", "${activity.pickedUp}")
        }
    }
}

@Composable
internal fun TopPartsCard(parts: List<PartUsage>) {
    if (parts.isEmpty()) return
    DashboardCard(title = "Sparepart terlaris") {
        CardRows {
            parts.forEach { part ->
                InfoRow(part.name, "${part.totalQuantity} pcs • ${formatRupiah(part.revenue)}")
            }
        }
        ReportNote("Dari service yang diambil pada periode ini.")
    }
}

@Composable
internal fun TopBrandsCard(brands: List<BrandCount>) {
    if (brands.isEmpty()) return
    DashboardCard(title = "Merek terbanyak") {
        CardRows {
            brands.forEach { InfoRow(it.brand, "${it.total} service") }
        }
        ReportNote("Dari service yang masuk pada periode ini.")
    }
}
