package id.nadaflash.app.ui.service

import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.ReceivedService
import id.nadaflash.app.domain.model.ScreenLockType

/** Seluruh isian form "Service Baru". Angka uang disimpan sebagai teks angka (digit saja). */
data class ServiceFormState(
    // --- Pelanggan ---
    val selectedCustomer: CustomerEntity? = null,
    val customerQuery: String = "",
    val customerSuggestions: List<CustomerEntity> = emptyList(),
    val newCustomerMode: Boolean = false,
    val newCustomerName: String = "",
    val newCustomerPhone: String = "",

    // --- Perangkat ---
    val brand: String = "",
    val model: String = "",
    val imei: String = "",
    val brandSuggestions: List<String> = emptyList(),
    val modelSuggestions: List<String> = emptyList(),

    // --- Kelengkapan & kondisi ---
    val withCharger: Boolean = false,
    val withSimCard: Boolean = false,
    val withMemoryCard: Boolean = false,
    val withCase: Boolean = false,
    val accessoriesNote: String = "",
    val physicalCondition: String = "",
    val complaint: String = "",

    // --- Kunci layar ---
    val screenLockType: ScreenLockType = ScreenLockType.NONE,
    val screenLockSecret: String = "",

    // --- Biaya ---
    val estimatedCost: String = "",
    val estimatedDoneAt: Long? = null,
    val downPayment: String = "",
    val downPaymentMethod: PaymentMethod = PaymentMethod.CASH,

    // --- Status form ---
    val errors: ServiceFormErrors = ServiceFormErrors(),
    val isSaving: Boolean = false,
    val saveError: String? = null,
    /** Terisi setelah berhasil disimpan; layar menampilkan dialog nomor service. */
    val received: ReceivedService? = null
)

/** Pesan kesalahan per kolom; null = kolom itu valid. */
data class ServiceFormErrors(
    val customer: String? = null,
    val brand: String? = null,
    val model: String? = null,
    val imei: String? = null,
    val complaint: String? = null
) {
    val hasError: Boolean
        get() = customer != null || brand != null || model != null || imei != null || complaint != null
}

object ServiceFormValidator {

    /** Panjang IMEI umum 15 digit (14 untuk MEID); beri kelonggaran 14-17 agar tidak menolak data asli. */
    private val IMEI_LENGTH = 14..17

    fun validate(state: ServiceFormState): ServiceFormErrors = ServiceFormErrors(
        customer = when {
            state.selectedCustomer != null -> null
            !state.newCustomerMode -> "Pilih pelanggan atau tambah pelanggan baru"
            state.newCustomerName.isBlank() -> "Nama pelanggan baru wajib diisi"
            else -> null
        },
        brand = if (state.brand.isBlank()) "Merek wajib diisi" else null,
        model = if (state.model.isBlank()) "Tipe wajib diisi" else null,
        imei = if (state.imei.isNotBlank() && state.imei.trim().length !in IMEI_LENGTH) {
            "IMEI biasanya 15 digit (boleh dikosongkan)"
        } else {
            null
        },
        complaint = if (state.complaint.isBlank()) "Keluhan wajib diisi" else null
    )
}

/** Mengambil teks angka (digit saja) menjadi Long; kosong atau terlalu besar menjadi 0. */
fun String.toMoney(): Long = trim().toLongOrNull() ?: 0L
