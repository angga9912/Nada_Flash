package id.nadaflash.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import id.nadaflash.app.ui.NadaFlashRoot
import id.nadaflash.app.ui.crash.CrashReportDialog
import id.nadaflash.app.ui.theme.NadaFlashTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Tampilan layar penuh di belakang status bar & navigation bar; Scaffold mengatur inset-nya.
        enableEdgeToEdge()
        setContent {
            NadaFlashTheme {
                NadaFlashRoot()
                CrashReportDialog()
            }
        }
    }
}
