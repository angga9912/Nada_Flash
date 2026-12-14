package id.nadaflash.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import id.nadaflash.app.ui.customer.CustomerDetailScreen
import id.nadaflash.app.ui.customer.CustomerFormScreen
import id.nadaflash.app.ui.customer.CustomerListScreen
import id.nadaflash.app.ui.home.HomeScreen
import id.nadaflash.app.ui.service.ServiceDetailScreen
import id.nadaflash.app.ui.service.ServiceFormScreen
import id.nadaflash.app.ui.service.ServiceListScreen
import id.nadaflash.app.ui.report.ReportScreen
import id.nadaflash.app.ui.settings.BackupScreen
import id.nadaflash.app.ui.settings.PrinterSettingsScreen
import id.nadaflash.app.ui.settings.SettingsScreen
import id.nadaflash.app.ui.settings.ShopProfileScreen
import id.nadaflash.app.ui.settings.WhatsAppTemplateEditScreen
import id.nadaflash.app.ui.settings.WhatsAppTemplateListScreen
import id.nadaflash.app.ui.stock.SparepartDetailScreen
import id.nadaflash.app.ui.stock.SparepartFormScreen
import id.nadaflash.app.ui.stock.StockListScreen

/**
 * Peta navigasi seluruh aplikasi.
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
        composable(TopLevelDestination.HOME.route) {
            HomeScreen(
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenService = { navController.navigate(Routes.serviceDetail(it)) },
                onOpenSparepart = { navController.navigate(Routes.stockDetail(it)) }
            )
        }

        composable(TopLevelDestination.SERVICE.route) {
            ServiceListScreen(
                onOpenService = { navController.navigate(Routes.serviceDetail(it)) }
            )
        }
        composable(TopLevelDestination.CUSTOMER.route) {
            CustomerListScreen(
                onOpenCustomer = { navController.navigate(Routes.customerDetail(it)) },
                onAddCustomer = { navController.navigate(Routes.CUSTOMER_NEW) }
            )
        }
        composable(TopLevelDestination.STOCK.route) {
            StockListScreen(
                onOpenSparepart = { navController.navigate(Routes.stockDetail(it)) },
                onAddSparepart = { navController.navigate(Routes.STOCK_NEW) }
            )
        }
        composable(TopLevelDestination.REPORT.route) {
            ReportScreen()
        }

        // --- Stok sparepart (Tahap 4A) ---
        composable(Routes.STOCK_NEW) {
            SparepartFormScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.STOCK_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_SPAREPART_ID) { type = NavType.LongType })
        ) {
            SparepartDetailScreen(
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.stockEdit(it)) }
            )
        }
        composable(
            route = Routes.STOCK_EDIT,
            arguments = listOf(navArgument(Routes.ARG_SPAREPART_ID) { type = NavType.LongType })
        ) {
            SparepartFormScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        // --- Detail service (Tahap 3C) ---
        composable(
            route = Routes.SERVICE_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_SERVICE_ID) { type = NavType.LongType })
        ) {
            ServiceDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenShopProfile = { navController.navigate(Routes.SETTINGS_SHOP) },
                onOpenPrinterSettings = { navController.navigate(Routes.SETTINGS_PRINTER) }
            )
        }

        // --- Pengaturan (Tahap 5A) ---
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenShopProfile = { navController.navigate(Routes.SETTINGS_SHOP) },
                onOpenPrinter = { navController.navigate(Routes.SETTINGS_PRINTER) },
                onOpenTemplates = { navController.navigate(Routes.SETTINGS_TEMPLATES) },
                onOpenBackup = { navController.navigate(Routes.SETTINGS_BACKUP) }
            )
        }
        composable(Routes.SETTINGS_SHOP) {
            ShopProfileScreen(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS_PRINTER) {
            PrinterSettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS_BACKUP) {
            BackupScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS_TEMPLATES) {
            WhatsAppTemplateListScreen(
                onBack = { navController.popBackStack() },
                onEdit = { status -> navController.navigate(Routes.templateEdit(status.name)) }
            )
        }
        composable(
            route = Routes.SETTINGS_TEMPLATE_EDIT,
            arguments = listOf(navArgument(Routes.ARG_TEMPLATE_STATUS) { type = NavType.StringType })
        ) {
            WhatsAppTemplateEditScreen(onBack = { navController.popBackStack() })
        }

        // --- Penerimaan service (Tahap 3B) ---
        composable(
            route = Routes.SERVICE_NEW_PATTERN,
            arguments = listOf(
                navArgument(Routes.ARG_CUSTOMER_ID) {
                    type = NavType.LongType
                    defaultValue = 0L
                }
            )
        ) {
            ServiceFormScreen(
                onBack = { navController.popBackStack() },
                onFinished = {
                    // Setelah service diterima, tampilkan daftar Service dan lepas form dari tumpukan.
                    navController.navigate(TopLevelDestination.SERVICE.route) {
                        popUpTo(TopLevelDestination.HOME.route)
                        launchSingleTop = true
                    }
                }
            )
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
                onEdit = { navController.navigate(Routes.customerEdit(it)) },
                onNewService = { navController.navigate(Routes.serviceNew(it)) },
                onOpenService = { navController.navigate(Routes.serviceDetail(it)) }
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
