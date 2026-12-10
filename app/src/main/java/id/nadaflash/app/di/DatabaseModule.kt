package id.nadaflash.app.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.nadaflash.app.data.local.NadaFlashDatabase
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
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

/**
 * Menyediakan database Room dan semua DAO ke seluruh aplikasi lewat Hilt.
 * Repository (Tahap 3+) cukup meminta DAO yang dibutuhkan lewat konstruktor.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NadaFlashDatabase =
        Room.databaseBuilder<NadaFlashDatabase>(context, NadaFlashDatabase.DATABASE_NAME)
            // Room 3 berjalan di atas SQLiteDriver. Driver "bundled" membawa SQLite modern
            // sendiri, sehingga perilaku query sama di semua versi Android (minSdk 26 ke atas).
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            // Sengaja TANPA fallbackToDestructiveMigration: ini data pelanggan nyata.
            .build()

    @Provides fun provideCustomerDao(db: NadaFlashDatabase): CustomerDao = db.customerDao()
    @Provides fun provideServiceOrderDao(db: NadaFlashDatabase): ServiceOrderDao = db.serviceOrderDao()
    @Provides fun provideServicePhotoDao(db: NadaFlashDatabase): ServicePhotoDao = db.servicePhotoDao()
    @Provides fun provideServiceLogDao(db: NadaFlashDatabase): ServiceLogDao = db.serviceLogDao()
    @Provides fun provideServicePartDao(db: NadaFlashDatabase): ServicePartDao = db.servicePartDao()
    @Provides fun providePaymentDao(db: NadaFlashDatabase): PaymentDao = db.paymentDao()
    @Provides fun provideSparepartDao(db: NadaFlashDatabase): SparepartDao = db.sparepartDao()
    @Provides fun provideStockMovementDao(db: NadaFlashDatabase): StockMovementDao = db.stockMovementDao()
    @Provides fun provideStockDao(db: NadaFlashDatabase): StockDao = db.stockDao()
    @Provides fun provideServicePartWorkflowDao(db: NadaFlashDatabase): ServicePartWorkflowDao = db.servicePartWorkflowDao()
    @Provides fun providePaymentWorkflowDao(db: NadaFlashDatabase): PaymentWorkflowDao = db.paymentWorkflowDao()
    @Provides fun providePhoneModelDao(db: NadaFlashDatabase): PhoneModelDao = db.phoneModelDao()
    @Provides fun provideNumberSequenceDao(db: NadaFlashDatabase): NumberSequenceDao = db.numberSequenceDao()
    @Provides fun provideServiceIntakeDao(db: NadaFlashDatabase): ServiceIntakeDao = db.serviceIntakeDao()
    @Provides fun provideServiceWorkflowDao(db: NadaFlashDatabase): ServiceWorkflowDao = db.serviceWorkflowDao()
    @Provides fun provideShopProfileDao(db: NadaFlashDatabase): ShopProfileDao = db.shopProfileDao()
    @Provides fun provideMessageTemplateDao(db: NadaFlashDatabase): MessageTemplateDao = db.messageTemplateDao()
}
