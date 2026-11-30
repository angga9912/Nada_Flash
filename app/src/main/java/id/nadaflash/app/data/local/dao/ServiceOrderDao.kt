package id.nadaflash.app.data.local.dao

import androidx.paging.PagingSource
import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.relation.ServiceListItem
import id.nadaflash.app.data.local.relation.ServiceOrderDetail
import id.nadaflash.app.domain.model.ServiceStatus
import kotlinx.coroutines.flow.Flow

/**
 * SELECT dasar untuk semua daftar service. Menghitung totalCost dan totalPaid lewat subquery
 * berkorelasi; karena query selalu dibatasi LIMIT oleh Paging (dan urut memakai indeks),
 * subquery hanya dihitung untuk baris yang benar-benar dimuat.
 *
 * Rumus totalCost HARUS sama dengan ServiceOrderDetail.totalCost:
 *   laborCost - discount + SUM(quantity * sellPrice sparepart)
 *
 * Catatan kompatibilitas minSdk 26: SQLite bawaan Android 8 adalah 3.18, jadi hindari
 * UPSERT (ON CONFLICT DO UPDATE), RETURNING, dan window function di query manual.
 */
private const val LIST_SELECT = """
    SELECT so.id AS id,
           so.serviceNumber AS serviceNumber,
           c.name AS customerName,
           c.phone AS customerPhone,
           so.brand AS brand,
           so.model AS model,
           so.status AS status,
           so.createdAt AS createdAt,
           so.estimatedDoneAt AS estimatedDoneAt,
           so.warrantyEndsAt AS warrantyEndsAt,
           (so.laborCost - so.discount
              + COALESCE((SELECT SUM(sp.quantity * sp.sellPrice)
                          FROM service_parts sp
                          WHERE sp.serviceOrderId = so.id), 0)) AS totalCost,
           COALESCE((SELECT SUM(p.amount)
                     FROM payments p
                     WHERE p.serviceOrderId = so.id), 0) AS totalPaid
    FROM service_orders so
    INNER JOIN customers c ON c.id = so.customerId
"""

@Dao
interface ServiceOrderDao {

    // ---------- CRUD ----------

    @Insert
    suspend fun insert(order: ServiceOrderEntity): Long

    @Update
    suspend fun update(order: ServiceOrderEntity)

    /** Anak-anaknya (foto, log, sparepart, pembayaran) ikut terhapus lewat FK CASCADE. */
    @Delete
    suspend fun delete(order: ServiceOrderEntity)

    @Query("SELECT * FROM service_orders WHERE id = :id")
    suspend fun getById(id: Long): ServiceOrderEntity?

    @Query("SELECT * FROM service_orders WHERE serviceNumber = :serviceNumber")
    suspend fun getByServiceNumber(serviceNumber: String): ServiceOrderEntity?

    // ---------- Detail ----------

    @Transaction
    @Query("SELECT * FROM service_orders WHERE id = :id")
    fun observeDetail(id: Long): Flow<ServiceOrderDetail?>

    @Transaction
    @Query("SELECT * FROM service_orders WHERE id = :id")
    suspend fun getDetail(id: Long): ServiceOrderDetail?

    // ---------- Daftar ----------

    /**
     * Daftar service (Paging) dengan filter status dan pencarian cepat.
     * - statuses: tab aktif (ServiceStatus.entries untuk "Semua", ServiceStatus.ACTIVE, dst.)
     * - query: kosong = tanpa pencarian; selain itu cocok sebagian pada nomor service,
     *   IMEI, nama pelanggan, nomor HP pelanggan, atau "merek tipe".
     *
     * LIKE '%...%' tidak memakai indeks, tetapi memindai 10.000-an baris hanya beberapa
     * milidetik di SQLite. Bila nanti terasa lambat, ganti dengan tabel FTS.
     */
    @Query(
        """
        $LIST_SELECT
        WHERE so.status IN (:statuses)
          AND (:query = ''
               OR so.serviceNumber LIKE '%' || :query || '%'
               OR so.imei LIKE '%' || :query || '%'
               OR c.name LIKE '%' || :query || '%'
               OR c.phone LIKE '%' || :query || '%'
               OR (so.brand || ' ' || so.model) LIKE '%' || :query || '%')
        ORDER BY so.createdAt DESC
        """
    )
    fun pagingList(statuses: List<ServiceStatus>, query: String): PagingSource<Int, ServiceListItem>

    /** Riwayat service satu pelanggan (layar detail pelanggan). */
    @Query(
        """
        $LIST_SELECT
        WHERE so.customerId = :customerId
        ORDER BY so.createdAt DESC
        """
    )
    fun observeListByCustomer(customerId: Long): Flow<List<ServiceListItem>>

    // ---------- Dashboard ----------

    /** Kartu dashboard: service pada status tertentu, terbaru dulu, dibatasi [limit]. */
    @Query(
        """
        $LIST_SELECT
        WHERE so.status IN (:statuses)
        ORDER BY so.createdAt DESC
        LIMIT :limit
        """
    )
    fun observeByStatuses(statuses: List<ServiceStatus>, limit: Int): Flow<List<ServiceListItem>>

    @Query("SELECT COUNT(*) FROM service_orders WHERE status = :status")
    fun observeCount(status: ServiceStatus): Flow<Int>

    /**
     * Pengingat garansi: service yang SUDAH diambil dan garansinya berakhir di antara
     * [fromMillis]..[toMillis] (mis. 3 hari ke depan). [pickedUp] diisi ServiceStatus.PICKED_UP.
     */
    @Query(
        """
        $LIST_SELECT
        WHERE so.status = :pickedUp
          AND so.warrantyEndsAt IS NOT NULL
          AND so.warrantyEndsAt BETWEEN :fromMillis AND :toMillis
        ORDER BY so.warrantyEndsAt ASC
        """
    )
    fun observeWarrantyEndingBetween(
        pickedUp: ServiceStatus,
        fromMillis: Long,
        toMillis: Long
    ): Flow<List<ServiceListItem>>
}
