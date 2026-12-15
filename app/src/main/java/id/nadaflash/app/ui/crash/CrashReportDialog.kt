package id.nadaflash.app.ui.crash

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import id.nadaflash.app.data.crash.CrashReporter

/**
 * Muncul saat aplikasi dibuka setelah tertutup sendiri. Laporan teknisnya bisa disalin atau
 * dibagikan supaya penyebabnya bisa dicari dan diperbaiki.
 */
@Composable
fun CrashReportDialog() {
    val context = LocalContext.current
    val reporter = remember { CrashReporter.forContext(context) }
    var report by remember { mutableStateOf(reporter.read()) }
    val text = report ?: return

    AlertDialog(
        onDismissRequest = {},
        title = { Text("Aplikasi sempat tertutup sendiri") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Maaf atas gangguannya. Bagikan laporan di bawah ini supaya penyebabnya " +
                        "bisa diperbaiki. Isinya catatan teknis kerusakan, bukan foto.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 40,
                    modifier = Modifier
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { copyReport(context, text) }) { Text("Salin") }
                TextButton(onClick = { shareReport(context, text) }) { Text("Bagikan") }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                reporter.clear()
                report = null
            }) { Text("Tutup") }
        }
    )
}

private fun copyReport(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Laporan kerusakan", text))
    Toast.makeText(context, "Laporan disalin.", Toast.LENGTH_SHORT).show()
}

private fun shareReport(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Laporan kerusakan Nada Flash.id")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(send, "Bagikan laporan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(chooser)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Tidak ada aplikasi untuk membagikan. Gunakan Salin.", Toast.LENGTH_LONG).show()
    }
}
