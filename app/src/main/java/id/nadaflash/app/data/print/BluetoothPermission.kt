package id.nadaflash.app.data.print

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Izin Bluetooth untuk mencetak. Android 12 ke atas meminta BLUETOOTH_CONNECT saat aplikasi
 * berjalan; Android 11 ke bawah cukup izin biasa di manifest, sehingga tidak ada dialog.
 */
object BluetoothPermission {

    const val NAME: String = Manifest.permission.BLUETOOTH_CONNECT

    val isRuntimeRequired: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun isGranted(context: Context): Boolean =
        !isRuntimeRequired ||
            ContextCompat.checkSelfPermission(context, NAME) == PackageManager.PERMISSION_GRANTED
}
