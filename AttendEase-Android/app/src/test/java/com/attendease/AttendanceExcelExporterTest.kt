package com.attendease

import com.attendease.data.models.AttendanceRecordDto
import com.attendease.data.models.CalculatorMetricsDto
import com.attendease.data.models.DashboardData
import com.attendease.data.models.OverallStatsDto
import com.attendease.data.models.SemesterDto
import com.attendease.data.models.SubjectDashboardCardDto
import com.attendease.data.models.SubjectSummaryDto
import com.attendease.data.models.UserDto
import com.attendease.utils.AttendanceExcelExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.xml.sax.InputSource
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class AttendanceExcelExporterTest {

    @Test
    fun `writeWorkbook produces valid OOXML zip entries and well-formed XML`() {
        val metrics = CalculatorMetricsDto(
            currentPercentage = 80.0,
            targetPercentage = 75,
            classesNeeded = 0,
            canMiss = 1,
            isTargetAchieved = true,
            isTargetReachable = true
        )
        val user = UserDto(
            _id = "u1",
            name = "Satyam & Co",
            email = "satyam@example.com",
            studentId = "ECE-2026-01",
            college = "M.M.M. University <Gorakhpur>",
            course = "B.Tech Electronics & Comm.",
            attendanceTarget = 75
        )
        val semester = SemesterDto(
            _id = "sem1",
            userId = "u1",
            semesterNumber = 4,
            academicYear = "2026-27",
            isActive = true,
            subjectCount = 1
        )
        val subjectCard = SubjectDashboardCardDto(
            _id = "sub1",
            userId = "u1",
            semesterId = "sem1",
            subjectName = "Signals & Systems",
            subjectCode = "BEC-260",
            subjectType = "Practical",
            presentClasses = 4,
            absentClasses = 1,
            totalClasses = 5,
            attendancePercentage = 80.0,
            status = "Satisfactory",
            calculator = metrics
        )
        val dashboard = DashboardData(
            user = user,
            activeSemester = semester,
            overall = OverallStatsDto(
                presentClasses = 4,
                absentClasses = 1,
                totalClasses = 5,
                attendancePercentage = 80.0,
                status = "Satisfactory",
                calculator = metrics
            ),
            subjects = listOf(subjectCard),
            warnings = emptyList()
        )
        val records = listOf(
            AttendanceRecordDto(
                _id = "att1",
                userId = "u1",
                semesterId = "sem1",
                subjectId = "sub1",
                subject = SubjectSummaryDto(
                    _id = "sub1",
                    subjectName = "Signals & Systems",
                    subjectCode = "BEC-260",
                    subjectType = "Practical"
                ),
                date = "2026-12-24",
                classNumber = 1,
                classCount = 2,
                status = "Present"
            ),
            AttendanceRecordDto(
                _id = "att2",
                userId = "u1",
                semesterId = "sem1",
                subjectId = "sub1",
                subject = SubjectSummaryDto(
                    _id = "sub1",
                    subjectName = "Signals & Systems",
                    subjectCode = "BEC-260",
                    subjectType = "Practical"
                ),
                date = "2026-12-23",
                classNumber = 1,
                classCount = 1,
                status = "Cancelled"
            )
        )

        val baos = ByteArrayOutputStream()
        AttendanceExcelExporter.writeWorkbook(baos, dashboard, records)

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(StandardCharsets.UTF_8)
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val expectedEntries = setOf(
            "[Content_Types].xml",
            "_rels/.rels",
            "xl/workbook.xml",
            "xl/_rels/workbook.xml.rels",
            "xl/styles.xml",
            "xl/worksheets/sheet1.xml",
            "xl/worksheets/sheet2.xml"
        )
        assertEquals(expectedEntries, entries.keys)

        val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val builder = dbf.newDocumentBuilder()
        entries.values.forEach { xml ->
            builder.parse(InputSource(StringReader(xml)))
        }

        val sheet1 = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet1.contains("Satyam &amp; Co"))
        assertTrue(sheet1.contains("M.M.M. University &lt;Gorakhpur&gt;"))
        assertTrue(sheet1.contains("Signals &amp; Systems"))

        val sheet2 = entries.getValue("xl/worksheets/sheet2.xml")
        assertTrue(sheet2.contains("2026-12-24"))
        assertTrue(sheet2.contains("<v>2</v>"))
        assertTrue(sheet2.contains("Present"))
        assertTrue(sheet2.contains("Cancelled"))
    }
}
