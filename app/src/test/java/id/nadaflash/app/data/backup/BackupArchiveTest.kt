package id.nadaflash.app.data.backup

import id.nadaflash.app.domain.backup.BackupCompatibility
import id.nadaflash.app.domain.backup.BackupFormatException
import id.nadaflash.app.domain.backup.BackupManifest
import id.nadaflash.app.domain.backup.BackupNames
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupArchiveTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val manifest = BackupManifest(
        formatVersion = 1,
        appId = "id.nadaflash.app",
        appVersionName = "0.2.0",
        createdAt = 1_796_000_000_000L,
        dbVersion = 1,
        identityHash = "hash",
        customerCount = 2,
        serviceCount = 3,
        photoCount = 2,
        includesPhotos = true
    )

    private val dbBytes = ByteArray(5000) { (it % 251).toByte() }
    private val photoA = ByteArray(3000) { (it % 13).toByte() }
    private val photoB = ByteArray(10) { 7 }

    private fun sourceDb(): File = tmp.newFile("sumber.db").also { it.writeBytes(dbBytes) }

    private fun sourcePhotos(): List<File> {
        val dir = tmp.newFolder("sumber_foto")
        return listOf(
            File(dir, "SRV-1_1_1.jpg").also { it.writeBytes(photoA) },
            File(dir, "SRV-2_2_2.jpg").also { it.writeBytes(photoB) }
        )
    }

    private fun zipOf(vararg entries: Pair<String, ByteArray>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            for ((name, data) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(data)
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    private fun extractTo(bytes: ByteArray, name: String = "hasil"): BackupArchive.Extracted =
        BackupArchive.extract(ByteArrayInputStream(bytes), File(tmp.root, name))

    private fun expectFormatError(block: () -> Unit): String {
        try {
            block()
        } catch (e: BackupFormatException) {
            return e.message.orEmpty()
        }
        fail("BackupFormatException seharusnya dilempar")
        return ""
    }

    @Test
    fun tulisLaluEkstrak_isiSamaPersis() {
        val out = ByteArrayOutputStream()
        val written = BackupArchive.write(out, manifest, sourceDb(), sourcePhotos())
        val bytes = out.toByteArray()

        assertEquals(2, written.photoCount)
        assertEquals(bytes.size.toLong(), written.totalBytes)

        val extracted = extractTo(bytes)
        assertEquals(manifest, extracted.manifest)
        assertEquals(2, extracted.photoCount)
        assertArrayEquals(dbBytes, extracted.database.readBytes())
        val photosDir = extracted.photosDir
        assertNotNull(photosDir)
        assertArrayEquals(photoA, File(photosDir, "SRV-1_1_1.jpg").readBytes())
        assertArrayEquals(photoB, File(photosDir, "SRV-2_2_2.jpg").readBytes())
    }

    @Test
    fun progress_naikSampaiTotal() {
        val calls = mutableListOf<Pair<Int, Int>>()
        BackupArchive.write(ByteArrayOutputStream(), manifest, sourceDb(), sourcePhotos()) { done, total ->
            calls.add(done to total)
        }
        assertEquals(listOf(1 to 4, 2 to 4, 3 to 4, 4 to 4), calls)
    }

    @Test
    fun fotoYangHilangDilewati() {
        val photos = sourcePhotos() + File(tmp.root, "tidak-ada.jpg")
        val out = ByteArrayOutputStream()
        val written = BackupArchive.write(out, manifest, sourceDb(), photos)
        assertEquals(2, written.photoCount)
        assertEquals(2, extractTo(out.toByteArray()).photoCount)
    }

    @Test
    fun cadanganTanpaFoto_tidakMengembalikanFolderFoto() {
        val bytes = zipOf(
            BackupNames.MANIFEST_ENTRY to manifest.copy(includesPhotos = false, photoCount = 0)
                .serialize().toByteArray(),
            BackupNames.DATABASE_ENTRY to dbBytes,
            "photos/terselip.jpg" to photoB
        )
        val extracted = extractTo(bytes)
        assertNull(extracted.photosDir)
        assertEquals(0, extracted.photoCount)
        assertFalse(File(tmp.root, "hasil/photos").exists())
    }

    @Test
    fun cadanganDenganFotoNol_tetapMenghasilkanFolderFotoKosong() {
        val bytes = zipOf(
            BackupNames.MANIFEST_ENTRY to manifest.copy(photoCount = 0).serialize().toByteArray(),
            BackupNames.DATABASE_ENTRY to dbBytes
        )
        val extracted = extractTo(bytes)
        assertNotNull(extracted.photosDir)
        assertTrue(extracted.photosDir!!.isDirectory)
        assertEquals(0, extracted.photoCount)
    }

    @Test
    fun entriBerbahayaDiabaikan() {
        val bytes = zipOf(
            BackupNames.MANIFEST_ENTRY to manifest.serialize().toByteArray(),
            BackupNames.DATABASE_ENTRY to dbBytes,
            "photos/../evil.jpg" to photoB,
            "../evil.txt" to photoB,
            "photos/sub/x.jpg" to photoB,
            "/absolut.txt" to photoB,
            "lain.txt" to photoB,
            "photos/aman.jpg" to photoA
        )
        val extracted = extractTo(bytes, "dalam/hasil")
        assertEquals(1, extracted.photoCount)
        assertEquals(listOf("aman.jpg"), extracted.photosDir!!.list()!!.toList())
        assertFalse(File(tmp.root, "dalam/evil.jpg").exists())
        assertFalse(File(tmp.root, "dalam/evil.txt").exists())
        assertFalse(File(tmp.root, "evil.txt").exists())
        assertFalse(File(tmp.root, "absolut.txt").exists())
        assertFalse(File(tmp.root, "dalam/hasil/lain.txt").exists())
    }

    @Test
    fun tanpaManifest_ditolak() {
        val bytes = zipOf(BackupNames.DATABASE_ENTRY to dbBytes)
        expectFormatError { extractTo(bytes) }
    }

    @Test
    fun tanpaDatabase_ditolak() {
        val bytes = zipOf(BackupNames.MANIFEST_ENTRY to manifest.serialize().toByteArray())
        expectFormatError { extractTo(bytes) }
    }

    @Test
    fun manifestRusak_ditolak() {
        val bytes = zipOf(
            BackupNames.MANIFEST_ENTRY to "bukan manifest".toByteArray(),
            BackupNames.DATABASE_ENTRY to dbBytes
        )
        assertEquals(BackupCompatibility.MESSAGE_NOT_BACKUP, expectFormatError { extractTo(bytes) })
    }

    @Test
    fun manifestRaksasa_ditolak() {
        val bytes = zipOf(
            BackupNames.MANIFEST_ENTRY to ByteArray(200_000) { 'a'.code.toByte() },
            BackupNames.DATABASE_ENTRY to dbBytes
        )
        assertEquals(BackupCompatibility.MESSAGE_NOT_BACKUP, expectFormatError { extractTo(bytes) })
    }

    @Test
    fun bukanZip_ditolak() {
        expectFormatError { extractTo("ini bukan zip sama sekali".toByteArray()) }
        expectFormatError { extractTo(ByteArray(0), "kosong") }
    }

    @Test
    fun terlaluBanyakFoto_ditolakSebelumMenulis() {
        val many = List(BackupArchive.MAX_ENTRIES) { File(tmp.root, "x$it.jpg") }
        val out = ByteArrayOutputStream()
        expectFormatError { BackupArchive.write(out, manifest, sourceDb(), many) }
        assertEquals(0, out.size())
    }
}
