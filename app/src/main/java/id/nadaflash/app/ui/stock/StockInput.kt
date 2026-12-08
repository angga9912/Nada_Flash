package id.nadaflash.app.ui.stock

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.nadaflash.app.domain.model.StockLevel
import id.nadaflash.app.ui.common.formatRupiah

/** Isian angka: hanya digit, dipotong agar tidak melebihi batas Long/Int. */
internal fun String.digitsOnly(maxLength: Int): String = filter { it.isDigit() }.take(maxLength)

/** Teks angka menjadi uang Rupiah; kosong atau tidak valid = 0. */
internal fun String.toRupiah(): Long = trim().toLongOrNull() ?: 0L

/** Teks angka menjadi jumlah barang; kosong atau tidak valid = 0. */
internal fun String.toCount(): Int = trim().toIntOrNull() ?: 0

/** Perubahan stok bertanda untuk riwayat: 5 -> "+5", -2 -> "-2", 0 -> "0". */
internal fun signedCount(value: Int): String = if (value > 0) "+$value" else value.toString()

/** Laba per unit bila dijual, mis. "Laba Rp 15.000 per unit (43%)"; null bila harga belum lengkap. */
internal fun marginHint(buyPrice: Long, sellPrice: Long): String? {
    if (sellPrice <= 0 || buyPrice <= 0) return null
    val profit = sellPrice - buyPrice
    if (profit < 0) return "Harga jual di bawah harga beli (rugi ${formatRupiah(-profit)} per unit)."
    val percent = profit * 100 / buyPrice
    return "Laba ${formatRupiah(profit)} per unit ($percent% dari harga beli)."
}

/** Teks bantu di bawah kolom isian; null = tidak ada. */
internal fun supporting(text: String?): (@Composable () -> Unit)? =
    if (text != null) {
        { Text(text) }
    } else {
        null
    }

/** Lencana kecil: Habis / Menipis / Tersedia. */
@Composable
internal fun StockLevelBadge(level: StockLevel, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (container, content) = when (level) {
        StockLevel.OUT -> scheme.errorContainer to scheme.onErrorContainer
        StockLevel.LOW -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        StockLevel.OK -> scheme.secondaryContainer to scheme.onSecondaryContainer
    }
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = level.label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
