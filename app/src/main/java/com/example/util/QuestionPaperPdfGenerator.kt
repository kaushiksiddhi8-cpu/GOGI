package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.model.GeneratedQuestionPaper
import com.example.model.PaperQuestion
import com.example.model.QuestionPaperSectionType
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

/**
 * Generates real, multi-page A4 vector PDFs for generated question papers using
 * Android's native [PdfDocument] API—no third-party PDF library or storage permission needed.
 */
object QuestionPaperPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 42f
    private const val MARGIN_TOP = 42f
    private const val MARGIN_BOTTOM = 46f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

    fun suggestedFileName(paper: GeneratedQuestionPaper): String {
        val safeSubject = paper.config.subject.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
        val safeClass = paper.config.className.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
        return "${safeClass}_${safeSubject}_${paper.config.totalMarks}Marks.pdf"
            .replace(Regex("_+"), "_")
            .trim('_')
    }

    fun writePdfToStream(paper: GeneratedQuestionPaper, outputStream: OutputStream) {
        val document = PdfDocument()
        try {
            renderIntoDocument(document, paper)
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    fun savePdfToCacheAndGetUri(context: Context, paper: GeneratedQuestionPaper): Uri {
        val dir = File(context.cacheDir, "question_papers").apply { mkdirs() }
        val file = File(dir, suggestedFileName(paper))
        FileOutputStream(file).use { out ->
            writePdfToStream(paper, out)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun printQuestionPaper(context: Context, paper: GeneratedQuestionPaper) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "${paper.config.className} ${paper.config.subject} Question Paper"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(suggestedFileName(paper))
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("Destination file descriptor was null")
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        writePdfToStream(paper, out)
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }

        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    private fun renderIntoDocument(document: PdfDocument, paper: GeneratedQuestionPaper) {
        val darkInk = Color.rgb(15, 23, 42)
        val mutedInk = Color.rgb(71, 85, 105)
        val borderColor = Color.rgb(203, 213, 225)
        val boxBg = Color.rgb(248, 250, 252)
        val accentInk = Color.rgb(55, 48, 163)

        val institutionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 15f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val examTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val metaBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 9.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInk
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val sectionSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        val questionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val optionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            textSize = 9.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val marksPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val instructionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkInk
            strokeWidth = 1.2f
        }
        val lightRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 0.8f
        }
        val fillBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = boxBg
            style = Paint.Style.FILL
        }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        fun finishCurrentPage(footerSubtitle: String) {
            canvas.drawLine(MARGIN_X, PAGE_HEIGHT - 30f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 30f, lightRulePaint)
            footerPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(footerSubtitle, MARGIN_X, PAGE_HEIGHT - 18f, footerPaint)
            footerPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("Page $pageNumber", PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 18f, footerPaint)
            document.finishPage(page)
        }

        fun startNewPage(footerSubtitle: String) {
            finishCurrentPage(footerSubtitle)
            pageNumber += 1
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = MARGIN_TOP
        }

        val footerTitle = "${paper.config.subject} • ${paper.config.className} • ${paper.config.totalMarks} Marks"

        // --- Page 1 Examination Header ---
        canvas.drawText(paper.config.institutionName.uppercase(), PAGE_WIDTH / 2f, y + 12f, institutionPaint)
        y += 20f
        canvas.drawText(paper.config.examTitle.uppercase(), PAGE_WIDTH / 2f, y + 10f, examTitlePaint)
        y += 18f

        // Double horizontal rule
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, rulePaint)
        canvas.drawLine(MARGIN_X, y + 2.5f, PAGE_WIDTH - MARGIN_X, y + 2.5f, lightRulePaint)
        y += 14f

        // Metadata row 1
        metaBoldPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Class / Grade: ${paper.config.className}", MARGIN_X, y, metaBoldPaint)
        metaBoldPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Subject: ${paper.config.subject}", PAGE_WIDTH - MARGIN_X, y, metaBoldPaint)
        y += 15f

        // Metadata row 2
        val hours = paper.config.durationMinutes / 60
        val mins = paper.config.durationMinutes % 60
        val durationStr = buildString {
            if (hours > 0) append("${hours} hr ")
            if (mins > 0 || hours == 0) append("${mins} mins")
        }.trim()
        metaBoldPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Time Allowed: $durationStr", MARGIN_X, y, metaBoldPaint)
        metaBoldPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Maximum Marks: ${paper.computedTotalMarks()}", PAGE_WIDTH - MARGIN_X, y, metaBoldPaint)
        y += 15f

        // Metadata row 3 (Student Name / Roll No.)
        metaBoldPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Name: ___________________________   Roll No.: __________", MARGIN_X, y, metaBoldPaint)
        metaBoldPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Difficulty: ${paper.config.difficulty.label}", PAGE_WIDTH - MARGIN_X, y, metaBoldPaint)
        y += 10f

        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, lightRulePaint)
        y += 10f

        // General Instructions Box
        val instructionsText = buildString {
            append("General Instructions:\n")
            paper.generalInstructions.forEachIndexed { idx, inst ->
                append("${idx + 1}. $inst")
                if (idx < paper.generalInstructions.lastIndex) append("\n")
            }
        }
        val instLayout = StaticLayout.Builder.obtain(
            instructionsText,
            0,
            instructionsText.length,
            instructionPaint,
            (CONTENT_WIDTH - 16f).toInt()
        ).setLineSpacing(2f, 1.05f).build()

        val boxRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + instLayout.height + 14f)
        canvas.drawRoundRect(boxRect, 6f, 6f, fillBoxPaint)
        canvas.drawRoundRect(boxRect, 6f, 6f, lightRulePaint)
        canvas.save()
        canvas.translate(MARGIN_X + 8f, y + 7f)
        instLayout.draw(canvas)
        canvas.restore()
        y += boxRect.height() + 16f

        // --- Sections & Questions ---
        val questionTextWidth = (CONTENT_WIDTH - 58f).toInt()
        val optionTextWidth = (CONTENT_WIDTH - 24f).toInt()

        paper.sections.forEach { section ->
            val sectionHeaderHeight = 36f
            if (y + sectionHeaderHeight + 48f > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage(footerTitle)
            }

            // Section header band
            val secBand = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 20f)
            canvas.drawRoundRect(secBand, 4f, 4f, fillBoxPaint)
            canvas.drawText(
                "${section.sectionLabel} — ${section.title.uppercase()}  (${section.sectionTotalMarks} Marks)",
                PAGE_WIDTH / 2f,
                y + 13.5f,
                sectionTitlePaint
            )
            y += 26f
            canvas.drawText(section.instructions, PAGE_WIDTH / 2f, y + 4f, sectionSubPaint)
            y += 14f

            section.questions.forEach { q ->
                val qLayout = createStaticLayout("Q${q.number}. ${q.text}", questionPaint, questionTextWidth)
                val optionLayouts = buildOptionLayouts(q, optionPaint, optionTextWidth)
                val optionsHeight = optionLayouts.sumOf { it.height + 3 }.toFloat()
                val totalQHeight = qLayout.height + optionsHeight + 12f

                if (y + totalQHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startNewPage(footerTitle)
                }

                // Draw Question
                canvas.save()
                canvas.translate(MARGIN_X, y)
                qLayout.draw(canvas)
                canvas.restore()

                // Right-aligned marks badge
                val markLabel = if (q.marks == 1) "[1 Mark]" else "[${q.marks} Marks]"
                canvas.drawText(markLabel, PAGE_WIDTH - MARGIN_X, y + 10f, marksPaint)

                y += qLayout.height + 4f

                // Draw MCQ options
                optionLayouts.forEach { optLayout ->
                    canvas.save()
                    canvas.translate(MARGIN_X + 16f, y)
                    optLayout.draw(canvas)
                    canvas.restore()
                    y += optLayout.height + 3f
                }

                y += 8f
            }

            y += 6f
        }

        // End of Question Paper line
        if (y + 24f > PAGE_HEIGHT - MARGIN_BOTTOM) {
            startNewPage(footerTitle)
        }
        y += 4f
        canvas.drawLine(MARGIN_X + 100f, y, PAGE_WIDTH - MARGIN_X - 100f, y, lightRulePaint)
        y += 13f
        canvas.drawText("*** END OF QUESTION PAPER ***", PAGE_WIDTH / 2f, y, sectionSubPaint)

        // --- Marking Scheme / Answer Key Page ---
        if (paper.config.includeAnswerKey) {
            startNewPage("$footerTitle • Answer Key")

            canvas.drawText("MARKING SCHEME & ANSWER KEY", PAGE_WIDTH / 2f, y + 12f, institutionPaint)
            y += 18f
            canvas.drawText(
                "${paper.config.examTitle} • ${paper.config.className} • ${paper.config.subject}",
                PAGE_WIDTH / 2f,
                y + 10f,
                sectionSubPaint
            )
            y += 18f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, rulePaint)
            y += 14f

            paper.sections.forEach { section ->
                if (y + 38f > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startNewPage("$footerTitle • Answer Key")
                }
                val secBand = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 18f)
                canvas.drawRoundRect(secBand, 4f, 4f, fillBoxPaint)
                canvas.drawText(
                    "${section.sectionLabel} — ${section.title}",
                    PAGE_WIDTH / 2f,
                    y + 12.5f,
                    sectionTitlePaint
                )
                y += 26f

                section.questions.forEach { q ->
                    val ansText = "Q${q.number} [${q.marks}m]: ${q.answerKey.ifBlank { "Refer to textbook concept." }}"
                    val ansLayout = createStaticLayout(ansText, optionPaint, CONTENT_WIDTH.toInt())
                    if (y + ansLayout.height + 8f > PAGE_HEIGHT - MARGIN_BOTTOM) {
                        startNewPage("$footerTitle • Answer Key")
                    }
                    canvas.save()
                    canvas.translate(MARGIN_X, y)
                    ansLayout.draw(canvas)
                    canvas.restore()
                    y += ansLayout.height + 7f
                }
                y += 6f
            }
        }

        finishCurrentPage(footerTitle)
    }

    private fun buildOptionLayouts(
        q: PaperQuestion,
        paint: TextPaint,
        width: Int
    ): List<StaticLayout> {
        if (q.type != QuestionPaperSectionType.MCQ || q.options.isEmpty()) return emptyList()
        val labels = listOf("a", "b", "c", "d")
        return q.options.mapIndexed { idx, opt ->
            val tag = labels.getOrElse(idx) { "${idx + 1}" }
            createStaticLayout("($tag) $opt", paint, width)
        }
    }

    private fun createStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.08f)
            .build()
    }
}
