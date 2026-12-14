package id.nadaflash.app.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Process
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.data.backup.RestorePreview
import id.nadaflash.app.ui.common.formatDateTime

/**
 * Membuat cadangan ke satu berkas zip dan memulihkan data dari berkas itu. Lokasi simpan dipilih
 * lewat pemilih berkas sistem, jadi bisa ke Downloads, Google Drive, atau flashdisk tanpa izin khusus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    onBack: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> viewModel.createBackup(uri) }
    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> viewModel.prepareRestore(uri) }

    // Selama bekerja atau menunggu aplikasi ditutup, tombol kembali dimatikan.
    BackHandler(enabled = state.isBusy || state.mustClose) { }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is BackupEvent.Message -> snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cadangkan & Pulihkan") },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !state.isBusy && !state.mustClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                // Inset status bar sudah ditangani Scaffold di NadaFlashRoot.
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CreateCard(
                    state = state,
                    onIncludePhotosChange = viewModel::setIncludePhotos,
                    onCreate = { createLauncher.launch(viewModel.suggestedFileName()) }
                )
            }
            item {
                RestoreCard(
                    state = state,
                    onPick = { openLauncher.launch(arrayOf("*/*")) }
                )
            }
        }
    }

    state.preview?.let { preview ->
        ConfirmRestoreDialog(
            preview = preview,
            onConfirm = viewModel::confirmRestore,
            onCancel = viewModel::cancelRestore
        )
    }

    if (state.mustClose) {
        CloseAppDialog(onClose = { closeApplication(context) })
    }
}

@Composable
private fun CreateCard(
    state: BackupUiState,
    onIncludePhotosChange: (Boolean) -> Unit,
    onCreate: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Buat cadangan", style = MaterialTheme.typography.titleMedium)
            Text(
                text = state.lastBackupAt
                    ?.let { "Cadangan terakhir: ${formatDateTime(it)}" }
                    ?: "Belum pernah dicadangkan.",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Semua data dan foto disimpan dalam satu berkas zip. Simpan juga di luar HP, " +
                    "misalnya Google Drive atau flashdisk, supaya data aman bila HP hilang atau rusak.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sertakan foto", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "Matikan bila foto terlalu banyak dan cadangan gagal dibuat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.includePhotos,
                    onCheckedChange = onIncludePhotosChange,
                    enabled = !state.isBusy
                )
            }
            if (state.work == BackupWork.CREATING) {
                ProgressBlock(done = state.progressDone, total = state.progressTotal)
            }
            Button(onClick = onCreate, enabled = !state.isBusy) {
                Text(if (state.work == BackupWork.CREATING) "Membuat cadangan..." else "Buat Cadangan")
            }
        }
    }
}

@Composable
private fun ProgressBlock(done: Int, total: Int) {
    if (total > 0) {
        LinearProgressIndicator(
            progress = { (done.toFloat() / total).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "Menulis berkas $done dari $total",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun RestoreCard(state: BackupUiState, onPick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Pulihkan dari cadangan", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Pilih berkas cadangan Nada Flash.id berakhiran .zip. Data dan foto di HP ini " +
                    "akan diganti dengan isi cadangan. Berkas diperiksa dulu, dan Anda diminta " +
                    "menyetujui sebelum ada yang berubah.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Buat cadangan dulu sebelum memasang versi baru aplikasi, karena cadangan " +
                    "inilah yang menyelamatkan data bila pemasangan harus diulang dari awal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (state.work == BackupWork.READING) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Memeriksa cadangan...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onPick, enabled = !state.isBusy) { Text("Pilih Berkas Cadangan") }
        }
    }
}

@Composable
private fun ConfirmRestoreDialog(
    preview: RestorePreview,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val photoLine = if (preview.includesPhotos) {
        "${preview.photoCount} foto"
    } else {
        "tanpa foto, foto yang ada di HP ini tidak diubah"
    }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Ganti data dengan cadangan?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Cadangan tanggal ${formatDateTime(preview.createdAt)} berisi " +
                        "${preview.serviceCount} service, ${preview.customerCount} pelanggan, dan $photoLine."
                )
                Text(
                    text = "Semua data di HP ini akan DIGANTI dengan isi cadangan. Data yang dibuat " +
                        "setelah tanggal cadangan itu akan hilang.",
                    color = MaterialTheme.colorScheme.error
                )
                Text("Setelah Anda setuju, aplikasi akan ditutup. Buka lagi untuk melihat hasilnya.")
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Ganti Data") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Batal") } }
    )
}

@Composable
private fun CloseAppDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text("Pemulihan siap") },
        text = {
            Text(
                "Tutup aplikasi sekarang, lalu buka lagi dari layar utama HP. Data akan diganti " +
                    "saat aplikasi dibuka, dan data lama dikembalikan otomatis bila pemulihan gagal."
            )
        },
        confirmButton = { Button(onClick = onClose) { Text("Tutup Aplikasi") } }
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Menutup seluruh aplikasi sampai prosesnya berhenti. Penukaran data dijalankan saat proses
 * baru dimulai, jadi proses lama tidak boleh tetap hidup di latar belakang.
 */
private fun closeApplication(context: Context) {
    context.findActivity()?.finishAffinity()
    Process.killProcess(Process.myPid())
}
