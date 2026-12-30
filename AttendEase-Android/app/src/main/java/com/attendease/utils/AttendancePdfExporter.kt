package com.attendease.utils

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.attendease.data.models.AttendanceRecordDto
import com.attendease.data.models.DashboardData
import java.io.OutputStream
import java.util.Locale

/**
 * Generates a clean multi-page A4 PDF report with Student Header, Overall Summary,
 * Subject Breakdown, and Full Date-Wise Attendance Log.
 */
object AttendancePdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val TOP_Y = 44f
    private const val BOTTOM_LIMIT = 796f

    fun writePdf(
        outputStream: OutputStream,
        dashboard: DashboardData,
        records: List<AttendanceRecordDto>
    ) {
        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = TOP_Y

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1E3A8A")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
            isAntiAlias = true
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#DBEAFE")
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }

        fun nextPageIfNeeded(requiredHeight: Float) {
            if (y + requiredHeight > BOTTOM_LIMIT) {
                drawFooter(canvas, pageNumber, mutedPaint)
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = TOP_Y
            }
        }

        // Title & Student Metadata
        canvas.drawText("AttendEase — Attendance Report", MARGIN_X, y, titlePaint)
        y += 18f
        val user = dashboard.user
        val semText = dashboard.activeSemester?.let {
            "Semester ${it.semesterNumber} (${it.academicYear})"
        } ?: "No active semester"
        canvas.drawText("Student: ${user.name} (${user.studentId})  |  Generated: ${DateUtils.todayIso()}", MARGIN_X, y, mutedPaint)
        y += 14f
        canvas.drawText("${user.course} • ${user.college}  |  $semText  |  Target: ${user.attendanceTarget}%", MARGIN_X, y, mutedPaint)
        y += 10f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
        y += 18f

        // Overall Summary
        canvas.drawText("Overall Attendance Summary", MARGIN_X, y, sectionPaint)
        y += 16f
        val overall = dashboard.overall
        val overallPct = overall.attendancePercentage?.let {
            String.format(Locale.US, "%.2f%%", it)
        } ?: "No classes yet"
        canvas.drawText(
            "Present: ${overall.presentClasses}    |    Absent: ${overall.absentClasses}    |    Conducted: ${overall.totalClasses}    |    Overall: $overallPct",
            MARGIN_X,
            y,
            bodyPaint
        )
        y += 22f

        // Subject-Wise Summary Table
        canvas.drawText("Subject-Wise Breakdown", MARGIN_X, y, sectionPaint)
        y += 14f
        canvas.drawRect(MARGIN_X, y - 10f, PAGE_WIDTH - MARGIN_X, y + 6f, headerBgPaint)
        drawSubjectRow(canvas, y, "Code", "Subject", "Type", "P / A / T", "%", sectionPaint.apply { textSize = 9.5f })
        y += 16f

        for (sub in dashboard.subjects) {
            nextPageIfNeeded(18f)
            val pct = sub.attendancePercentage?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A"
            val counts = "${sub.presentClasses} / ${sub.absentClasses} / ${sub.totalClasses}"
            drawSubjectRow(
                canvas,
                y,
                sub.subjectCode,
                truncate(sub.subjectName, 32),
                sub.subjectType,
                counts,
                pct,
                bodyPaint
            )
            y += 15f
        }
        y += 14f

        // Detailed Attendance Log
        nextPageIfNeeded(44f)
        canvas.drawText("All Attendance Records (${records.size} entries)", MARGIN_X, y, sectionPaint.apply { textSize = 13f })
        y += 14f
        canvas.drawRect(MARGIN_X, y - 10f, PAGE_WIDTH - MARGIN_X, y + 6f, headerBgPaint)
        drawRecordRow(canvas, y, "Date", "Subject", "Class", "Weight", "Status", sectionPaint.apply { textSize = 9.5f })
        y += 16f

        for (rec in records) {
            nextPageIfNeeded(16f)
            val subLabel = rec.subject?.let { "${it.subjectCode} ${truncate(it.subjectName, 24)}" } ?: "Subject"
            drawRecordRow(
                canvas,
                y,
                rec.date,
                subLabel,
                "Class ${rec.classNumber}",
                "${rec.classCount}",
                rec.status,
                bodyPaint
            )
            y += 14f
        }

        drawFooter(canvas, pageNumber, mutedPaint)
        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        pdf.close()
    }

    private fun drawSubjectRow(
        canvas: Canvas,
        y: Float,
        code: String,
        name: String,
        type: String,
        counts: String,
        pct: String,
        paint: Paint
    ) {
        canvas.drawText(code, MARGIN_X + 4f, y, paint)
        canvas.drawText(name, MARGIN_X + 68f, y, paint)
        canvas.drawText(type, MARGIN_X + 275f, y, paint)
        canvas.drawText(counts, MARGIN_X + 355f, y, paint)
        canvas.drawText(pct, MARGIN_X + 465f, y, paint)
    }

    private fun drawRecordRow(
        canvas: Canvas,
        y: Float,
        date: String,
        subject: String,
        cls: String,
        weight: String,
        status: String,
        paint: Paint
    ) {
        canvas.drawText(date, MARGIN_X + 4f, y, paint)
        canvas.drawText(subject, MARGIN_X + 82f, y, paint)
        canvas.drawText(cls, MARGIN_X + 310f, y, paint)
        canvas.drawText(weight, MARGIN_X + 382f, y, paint)
        canvas.drawText(status, MARGIN_X + 440f, y, paint)
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int, paint: Paint) {
        canvas.drawText("AttendEase Attendance Management  •  Page $pageNumber", MARGIN_X, 822f, paint)
    }

    private fun truncate(text: String, maxLen: Int): String {
        return if (text.length <= maxLen) text else text.take(maxLen - 1) + "…"
    }
}
