package com.attendease.utils

import com.attendease.data.models.AttendanceRecordDto
import com.attendease.data.models.DashboardData
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates a valid multi-sheet Office Open XML (.xlsx) Excel workbook
 * containing Summary (Sheet 1) and All Attendance Records (Sheet 2).
 */
object AttendanceExcelExporter {

    fun writeWorkbook(
        outputStream: OutputStream,
        dashboard: DashboardData,
        records: List<AttendanceRecordDto>
    ) {
        val summaryXml = buildSummarySheetXml(dashboard)
        val recordsXml = buildRecordsSheetXml(records)

        ZipOutputStream(outputStream).use { zip ->
            writeEntry(zip, "[Content_Types].xml", CONTENT_TYPES_XML)
            writeEntry(zip, "_rels/.rels", ROOT_RELS_XML)
            writeEntry(zip, "xl/workbook.xml", WORKBOOK_XML)
            writeEntry(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            writeEntry(zip, "xl/styles.xml", STYLES_XML)
            writeEntry(zip, "xl/worksheets/sheet1.xml", summaryXml)
            writeEntry(zip, "xl/worksheets/sheet2.xml", recordsXml)
        }
    }

    private fun buildSummarySheetXml(dashboard: DashboardData): String {
        val rows = mutableListOf<List<CellValue>>()
        val user = dashboard.user
        val semText = dashboard.activeSemester?.let {
            "Semester ${it.semesterNumber} (${it.academicYear})"
        } ?: "No active semester"

        rows.add(listOf(CellValue.header("AttendEase - Attendance Report")))
        rows.add(listOf(CellValue.text("Student Name"), CellValue.text(user.name)))
        rows.add(listOf(CellValue.text("Student ID"), CellValue.text(user.studentId)))
        rows.add(listOf(CellValue.text("Email"), CellValue.text(user.email)))
        rows.add(listOf(CellValue.text("College"), CellValue.text(user.college)))
        rows.add(listOf(CellValue.text("Course"), CellValue.text(user.course)))
        rows.add(listOf(CellValue.text("Active Semester"), CellValue.text(semText)))
        rows.add(listOf(CellValue.text("Minimum Target (%)"), CellValue.num(user.attendanceTarget.toDouble())))
        rows.add(listOf(CellValue.text("Generated On"), CellValue.text(DateUtils.todayIso())))
        rows.add(emptyList())

        rows.add(listOf(CellValue.header("Overall Attendance Summary (Active Semester)")))
        rows.add(
            listOf(
                CellValue.header("Present Classes"),
                CellValue.header("Absent Classes"),
                CellValue.header("Total Conducted"),
                CellValue.header("Overall Percentage")
            )
        )
        val overallPctStr = dashboard.overall.attendancePercentage?.let {
            String.format(Locale.US, "%.2f%%", it)
        } ?: "No classes yet"
        rows.add(
            listOf(
                CellValue.num(dashboard.overall.presentClasses.toDouble()),
                CellValue.num(dashboard.overall.absentClasses.toDouble()),
                CellValue.num(dashboard.overall.totalClasses.toDouble()),
                CellValue.text(overallPctStr)
            )
        )
        rows.add(emptyList())

        rows.add(listOf(CellValue.header("Subject-Wise Breakdown")))
        rows.add(
            listOf(
                CellValue.header("Subject Code"),
                CellValue.header("Subject Name"),
                CellValue.header("Type"),
                CellValue.header("Present"),
                CellValue.header("Absent"),
                CellValue.header("Total Conducted"),
                CellValue.header("Attendance %"),
                CellValue.header("Status")
            )
        )

        for (sub in dashboard.subjects) {
            val pctText = sub.attendancePercentage?.let {
                String.format(Locale.US, "%.2f%%", it)
            } ?: "No classes yet"
            rows.add(
                listOf(
                    CellValue.text(sub.subjectCode),
                    CellValue.text(sub.subjectName),
                    CellValue.text(sub.subjectType),
                    CellValue.num(sub.presentClasses.toDouble()),
                    CellValue.num(sub.absentClasses.toDouble()),
                    CellValue.num(sub.totalClasses.toDouble()),
                    CellValue.text(pctText),
                    CellValue.text(sub.status)
                )
            )
        }

        return buildWorksheetXml(rows, listOf(22.0, 34.0, 16.0, 14.0, 14.0, 18.0, 18.0, 18.0))
    }

    private fun buildRecordsSheetXml(records: List<AttendanceRecordDto>): String {
        val rows = mutableListOf<List<CellValue>>()
        rows.add(
            listOf(
                CellValue.header("Date"),
                CellValue.header("Subject Code"),
                CellValue.header("Subject Name"),
                CellValue.header("Subject Type"),
                CellValue.header("Class #"),
                CellValue.header("Classes Counted"),
                CellValue.header("Status")
            )
        )

        for (rec in records) {
            rows.add(
                listOf(
                    CellValue.text(rec.date),
                    CellValue.text(rec.subject?.subjectCode ?: ""),
                    CellValue.text(rec.subject?.subjectName ?: "Subject"),
                    CellValue.text(rec.subject?.subjectType ?: ""),
                    CellValue.num(rec.classNumber.toDouble()),
                    CellValue.num(rec.classCount.toDouble()),
                    CellValue.text(rec.status)
                )
            )
        }

        return buildWorksheetXml(rows, listOf(14.0, 16.0, 34.0, 14.0, 10.0, 16.0, 14.0))
    }

    private fun buildWorksheetXml(rows: List<List<CellValue>>, colWidths: List<Double>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("<cols>")
        colWidths.forEachIndexed { idx, width ->
            val colIdx = idx + 1
            sb.append("""<col min="$colIdx" max="$colIdx" width="$width" customWidth="1"/>""")
        }
        sb.append("</cols>")
        sb.append("<sheetData>")

        rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 1
            sb.append("""<row r="$rowNum">""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${colLetter(cIdx)}$rowNum"
                when (cell.type) {
                    CellType.NUMBER -> {
                        sb.append("""<c r="$ref" t="n"><v>${cell.text}</v></c>""")
                    }
                    CellType.HEADER -> {
                        sb.append("""<c r="$ref" t="inlineStr" s="1"><is><t>${escapeXml(cell.text)}</t></is></c>""")
                    }
                    CellType.TEXT -> {
                        sb.append("""<c r="$ref" t="inlineStr"><is><t>${escapeXml(cell.text)}</t></is></c>""")
                    }
                }
            }
            sb.append("</row>")
        }

        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colLetter(zeroBasedIndex: Int): String {
        var n = zeroBasedIndex + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            if (ch.code < 0x20 && ch != '\t' && ch != '\n' && ch != '\r') continue
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private enum class CellType { TEXT, HEADER, NUMBER }

    private data class CellValue(val text: String, val type: CellType) {
        companion object {
            fun text(v: String) = CellValue(v, CellType.TEXT)
            fun header(v: String) = CellValue(v, CellType.HEADER)
            fun num(v: Double): CellValue {
                val formatted = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
                return CellValue(formatted, CellType.NUMBER)
            }
        }
    }

    private const val CONTENT_TYPES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private const val WORKBOOK_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Summary" sheetId="1" r:id="rId1"/>
    <sheet name="Attendance Log" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private const val WORKBOOK_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private const val STYLES_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF1E3A8A"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFDBEAFE"/></patternFill></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
}
