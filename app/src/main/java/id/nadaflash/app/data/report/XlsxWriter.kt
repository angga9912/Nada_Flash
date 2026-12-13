package id.nadaflash.app.data.report

import java.io.OutputStream
import java.math.BigDecimal
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Gaya sel yang tersedia; angkanya adalah indeks di cellXfs pada [XlsxWriter.STYLES]. */
internal enum class XlsxStyle(val index: Int) {
    DEFAULT(0),
    BOLD(1),
    MONEY(2),
    MONEY_BOLD(3),
    PERCENT(4),
    DATE_TIME(5),
    DATE(6),
    HEADER(7),
    TITLE(8)
}

internal sealed interface XlsxCell {
    /** Teks (disimpan sebagai inline string; tidak butuh tabel string bersama). */
    data class Str(val value: String, val style: XlsxStyle = XlsxStyle.DEFAULT) : XlsxCell

    /** Angka; [text] sudah berupa bilangan biasa tanpa notasi ilmiah. */
    data class Num(val text: String, val style: XlsxStyle = XlsxStyle.DEFAULT) : XlsxCell

    /** Sel kosong: tidak ditulis sama sekali. */
    data object Blank : XlsxCell

    companion object {
        fun integer(value: Long, style: XlsxStyle = XlsxStyle.DEFAULT): XlsxCell = Num(value.toString(), style)

        fun decimal(value: Double, style: XlsxStyle = XlsxStyle.DEFAULT): XlsxCell =
            if (value.isFinite()) Num(BigDecimal(value.toString()).toPlainString(), style) else Blank
    }
}

internal data class XlsxSheet(
    val name: String,
    val rows: List<List<XlsxCell>>,
    /** Lebar kolom dalam satuan karakter Excel; kolom di luar daftar memakai lebar bawaan. */
    val columnWidths: List<Int> = emptyList(),
    /** Bekukan baris pertama (judul kolom) agar tetap terlihat saat menggulir. */
    val freezeHeader: Boolean = false
)

/**
 * Penulis berkas .xlsx minimal tanpa library: hanya paket ZIP berisi beberapa berkas XML
 * (SpreadsheetML). Cukup untuk tabel angka dan teks dengan format uang/tanggal/persen, dan
 * terbuka di Excel, Google Sheets, serta LibreOffice. Tidak ada rumus; semua angka sudah dihitung.
 */
internal object XlsxWriter {

    fun write(sheets: List<XlsxSheet>, out: OutputStream) {
        require(sheets.isNotEmpty()) { "Minimal satu lembar." }
        val names = uniqueSheetNames(sheets.map { it.name })
        val zip = ZipOutputStream(out)

        fun entry(path: String, content: String) {
            zip.putNextEntry(ZipEntry(path))
            zip.write(content.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        entry("[Content_Types].xml", contentTypes(sheets.size))
        entry("_rels/.rels", ROOT_RELS)
        entry("xl/workbook.xml", workbook(names))
        entry("xl/_rels/workbook.xml.rels", workbookRels(sheets.size))
        entry("xl/styles.xml", STYLES)
        sheets.forEachIndexed { index, sheet ->
            entry("xl/worksheets/sheet${index + 1}.xml", sheetXml(sheet, selected = index == 0))
        }
        zip.finish()
        zip.flush()
    }

    // ------------------------------------------------------------------ XML dinamis

    private fun contentTypes(sheetCount: Int): String {
        val sb = StringBuilder(CONTENT_TYPES_HEAD)
        for (i in 1..sheetCount) {
            sb.append("<Override PartName=\"/xl/worksheets/sheet$i.xml\" ContentType=\"$CT_WORKSHEET\"/>")
        }
        sb.append("</Types>")
        return sb.toString()
    }

    private fun workbook(names: List<String>): String {
        val sb = StringBuilder(XML_DECL)
        sb.append("<workbook xmlns=\"$NS_MAIN\" xmlns:r=\"$NS_REL\"><sheets>")
        names.forEachIndexed { index, name ->
            sb.append("<sheet name=\"${xmlEscape(name)}\" sheetId=\"${index + 1}\" r:id=\"rId${index + 1}\"/>")
        }
        sb.append("</sheets></workbook>")
        return sb.toString()
    }

    private fun workbookRels(sheetCount: Int): String {
        val sb = StringBuilder(XML_DECL)
        sb.append("<Relationships xmlns=\"$NS_PKG_REL\">")
        for (i in 1..sheetCount) {
            sb.append("<Relationship Id=\"rId$i\" Type=\"$REL_WORKSHEET\" Target=\"worksheets/sheet$i.xml\"/>")
        }
        sb.append("<Relationship Id=\"rId${sheetCount + 1}\" Type=\"$REL_STYLES\" Target=\"styles.xml\"/>")
        sb.append("</Relationships>")
        return sb.toString()
    }

    private fun sheetXml(sheet: XlsxSheet, selected: Boolean): String {
        val sb = StringBuilder(4096)
        sb.append(XML_DECL)
        sb.append("<worksheet xmlns=\"$NS_MAIN\">")

        sb.append("<sheetViews><sheetView workbookViewId=\"0\"")
        if (selected) sb.append(" tabSelected=\"1\"")
        if (sheet.freezeHeader) {
            sb.append("><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>")
            sb.append("<selection pane=\"bottomLeft\"/></sheetView>")
        } else {
            sb.append("/>")
        }
        sb.append("</sheetViews>")
        sb.append("<sheetFormatPr defaultRowHeight=\"15\"/>")

        if (sheet.columnWidths.isNotEmpty()) {
            sb.append("<cols>")
            sheet.columnWidths.forEachIndexed { index, width ->
                sb.append("<col min=\"${index + 1}\" max=\"${index + 1}\" width=\"$width\" customWidth=\"1\"/>")
            }
            sb.append("</cols>")
        }

        sb.append("<sheetData>")
        sheet.rows.forEachIndexed { rowIndex, cells ->
            if (cells.all { it is XlsxCell.Blank }) return@forEachIndexed
            val rowNumber = rowIndex + 1
            sb.append("<row r=\"$rowNumber\">")
            cells.forEachIndexed { columnIndex, cell ->
                val ref = "${columnName(columnIndex)}$rowNumber"
                when (cell) {
                    is XlsxCell.Str -> {
                        sb.append("<c r=\"$ref\"")
                        if (cell.style != XlsxStyle.DEFAULT) sb.append(" s=\"${cell.style.index}\"")
                        sb.append(" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        sb.append(xmlEscape(cell.value.take(MAX_CELL_CHARS)))
                        sb.append("</t></is></c>")
                    }
                    is XlsxCell.Num -> {
                        sb.append("<c r=\"$ref\"")
                        if (cell.style != XlsxStyle.DEFAULT) sb.append(" s=\"${cell.style.index}\"")
                        sb.append("><v>${cell.text}</v></c>")
                    }
                    XlsxCell.Blank -> Unit
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    // ------------------------------------------------------------------ pembantu

    /** Nama kolom Excel dari indeks mulai 0: 0 -> A, 25 -> Z, 26 -> AA. */
    fun columnName(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append('A' + rem)
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    /** Menghapus karakter yang tidak boleh ada di XML 1.0 dan meng-escape simbol khusus. */
    fun xmlEscape(text: String): String {
        val sb = StringBuilder(text.length + 8)
        for (ch in text) {
            when {
                ch == '&' -> sb.append("&amp;")
                ch == '<' -> sb.append("&lt;")
                ch == '>' -> sb.append("&gt;")
                ch == '"' -> sb.append("&quot;")
                ch == '\'' -> sb.append("&apos;")
                ch == '\t' || ch == '\n' || ch == '\r' -> sb.append(ch)
                ch < ' ' -> Unit
                ch == '￾' || ch == '￿' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Nama lembar Excel: maksimal 31 karakter, tanpa [ ] : * ? / \, tidak kosong, dan unik
     * (tanpa membedakan huruf besar/kecil).
     */
    fun uniqueSheetNames(requested: List<String>): List<String> {
        val used = HashSet<String>()
        return requested.map { raw ->
            val base = raw.replace(Regex("[\\[\\]:*?/\\\\]"), "-").trim().trim('\'').take(MAX_SHEET_NAME)
                .ifEmpty { "Sheet" }
            var candidate = base
            var counter = 2
            while (!used.add(candidate.lowercase())) {
                val suffix = " ($counter)"
                candidate = base.take(MAX_SHEET_NAME - suffix.length) + suffix
                counter++
            }
            candidate
        }
    }

    private const val MAX_SHEET_NAME = 31
    private const val MAX_CELL_CHARS = 32_767

    // ------------------------------------------------------------------ XML statis

    private const val XML_DECL = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"
    private const val NS_MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    private const val NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val NS_PKG_REL = "http://schemas.openxmlformats.org/package/2006/relationships"
    private const val REL_WORKSHEET = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet"
    private const val REL_STYLES = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles"
    private const val REL_OFFICE_DOC = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument"
    private const val CT_WORKSHEET = "application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"

    private const val CONTENT_TYPES_HEAD = XML_DECL +
        "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
        "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
        "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
        "<Override PartName=\"/xl/workbook.xml\" " +
        "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
        "<Override PartName=\"/xl/styles.xml\" " +
        "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"

    private const val ROOT_RELS = XML_DECL +
        "<Relationships xmlns=\"$NS_PKG_REL\">" +
        "<Relationship Id=\"rId1\" Type=\"$REL_OFFICE_DOC\" Target=\"xl/workbook.xml\"/>" +
        "</Relationships>"

    /**
     * Urutan cellXfs HARUS sama dengan [XlsxStyle.index]:
     * 0 biasa, 1 tebal, 2 uang, 3 uang tebal, 4 persen, 5 tanggal+jam, 6 tanggal, 7 judul kolom, 8 judul besar.
     * numFmtId 3 adalah "#,##0" bawaan Excel; 164-166 format kustom di bawah.
     */
    const val STYLES = XML_DECL +
        "<styleSheet xmlns=\"$NS_MAIN\">" +
        "<numFmts count=\"3\">" +
        "<numFmt numFmtId=\"164\" formatCode=\"dd/mm/yyyy\\ hh:mm\"/>" +
        "<numFmt numFmtId=\"165\" formatCode=\"dd/mm/yyyy\"/>" +
        "<numFmt numFmtId=\"166\" formatCode=\"0.0%\"/>" +
        "</numFmts>" +
        "<fonts count=\"3\">" +
        "<font><sz val=\"11\"/><name val=\"Calibri\"/><family val=\"2\"/></font>" +
        "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/><family val=\"2\"/></font>" +
        "<font><b/><sz val=\"14\"/><name val=\"Calibri\"/><family val=\"2\"/></font>" +
        "</fonts>" +
        "<fills count=\"3\">" +
        "<fill><patternFill patternType=\"none\"/></fill>" +
        "<fill><patternFill patternType=\"gray125\"/></fill>" +
        "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFD9D9D9\"/><bgColor indexed=\"64\"/></patternFill></fill>" +
        "</fills>" +
        "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>" +
        "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
        "<cellXfs count=\"9\">" +
        "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
        "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>" +
        "<xf numFmtId=\"3\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
        "<xf numFmtId=\"3\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\"/>" +
        "<xf numFmtId=\"166\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
        "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
        "<xf numFmtId=\"165\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
        "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/>" +
        "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>" +
        "</cellXfs>" +
        "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>" +
        "</styleSheet>"
}
