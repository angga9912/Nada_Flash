package id.nadaflash.app.data.print

import id.nadaflash.app.domain.print.EscPosEncoder
import id.nadaflash.app.domain.print.PrintException
import id.nadaflash.app.domain.print.PrintFailure
import id.nadaflash.app.domain.print.PrinterSettings
import id.nadaflash.app.domain.print.ThermalReceiptFormatter
import id.nadaflash.app.domain.receipt.Receipt
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pintu satu-satunya untuk mencetak: membaca printer yang dipilih, menyusun nota menjadi byte
 * ESC/POS sesuai lebar kertas, lalu mengirimkannya. Gagal cetak dilaporkan sebagai
 * [PrintException] dengan pesan yang siap ditampilkan.
 */
@Singleton
class ThermalPrintService @Inject constructor(
    private val store: PrinterSettingsStore,
    private val printer: BluetoothPrinter
) {
    /** Mencetak [receipt]; mengembalikan nama printer yang dipakai. */
    suspend fun printReceipt(receipt: Receipt): String {
        val settings = requireConfigured()
        val lines = ThermalReceiptFormatter.format(receipt, settings.paper)
        printer.send(settings.address.orEmpty(), EscPosEncoder.encode(lines, settings.paper))
        return settings.displayName
    }

    /** Mencetak halaman uji berisi penggaris kolom; mengembalikan nama printer yang dipakai. */
    suspend fun printTestPage(): String {
        val settings = requireConfigured()
        val lines = ThermalReceiptFormatter.testPage(settings.paper, settings.displayName)
        printer.send(settings.address.orEmpty(), EscPosEncoder.encode(lines, settings.paper))
        return settings.displayName
    }

    private fun requireConfigured(): PrinterSettings {
        val settings = store.settings.value
        if (!settings.isConfigured) {
            throw PrintException(
                PrintFailure.NOT_CONFIGURED,
                "Printer belum dipilih. Pilih printer di Pengaturan > Printer Thermal."
            )
        }
        return settings
    }
}
