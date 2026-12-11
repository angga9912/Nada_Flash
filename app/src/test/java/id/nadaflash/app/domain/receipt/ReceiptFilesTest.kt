package id.nadaflash.app.domain.receipt

import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptFilesTest {

    @Test
    fun fileName_memakaiAwalanJenisDanEkstensi() {
        assertEquals(
            "Nota_SRV-20261210-001.pdf",
            ReceiptFiles.fileName(ReceiptKind.INVOICE, "SRV-20261210-001", ReceiptFormat.PDF)
        )
        assertEquals(
            "Tanda-Terima_SRV-20261210-001.png",
            ReceiptFiles.fileName(ReceiptKind.INTAKE, "SRV-20261210-001", ReceiptFormat.IMAGE)
        )
    }

    @Test
    fun fileName_karakterBerbahayDiganti() {
        assertEquals(
            "Nota_SRV-1-a-b.pdf",
            ReceiptFiles.fileName(ReceiptKind.INVOICE, " SRV/1 a\\b ", ReceiptFormat.PDF)
        )
    }

    @Test
    fun fileName_nomorKosong_memakaiNamaUmum() {
        assertEquals("Nota_service.pdf", ReceiptFiles.fileName(ReceiptKind.INVOICE, "  ", ReceiptFormat.PDF))
        assertEquals("Nota_service.pdf", ReceiptFiles.fileName(ReceiptKind.INVOICE, "///", ReceiptFormat.PDF))
    }

    @Test
    fun formatDanJenis_mimeDanJudul() {
        assertEquals("application/pdf", ReceiptFormat.PDF.mimeType)
        assertEquals("image/png", ReceiptFormat.IMAGE.mimeType)
        assertEquals("TANDA TERIMA SERVICE", ReceiptKind.INTAKE.title)
        assertEquals("NOTA SERVICE", ReceiptKind.INVOICE.title)
    }
}
