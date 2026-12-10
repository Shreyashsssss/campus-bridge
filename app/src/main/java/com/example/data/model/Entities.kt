package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object UserRoles {
    const val STUDENT = "STUDENT"
    const val PARENT = "PARENT"
    const val MENTOR = "MENTOR"
    const val HOD = "HOD"
    const val ADMIN = "ADMIN"
}

object LeaveStatuses {
    const val PENDING_MENTOR = "PENDING_MENTOR"
    const val PENDING_HOD = "PENDING_HOD"
    const val APPROVED = "APPROVED"
    const val REJECTED_MENTOR = "REJECTED_MENTOR"
    const val REJECTED_HOD = "REJECTED_HOD"
}

object AttendanceMethods {
    const val FACULTY_ROLL_CALL = "FACULTY_ROLL_CALL"
    const val DIRECT_CHECKIN = "DIRECT_CHECKIN"
}

object CertificateVerificationStatuses {
    const val PENDING_VERIFICATION = "PENDING_VERIFICATION"
    const val VERIFIED = "VERIFIED"
    const val REJECTED = "REJECTED"
}

@Entity(
    tableName = "user_accounts",
    indices = [Index(value = ["loginId"], unique = true), Index(value = ["email"], unique = true)]
)
data class UserAccountEntity(
    @PrimaryKey val id: String,
    val loginId: String,
    val email: String,
    val password: String,
    val fullName: String,
    val role: String,
    val department: String,
    val phone: String
)

@Entity(tableName = "mentor_profiles")
data class MentorProfileEntity(
    @PrimaryKey val mentorId: String,
    val employeeCode: String,
    val designation: String,
    val specialization: String,
    val cabinNumber: String
)

@Entity(tableName = "student_profiles")
data class StudentProfileEntity(
    @PrimaryKey val studentId: String,
    val rollNumber: String,
    val semester: Int,
    val section: String,
    val batch: String,
    val cgpa: Double,
    val mentorId: String,
    val mentorNote: String,
    val academicStanding: String
)

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey val courseId: String,
    val code: String,
    val title: String,
    val credits: Int,
    val semester: Int,
    val department: String,
    val mentorId: String,
    val dayOfWeek: String,
    val timeSlot: String,
    val classroom: String
)

@Entity(tableName = "academic_marks")
data class AcademicMarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: String,
    val courseId: String,
    val internalScore: Int,
    val externalScore: Int,
    val maxScore: Int = 100,
    val grade: String
)

@Entity(tableName = "attendance_sessions")
data class AttendanceSessionEntity(
    @PrimaryKey val sessionId: String,
    val courseId: String,
    val mentorId: String,
    val classroom: String,
    val campusName: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Double,
    val secretSeed: String,
    val startedAt: Long,
    val expiresAt: Long,
    val isActive: Boolean
)

@Entity(
    tableName = "attendance_records",
    indices = [Index(value = ["sessionId", "studentId"], unique = true)]
)
data class AttendanceRecordEntity(
    @PrimaryKey(autoGenerate = true) val recordId: Long = 0,
    val sessionId: String,
    val studentId: String,
    val courseId: String,
    val status: String,
    val verificationMethod: String,
    val distanceMeters: Double,
    val capturedLat: Double,
    val capturedLng: Double,
    val verifiedAt: Long
)

@Entity(tableName = "leave_requests")
data class LeaveRequestEntity(
    @PrimaryKey(autoGenerate = true) val leaveId: Long = 0,
    val studentId: String,
    val mentorId: String,
    val leaveType: String,
    val startDate: String,
    val endDate: String,
    val reason: String,
    val status: String,
    val mentorRemark: String = "",
    val hodRemark: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "certificates")
data class CertificateEntity(
    @PrimaryKey val certificateId: String,
    val studentId: String,
    val title: String,
    val certificateCode: String,
    val category: String,
    val issuedDate: String,
    val status: String,
    val description: String
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val notificationId: Long = 0,
    val userId: String,
    val title: String,
    val message: String,
    val category: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "uploaded_certificates")
data class UploadedCertificateEntity(
    @PrimaryKey(autoGenerate = true) val uploadId: Long = 0,
    val studentId: String,
    val mentorId: String,
    val title: String,
    val certificateType: String, // "Participation" or "Achievement"
    val issuer: String,
    val eventDate: String,
    val localFilePath: String,
    val fileName: String,
    val mimeType: String,
    val status: String = CertificateVerificationStatuses.PENDING_VERIFICATION,
    val mentorRemark: String = "",
    val uploadedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null
)

@Entity(tableName = "student_extended_profiles")
data class StudentExtendedProfileEntity(
    @PrimaryKey val studentId: String,
    val dateOfBirth: String = "",
    val branch: String = "",
    val academicYear: String = "",
    val bloodGroup: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val localAddress: String = "",
    val permanentAddress: String = "",
    val fatherPhone: String = "",
    val motherPhone: String = "",
    val guardianPhone: String = "",
    val educationTenth: String = "",
    val educationTwelfth: String = "",
    val educationOther: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "semester_mark_sheets")
data class SemesterMarkSheetEntity(
    @PrimaryKey(autoGenerate = true) val sheetId: Long = 0,
    val studentId: String,
    val semesterNumber: Int,
    val sgpaOrPercentage: String,
    val academicYearLabel: String = "",
    val localFilePath: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val uploadedAt: Long = System.currentTimeMillis()
)

object StudyMaterialCategories {
    const val LECTURE_NOTES = "Lecture Notes"
    const val UPDATE = "Update"
    const val ASSIGNMENT = "Assignment"
    const val SYLLABUS = "Syllabus"

    val ALL = listOf(LECTURE_NOTES, UPDATE, ASSIGNMENT, SYLLABUS)
}

@Entity(tableName = "study_materials")
data class StudyMaterialEntity(
    @PrimaryKey(autoGenerate = true) val materialId: Long = 0,
    val department: String,
    val courseCode: String,
    val courseTitle: String,
    val title: String,
    val description: String,
    val category: String = StudyMaterialCategories.LECTURE_NOTES,
    val uploadedByUserId: String,
    val uploadedByName: String,
    val uploadedByRole: String,
    val localFilePath: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val isUpdated: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "assignments")
data class AssignmentEntity(
    @PrimaryKey(autoGenerate = true) val assignmentId: Long = 0,
    val department: String,
    val courseId: String,
    val courseCode: String,
    val courseTitle: String,
    val semester: Int,
    val title: String,
    val instructions: String,
    val dueDate: String,
    val maxMarks: Int = 20,
    val createdByUserId: String,
    val createdByName: String,
    val localFilePath: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "assignment_submissions",
    indices = [Index(value = ["assignmentId", "studentId"], unique = true)]
)
data class AssignmentSubmissionEntity(
    @PrimaryKey(autoGenerate = true) val submissionId: Long = 0,
    val assignmentId: Long,
    val studentId: String,
    val submissionNote: String = "",
    val localFilePath: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val status: String = "SUBMITTED",
    val awardedMarks: Int? = null,
    val mentorFeedback: String = "",
    val submittedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "hod_broadcasts")
data class HodBroadcastEntity(
    @PrimaryKey(autoGenerate = true) val broadcastId: Long = 0,
    val department: String,
    val senderName: String,
    val audienceLabel: String,
    val recipientCount: Int,
    val category: String,
    val title: String,
    val message: String,
    val sentAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "parent_profiles")
data class ParentProfileEntity(
    @PrimaryKey val parentId: String,
    val studentId: String,
    val relation: String // e.g., "Father", "Mother", "Guardian"
)

object RemarkCategories {
    const val ACADEMIC = "Academic"
    const val ATTENDANCE = "Attendance"
    const val CONDUCT = "Conduct"
    const val APPRECIATION = "Appreciation"

    val ALL = listOf(ACADEMIC, ATTENDANCE, CONDUCT, APPRECIATION)
}

@Entity(tableName = "student_remarks")
data class StudentRemarkEntity(
    @PrimaryKey(autoGenerate = true) val remarkId: Long = 0,
    val studentId: String,
    val authorId: String,
    val authorName: String,
    val authorRole: String,
    val category: String = RemarkCategories.ACADEMIC,
    val remarkText: String,
    val createdAt: Long = System.currentTimeMillis()
)

// Joined / Rich Domain Models
data class StudentWithMentorDetails(
    val studentId: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val department: String,
    val loginId: String,
    val rollNumber: String,
    val semester: Int,
    val section: String,
    val batch: String,
    val cgpa: Double,
    val mentorId: String,
    val mentorName: String,
    val mentorEmail: String,
    val mentorDesignation: String,
    val mentorCabin: String,
    val mentorNote: String,
    val academicStanding: String
)

data class MentorSummary(
    val mentorId: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val department: String,
    val loginId: String,
    val employeeCode: String,
    val designation: String,
    val specialization: String,
    val cabinNumber: String
)

data class AcademicMarkWithCourse(
    val markId: Long,
    val studentId: String,
    val courseId: String,
    val courseCode: String,
    val courseTitle: String,
    val credits: Int,
    val internalScore: Int,
    val externalScore: Int,
    val maxScore: Int,
    val grade: String
)

data class AttendanceRecordWithCourse(
    val recordId: Long,
    val sessionId: String,
    val studentId: String,
    val studentName: String,
    val rollNumber: String,
    val courseId: String,
    val courseCode: String,
    val courseTitle: String,
    val classroom: String,
    val status: String,
    val verificationMethod: String,
    val distanceMeters: Double,
    val capturedLat: Double,
    val capturedLng: Double,
    val verifiedAt: Long
)

data class ActiveSessionWithCourse(
    val sessionId: String,
    val courseId: String,
    val courseCode: String,
    val courseTitle: String,
    val mentorId: String,
    val mentorName: String,
    val classroom: String,
    val campusName: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Double,
    val secretSeed: String,
    val startedAt: Long,
    val expiresAt: Long,
    val isActive: Boolean
)

data class LeaveRequestWithNames(
    val leaveId: Long,
    val studentId: String,
    val studentName: String,
    val studentRollNumber: String,
    val studentSection: String,
    val mentorId: String,
    val mentorName: String,
    val leaveType: String,
    val startDate: String,
    val endDate: String,
    val reason: String,
    val status: String,
    val mentorRemark: String,
    val hodRemark: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class SubjectAttendanceSummary(
    val courseId: String,
    val courseCode: String,
    val courseTitle: String,
    val attendedClasses: Int,
    val totalSessions: Int,
    val percentage: Double
)

data class UploadedCertificateWithStudent(
    val uploadId: Long,
    val studentId: String,
    val studentName: String,
    val studentRollNumber: String,
    val studentSection: String,
    val mentorId: String,
    val mentorName: String,
    val title: String,
    val certificateType: String,
    val issuer: String,
    val eventDate: String,
    val localFilePath: String,
    val fileName: String,
    val mimeType: String,
    val status: String,
    val mentorRemark: String,
    val uploadedAt: Long,
    val reviewedAt: Long?
)

data class ProfileCompletionItem(
    val key: String,
    val label: String,
    val isCompleted: Boolean
)

data class StudentProfileCompletion(
    val items: List<ProfileCompletionItem>
) {
    val completedCount: Int get() = items.count { it.isCompleted }
    val totalCount: Int get() = items.size
    val progressFraction: Float
        get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
    val percentage: Int get() = kotlin.math.round(progressFraction * 100f).toInt()
    val missingItems: List<ProfileCompletionItem> get() = items.filter { !it.isCompleted }
    val isComplete: Boolean get() = totalCount > 0 && completedCount == totalCount
}

fun computeStudentProfileCompletion(
    fullName: String,
    email: String,
    studentPhone: String,
    extended: StudentExtendedProfileEntity?,
    markSheets: List<SemesterMarkSheetEntity>
): StudentProfileCompletion {
    val items = listOf(
        ProfileCompletionItem("name", "Full Name", fullName.isNotBlank()),
        ProfileCompletionItem("dob", "Date of Birth", !extended?.dateOfBirth.isNullOrBlank()),
        ProfileCompletionItem("email", "Email ID", email.isNotBlank()),
        ProfileCompletionItem("branch", "Branch", !extended?.branch.isNullOrBlank()),
        ProfileCompletionItem("year", "Year", !extended?.academicYear.isNullOrBlank()),
        ProfileCompletionItem("blood_group", "Blood Group", !extended?.bloodGroup.isNullOrBlank()),
        ProfileCompletionItem("father_name", "Father's Name", !extended?.fatherName.isNullOrBlank()),
        ProfileCompletionItem("mother_name", "Mother's Name", !extended?.motherName.isNullOrBlank()),
        ProfileCompletionItem("local_address", "Local Address", !extended?.localAddress.isNullOrBlank()),
        ProfileCompletionItem("permanent_address", "Permanent Address", !extended?.permanentAddress.isNullOrBlank()),
        ProfileCompletionItem("father_phone", "Father's Contact", !extended?.fatherPhone.isNullOrBlank()),
        ProfileCompletionItem("mother_phone", "Mother's Contact", !extended?.motherPhone.isNullOrBlank()),
        ProfileCompletionItem("guardian_phone", "Guardian's Contact", !extended?.guardianPhone.isNullOrBlank()),
        ProfileCompletionItem("student_phone", "Student Contact", studentPhone.isNotBlank()),
        ProfileCompletionItem(
            "education",
            "Education Details",
            !extended?.educationTenth.isNullOrBlank() ||
                !extended?.educationTwelfth.isNullOrBlank() ||
                !extended?.educationOther.isNullOrBlank()
        ),
        ProfileCompletionItem("mark_sheets", "Semester Mark Sheets", markSheets.isNotEmpty())
    )
    return StudentProfileCompletion(items)
}

object FeeCategories {
    const val COLLEGE = "COLLEGE"
    const val BUS = "BUS"
    const val EXAM = "EXAM"
    const val LIBRARY = "LIBRARY"
    const val LAB = "LAB"
    const val HOSTEL_MISC = "HOSTEL_MISC"
}

object ScholarshipStatuses {
    const val DISBURSED = "DISBURSED"
    const val APPROVED = "APPROVED"
    const val UNDER_VERIFICATION = "UNDER_VERIFICATION"
}

@Entity(tableName = "student_fee_items")
data class StudentFeeItemEntity(
    @PrimaryKey(autoGenerate = true) val feeId: Long = 0,
    val studentId: String,
    val categoryKey: String,
    val categoryTitle: String,
    val academicYear: String,
    val totalAmount: Int,
    val paidAmount: Int,
    val scholarshipApplied: Int = 0,
    val dueDate: String,
    val receiptNumber: String = "",
    val lastPaidDate: String = ""
) {
    val pendingAmount: Int
        get() = (totalAmount - paidAmount - scholarshipApplied).coerceAtLeast(0)

    val isFullySettled: Boolean
        get() = pendingAmount == 0
}

@Entity(tableName = "scholarship_updates")
data class ScholarshipUpdateEntity(
    @PrimaryKey(autoGenerate = true) val scholarshipId: Long = 0,
    val studentId: String,
    val schemeName: String,
    val provider: String,
    val academicYear: String,
    val sanctionedAmount: Int,
    val disbursedAmount: Int,
    val status: String,
    val applicationNo: String,
    val updatedDate: String,
    val remark: String
)

object SystemEventCategories {
    const val ERROR = "ERROR"
    const val BUG = "BUG"
    const val SECURITY = "SECURITY"
    const val PERFORMANCE = "PERFORMANCE"
    const val INTEGRATION = "INTEGRATION"
}

object SystemEventSeverities {
    const val CRITICAL = "CRITICAL"
    const val HIGH = "HIGH"
    const val MEDIUM = "MEDIUM"
    const val LOW = "LOW"
}

object SystemEventStatuses {
    const val OPEN = "OPEN"
    const val INVESTIGATING = "INVESTIGATING"
    const val RESOLVED = "RESOLVED"
}

@Entity(tableName = "admin_system_events")
data class AdminSystemEventEntity(
    @PrimaryKey(autoGenerate = true) val eventId: Long = 0,
    val category: String,
    val severity: String,
    val module: String,
    val title: String,
    val details: String,
    val affectedComponent: String,
    val status: String = SystemEventStatuses.OPEN,
    val occurrenceCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null
)

data class AdminSystemTelemetrySnapshot(
    val totalUsers: Int = 0,
    val studentCount: Int = 0,
    val parentCount: Int = 0,
    val mentorCount: Int = 0,
    val hodCount: Int = 0,
    val adminCount: Int = 0,
    val totalAttendanceSessions: Int = 0,
    val activeAttendanceSessions: Int = 0,
    val totalAttendanceRecords: Int = 0,
    val pendingLeavesCount: Int = 0,
    val totalLeavesCount: Int = 0,
    val pendingCertificatesCount: Int = 0,
    val totalCertificatesCount: Int = 0,
    val studyMaterialsCount: Int = 0,
    val assignmentsCount: Int = 0,
    val feeLedgersWithDueCount: Int = 0,
    val totalFeeDueInr: Int = 0,
    val incompleteProfilesCount: Int = 0,
    val lastAuditTimestampMs: Long? = null
)


