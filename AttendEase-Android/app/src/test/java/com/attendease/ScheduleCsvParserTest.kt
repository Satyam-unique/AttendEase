package com.attendease

import com.attendease.utils.ScheduleCsvParser
import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleCsvParserTest {

    @Test
    fun `parses CSV schedule rows and normalizes times and session types`() {
        val csv = """
            day,startTime,endTime,subjectCode,subjectName,sessionType,room,faculty
            Monday,9:30,11:10,bec-261,Microprocessor and Applications,Practical,Lab,NM
            Tuesday,11:10,12:00,BEC-262,Analog Integrated Circuits,Lecture,L-220,VK
        """.trimIndent()

        val slots = ScheduleCsvParser.parse(csv)
        assertEquals(2, slots.size)
        assertEquals("Monday", slots[0].day)
        assertEquals("09:30", slots[0].startTime)
        assertEquals("11:10", slots[0].endTime)
        assertEquals("BEC-261", slots[0].subjectCode)
        assertEquals("Practical", slots[0].sessionType)
        assertEquals("Lecture", slots[1].sessionType)
    }

    @Test
    fun `parses JSON schedule array`() {
        val json = """
            [
              {
                "day": "Thursday",
                "startTime": "14:20",
                "endTime": "15:10",
                "subjectCode": "BEC-259",
                "subjectName": "Electromagnetic Field Theory",
                "sessionType": "Tutorial",
                "room": "ECE-112",
                "faculty": "GDB"
              }
            ]
        """.trimIndent()

        val slots = ScheduleCsvParser.parse(json)
        assertEquals(1, slots.size)
        assertEquals("Thursday", slots[0].day)
        assertEquals("Tutorial", slots[0].sessionType)
        assertEquals("ECE-112", slots[0].room)
    }
}
