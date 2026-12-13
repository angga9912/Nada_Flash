package id.nadaflash.app.data.repository

import id.nadaflash.app.data.local.dao.PaymentDao
import id.nadaflash.app.data.local.dao.ServiceOrderDao
import id.nadaflash.app.data.local.dao.ServicePartDao
import id.nadaflash.app.data.local.relation.ActivityCounts
import id.nadaflash.app.data.local.relation.BrandCount
import id.nadaflash.app.data.local.relation.MethodTotal
import id.nadaflash.app.data.local.relation.PartUsage
import id.nadaflash.app.data.local.relation.PaymentExportRow
import id.nadaflash.app.data.local.relation.PaymentTime
import id.nadaflash.app.data.local.relation.PaymentTotals
import id.nadaflash.app.data.local.relation.RealizedTotals
import id.nadaflash.app.data.local.relation.ServiceReportRow
import id.nadaflash.app.domain.report.ReportLogic
import id.nadaflash.app.domain.report.ReportRange
import id.nadaflash.app.domain.report.ReportSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sumber data Laporan. Angka berupa Flow Room, jadi ikut berubah bila ada pembayaran atau
 * service baru saat layar Laporan terbuka. Rincian untuk ekspor diambil sekali (suspend).
 */
@Singleton
class ReportRepository @Inject constructor(
    private val orderDao: ServiceOrderDao,
    private val paymentDao: PaymentDao,
    private val partDao: ServicePartDao
) {
    fun observeReport(range: ReportRange): Flow<ReportSummary> {
        val from = range.fromMillis
        val to = range.toMillis

        val money = combine(
            paymentDao.observePaymentTotals(from, to),
            paymentDao.observeMethodTotals(from, to),
            paymentDao.observePaymentTimes(from, to)
        ) { totals, methods, times ->
            MoneyBlock(totals, methods, times)
        }
        val services = combine(
            orderDao.observeRealizedTotals(from, to),
            orderDao.observeActivityCounts(from, to),
            partDao.observeTopParts(from, to, ReportLogic.TOP_LIMIT),
            orderDao.observeTopBrands(from, to, ReportLogic.TOP_LIMIT)
        ) { realized, activity, parts, brands ->
            ServiceBlock(realized, activity, parts, brands)
        }
        return combine(money, services) { m, s ->
            ReportSummary(
                range = range,
                payments = m.totals,
                methods = ReportLogic.completeMethods(m.methods),
                income = ReportLogic.incomeSeries(range, m.times),
                realized = s.realized,
                activity = s.activity,
                topParts = s.parts,
                topBrands = s.brands
            )
        }
    }

    suspend fun getPaymentRows(range: ReportRange): List<PaymentExportRow> =
        paymentDao.getExportRows(range.fromMillis, range.toMillis)

    suspend fun getServiceRows(range: ReportRange): List<ServiceReportRow> =
        orderDao.getPickedUpRows(range.fromMillis, range.toMillis)

    private class MoneyBlock(
        val totals: PaymentTotals,
        val methods: List<MethodTotal>,
        val times: List<PaymentTime>
    )

    private class ServiceBlock(
        val realized: RealizedTotals,
        val activity: ActivityCounts,
        val parts: List<PartUsage>,
        val brands: List<BrandCount>
    )
}
