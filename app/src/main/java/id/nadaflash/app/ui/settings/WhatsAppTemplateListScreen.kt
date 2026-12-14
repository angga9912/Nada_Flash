package id.nadaflash.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.nadaflash.app.domain.model.ServiceStatus

/**
 * Daftar pesan WhatsApp per status service. Ketuk satu baris untuk mengubah isi pesannya.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsAppTemplateListScreen(
    onBack: () -> Unit,
    onEdit: (ServiceStatus) -> Unit,
    viewModel: WhatsAppTemplateListViewModel = hiltViewModel()
) {
    val rows by viewModel.rows.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Template WhatsApp") },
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
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                Text(
                    text = "Pesan yang terisi otomatis di tombol WhatsApp pada detail service. " +
                        "Setiap status punya pesannya sendiri.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
            items(rows, key = { it.status.name }) { row ->
                ListItem(
                    headlineContent = { Text("Saat ${row.status.label}") },
                    supportingContent = {
                        Text(row.body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    },
                    overlineContent = if (row.isCustom) {
                        { Text("Sudah diubah") }
                    } else {
                        null
                    },
                    trailingContent = {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    },
                    modifier = Modifier.clickable { onEdit(row.status) }
                )
                HorizontalDivider()
            }
        }
    }
}
