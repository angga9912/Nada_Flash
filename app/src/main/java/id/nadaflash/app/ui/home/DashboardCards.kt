package id.nadaflash.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.relation.ServiceListItem
import id.nadaflash.app.domain.dashboard.DashboardSnapshot
import id.nadaflash.app.domain.dashboard.Preview
import id.nadaflash.app.domain.dashboard.StatusSummary
import id.nadaflash.app.ui.common.StatusBadge
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatRupiah

/** Kerangka kartu Beranda: judul (+ keterangan di kanan), lalu isi. */
@Composable
internal fun DashboardCard(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
                if (trailing != null) {
                    Text(
                        text = trailing,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun DashboardNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

// ---------- Pendapatan ----------

@Composable
internal fun IncomeCard(snapshot: DashboardSnapshot) {
    DashboardCard(title = "Pendapatan") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AmountColumn(label = "Hari ini", amount = snapshot.incomeToday, modifier = Modifier.weight(1f))
            AmountColumn(label = "Bulan ini", amount = snapshot.incomeMonth, modifier = Modifier.weight(1f))
        }
        DashboardNote(
            "Uang yang benar-benar diterima, setelah dikurangi pengembalian. " +
                "${snapshot.intakeToday} service masuk hari ini."
        )
    }
}

@Composable
private fun AmountColumn(label: String, amount: Long, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = formatRupiah(amount), style = MaterialTheme.typography.titleLarge)
    }
}

// ---------- Ringkasan status ----------

@Composable
internal fun StatusSummaryCard(summary: StatusSummary) {
    DashboardCard(title = "Di toko sekarang", trailing = "${summary.active} service") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatItem("Diterima", summary.received, Modifier.weight(1f))
            StatItem("Diagnosa", summary.diagnosing, Modifier.weight(1f))
            StatItem("Menunggu", summary.waiting, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatItem("Dikerjakan", summary.inProgress, Modifier.weight(1f))
            StatItem("Siap diambil", summary.ready, Modifier.weight(1f))
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatItem(label: String, count: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "$count", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// ---------- Tidak ada yang perlu ditindaklanjuti ----------

@Composable
internal fun AllClearCard(noDataYet: Boolean) {
    DashboardCard(title = if (noDataYet) "Belum ada data" else "Semuanya beres") {
        DashboardNote(
            if (noDataYet) {
                "Mulai dengan menambahkan service baru; ringkasan akan muncul di sini."
            } else {
                "Tidak ada service yang terlambat, belum lunas, atau menunggu diambil, " +
                    "dan stok sparepart masih aman."
            }
        )
    }
}

// ---------- Daftar service ----------

/** Teks kanan pada baris service dan apakah perlu disorot (warna peringatan). */
internal data class RowTrailing(val text: String, val warn: Boolean = false)

@Composable
internal fun ServicePreviewCard(
    title: String,
    preview: Preview<ServiceListItem>,
    onOpenService: (Long) -> Unit,
    trailing: (ServiceListItem) -> RowTrailing,
    showStatus: Boolean = false
) {
    DashboardCard(title = title) {
        preview.items.forEach { item ->
            ServiceMiniRow(
                item = item,
                trailing = trailing(item),
                showStatus = showStatus,
                onClick = { onOpenService(item.id) }
            )
        }
        if (preview.hasMore) {
            DashboardNote("Masih ada lainnya di tab Service.")
        }
    }
}

@Composable
private fun ServiceMiniRow(
    item: ServiceListItem,
    trailing: RowTrailing,
    showStatus: Boolean,
    onClick: () -> Unit
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text("${item.brand} ${item.model}") },
        supportingContent = { Text("${item.customerName} • ${item.serviceNumber}") },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = trailing.text,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (trailing.warn) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (showStatus) StatusBadge(item.status)
            }
        }
    )
}

internal fun readyTrailing(item: ServiceListItem): RowTrailing =
    if (item.balanceDue > 0) RowTrailing("Sisa ${formatRupiah(item.balanceDue)}", warn = true)
    else RowTrailing("Lunas")

internal fun overdueTrailing(item: ServiceListItem): RowTrailing =
    RowTrailing(
        text = item.estimatedDoneAt?.let { "Estimasi ${formatDate(it)}" } ?: "Melewati estimasi",
        warn = true
    )

internal fun warrantyTrailing(item: ServiceListItem): RowTrailing =
    RowTrailing(item.warrantyEndsAt?.let { "Sampai ${formatDate(it)}" } ?: "Garansi")

// ---------- Piutang ----------

@Composable
internal fun UnpaidCard(snapshot: DashboardSnapshot) {
    DashboardCard(title = "Belum lunas", trailing = "${snapshot.unpaid.serviceCount} service") {
        Text(
            text = formatRupiah(snapshot.unpaid.totalDue),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        DashboardNote("Total sisa tagihan dari service yang sudah selesai atau diambil.")
    }
}

// ---------- Stok menipis ----------

@Composable
internal fun LowStockCard(
    snapshot: DashboardSnapshot,
    onOpenSparepart: (Long) -> Unit
) {
    DashboardCard(title = "Stok menipis", trailing = "${snapshot.lowStockCount} item") {
        snapshot.lowStock.items.forEach { part ->
            LowStockRow(part = part, onClick = { onOpenSparepart(part.id) })
        }
        val rest = snapshot.lowStockCount - snapshot.lowStock.items.size
        if (rest > 0) {
            DashboardNote("dan $rest item lainnya di tab Stok.")
        }
    }
}

@Composable
private fun LowStockRow(part: SparepartEntity, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(part.name) },
        supportingContent = { Text("Stok ${part.stock} • minimum ${part.minStock}") },
        trailingContent = {
            if (part.stock <= 0) {
                Text(
                    text = "Habis",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    )
}
