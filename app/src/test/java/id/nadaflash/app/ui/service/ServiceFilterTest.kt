package id.nadaflash.app.ui.service

import id.nadaflash.app.domain.model.ServiceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLClassLoader

class ServiceFilterTest {

    @Test
    fun options_isiLengkapDanUrut() {
        val labels = ServiceFilter.options.map { it.label }

        assertEquals(listOf("Aktif", "Semua") + ServiceStatus.entries.map { it.label }, labels)
    }

    @Test
    fun options_labelTidakKembar() {
        val labels = ServiceFilter.options.map { it.label }

        assertEquals(labels.size, labels.toSet().size)
    }

    /**
     * Kerusakan yang dilaporkan: ServiceListViewModel memakai ServiceFilter.Active lebih dulu,
     * lalu layar membaca options. Pemuat kelas terpisah dipakai supaya urutan itu selalu
     * terjadi dari awal, tidak tergantung tes lain yang sudah memuat ServiceFilter.
     */
    @Test
    fun options_tidakBerisiNull_walauSubkelasDipakaiLebihDulu() {
        val classesDir = ServiceFilter::class.java.protectionDomain.codeSource.location
        val stdlib = Unit::class.java.protectionDomain.codeSource.location

        URLClassLoader(arrayOf(classesDir, stdlib), null).use { loader ->
            Class.forName("id.nadaflash.app.ui.service.ServiceFilter\$Active", true, loader)
            val filterClass = Class.forName("id.nadaflash.app.ui.service.ServiceFilter", true, loader)
            val companion = filterClass.getField("Companion").get(null)
            val options = companion.javaClass.getMethod("getOptions").invoke(companion) as List<*>

            assertEquals(ServiceFilter.options.size, options.size)
            assertTrue("options berisi null: $options", options.none { it == null })
        }
    }
}
