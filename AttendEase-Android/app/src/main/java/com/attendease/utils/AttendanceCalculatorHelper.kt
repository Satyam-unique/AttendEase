package com.attendease.utils

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

data class CalculatorResult(
    val currentPercentage: Double?,
    val targetPercentage: Int,
    val classesNeeded: Int?,
    val canMiss: Int,
    val isTargetAchieved: Boolean,
    val isTargetReachable: Boolean
)

object AttendanceCalculatorHelper {

    fun calculate(present: Int, total: Int, targetPercent: Int): CalculatorResult {
        val p = max(0, present)
        val t = max(0, total)
        val target = targetPercent.coerceIn(1, 100)

        if (t == 0) {
            return CalculatorResult(
                currentPercentage = null,
                targetPercentage = target,
                classesNeeded = 1,
                canMiss = 0,
                isTargetAchieved = false,
                isTargetReachable = true
            )
        }

        val currentPct = (p.toDouble() / t.toDouble()) * 100.0
        val achieved = 100 * p >= target * t

        return if (achieved) {
            val missable = floor((100.0 * p - target * t) / target.toDouble()).toInt().coerceAtLeast(0)
            CalculatorResult(
                currentPercentage = currentPct,
                targetPercentage = target,
                classesNeeded = 0,
                canMiss = missable,
                isTargetAchieved = true,
                isTargetReachable = true
            )
        } else if (target >= 100) {
            CalculatorResult(
                currentPercentage = currentPct,
                targetPercentage = target,
                classesNeeded = null,
                canMiss = 0,
                isTargetAchieved = false,
                isTargetReachable = false
            )
        } else {
            // x = ceil((R*T - P) / (1 - R))
            val r = target / 100.0
            val needed = ceil((r * t - p) / (1.0 - r)).toInt().coerceAtLeast(1)
            CalculatorResult(
                currentPercentage = currentPct,
                targetPercentage = target,
                classesNeeded = needed,
                canMiss = 0,
                isTargetAchieved = false,
                isTargetReachable = true
            )
        }
    }
}
