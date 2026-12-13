package id.nadaflash.app.ui.print

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Membuka pengaturan Bluetooth HP, tempat printer dipasangkan. @return false bila gagal dibuka. */
fun Context.openBluetoothSettings(): Boolean = startSettings(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))

/** Membuka halaman info aplikasi, tempat izin yang sudah ditolak bisa diaktifkan lagi. */
fun Context.openAppDetailsSettings(): Boolean = startSettings(
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
)

private fun Context.startSettings(intent: Intent): Boolean = try {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: Exception) {
    false
}
