package id.nadaflash.app.data.print

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import id.nadaflash.app.domain.print.PrintException
import id.nadaflash.app.domain.print.PrintFailure
import id.nadaflash.app.domain.print.PrinterDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mengirim byte ke printer thermal lewat Bluetooth klasik (profil SPP). Printer harus sudah
 * dipasangkan lebih dulu di pengaturan Bluetooth HP; aplikasi hanya memilih dari daftar itu,
 * sehingga tidak perlu izin pemindaian atau lokasi.
 */
@Singleton
@SuppressLint("MissingPermission")
class BluetoothPrinter @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val adapter: BluetoothAdapter?
        get() = context.getSystemService(BluetoothManager::class.java)?.adapter

    val isAvailable: Boolean get() = adapter != null

    fun isEnabled(): Boolean = adapter?.isEnabled == true

    fun hasPermission(): Boolean = BluetoothPermission.isGranted(context)

    /** Perangkat yang sudah dipasangkan; kosong bila izin belum ada atau Bluetooth mati. */
    fun pairedDevices(): List<PrinterDevice> {
        val bluetooth = adapter ?: return emptyList()
        if (!hasPermission() || !bluetooth.isEnabled) return emptyList()
        return try {
            bluetooth.bondedDevices.orEmpty()
                .map { it.toPrinterDevice() }
                .sortedWith(
                    compareByDescending<PrinterDevice> { it.looksLikePrinter }
                        .thenBy { it.name.lowercase() }
                )
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    /** Menyambung ke printer, mengirim [data] bertahap, lalu menutup sambungan. */
    suspend fun send(address: String, data: ByteArray): Unit = withContext(Dispatchers.IO) {
        val bluetooth = adapter
            ?: throw PrintException(PrintFailure.UNAVAILABLE, "HP ini tidak mendukung Bluetooth.")
        if (!hasPermission()) {
            throw PrintException(
                PrintFailure.NO_PERMISSION,
                "Izin Bluetooth belum diberikan. Izinkan akses Bluetooth lalu coba lagi."
            )
        }
        if (!bluetooth.isEnabled) {
            throw PrintException(PrintFailure.BLUETOOTH_OFF, "Bluetooth mati. Nyalakan Bluetooth lalu coba lagi.")
        }

        val device = try {
            bluetooth.getRemoteDevice(address)
        } catch (e: IllegalArgumentException) {
            throw PrintException(PrintFailure.CONNECT_FAILED, "Alamat printer tidak valid. Pilih ulang printer.")
        }

        try {
            val socket = openSocket(bluetooth, device)
            try {
                val output = socket.outputStream
                var offset = 0
                while (offset < data.size) {
                    val count = minOf(CHUNK_SIZE, data.size - offset)
                    output.write(data, offset, count)
                    output.flush()
                    offset += count
                    delay(CHUNK_DELAY_MS)
                }
                // Beri waktu printer menghabiskan buffer sebelum sambungan ditutup.
                delay(DRAIN_DELAY_MS)
            } catch (e: IOException) {
                throw PrintException(
                    PrintFailure.WRITE_FAILED,
                    "Sambungan ke printer terputus saat mencetak. Coba lagi."
                )
            } finally {
                runCatching { socket.close() }
            }
        } catch (e: SecurityException) {
            throw PrintException(
                PrintFailure.NO_PERMISSION,
                "Izin Bluetooth belum diberikan. Izinkan akses Bluetooth lalu coba lagi."
            )
        }
    }

    /** Mencoba sambungan aman dulu, lalu yang tidak aman; sebagian printer murah hanya mau yang kedua. */
    private fun openSocket(bluetooth: BluetoothAdapter, device: BluetoothDevice): BluetoothSocket {
        // Pemindaian yang sedang berjalan memperlambat dan sering menggagalkan sambungan.
        runCatching { bluetooth.cancelDiscovery() }

        for (secure in listOf(true, false)) {
            val socket = try {
                if (secure) {
                    device.createRfcommSocketToServiceRecord(SPP_UUID)
                } else {
                    device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
                }
            } catch (e: IOException) {
                continue
            }
            try {
                socket.connect()
                return socket
            } catch (e: IOException) {
                runCatching { socket.close() }
            }
        }
        throw PrintException(
            PrintFailure.CONNECT_FAILED,
            "Tidak bisa terhubung ke printer. Pastikan printer menyala, dekat dengan HP, " +
                "dan tidak sedang dipakai HP lain."
        )
    }

    private fun BluetoothDevice.toPrinterDevice(): PrinterDevice {
        val isPrinter = runCatching {
            bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.IMAGING
        }.getOrDefault(false)
        val deviceName = runCatching { name }.getOrNull()
        return PrinterDevice(
            address = address,
            name = deviceName?.takeIf { it.isNotBlank() } ?: address,
            looksLikePrinter = isPrinter
        )
    }

    private companion object {
        /** UUID standar profil Serial Port (SPP) yang dipakai printer thermal. */
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        const val CHUNK_SIZE = 512
        const val CHUNK_DELAY_MS = 30L
        const val DRAIN_DELAY_MS = 600L
    }
}
