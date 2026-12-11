package id.nadaflash.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import id.nadaflash.app.domain.util.ShopProfileRules
import id.nadaflash.app.ui.stock.supporting

/** Form Profil Toko: kop dan kaki nota, syarat & ketentuan, garansi bawaan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopProfileScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ShopProfileViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profil Toko") },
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
        if (state.isLoading) {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        } else {
            ShopProfileContent(state, viewModel, Modifier.padding(padding))
        }
    }
}

@Composable
private fun ShopProfileContent(
    state: ShopProfileFormState,
    viewModel: ShopProfileViewModel,
    modifier: Modifier = Modifier
) {
    val nameError = state.nameError
    val errorMessage = state.errorMessage

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Data di sini dicetak pada tanda terima dan nota.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = state.name,
            onValueChange = viewModel::onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nama toko *") },
            singleLine = true,
            isError = nameError != null,
            supportingText = supporting(nameError),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )

        OutlinedTextField(
            value = state.address,
            onValueChange = viewModel::onAddressChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Alamat") },
            supportingText = supporting("Boleh lebih dari satu baris. Maksimal ${ShopProfileRules.MAX_ADDRESS} karakter."),
            minLines = 2,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )

        OutlinedTextField(
            value = state.phone,
            onValueChange = viewModel::onPhoneChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Telepon / WhatsApp toko") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            )
        )

        OutlinedTextField(
            value = state.receiptFooter,
            onValueChange = viewModel::onFooterChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Catatan kaki nota") },
            singleLine = true,
            supportingText = supporting("Contoh: Terima kasih atas kepercayaan Anda."),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            )
        )

        OutlinedTextField(
            value = state.terms,
            onValueChange = viewModel::onTermsChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Syarat & ketentuan") },
            supportingText = supporting("Satu aturan per baris. Kosongkan bila tidak ingin dicetak."),
            minLines = 5,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            )
        )

        OutlinedTextField(
            value = state.warrantyDays,
            onValueChange = viewModel::onWarrantyChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Garansi bawaan (hari)") },
            singleLine = true,
            supportingText = supporting("Terisi otomatis di service baru. 0 = tanpa garansi."),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            )
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Button(
            onClick = viewModel::save,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.isSaving) "Menyimpan…" else "Simpan")
        }
    }
}
