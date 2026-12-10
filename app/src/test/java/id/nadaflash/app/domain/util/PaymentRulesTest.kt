package id.nadaflash.app.domain.util

import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.model.ServiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PaymentRulesTest {

    private val now = 10_000_000L

    private fun message(block: () -> Unit): String? =
        assertThrows(IllegalArgumentException::class.java) { block() }.message

    @Test
    fun signed_pengembalianNegatif_lainnyaPositif() {
        assertEquals(50_000L, PaymentRules.signed(PaymentType.DOWN_PAYMENT, 50_000))
        assertEquals(80_000L, PaymentRules.signed(PaymentType.SETTLEMENT, 80_000))
        assertEquals(-30_000L, PaymentRules.signed(PaymentType.REFUND, 30_000))
    }

    @Test
    fun validate_nominalHarusPositifDanWajar() {
        assertEquals("Nominal harus lebih dari 0.", message { PaymentRules.validate(0, now, now) })
        assertEquals("Nominal harus lebih dari 0.", message { PaymentRules.validate(-5, now, now) })
        assertEquals(
            "Nominal terlalu besar.",
            message { PaymentRules.validate(PaymentRules.MAX_AMOUNT + 1, now, now) }
        )
        PaymentRules.validate(1, now, now)
        PaymentRules.validate(PaymentRules.MAX_AMOUNT, now, now)
    }

    @Test
    fun validate_tanggalMasaDepanDitolak_tetapiSelisihJamKecilDimaafkan() {
        PaymentRules.validate(1_000, now - 86_400_000L, now)
        PaymentRules.validate(1_000, now + PaymentRules.FUTURE_TOLERANCE_MILLIS, now)
        assertEquals(
            "Tanggal pembayaran tidak boleh di masa depan.",
            message { PaymentRules.validate(1_000, now + PaymentRules.FUTURE_TOLERANCE_MILLIS + 1, now) }
        )
    }

    @Test
    fun defaultType_selesaiDanDiambilPelunasan_lainnyaDp() {
        assertEquals(PaymentType.SETTLEMENT, PaymentRules.defaultType(ServiceStatus.DONE))
        assertEquals(PaymentType.SETTLEMENT, PaymentRules.defaultType(ServiceStatus.PICKED_UP))
        assertEquals(PaymentType.DOWN_PAYMENT, PaymentRules.defaultType(ServiceStatus.RECEIVED))
        assertEquals(PaymentType.DOWN_PAYMENT, PaymentRules.defaultType(ServiceStatus.IN_PROGRESS))
        assertEquals(PaymentType.DOWN_PAYMENT, PaymentRules.defaultType(ServiceStatus.CANCELLED))
    }

    @Test
    fun suggestedAmount_pelunasanSisaTagihan_tidakPernahNegatif() {
        assertEquals(120_000L, PaymentRules.suggestedAmount(PaymentType.SETTLEMENT, 120_000))
        assertEquals(0L, PaymentRules.suggestedAmount(PaymentType.SETTLEMENT, -20_000))
        assertEquals(0L, PaymentRules.suggestedAmount(PaymentType.DOWN_PAYMENT, 120_000))
        assertEquals(0L, PaymentRules.suggestedAmount(PaymentType.REFUND, 120_000))
    }

    @Test
    fun maxRefund_sebesarUangDiterima_tidakNegatif() {
        assertEquals(75_000L, PaymentRules.maxRefund(75_000))
        assertEquals(0L, PaymentRules.maxRefund(-1))
    }

    @Test
    fun settlementExcess_hanyaKelebihanDiAtasSisa() {
        assertEquals(0L, PaymentRules.settlementExcess(100_000, 100_000))
        assertEquals(0L, PaymentRules.settlementExcess(50_000, 100_000))
        assertEquals(30_000L, PaymentRules.settlementExcess(130_000, 100_000))
        // Sisa negatif (sudah kelebihan bayar) dihitung sebagai 0: seluruh nominal berlebih.
        assertEquals(40_000L, PaymentRules.settlementExcess(40_000, -10_000))
    }
}
