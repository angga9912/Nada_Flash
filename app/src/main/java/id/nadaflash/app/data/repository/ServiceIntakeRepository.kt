package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.ServiceIntakeDao
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.model.ReceivedService
import id.nadaflash.app.domain.model.ScreenLockType
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.domain.util.ServiceNumber
import id.nadaflash.app.security.SecretCipher
import javax.inject.Inject
import javax.inject.Singleton

/** Isian form "Service Baru". Semua teks boleh mentah; repository merapikannya. */
data class NewServiceInput(
    val customerId: Long,
    val brand: String,
    val model: String,
    val imei: String? = null,
    val withCharger: Boolean = false,
    val withSimCard: Boolean = false,
    val withMemoryCard: Boolean = false,
    val withCase: Boolean = false,
    val accessoriesNote: String? = null,
    val physicalCondition: String? = null,
    val complaint: String,
    val screenLockType: ScreenLockType = ScreenLockType.NONE,
    val screenLockSecret: String? = null,
    val estimatedCost: Long = 0,
    val estimatedDoneAt: Long? = null,
    val downPayment: Long = 0,
    val downPaymentMethod: PaymentMethod = PaymentMethod.CASH
)

/** Penerimaan service baru: validasi, enkripsi kunci layar, simpan atomik, belajar tipe HP. */
@Singleton
class ServiceIntakeRepository @Inject constructor(
    private val intakeDao: ServiceIntakeDao,
    private val cipher: SecretCipher,
    private val phoneModels: PhoneModelRepository
) {
    /** @param now waktu penerimaan (epoch ms); parameter agar mudah diuji. */
    suspend fun receive(input: NewServiceInput, now: Long = System.currentTimeMillis()): ReceivedService {
        require(input.customerId > 0) { "Pelanggan wajib dipilih" }
        require(input.brand.isNotBlank()) { "Merek HP wajib diisi" }
        require(input.model.isNotBlank()) { "Tipe HP wajib diisi" }
        require(input.complaint.isNotBlank()) { "Keluhan wajib diisi" }
        require(input.estimatedCost >= 0) { "Estimasi biaya tidak boleh negatif" }
        require(input.downPayment >= 0) { "DP tidak boleh negatif" }

        val brand = input.brand.trim()
        val model = input.model.trim()

        // PIN/pola hanya disimpan bila jenis kuncinya dipilih; selalu terenkripsi.
        val secret = input.screenLockSecret.cleanOrNull()
            ?.takeIf { input.screenLockType != ScreenLockType.NONE }
            ?.let(cipher::encrypt)

        val order = ServiceOrderEntity(
            serviceNumber = "", // diisi dalam transaksi
            customerId = input.customerId,
            brand = brand,
            model = model,
            imei = input.imei.cleanOrNull(),
            withCharger = input.withCharger,
            withSimCard = input.withSimCard,
            withMemoryCard = input.withMemoryCard,
            withCase = input.withCase,
            accessoriesNote = input.accessoriesNote.cleanOrNull(),
            physicalCondition = input.physicalCondition.cleanOrNull(),
            complaint = input.complaint.trim(),
            screenLockType = input.screenLockType,
            screenLockSecret = secret,
            estimatedCost = input.estimatedCost,
            estimatedDoneAt = input.estimatedDoneAt,
            status = ServiceStatus.RECEIVED,
            createdAt = now,
            updatedAt = now
        )
        val downPayment = if (input.downPayment > 0) {
            PaymentEntity(
                serviceOrderId = 0, // diisi dalam transaksi
                type = PaymentType.DOWN_PAYMENT,
                method = input.downPaymentMethod,
                amount = input.downPayment,
                paidAt = now
            )
        } else {
            null
        }

        val received = intakeDao.receive(
            order = order,
            prefix = ServiceNumber.prefixFor(now),
            initialNote = null,
            downPayment = downPayment
        )

        // Belajar tipe HP: kegagalan di sini tidak boleh membatalkan service yang sudah tersimpan.
        runCatching { phoneModels.recordUsage(brand, model) }
        return received
    }
}

private fun String?.cleanOrNull(): String? = this?.trim()?.ifBlank { null }
