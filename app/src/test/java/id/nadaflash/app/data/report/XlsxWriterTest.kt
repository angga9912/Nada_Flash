package id.nadaflash.app.data.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class XlsxWriterTest {

    private fun write(vararg sheets: XlsxSheet): Map<String, String> {
        val out = ByteArrayOutputStream()
        XlsxWriter.write(sheets.toList(), out)
        val entries = LinkedHashMap<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                entry = zip.nextEntry
            }
        }
        return entries
    }

    private fun parse(xml: String): Document =
        DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(InputSource(StringReader(xml)))

    private fun cells(sheetXml: String): Map<String, Element> {
        val nodes = parse(sheetXml).getElementsByTagName("c")
        return (0 until nodes.length).map { nodes.item(it) as Element }.associateBy { it.getAttribute("r") }
    }

    private fun text(cell: Element): String = cell.getElementsByTagName("t").item(0).textContent

    private fun value(cell: Element): String = cell.getElementsByTagName("v").item(0).textContent

    private val simple = XlsxSheet(
        name = "Ringkasan",
        rows = listOf(
            listOf(XlsxCell.Str("Judul", XlsxStyle.TITLE)),
            listOf(XlsxCell.Str("Uang masuk"), XlsxCell.integer(1_500_000, XlsxStyle.MONEY))
        )
    )

    @Test
    fun write_menghasilkanSemuaBagianPaketDanSemuanyaXmlValid() {
        val entries = write(simple, XlsxSheet("Pembayaran", listOf(listOf(XlsxCell.Str("x")))))
        assertEquals(
            listOf(
                "[Content_Types].xml", "_rels/.rels", "xl/workbook.xml", "xl/_rels/workbook.xml.rels",
                "xl/styles.xml", "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml"
            ),
            entries.keys.toList()
        )
        entries.values.forEach { parse(it) }
        assertTrue(entries.getValue("[Content_Types].xml").contains("/xl/worksheets/sheet2.xml"))
        assertTrue(entries.getValue("xl/_rels/workbook.xml.rels").contains("Id=\"rId3\""))
    }

    @Test
    fun write_tanpaLembarDitolak() {
        assertThrows(IllegalArgumentException::class.java) { XlsxWriter.write(emptyList(), ByteArrayOutputStream()) }
    }

    @Test
    fun angkaDitulisSebagaiAngkaDenganGayaUang() {
        val sheet = write(simple).getValue("xl/worksheets/sheet1.xml")
        val c = cells(sheet).getValue("B2")
        assertEquals("1500000", value(c))
        assertEquals("2", c.getAttribute("s"))
        assertEquals("", c.getAttribute("t"))
    }

    @Test
    fun teksDitulisSebagaiInlineStringDanGayaDefaultTanpaAtributS() {
        val cs = cells(write(simple).getValue("xl/worksheets/sheet1.xml"))
        val title = cs.getValue("A1")
        assertEquals("inlineStr", title.getAttribute("t"))
        assertEquals("8", title.getAttribute("s"))
        assertEquals("Judul", text(title))
        assertFalse(cs.getValue("A2").hasAttribute("s"))
    }

    @Test
    fun simbolKhususDiEscapeDanKarakterKontrolDibuang() {
        val sheet = XlsxSheet(
            "S",
            listOf(listOf(XlsxCell.Str("A & B <x> \"q\" 'z'"), XlsxCell.Str("a\u0001b\u0000c\td\ne")))
        )
        val cs = cells(write(sheet).getValue("xl/worksheets/sheet1.xml"))
        assertEquals("A & B <x> \"q\" 'z'", text(cs.getValue("A1")))
        assertEquals("abc\td\ne", text(cs.getValue("B1")))
    }

    @Test
    fun selKosongDanBarisKosongTidakDitulis() {
        val sheet = XlsxSheet(
            "S",
            listOf(
                listOf(XlsxCell.Str("a"), XlsxCell.Blank, XlsxCell.Str("c")),
                emptyList(),
                listOf(XlsxCell.Blank),
                listOf(XlsxCell.Str("d"))
            )
        )
        val xml = write(sheet).getValue("xl/worksheets/sheet1.xml")
        val cs = cells(xml)
        assertEquals(setOf("A1", "C1", "A4"), cs.keys)
        val rows = parse(xml).getElementsByTagName("row")
        assertEquals(listOf("1", "4"), (0 until rows.length).map { (rows.item(it) as Element).getAttribute("r") })
    }

    @Test
    fun namaKolom() {
        assertEquals("A", XlsxWriter.columnName(0))
        assertEquals("Z", XlsxWriter.columnName(25))
        assertEquals("AA", XlsxWriter.columnName(26))
        assertEquals("AB", XlsxWriter.columnName(27))
        assertEquals("ZZ", XlsxWriter.columnName(701))
        assertEquals("AAA", XlsxWriter.columnName(702))
    }

    @Test
    fun kolomKe27DitulisDenganReferensiAA() {
        val row = List(27) { XlsxCell.Blank } + XlsxCell.Str("x")
        val cs = cells(write(XlsxSheet("S", listOf(row))).getValue("xl/worksheets/sheet1.xml"))
        assertNotNull(cs["AB1"])
    }

    @Test
    fun namaLembarDibersihkanDanUnik() {
        val names = XlsxWriter.uniqueSheetNames(
            listOf("Ringkasan", "ringkasan", "A/B:C", "", "x".repeat(40), "[ ]")
        )
        assertEquals("Ringkasan", names[0])
        assertEquals("ringkasan (2)", names[1])
        assertEquals("A-B-C", names[2])
        assertEquals("Sheet", names[3])
        assertEquals("x".repeat(31), names[4])
        assertEquals("- -", names[5])
        assertEquals(names.size, names.map { it.lowercase() }.toSet().size)
    }

    @Test
    fun namaLembarYangSamaDipotongSebelumDiberiNomor() {
        val long = "y".repeat(40)
        val names = XlsxWriter.uniqueSheetNames(listOf(long, long))
        assertEquals("y".repeat(31), names[0])
        assertEquals(31, names[1].length)
        assertTrue(names[1].endsWith(" (2)"))
    }

    @Test
    fun namaLembarDiWorkbookDiEscape() {
        val entries = write(XlsxSheet("Laba & Rugi", listOf(listOf(XlsxCell.Str("x")))))
        val sheetNode = parse(entries.getValue("xl/workbook.xml")).getElementsByTagName("sheet").item(0) as Element
        assertEquals("Laba & Rugi", sheetNode.getAttribute("name"))
    }

    @Test
    fun barisJudulBekuHanyaBilaDiminta() {
        val frozen = write(XlsxSheet("S", listOf(listOf(XlsxCell.Str("h"))), freezeHeader = true))
            .getValue("xl/worksheets/sheet1.xml")
        assertEquals(1, parse(frozen).getElementsByTagName("pane").length)

        val plain = write(simple).getValue("xl/worksheets/sheet1.xml")
        assertEquals(0, parse(plain).getElementsByTagName("pane").length)
    }

    @Test
    fun hanyaLembarPertamaYangTerpilih() {
        val entries = write(simple, XlsxSheet("Dua", listOf(listOf(XlsxCell.Str("x")))))
        val first = parse(entries.getValue("xl/worksheets/sheet1.xml")).getElementsByTagName("sheetView").item(0) as Element
        val second = parse(entries.getValue("xl/worksheets/sheet2.xml")).getElementsByTagName("sheetView").item(0) as Element
        assertEquals("1", first.getAttribute("tabSelected"))
        assertEquals("", second.getAttribute("tabSelected"))
    }

    @Test
    fun lebarKolomDitulis() {
        val sheet = XlsxSheet("S", listOf(listOf(XlsxCell.Str("x"))), columnWidths = listOf(34, 18))
        val cols = parse(write(sheet).getValue("xl/worksheets/sheet1.xml")).getElementsByTagName("col")
        assertEquals(2, cols.length)
        assertEquals("34", (cols.item(0) as Element).getAttribute("width"))
        assertEquals("2", (cols.item(1) as Element).getAttribute("min"))
    }

    @Test
    fun gayaStyleSheetJumlahnyaSamaDenganEnum() {
        val styles = parse(XlsxWriter.STYLES)
        val xfs = (styles.getElementsByTagName("cellXfs").item(0) as Element)
        assertEquals(XlsxStyle.entries.size.toString(), xfs.getAttribute("count"))
        assertEquals(XlsxStyle.entries.size, xfs.getElementsByTagName("xf").length)
        assertEquals(XlsxStyle.entries.indices.toList(), XlsxStyle.entries.map { it.index })
    }

    @Test
    fun desimalDitulisTanpaNotasiIlmiahDanNonFiniteMenjadiKosong() {
        assertEquals(XlsxCell.Num("0.6", XlsxStyle.PERCENT), XlsxCell.decimal(0.6, XlsxStyle.PERCENT))
        assertEquals(XlsxCell.Num("46369.5", XlsxStyle.DATE_TIME), XlsxCell.decimal(46369.5, XlsxStyle.DATE_TIME))
        assertEquals(XlsxCell.Num("0.00010", XlsxStyle.DEFAULT), XlsxCell.decimal(1.0E-4))
        assertEquals(XlsxCell.Blank, XlsxCell.decimal(Double.NaN))
        assertEquals(XlsxCell.Blank, XlsxCell.decimal(Double.POSITIVE_INFINITY))
    }
}
