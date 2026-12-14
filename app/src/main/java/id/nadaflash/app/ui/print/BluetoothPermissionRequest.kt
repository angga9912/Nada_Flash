package id.nadaflash.app.ui.print

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import id.nadaflash.app.data.print.BluetoothPermission

/**
 * Mengembalikan fungsi yang memastikan izin Bluetooth sudah ada. Bila sudah diberikan, atau
 * Android tidak memintanya (Android 11 ke bawah), [onResult] langsung dipanggil dengan true;
 * selain itu dialog izin tampil dan hasilnya dikirim ke [onResult].
 */
@Composable
fun rememberBluetoothPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        currentOnResult(granted)
    }
    return remember(context, launcher) {
        {
            if (BluetoothPermission.isGranted(context)) {
                currentOnResult(true)
            } else {
                launcher.launch(BluetoothPermission.NAME)
            }
        }
    }
}
