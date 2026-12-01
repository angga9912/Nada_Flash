package id.nadaflash.app.data.seed

import id.nadaflash.app.data.local.entity.PhoneModelEntity

/**
 * Daftar bawaan merek dan tipe HP yang umum di Indonesia, hanya untuk saran otomatis.
 * Tipe yang tidak ada di sini tetap bisa diketik bebas; aplikasi akan menyimpannya dan
 * menyarankannya lagi di service berikutnya.
 */
object PhoneModelSeed {

    private val MODELS: Map<String, List<String>> = linkedMapOf(
        "Samsung" to listOf(
            "Galaxy A03", "Galaxy A04", "Galaxy A04s", "Galaxy A05", "Galaxy A05s", "Galaxy A06",
            "Galaxy A13", "Galaxy A14", "Galaxy A15", "Galaxy A16", "Galaxy A23", "Galaxy A24",
            "Galaxy A25", "Galaxy A26", "Galaxy A33", "Galaxy A34", "Galaxy A35", "Galaxy A36",
            "Galaxy A53", "Galaxy A54", "Galaxy A55", "Galaxy A56", "Galaxy M14", "Galaxy M15",
            "Galaxy M34", "Galaxy M35", "Galaxy S21", "Galaxy S22", "Galaxy S23", "Galaxy S24",
            "Galaxy S25", "Galaxy Z Flip", "Galaxy Z Fold"
        ),
        "Xiaomi" to listOf(
            "Redmi A3", "Redmi 9A", "Redmi 9C", "Redmi 10", "Redmi 10C", "Redmi 12", "Redmi 12C",
            "Redmi 13", "Redmi 13C", "Redmi 14C", "Redmi Note 10", "Redmi Note 11", "Redmi Note 12",
            "Redmi Note 13", "Redmi Note 13 Pro", "Redmi Note 14", "Redmi Note 14 Pro",
            "Xiaomi 13T", "Xiaomi 14T", "Mi 11 Lite"
        ),
        "Poco" to listOf("C65", "C75", "M5", "M6", "X5", "X6", "F5", "F6"),
        "Oppo" to listOf(
            "A15", "A16", "A17", "A18", "A38", "A54", "A57", "A58", "A60", "A78", "A79",
            "Reno 8", "Reno 10", "Reno 11", "Reno 12", "Reno 13", "Find X"
        ),
        "Vivo" to listOf(
            "Y12", "Y15", "Y17", "Y17s", "Y20", "Y21", "Y22", "Y27", "Y28", "Y36",
            "V25", "V27", "V29", "V30", "V40", "T1", "X100"
        ),
        "Realme" to listOf(
            "C11", "C15", "C21Y", "C25", "C30", "C33", "C35", "C51", "C53", "C55", "C61", "C63",
            "C65", "Note 50", "8", "9", "10", "11", "12", "GT"
        ),
        "Infinix" to listOf(
            "Hot 10", "Hot 11", "Hot 12", "Hot 20", "Hot 30", "Hot 40", "Hot 50", "Note 12",
            "Note 30", "Note 40", "Smart 6", "Smart 7", "Smart 8", "Smart 9", "Zero 30"
        ),
        "Tecno" to listOf(
            "Spark 10", "Spark 20", "Spark 30", "Camon 20", "Camon 30", "Pova 5", "Pova 6",
            "Pop 7", "Pop 8", "Pop 9"
        ),
        "Itel" to listOf("A60", "A70", "P40", "S23", "Vistafone"),
        "iPhone" to listOf(
            "6", "6s", "7", "7 Plus", "8", "8 Plus", "X", "XR", "XS", "XS Max", "11", "11 Pro",
            "11 Pro Max", "12", "12 Pro", "12 Pro Max", "13", "13 Pro", "13 Pro Max", "14",
            "14 Pro", "14 Pro Max", "15", "15 Pro", "15 Pro Max", "16", "16 Pro", "16 Pro Max", "SE"
        ),
        "Huawei" to listOf("Nova 9", "Nova 10", "Y9", "P30", "P40"),
        "Honor" to listOf("X7", "X8", "X9", "90", "200"),
        "Asus" to listOf("Zenfone 8", "Zenfone 9", "Zenfone 10", "ROG Phone 6", "ROG Phone 7"),
        "Nokia" to listOf("C21", "C31", "G11", "G21", "105"),
        "Advan" to listOf("G9", "Vanguard", "Nasa"),
        "Google" to listOf("Pixel 6", "Pixel 7", "Pixel 8", "Pixel 9"),
        "OnePlus" to listOf("Nord", "9", "10", "11", "12")
    )

    /** Seluruh pasangan merek-tipe sebagai baris siap simpan (bukan buatan pengguna). */
    fun models(): List<PhoneModelEntity> = MODELS.flatMap { (brand, models) ->
        models.map { model -> PhoneModelEntity(brand = brand, model = model, isCustom = false) }
    }
}
