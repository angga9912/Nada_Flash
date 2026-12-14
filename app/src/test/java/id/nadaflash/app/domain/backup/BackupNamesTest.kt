package id.nadaflash.app.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class BackupNamesTest {

    @Test
    fun fileName_memakaiWaktuSetempat() {
        // 2026-12-14 02:20 UTC = 09:20 WIB
        val utc = 1_797_214_800_000L
        assertEquals(
            "NadaFlash_Cadangan_20261214_0920.zip",
            BackupNames.fileName(utc, ZoneId.of("Asia/Jakarta"))
        )
        assertEquals(
            "NadaFlash_Cadangan_20261214_0220.zip",
            BackupNames.fileName(utc, ZoneId.of("UTC"))
        )
    }

    @Test
    fun namaFotoAman() {
        assertTrue(BackupNames.isSafePhotoName("SRV-20261201-001_1733000000000_1.jpg"))
        assertTrue(BackupNames.isSafePhotoName("a.jpg"))
    }

    @Test
    fun namaFotoBerbahaya_ditolak() {
        assertFalse(BackupNames.isSafePhotoName(""))
        assertFalse(BackupNames.isSafePhotoName("../evil.jpg"))
        assertFalse(BackupNames.isSafePhotoName("a/../b.jpg"))
        assertFalse(BackupNames.isSafePhotoName("sub/x.jpg"))
        assertFalse(BackupNames.isSafePhotoName("sub\\x.jpg"))
        assertFalse(BackupNames.isSafePhotoName(".hidden"))
        assertFalse(BackupNames.isSafePhotoName("a..b.jpg"))
        assertFalse(BackupNames.isSafePhotoName("spasi dalam nama.jpg"))
    }

    @Test
    fun photoFileNameOrNull() {
        assertEquals("x.jpg", BackupNames.photoFileNameOrNull("photos/x.jpg"))
        assertNull(BackupNames.photoFileNameOrNull("photos/"))
        assertNull(BackupNames.photoFileNameOrNull("photos/../x.jpg"))
        assertNull(BackupNames.photoFileNameOrNull("photos/sub/x.jpg"))
        assertNull(BackupNames.photoFileNameOrNull("lain/x.jpg"))
        assertNull(BackupNames.photoFileNameOrNull("database/nada_flash.db"))
    }

    @Test
    fun photoEntry_kebalikanPhotoFileNameOrNull() {
        assertEquals("photos/x.jpg", BackupNames.photoEntry("x.jpg"))
        assertEquals("x.jpg", BackupNames.photoFileNameOrNull(BackupNames.photoEntry("x.jpg")))
    }

    @Test
    fun formatSize() {
        assertEquals("0 B", BackupNames.formatSize(0))
        assertEquals("1023 B", BackupNames.formatSize(1023))
        assertEquals("1,0 KB", BackupNames.formatSize(1024))
        assertEquals("1,5 KB", BackupNames.formatSize(1536))
        assertEquals("1,0 MB", BackupNames.formatSize(1024L * 1024))
        assertEquals("12,3 MB", BackupNames.formatSize((12.3 * 1024 * 1024).toLong()))
        assertEquals("2,0 GB", BackupNames.formatSize(2L * 1024 * 1024 * 1024))
    }
}
