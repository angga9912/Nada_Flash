package id.nadaflash.app.data.print

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import id.nadaflash.app.domain.print.PrinterDevice
import id.nadaflash.app.domain.print.PrinterSettings
import id.nadaflash.app.domain.print.ThermalPaper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Menyimpan printer yang dipilih dan lebar kertasnya di HP ini. Pengaturan sekecil ini tidak
 * perlu masuk database Room, jadi skema database tidak berubah.
 */
@Singleton
class PrinterSettingsStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<PrinterSettings> = _settings.asStateFlow()

    fun selectPrinter(device: PrinterDevice) {
        prefs.edit()
            .putString(KEY_ADDRESS, device.address)
            .putString(KEY_NAME, device.name)
            .apply()
        _settings.value = read()
    }

    fun forgetPrinter() {
        prefs.edit()
            .remove(KEY_ADDRESS)
            .remove(KEY_NAME)
            .apply()
        _settings.value = read()
    }

    fun setPaper(paper: ThermalPaper) {
        prefs.edit().putString(KEY_PAPER, paper.name).apply()
        _settings.value = read()
    }

    private fun read() = PrinterSettings(
        address = prefs.getString(KEY_ADDRESS, null)?.takeIf { it.isNotBlank() },
        name = prefs.getString(KEY_NAME, null),
        paper = ThermalPaper.fromName(prefs.getString(KEY_PAPER, null))
    )

    private companion object {
        const val FILE = "printer_settings"
        const val KEY_ADDRESS = "address"
        const val KEY_NAME = "name"
        const val KEY_PAPER = "paper"
    }
}
