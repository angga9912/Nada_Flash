package id.nadaflash.app.ui.service

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServicePartEntity
import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatRupiah

/**
 * Kartu sparepart yang terpasang pada service. Mengetuk satu baris membuka dialog ubah/lepas.
 * [canAdd] / [canRemove] mengikuti status service (lihat ServicePartRules).
 */
@Composable
internal fun PartsCard(
    parts: List<ServicePartEntity>,
    partsTotal: Long,
    status: ServiceStatus,
    canAdd: Boolean,
    canRemove: Boolean,
    onAdd: () -> Unit,
    onOpen: (ServicePartEntity) -> Unit
) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Sparepart (${parts.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            if (canAdd) {
                FilledTonalButton(onClick = onAdd) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pasang")
                }
            }
        }

        if (parts.isEmpty()) {
            Text(
                text = "Belum ada sparepart. Sparepart dari stok otomatis mengurangi stok; yang dibeli di luar dicatat sebagai \"beli luar\".",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            parts.forEach { part ->
                PartRow(
                    part = part,
                    clickable = canAdd || canRemove,
                    onClick = { onOpen(part) }
                )
            }
            HorizontalDivider()
            InfoRow("Total sparepart", formatRupiah(partsTotal), emphasize = true)
        }

        if (!canAdd) {
            Text(
                text = "Sparepart terkunci karena service berstatus ${status.label}. Ubah statusnya untuk membukanya.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PartRow(part: ServicePartEntity, clickable: Boolean, onClick: () -> Unit) {
    val rowModifier = if (clickable) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        modifier = rowModifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(part.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "${part.quantity} × ${formatRupiah(part.sellPrice)} • " +
                    if (part.sparepartId != null) "Dari stok" else "Beli luar",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = formatRupiah(part.quantity * part.sellPrice),
            style = MaterialTheme.typography.titleSmall
        )
    }
}

/** Kartu pembayaran: ringkasan, tombol catat, dan daftar DP / pelunasan / pengembalian. */
@Composable
internal fun PaymentsCard(
    payments: List<PaymentEntity>,
    totalPaid: Long,
    balanceDue: Long,
    onAdd: () -> Unit,
    onDelete: (PaymentEntity) -> Unit
) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Pembayaran (${payments.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Catat")
            }
        }

        if (payments.isEmpty()) {
            Text(
                text = "Belum ada pembayaran. Catat DP, pelunasan, atau pengembalian dana di sini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            payments.forEach { payment -> PaymentRow(payment, onDelete = { onDelete(payment) }) }
            HorizontalDivider()
            InfoRow("Sudah dibayar", formatRupiah(totalPaid), emphasize = true)
            InfoRow(
                label = if (balanceDue < 0) "Kelebihan bayar" else "Sisa",
                value = formatRupiah(if (balanceDue < 0) -balanceDue else balanceDue),
                valueColor = if (balanceDue > 0) MaterialTheme.colorScheme.error else Color.Unspecified
            )
        }
    }
}

@Composable
private fun PaymentRow(payment: PaymentEntity, onDelete: () -> Unit) {
    val note = payment.note
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${payment.type.label} • ${payment.method.label}",
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = formatDate(payment.paidAt) + if (note != null) " • $note" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = formatRupiah(payment.amount),
            style = MaterialTheme.typography.titleSmall,
            color = if (payment.type == PaymentType.REFUND) {
                MaterialTheme.colorScheme.error
            } else {
                Color.Unspecified
            }
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Hapus pembayaran")
        }
    }
}
