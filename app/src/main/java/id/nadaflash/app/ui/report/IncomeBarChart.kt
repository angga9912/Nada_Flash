package id.nadaflash.app.ui.report

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.nadaflash.app.domain.report.IncomeSeries
import id.nadaflash.app.ui.common.formatRupiah

/**
 * Grafik batang pendapatan bersih. Batang bernilai nol atau negatif tidak digambar; batang
 * tertinggi diberi warna lain. Sumbu hanya menampilkan label batang pertama dan terakhir.
 */
@Composable
internal fun IncomeBarChart(series: IncomeSeries, modifier: Modifier = Modifier) {
    val barColor = MaterialTheme.colorScheme.primary
    val peakColor = MaterialTheme.colorScheme.tertiary
    val axisColor = MaterialTheme.colorScheme.outlineVariant
    val peak = series.peak
    val maxTotal = series.buckets.maxOfOrNull { it.total }?.coerceAtLeast(1L) ?: 1L

    val description = if (peak == null) {
        "Grafik pendapatan, belum ada pemasukan."
    } else {
        "Grafik pendapatan. Tertinggi ${formatBucketLabel(peak.startDate, series.granularity)}: ${formatRupiah(peak.total)}."
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .semantics { contentDescription = description }
        ) {
            val count = series.buckets.size
            if (count > 0) {
                val slot = size.width / count
                val barWidth = slot * BAR_SHARE
                val minHeight = 2.dp.toPx()
                series.buckets.forEachIndexed { index, bucket ->
                    if (bucket.total > 0) {
                        val barHeight = (bucket.total.toFloat() / maxTotal * size.height).coerceAtLeast(minHeight)
                        drawRect(
                            color = if (bucket == peak) peakColor else barColor,
                            topLeft = Offset(index * slot + (slot - barWidth) / 2f, size.height - barHeight),
                            size = Size(barWidth, barHeight)
                        )
                    }
                }
            }
            drawLine(
                color = axisColor,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx()
            )
        }
        if (series.buckets.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatBucketLabel(series.buckets.first().startDate, series.granularity),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatBucketLabel(series.buckets.last().startDate, series.granularity),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private const val BAR_SHARE = 0.7f
