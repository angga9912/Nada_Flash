package id.nadaflash.app.ui.service

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.nadaflash.app.domain.receipt.ReceiptFormat
import id.nadaflash.app.domain.receipt.ReceiptKind

/**
 * Pilih jenis dokumen (tanda terima / nota) dan bentuknya (PDF / gambar), lalu dibagikan
 * (mis. ke WhatsApp) atau dilihat dulu. Dokumen yang sama juga bisa dicetak langsung ke
 * printer thermal Bluetooth lewat [onPrint].
 */
@Composable
internal fun ReceiptDialog(
    defaultKind: ReceiptKind,
    onDismiss: () -> Unit,
    onOpenShopProfile: () -> Unit,
    onOpenPrinterSettings: () -> Unit,
    onPrint: (kind: ReceiptKind) -> Unit,
    onConfirm: (kind: ReceiptKind, format: ReceiptFormat, share: Boolean) -> Unit
) {
    var kind by remember { mutableStateOf(defaultKind) }
    var format by remember { mutableStateOf(ReceiptFormat.PDF) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nota & Tanda Terima") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Dokumen", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReceiptKind.entries.forEach { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = { kind = option },
                            label = { Text(option.label) }
                        )
                    }
                }
                Text(
                    text = when (kind) {
                        ReceiptKind.INTAKE ->
                            "Diberikan saat HP diterima: data perangkat, keluhan, estimasi, dan syarat & ketentuan."
                        ReceiptKind.INVOICE ->
                            "Rincian biaya, pembayaran, dan garansi untuk pelanggan."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Bentuk", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReceiptFormat.entries.forEach { option ->
                        FilterChip(
                            selected = format == option,
                            onClick = { format = option },
                            label = { Text(option.label) }
                        )
                    }
                }

                Text("Printer thermal", style = MaterialTheme.typography.labelLarge)
                OutlinedButton(onClick = { onPrint(kind) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Cetak ke Printer Thermal")
                }

                Text(
                    text = "Nama, alamat, dan syarat & ketentuan di nota diambil dari Profil Toko.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onOpenShopProfile) { Text("Profil Toko") }
                    TextButton(onClick = onOpenPrinterSettings) { Text("Pengaturan Printer") }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onConfirm(kind, format, false) }) { Text("Lihat") }
                Button(onClick = { onConfirm(kind, format, true) }) { Text("Bagikan") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
