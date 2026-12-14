package id.nadaflash.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Daftar pengaturan: Profil Toko, Printer Thermal, Template WhatsApp, dan Cadangkan & Pulihkan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenShopProfile: () -> Unit,
    onOpenPrinter: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenBackup: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pengaturan") },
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
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            ListItem(
                headlineContent = { Text("Profil Toko") },
                supportingContent = { Text("Nama, alamat, telepon, dan syarat & ketentuan di nota") },
                leadingContent = { Icon(Icons.Filled.Storefront, contentDescription = null) },
                trailingContent = {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                },
                modifier = Modifier.clickable(onClick = onOpenShopProfile)
            )
            ListItem(
                headlineContent = { Text("Printer Thermal") },
                supportingContent = { Text("Pilih printer Bluetooth dan lebar kertas 58 atau 80 mm") },
                leadingContent = { Icon(Icons.Filled.Print, contentDescription = null) },
                trailingContent = {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                },
                modifier = Modifier.clickable(onClick = onOpenPrinter)
            )
            ListItem(
                headlineContent = { Text("Template WhatsApp") },
                supportingContent = { Text("Ubah isi pesan WhatsApp untuk setiap status service") },
                leadingContent = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null) },
                trailingContent = {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                },
                modifier = Modifier.clickable(onClick = onOpenTemplates)
            )
            ListItem(
                headlineContent = { Text("Cadangkan & Pulihkan") },
                supportingContent = { Text("Simpan semua data dan foto ke satu berkas, atau pulihkan darinya") },
                leadingContent = { Icon(Icons.Filled.Backup, contentDescription = null) },
                trailingContent = {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                },
                modifier = Modifier.clickable(onClick = onOpenBackup)
            )
        }
    }
}
