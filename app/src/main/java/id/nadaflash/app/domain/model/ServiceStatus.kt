package id.nadaflash.app.domain.model

/**
 * Status siklus hidup sebuah service.
 *
 * PENTING: yang disimpan di database adalah NAMA enum (mis. "IN_PROGRESS"), bukan [label].
 * Jangan mengganti nama konstanta setelah aplikasi dipakai; untuk mengubah teks yang
 * tampil di layar cukup ubah [label].
 *
 * Urutan deklarasi = urutan alur kerja normal (dipakai untuk tab filter & dropdown status).
 * Perpindahan status tidak dibatasi ketat (pemilik boleh lompat, mis. langsung
 * RECEIVED -> DONE untuk service kilat); setiap perpindahan tercatat di tabel service_logs.
 */
enum class ServiceStatus(
    val label: String,
    /** Status akhir: HP sudah keluar dari toko atau service batal. */
    val isFinal: Boolean = false
) {
    RECEIVED("Diterima"),
    DIAGNOSING("Diagnosa"),
    WAITING_CONFIRMATION("Menunggu Konfirmasi"),
    WAITING_PARTS("Menunggu Sparepart"),
    IN_PROGRESS("Dikerjakan"),
    DONE("Selesai"),
    PICKED_UP("Diambil", isFinal = true),
    CANCELLED("Dibatalkan", isFinal = true);

    companion object {
        /** Service yang masih ada di toko (belum diambil / dibatalkan). */
        val ACTIVE: List<ServiceStatus> = entries.filter { !it.isFinal }
    }
}
