package com.attendease

import com.attendease.utils.AttendanceCalculatorHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceCalculatorHelperTest {

    @Test
    fun `zero classes returns null percentage and 1 class needed`() {
        val result = AttendanceCalculatorHelper.calculate(present = 0, total = 0, targetPercent = 75)
        assertNull(result.currentPercentage)
        assertEquals(1, result.classesNeeded)
        assertEquals(0, result.canMiss)
        assertFalse(result.isTargetAchieved)
    }

    @Test
    fun `below target calculates exact consecutive classes required`() {
        // 5/10 = 50%, target 75% -> need 10 consecutive (15/20 = 75%)
        val result = AttendanceCalculatorHelper.calculate(present = 5, total = 10, targetPercent = 75)
        assertEquals(50.0, result.currentPercentage!!, 0.01)
        assertEquals(10, result.classesNeeded)
        assertEquals(0, result.canMiss)
        assertFalse(result.isTargetAchieved)
        assertTrue(result.isTargetReachable)
    }

    @Test
    fun `above target calculates maximum missable classes`() {
        // 9/10 = 90%, target 75% -> can miss 2 (9/12 = 75%)
        val result = AttendanceCalculatorHelper.calculate(present = 9, total = 10, targetPercent = 75)
        assertEquals(90.0, result.currentPercentage!!, 0.01)
        assertEquals(0, result.classesNeeded)
        assertEquals(2, result.canMiss)
        assertTrue(result.isTargetAchieved)
    }

    @Test
    fun `100 percent target with absences is marked unreachable`() {
        val result = AttendanceCalculatorHelper.calculate(present = 9, total = 10, targetPercent = 100)
        assertFalse(result.isTargetAchieved)
        assertFalse(result.isTargetReachable)
        assertNull(result.classesNeeded)
    }
}
