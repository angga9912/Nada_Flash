package id.nadaflash.app.data.receipt

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import id.nadaflash.app.domain.receipt.Receipt
import id.nadaflash.app.domain.receipt.ReceiptRow
import id.nadaflash.app.domain.receipt.ReceiptSection
import java.io.OutputStream

/**
 * Menggambar [Receipt] menjadi PDF (A5, bisa beberapa halaman) atau satu gambar PNG panjang.
 *
 * Semua isi sudah jadi teks di [Receipt]; kelas ini hanya mengatur tata letak. Satuannya "poin"
 * halaman A5 (420 x 595); gambar PNG diperbesar [IMAGE_SCALE] kali agar tajam di layar HP.
 * Tidak diuji di unit test (butuh Canvas Android), jadi dijaga tetap sederhana.
 */
internal class ReceiptRenderer {

    // ------------------------------------------------------------------ keluaran

    fun writePdf(receipt: Receipt, out: OutputStream) {
        val pages = layout(receipt, pageHeight = PAGE_HEIGHT)
        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, page ->
                val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create()
                val pdfPage = document.startPage(info)
                page.draw(pdfPage.canvas)
                document.finishPage(pdfPage)
            }
            document.writeTo(out)
        } finally {
            document.close()
        }
    }

    fun writePng(receipt: Receipt, out: OutputStream) {
        val page = layout(receipt, pageHeight = null).single()
        val width = (PAGE_WIDTH * IMAGE_SCALE).toInt()
        val height = (page.height * IMAGE_SCALE).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            canvas.scale(IMAGE_SCALE, IMAGE_SCALE)
            page.draw(canvas)
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "Gagal menulis gambar nota." }
        } finally {
            bitmap.recycle()
        }
    }

    // ------------------------------------------------------------------ tata letak

    /** Potongan gambar setinggi [height] yang digambar mulai dari y yang diberikan. */
    private class Block(val height: Float, val draw: (Canvas, Float) -> Unit)

    private class Page(val blocks: List<Pair<Float, Block>>, val height: Float) {
        fun draw(canvas: Canvas) {
            blocks.forEach { (y, block) -> block.draw(canvas, y) }
        }
    }

    /**
     * Menyusun blok dari atas ke bawah. [pageHeight] null = satu halaman setinggi isinya
     * (untuk gambar); angka = potong ke halaman baru bila blok tidak muat.
     */
    private fun layout(receipt: Receipt, pageHeight: Int?): List<Page> {
        val blocks = buildBlocks(receipt)
        val pages = mutableListOf<Page>()
        var current = mutableListOf<Pair<Float, Block>>()
        var y = MARGIN

        fun closePage() {
            val height = pageHeight?.toFloat() ?: (y + MARGIN)
            pages += Page(current, height)
            current = mutableListOf()
            y = MARGIN
        }

        for (block in blocks) {
            val limit = pageHeight?.let { it - MARGIN }
            if (limit != null && current.isNotEmpty() && y + block.height > limit) closePage()
            current.add(y to block)
            y += block.height
        }
        closePage()
        return pages
    }

    private fun buildBlocks(receipt: Receipt): List<Block> {
        val blocks = mutableListOf<Block>()

        blocks += textBlock(receipt.shopName, NAME_PAINT, Layout.Alignment.ALIGN_CENTER, bottomGap = 2f)
        if (receipt.shopContact.isNotEmpty()) {
            blocks += textBlock(
                receipt.shopContact.joinToString("\n"), SMALL_GRAY_PAINT, Layout.Alignment.ALIGN_CENTER
            )
        }
        blocks += lineBlock(heavy = true, gap = 10f)
        blocks += textBlock(receipt.title, TITLE_PAINT, Layout.Alignment.ALIGN_CENTER, topGap = 2f, bottomGap = 6f)

        receipt.sections.forEach { blocks += sectionBlocks(it) }

        if (receipt.signatures.isNotEmpty()) blocks += signatureBlock(receipt.signatures)
        receipt.footer?.let {
            blocks += textBlock(it, FOOTER_PAINT, Layout.Alignment.ALIGN_CENTER, topGap = 12f)
        }
        return blocks
    }

    private fun sectionBlocks(section: ReceiptSection): List<Block> {
        val blocks = mutableListOf<Block>()
        section.title?.let {
            blocks += textBlock(it.uppercase(), SECTION_PAINT, Layout.Alignment.ALIGN_NORMAL, topGap = 8f, bottomGap = 1f)
            blocks += lineBlock(heavy = false, gap = 4f)
        }
        section.rows.forEach { row ->
            when (row) {
                is ReceiptRow.KeyValue -> blocks.add(keyValueBlock(row))
                is ReceiptRow.Note -> {
                    blocks.add(textBlock(row.label, LABEL_PAINT, Layout.Alignment.ALIGN_NORMAL, topGap = 2f))
                    blocks.add(textBlock(row.text, BODY_PAINT, Layout.Alignment.ALIGN_NORMAL, bottomGap = 2f))
                }
                is ReceiptRow.Paragraph -> blocks.add(
                    textBlock(
                        row.text,
                        if (row.small) SMALL_GRAY_PAINT else BODY_PAINT,
                        Layout.Alignment.ALIGN_NORMAL,
                        bottomGap = 1.5f
                    )
                )
                ReceiptRow.Divider -> blocks.add(lineBlock(heavy = false, gap = 4f))
            }
        }
        return blocks
    }

    // ------------------------------------------------------------------ blok dasar

    private fun staticLayout(text: String, paint: TextPaint, width: Float, align: Layout.Alignment): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
            .setAlignment(align)
            .setLineSpacing(0f, LINE_SPACING)
            .build()

    private fun textBlock(
        text: String,
        paint: TextPaint,
        align: Layout.Alignment,
        topGap: Float = 0f,
        bottomGap: Float = 0f
    ): Block {
        val layout = staticLayout(text, paint, CONTENT_WIDTH, align)
        return Block(topGap + layout.height + bottomGap) { canvas, y ->
            canvas.save()
            canvas.translate(MARGIN, y + topGap)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun keyValueBlock(row: ReceiptRow.KeyValue): Block {
        val paint = if (row.bold) BODY_BOLD_PAINT else BODY_PAINT
        val labelWidth = CONTENT_WIDTH * LABEL_SHARE
        val valueWidth = CONTENT_WIDTH - labelWidth - COLUMN_GAP
        val label = staticLayout(row.label, paint, labelWidth, Layout.Alignment.ALIGN_NORMAL)
        val value = staticLayout(row.value, paint, valueWidth, Layout.Alignment.ALIGN_OPPOSITE)
        return Block(maxOf(label.height, value.height) + 2.5f) { canvas, y ->
            canvas.save()
            canvas.translate(MARGIN, y)
            label.draw(canvas)
            canvas.restore()
            canvas.save()
            canvas.translate(MARGIN + labelWidth + COLUMN_GAP, y)
            value.draw(canvas)
            canvas.restore()
        }
    }

    private fun lineBlock(heavy: Boolean, gap: Float): Block {
        val paint = if (heavy) HEAVY_LINE_PAINT else LINE_PAINT
        return Block(gap) { canvas, y ->
            canvas.drawLine(MARGIN, y + gap / 2f, PAGE_WIDTH - MARGIN, y + gap / 2f, paint)
        }
    }

    private fun signatureBlock(captions: List<String>): Block {
        val columnWidth = CONTENT_WIDTH / captions.size
        return Block(SIGNATURE_HEIGHT) { canvas, y ->
            captions.forEachIndexed { index, caption ->
                val left = MARGIN + index * columnWidth
                val center = left + columnWidth / 2f
                val lineY = y + SIGNATURE_HEIGHT - 16f
                canvas.drawLine(left + 14f, lineY, left + columnWidth - 14f, lineY, LINE_PAINT)
                canvas.drawText(caption, center, lineY + 11f, CAPTION_PAINT)
            }
        }
    }

    // ------------------------------------------------------------------ cat

    private companion object {
        const val PAGE_WIDTH = 420
        const val PAGE_HEIGHT = 595
        const val MARGIN = 26f
        const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
        const val LABEL_SHARE = 0.58f
        const val COLUMN_GAP = 8f
        const val LINE_SPACING = 1.12f
        const val SIGNATURE_HEIGHT = 78f
        const val IMAGE_SCALE = 2.5f

        val GRAY = Color.rgb(90, 90, 90)

        fun textPaint(size: Float, bold: Boolean = false, italic: Boolean = false, color: Int = Color.BLACK) =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = color
                typeface = Typeface.create(
                    Typeface.SANS_SERIF,
                    when {
                        bold && italic -> Typeface.BOLD_ITALIC
                        bold -> Typeface.BOLD
                        italic -> Typeface.ITALIC
                        else -> Typeface.NORMAL
                    }
                )
            }

        val NAME_PAINT = textPaint(16f, bold = true)
        val TITLE_PAINT = textPaint(12f, bold = true)
        val SECTION_PAINT = textPaint(8.5f, bold = true, color = GRAY)
        val BODY_PAINT = textPaint(9.5f)
        val BODY_BOLD_PAINT = textPaint(9.5f, bold = true)
        val LABEL_PAINT = textPaint(8.5f, bold = true, color = GRAY)
        val SMALL_GRAY_PAINT = textPaint(8f, color = GRAY)
        val FOOTER_PAINT = textPaint(8.5f, italic = true, color = GRAY)
        val CAPTION_PAINT = textPaint(8.5f, color = GRAY).apply { textAlign = Paint.Align.CENTER }

        val LINE_PAINT = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(170, 170, 170)
            strokeWidth = 0.6f
        }
        val HEAVY_LINE_PAINT = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 1.2f
        }
    }
}
