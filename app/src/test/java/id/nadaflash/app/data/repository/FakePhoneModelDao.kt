package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.PhoneModelDao
import id.nadaflash.app.data.local.entity.PhoneModelEntity

/**
 * DAO kamus tipe HP palsu di memori. Meniru perilaku database: pasangan merek+tipe unik
 * tanpa membedakan huruf besar/kecil (kolom NOCASE), dan saran diurutkan dari yang paling sering dipakai.
 */
internal class FakePhoneModelDao : PhoneModelDao {
    val rows = mutableListOf<PhoneModelEntity>()

    /** Bila true, [insertIgnore] melempar error (menguji kegagalan pencatatan tipe). */
    var failOnInsert = false

    private var nextId = 1L

    private fun find(brand: String, model: String): Int =
        rows.indexOfFirst { it.brand.equals(brand, ignoreCase = true) && it.model.equals(model, ignoreCase = true) }

    override suspend fun insertAllIgnore(models: List<PhoneModelEntity>) {
        models.forEach { insertIgnore(it) }
    }

    override suspend fun insertIgnore(model: PhoneModelEntity): Long {
        check(!failOnInsert) { "disk penuh (simulasi)" }
        if (find(model.brand, model.model) >= 0) return -1L
        val id = nextId++
        rows += model.copy(id = id)
        return id
    }

    override suspend fun incrementUsage(brand: String, model: String) {
        val index = find(brand, model)
        if (index >= 0) rows[index] = rows[index].copy(usageCount = rows[index].usageCount + 1)
    }

    override suspend fun count(): Int = rows.size

    override suspend fun suggestBrands(query: String, limit: Int): List<String> =
        rows.filter { it.brand.startsWith(query, ignoreCase = true) }
            .groupBy { it.brand.lowercase() }
            .values
            .sortedWith(
                compareByDescending<List<PhoneModelEntity>> { group -> group.sumOf { it.usageCount } }
                    .thenBy { group -> group.first().brand }
            )
            .map { it.first().brand }
            .take(limit)

    override suspend fun suggestModels(brand: String, query: String, limit: Int): List<String> =
        rows.filter { it.brand.equals(brand, ignoreCase = true) && it.model.contains(query, ignoreCase = true) }
            .sortedWith(compareByDescending<PhoneModelEntity> { it.usageCount }.thenBy { it.model })
            .map { it.model }
            .take(limit)
}
