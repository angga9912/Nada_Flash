package id.nadaflash.app.domain.message

import id.nadaflash.app.data.local.entity.MessageTemplateEntity
import id.nadaflash.app.domain.model.ServiceStatus

/**
 * Template pesan WhatsApp bawaan dan mesin pengisi placeholder.
 *
 * Kunci template = nama [ServiceStatus] (pesan saat status itu) atau kunci khusus di
 * [MessageTemplateEntity]. Template buatan pemilik (tabel message_templates, diedit di
 * Pengaturan pada Tahap 5) menimpa bawaan ini; tanpa baris di tabel, bawaan inilah yang dipakai.
 *
 * Placeholder: {nama} {nomor_service} {tipe_hp} {estimasi} {total} {sisa} {toko} {garansi_sampai}
 * Placeholder yang tidak dikenal dibiarkan apa adanya supaya salah ketik terlihat oleh pemilik.
 */
object WhatsAppTemplates {

    private val PLACEHOLDER = Regex("""\{([a-z_]+)\}""")

    fun defaultFor(status: ServiceStatus): String = defaultFor(status.name)

    fun defaultFor(key: String): String = when (key) {
        ServiceStatus.RECEIVED.name ->
            "Halo {nama}, {tipe_hp} Anda sudah kami terima dengan nomor service {nomor_service}. " +
                "Kami akan kabari setelah selesai dicek. Terima kasih. - {toko}"

        ServiceStatus.DIAGNOSING.name ->
            "Halo {nama}, {tipe_hp} Anda (No. {nomor_service}) sedang kami diagnosa. " +
                "Hasilnya segera kami kabari. - {toko}"

        ServiceStatus.WAITING_CONFIRMATION.name ->
            "Halo {nama}, hasil pengecekan {tipe_hp} Anda (No. {nomor_service}) sudah ada. " +
                "Estimasi biaya {estimasi}. Mohon konfirmasi apakah service dilanjutkan. - {toko}"

        ServiceStatus.WAITING_PARTS.name ->
            "Halo {nama}, {tipe_hp} Anda (No. {nomor_service}) sedang menunggu sparepart. " +
                "Kami kabari begitu sparepart tiba. - {toko}"

        ServiceStatus.IN_PROGRESS.name ->
            "Halo {nama}, {tipe_hp} Anda (No. {nomor_service}) sedang kami kerjakan. " +
                "Kami kabari setelah selesai. - {toko}"

        ServiceStatus.DONE.name ->
            "Halo {nama}, {tipe_hp} Anda (No. {nomor_service}) sudah selesai dan bisa diambil. " +
                "Total biaya {total}, sisa pembayaran {sisa}. Mohon bawa tanda terima. - {toko}"

        ServiceStatus.PICKED_UP.name ->
            "Terima kasih {nama}, {tipe_hp} Anda (No. {nomor_service}) sudah diambil. " +
                "Garansi: {garansi_sampai}. - {toko}"

        ServiceStatus.CANCELLED.name ->
            "Halo {nama}, service {tipe_hp} Anda (No. {nomor_service}) dibatalkan sesuai kesepakatan. " +
                "Silakan ambil perangkat Anda di toko. - {toko}"

        MessageTemplateEntity.KEY_RECEIPT ->
            "Halo {nama}, berikut tanda terima service {tipe_hp} Anda, nomor {nomor_service}. " +
                "Simpan dan bawa saat pengambilan. - {toko}"

        MessageTemplateEntity.KEY_WARRANTY_REMINDER ->
            "Halo {nama}, garansi service {tipe_hp} Anda (No. {nomor_service}) berlaku sampai " +
                "{garansi_sampai}. - {toko}"

        else -> "Halo {nama}, terkait service {tipe_hp} Anda (No. {nomor_service}). - {toko}"
    }

    /**
     * Mengisi placeholder dalam satu putaran, sehingga nilai yang kebetulan mengandung
     * tulisan seperti "{nama}" tidak ikut diganti lagi.
     * [values] berkunci tanpa kurung kurawal, mis. "nama" untuk {nama}.
     */
    fun render(template: String, values: Map<String, String>): String =
        PLACEHOLDER.replace(template) { match -> values[match.groupValues[1]] ?: match.value }
}
