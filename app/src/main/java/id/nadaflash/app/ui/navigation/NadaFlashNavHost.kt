package id.nadaflash.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import id.nadaflash.app.ui.common.PlaceholderScreen
import id.nadaflash.app.ui.home.HomeScreen

/**
 * Peta navigasi seluruh aplikasi. Layar placeholder diganti layar sungguhan di tahap berikutnya:
 * Service & Pelanggan (Tahap 3), Stok (Tahap 4), Laporan (Tahap 5).
 */
@Composable
fun NadaFlashNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.HOME.route,
        modifier = modifier
    ) {
        composable(TopLevelDestination.HOME.route) { HomeScreen() }

        composable(TopLevelDestination.SERVICE.route) {
            PlaceholderScreen("Service", "Daftar service, filter status, dan pencarian — Tahap 3")
        }
        composable(TopLevelDestination.CUSTOMER.route) {
            PlaceholderScreen("Pelanggan", "Daftar pelanggan dan riwayat service — Tahap 3")
        }
        composable(TopLevelDestination.STOCK.route) {
            PlaceholderScreen("Stok", "Sparepart, stok menipis, dan restock — Tahap 4")
        }
        composable(TopLevelDestination.REPORT.route) {
            PlaceholderScreen("Laporan", "Pendapatan, laba, dan ekspor PDF/Excel — Tahap 5")
        }

        composable(Routes.SERVICE_NEW) {
            PlaceholderScreen("Service Baru", "Form penerimaan service — Tahap 3")
        }
    }
}
