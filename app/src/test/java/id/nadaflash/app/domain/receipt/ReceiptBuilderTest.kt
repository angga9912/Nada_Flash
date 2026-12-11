package id.nadaflash.app.domain.receipt

import id.nadaflash.app.data.local.entity.CustomerEntity
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.entity.ServicePartEntity
import id.nadaflash.app.data.local.entity.ShopProfileEntity
import id.nadaflash.app.data.local.relation.ServiceOrderDetail
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.model.ScreenLockType
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatRupiah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptBuilderTest {

    private val day = 86_400_000L
    private val t0 = 1_796_000_000_000L // sekitar Des 2026

    private val shop = ShopProfileEntity(
        name = "Nada Flash.id",
        address = "Jl. Mawar 1\nKota X",
        phone = "0812-0000",
        receiptFooter = "Terima kasih.",
        termsAndConditions = "1. Bawa tanda terima.\n\n2. Garansi sesuai kesepakatan."
    )

    private fun order(
        status: ServiceStatus = ServiceStatus.RECEIVED,
        block: ServiceOrderEntity.() -> ServiceOrderEntity = { this }
    ) = ServiceOrderEntity(
        id = 1,
        serviceNumber = "SRV-20261210-001",
        customerId = 1,
        brand = "Samsung",
        model = "A12",
        imei = "356938035643809",
        withCharger = true,
        withSimCard = true,
        accessoriesNote = "earphone",
        physicalCondition = "retak sudut kiri atas",
        complaint = "Layar pecah dan sentuhan mati",
        screenLockType = ScreenLockType.PIN,
        screenLockSecret = "ENCRYPTED-SECRET-123456",
        estimatedCost = 350_000,
        estimatedDoneAt = t0 + 3 * day,
        status = status,
        createdAt = t0,
        updatedAt = t0
    ).block()

    private fun detail(
        order: ServiceOrderEntity = order(),
        parts: List<ServicePartEntity> = emptyList(),
        payments: List<PaymentEntity> = emptyList(),
        phone: String = "081234567890"
    ) = ServiceOrderDetail(
        order = order,
        customer = CustomerEntity(id = 1, name = "Budi Santoso", phone = phone),
        photos = emptyList(),
        logs = emptyList(),
        parts = parts,
        payments = payments
    )

    private fun payment(id: Long, type: PaymentType, method: PaymentMethod, amount: Long, at: Long = t0) =
        PaymentEntity(id = id, serviceOrderId = 1, type = type, method = method, amount = amount, paidAt = at)

    private fun part(id: Long, name: String, qty: Int, buy: Long, sell: Long) =
        ServicePartEntity(
            id = id, serviceOrderId = 1, name = name, quantity = qty,
            buyPrice = buy, sellPrice = sell, createdAt = t0 + id
        )

    private fun Receipt.rows(): List<ReceiptRow> = sections.flatMap { it.rows }

    private fun Receipt.keyValue(label: String): ReceiptRow.KeyValue? =
        rows().filterIsInstance<ReceiptRow.KeyValue>().firstOrNull { it.label == label }

    private fun Receipt.section(title: String): ReceiptSection? = sections.firstOrNull { it.title == title }

    // --- Kepala nota ---

    @Test
    fun kepala_namaTokoKontakDanFooter() {
        val receipt = ReceiptBuilder.build(ReceiptKind.INTAKE, detail(), shop)

        assertEquals("Nada Flash.id", receipt.shopName)
        assertEquals(listOf("Jl. Mawar 1", "Kota X", "Telp. 0812-0000"), receipt.shopContact)
        assertEquals("Terima kasih.", receipt.footer)
        assertEquals("TANDA TERIMA SERVICE", receipt.title)
    }

    @Test
    fun kepala_profilKosong_memakaiNamaBawaanTanpaKontak() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(),
            shop.copy(name = "  ", address = "", phone = "", receiptFooter = " ", termsAndConditions = "")
        )

        assertEquals("Nada Flash.id", receipt.shopName)
        assertTrue(receipt.shopContact.isEmpty())
        assertNull(receipt.footer)
        assertNull(receipt.section("Syarat & ketentuan"))
    }

    // --- Tanda terima ---

    @Test
    fun tandaTerima_memuatDataPerangkatDanKeluhan() {
        val receipt = ReceiptBuilder.build(ReceiptKind.INTAKE, detail(), shop)

        assertEquals("SRV-20261210-001", receipt.keyValue("No. Service")?.value)
        assertEquals("Budi Santoso", receipt.keyValue("Pelanggan")?.value)
        assertEquals("081234567890", receipt.keyValue("No. HP")?.value)
        assertEquals("Samsung A12", receipt.keyValue("Perangkat")?.value)
        assertEquals("356938035643809", receipt.keyValue("IMEI")?.value)
        assertEquals("Charger, Kartu SIM, earphone", receipt.keyValue("Kelengkapan")?.value)
        val notes = receipt.rows().filterIsInstance<ReceiptRow.Note>()
        assertEquals("Layar pecah dan sentuhan mati", notes.first { it.label == "Keluhan" }.text)
        assertEquals("retak sudut kiri atas", notes.first { it.label == "Kondisi fisik" }.text)
    }

    @Test
    fun tandaTerima_rahasiaKunciLayarTidakPernahTercetak() {
        val receipt = ReceiptBuilder.build(ReceiptKind.INTAKE, detail(), shop)

        assertEquals("Diberikan (PIN)", receipt.keyValue("Kunci layar")?.value)
        assertFalse(receipt.allText().contains("ENCRYPTED-SECRET-123456"))
    }

    @Test
    fun tandaTerima_tanpaKunciLayar_barisTidakAda() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INTAKE,
            detail(order = order { copy(screenLockType = ScreenLockType.NONE, screenLockSecret = null) }),
            shop
        )

        assertNull(receipt.keyValue("Kunci layar"))
    }

    @Test
    fun tandaTerima_tanpaKelengkapan_tertulisTidakAda() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INTAKE,
            detail(
                order = order {
                    copy(withCharger = false, withSimCard = false, accessoriesNote = null, imei = null)
                }
            ),
            shop
        )

        assertEquals("Tidak ada", receipt.keyValue("Kelengkapan")?.value)
        assertNull(receipt.keyValue("IMEI"))
    }

    @Test
    fun tandaTerima_estimasiDpDanTandaTangan() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INTAKE,
            detail(payments = listOf(payment(1, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 100_000))),
            shop
        )

        assertEquals(formatRupiah(350_000), receipt.keyValue("Estimasi biaya")?.value)
        assertEquals(formatDate(t0 + 3 * day), receipt.keyValue("Estimasi selesai")?.value)
        assertEquals(formatRupiah(100_000), receipt.keyValue("DP diterima")?.value)
        assertEquals(listOf("Pelanggan", "Penerima"), receipt.signatures)
    }

    @Test
    fun tandaTerima_tanpaEstimasiDanDp() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INTAKE,
            detail(order = order { copy(estimatedCost = 0, estimatedDoneAt = null) }),
            shop
        )

        assertEquals("Menyusul", receipt.keyValue("Estimasi biaya")?.value)
        assertNull(receipt.keyValue("Estimasi selesai"))
        assertNull(receipt.keyValue("DP diterima"))
    }

    @Test
    fun syaratKetentuan_barisKosongDibuang_satuParagrafPerBaris() {
        val receipt = ReceiptBuilder.build(ReceiptKind.INTAKE, detail(), shop)

        val terms = receipt.section("Syarat & ketentuan")
        assertNotNull(terms)
        assertEquals(
            listOf("1. Bawa tanda terima.", "2. Garansi sesuai kesepakatan."),
            terms!!.rows.filterIsInstance<ReceiptRow.Paragraph>().map { it.text }
        )
    }

    // --- Nota ---

    @Test
    fun nota_rincianBiayaDenganSparepartDanDiskon() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(
                order = order(ServiceStatus.DONE) { copy(laborCost = 100_000, discount = 20_000, completedAt = t0 + day) },
                parts = listOf(part(2, "Baterai", 1, 50_000, 80_000), part(1, "LCD A12", 2, 100_000, 150_000))
            ),
            shop
        )

        val cost = receipt.section("Rincian biaya")!!.rows.filterIsInstance<ReceiptRow.KeyValue>()
        // Sparepart urut waktu pasang (LCD dulu, createdAt lebih kecil).
        assertEquals(
            listOf(
                "Jasa service",
                "LCD A12 (2 x ${formatRupiah(150_000)})",
                "Baterai (1 x ${formatRupiah(80_000)})",
                "Diskon",
                "TOTAL"
            ),
            cost.map { it.label }
        )
        assertEquals(formatRupiah(300_000), cost[1].value)
        assertEquals("-" + formatRupiah(20_000), cost[3].value)
        // 100.000 + 300.000 + 80.000 - 20.000
        assertEquals(formatRupiah(460_000), cost.last().value)
        assertTrue(cost.last().bold)
    }

    @Test
    fun nota_tanpaBiaya_tertulisTidakAdaBiayaDanTanpaTotal() {
        val receipt = ReceiptBuilder.build(ReceiptKind.INVOICE, detail(order = order(ServiceStatus.DONE)), shop)

        val rows = receipt.section("Rincian biaya")!!.rows
        assertTrue(rows.any { it is ReceiptRow.Paragraph && it.text == "Tidak ada biaya yang dicatat." })
        assertNull(receipt.keyValue("TOTAL"))
    }

    @Test
    fun nota_statusBelumSelesai_diberiCatatanRincianBisaBerubah() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(order = order(ServiceStatus.IN_PROGRESS) { copy(laborCost = 50_000) }),
            shop
        )
        val done = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(order = order(ServiceStatus.DONE) { copy(laborCost = 50_000) }),
            shop
        )

        fun Receipt.hasDraftNote() = section("Rincian biaya")!!.rows
            .any { it is ReceiptRow.Paragraph && it.text.contains("masih bisa berubah") }
        assertTrue(receipt.hasDraftNote())
        assertFalse(done.hasDraftNote())
    }

    @Test
    fun nota_lunas() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(
                order = order(ServiceStatus.PICKED_UP) { copy(laborCost = 150_000) },
                payments = listOf(
                    payment(1, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 50_000, t0),
                    payment(2, PaymentType.SETTLEMENT, PaymentMethod.QRIS, 100_000, t0 + day)
                )
            ),
            shop
        )

        val payments = receipt.section("Pembayaran")!!.rows.filterIsInstance<ReceiptRow.KeyValue>()
        assertEquals("DP - Tunai, ${formatDate(t0)}", payments[0].label)
        assertEquals("Pelunasan - QRIS, ${formatDate(t0 + day)}", payments[1].label)
        assertEquals(formatRupiah(150_000), receipt.keyValue("Total dibayar")?.value)
        assertEquals("LUNAS", receipt.keyValue("Status")?.value)
        assertNull(receipt.keyValue("Sisa pembayaran"))
        assertTrue(receipt.signatures.isEmpty())
    }

    @Test
    fun nota_belumLunas_menampilkanSisa() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(
                order = order(ServiceStatus.DONE) { copy(laborCost = 200_000) },
                payments = listOf(payment(1, PaymentType.DOWN_PAYMENT, PaymentMethod.TRANSFER, 80_000))
            ),
            shop
        )

        assertEquals(formatRupiah(120_000), receipt.keyValue("Sisa pembayaran")?.value)
        assertNull(receipt.keyValue("Status"))
    }

    @Test
    fun nota_kelebihanBayarDanPengembalian() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(
                order = order(ServiceStatus.CANCELLED) { copy(laborCost = 0) },
                payments = listOf(
                    payment(1, PaymentType.DOWN_PAYMENT, PaymentMethod.CASH, 100_000),
                    payment(2, PaymentType.REFUND, PaymentMethod.CASH, -60_000, t0 + day)
                )
            ),
            shop
        )

        val payments = receipt.section("Pembayaran")!!.rows.filterIsInstance<ReceiptRow.KeyValue>()
        assertEquals("-" + formatRupiah(60_000), payments[1].value)
        assertEquals(formatRupiah(40_000), receipt.keyValue("Total dibayar")?.value)
        assertEquals(formatRupiah(40_000), receipt.keyValue("Kelebihan bayar")?.value)
    }

    @Test
    fun nota_tanpaPembayaranDanTanpaBiaya_tertulisBelumAdaPembayaran() {
        val receipt = ReceiptBuilder.build(ReceiptKind.INVOICE, detail(order = order(ServiceStatus.DONE)), shop)

        val rows = receipt.section("Pembayaran")!!.rows
        assertTrue(rows.any { it is ReceiptRow.Paragraph && it.text == "Belum ada pembayaran." })
        assertNull(receipt.keyValue("Total dibayar"))
    }

    @Test
    fun nota_tanggalSelesaiDanDiambil() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(order = order(ServiceStatus.PICKED_UP) { copy(completedAt = t0 + day, pickedUpAt = t0 + 2 * day) }),
            shop
        )

        assertEquals(formatDate(t0 + day), receipt.keyValue("Selesai")?.value)
        assertEquals(formatDate(t0 + 2 * day), receipt.keyValue("Diambil")?.value)
    }

    @Test
    fun nota_garansiSudahBerlaku_menyebutTanggalAkhir() {
        val ends = t0 + 30 * day
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(order = order(ServiceStatus.PICKED_UP) { copy(warrantyDays = 30, warrantyEndsAt = ends) }),
            shop
        )

        assertEquals("30 hari", receipt.keyValue("Garansi")?.value)
        assertEquals(formatDate(ends), receipt.keyValue("Berlaku sampai")?.value)
    }

    @Test
    fun nota_garansiBelumBerlaku_menjelaskanMulaiSaatDiambil() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(order = order(ServiceStatus.DONE) { copy(warrantyDays = 14) }),
            shop
        )

        assertEquals("14 hari", receipt.keyValue("Garansi")?.value)
        assertNull(receipt.keyValue("Berlaku sampai"))
        assertTrue(
            receipt.section("Garansi")!!.rows.any { it is ReceiptRow.Paragraph && it.text.contains("sejak perangkat diambil") }
        )
    }

    @Test
    fun nota_tanpaGaransi_bagianGaransiTidakAda() {
        val receipt = ReceiptBuilder.build(ReceiptKind.INVOICE, detail(order = order(ServiceStatus.DONE)), shop)

        assertNull(receipt.section("Garansi"))
    }

    @Test
    fun nota_rahasiaKunciLayarTidakPernahTercetak() {
        val receipt = ReceiptBuilder.build(
            ReceiptKind.INVOICE,
            detail(order = order(ServiceStatus.DONE) { copy(laborCost = 10_000) }),
            shop
        )

        assertFalse(receipt.allText().contains("ENCRYPTED-SECRET-123456"))
        assertNull(receipt.keyValue("Kunci layar"))
    }

    @Test
    fun pelangganTanpaNomorHp_barisHpTidakAda() {
        val receipt = ReceiptBuilder.build(ReceiptKind.INTAKE, detail(phone = ""), shop)

        assertNull(receipt.keyValue("No. HP"))
    }
}
