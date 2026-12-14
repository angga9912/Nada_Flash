package id.nadaflash.app.domain.print

import java.io.ByteArrayOutputStream

/**
 * Menyusun byte perintah ESC/POS dari baris cetak. Hanya perintah yang dipahami hampir semua
 * printer thermal: inisialisasi, tebal, tinggi ganda, maju kertas, dan potong kertas.
 */
object EscPosEncoder {

    private const val ESC = 0x1B
    private const val GS = 0x1D
    private const val LF = 0x0A

    /** Jumlah baris kosong di akhir agar nota keluar melewati sobekan printer. */
    const val FEED_LINES = 4

    fun encode(lines: List<ThermalLine>, paper: ThermalPaper): ByteArray {
        val out = ByteArrayOutputStream()

        // ESC @ : kembalikan printer ke keadaan awal.
        out.write(ESC)
        out.write('@'.code)

        var bold = false
        var large = false
        for (line in lines) {
            if (line.bold != bold) {
                bold = line.bold
                // ESC E n : tebal hidup atau mati.
                out.write(ESC)
                out.write('E'.code)
                out.write(if (bold) 1 else 0)
            }
            if (line.large != large) {
                large = line.large
                // GS ! n : n = 1 tinggi dua kali, lebar tetap.
                out.write(GS)
                out.write('!'.code)
                out.write(if (large) 0x01 else 0x00)
            }
            out.write(ThermalText.sanitize(line.text).replace('\n', ' ').toByteArray(Charsets.US_ASCII))
            out.write(LF)
        }

        if (bold) {
            out.write(ESC)
            out.write('E'.code)
            out.write(0)
        }
        if (large) {
            out.write(GS)
            out.write('!'.code)
            out.write(0)
        }

        // ESC d n : cetak lalu maju n baris.
        out.write(ESC)
        out.write('d'.code)
        out.write(FEED_LINES)

        if (paper.cutAfter) {
            // GS V 1 : potong sebagian.
            out.write(GS)
            out.write('V'.code)
            out.write(1)
        }
        return out.toByteArray()
    }
}
