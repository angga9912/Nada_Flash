package id.nadaflash.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.ui.graphics.vector.ImageVector

/** Lima tab di bottom navigation, urut dari kiri ke kanan. */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Beranda", Icons.Filled.Home),
    SERVICE("service", "Service", Icons.Filled.Build),
    CUSTOMER("customer", "Pelanggan", Icons.Filled.People),
    STOCK("stock", "Stok", Icons.Filled.Inventory2),
    REPORT("report", "Laporan", Icons.Filled.BarChart)
}

/** Rute layar di luar tab (tidak menampilkan bottom bar dan FAB). */
object Routes {
    /** Nama argumen id pelanggan di rute detail / ubah / service baru. */
    const val ARG_CUSTOMER_ID = "customerId"

    /** Nama argumen id service di rute detail service. */
    const val ARG_SERVICE_ID = "serviceId"

    /** Nama argumen id sparepart di rute detail / ubah stok. */
    const val ARG_SPAREPART_ID = "sparepartId"

    /** Detail satu service: info, ganti status, catatan, foto, WhatsApp. */
    const val SERVICE_DETAIL = "service/detail/{$ARG_SERVICE_ID}"

    /** Form service baru tanpa pelanggan terpilih (dipakai tombol FAB). */
    const val SERVICE_NEW = "service/new"

    /** Pola rute form service baru; customerId opsional (0 = belum memilih pelanggan). */
    const val SERVICE_NEW_PATTERN = "service/new?$ARG_CUSTOMER_ID={$ARG_CUSTOMER_ID}"

    const val CUSTOMER_NEW = "customer/new"
    const val CUSTOMER_DETAIL = "customer/detail/{$ARG_CUSTOMER_ID}"
    const val CUSTOMER_EDIT = "customer/edit/{$ARG_CUSTOMER_ID}"

    const val STOCK_NEW = "stock/new"
    const val STOCK_DETAIL = "stock/detail/{$ARG_SPAREPART_ID}"
    const val STOCK_EDIT = "stock/edit/{$ARG_SPAREPART_ID}"

    /** Daftar pengaturan dan layar Profil Toko (Tahap 5A). */
    const val SETTINGS = "settings"
    const val SETTINGS_SHOP = "settings/shop"

    /** Printer thermal Bluetooth (Tahap 5D). */
    const val SETTINGS_PRINTER = "settings/printer"

    /** Cadangkan dan pulihkan data (Tahap 6A). */
    const val SETTINGS_BACKUP = "settings/backup"

    /** Daftar dan editor template WhatsApp (Tahap 6C). */
    const val ARG_TEMPLATE_STATUS = "templateStatus"
    const val SETTINGS_TEMPLATES = "settings/templates"
    const val SETTINGS_TEMPLATE_EDIT = "settings/templates/{$ARG_TEMPLATE_STATUS}"

    fun serviceDetail(serviceId: Long) = "service/detail/$serviceId"
    fun templateEdit(statusName: String) = "settings/templates/$statusName"
    fun serviceNew(customerId: Long) = "service/new?$ARG_CUSTOMER_ID=$customerId"
    fun customerDetail(customerId: Long) = "customer/detail/$customerId"
    fun customerEdit(customerId: Long) = "customer/edit/$customerId"
    fun stockDetail(sparepartId: Long) = "stock/detail/$sparepartId"
    fun stockEdit(sparepartId: Long) = "stock/edit/$sparepartId"
}
