package id.nadaflash.app.data.report

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import id.nadaflash.app.domain.report.ColumnAlign
import id.nadaflash.app.domain.report.ReportBlock
import id.nadaflash.app.domain.report.ReportDocument
import id.nadaflash.app.ui.common.formatDateTime
import java.io.OutputStream
import java.time.ZoneId

/**
 * Menggambar [ReportDocument] menjadi PDF A4 tegak (bisa banyak halaman). Satuan = poin (595 x 842).
 * Tabel panjang dilanjutkan di halaman berikutnya dengan judul kolom diulang. Tidak diuji di
 * unit test (butuh Canvas Android), jadi dijaga sederhana; teks sel sudah disiapkan oleh
 * [ReportCellFormat] yang diuji.
 */
internal class ReportPdfRenderer(private val zone: ZoneId) {

    private class Pages {
        val pages = mutableListOf<MutableList<(Canvas) -> Unit>>()
        var y = TOP

        fun newPage() {
            pages.add(mutableListOf())
            y = TOP
        }

        fun fits(height: Float): Boolean = pages.isNotEmpty() && y + height <= BOTTOM

        /** Menaruh blok setinggi [height]; pindah halaman dulu bila tidak muat. */
        fun place(height: Float, draw: (Canvas, Float) -> Unit) {
            if (!fits(height)) newPage()
            val top = y
            pages.last().add { canvas -> draw(canvas, top) }
            y += height
        }
    }

    fun write(document: ReportDocument, out: OutputStream) {
        val layout = layout(document)
        val pdf = PdfDocument()
        try {
            layout.pages.forEachIndexed { index, operations ->
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create()
                val page = pdf.startPage(info)
                operations.forEach { it(page.canvas) }
                drawPageFooter(page.canvas, document, index + 1, layout.pages.size)
                pdf.finishPage(page)
            }
            pdf.writeTo(out)
        } finally {
            pdf.close()
        }
    }

    // ------------------------------------------------------------------ tata letak

    private fun layout(document: ReportDocument): Pages {
        val pages = Pages()
        pages.newPage()

        pages.place(22f) { canvas, y -> canvas.drawText(document.shopName, MARGIN, y + 16f, NAME_PAINT) }
        pages.place(16f) { canvas, y -> canvas.drawText(document.title, MARGIN, y + 11f, TITLE_PAINT) }
        pages.place(14f) { canvas, y -> canvas.drawText("Periode: ${document.periodLabel}", MARGIN, y + 10f, BODY_PAINT) }
        pages.place(14f) { canvas, y ->
            canvas.drawText("Dibuat: ${formatDateTime(document.generatedAt, zone)}", MARGIN, y + 10f, SMALL_GRAY_PAINT)
        }
        pages.place(12f) { canvas, y -> canvas.drawLine(MARGIN, y + 4f, PAGE_WIDTH - MARGIN, y + 4f, HEAVY_LINE_PAINT) }

        document.blocks.forEach { block ->
            when (block) {
                is ReportBlock.KeyValues -> keyValues(pages, block)
                is ReportBlock.Table -> table(pages, block)
            }
        }
        return pages
    }

    private fun blockTitle(pages: Pages, title: String, minFollowing: Float) {
        // Jangan biarkan judul sendirian di dasar halaman.
        if (!pages.fits(TITLE_HEIGHT + minFollowing)) pages.newPage()
        pages.place(TITLE_HEIGHT) { canvas, y ->
            canvas.drawText(title.uppercase(), MARGIN, y + 22f, SECTION_PAINT)
            canvas.drawLine(MARGIN, y + 27f, PAGE_WIDTH - MARGIN, y + 27f, LINE_PAINT)
        }
    }

    private fun keyValues(pages: Pages, block: ReportBlock.KeyValues) {
        blockTitle(pages, block.title, minFollowing = ROW_HEIGHT * 2)
        for (row in block.rows) {
            val value = ReportCellFormat.text(row.value, zone)
            val paint = if (row.emphasize) BODY_BOLD_PAINT else BODY_PAINT
            pages.place(ROW_HEIGHT) { canvas, y ->
                canvas.drawText(row.label, MARGIN, y + 11f, paint)
                canvas.drawText(value, PAGE_WIDTH - MARGIN - paint.measureText(value), y + 11f, paint)
            }
        }
        pages.place(8f) { _, _ -> }
    }

    private fun table(pages: Pages, block: ReportBlock.Table) {
        val visible = block.columns.withIndex().filter { it.value.inPdf }
        if (visible.isEmpty()) return
        val totalWeight = visible.sumOf { it.value.weight.toDouble() }.toFloat()
        val widths = visible.map { CONTENT_WIDTH * it.value.weight / totalWeight }

        fun drawRow(
            canvas: Canvas,
            top: Float,
            height: Float,
            cells: List<String>,
            paint: Paint,
            background: Boolean
        ) {
            if (background) canvas.drawRect(MARGIN, top, PAGE_WIDTH - MARGIN, top + height, HEADER_FILL_PAINT)
            var x = MARGIN
            visible.forEachIndexed { position, column ->
                val width = widths[position]
                val text = fit(cells.getOrElse(position) { "" }.replace('\n', ' '), paint, width - 2 * CELL_PAD)
                val drawX = if (column.value.align == ColumnAlign.RIGHT) {
                    x + width - CELL_PAD - paint.measureText(text)
                } else {
                    x + CELL_PAD
                }
                canvas.drawText(text, drawX, top + height - 5f, paint)
                x += width
            }
        }

        val headerCells = visible.map { it.value.title }
        fun placeHeader() = pages.place(HEADER_ROW_HEIGHT) { canvas, y ->
            drawRow(canvas, y, HEADER_ROW_HEIGHT, headerCells, TABLE_HEADER_PAINT, background = true)
        }

        blockTitle(pages, block.title, minFollowing = HEADER_ROW_HEIGHT + ROW_HEIGHT)
        placeHeader()

        for (row in block.rows) {
            if (!pages.fits(TABLE_ROW_HEIGHT)) {
                pages.newPage()
                placeHeader()
            }
            val cells = visible.map { ReportCellFormat.text(row[it.index], zone) }
            pages.place(TABLE_ROW_HEIGHT) { canvas, y ->
                drawRow(canvas, y, TABLE_ROW_HEIGHT, cells, TABLE_PAINT, background = false)
                canvas.drawLine(MARGIN, y + TABLE_ROW_HEIGHT, PAGE_WIDTH - MARGIN, y + TABLE_ROW_HEIGHT, HAIR_LINE_PAINT)
            }
        }

        block.footer?.let { footer ->
            val cells = visible.map { ReportCellFormat.text(footer[it.index], zone) }
            if (!pages.fits(HEADER_ROW_HEIGHT)) {
                pages.newPage()
                placeHeader()
            }
            pages.place(HEADER_ROW_HEIGHT) { canvas, y ->
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, LINE_PAINT)
                drawRow(canvas, y, HEADER_ROW_HEIGHT, cells, TABLE_HEADER_PAINT, background = false)
            }
        }
        pages.place(10f) { _, _ -> }
    }

    /** Memotong teks dengan "…" bila lebih lebar dari [maxWidth]. */
    private fun fit(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        val available = maxWidth - paint.measureText(ellipsis)
        if (available <= 0f) return ""
        val count = paint.breakText(text, true, available, null)
        return text.substring(0, count).trimEnd() + ellipsis
    }

    private fun drawPageFooter(canvas: Canvas, document: ReportDocument, number: Int, total: Int) {
        val y = PAGE_HEIGHT - 24f
        canvas.drawText(document.shopName, MARGIN, y, SMALL_GRAY_PAINT)
        val label = "Halaman $number dari $total"
        canvas.drawText(label, PAGE_WIDTH - MARGIN - SMALL_GRAY_PAINT.measureText(label), y, SMALL_GRAY_PAINT)
    }

    // ------------------------------------------------------------------ konstanta

    private companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 36f
        const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
        const val TOP = 40f
        const val BOTTOM = PAGE_HEIGHT - 48f
        const val TITLE_HEIGHT = 32f
        const val ROW_HEIGHT = 16f
        const val HEADER_ROW_HEIGHT = 18f
        const val TABLE_ROW_HEIGHT = 15f
        const val CELL_PAD = 3f

        val GRAY = Color.rgb(90, 90, 90)

        fun paint(size: Float, bold: Boolean = false, color: Int = Color.BLACK) =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }

        val NAME_PAINT = paint(16f, bold = true)
        val TITLE_PAINT = paint(11f, bold = true)
        val SECTION_PAINT = paint(9f, bold = true, color = GRAY)
        val BODY_PAINT = paint(9.5f)
        val BODY_BOLD_PAINT = paint(9.5f, bold = true)
        val SMALL_GRAY_PAINT = paint(8f, color = GRAY)
        val TABLE_PAINT = paint(8f)
        val TABLE_HEADER_PAINT = paint(8f, bold = true)

        val LINE_PAINT = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(170, 170, 170)
            strokeWidth = 0.6f
        }
        val HAIR_LINE_PAINT = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(225, 225, 225)
            strokeWidth = 0.4f
        }
        val HEAVY_LINE_PAINT = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 1.2f
        }
        val HEADER_FILL_PAINT = Paint().apply {
            color = Color.rgb(235, 235, 235)
            style = Paint.Style.FILL
        }
    }
}
