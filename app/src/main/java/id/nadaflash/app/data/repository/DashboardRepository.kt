package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.PaymentDao
import id.nadaflash.app.data.local.dao.ServiceOrderDao
import id.nadaflash.app.data.local.dao.SparepartDao
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.relation.ServiceListItem
import id.nadaflash.app.data.local.relation.UnpaidSummary
import id.nadaflash.app.domain.dashboard.DashboardLogic
import id.nadaflash.app.domain.dashboard.DashboardSnapshot
import id.nadaflash.app.domain.dashboard.DayWindow
import id.nadaflash.app.domain.dashboard.Preview
import id.nadaflash.app.domain.dashboard.StatusSummary
import id.nadaflash.app.domain.model.ServiceStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sumber data Beranda. Semua berupa Flow dari Room sehingga angka ikut berubah begitu service,
 * pembayaran, atau stok berubah. Daftar dibatasi ([LIST_LIMIT]) agar Beranda tetap ringan
 * walau datanya puluhan ribu baris.
 */
@Singleton
class DashboardRepository @Inject constructor(
    private val orderDao: ServiceOrderDao,
    private val paymentDao: PaymentDao,
    private val sparepartDao: SparepartDao
) {
    fun observeDashboard(window: DayWindow): Flow<DashboardSnapshot> {
        val services = combine(
            observeStatusSummary(),
            observeReadyForPickup(),
            observeOverdue(window),
            observeUnpaid(),
            observeWarrantyEnding(window)
        ) { status, ready, overdue, unpaid, warranty ->
            ServiceBlock(status, ready, overdue, unpaid, warranty)
        }
        val money = combine(
            paymentDao.observeNetBetween(window.dayStart, window.dayEnd),
            paymentDao.observeNetBetween(window.monthStart, window.monthEnd),
            orderDao.observeCountCreatedBetween(window.dayStart, window.dayEnd),
            observeLowStock()
        ) { today, month, intake, lowStock ->
            MoneyBlock(today, month, intake, lowStock)
        }
        return combine(services, money) { s, m ->
            DashboardSnapshot(
                status = s.status,
                incomeToday = m.incomeToday,
                incomeMonth = m.incomeMonth,
                intakeToday = m.intakeToday,
                readyForPickup = s.ready,
                overdue = s.overdue,
                unpaid = s.unpaid,
                lowStock = DashboardLogic.preview(m.lowStock, LIST_LIMIT),
                lowStockCount = m.lowStock.size,
                warrantyEnding = s.warranty
            )
        }
    }

    private fun observeStatusSummary(): Flow<StatusSummary> =
        orderDao.observeStatusCounts().map(DashboardLogic::summarize)

    private fun observeReadyForPickup(): Flow<Preview<ServiceListItem>> =
        orderDao.observeByStatuses(listOf(ServiceStatus.DONE), LIST_LIMIT + 1)
            .map { DashboardLogic.preview(it, LIST_LIMIT) }

    private fun observeOverdue(window: DayWindow): Flow<Preview<ServiceListItem>> =
        orderDao.observeOverdue(DashboardLogic.OVERDUE_STATUSES, window.dayStart, LIST_LIMIT + 1)
            .map { DashboardLogic.preview(it, LIST_LIMIT) }

    private fun observeUnpaid(): Flow<UnpaidSummary> =
        orderDao.observeUnpaidSummary(DashboardLogic.UNPAID_STATUSES)

    private fun observeWarrantyEnding(window: DayWindow): Flow<Preview<ServiceListItem>> =
        orderDao.observeWarrantyEndingBetween(ServiceStatus.PICKED_UP, window.dayStart, window.warrantyUntil)
            .map { DashboardLogic.preview(it, LIST_LIMIT) }

    private fun observeLowStock(): Flow<List<SparepartEntity>> = sparepartDao.observeLowStock()

    private class ServiceBlock(
        val status: StatusSummary,
        val ready: Preview<ServiceListItem>,
        val overdue: Preview<ServiceListItem>,
        val unpaid: UnpaidSummary,
        val warranty: Preview<ServiceListItem>
    )

    private class MoneyBlock(
        val incomeToday: Long,
        val incomeMonth: Long,
        val intakeToday: Int,
        val lowStock: List<SparepartEntity>
    )

    companion object {
        /** Baris yang ditampilkan per kartu daftar di Beranda. */
        const val LIST_LIMIT = 5
    }
}
