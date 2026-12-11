package id.nadaflash.app.domain.receipt

import id.nadaflash.app.data.local.entity.ServiceOrderEntity
import id.nadaflash.app.data.local.entity.ShopProfileEntity
import id.nadaflash.app.data.local.relation.ServiceOrderDetail
import id.nadaflash.app.domain.model.ScreenLockType
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.ui.common.formatDate
import id.nadaflash.app.ui.common.formatDateTime
import id.nadaflash.app.ui.common.formatRupiah

/**
 * Menyusun isi tanda terima / nota dari data service dan profil toko. Fungsi murni (tanpa
 * Android) agar semua angka dan teksnya bisa diuji.
 *
 * Yang SENGAJA tidak pernah dicetak: PIN/pola/password kunci layar pelanggan. Hanya jenisnya
 * ("Diberikan: PIN") yang tampil, supaya nota yang dibagikan tidak membocorkan rahasia itu.
 */
object ReceiptBuilder {

    fun build(kind: ReceiptKind, detail: ServiceOrderDetail, shop: ShopProfileEntity): Receipt {
        val sections = when (kind) {
            ReceiptKind.INTAKE -> intakeSections(detail)
            ReceiptKind.INVOICE -> invoiceSections(detail)
        }.toMutableList()

        termsSection(shop.termsAndConditions)?.let { sections += it }

        return Receipt(
            kind = kind,
            shopName = shop.name.trim().ifEmpty { "Nada Flash.id" },
            shopContact = contactLines(shop),
            sections = sections,
            signatures = if (kind == ReceiptKind.INTAKE) listOf("Pelanggan", "Penerima") else emptyList(),
            footer = shop.receiptFooter.trim().takeIf { it.isNotEmpty() }
        )
    }

    // ------------------------------------------------------------------ bagian-bagian

    private fun intakeSections(detail: ServiceOrderDetail): List<ReceiptSection> {
        val order = detail.order
        return listOf(
            infoSection(detail),
            deviceSection(order, includeComplaint = true, includeCondition = true),
            ReceiptSection(
                title = "Estimasi",
                rows = buildList {
                    add(
                        ReceiptRow.KeyValue(
                            "Estimasi biaya",
                            if (order.estimatedCost > 0) formatRupiah(order.estimatedCost) else "Menyusul"
                        )
                    )
                    order.estimatedDoneAt?.let { add(ReceiptRow.KeyValue("Estimasi selesai", formatDate(it))) }
                    if (detail.totalPaid > 0) {
                        add(ReceiptRow.KeyValue("DP diterima", formatRupiah(detail.totalPaid), bold = true))
                    }
                }
            )
        )
    }

    private fun invoiceSections(detail: ServiceOrderDetail): List<ReceiptSection> {
        val order = detail.order
        val sections = mutableListOf<ReceiptSection>()

        sections += infoSection(detail, includeDates = true)
        sections += deviceSection(order, includeComplaint = true, includeCondition = false)

        val cost = mutableListOf<ReceiptRow>()
        if (order.status != ServiceStatus.DONE && order.status != ServiceStatus.PICKED_UP) {
            cost += ReceiptRow.Paragraph(
                "Status: ${order.status.label}. Rincian biaya di bawah masih bisa berubah.",
                small = true
            )
        }
        if (order.laborCost > 0) cost += ReceiptRow.KeyValue("Jasa service", formatRupiah(order.laborCost))
        detail.parts
            .sortedWith(compareBy({ it.createdAt }, { it.id }))
            .forEach { part ->
                cost += ReceiptRow.KeyValue(
                    label = "${part.name} (${part.quantity} x ${formatRupiah(part.sellPrice)})",
                    value = formatRupiah(part.quantity * part.sellPrice)
                )
            }
        if (order.discount > 0) cost += ReceiptRow.KeyValue("Diskon", "-" + formatRupiah(order.discount))
        if (cost.none { it is ReceiptRow.KeyValue }) {
            cost += ReceiptRow.Paragraph("Tidak ada biaya yang dicatat.")
        } else {
            cost += ReceiptRow.Divider
            cost += ReceiptRow.KeyValue("TOTAL", formatRupiah(detail.totalCost), bold = true)
        }
        sections += ReceiptSection("Rincian biaya", cost)

        sections += paymentSection(detail)
        warrantySection(order)?.let { sections += it }
        return sections
    }

    private fun infoSection(detail: ServiceOrderDetail, includeDates: Boolean = false): ReceiptSection {
        val order = detail.order
        val customer = detail.customer
        val rows = mutableListOf<ReceiptRow>()
        rows += ReceiptRow.KeyValue("No. Service", order.serviceNumber, bold = true)
        rows += ReceiptRow.KeyValue("Tanggal masuk", formatDateTime(order.createdAt))
        if (includeDates) {
            order.completedAt?.let { rows += ReceiptRow.KeyValue("Selesai", formatDate(it)) }
            order.pickedUpAt?.let { rows += ReceiptRow.KeyValue("Diambil", formatDate(it)) }
        }
        rows += ReceiptRow.KeyValue("Pelanggan", customer.name)
        if (customer.phone.isNotBlank()) rows += ReceiptRow.KeyValue("No. HP", customer.phone)
        return ReceiptSection(null, rows)
    }

    private fun deviceSection(
        order: ServiceOrderEntity,
        includeComplaint: Boolean,
        includeCondition: Boolean
    ): ReceiptSection {
        val rows = mutableListOf<ReceiptRow>()
        rows += ReceiptRow.KeyValue("Perangkat", "${order.brand} ${order.model}".trim())
        order.imei?.takeIf { it.isNotBlank() }?.let { rows += ReceiptRow.KeyValue("IMEI", it) }

        if (includeCondition) {
            rows += ReceiptRow.KeyValue("Kelengkapan", accessories(order))
            if (order.screenLockType != ScreenLockType.NONE) {
                // Hanya jenisnya; rahasia kunci layar tidak pernah dicetak.
                rows += ReceiptRow.KeyValue("Kunci layar", "Diberikan (${order.screenLockType.label})")
            }
        }
        if (includeComplaint) rows += ReceiptRow.Note("Keluhan", order.complaint.trim())
        if (includeCondition) {
            order.physicalCondition?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { rows += ReceiptRow.Note("Kondisi fisik", it) }
        }
        return ReceiptSection("Perangkat", rows)
    }

    private fun accessories(order: ServiceOrderEntity): String {
        val items = buildList {
            if (order.withCharger) add("Charger")
            if (order.withSimCard) add("Kartu SIM")
            if (order.withMemoryCard) add("Kartu memori")
            if (order.withCase) add("Casing")
            order.accessoriesNote?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
        }
        return if (items.isEmpty()) "Tidak ada" else items.joinToString(", ")
    }

    private fun paymentSection(detail: ServiceOrderDetail): ReceiptSection {
        val rows = mutableListOf<ReceiptRow>()
        detail.payments
            .sortedWith(compareBy({ it.paidAt }, { it.id }))
            .forEach { payment ->
                rows += ReceiptRow.KeyValue(
                    label = "${payment.type.label} - ${payment.method.label}, ${formatDate(payment.paidAt)}",
                    value = formatRupiah(payment.amount)
                )
            }
        val balance = detail.balanceDue
        if (detail.payments.isNotEmpty()) {
            rows += ReceiptRow.Divider
            rows += ReceiptRow.KeyValue("Total dibayar", formatRupiah(detail.totalPaid), bold = true)
        }
        when {
            balance > 0 -> rows += ReceiptRow.KeyValue("Sisa pembayaran", formatRupiah(balance), bold = true)
            balance < 0 -> rows += ReceiptRow.KeyValue("Kelebihan bayar", formatRupiah(-balance), bold = true)
            detail.totalCost > 0 -> rows += ReceiptRow.KeyValue("Status", "LUNAS", bold = true)
            detail.payments.isEmpty() -> rows += ReceiptRow.Paragraph("Belum ada pembayaran.")
            else -> Unit
        }
        return ReceiptSection("Pembayaran", rows)
    }

    private fun warrantySection(order: ServiceOrderEntity): ReceiptSection? {
        if (order.warrantyDays <= 0) return null
        val rows = mutableListOf<ReceiptRow>(ReceiptRow.KeyValue("Garansi", "${order.warrantyDays} hari"))
        rows += order.warrantyEndsAt
            ?.let { ReceiptRow.KeyValue("Berlaku sampai", formatDate(it), bold = true) }
            ?: ReceiptRow.Paragraph("Garansi berlaku sejak perangkat diambil.", small = true)
        return ReceiptSection("Garansi", rows)
    }

    private fun termsSection(terms: String): ReceiptSection? {
        val lines = terms.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null
        return ReceiptSection("Syarat & ketentuan", lines.map { ReceiptRow.Paragraph(it, small = true) })
    }

    private fun contactLines(shop: ShopProfileEntity): List<String> = buildList {
        shop.address.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEach { add(it) }
        shop.phone.trim().takeIf { it.isNotEmpty() }?.let { add("Telp. $it") }
    }
}
