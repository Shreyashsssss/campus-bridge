package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.AcademicMarkEntity
import com.example.data.model.AcademicMarkWithCourse
import com.example.data.model.ActiveSessionWithCourse
import com.example.data.model.AdminSystemEventEntity
import com.example.data.model.AssignmentEntity
import com.example.data.model.AssignmentSubmissionEntity
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.AttendanceRecordWithCourse
import com.example.data.model.AttendanceSessionEntity
import com.example.data.model.CertificateEntity
import com.example.data.model.CourseEntity
import com.example.data.model.HodBroadcastEntity
import com.example.data.model.LeaveRequestEntity
import com.example.data.model.LeaveRequestWithNames
import com.example.data.model.MentorProfileEntity
import com.example.data.model.MentorSummary
import com.example.data.model.NotificationEntity
import com.example.data.model.ParentProfileEntity
import com.example.data.model.ScholarshipUpdateEntity
import com.example.data.model.SemesterMarkSheetEntity
import com.example.data.model.StudentExtendedProfileEntity
import com.example.data.model.StudentFeeItemEntity
import com.example.data.model.StudentProfileEntity
import com.example.data.model.StudentRemarkEntity
import com.example.data.model.StudentWithMentorDetails
import com.example.data.model.StudyMaterialEntity
import com.example.data.model.UploadedCertificateEntity
import com.example.data.model.UploadedCertificateWithStudent
import com.example.data.model.UserAccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CampusDao {

    // Seed / bulk inserts
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserAccountEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMentors(mentors: List<MentorProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<StudentProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(courses: List<CourseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarks(marks: List<AcademicMarkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<AttendanceSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAttendanceRecords(records: List<AttendanceRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaveRequests(leaves: List<LeaveRequestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificates(certificates: List<CertificateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<NotificationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    // Authentication & Users
    @Query("SELECT COUNT(*) FROM user_accounts")
    suspend fun getUserCount(): Int

    @Query(
        """
        SELECT * FROM user_accounts
        WHERE (LOWER(loginId) = LOWER(:identifier) OR LOWER(email) = LOWER(:identifier))
          AND password = :password
        LIMIT 1
        """
    )
    suspend fun authenticate(identifier: String, password: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: String): Flow<UserAccountEntity?>

    @Query("SELECT * FROM user_accounts WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts ORDER BY CASE role WHEN 'STUDENT' THEN 1 WHEN 'PARENT' THEN 2 WHEN 'MENTOR' THEN 3 ELSE 4 END, fullName ASC")
    fun observeAllUsers(): Flow<List<UserAccountEntity>>

    // Students with Mentor details (reactive across Student, Mentor, HOD)
    @Query(
        """
        SELECT
            sp.studentId AS studentId,
            su.fullName AS fullName,
            su.email AS email,
            su.phone AS phone,
            su.department AS department,
            su.loginId AS loginId,
            sp.rollNumber AS rollNumber,
            sp.semester AS semester,
            sp.section AS section,
            sp.batch AS batch,
            sp.cgpa AS cgpa,
            sp.mentorId AS mentorId,
            mu.fullName AS mentorName,
            mu.email AS mentorEmail,
            mp.designation AS mentorDesignation,
            mp.cabinNumber AS mentorCabin,
            sp.mentorNote AS mentorNote,
            sp.academicStanding AS academicStanding
        FROM student_profiles sp
        INNER JOIN user_accounts su ON su.id = sp.studentId
        INNER JOIN mentor_profiles mp ON mp.mentorId = sp.mentorId
        INNER JOIN user_accounts mu ON mu.id = mp.mentorId
        WHERE sp.studentId = :studentId
        LIMIT 1
        """
    )
    fun observeStudentDetails(studentId: String): Flow<StudentWithMentorDetails?>

    @Query(
        """
        SELECT
            sp.studentId AS studentId,
            su.fullName AS fullName,
            su.email AS email,
            su.phone AS phone,
            su.department AS department,
            su.loginId AS loginId,
            sp.rollNumber AS rollNumber,
            sp.semester AS semester,
            sp.section AS section,
            sp.batch AS batch,
            sp.cgpa AS cgpa,
            sp.mentorId AS mentorId,
            mu.fullName AS mentorName,
            mu.email AS mentorEmail,
            mp.designation AS mentorDesignation,
            mp.cabinNumber AS mentorCabin,
            sp.mentorNote AS mentorNote,
            sp.academicStanding AS academicStanding
        FROM student_profiles sp
        INNER JOIN user_accounts su ON su.id = sp.studentId
        INNER JOIN mentor_profiles mp ON mp.mentorId = sp.mentorId
        INNER JOIN user_accounts mu ON mu.id = mp.mentorId
        WHERE sp.mentorId = :mentorId
        ORDER BY sp.rollNumber ASC
        """
    )
    fun observeStudentsByMentor(mentorId: String): Flow<List<StudentWithMentorDetails>>

    @Query(
        """
        SELECT
            sp.studentId AS studentId,
            su.fullName AS fullName,
            su.email AS email,
            su.phone AS phone,
            su.department AS department,
            su.loginId AS loginId,
            sp.rollNumber AS rollNumber,
            sp.semester AS semester,
            sp.section AS section,
            sp.batch AS batch,
            sp.cgpa AS cgpa,
            sp.mentorId AS mentorId,
            mu.fullName AS mentorName,
            mu.email AS mentorEmail,
            mp.designation AS mentorDesignation,
            mp.cabinNumber AS mentorCabin,
            sp.mentorNote AS mentorNote,
            sp.academicStanding AS academicStanding
        FROM student_profiles sp
        INNER JOIN user_accounts su ON su.id = sp.studentId
        INNER JOIN mentor_profiles mp ON mp.mentorId = sp.mentorId
        INNER JOIN user_accounts mu ON mu.id = mp.mentorId
        WHERE su.department = :department
        ORDER BY sp.rollNumber ASC
        """
    )
    fun observeDepartmentStudents(department: String): Flow<List<StudentWithMentorDetails>>

    @Query("SELECT * FROM student_profiles WHERE studentId = :studentId LIMIT 1")
    suspend fun getStudentProfile(studentId: String): StudentProfileEntity?

    @Query(
        """
        UPDATE student_profiles
        SET semester = :semester,
            section = :section,
            cgpa = :cgpa,
            mentorId = :mentorId,
            academicStanding = :academicStanding,
            mentorNote = :mentorNote
        WHERE studentId = :studentId
        """
    )
    suspend fun updateStudentProfile(
        studentId: String,
        semester: Int,
        section: String,
        cgpa: Double,
        mentorId: String,
        academicStanding: String,
        mentorNote: String
    )

    @Query("UPDATE user_accounts SET fullName = :fullName, phone = :phone WHERE id = :userId")
    suspend fun updateUserBasicInfo(userId: String, fullName: String, phone: String)

    @Query("UPDATE user_accounts SET fullName = :fullName, email = :email, phone = :phone WHERE id = :userId")
    suspend fun updateUserFullContactInfo(userId: String, fullName: String, email: String, phone: String)

    @Query("SELECT COUNT(*) FROM user_accounts WHERE LOWER(email) = LOWER(:email) AND id != :excludeUserId")
    suspend fun countOtherUsersWithEmail(email: String, excludeUserId: String): Int

    // Student Extended Profile & Semester-wise Mark Sheets
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudentExtendedProfile(profile: StudentExtendedProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentExtendedProfiles(profiles: List<StudentExtendedProfileEntity>)

    @Query("SELECT * FROM student_extended_profiles WHERE studentId = :studentId LIMIT 1")
    fun observeStudentExtendedProfile(studentId: String): Flow<StudentExtendedProfileEntity?>

    @Query("SELECT * FROM student_extended_profiles WHERE studentId = :studentId LIMIT 1")
    suspend fun getStudentExtendedProfile(studentId: String): StudentExtendedProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemesterMarkSheet(sheet: SemesterMarkSheetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemesterMarkSheets(sheets: List<SemesterMarkSheetEntity>)

    @Query("SELECT * FROM semester_mark_sheets WHERE studentId = :studentId ORDER BY semesterNumber ASC, uploadedAt DESC")
    fun observeStudentSemesterMarkSheets(studentId: String): Flow<List<SemesterMarkSheetEntity>>

    @Query("SELECT * FROM semester_mark_sheets WHERE studentId = :studentId ORDER BY semesterNumber ASC")
    suspend fun getStudentSemesterMarkSheets(studentId: String): List<SemesterMarkSheetEntity>

    @Query("DELETE FROM semester_mark_sheets WHERE sheetId = :sheetId")
    suspend fun deleteSemesterMarkSheet(sheetId: Long)

    @Transaction
    suspend fun saveStudentExtendedDetailsTransaction(
        studentId: String,
        fullName: String,
        email: String,
        phone: String,
        extendedProfile: StudentExtendedProfileEntity
    ) {
        val trimmedEmail = email.trim()
        val canUpdateEmail = trimmedEmail.isNotBlank() && countOtherUsersWithEmail(trimmedEmail, studentId) == 0
        if (canUpdateEmail) {
            updateUserFullContactInfo(studentId, fullName.trim(), trimmedEmail, phone.trim())
        } else {
            updateUserBasicInfo(studentId, fullName.trim(), phone.trim())
        }
        upsertStudentExtendedProfile(extendedProfile)
    }

    @Query("UPDATE student_profiles SET mentorNote = :note WHERE studentId = :studentId")
    suspend fun updateMentorNote(studentId: String, note: String)

    @Query("UPDATE leave_requests SET mentorId = :newMentorId WHERE studentId = :studentId AND status = 'PENDING_MENTOR'")
    suspend fun reassignPendingLeavesToMentor(studentId: String, newMentorId: String)

    // Mentors
    @Query(
        """
        SELECT
            mp.mentorId AS mentorId,
            u.fullName AS fullName,
            u.email AS email,
            u.phone AS phone,
            u.department AS department,
            u.loginId AS loginId,
            mp.employeeCode AS employeeCode,
            mp.designation AS designation,
            mp.specialization AS specialization,
            mp.cabinNumber AS cabinNumber
        FROM mentor_profiles mp
        INNER JOIN user_accounts u ON u.id = mp.mentorId
        WHERE u.department = :department
        ORDER BY u.fullName ASC
        """
    )
    fun observeDepartmentMentors(department: String): Flow<List<MentorSummary>>

    // Courses & Academics
    @Query("SELECT * FROM courses WHERE department = :department ORDER BY code ASC")
    fun observeDepartmentCourses(department: String): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE mentorId = :mentorId ORDER BY code ASC")
    fun observeMentorCourses(mentorId: String): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE courseId = :courseId LIMIT 1")
    suspend fun getCourseById(courseId: String): CourseEntity?

    @Query(
        """
        SELECT
            m.id AS markId,
            m.studentId AS studentId,
            m.courseId AS courseId,
            c.code AS courseCode,
            c.title AS courseTitle,
            c.credits AS credits,
            m.internalScore AS internalScore,
            m.externalScore AS externalScore,
            m.maxScore AS maxScore,
            m.grade AS grade
        FROM academic_marks m
        INNER JOIN courses c ON c.courseId = m.courseId
        WHERE m.studentId = :studentId
        ORDER BY c.code ASC
        """
    )
    fun observeStudentMarks(studentId: String): Flow<List<AcademicMarkWithCourse>>

    @Query(
        """
        SELECT
            m.id AS markId,
            m.studentId AS studentId,
            m.courseId AS courseId,
            c.code AS courseCode,
            c.title AS courseTitle,
            c.credits AS credits,
            m.internalScore AS internalScore,
            m.externalScore AS externalScore,
            m.maxScore AS maxScore,
            m.grade AS grade
        FROM academic_marks m
        INNER JOIN courses c ON c.courseId = m.courseId
        ORDER BY c.code ASC
        """
    )
    fun observeAllMarks(): Flow<List<AcademicMarkWithCourse>>

    // Attendance Sessions & Records
    @Query(
        """
        SELECT
            s.sessionId AS sessionId,
            s.courseId AS courseId,
            c.code AS courseCode,
            c.title AS courseTitle,
            s.mentorId AS mentorId,
            u.fullName AS mentorName,
            s.classroom AS classroom,
            s.campusName AS campusName,
            s.latitude AS latitude,
            s.longitude AS longitude,
            s.radiusMeters AS radiusMeters,
            s.secretSeed AS secretSeed,
            s.startedAt AS startedAt,
            s.expiresAt AS expiresAt,
            s.isActive AS isActive
        FROM attendance_sessions s
        INNER JOIN courses c ON c.courseId = s.courseId
        INNER JOIN user_accounts u ON u.id = s.mentorId
        WHERE s.isActive = 1
        ORDER BY s.startedAt DESC
        """
    )
    fun observeActiveSessions(): Flow<List<ActiveSessionWithCourse>>

    @Query("SELECT * FROM attendance_sessions ORDER BY startedAt DESC")
    fun observeAllSessions(): Flow<List<AttendanceSessionEntity>>

    @Query("SELECT * FROM attendance_sessions WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): AttendanceSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: AttendanceSessionEntity)

    @Query("UPDATE attendance_sessions SET isActive = 0 WHERE sessionId = :sessionId")
    suspend fun closeSession(sessionId: String)

    @Query("UPDATE attendance_sessions SET isActive = 0 WHERE mentorId = :mentorId AND isActive = 1")
    suspend fun closeActiveMentorSessions(mentorId: String)

    @Query("SELECT COUNT(*) FROM attendance_records WHERE sessionId = :sessionId AND studentId = :studentId")
    suspend fun countDuplicateRecord(sessionId: String, studentId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAttendanceRecord(record: AttendanceRecordEntity): Long

    @Query("DELETE FROM attendance_records WHERE sessionId = :sessionId AND studentId = :studentId")
    suspend fun deleteAttendanceRecord(sessionId: String, studentId: String)

    @Query(
        """
        SELECT
            r.recordId AS recordId,
            r.sessionId AS sessionId,
            r.studentId AS studentId,
            su.fullName AS studentName,
            sp.rollNumber AS rollNumber,
            r.courseId AS courseId,
            c.code AS courseCode,
            c.title AS courseTitle,
            s.classroom AS classroom,
            r.status AS status,
            r.verificationMethod AS verificationMethod,
            r.distanceMeters AS distanceMeters,
            r.capturedLat AS capturedLat,
            r.capturedLng AS capturedLng,
            r.verifiedAt AS verifiedAt
        FROM attendance_records r
        INNER JOIN attendance_sessions s ON s.sessionId = r.sessionId
        INNER JOIN courses c ON c.courseId = r.courseId
        INNER JOIN user_accounts su ON su.id = r.studentId
        INNER JOIN student_profiles sp ON sp.studentId = r.studentId
        WHERE r.studentId = :studentId
        ORDER BY r.verifiedAt DESC
        """
    )
    fun observeStudentAttendanceRecords(studentId: String): Flow<List<AttendanceRecordWithCourse>>

    @Query(
        """
        SELECT
            r.recordId AS recordId,
            r.sessionId AS sessionId,
            r.studentId AS studentId,
            su.fullName AS studentName,
            sp.rollNumber AS rollNumber,
            r.courseId AS courseId,
            c.code AS courseCode,
            c.title AS courseTitle,
            s.classroom AS classroom,
            r.status AS status,
            r.verificationMethod AS verificationMethod,
            r.distanceMeters AS distanceMeters,
            r.capturedLat AS capturedLat,
            r.capturedLng AS capturedLng,
            r.verifiedAt AS verifiedAt
        FROM attendance_records r
        INNER JOIN attendance_sessions s ON s.sessionId = r.sessionId
        INNER JOIN courses c ON c.courseId = r.courseId
        INNER JOIN user_accounts su ON su.id = r.studentId
        INNER JOIN student_profiles sp ON sp.studentId = r.studentId
        WHERE r.sessionId = :sessionId
        ORDER BY r.verifiedAt DESC
        """
    )
    fun observeSessionAttendanceRecords(sessionId: String): Flow<List<AttendanceRecordWithCourse>>

    @Query(
        """
        SELECT
            r.recordId AS recordId,
            r.sessionId AS sessionId,
            r.studentId AS studentId,
            su.fullName AS studentName,
            sp.rollNumber AS rollNumber,
            r.courseId AS courseId,
            c.code AS courseCode,
            c.title AS courseTitle,
            s.classroom AS classroom,
            r.status AS status,
            r.verificationMethod AS verificationMethod,
            r.distanceMeters AS distanceMeters,
            r.capturedLat AS capturedLat,
            r.capturedLng AS capturedLng,
            r.verifiedAt AS verifiedAt
        FROM attendance_records r
        INNER JOIN attendance_sessions s ON s.sessionId = r.sessionId
        INNER JOIN courses c ON c.courseId = r.courseId
        INNER JOIN user_accounts su ON su.id = r.studentId
        INNER JOIN student_profiles sp ON sp.studentId = r.studentId
        ORDER BY r.verifiedAt DESC
        """
    )
    fun observeAllAttendanceRecords(): Flow<List<AttendanceRecordWithCourse>>

    // Leave Requests
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaveRequest(request: LeaveRequestEntity): Long

    @Query(
        """
        SELECT
            l.leaveId AS leaveId,
            l.studentId AS studentId,
            su.fullName AS studentName,
            sp.rollNumber AS studentRollNumber,
            sp.section AS studentSection,
            l.mentorId AS mentorId,
            mu.fullName AS mentorName,
            l.leaveType AS leaveType,
            l.startDate AS startDate,
            l.endDate AS endDate,
            l.reason AS reason,
            l.status AS status,
            l.mentorRemark AS mentorRemark,
            l.hodRemark AS hodRemark,
            l.createdAt AS createdAt,
            l.updatedAt AS updatedAt
        FROM leave_requests l
        INNER JOIN user_accounts su ON su.id = l.studentId
        INNER JOIN student_profiles sp ON sp.studentId = l.studentId
        INNER JOIN user_accounts mu ON mu.id = l.mentorId
        WHERE l.studentId = :studentId
        ORDER BY l.updatedAt DESC
        """
    )
    fun observeStudentLeaves(studentId: String): Flow<List<LeaveRequestWithNames>>

    @Query(
        """
        SELECT
            l.leaveId AS leaveId,
            l.studentId AS studentId,
            su.fullName AS studentName,
            sp.rollNumber AS studentRollNumber,
            sp.section AS studentSection,
            l.mentorId AS mentorId,
            mu.fullName AS mentorName,
            l.leaveType AS leaveType,
            l.startDate AS startDate,
            l.endDate AS endDate,
            l.reason AS reason,
            l.status AS status,
            l.mentorRemark AS mentorRemark,
            l.hodRemark AS hodRemark,
            l.createdAt AS createdAt,
            l.updatedAt AS updatedAt
        FROM leave_requests l
        INNER JOIN user_accounts su ON su.id = l.studentId
        INNER JOIN student_profiles sp ON sp.studentId = l.studentId
        INNER JOIN user_accounts mu ON mu.id = l.mentorId
        WHERE l.mentorId = :mentorId
        ORDER BY CASE l.status WHEN 'PENDING_MENTOR' THEN 0 ELSE 1 END, l.updatedAt DESC
        """
    )
    fun observeMentorLeaves(mentorId: String): Flow<List<LeaveRequestWithNames>>

    @Query(
        """
        SELECT
            l.leaveId AS leaveId,
            l.studentId AS studentId,
            su.fullName AS studentName,
            sp.rollNumber AS studentRollNumber,
            sp.section AS studentSection,
            l.mentorId AS mentorId,
            mu.fullName AS mentorName,
            l.leaveType AS leaveType,
            l.startDate AS startDate,
            l.endDate AS endDate,
            l.reason AS reason,
            l.status AS status,
            l.mentorRemark AS mentorRemark,
            l.hodRemark AS hodRemark,
            l.createdAt AS createdAt,
            l.updatedAt AS updatedAt
        FROM leave_requests l
        INNER JOIN user_accounts su ON su.id = l.studentId
        INNER JOIN student_profiles sp ON sp.studentId = l.studentId
        INNER JOIN user_accounts mu ON mu.id = l.mentorId
        WHERE su.department = :department
        ORDER BY CASE l.status WHEN 'PENDING_HOD' THEN 0 WHEN 'PENDING_MENTOR' THEN 1 ELSE 2 END, l.updatedAt DESC
        """
    )
    fun observeDepartmentLeaves(department: String): Flow<List<LeaveRequestWithNames>>

    @Query("SELECT * FROM leave_requests WHERE leaveId = :leaveId LIMIT 1")
    suspend fun getLeaveById(leaveId: Long): LeaveRequestEntity?

    @Query("UPDATE leave_requests SET status = :status, mentorRemark = :remark, updatedAt = :updatedAt WHERE leaveId = :leaveId")
    suspend fun updateLeaveByMentor(leaveId: Long, status: String, remark: String, updatedAt: Long)

    @Query("UPDATE leave_requests SET status = :status, hodRemark = :remark, updatedAt = :updatedAt WHERE leaveId = :leaveId")
    suspend fun updateLeaveByHod(leaveId: Long, status: String, remark: String, updatedAt: Long)

    // Certificates & Notifications
    @Query("SELECT * FROM certificates WHERE studentId = :studentId ORDER BY issuedDate DESC")
    fun observeStudentCertificates(studentId: String): Flow<List<CertificateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUploadedCertificate(certificate: UploadedCertificateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUploadedCertificates(certificates: List<UploadedCertificateEntity>)

    @Query("SELECT * FROM uploaded_certificates WHERE studentId = :studentId ORDER BY uploadedAt DESC")
    fun observeStudentUploadedCertificates(studentId: String): Flow<List<UploadedCertificateEntity>>

    @Query(
        """
        SELECT
            uc.uploadId AS uploadId,
            uc.studentId AS studentId,
            su.fullName AS studentName,
            sp.rollNumber AS studentRollNumber,
            sp.section AS studentSection,
            uc.mentorId AS mentorId,
            mu.fullName AS mentorName,
            uc.title AS title,
            uc.certificateType AS certificateType,
            uc.issuer AS issuer,
            uc.eventDate AS eventDate,
            uc.localFilePath AS localFilePath,
            uc.fileName AS fileName,
            uc.mimeType AS mimeType,
            uc.status AS status,
            uc.mentorRemark AS mentorRemark,
            uc.uploadedAt AS uploadedAt,
            uc.reviewedAt AS reviewedAt
        FROM uploaded_certificates uc
        INNER JOIN user_accounts su ON su.id = uc.studentId
        INNER JOIN student_profiles sp ON sp.studentId = uc.studentId
        INNER JOIN user_accounts mu ON mu.id = uc.mentorId
        WHERE uc.mentorId = :mentorId
        ORDER BY CASE uc.status WHEN 'PENDING_VERIFICATION' THEN 0 ELSE 1 END, uc.uploadedAt DESC
        """
    )
    fun observeMentorUploadedCertificates(mentorId: String): Flow<List<UploadedCertificateWithStudent>>

    @Query("SELECT * FROM uploaded_certificates WHERE uploadId = :uploadId LIMIT 1")
    suspend fun getUploadedCertificateById(uploadId: Long): UploadedCertificateEntity?

    @Query(
        """
        UPDATE uploaded_certificates
        SET status = :status,
            mentorRemark = :remark,
            reviewedAt = :reviewedAt
        WHERE uploadId = :uploadId
        """
    )
    suspend fun updateUploadedCertificateVerification(
        uploadId: Long,
        status: String,
        remark: String,
        reviewedAt: Long
    )

    @Query(
        """
        UPDATE uploaded_certificates
        SET mentorId = :newMentorId
        WHERE studentId = :studentId AND status = 'PENDING_VERIFICATION'
        """
    )
    suspend fun reassignPendingCertificatesToMentor(studentId: String, newMentorId: String)

    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserNotifications(userId: String): Flow<List<NotificationEntity>>

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: String)

    // Study Materials & Faculty Updates (visible to all students in department)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyMaterial(material: StudyMaterialEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyMaterials(materials: List<StudyMaterialEntity>)

    @Query("SELECT * FROM study_materials WHERE department = :department ORDER BY updatedAt DESC")
    fun observeDepartmentStudyMaterials(department: String): Flow<List<StudyMaterialEntity>>

    @Query(
        """
        UPDATE study_materials
        SET courseCode = :courseCode,
            courseTitle = :courseTitle,
            title = :title,
            description = :description,
            category = :category,
            localFilePath = :localFilePath,
            fileName = :fileName,
            mimeType = :mimeType,
            isUpdated = 1,
            updatedAt = :updatedAt
        WHERE materialId = :materialId
        """
    )
    suspend fun updateStudyMaterial(
        materialId: Long,
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        localFilePath: String,
        fileName: String,
        mimeType: String,
        updatedAt: Long
    )

    @Query("DELETE FROM study_materials WHERE materialId = :materialId")
    suspend fun deleteStudyMaterial(materialId: Long)

    @Query("SELECT id FROM user_accounts WHERE role = 'STUDENT' AND department = :department")
    suspend fun getDepartmentStudentIds(department: String): List<String>

    // Subject Assignments & Student Submissions Tracking
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignment(assignment: AssignmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignments(assignments: List<AssignmentEntity>): List<Long>

    @Query("SELECT * FROM assignments WHERE department = :department ORDER BY createdAt DESC")
    fun observeDepartmentAssignments(department: String): Flow<List<AssignmentEntity>>

    @Query("SELECT * FROM assignments WHERE assignmentId = :assignmentId LIMIT 1")
    suspend fun getAssignmentById(assignmentId: Long): AssignmentEntity?

    @Query("DELETE FROM assignments WHERE assignmentId = :assignmentId")
    suspend fun deleteAssignment(assignmentId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssignmentSubmission(submission: AssignmentSubmissionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssignmentSubmissions(submissions: List<AssignmentSubmissionEntity>)

    @Query("SELECT * FROM assignment_submissions ORDER BY submittedAt DESC")
    fun observeAllAssignmentSubmissions(): Flow<List<AssignmentSubmissionEntity>>

    @Query("SELECT * FROM assignment_submissions WHERE studentId = :studentId ORDER BY submittedAt DESC")
    fun observeStudentAssignmentSubmissions(studentId: String): Flow<List<AssignmentSubmissionEntity>>

    @Query(
        """
        UPDATE assignment_submissions
        SET status = 'GRADED',
            awardedMarks = :awardedMarks,
            mentorFeedback = :feedback
        WHERE submissionId = :submissionId
        """
    )
    suspend fun gradeAssignmentSubmission(submissionId: Long, awardedMarks: Int?, feedback: String)

    @Query("SELECT sp.studentId FROM student_profiles sp INNER JOIN user_accounts u ON u.id = sp.studentId WHERE u.department = :department AND sp.semester = :semester")
    suspend fun getStudentIdsByDepartmentAndSemester(department: String, semester: Int): List<String>

    // HOD Messaging & Student Broadcast History
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHodBroadcast(broadcast: HodBroadcastEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHodBroadcasts(broadcasts: List<HodBroadcastEntity>)

    @Query("SELECT * FROM hod_broadcasts WHERE department = :department ORDER BY sentAt DESC")
    fun observeDepartmentBroadcasts(department: String): Flow<List<HodBroadcastEntity>>

    // Parent Profiles, Student Remarks & Absence Alert Lookups
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParentProfiles(parents: List<ParentProfileEntity>)

    @Query("SELECT * FROM parent_profiles WHERE parentId = :parentId LIMIT 1")
    fun observeParentProfile(parentId: String): Flow<ParentProfileEntity?>

    @Query("SELECT * FROM parent_profiles WHERE parentId = :parentId LIMIT 1")
    suspend fun getParentProfile(parentId: String): ParentProfileEntity?

    @Query("SELECT parentId FROM parent_profiles WHERE studentId = :studentId")
    suspend fun getParentIdsForStudent(studentId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentRemark(remark: StudentRemarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentRemarks(remarks: List<StudentRemarkEntity>)

    @Query("SELECT * FROM student_remarks WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun observeStudentRemarks(studentId: String): Flow<List<StudentRemarkEntity>>

    // Student & Parent Fees & Scholarship
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudentFeeItems(items: List<StudentFeeItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScholarshipUpdates(updates: List<ScholarshipUpdateEntity>)

    @Query("SELECT * FROM student_fee_items WHERE studentId = :studentId ORDER BY feeId ASC")
    fun observeStudentFeeItems(studentId: String): Flow<List<StudentFeeItemEntity>>

    @Query("SELECT * FROM scholarship_updates WHERE studentId = :studentId ORDER BY scholarshipId ASC")
    fun observeStudentScholarshipUpdates(studentId: String): Flow<List<ScholarshipUpdateEntity>>

    @Query("SELECT studentId FROM attendance_records WHERE sessionId = :sessionId")
    suspend fun getSessionPresentStudentIds(sessionId: String): List<String>

    @Query("SELECT * FROM leave_requests WHERE studentId = :studentId AND status = 'APPROVED'")
    suspend fun getApprovedLeavesForStudent(studentId: String): List<LeaveRequestEntity>

    @Transaction
    suspend fun hodEditStudentAndNotify(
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
        updateUserBasicInfo(studentId, fullName, phone)
        updateStudentProfile(
            studentId = studentId,
            semester = semester,
            section = section,
            cgpa = cgpa,
            mentorId = newMentorId,
            academicStanding = academicStanding,
            mentorNote = mentorNote
        )
        if (newMentorId != oldMentorId) {
            reassignPendingLeavesToMentor(studentId, newMentorId)
            reassignPendingCertificatesToMentor(studentId, newMentorId)
            insertNotification(
                NotificationEntity(
                    userId = studentId,
                    title = "Mentor Assignment Updated",
                    message = "HOD updated your assigned faculty mentor to $newMentorName. Your dashboard, leave, and certificate verification routing now reflect this change.",
                    category = "MENTOR"
                )
            )
            insertNotification(
                NotificationEntity(
                    userId = newMentorId,
                    title = "New Mentee Assigned",
                    message = "$fullName (Sem $semester · Sec $section) has been assigned to your mentorship roster by the HOD.",
                    category = "MENTOR"
                )
            )
        } else {
            insertNotification(
                NotificationEntity(
                    userId = studentId,
                    title = "Academic Profile Updated",
                    message = "HOD updated your department record (Sem $semester · Sec $section · Standing: $academicStanding).",
                    category = "ACADEMIC"
                )
            )
        }
    }

    // Snapshot queries for Neon PostgreSQL cloud synchronization
    @Query("SELECT * FROM user_accounts")
    suspend fun getAllUsersSnapshot(): List<UserAccountEntity>

    @Query("SELECT * FROM attendance_sessions")
    suspend fun getAllSessionsSnapshot(): List<AttendanceSessionEntity>

    @Query("SELECT * FROM attendance_records")
    suspend fun getAllAttendanceRecordsSnapshot(): List<AttendanceRecordEntity>

    @Query("SELECT * FROM leave_requests")
    suspend fun getAllLeaveRequestsSnapshot(): List<LeaveRequestEntity>

    @Query("SELECT * FROM study_materials")
    suspend fun getAllStudyMaterialsSnapshot(): List<StudyMaterialEntity>

    @Query("SELECT * FROM assignments")
    suspend fun getAllAssignmentsSnapshot(): List<AssignmentEntity>

    @Query("SELECT * FROM hod_broadcasts")
    suspend fun getAllHodBroadcastsSnapshot(): List<HodBroadcastEntity>

    @Query("SELECT * FROM student_remarks")
    suspend fun getAllStudentRemarksSnapshot(): List<StudentRemarkEntity>

    @Query("SELECT * FROM uploaded_certificates")
    suspend fun getAllUploadedCertificatesSnapshot(): List<UploadedCertificateEntity>

    // Admin System Diagnostics, Error/Bug Tracker & Security Audit
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminSystemEvents(events: List<AdminSystemEventEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminSystemEvent(event: AdminSystemEventEntity): Long

    @Query("SELECT * FROM admin_system_events ORDER BY createdAt DESC")
    fun observeAllAdminSystemEvents(): Flow<List<AdminSystemEventEntity>>

    @Query("UPDATE admin_system_events SET status = :status, resolvedAt = :resolvedAt WHERE eventId = :eventId")
    suspend fun updateAdminSystemEventStatus(eventId: Long, status: String, resolvedAt: Long?)

    @Query("SELECT * FROM student_fee_items")
    suspend fun getAllFeeItemsSnapshot(): List<StudentFeeItemEntity>

    @Query("SELECT * FROM student_extended_profiles")
    suspend fun getAllExtendedProfilesSnapshot(): List<StudentExtendedProfileEntity>
}
