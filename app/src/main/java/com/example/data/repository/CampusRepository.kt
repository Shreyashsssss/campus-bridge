package com.example.data.repository

import com.example.data.local.CampusDao
import com.example.data.local.CampusSeedData
import com.example.data.model.AcademicMarkWithCourse
import com.example.data.model.ActiveSessionWithCourse
import com.example.data.model.AssignmentEntity
import com.example.data.model.AssignmentSubmissionEntity
import com.example.data.model.AttendanceMethods
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.AttendanceRecordWithCourse
import com.example.data.model.AttendanceSessionEntity
import com.example.data.model.CertificateEntity
import com.example.data.model.CertificateVerificationStatuses
import com.example.data.model.CourseEntity
import com.example.data.model.HodBroadcastEntity
import com.example.data.model.LeaveRequestEntity
import com.example.data.model.LeaveRequestWithNames
import com.example.data.model.LeaveStatuses
import com.example.data.model.MentorSummary
import com.example.data.model.NotificationEntity
import com.example.data.model.ParentProfileEntity
import com.example.data.model.RemarkCategories
import com.example.data.model.SemesterMarkSheetEntity
import com.example.data.model.StudentExtendedProfileEntity
import com.example.data.model.StudentRemarkEntity
import com.example.data.model.StudentWithMentorDetails
import com.example.data.model.StudyMaterialCategories
import com.example.data.model.StudyMaterialEntity
import com.example.data.model.UploadedCertificateEntity
import com.example.data.model.UploadedCertificateWithStudent
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRoles
import com.example.data.model.computeStudentProfileCompletion
import com.example.domain.AttendanceSecurityEngine
import com.example.domain.TokenValidationResult
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

sealed interface AttendanceCheckInOutcome {
    data class Verified(
        val sessionId: String,
        val courseCode: String,
        val courseTitle: String,
        val classroom: String,
        val distanceMeters: Double,
        val verifiedAt: Long
    ) : AttendanceCheckInOutcome

    data class Rejected(val stage: String, val reason: String) : AttendanceCheckInOutcome
}

class CampusRepository(private val dao: CampusDao) {

    suspend fun ensureSeeded() {
        CampusSeedData.seedIfEmpty(dao)
    }

    // Auth
    suspend fun authenticate(identifier: String, password: String): UserAccountEntity? =
        dao.authenticate(identifier.trim(), password.trim())

    fun observeUserById(userId: String): Flow<UserAccountEntity?> = dao.observeUserById(userId)

    fun observeAllUsers(): Flow<List<UserAccountEntity>> = dao.observeAllUsers()

    // Student data
    fun observeStudentDetails(studentId: String): Flow<StudentWithMentorDetails?> =
        dao.observeStudentDetails(studentId)

    fun observeStudentMarks(studentId: String): Flow<List<AcademicMarkWithCourse>> =
        dao.observeStudentMarks(studentId)

    fun observeStudentAttendance(studentId: String): Flow<List<AttendanceRecordWithCourse>> =
        dao.observeStudentAttendanceRecords(studentId)

    fun observeStudentLeaves(studentId: String): Flow<List<LeaveRequestWithNames>> =
        dao.observeStudentLeaves(studentId)

    fun observeStudentCertificates(studentId: String): Flow<List<CertificateEntity>> =
        dao.observeStudentCertificates(studentId)

    fun observeStudentUploadedCertificates(studentId: String): Flow<List<UploadedCertificateEntity>> =
        dao.observeStudentUploadedCertificates(studentId)

    fun observeStudentExtendedProfile(studentId: String): Flow<StudentExtendedProfileEntity?> =
        dao.observeStudentExtendedProfile(studentId)

    fun observeStudentSemesterMarkSheets(studentId: String): Flow<List<SemesterMarkSheetEntity>> =
        dao.observeStudentSemesterMarkSheets(studentId)

    fun observeNotifications(userId: String): Flow<List<NotificationEntity>> =
        dao.observeUserNotifications(userId)

    suspend fun markAllNotificationsRead(userId: String) = dao.markAllNotificationsRead(userId)

    // Parent & Student Remarks data
    fun observeParentProfile(parentId: String): Flow<ParentProfileEntity?> =
        dao.observeParentProfile(parentId)

    fun observeStudentRemarks(studentId: String): Flow<List<StudentRemarkEntity>> =
        dao.observeStudentRemarks(studentId)

    // Mentor data
    fun observeStudentsByMentor(mentorId: String): Flow<List<StudentWithMentorDetails>> =
        dao.observeStudentsByMentor(mentorId)

    fun observeMentorCourses(mentorId: String): Flow<List<CourseEntity>> =
        dao.observeMentorCourses(mentorId)

    fun observeMentorLeaves(mentorId: String): Flow<List<LeaveRequestWithNames>> =
        dao.observeMentorLeaves(mentorId)

    fun observeMentorUploadedCertificates(mentorId: String): Flow<List<UploadedCertificateWithStudent>> =
        dao.observeMentorUploadedCertificates(mentorId)

    // HOD & Shared Department data
    fun observeDepartmentStudents(department: String): Flow<List<StudentWithMentorDetails>> =
        dao.observeDepartmentStudents(department)

    fun observeDepartmentMentors(department: String): Flow<List<MentorSummary>> =
        dao.observeDepartmentMentors(department)

    fun observeDepartmentCourses(department: String): Flow<List<CourseEntity>> =
        dao.observeDepartmentCourses(department)

    fun observeDepartmentLeaves(department: String): Flow<List<LeaveRequestWithNames>> =
        dao.observeDepartmentLeaves(department)

    fun observeDepartmentStudyMaterials(department: String): Flow<List<StudyMaterialEntity>> =
        dao.observeDepartmentStudyMaterials(department)

    fun observeDepartmentAssignments(department: String): Flow<List<AssignmentEntity>> =
        dao.observeDepartmentAssignments(department)

    fun observeAllAssignmentSubmissions(): Flow<List<AssignmentSubmissionEntity>> =
        dao.observeAllAssignmentSubmissions()

    fun observeStudentAssignmentSubmissions(studentId: String): Flow<List<AssignmentSubmissionEntity>> =
        dao.observeStudentAssignmentSubmissions(studentId)

    fun observeDepartmentBroadcasts(department: String): Flow<List<HodBroadcastEntity>> =
        dao.observeDepartmentBroadcasts(department)

    fun observeAllMarks(): Flow<List<AcademicMarkWithCourse>> = dao.observeAllMarks()

    fun observeAllSessions(): Flow<List<AttendanceSessionEntity>> = dao.observeAllSessions()

    fun observeActiveSessions(): Flow<List<ActiveSessionWithCourse>> = dao.observeActiveSessions()

    fun observeSessionAttendance(sessionId: String): Flow<List<AttendanceRecordWithCourse>> =
        dao.observeSessionAttendanceRecords(sessionId)

    fun observeAllAttendanceRecords(): Flow<List<AttendanceRecordWithCourse>> =
        dao.observeAllAttendanceRecords()

    // Mentor: Launch a live GPS-anchored dynamic QR attendance session
    suspend fun startLiveAttendanceSession(
        courseId: String,
        mentorId: String,
        classroom: String,
        campusName: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Double
    ): AttendanceSessionEntity {
        val now = System.currentTimeMillis()
        dao.closeActiveMentorSessions(mentorId)
        val course = dao.getCourseById(courseId)
        val shortCode = course?.code ?: "CLASS"
        val session = AttendanceSessionEntity(
            sessionId = "SES-$shortCode-${(now / 1000L) % 100000}",
            courseId = courseId,
            mentorId = mentorId,
            classroom = classroom,
            campusName = campusName,
            latitude = latitude,
            longitude = longitude,
            radiusMeters = radiusMeters,
            secretSeed = UUID.randomUUID().toString().replace("-", "").take(16).uppercase(),
            startedAt = now,
            expiresAt = now + 3_600_000L, // 60 min session window
            isActive = true
        )
        dao.insertSession(session)
        return session
    }

    /**
     * Closes an active attendance session and automatically sends Absence Alert notifications
     * to the linked Parent account(s) of any enrolled student who did not check in and has no
     * approved leave covering the session date.
     */
    suspend fun closeAttendanceSession(sessionId: String): Int {
        val session = dao.getSessionById(sessionId)
        dao.closeSession(sessionId)
        if (session == null) return 0

        val course = dao.getCourseById(session.courseId) ?: return 0
        val enrolledStudentIds = dao.getStudentIdsByDepartmentAndSemester(course.department, course.semester)
        val presentIds = dao.getSessionPresentStudentIds(sessionId).toSet()
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sessionDateKey = isoFmt.format(Date(session.startedAt))
        val now = System.currentTimeMillis()
        var parentAlertsSent = 0

        for (studentId in enrolledStudentIds) {
            if (studentId in presentIds) continue
            val approvedLeaves = dao.getApprovedLeavesForStudent(studentId)
            val isOnApprovedLeave = approvedLeaves.any { leave ->
                sessionDateKey >= leave.startDate && sessionDateKey <= leave.endDate
            }
            if (isOnApprovedLeave) continue

            val studentUser = dao.getUserById(studentId) ?: continue
            val studentProfile = dao.getStudentProfile(studentId)
            val rollTag = studentProfile?.rollNumber?.let { " ($it)" }.orEmpty()
            val parentIds = dao.getParentIdsForStudent(studentId)

            parentIds.forEach { parentId ->
                dao.insertNotification(
                    NotificationEntity(
                        userId = parentId,
                        title = "Absence Alert · ${studentUser.fullName}",
                        message = "${studentUser.fullName}$rollTag was marked ABSENT on $sessionDateKey for ${course.code} ${course.title} (${session.classroom}) with no 2FA check-in and no approved leave.",
                        category = "ABSENT_ALERT",
                        isRead = false,
                        createdAt = now
                    )
                )
                parentAlertsSent++
            }
        }
        return parentAlertsSent
    }

    /**
     * Multi-layer Two-Factor Attendance Validation & Recording:
     * 1. Parses scanned time-sensitive QR payload
     * 2. Validates student enrollment & timetable eligibility
     * 3. Validates backend attendance session state & expiry
     * 4. Re-validates Factor 1 live GPS coordinates against campus/classroom geofence
     * 5. Validates Factor 2 cryptographic time-sensitive QR signature & 30-second window
     * 6. Prevents duplicate submission for the same session
     * 7. Atomically records attendance with verification method, GPS distance, coordinates, and timestamp
     */
    suspend fun validateAndRecordTwoFactorAttendance(
        studentId: String,
        rawQrContent: String,
        studentLat: Double,
        studentLng: Double
    ): AttendanceCheckInOutcome {
        val now = System.currentTimeMillis()

        val parsed = AttendanceSecurityEngine.parseQrPayload(rawQrContent)
            ?: return AttendanceCheckInOutcome.Rejected(
                stage = "Factor 2 · QR Format",
                reason = "Unrecognized QR code. Please scan an official Campus Bridge faculty session QR."
            )

        val user = dao.getUserById(studentId)
        val profile = dao.getStudentProfile(studentId)
        if (user == null || profile == null) {
            return AttendanceCheckInOutcome.Rejected(
                stage = "Backend Validation",
                reason = "Student account could not be verified."
            )
        }

        val session = dao.getSessionById(parsed.sessionId)
            ?: return AttendanceCheckInOutcome.Rejected(
                stage = "Backend Validation",
                reason = "Attendance session '${parsed.sessionId}' was not found."
            )

        if (!session.isActive || now > session.expiresAt) {
            return AttendanceCheckInOutcome.Rejected(
                stage = "Backend Validation",
                reason = "This attendance session has closed or expired."
            )
        }

        val course = dao.getCourseById(session.courseId)
            ?: return AttendanceCheckInOutcome.Rejected(
                stage = "Timetable Validation",
                reason = "Scheduled course record not found."
            )

        if (course.department != user.department || course.semester != profile.semester) {
            return AttendanceCheckInOutcome.Rejected(
                stage = "Timetable Validation",
                reason = "You are not enrolled in ${course.code} (${course.department}, Sem ${course.semester})."
            )
        }

        // Factor 1: Geofence verification
        val distanceMeters = AttendanceSecurityEngine.distanceMeters(
            lat1 = studentLat,
            lng1 = studentLng,
            lat2 = session.latitude,
            lng2 = session.longitude
        )
        if (distanceMeters > session.radiusMeters) {
            return AttendanceCheckInOutcome.Rejected(
                stage = "Factor 1 · GPS Geofence",
                reason = "Outside permitted geofence (${distanceMeters.roundToInt()}m from ${session.classroom}; limit ${session.radiusMeters.roundToInt()}m)."
            )
        }

        // Factor 2: Time-sensitive QR cryptographic signature & 30s rotating window
        when (val tokenCheck = AttendanceSecurityEngine.validateTimeSensitiveToken(session, parsed, now)) {
            is TokenValidationResult.Expired -> return AttendanceCheckInOutcome.Rejected(
                stage = "Factor 2 · Dynamic QR",
                reason = tokenCheck.message
            )
            is TokenValidationResult.Invalid -> return AttendanceCheckInOutcome.Rejected(
                stage = "Factor 2 · Dynamic QR",
                reason = tokenCheck.message
            )
            TokenValidationResult.Valid -> Unit
        }

        // Duplicate prevention
        if (dao.countDuplicateRecord(session.sessionId, studentId) > 0) {
            return AttendanceCheckInOutcome.Rejected(
                stage = "Duplicate Guard",
                reason = "Your attendance for ${course.code} (${session.sessionId}) is already recorded."
            )
        }

        dao.insertAttendanceRecord(
            AttendanceRecordEntity(
                sessionId = session.sessionId,
                studentId = studentId,
                courseId = session.courseId,
                status = "PRESENT",
                verificationMethod = AttendanceMethods.TWO_FACTOR_GPS_QR,
                distanceMeters = distanceMeters,
                capturedLat = studentLat,
                capturedLng = studentLng,
                verifiedAt = now
            )
        )

        dao.insertNotification(
            NotificationEntity(
                userId = studentId,
                title = "Attendance Verified · ${course.code}",
                message = "2FA check-in confirmed in ${session.classroom} (${distanceMeters.roundToInt()}m from anchor).",
                category = "ATTENDANCE",
                createdAt = now
            )
        )

        return AttendanceCheckInOutcome.Verified(
            sessionId = session.sessionId,
            courseCode = course.code,
            courseTitle = course.title,
            classroom = session.classroom,
            distanceMeters = distanceMeters,
            verifiedAt = now
        )
    }

    // Leave Workflow
    suspend fun submitLeaveRequest(
        studentId: String,
        leaveType: String,
        startDate: String,
        endDate: String,
        reason: String
    ): Result<Unit> {
        val profile = dao.getStudentProfile(studentId)
            ?: return Result.failure(IllegalStateException("Student profile not found"))
        val studentUser = dao.getUserById(studentId)
            ?: return Result.failure(IllegalStateException("Student account not found"))
        val now = System.currentTimeMillis()
        dao.insertLeaveRequest(
            LeaveRequestEntity(
                studentId = studentId,
                mentorId = profile.mentorId,
                leaveType = leaveType,
                startDate = startDate,
                endDate = endDate,
                reason = reason.trim(),
                status = LeaveStatuses.PENDING_MENTOR,
                createdAt = now,
                updatedAt = now
            )
        )
        dao.insertNotification(
            NotificationEntity(
                userId = profile.mentorId,
                title = "New Leave Request · ${studentUser.fullName}",
                message = "$leaveType ($startDate to $endDate) submitted for your mentor approval.",
                category = "LEAVE",
                createdAt = now
            )
        )
        dao.insertNotification(
            NotificationEntity(
                userId = studentId,
                title = "Leave Application Submitted",
                message = "Your $leaveType request ($startDate to $endDate) has been routed to your assigned mentor.",
                category = "LEAVE",
                createdAt = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun mentorDecideLeave(leaveId: Long, approve: Boolean, remark: String) {
        val leave = dao.getLeaveById(leaveId) ?: return
        val now = System.currentTimeMillis()
        val nextStatus = if (approve) LeaveStatuses.PENDING_HOD else LeaveStatuses.REJECTED_MENTOR
        val finalRemark = remark.trim().ifEmpty {
            if (approve) "Approved by Mentor; forwarded to HOD for final approval." else "Declined by Mentor."
        }
        dao.updateLeaveByMentor(leaveId, nextStatus, finalRemark, now)

        dao.insertNotification(
            NotificationEntity(
                userId = leave.studentId,
                title = if (approve) "Mentor Approved Leave" else "Leave Declined by Mentor",
                message = if (approve) {
                    "Your ${leave.leaveType} (${leave.startDate}–${leave.endDate}) passed Mentor review and is awaiting final HOD approval."
                } else {
                    "Your ${leave.leaveType} (${leave.startDate}–${leave.endDate}) was declined. Remark: $finalRemark"
                },
                category = "LEAVE",
                createdAt = now
            )
        )
    }

    suspend fun hodDecideLeave(leaveId: Long, approve: Boolean, remark: String) {
        val leave = dao.getLeaveById(leaveId) ?: return
        val now = System.currentTimeMillis()
        val nextStatus = if (approve) LeaveStatuses.APPROVED else LeaveStatuses.REJECTED_HOD
        val finalRemark = remark.trim().ifEmpty {
            if (approve) "Final approval granted by HOD." else "Declined by HOD."
        }
        dao.updateLeaveByHod(leaveId, nextStatus, finalRemark, now)

        dao.insertNotification(
            NotificationEntity(
                userId = leave.studentId,
                title = if (approve) "Leave Approved by HOD" else "Leave Declined by HOD",
                message = if (approve) {
                    "Final approval granted for ${leave.leaveType} (${leave.startDate}–${leave.endDate})."
                } else {
                    "HOD declined your ${leave.leaveType} (${leave.startDate}–${leave.endDate}). Remark: $finalRemark"
                },
                category = "LEAVE",
                createdAt = now
            )
        )
    }

    // Mentor: Update mentoring performance note + log structured remark & notify parent
    suspend fun updateMentorNote(studentId: String, note: String, author: UserAccountEntity? = null) {
        val clean = note.trim()
        dao.updateMentorNote(studentId, clean)
        if (clean.isNotBlank() && author != null) {
            addStudentRemark(
                studentId = studentId,
                author = author,
                category = RemarkCategories.ACADEMIC,
                remarkText = clean
            )
        }
    }

    suspend fun addStudentRemark(
        studentId: String,
        author: UserAccountEntity,
        category: String,
        remarkText: String
    ) {
        val clean = remarkText.trim()
        if (clean.isBlank()) return
        val now = System.currentTimeMillis()
        dao.insertStudentRemark(
            StudentRemarkEntity(
                studentId = studentId,
                authorId = author.id,
                authorName = author.fullName,
                authorRole = author.role,
                category = category,
                remarkText = clean,
                createdAt = now
            )
        )
        if (author.role == UserRoles.MENTOR) {
            dao.updateMentorNote(studentId, clean)
        }
        val studentUser = dao.getUserById(studentId)
        val studentName = studentUser?.fullName ?: "your child"
        val parentIds = dao.getParentIdsForStudent(studentId)
        val alerts = buildList {
            add(
                NotificationEntity(
                    userId = studentId,
                    title = "New $category Remark · ${author.fullName}",
                    message = clean,
                    category = "REMARK",
                    createdAt = now
                )
            )
            parentIds.forEach { parentId ->
                add(
                    NotificationEntity(
                        userId = parentId,
                        title = "New $category Remark · $studentName",
                        message = "${author.fullName} (${author.role}): $clean",
                        category = "REMARK",
                        createdAt = now
                    )
                )
            }
        }
        dao.insertNotifications(alerts)
    }

    suspend fun sendParentAbsenceAlert(
        studentId: String,
        subjectLabel: String,
        note: String,
        reporterName: String
    ): Int {
        val studentUser = dao.getUserById(studentId) ?: return 0
        val profile = dao.getStudentProfile(studentId)
        val rollTag = profile?.rollNumber?.let { " ($it)" }.orEmpty()
        val now = System.currentTimeMillis()
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val detail = note.trim().ifBlank { "No attendance check-in recorded." }
        val parentIds = dao.getParentIdsForStudent(studentId)

        parentIds.forEach { parentId ->
            dao.insertNotification(
                NotificationEntity(
                    userId = parentId,
                    title = "Absence Alert · ${studentUser.fullName}",
                    message = "${studentUser.fullName}$rollTag was marked ABSENT on $todayKey ($subjectLabel). $detail — Reported by $reporterName.",
                    category = "ABSENT_ALERT",
                    isRead = false,
                    createdAt = now
                )
            )
        }
        dao.insertStudentRemark(
            StudentRemarkEntity(
                studentId = studentId,
                authorId = "system_absence",
                authorName = reporterName,
                authorRole = UserRoles.MENTOR,
                category = RemarkCategories.ATTENDANCE,
                remarkText = "Absent on $todayKey ($subjectLabel): $detail",
                createdAt = now
            )
        )
        return parentIds.size
    }

    // HOD: Edit student details and reassign mentor (propagates immediately to Student, Mentor & Analytics)
    suspend fun hodUpdateStudentAndMentor(
        studentId: String,
        fullName: String,
        phone: String,
        semester: Int,
        section: String,
        cgpa: Double,
        newMentorId: String,
        oldMentorId: String,
        newMentorName: String,
        academicStanding: String,
        mentorNote: String
    ) {
        dao.hodEditStudentAndNotify(
            studentId = studentId,
            fullName = fullName.trim(),
            phone = phone.trim(),
            semester = semester,
            section = section.trim().uppercase(),
            cgpa = cgpa.coerceIn(0.0, 10.0),
            newMentorId = newMentorId,
            oldMentorId = oldMentorId,
            newMentorName = newMentorName,
            academicStanding = academicStanding,
            mentorNote = mentorNote.trim()
        )
    }

    // Student-uploaded Participation & Achievement Certificates (stored locally + Mentor verification)
    suspend fun submitUploadedCertificate(
        studentId: String,
        title: String,
        certificateType: String,
        issuer: String,
        eventDate: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ): Result<Unit> {
        val profile = dao.getStudentProfile(studentId)
            ?: return Result.failure(IllegalStateException("Student profile not found"))
        val studentUser = dao.getUserById(studentId)
            ?: return Result.failure(IllegalStateException("Student account not found"))
        val now = System.currentTimeMillis()
        dao.insertUploadedCertificate(
            UploadedCertificateEntity(
                studentId = studentId,
                mentorId = profile.mentorId,
                title = title.trim(),
                certificateType = certificateType,
                issuer = issuer.trim(),
                eventDate = eventDate.trim(),
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType,
                status = CertificateVerificationStatuses.PENDING_VERIFICATION,
                uploadedAt = now
            )
        )
        dao.insertNotification(
            NotificationEntity(
                userId = profile.mentorId,
                title = "Certificate to Verify · ${studentUser.fullName}",
                message = "Uploaded $certificateType certificate: \"${title.trim()}\" ($issuer). Ready for your verification.",
                category = "CERTIFICATE",
                createdAt = now
            )
        )
        dao.insertNotification(
            NotificationEntity(
                userId = studentId,
                title = "Certificate Stored & Submitted",
                message = "Your $certificateType certificate \"${title.trim()}\" is saved in the app and awaiting mentor verification.",
                category = "CERTIFICATE",
                createdAt = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun mentorReviewUploadedCertificate(
        uploadId: Long,
        approve: Boolean,
        remark: String
    ) {
        val cert = dao.getUploadedCertificateById(uploadId) ?: return
        val now = System.currentTimeMillis()
        val nextStatus = if (approve) {
            CertificateVerificationStatuses.VERIFIED
        } else {
            CertificateVerificationStatuses.REJECTED
        }
        val finalRemark = remark.trim().ifEmpty {
            if (approve) "Certificate verified by Mentor." else "Rejected — please re-upload a clear copy."
        }
        dao.updateUploadedCertificateVerification(
            uploadId = uploadId,
            status = nextStatus,
            remark = finalRemark,
            reviewedAt = now
        )
        dao.insertNotification(
            NotificationEntity(
                userId = cert.studentId,
                title = if (approve) "Certificate Verified by Mentor" else "Certificate Needs Resubmission",
                message = if (approve) {
                    "Your ${cert.certificateType} certificate \"${cert.title}\" has been verified. Remark: $finalRemark"
                } else {
                    "Your ${cert.certificateType} certificate \"${cert.title}\" was rejected. Remark: $finalRemark"
                },
                category = "CERTIFICATE",
                createdAt = now
            )
        )
    }

    // Student Extended Profile & Semester-wise Mark Sheets
    suspend fun isStudentProfileComplete(studentId: String): Boolean {
        val user = dao.getUserById(studentId) ?: return false
        val extended = dao.getStudentExtendedProfile(studentId)
        val markSheets = dao.getStudentSemesterMarkSheets(studentId)
        return computeStudentProfileCompletion(
            fullName = user.fullName,
            email = user.email,
            studentPhone = user.phone,
            extended = extended,
            markSheets = markSheets
        ).isComplete
    }

    suspend fun saveStudentExtendedDetails(
        studentId: String,
        fullName: String,
        email: String,
        studentPhone: String,
        dateOfBirth: String,
        branch: String,
        academicYear: String,
        bloodGroup: String,
        fatherName: String,
        motherName: String,
        localAddress: String,
        permanentAddress: String,
        fatherPhone: String,
        motherPhone: String,
        guardianPhone: String,
        educationTenth: String,
        educationTwelfth: String,
        educationOther: String
    ) {
        val existingUser = dao.getUserById(studentId)
        val safeName = fullName.trim().ifBlank { existingUser?.fullName ?: "" }
        val safeEmail = email.trim().ifBlank { existingUser?.email ?: "" }
        dao.saveStudentExtendedDetailsTransaction(
            studentId = studentId,
            fullName = safeName,
            email = safeEmail,
            phone = studentPhone.trim(),
            extendedProfile = StudentExtendedProfileEntity(
                studentId = studentId,
                dateOfBirth = dateOfBirth.trim(),
                branch = branch.trim(),
                academicYear = academicYear.trim(),
                bloodGroup = bloodGroup.trim(),
                fatherName = fatherName.trim(),
                motherName = motherName.trim(),
                localAddress = localAddress.trim(),
                permanentAddress = permanentAddress.trim(),
                fatherPhone = fatherPhone.trim(),
                motherPhone = motherPhone.trim(),
                guardianPhone = guardianPhone.trim(),
                educationTenth = educationTenth.trim(),
                educationTwelfth = educationTwelfth.trim(),
                educationOther = educationOther.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun addSemesterMarkSheet(
        studentId: String,
        semesterNumber: Int,
        sgpaOrPercentage: String,
        academicYearLabel: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        dao.insertSemesterMarkSheet(
            SemesterMarkSheetEntity(
                studentId = studentId,
                semesterNumber = semesterNumber,
                sgpaOrPercentage = sgpaOrPercentage.trim(),
                academicYearLabel = academicYearLabel.trim(),
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType,
                uploadedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSemesterMarkSheet(sheetId: Long) {
        dao.deleteSemesterMarkSheet(sheetId)
    }

    // Study Materials & Updates (Teacher uploads -> visible to all department students + notification broadcast)
    suspend fun publishStudyMaterial(
        department: String,
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        uploadedByUserId: String,
        uploadedByName: String,
        uploadedByRole: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        val now = System.currentTimeMillis()
        dao.insertStudyMaterial(
            StudyMaterialEntity(
                department = department,
                courseCode = courseCode,
                courseTitle = courseTitle,
                title = title.trim(),
                description = description.trim(),
                category = category,
                uploadedByUserId = uploadedByUserId,
                uploadedByName = uploadedByName,
                uploadedByRole = uploadedByRole,
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType,
                isUpdated = false,
                createdAt = now,
                updatedAt = now
            )
        )
        val studentIds = dao.getDepartmentStudentIds(department)
        val alerts = studentIds.map { studentId ->
            NotificationEntity(
                userId = studentId,
                title = "New $category · $courseCode",
                message = "$uploadedByName uploaded \"${title.trim()}\" in Study Material.",
                category = "STUDY_MATERIAL",
                createdAt = now
            )
        }
        if (alerts.isNotEmpty()) {
            dao.insertNotifications(alerts)
        }
    }

    suspend fun updateStudyMaterial(
        materialId: Long,
        department: String,
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        updatedByName: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        val now = System.currentTimeMillis()
        dao.updateStudyMaterial(
            materialId = materialId,
            courseCode = courseCode,
            courseTitle = courseTitle,
            title = title.trim(),
            description = description.trim(),
            category = category,
            localFilePath = localFilePath,
            fileName = fileName,
            mimeType = mimeType,
            updatedAt = now
        )
        val studentIds = dao.getDepartmentStudentIds(department)
        val alerts = studentIds.map { studentId ->
            NotificationEntity(
                userId = studentId,
                title = "Study Material Updated · $courseCode",
                message = "$updatedByName posted an update to \"${title.trim()}\".",
                category = "STUDY_MATERIAL",
                createdAt = now
            )
        }
        if (alerts.isNotEmpty()) {
            dao.insertNotifications(alerts)
        }
    }

    suspend fun deleteStudyMaterial(materialId: Long) {
        dao.deleteStudyMaterial(materialId)
    }

    // Subject Assignments & Submission Tracking
    suspend fun createAssignment(
        course: CourseEntity,
        title: String,
        instructions: String,
        dueDate: String,
        maxMarks: Int,
        createdByUserId: String,
        createdByName: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        val now = System.currentTimeMillis()
        dao.insertAssignment(
            AssignmentEntity(
                department = course.department,
                courseId = course.courseId,
                courseCode = course.code,
                courseTitle = course.title,
                semester = course.semester,
                title = title.trim(),
                instructions = instructions.trim(),
                dueDate = dueDate.trim(),
                maxMarks = maxMarks.coerceIn(1, 100),
                createdByUserId = createdByUserId,
                createdByName = createdByName,
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType,
                createdAt = now
            )
        )
        val studentIds = dao.getStudentIdsByDepartmentAndSemester(course.department, course.semester)
        val alerts = studentIds.map { studentId ->
            NotificationEntity(
                userId = studentId,
                title = "New Assignment · ${course.code}",
                message = "$createdByName assigned \"${title.trim()}\" (Due $dueDate · $maxMarks marks).",
                category = "ASSIGNMENT",
                createdAt = now
            )
        }
        if (alerts.isNotEmpty()) {
            dao.insertNotifications(alerts)
        }
    }

    suspend fun deleteAssignment(assignmentId: Long) {
        dao.deleteAssignment(assignmentId)
    }

    suspend fun submitStudentAssignment(
        assignmentId: Long,
        studentId: String,
        submissionNote: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        val now = System.currentTimeMillis()
        val assignment = dao.getAssignmentById(assignmentId)
        val student = dao.getUserById(studentId)
        dao.upsertAssignmentSubmission(
            AssignmentSubmissionEntity(
                assignmentId = assignmentId,
                studentId = studentId,
                submissionNote = submissionNote.trim(),
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType,
                status = "SUBMITTED",
                submittedAt = now
            )
        )
        if (assignment != null && student != null) {
            dao.insertNotification(
                NotificationEntity(
                    userId = assignment.createdByUserId,
                    title = "Assignment Submitted · ${assignment.courseCode}",
                    message = "${student.fullName} submitted \"${assignment.title}\".",
                    category = "ASSIGNMENT",
                    createdAt = now
                )
            )
        }
    }

    suspend fun gradeStudentAssignmentSubmission(
        submissionId: Long,
        studentId: String,
        assignmentTitle: String,
        courseCode: String,
        awardedMarks: Int?,
        maxMarks: Int,
        feedback: String
    ) {
        dao.gradeAssignmentSubmission(submissionId, awardedMarks, feedback.trim())
        val scoreSummary = awardedMarks?.let { "$it/$maxMarks" } ?: "Reviewed"
        dao.insertNotification(
            NotificationEntity(
                userId = studentId,
                title = "Assignment Graded · $courseCode",
                message = "\"$assignmentTitle\" marked $scoreSummary. ${feedback.trim()}".trim(),
                category = "ASSIGNMENT",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    // HOD Messaging & Broadcast Notifications to Students
    suspend fun sendHodMessageToStudents(
        hod: UserAccountEntity,
        targetStudentIds: List<String>,
        audienceLabel: String,
        category: String,
        title: String,
        message: String,
        alsoPostToStudyMaterialUpdates: Boolean
    ): Int {
        val uniqueRecipients = targetStudentIds.distinct()
        if (uniqueRecipients.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim()
        val cleanMessage = message.trim()

        val notifications = uniqueRecipients.map { studentId ->
            NotificationEntity(
                userId = studentId,
                title = cleanTitle,
                message = "$cleanMessage — ${hod.fullName} (HOD)",
                category = category,
                isRead = false,
                createdAt = now
            )
        }
        dao.insertNotifications(notifications)

        if (alsoPostToStudyMaterialUpdates) {
            dao.insertStudyMaterial(
                StudyMaterialEntity(
                    department = hod.department,
                    courseCode = "ALL",
                    courseTitle = "HOD Department Update",
                    title = cleanTitle,
                    description = cleanMessage,
                    category = StudyMaterialCategories.UPDATE,
                    uploadedByUserId = hod.id,
                    uploadedByName = hod.fullName,
                    uploadedByRole = hod.role,
                    isUpdated = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }

        dao.insertHodBroadcast(
            HodBroadcastEntity(
                department = hod.department,
                senderName = hod.fullName,
                audienceLabel = audienceLabel,
                recipientCount = uniqueRecipients.size,
                category = category,
                title = cleanTitle,
                message = cleanMessage,
                sentAt = now
            )
        )
        return uniqueRecipients.size
    }
}
