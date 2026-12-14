package id.nadaflash.app.data.backup

import id.nadaflash.app.domain.backup.BackupNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PendingRestoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private lateinit var filesDir: File
    private lateinit var dbDir: File
    private lateinit var dbFile: File
    private lateinit var restore: PendingRestore

    @Before
    fun setUp() {
        filesDir = tmp.newFolder("files")
        dbDir = tmp.newFolder("databases")
        dbFile = File(dbDir, "nada_flash.db")
        restore = PendingRestore(filesDir, dbFile)
    }

    private fun photo(name: String) = File(filesDir, "photos/$name")

    private fun writeLiveData() {
        dbFile.writeText("LAMA")
        File(dbDir, "nada_flash.db-wal").writeText("wal")
        File(dbDir, "nada_flash.db-shm").writeText("shm")
        photo("lama.jpg").also { it.parentFile!!.mkdirs() }.writeText("foto-lama")
    }

    private fun stage(withPhotos: Boolean = true, ready: Boolean = true) {
        val staging = restore.stagingDir
        staging.mkdirs()
        File(staging, BackupNames.STAGED_DATABASE).writeText("BARU")
        if (withPhotos) {
            File(staging, "photos").mkdirs()
            File(staging, "photos/baru.jpg").writeText("foto-baru")
        }
        if (ready) restore.markReady()
    }

    private fun assertNoLeftovers() {
        assertFalse(restore.stagingDir.exists())
        assertFalse(File(filesDir, PendingRestore.UNDO).exists())
    }

    @Test
    fun tidakAdaStaging_tidakAdaYangTerjadi() {
        writeLiveData()
        assertEquals(PendingRestore.Outcome.NOTHING, restore.applyIfReady())
        assertEquals("LAMA", dbFile.readText())
    }

    @Test
    fun siap_menukarDatabaseDanFoto() {
        writeLiveData()
        stage()

        assertEquals(PendingRestore.Outcome.APPLIED, restore.applyIfReady())

        assertEquals("BARU", dbFile.readText())
        assertFalse(File(dbDir, "nada_flash.db-wal").exists())
        assertFalse(File(dbDir, "nada_flash.db-shm").exists())
        assertEquals("foto-baru", photo("baru.jpg").readText())
        assertFalse(photo("lama.jpg").exists())
        assertNoLeftovers()
    }

    @Test
    fun tanpaFolderFoto_fotoYangAdaDibiarkan() {
        writeLiveData()
        stage(withPhotos = false)

        assertEquals(PendingRestore.Outcome.APPLIED, restore.applyIfReady())

        assertEquals("BARU", dbFile.readText())
        assertEquals("foto-lama", photo("lama.jpg").readText())
        assertNoLeftovers()
    }

    @Test
    fun perangkatBaruTanpaDataLama_tetapBisaDipulihkan() {
        stage()

        assertEquals(PendingRestore.Outcome.APPLIED, restore.applyIfReady())

        assertEquals("BARU", dbFile.readText())
        assertEquals("foto-baru", photo("baru.jpg").readText())
        assertNoLeftovers()
    }

    @Test
    fun belumDisetujui_stagingDibuangDanDataLamaUtuh() {
        writeLiveData()
        stage(ready = false)

        assertEquals(PendingRestore.Outcome.NOTHING, restore.applyIfReady())

        assertEquals("LAMA", dbFile.readText())
        assertEquals("foto-lama", photo("lama.jpg").readText())
        assertFalse(restore.stagingDir.exists())
    }

    @Test
    fun stagingTanpaDatabase_gagalDanDataLamaUtuh() {
        writeLiveData()
        restore.stagingDir.mkdirs()
        restore.markReady()

        assertEquals(PendingRestore.Outcome.FAILED, restore.applyIfReady())

        assertEquals("LAMA", dbFile.readText())
        assertEquals("foto-lama", photo("lama.jpg").readText())
        assertNoLeftovers()
    }

    @Test
    fun discardUnconfirmed_membuangYangBelumDisetujui() {
        stage(ready = false)
        restore.discardUnconfirmed()
        assertFalse(restore.stagingDir.exists())
    }

    @Test
    fun discardUnconfirmed_membiarkanYangSudahDisetujui() {
        stage(ready = true)
        restore.discardUnconfirmed()
        assertTrue(restore.isReady())
        assertTrue(File(restore.stagingDir, BackupNames.STAGED_DATABASE).exists())
    }

    @Test
    fun discard_membuangSemuanya() {
        stage(ready = true)
        restore.discard()
        assertFalse(restore.stagingDir.exists())
    }

    @Test
    fun penerapanTerputus_dataLamaDikembalikan() {
        // Keadaan setelah HP mati di tengah penukaran: data lama ada di folder undo, database belum ada.
        val undo = File(filesDir, PendingRestore.UNDO)
        File(undo, "db").mkdirs()
        File(undo, "db/nada_flash.db").writeText("LAMA")
        File(undo, "photos").mkdirs()
        File(undo, "photos/lama.jpg").writeText("foto-lama")

        assertEquals(PendingRestore.Outcome.NOTHING, restore.applyIfReady())

        assertEquals("LAMA", dbFile.readText())
        assertEquals("foto-lama", photo("lama.jpg").readText())
        assertFalse(undo.exists())
    }

    @Test
    fun sisaUndo_dibersihkanBilaDatabaseSudahAda() {
        writeLiveData()
        val undo = File(filesDir, PendingRestore.UNDO)
        File(undo, "db").mkdirs()
        File(undo, "db/nada_flash.db").writeText("SISA")

        assertEquals(PendingRestore.Outcome.NOTHING, restore.applyIfReady())

        assertEquals("LAMA", dbFile.readText())
        assertFalse(undo.exists())
    }
}
