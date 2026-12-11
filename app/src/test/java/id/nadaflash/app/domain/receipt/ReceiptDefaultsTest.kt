package id.nadaflash.app.domain.receipt

import id.nadaflash.app.domain.model.ServiceStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptDefaultsTest {

    @Test
    fun kindFor_selesaiDanDiambilNota_lainnyaTandaTerima() {
        assertEquals(ReceiptKind.INVOICE, ReceiptDefaults.kindFor(ServiceStatus.DONE))
        assertEquals(ReceiptKind.INVOICE, ReceiptDefaults.kindFor(ServiceStatus.PICKED_UP))
        ServiceStatus.entries
            .filter { it != ServiceStatus.DONE && it != ServiceStatus.PICKED_UP }
            .forEach { assertEquals(it.name, ReceiptKind.INTAKE, ReceiptDefaults.kindFor(it)) }
    }
}
