package id.nadaflash.app.data.local.dao

import androidx.paging.PagingSource
import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.local.relation.CustomerListItem
import kotlinx.coroutines.flow.Flow

/**
 * Catatan Room 3: fungsi DAO wajib `suspend`, kecuali yang mengembalikan Flow atau
 * PagingSource (reaktif).
 */
@Dao
interface CustomerDao {

    @Insert
    suspend fun insert(customer: CustomerEntity): Long

    @Update
    suspend fun update(customer: CustomerEntity)

    /** Gagal (FK RESTRICT) bila pelanggan masih punya service; cek countServices() dulu. */
    @Delete
    suspend fun delete(customer: CustomerEntity)

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getById(id: Long): CustomerEntity?

    @Query("SELECT * FROM customers WHERE id = :id")
    fun observeById(id: Long): Flow<CustomerEntity?>

    @Query("SELECT COUNT(*) FROM service_orders WHERE customerId = :customerId")
    suspend fun countServices(customerId: Long): Int

    /** Deteksi pelanggan ganda saat input: nomor yang sama sudah terdaftar? */
    @Query("SELECT * FROM customers WHERE phone = :phone AND phone != '' LIMIT 1")
    suspend fun findByPhone(phone: String): CustomerEntity?

    /** Daftar pelanggan (Paging) + jumlah dan tanggal service terakhir. Cari: nama / nomor HP. */
    @Query(
        """
        SELECT c.id AS id,
               c.name AS name,
               c.phone AS phone,
               (SELECT COUNT(*) FROM service_orders so WHERE so.customerId = c.id) AS serviceCount,
               (SELECT MAX(so.createdAt) FROM service_orders so WHERE so.customerId = c.id) AS lastServiceAt
        FROM customers c
        WHERE :query = ''
           OR c.name LIKE '%' || :query || '%'
           OR c.phone LIKE '%' || :query || '%'
        ORDER BY c.name COLLATE NOCASE
        """
    )
    fun pagingList(query: String): PagingSource<Int, CustomerListItem>

    /** Saran otomatis pelanggan di form service baru (hasil sedikit, tanpa paging). */
    @Query(
        """
        SELECT * FROM customers
        WHERE name LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%'
        ORDER BY name COLLATE NOCASE
        LIMIT :limit
        """
    )
    suspend fun search(query: String, limit: Int): List<CustomerEntity>
}
