package com.aan.cetakaan

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object SuratkuPdfExporter {
    // 21 cm x 33.5 cm dalam poin (1 inch = 2.54 cm = 72 pt)
    const val F4_WIDTH_PT = 595
    const val F4_HEIGHT_PT = 950

    fun exportToPdf(context: Context, project: SuratProject, outFile: File): File {
        val doc = PdfDocument()
        val mLeft = (project.marginLeftMm / 25.4f * 72f)
        val mRight = (project.marginRightMm / 25.4f * 72f)
        val mTop = (project.marginTopMm / 25.4f * 72f)
        val mBottom = (project.marginBottomMm / 25.4f * 72f)
        val contentWidth = (F4_WIDTH_PT - mLeft - mRight).roundToInt()

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(F4_WIDTH_PT, F4_HEIGHT_PT, pageNum).create())
        var canvas = page.canvas
        var y = mTop

        fun newPage() {
            drawPageNumber(canvas, pageNum)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(F4_WIDTH_PT, F4_HEIGHT_PT, pageNum).create())
            canvas = page.canvas
            y = mTop
        }

        val blocks = if (project.blocks.isNotEmpty()) project.blocks else SuratkuTemplateEngine.buildBlocksFromProject(project)

        for (block in blocks) {
            if (block.type == BlockType.SIGNATURE_GROUP) {
                val estSigHeight = 200f + ((project.jumlahSaksi.coerceIn(2, 7) + 1) / 2) * 72f
                if (y + estSigHeight > F4_HEIGHT_PT - mBottom) {
                    newPage()
                }
                y = drawSignatureBlock(canvas, project, mLeft, y, contentWidth.toFloat())
                continue
            }

            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = block.fontSizeSp
                typeface = if (block.isBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
            val align = when (block.align) {
                BlockAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
                BlockAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
                else -> Layout.Alignment.ALIGN_NORMAL
            }

            val textToDraw = if (block.title.isNotBlank()) "${block.title}\n${block.content}" else block.content
            val layout = StaticLayout.Builder.obtain(textToDraw, 0, textToDraw.length, tp, contentWidth)
                .setAlignment(align)
                .setLineSpacing(0f, block.lineSpacing)
                .build()

            if (y + layout.height > F4_HEIGHT_PT - mBottom && y > mTop + 40f) {
                newPage()
            }

            canvas.save()
            canvas.translate(mLeft, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 10f

            if (block.type == BlockType.HEADER) {
                val lineP = Paint().apply { color = Color.BLACK; strokeWidth = 2f }
                canvas.drawLine(mLeft, y - 4f, F4_WIDTH_PT - mRight, y - 4f, lineP)
                y += 8f
            }
        }

        drawPageNumber(canvas, pageNum)
        doc.finishPage(page)

        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    private fun drawSignatureBlock(canvas: Canvas, project: SuratProject, left: Float, startY: Float, width: Float): Float {
        var y = startY + 14f
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 10.5f; textAlign = Paint.Align.CENTER }
        val bold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 10.5f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }

        canvas.drawText("${project.tempatPembuatan}, ${project.hariTanggal}", left + width * 0.72f, y, tp)
        y += 20f

        // Pihak Pertama & Kedua
        canvas.drawText("Pihak Pertama,", left + width * 0.25f, y, tp)
        canvas.drawText("Pihak Kedua,", left + width * 0.75f, y, tp)
        y += 52f
        canvas.drawText("( ${project.pihak1.nama.ifBlank { "........................." }} )", left + width * 0.25f, y, bold)
        canvas.drawText("( ${project.pihak2.nama.ifBlank { "........................." }} )", left + width * 0.75f, y, bold)
        y += 28f

        // Saksi 2 - 7
        val jml = project.jumlahSaksi.coerceIn(2, 7)
        canvas.drawText("SAKSI-SAKSI", left + width / 2f, y, bold)
        y += 18f
        for (i in 0 until jml step 2) {
            canvas.drawText("Saksi ${i + 1}", left + width * 0.25f, y, tp)
            if (i + 1 < jml) canvas.drawText("Saksi ${i + 2}", left + width * 0.75f, y, tp)
            y += 46f
            val n1 = project.namaSaksi.getOrNull(i).orEmpty().ifBlank { "........................." }
            canvas.drawText("( $n1 )", left + width * 0.25f, y, tp)
            if (i + 1 < jml) {
                val n2 = project.namaSaksi.getOrNull(i + 1).orEmpty().ifBlank { "........................." }
                canvas.drawText("( $n2 )", left + width * 0.75f, y, tp)
            }
            y += 24f
        }

        if (project.pakaiKepalaDesa) {
            y += 10f
            canvas.drawText("Mengetahui,", left + width / 2f, y, tp)
            y += 14f
            canvas.drawText("Kepala Desa / Lurah", left + width / 2f, y, tp)
            y += 52f
            canvas.drawText("( ${project.namaKepalaDesa.ifBlank { "........................." }} )", left + width / 2f, y, bold)
            y += 16f
        }
        return y
    }

    private fun drawPageNumber(canvas: Canvas, pageNum: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 9f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Halaman $pageNum — Dokumen F4 (21 × 33,5 cm)", F4_WIDTH_PT / 2f, F4_HEIGHT_PT - 18f, p)
    }
}
