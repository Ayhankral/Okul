package com.example.data.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.AttendanceRecord
import com.example.data.model.GradeEntry
import com.example.data.model.SchoolClass
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {
    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportGradesPdf(
        context: Context,
        title: String,
        subtitle: String,
        grades: List<GradeEntry>,
        attendance: List<AttendanceRecord> = emptyList(),
    ): Result<File> = runCatching {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint().apply {
            color = Color.rgb(11, 37, 69)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, 595f, 108f, headerPaint)

        val whiteTitle = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val whiteSub = Paint().apply {
            color = Color.rgb(225, 245, 254)
            textSize = 12f
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            color = Color.rgb(16, 35, 59)
            textSize = 11f
            isAntiAlias = true
        }
        val boldPaint = Paint(textPaint).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.rgb(214, 226, 239)
            strokeWidth = 1f
        }

        val dateLabel = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("tr-TR")).format(Date())
        canvas.drawText("EduCore Ultra", 36f, 44f, whiteTitle)
        canvas.drawText(title, 36f, 68f, whiteSub)
        canvas.drawText("$subtitle • Oluşturulma: $dateLabel", 36f, 88f, whiteSub)

        var y = 138f
        val avg = GradeCalculator.computeWeightedTermAverage(grades)
        val attSummary = GradeCalculator.computeAttendanceSummary(attendance)
        canvas.drawText("Ağırlıklı Dönem Ortalaması: ${String.format(Locale.US, "%.2f", avg)}", 36f, y, boldPaint)
        canvas.drawText(
            "Devamsızlık: Özürlü ${attSummary.excusedDays} gün • Özürsüz ${attSummary.unexcusedDays} gün • Geç ${attSummary.lateCount}",
            36f, y + 18f, textPaint
        )
        y += 42f

        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 18f
        canvas.drawText("Ders", 36f, y, boldPaint)
        canvas.drawText("Tür", 230f, y, boldPaint)
        canvas.drawText("Saat", 325f, y, boldPaint)
        canvas.drawText("Ağırlık", 390f, y, boldPaint)
        canvas.drawText("Puan", 495f, y, boldPaint)
        y += 8f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 18f

        if (grades.isEmpty()) {
            canvas.drawText("Kayıtlı not bilgisi bulunmuyor.", 36f, y, textPaint)
        } else {
            grades.take(28).forEach { g ->
                canvas.drawText(g.subjectName.take(26), 36f, y, textPaint)
                canvas.drawText(g.gradeTypeEnum.labelTr, 230f, y, textPaint)
                canvas.drawText("${g.weeklyHours}s", 325f, y, textPaint)
                canvas.drawText("%${g.weightPercent.toInt()}", 390f, y, textPaint)
                canvas.drawText(String.format(Locale.US, "%.1f", g.score), 495f, y, boldPaint)
                y += 19f
            }
        }

        val footerPaint = Paint().apply {
            color = Color.rgb(83, 105, 131)
            textSize = 9f
            isAntiAlias = true
        }
        canvas.drawText(
            "Bilgi Notu: Bu belge EduCore Ultra tarafından yapılandırılabilir ağırlıklarla oluşturulmuştur; resmî e-Okul belgesi değildir.",
            36f, 816f, footerPaint
        )

        document.finishPage(page)
        val outFile = File(exportsDir(context), "educore_rapor_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()
        outFile
    }

    fun exportGradesCsv(context: Context, grades: List<GradeEntry>): Result<File> = runCatching {
        val sb = StringBuilder()
        sb.appendLine("Ogrenci,Numara,Sinif,Ders,Donem,Yil,Tur,Saat,Agirlik,Puan,Not")
        grades.forEach { g ->
            sb.appendLine(
                listOf(
                    g.studentName,
                    g.studentNumber,
                    g.className,
                    g.subjectName,
                    g.termName,
                    g.academicYear,
                    g.gradeTypeEnum.labelTr,
                    g.weeklyHours,
                    g.weightPercent,
                    g.score,
                    g.note.replace(",", " ")
                ).joinToString(",")
            )
        }
        val outFile = File(exportsDir(context), "educore_notlar_${System.currentTimeMillis()}.csv")
        outFile.writeText(sb.toString(), Charsets.UTF_8)
        outFile
    }

    fun exportClassesCsv(context: Context, classes: List<SchoolClass>): Result<File> = runCatching {
        val sb = StringBuilder()
        sb.appendLine("Sinif,Kademe,Sube,AkademikYil,Derslik,OgrenciSayisi,Ortalama")
        classes.forEach { c ->
            sb.appendLine(
                listOf(
                    c.name,
                    c.gradeLevel,
                    c.branchName,
                    c.academicYear,
                    c.classroomCode,
                    c.studentCount,
                    c.averageScore
                ).joinToString(",")
            )
        }
        val outFile = File(exportsDir(context), "educore_siniflar_${System.currentTimeMillis()}.csv")
        outFile.writeText(sb.toString(), Charsets.UTF_8)
        outFile
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
