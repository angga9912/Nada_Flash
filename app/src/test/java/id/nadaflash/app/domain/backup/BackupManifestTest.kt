package id.nadaflash.app.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManifestTest {

    private val sample = BackupManifest(
        formatVersion = 1,
        appId = "id.nadaflash.app",
        appVersionName = "0.2.0",
        createdAt = 1_796_000_000_000L,
        dbVersion = 1,
        identityHash = "abc123def456",
        customerCount = 567,
        serviceCount = 1234,
        photoCount = 890,
        includesPhotos = true
    )

    @Test
    fun serialize_lalu_parse_samaPersis() {
        assertEquals(sample, BackupManifest.parse(sample.serialize()))
    }

    @Test
    fun identityHashKosong_menjadiNull() {
        val parsed = BackupManifest.parse(sample.copy(identityHash = null).serialize())
        assertNotNull(parsed)
        assertNull(parsed!!.identityHash)
    }

    @Test
    fun parse_mengabaikanBarisKosongKomentarDanKunciAsing() {
        val text = "# cadangan\n\n" + sample.serialize() + "kunciBaru=apaSaja\nbarisTanpaSamaDengan\n"
        assertEquals(sample, BackupManifest.parse(text))
    }

    @Test
    fun parse_kunciWajibHilang_null() {
        val withoutCreatedAt = sample.serialize().lines().filterNot { it.startsWith("createdAt=") }.joinToString("\n")
        assertNull(BackupManifest.parse(withoutCreatedAt))
        assertNull(BackupManifest.parse(""))
        assertNull(BackupManifest.parse("ini bukan manifest"))
    }

    @Test
    fun parse_angkaRusak_null() {
        assertNull(BackupManifest.parse(sample.serialize().replace("dbVersion=1", "dbVersion=satu")))
        assertNull(BackupManifest.parse(sample.serialize().replace("format=1", "format=")))
    }

    @Test
    fun parse_hitunganOpsionalBolehHilang() {
        val minimal = "format=1\napp=id.nadaflash.app\ncreatedAt=5\ndbVersion=1\n"
        val parsed = BackupManifest.parse(minimal)
        assertNotNull(parsed)
        assertEquals(0L, parsed!!.customerCount)
        assertEquals(0L, parsed.serviceCount)
        assertEquals(0, parsed.photoCount)
        assertEquals("", parsed.appVersionName)
        assertTrue(parsed.includesPhotos)
    }

    @Test
    fun tanpaFoto_tersimpanDanTerbaca() {
        val withoutPhotos = sample.copy(includesPhotos = false, photoCount = 0)
        assertEquals(withoutPhotos, BackupManifest.parse(withoutPhotos.serialize()))
    }

    @Test
    fun nilaiBolehMemuatTandaSamaDengan() {
        val withEquals = sample.copy(appVersionName = "0.2.0=beta")
        assertEquals(withEquals, BackupManifest.parse(withEquals.serialize()))
    }
}
