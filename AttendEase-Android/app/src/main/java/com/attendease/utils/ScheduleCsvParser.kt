package com.attendease.utils

import com.attendease.data.models.ImportScheduleSlotRequest
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object ScheduleCsvParser {

    private val gson = Gson()

    fun parse(rawContent: String): List<ImportScheduleSlotRequest> {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("Schedule file is empty.")
        }
        return if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            parseJson(trimmed)
        } else {
            parseCsv(trimmed)
        }
    }

    private fun parseJson(jsonText: String): List<ImportScheduleSlotRequest> {
        return try {
            if (jsonText.startsWith("[")) {
                val listType = object : TypeToken<List<ImportScheduleSlotRequest>>() {}.type
                val list: List<ImportScheduleSlotRequest> = gson.fromJson(jsonText, listType)
                list.map { normalizeSlot(it) }
            } else {
                val obj = gson.fromJson(jsonText, JsonScheduleWrapper::class.java)
                (obj.slots ?: emptyList()).map { normalizeSlot(it) }
            }
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid JSON schedule format: ${e.message}")
        }
    }

    private fun parseCsv(csvText: String): List<ImportScheduleSlotRequest> {
        val lines = csvText
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (lines.isEmpty()) {
            throw IllegalArgumentException("CSV file has no rows.")
        }

        val firstCells = splitCsvLine(lines.first()).map { it.lowercase() }
        val hasHeader = firstCells.any {
            it == "day" || it == "dayofweek" || it == "starttime" || it == "subjectcode"
        }

        val colMap = if (hasHeader) {
            firstCells.withIndex().associate { (idx, name) -> name to idx }
        } else {
            emptyMap()
        }

        val dataLines = if (hasHeader) lines.drop(1) else lines
        if (dataLines.isEmpty()) {
            throw IllegalArgumentException("CSV file contains header only and no class rows.")
        }

        val result = mutableListOf<ImportScheduleSlotRequest>()
        for ((index, line) in dataLines.withIndex()) {
            val cells = splitCsvLine(line)
            if (cells.size < 4) {
                throw IllegalArgumentException("Row ${index + 1} needs at least day, startTime, endTime, and subjectCode.")
            }

            fun col(name: String, fallbackIdx: Int): String {
                val idx = colMap[name.lowercase()] ?: fallbackIdx
                return if (idx in cells.indices) cells[idx].trim() else ""
            }

            val day = col("day", 0).ifEmpty { col("dayofweek", 0) }
            val startTime = normalizeTime(col("startTime", 1))
            val endTime = normalizeTime(col("endTime", 2))
            val subjectCode = col("subjectCode", 3).uppercase()
            val subjectName = col("subjectName", 4).ifEmpty { subjectCode }
            val sessionType = normalizeSessionType(col("sessionType", 5))
            val room = col("room", 6)
            val faculty = col("faculty", 7)

            result.add(
                normalizeSlot(
                    ImportScheduleSlotRequest(
                        day = day,
                        startTime = startTime,
                        endTime = endTime,
                        subjectCode = subjectCode,
                        subjectName = subjectName,
                        sessionType = sessionType,
                        room = room,
                        faculty = faculty
                    )
                )
            )
        }
        return result
    }

    private fun normalizeSlot(slot: ImportScheduleSlotRequest): ImportScheduleSlotRequest {
        val normalizedStart = normalizeTime(slot.startTime)
        val normalizedEnd = normalizeTime(slot.endTime)
        if (!Regex("^\\d{2}:\\d{2}$").matches(normalizedStart) ||
            !Regex("^\\d{2}:\\d{2}$").matches(normalizedEnd)
        ) {
            throw IllegalArgumentException("Invalid time format '${slot.startTime}-${slot.endTime}'. Use HH:mm.")
        }
        if (slot.day.isBlank() || slot.subjectCode.isBlank()) {
            throw IllegalArgumentException("Each row must include day and subjectCode.")
        }
        return slot.copy(
            day = slot.day.trim(),
            startTime = normalizedStart,
            endTime = normalizedEnd,
            subjectCode = slot.subjectCode.trim().uppercase(),
            subjectName = slot.subjectName.trim().ifEmpty { slot.subjectCode.trim().uppercase() },
            sessionType = normalizeSessionType(slot.sessionType),
            room = slot.room.trim(),
            faculty = slot.faculty.trim()
        )
    }

    private fun normalizeTime(raw: String): String {
        val cleaned = raw.trim()
        val match = Regex("^(\\d{1,2}):(\\d{2})$").find(cleaned) ?: return cleaned
        val hour = match.groupValues[1].toIntOrNull() ?: return cleaned
        val minute = match.groupValues[2]
        return String.format("%02d:%s", hour, minute)
    }

    private fun normalizeSessionType(raw: String): String {
        return when (raw.trim().lowercase()) {
            "p", "practical", "lab" -> "Practical"
            "t", "tutorial" -> "Tutorial"
            else -> "Lecture"
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
        }
        out.add(sb.toString())
        return out
    }

    private data class JsonScheduleWrapper(
        val slots: List<ImportScheduleSlotRequest>? = null
    )
}
