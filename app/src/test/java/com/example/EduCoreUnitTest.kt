package com.example

import com.example.data.model.AccountStatus
import com.example.data.model.AppSettings
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.GradeEntry
import com.example.data.model.GradeType
import com.example.data.model.UserRole
import androidx.credentials.exceptions.NoCredentialException
import com.example.data.remote.EduCoreRepository
import com.example.data.remote.toTurkishErrorMessage
import com.example.data.util.GradeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EduCoreUnitTest {

    @Test
    fun weightedAverage_calculatesCorrectlyAcrossSubjectsAndHours() {
        val grades = listOf(
            GradeEntry(subjectName = "Matematik", gradeType = GradeType.WRITTEN.name, score = 100.0, weightPercent = 50.0, weeklyHours = 6L),
            GradeEntry(subjectName = "Matematik", gradeType = GradeType.ORAL.name, score = 80.0, weightPercent = 50.0, weeklyHours = 6L),
            GradeEntry(subjectName = "Tarih", gradeType = GradeType.WRITTEN.name, score = 60.0, weightPercent = 100.0, weeklyHours = 2L),
        )
        val subjects = GradeCalculator.computeSubjectAverages(grades)
        val mat = subjects.first { it.subjectName == "Matematik" }
        assertEquals(90.0, mat.weightedAverage, 0.01)

        // (90 * 6 + 60 * 2) / 8 = 660 / 8 = 82.5
        val termAvg = GradeCalculator.computeWeightedTermAverage(grades)
        assertEquals(82.5, termAvg, 0.01)
    }

    @Test
    fun attendanceSummary_totalsExcusedUnexcusedAndLate() {
        val records = listOf(
            AttendanceRecord(status = AttendanceStatus.EXCUSED.name, durationDays = 1.5),
            AttendanceRecord(status = AttendanceStatus.UNEXCUSED.name, durationDays = 0.5),
            AttendanceRecord(status = AttendanceStatus.LATE.name, durationDays = 0.5),
        )
        val summary = GradeCalculator.computeAttendanceSummary(records)
        assertEquals(1.5, summary.excusedDays, 0.01)
        assertEquals(0.5, summary.unexcusedDays, 0.01)
        assertEquals(1, summary.lateCount)
        assertEquals(2.0, summary.totalDays, 0.01)
    }

    @Test
    fun enumParsing_fallsBackSafelyOnUnknownValues() {
        assertEquals(UserRole.STUDENT, UserRole.fromRaw("UNKNOWN_ROLE"))
        assertEquals(AccountStatus.ACTIVE, AccountStatus.fromRaw(null))
        assertEquals(GradeType.WRITTEN, GradeType.fromRaw("INVALID"))
        assertEquals(50.0, GradeCalculator.weightForType(GradeType.WRITTEN, AppSettings()), 0.01)
    }

    @Test
    fun errorMessageMapper_returnsTurkishForNetworkErrors() {
        val msg = toTurkishErrorMessage(RuntimeException("Device is offline due to network loss"))
        assertTrue(msg.contains("İnternet", ignoreCase = true))
    }

    @Test
    fun normalizeUsername_convertsTurkishCharactersAndKeepsDots() {
        assertEquals("aysegul.ozer", EduCoreRepository.normalizeUsername("Ayşegül.Özer"))
        assertEquals("isil_cagri-12", EduCoreRepository.normalizeUsername("Işıl_Çağrı-12"))
        assertEquals("ali.demir", EduCoreRepository.normalizeUsername("  Ali.Demir! "))
    }

    @Test
    fun errorMessageMapper_explainsSha1OnNoCredentialException() {
        val msg = toTurkishErrorMessage(NoCredentialException("No credentials available"))
        assertTrue(msg.contains("SHA-1", ignoreCase = true))
    }
}
