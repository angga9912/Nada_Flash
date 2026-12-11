package id.nadaflash.app.domain.util

import id.nadaflash.app.domain.model.ShopProfileInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ShopProfileRulesTest {

    private fun message(input: ShopProfileInput): String? =
        assertThrows(IllegalArgumentException::class.java) { ShopProfileRules.clean(input) }.message

    @Test
    fun nameError_kosongDanTerlaluPanjang() {
        assertEquals(ShopProfileRules.NAME_REQUIRED_MESSAGE, ShopProfileRules.nameError(""))
        assertEquals(ShopProfileRules.NAME_REQUIRED_MESSAGE, ShopProfileRules.nameError("   "))
        assertNull(ShopProfileRules.nameError("Nada Flash.id"))
        assertNull(ShopProfileRules.nameError("a".repeat(ShopProfileRules.MAX_NAME)))
        assertEquals(
            "Nama toko maksimal ${ShopProfileRules.MAX_NAME} karakter.",
            ShopProfileRules.nameError("a".repeat(ShopProfileRules.MAX_NAME + 1))
        )
    }

    @Test
    fun clean_merapikanSpasiDanBarisKosongDiUjung() {
        val result = ShopProfileRules.clean(
            ShopProfileInput(
                name = "  Nada Flash.id  ",
                address = "  Jl. Mawar 1  \n  Kota X  \n\n",
                phone = " 0812-3456 ",
                receiptFooter = "  Terima kasih  ",
                termsAndConditions = "\n 1. Satu \n 2. Dua \n",
                defaultWarrantyDays = 14
            )
        )

        assertEquals("Nada Flash.id", result.name)
        assertEquals("Jl. Mawar 1\nKota X", result.address)
        assertEquals("0812-3456", result.phone)
        assertEquals("Terima kasih", result.receiptFooter)
        assertEquals("1. Satu\n2. Dua", result.termsAndConditions)
        assertEquals(14, result.defaultWarrantyDays)
    }

    @Test
    fun clean_namaKosong_ditolak() {
        assertEquals(ShopProfileRules.NAME_REQUIRED_MESSAGE, message(ShopProfileInput(name = " ")))
    }

    @Test
    fun clean_batasPanjang_ditolak() {
        assertEquals(
            "Alamat maksimal ${ShopProfileRules.MAX_ADDRESS} karakter.",
            message(ShopProfileInput(name = "T", address = "a".repeat(ShopProfileRules.MAX_ADDRESS + 1)))
        )
        assertEquals(
            "Nomor telepon maksimal ${ShopProfileRules.MAX_PHONE} karakter.",
            message(ShopProfileInput(name = "T", phone = "1".repeat(ShopProfileRules.MAX_PHONE + 1)))
        )
        assertEquals(
            "Catatan kaki nota maksimal ${ShopProfileRules.MAX_FOOTER} karakter.",
            message(ShopProfileInput(name = "T", receiptFooter = "a".repeat(ShopProfileRules.MAX_FOOTER + 1)))
        )
        assertEquals(
            "Syarat & ketentuan maksimal ${ShopProfileRules.MAX_TERMS} karakter.",
            message(ShopProfileInput(name = "T", termsAndConditions = "a".repeat(ShopProfileRules.MAX_TERMS + 1)))
        )
    }

    @Test
    fun clean_garansiBawaanDiLuarRentang_ditolak() {
        val expected = "Garansi bawaan harus 0 sampai ${ShopProfileRules.MAX_WARRANTY_DAYS} hari."
        assertEquals(expected, message(ShopProfileInput(name = "T", defaultWarrantyDays = -1)))
        assertEquals(
            expected,
            message(ShopProfileInput(name = "T", defaultWarrantyDays = ShopProfileRules.MAX_WARRANTY_DAYS + 1))
        )
        ShopProfileRules.clean(ShopProfileInput(name = "T", defaultWarrantyDays = 0))
        ShopProfileRules.clean(
            ShopProfileInput(name = "T", defaultWarrantyDays = ShopProfileRules.MAX_WARRANTY_DAYS)
        )
    }
}
