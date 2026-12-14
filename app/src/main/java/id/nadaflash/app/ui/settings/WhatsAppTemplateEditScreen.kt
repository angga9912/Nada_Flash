package id.nadaflash.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.domain.message.TemplatePlaceholders

/**
 * Mengubah isi satu template WhatsApp. Placeholder disisipkan dengan mengetuk chip, dan
 * pratinjau memakai data contoh supaya hasil akhirnya terlihat sebelum disimpan.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WhatsAppTemplateEditScreen(
    onBack: () -> Unit,
    viewModel: WhatsAppTemplateEditViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmDiscard by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is TemplateEditEvent.Message -> snackbarHostState.showSnackbar(event.text)
                TemplateEditEvent.Saved -> onBack()
            }
        }
    }

    // Perubahan yang belum disimpan tidak hilang begitu saja saat kembali.
    val requestBack: () -> Unit = {
        if (state.isDirty) {
            confirmDiscard = true
        } else {
            onBack()
        }
    }
    BackHandler(enabled = state.isDirty) { confirmDiscard = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.status?.let { "Pesan saat ${it.label}" } ?: "Template WhatsApp") },
                navigationIcon = {
                    IconButton(onClick = requestBack) {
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
        if (state.status == null) {
            Text(
                text = "Template ini tidak ditemukan.",
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp)
            )
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = state.field,
                onValueChange = viewModel::onFieldChange,
                label = { Text("Isi pesan") },
                supportingText = { Text("${state.length}/${TemplatePlaceholders.MAX_LENGTH}") },
                enabled = state.isLoaded && !state.isSaving,
                minLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Sisipkan di posisi kursor", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                TemplatePlaceholders.all.forEach { item ->
                    AssistChip(
                        onClick = { viewModel.insertPlaceholder(item.key) },
                        label = { Text(item.label) },
                        enabled = state.isLoaded && !state.isSaving
                    )
                }
            }

            if (state.unknownPlaceholders.isNotEmpty()) {
                Text(
                    text = "Tidak dikenali: ${state.unknownPlaceholders.joinToString(", ")}. " +
                        "Tulisan ini akan terkirim apa adanya. Periksa ejaannya atau pakai chip di atas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Pratinjau dengan data contoh", style = MaterialTheme.typography.titleSmall)
                    Text(state.preview, style = MaterialTheme.typography.bodyMedium)
                }
            }

            OutlinedButton(
                onClick = viewModel::useDefault,
                enabled = state.isLoaded && !state.isSaving && !state.isDefault,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kembalikan ke bawaan")
            }
            Button(
                onClick = viewModel::save,
                enabled = state.isLoaded && !state.isSaving && state.isDirty,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.isSaving) "Menyimpan..." else "Simpan")
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Buang perubahan?") },
            text = { Text("Perubahan pada template ini belum disimpan.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    onBack()
                }) { Text("Buang") }
            },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Lanjut Mengedit") } }
        )
    }
}
