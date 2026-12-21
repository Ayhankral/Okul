package com.example.data.util

import com.example.data.model.AppSettings
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.GradeEntry
import com.example.data.model.GradeType

data class SubjectAverage(
    val subjectName: String,
    val weeklyHours: Long,
    val weightedAverage: Double,
    val entryCount: Int,
)

data class AttendanceSummary(
    val excusedDays: Double,
    val unexcusedDays: Double,
    val lateCount: Int,
    val totalDays: Double,
)

object GradeCalculator {
    fun weightForType(type: GradeType, settings: AppSettings): Double = when (type) {
        GradeType.WRITTEN -> settings.writtenWeight
        GradeType.ORAL -> settings.oralWeight
        GradeType.PRACTICAL -> settings.practicalWeight
        GradeType.PROJECT -> settings.projectWeight
    }

    fun computeSubjectAverages(grades: List<GradeEntry>): List<SubjectAverage> {
        if (grades.isEmpty()) return emptyList()
        return grades.groupBy { it.subjectName }
            .map { (subject, items) ->
                val totalWeight = items.sumOf { if (it.weightPercent > 0.0) it.weightPercent else 1.0 }
                val weightedSum = items.sumOf {
                    val w = if (it.weightPercent > 0.0) it.weightPercent else 1.0
                    it.score * w
                }
                val avg = if (totalWeight > 0.0) weightedSum / totalWeight else 0.0
                val hours = items.maxOfOrNull { it.weeklyHours.coerceAtLeast(1L) } ?: 1L
                SubjectAverage(
                    subjectName = subject,
                    weeklyHours = hours,
                    weightedAverage = ((avg * 100.0).toInt() / 100.0),
                    entryCount = items.size
                )
            }
            .sortedBy { it.subjectName }
    }

    fun computeWeightedTermAverage(grades: List<GradeEntry>): Double {
        val subjects = computeSubjectAverages(grades)
        if (subjects.isEmpty()) return 0.0
        val totalHours = subjects.sumOf { it.weeklyHours }.toDouble()
        if (totalHours <= 0.0) return subjects.map { it.weightedAverage }.average()
        val sum = subjects.sumOf { it.weightedAverage * it.weeklyHours.toDouble() }
        return ((sum / totalHours) * 100.0).toInt() / 100.0
    }

    fun computeAttendanceSummary(records: List<AttendanceRecord>): AttendanceSummary {
        var excused = 0.0
        var unexcused = 0.0
        var late = 0
        for (record in records) {
            when (record.statusEnum) {
                AttendanceStatus.EXCUSED -> excused += record.durationDays
                AttendanceStatus.UNEXCUSED -> unexcused += record.durationDays
                AttendanceStatus.LATE -> late += 1
            }
        }
        return AttendanceSummary(
            excusedDays = excused,
            unexcusedDays = unexcused,
            lateCount = late,
            totalDays = excused + unexcused
        )
    }
}
