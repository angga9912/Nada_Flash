package id.nadaflash.app.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupCompatibilityTest {

    private val app = "id.nadaflash.app"

    private val manifest = BackupManifest(
        formatVersion = 1,
        appId = app,
        appVersionName = "0.2.0",
        createdAt = 1L,
        dbVersion = 1,
        identityHash = "hashA",
        customerCount = 0,
        serviceCount = 0,
        photoCount = 0,
        includesPhotos = true
    )

    private fun reason(
        manifest: BackupManifest = this.manifest,
        backupVersion: Int = 1,
        backupHash: String? = "hashA",
        currentVersion: Int? = 1,
        currentHash: String? = "hashA"
    ) = BackupCompatibility.rejectionReason(manifest, app, backupVersion, backupHash, currentVersion, currentHash)

    @Test
    fun samaPersis_boleh() {
        assertNull(reason())
    }

    @Test
    fun aplikasiLain_ditolak() {
        assertEquals(BackupCompatibility.MESSAGE_NOT_BACKUP, reason(manifest = manifest.copy(appId = "com.lain")))
    }

    @Test
    fun formatLebihBaru_ditolak() {
        assertEquals(BackupCompatibility.MESSAGE_TOO_NEW, reason(manifest = manifest.copy(formatVersion = 2)))
    }

    @Test
    fun skemaLebihBaru_ditolak() {
        assertEquals(BackupCompatibility.MESSAGE_TOO_NEW, reason(backupVersion = 3, currentVersion = 2))
    }

    @Test
    fun skemaLebihLama_boleh_karenaRoomMemigrasikan() {
        assertNull(reason(backupVersion = 1, currentVersion = 2, backupHash = "hashLama", currentHash = "hashBaru"))
    }

    @Test
    fun versiSamaTapiHashBeda_ditolak() {
        assertEquals(BackupCompatibility.MESSAGE_MISMATCH, reason(backupHash = "hashA", currentHash = "hashB"))
    }

    @Test
    fun hashTidakDiketahui_tidakDipermasalahkan() {
        assertNull(reason(backupHash = null))
        assertNull(reason(currentHash = null))
    }

    @Test
    fun databaseSekarangBelumAda_boleh() {
        assertNull(reason(currentVersion = null, currentHash = null))
    }
}
