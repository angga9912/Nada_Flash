package id.nadaflash.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import id.nadaflash.app.ui.common.PlaceholderScreen
import id.nadaflash.app.ui.customer.CustomerDetailScreen
import id.nadaflash.app.ui.customer.CustomerFormScreen
import id.nadaflash.app.ui.customer.CustomerListScreen
import id.nadaflash.app.ui.home.HomeScreen

/**
 * Peta navigasi seluruh aplikasi. Layar placeholder diganti layar sungguhan di tahap berikutnya:
 * Service (Tahap 3B/3C), Stok (Tahap 4), Laporan (Tahap 5).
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
            CustomerListScreen(
                onOpenCustomer = { navController.navigate(Routes.customerDetail(it)) },
                onAddCustomer = { navController.navigate(Routes.CUSTOMER_NEW) }
            )
        }
        composable(TopLevelDestination.STOCK.route) {
            PlaceholderScreen("Stok", "Sparepart, stok menipis, dan restock — Tahap 4")
        }
        composable(TopLevelDestination.REPORT.route) {
            PlaceholderScreen("Laporan", "Pendapatan, laba, dan ekspor PDF/Excel — Tahap 5")
        }

        composable(Routes.SERVICE_NEW) {
            PlaceholderScreen("Service Baru", "Form penerimaan service — Tahap 3B")
        }

        // --- Pelanggan (Tahap 3A) ---
        composable(Routes.CUSTOMER_NEW) {
            CustomerFormScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.CUSTOMER_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_CUSTOMER_ID) { type = NavType.LongType })
        ) {
            CustomerDetailScreen(
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.customerEdit(it)) }
            )
        }
        composable(
            route = Routes.CUSTOMER_EDIT,
            arguments = listOf(navArgument(Routes.ARG_CUSTOMER_ID) { type = NavType.LongType })
        ) {
            CustomerFormScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
    }
}
