package id.nadaflash.app.domain.print

import java.text.Normalizer

/**
 * Alat teks untuk printer thermal. Printer murah hanya paham ASCII, jadi semua teks dibersihkan
 * dulu: huruf beraksen dibuang aksennya, tanda baca khusus diganti padanannya, dan sisanya
 * menjadi tanda tanya. Fungsi murni agar bisa diuji tanpa Android.
 */
object ThermalText {

    /**
     * Mengubah teks menjadi ASCII yang bisa dicetak. Pindah baris dipertahankan, karakter kontrol
     * dan karakter tak terlihat dibuang, tab menjadi spasi.
     */
    fun sanitize(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFKD)
        val out = StringBuilder(normalized.length)
        var index = 0
        while (index < normalized.length) {
            val cp = normalized.codePointAt(index)
            index += Character.charCount(cp)
            when {
                cp in 0x20..0x7E -> out.append(cp.toChar())
                cp == '\n'.code -> out.append('\n')
                cp == '\t'.code -> out.append(' ')
                isInvisible(cp) -> Unit
                else -> out.append(replacement(cp))
            }
        }
        return out.toString()
    }

    private fun isInvisible(cp: Int): Boolean {
        val type = Character.getType(cp)
        return cp < 0x20 ||
            cp == 0x7F ||
            type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.FORMAT.toInt() ||
            type == Character.CONTROL.toInt()
    }

    private fun replacement(cp: Int): String = when (cp) {
        in 0x2010..0x2015, 0x2212 -> "-"
        0x2018, 0x2019, 0x201A -> "'"
        0x201C, 0x201D, 0x201E -> "\""
        0x2022, 0x25CF, 0x25AA -> "*"
        0x00B7 -> "."
        0x00D7 -> "x"
        0x00F7 -> "/"
        else -> "?"
    }

    /** Memecah [text] menjadi baris selebar paling banyak [width]; kata yang terlalu panjang dipotong. */
    fun wrap(text: String, width: Int): List<String> {
        require(width > 0) { "width harus positif" }
        val result = mutableListOf<String>()
        for (paragraph in text.split('\n')) {
            val words = paragraph.split(' ').filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                result.add("")
                continue
            }
            var current = ""
            for (word in words) {
                var rest = word
                while (rest.length > width) {
                    if (current.isNotEmpty()) {
                        result.add(current)
                        current = ""
                    }
                    result.add(rest.take(width))
                    rest = rest.drop(width)
                }
                current = when {
                    current.isEmpty() -> rest
                    current.length + 1 + rest.length <= width -> "$current $rest"
                    else -> {
                        result.add(current)
                        rest
                    }
                }
            }
            if (current.isNotEmpty()) result.add(current)
        }
        return result
    }

    /** Teks diletakkan di tengah dengan spasi di kiri; teks yang selebar kolom dibiarkan. */
    fun center(text: String, width: Int): String {
        if (text.length >= width) return text
        return " ".repeat((width - text.length) / 2) + text
    }

    fun rule(width: Int, char: Char = '-'): String = char.toString().repeat(width)

    /**
     * Label di kiri dan nilai rata kanan. Bila tidak muat dalam satu baris, label dipecah dan
     * nilai ditaruh rata kanan di baris terakhir, atau di baris sendiri bila masih tidak cukup.
     */
    fun keyValue(label: String, value: String, width: Int): List<String> {
        val cleanLabel = label.trim()
        val cleanValue = value.trim()
        if (cleanValue.isEmpty()) return wrap(cleanLabel, width)
        if (cleanLabel.isEmpty()) return wrap(cleanValue, width).map { it.padStart(width) }

        if (cleanLabel.length + 1 + cleanValue.length <= width) {
            return listOf(cleanLabel + " ".repeat(width - cleanLabel.length - cleanValue.length) + cleanValue)
        }

        val labelLines = wrap(cleanLabel, width).toMutableList()
        val valueLines = wrap(cleanValue, width)
        val last = labelLines.last()
        if (valueLines.size == 1 && last.length + 1 + cleanValue.length <= width) {
            labelLines[labelLines.size - 1] =
                last + " ".repeat(width - last.length - cleanValue.length) + cleanValue
        } else {
            valueLines.forEach { labelLines.add(it.padStart(width)) }
        }
        return labelLines
    }
}
