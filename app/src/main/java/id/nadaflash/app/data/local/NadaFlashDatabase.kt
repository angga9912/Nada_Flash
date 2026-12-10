package id.nadaflash.app.data.local

import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter
import id.nadaflash.app.data.local.dao.CustomerDao
import id.nadaflash.app.data.local.dao.MessageTemplateDao
import id.nadaflash.app.data.local.dao.NumberSequenceDao
import id.nadaflash.app.data.local.dao.PaymentDao
import id.nadaflash.app.data.local.dao.PaymentWorkflowDao
import id.nadaflash.app.data.local.dao.PhoneModelDao
import id.nadaflash.app.data.local.dao.ServiceIntakeDao
import id.nadaflash.app.data.local.dao.ServiceLogDao
import id.nadaflash.app.data.local.dao.ServiceOrderDao
import id.nadaflash.app.data.local.dao.ServicePartDao
import id.nadaflash.app.data.local.dao.ServicePartWorkflowDao
import id.nadaflash.app.data.local.dao.ServicePhotoDao
import id.nadaflash.app.data.local.dao.ServiceWorkflowDao
import id.nadaflash.app.data.local.dao.ShopProfileDao
import id.nadaflash.app.data.local.dao.SparepartDao
import id.nadaflash.app.data.local.dao.StockDao
import id.nadaflash.app.data.local.dao.StockMovementDao
import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.local.entity.MessageTemplateEntity
import id.nadaflash.app.data.local.entity.NumberSequenceEntity
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.PhoneModelEntity
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.entity.ServicePartEntity
import id.nadaflash.app.data.local.entity.ServicePhotoEntity
import id.nadaflash.app.data.local.entity.ShopProfileEntity
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.entity.StockMovementEntity

/**
 * Database tunggal aplikasi (satu file SQLite: nada_flash.db). Semua data ada di perangkat.
 *
 * - version = 1: skema awal. Setiap perubahan skema berikutnya WAJIB menaikkan version dan
 *   menyertakan migrasi (jangan fallbackToDestructiveMigration: ini data pelanggan nyata).
 * - Enum disimpan sebagai teks nama konstanta (konversi bawaan Room, tanpa TypeConverter).
 * - Foreign key diaktifkan otomatis oleh Room.
 * - Return type PagingSource butuh converter terdaftar di Room 3, jadi didaftarkan di sini
 *   sekali untuk semua DAO.
 * - Folder skema JSON diekspor ke app/schemas lewat konfigurasi Gradle (dibuat di Tahap 2).
 */
@Database(
    entities = [
        CustomerEntity::class,
        ServiceOrderEntity::class,
        ServicePhotoEntity::class,
        ServiceLogEntity::class,
        ServicePartEntity::class,
        PaymentEntity::class,
        SparepartEntity::class,
        StockMovementEntity::class,
        PhoneModelEntity::class,
        NumberSequenceEntity::class,
        ShopProfileEntity::class,
        MessageTemplateEntity::class
    ],
    version = 1,
    exportSchema = true
)
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
abstract class NadaFlashDatabase : RoomDatabase() {

    abstract fun customerDao(): CustomerDao
    abstract fun serviceOrderDao(): ServiceOrderDao
    abstract fun servicePhotoDao(): ServicePhotoDao
    abstract fun serviceLogDao(): ServiceLogDao
    abstract fun servicePartDao(): ServicePartDao
    abstract fun paymentDao(): PaymentDao
    abstract fun sparepartDao(): SparepartDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun stockDao(): StockDao
    abstract fun servicePartWorkflowDao(): ServicePartWorkflowDao
    abstract fun paymentWorkflowDao(): PaymentWorkflowDao
    abstract fun phoneModelDao(): PhoneModelDao
    abstract fun numberSequenceDao(): NumberSequenceDao
    abstract fun serviceIntakeDao(): ServiceIntakeDao
    abstract fun serviceWorkflowDao(): ServiceWorkflowDao
    abstract fun shopProfileDao(): ShopProfileDao
    abstract fun messageTemplateDao(): MessageTemplateDao

    companion object {
        const val DATABASE_NAME = "nada_flash.db"
    }
}
