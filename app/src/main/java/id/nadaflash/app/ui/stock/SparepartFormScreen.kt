package id.nadaflash.app.ui.stock

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.domain.util.SparepartRules
import id.nadaflash.app.ui.common.formatRupiah

/** Form tambah / ubah sparepart. [onSaved] dipanggil sekali setelah data tersimpan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SparepartFormScreen(
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    viewModel: SparepartFormViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.savedId) {
        state.savedId?.let(onSaved)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEdit) "Ubah Sparepart" else "Sparepart Baru") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                // Inset status bar sudah ditangani Scaffold di NadaFlashRoot.
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        if (state.notFound) {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Sparepart tidak ditemukan atau sudah diarsipkan.")
                TextButton(onClick = onBack) { Text("Kembali") }
            }
        } else {
            SparepartFormContent(
                state = state,
                viewModel = viewModel,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

@Composable
private fun SparepartFormContent(
    state: SparepartFormState,
    viewModel: SparepartFormViewModel,
    modifier: Modifier = Modifier
) {
    val nameError = state.nameError
    val errorMessage = state.errorMessage
    val buyPrice = state.buyPrice.toRupiah()
    val sellPrice = state.sellPrice.toRupiah()
    val suggestions = SparepartRules.suggestCategories(state.categories, state.category)
    val margin = marginHint(buyPrice, sellPrice)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = state.name,
            onValueChange = viewModel::onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nama sparepart *") },
            singleLine = true,
            isError = nameError != null,
            supportingText = supporting(nameError ?: "Contoh: LCD Samsung A12 Original"),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )

        OutlinedTextField(
            value = state.category,
            onValueChange = viewModel::onCategoryChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Kategori") },
            singleLine = true,
            supportingText = supporting("Contoh: LCD, Baterai, Konektor Cas, Kamera"),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )
        if (suggestions.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.forEach { suggestion ->
                    SuggestionChip(
                        onClick = { viewModel.onCategoryChange(suggestion) },
                        label = { Text(suggestion) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = state.compatibility,
            onValueChange = viewModel::onCompatibilityChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Cocok untuk tipe HP") },
            supportingText = supporting("Pisahkan dengan koma, mis. Samsung A12, A13, M12. Dipakai untuk pencarian."),
            minLines = 2,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )

        OutlinedTextField(
            value = state.buyPrice,
            onValueChange = viewModel::onBuyPriceChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Harga beli (Rp)") },
            singleLine = true,
            supportingText = supporting(if (state.buyPrice.isNotEmpty()) formatRupiah(buyPrice) else null),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            )
        )

        OutlinedTextField(
            value = state.sellPrice,
            onValueChange = viewModel::onSellPriceChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Harga jual (Rp)") },
            singleLine = true,
            isError = margin != null && sellPrice < buyPrice,
            supportingText = supporting(
                margin ?: if (state.sellPrice.isNotEmpty()) formatRupiah(sellPrice) else null
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            )
        )

        if (!state.isEdit) {
            OutlinedTextField(
                value = state.initialStock,
                onValueChange = viewModel::onInitialStockChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Stok awal") },
                singleLine = true,
                supportingText = supporting("Jumlah yang sudah ada sekarang. Kosongkan bila belum ada."),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                )
            )
        }

        OutlinedTextField(
            value = state.minStock,
            onValueChange = viewModel::onMinStockChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Batas stok menipis") },
            singleLine = true,
            supportingText = supporting("Diberi tanda \"Menipis\" bila stok sama dengan atau di bawah angka ini."),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            )
        )

        if (state.isEdit) {
            Text(
                text = "Jumlah stok tidak diubah di sini. Gunakan Tambah Stok atau Koreksi Stok di halaman detail agar tercatat di riwayat.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Button(
            onClick = viewModel::save,
            enabled = !state.isSaving && !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.isSaving) "Menyimpan…" else "Simpan")
        }
    }
}
