package id.nadaflash.app.domain.dashboard

import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.relation.ServiceListItem
import id.nadaflash.app.data.local.relation.StatusCount
import id.nadaflash.app.data.local.relation.UnpaidSummary
import id.nadaflash.app.domain.model.ServiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardLogicTest {

    private fun count(status: ServiceStatus, total: Int) = StatusCount(status, total)

    private fun item(id: Long = 1) = ServiceListItem(
        id = id,
        serviceNumber = "SV-$id",
        customerName = "Budi",
        customerPhone = "0812",
        brand = "Samsung",
        model = "A12",
        status = ServiceStatus.DONE,
        createdAt = 0,
        estimatedDoneAt = null,
        warrantyEndsAt = null,
        totalCost = 100_000,
        totalPaid = 0
    )

    @Test
    fun summarize_kosong() {
        val s = DashboardLogic.summarize(emptyList())
        assertEquals(StatusSummary(), s)
        assertEquals(0, s.active)
    }

    @Test
    fun summarize_menggabungkanDuaStatusMenunggu() {
        val s = DashboardLogic.summarize(
            listOf(
                count(ServiceStatus.RECEIVED, 3),
                count(ServiceStatus.DIAGNOSING, 2),
                count(ServiceStatus.WAITING_CONFIRMATION, 4),
                count(ServiceStatus.WAITING_PARTS, 1),
                count(ServiceStatus.IN_PROGRESS, 5),
                count(ServiceStatus.DONE, 6)
            )
        )
        assertEquals(3, s.received)
        assertEquals(2, s.diagnosing)
        assertEquals(5, s.waiting)
        assertEquals(5, s.inProgress)
        assertEquals(6, s.ready)
        assertEquals(21, s.active)
    }

    @Test
    fun summarize_diambilDanBatalTidakDihitung() {
        val s = DashboardLogic.summarize(
            listOf(
                count(ServiceStatus.PICKED_UP, 500),
                count(ServiceStatus.CANCELLED, 40),
                count(ServiceStatus.RECEIVED, 1)
            )
        )
        assertEquals(1, s.active)
    }

    @Test
    fun statusTerlambat_hanyaYangBelumSelesaiDikerjakan() {
        val overdue = DashboardLogic.OVERDUE_STATUSES
        assertFalse(ServiceStatus.DONE in overdue)
        assertFalse(ServiceStatus.PICKED_UP in overdue)
        assertFalse(ServiceStatus.CANCELLED in overdue)
        assertTrue(ServiceStatus.RECEIVED in overdue)
        assertTrue(ServiceStatus.DIAGNOSING in overdue)
        assertTrue(ServiceStatus.WAITING_CONFIRMATION in overdue)
        assertTrue(ServiceStatus.WAITING_PARTS in overdue)
        assertTrue(ServiceStatus.IN_PROGRESS in overdue)
    }

    @Test
    fun statusPiutang_selesaiDanDiambil() {
        assertEquals(
            setOf(ServiceStatus.DONE, ServiceStatus.PICKED_UP),
            DashboardLogic.UNPAID_STATUSES.toSet()
        )
    }

    @Test
    fun preview_dibatasiDanPenandaMasihAdaSisa() {
        val empty = DashboardLogic.preview(emptyList<Int>(), 5)
        assertTrue(empty.isEmpty)
        assertFalse(empty.hasMore)

        val exact = DashboardLogic.preview(listOf(1, 2, 3, 4, 5), 5)
        assertEquals(listOf(1, 2, 3, 4, 5), exact.items)
        assertFalse(exact.hasMore)

        val more = DashboardLogic.preview(listOf(1, 2, 3, 4, 5, 6), 5)
        assertEquals(listOf(1, 2, 3, 4, 5), more.items)
        assertTrue(more.hasMore)
    }

    @Test
    fun needsAttention_kosongBerartiTidakAdaYangPerluPerhatian() {
        assertFalse(DashboardSnapshot().needsAttention)
    }

    @Test
    fun needsAttention_setiapSumberMemicu() {
        val one = Preview(listOf(item()))
        assertTrue(DashboardSnapshot(readyForPickup = one).needsAttention)
        assertTrue(DashboardSnapshot(overdue = one).needsAttention)
        assertTrue(DashboardSnapshot(warrantyEnding = one).needsAttention)
        assertTrue(DashboardSnapshot(unpaid = UnpaidSummary(1, 50_000)).needsAttention)
        assertTrue(DashboardSnapshot(lowStockCount = 2).needsAttention)
    }

    @Test
    fun needsAttention_pendapatanDanJumlahMasukBukanPerhatian() {
        val s = DashboardSnapshot(incomeToday = 1_000_000, incomeMonth = 9_000_000, intakeToday = 7)
        assertFalse(s.needsAttention)
    }

    @Test
    fun snapshot_stokMenipisMenyimpanJumlahPenuhWalauDaftarDibatasi() {
        val parts = (1..8).map { SparepartEntity(id = it.toLong(), name = "LCD $it", stock = 0) }
        val preview = DashboardLogic.preview(parts, 5)
        val snapshot = DashboardSnapshot(lowStock = preview, lowStockCount = parts.size)
        assertEquals(5, snapshot.lowStock.items.size)
        assertTrue(snapshot.lowStock.hasMore)
        assertEquals(8, snapshot.lowStockCount)
    }
}
