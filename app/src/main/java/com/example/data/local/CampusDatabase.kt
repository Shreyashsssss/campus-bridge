package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AcademicMarkEntity
import com.example.data.model.AssignmentEntity
import com.example.data.model.AssignmentSubmissionEntity
import com.example.data.model.AttendanceMethods
import com.example.data.model.AttendanceRecordEntity
import com.example.data.model.AttendanceSessionEntity
import com.example.data.model.CertificateEntity
import com.example.data.model.CertificateVerificationStatuses
import com.example.data.model.CourseEntity
import com.example.data.model.HodBroadcastEntity
import com.example.data.model.LeaveRequestEntity
import com.example.data.model.LeaveStatuses
import com.example.data.model.MentorProfileEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.ParentProfileEntity
import com.example.data.model.RemarkCategories
import com.example.data.model.SemesterMarkSheetEntity
import com.example.data.model.StudentExtendedProfileEntity
import com.example.data.model.StudentProfileEntity
import com.example.data.model.StudentRemarkEntity
import com.example.data.model.StudyMaterialCategories
import com.example.data.model.StudyMaterialEntity
import com.example.data.model.UploadedCertificateEntity
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRoles

@Database(
    entities = [
        UserAccountEntity::class,
        MentorProfileEntity::class,
        StudentProfileEntity::class,
        CourseEntity::class,
        AcademicMarkEntity::class,
        AttendanceSessionEntity::class,
        AttendanceRecordEntity::class,
        LeaveRequestEntity::class,
        CertificateEntity::class,
        NotificationEntity::class,
        UploadedCertificateEntity::class,
        StudentExtendedProfileEntity::class,
        SemesterMarkSheetEntity::class,
        StudyMaterialEntity::class,
        AssignmentEntity::class,
        AssignmentSubmissionEntity::class,
        HodBroadcastEntity::class,
        ParentProfileEntity::class,
        StudentRemarkEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class CampusDatabase : RoomDatabase() {
    abstract fun campusDao(): CampusDao

    companion object {
        @Volatile
        private var INSTANCE: CampusDatabase? = null

        fun getInstance(context: Context): CampusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CampusDatabase::class.java,
                    "campus_bridge_erp.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object CampusSeedData {
    const val DEFAULT_DEPARTMENT = "Computer Science & Engineering"

    suspend fun seedIfEmpty(dao: CampusDao) {
        if (dao.getUserCount() > 0) return

        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L

        val users = listOf(
            // HOD
            UserAccountEntity(
                id = "hod_01",
                loginId = "HOD01",
                email = "hod@campusbridge.edu",
                password = "hod123",
                fullName = "Dr. Kavita Deshmukh",
                role = UserRoles.HOD,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98201 11001"
            ),
            // Mentors
            UserAccountEntity(
                id = "mnt_01",
                loginId = "MNT101",
                email = "arjun.mentor@campusbridge.edu",
                password = "mentor123",
                fullName = "Prof. Arjun Kulkarni",
                role = UserRoles.MENTOR,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98201 22101"
            ),
            UserAccountEntity(
                id = "mnt_02",
                loginId = "MNT102",
                email = "meera.mentor@campusbridge.edu",
                password = "mentor123",
                fullName = "Dr. Meera Iyer",
                role = UserRoles.MENTOR,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98201 22102"
            ),
            UserAccountEntity(
                id = "mnt_03",
                loginId = "MNT103",
                email = "rohan.mentor@campusbridge.edu",
                password = "mentor123",
                fullName = "Prof. Rohan Verma",
                role = UserRoles.MENTOR,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98201 22103"
            ),
            // Students
            UserAccountEntity(
                id = "stu_01",
                loginId = "STU202601",
                email = "aarav@campusbridge.edu",
                password = "student123",
                fullName = "Aarav Sharma",
                role = UserRoles.STUDENT,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98110 44001"
            ),
            UserAccountEntity(
                id = "stu_02",
                loginId = "STU202602",
                email = "ananya@campusbridge.edu",
                password = "student123",
                fullName = "Ananya Nair",
                role = UserRoles.STUDENT,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98110 44002"
            ),
            UserAccountEntity(
                id = "stu_03",
                loginId = "STU202603",
                email = "kabir@campusbridge.edu",
                password = "student123",
                fullName = "Kabir Mehta",
                role = UserRoles.STUDENT,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98110 44003"
            ),
            UserAccountEntity(
                id = "stu_04",
                loginId = "STU202604",
                email = "diya@campusbridge.edu",
                password = "student123",
                fullName = "Diya Patel",
                role = UserRoles.STUDENT,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98110 44004"
            ),
            UserAccountEntity(
                id = "stu_05",
                loginId = "STU202605",
                email = "vikram@campusbridge.edu",
                password = "student123",
                fullName = "Vikram Rao",
                role = UserRoles.STUDENT,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98110 44005"
            ),
            UserAccountEntity(
                id = "stu_06",
                loginId = "STU202606",
                email = "sneha@campusbridge.edu",
                password = "student123",
                fullName = "Sneha Joshi",
                role = UserRoles.STUDENT,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98110 44006"
            ),
            // Parents (Linked to Students)
            UserAccountEntity(
                id = "par_01",
                loginId = "PAR202601",
                email = "parent.aarav@campusbridge.edu",
                password = "parent123",
                fullName = "Mr. Rajesh Sharma",
                role = UserRoles.PARENT,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98110 99001"
            ),
            UserAccountEntity(
                id = "par_02",
                loginId = "PAR202602",
                email = "parent.ananya@campusbridge.edu",
                password = "parent123",
                fullName = "Mrs. Lakshmi Nair",
                role = UserRoles.PARENT,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98470 44556"
            ),
            UserAccountEntity(
                id = "par_03",
                loginId = "PAR202603",
                email = "parent.kabir@campusbridge.edu",
                password = "parent123",
                fullName = "Mr. Suresh Mehta",
                role = UserRoles.PARENT,
                department = DEFAULT_DEPARTMENT,
                phone = "+91 98220 77103"
            )
        )

        val parentProfiles = listOf(
            ParentProfileEntity(parentId = "par_01", studentId = "stu_01", relation = "Father"),
            ParentProfileEntity(parentId = "par_02", studentId = "stu_02", relation = "Mother"),
            ParentProfileEntity(parentId = "par_03", studentId = "stu_03", relation = "Father")
        )

        val mentors = listOf(
            MentorProfileEntity(
                mentorId = "mnt_01",
                employeeCode = "FAC-CSE-101",
                designation = "Associate Professor",
                specialization = "Distributed Systems & Cloud",
                cabinNumber = "Block A · Room 304"
            ),
            MentorProfileEntity(
                mentorId = "mnt_02",
                employeeCode = "FAC-CSE-102",
                designation = "Professor",
                specialization = "Machine Learning & Data Mining",
                cabinNumber = "Block A · Room 312"
            ),
            MentorProfileEntity(
                mentorId = "mnt_03",
                employeeCode = "FAC-CSE-103",
                designation = "Assistant Professor",
                specialization = "Network Security & Cryptography",
                cabinNumber = "Block B · Room 208"
            )
        )

        val students = listOf(
            StudentProfileEntity(
                studentId = "stu_01",
                rollNumber = "CSE23A001",
                semester = 6,
                section = "A",
                batch = "2023–2027",
                cgpa = 8.94,
                mentorId = "mnt_01",
                mentorNote = "Consistent lab performance; shortlisted for distributed systems capstone.",
                academicStanding = "Honors"
            ),
            StudentProfileEntity(
                studentId = "stu_02",
                rollNumber = "CSE23A002",
                semester = 6,
                section = "A",
                batch = "2023–2027",
                cgpa = 9.21,
                mentorId = "mnt_01",
                mentorNote = "Top performer in algorithms and mobile engineering.",
                academicStanding = "Dean's List"
            ),
            StudentProfileEntity(
                studentId = "stu_03",
                rollNumber = "CSE23B014",
                semester = 6,
                section = "B",
                batch = "2023–2027",
                cgpa = 7.42,
                mentorId = "mnt_02",
                mentorNote = "Needs closer attendance monitoring in morning lectures.",
                academicStanding = "Watchlist"
            ),
            StudentProfileEntity(
                studentId = "stu_04",
                rollNumber = "CSE23B019",
                semester = 6,
                section = "B",
                batch = "2023–2027",
                cgpa = 8.65,
                mentorId = "mnt_02",
                mentorNote = "Strong ML research aptitude; preparing symposium paper.",
                academicStanding = "Good Standing"
            ),
            StudentProfileEntity(
                studentId = "stu_05",
                rollNumber = "CSE23A027",
                semester = 6,
                section = "A",
                batch = "2023–2027",
                cgpa = 7.18,
                mentorId = "mnt_03",
                mentorNote = "Advised to attend remedial database labs this month.",
                academicStanding = "Watchlist"
            ),
            StudentProfileEntity(
                studentId = "stu_06",
                rollNumber = "CSE23B031",
                semester = 6,
                section = "B",
                batch = "2023–2027",
                cgpa = 8.81,
                mentorId = "mnt_03",
                mentorNote = "Leads cybersecurity club CTF workshops.",
                academicStanding = "Honors"
            )
        )

        val courses = listOf(
            CourseEntity("crs_cs601", "CS601", "Distributed Systems", 4, 6, DEFAULT_DEPARTMENT, "mnt_01", "Mon / Wed", "09:30 – 10:30", "LH-201"),
            CourseEntity("crs_cs602", "CS602", "Machine Learning", 4, 6, DEFAULT_DEPARTMENT, "mnt_02", "Mon / Thu", "11:00 – 12:00", "LH-204"),
            CourseEntity("crs_cs603", "CS603", "Network Security", 3, 6, DEFAULT_DEPARTMENT, "mnt_03", "Tue / Thu", "14:00 – 15:00", "Lab-302"),
            CourseEntity("crs_cs604", "CS604", "Mobile Systems Engineering", 3, 6, DEFAULT_DEPARTMENT, "mnt_01", "Tue / Fri", "10:30 – 11:30", "Lab-105"),
            CourseEntity("crs_cs605", "CS605", "Database Internals", 4, 6, DEFAULT_DEPARTMENT, "mnt_02", "Wed / Fri", "15:00 – 16:00", "LH-108")
        )

        // Marks for all 6 students across 5 courses
        val marks = mutableListOf<AcademicMarkEntity>()
        val scoreMatrix = mapOf(
            "stu_01" to listOf(Pair(36, 54), Pair(34, 51), Pair(35, 50), Pair(38, 56), Pair(33, 52)),
            "stu_02" to listOf(Pair(38, 57), Pair(37, 55), Pair(36, 54), Pair(39, 57), Pair(37, 53)),
            "stu_03" to listOf(Pair(28, 44), Pair(30, 45), Pair(27, 43), Pair(31, 46), Pair(26, 42)),
            "stu_04" to listOf(Pair(35, 52), Pair(37, 54), Pair(33, 49), Pair(35, 51), Pair(34, 50)),
            "stu_05" to listOf(Pair(26, 42), Pair(29, 43), Pair(28, 44), Pair(30, 44), Pair(25, 41)),
            "stu_06" to listOf(Pair(35, 53), Pair(34, 52), Pair(38, 56), Pair(35, 51), Pair(34, 53))
        )
        scoreMatrix.forEach { (studentId, scores) ->
            courses.forEachIndexed { idx, course ->
                val (internal, external) = scores[idx]
                val total = internal + external
                val grade = when {
                    total >= 90 -> "O"
                    total >= 80 -> "A+"
                    total >= 70 -> "A"
                    total >= 60 -> "B+"
                    else -> "B"
                }
                marks.add(
                    AcademicMarkEntity(
                        studentId = studentId,
                        courseId = course.courseId,
                        internalScore = internal,
                        externalScore = external,
                        grade = grade
                    )
                )
            }
        }

        // Seed 12 historical closed sessions across recent days + 1 active campus session
        val isoDateFmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        fun isoDateDaysAgo(daysAgo: Int): String = isoDateFmt.format(java.util.Date(now - daysAgo * dayMs))

        val campusLat = 18.5204
        val campusLng = 73.8567
        val sessions = mutableListOf<AttendanceSessionEntity>()
        val dayOffsets = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12)
        dayOffsets.forEachIndexed { idx, daysAgo ->
            val course = courses[idx % courses.size]
            val startTs = now - daysAgo * dayMs
            sessions.add(
                AttendanceSessionEntity(
                    sessionId = "SES-${course.code}-D${daysAgo}",
                    courseId = course.courseId,
                    mentorId = course.mentorId,
                    classroom = course.classroom,
                    campusName = "Main Academic Block",
                    latitude = campusLat,
                    longitude = campusLng,
                    radiusMeters = 150.0,
                    secretSeed = "SEED_${course.code}_$daysAgo",
                    startedAt = startTs,
                    expiresAt = startTs + 3_600_000L,
                    isActive = false
                )
            )
        }
        // Active session hosted by Prof. Arjun Kulkarni (Mentors can also start new sessions anchored to their live GPS)
        sessions.add(
            AttendanceSessionEntity(
                sessionId = "SES-CS601-LIVE",
                courseId = "crs_cs601",
                mentorId = "mnt_01",
                classroom = "LH-201",
                campusName = "Main Academic Block",
                latitude = campusLat,
                longitude = campusLng,
                radiusMeters = 200.0,
                secretSeed = "CB_LIVE_CS601_9F4A",
                startedAt = now - 300_000L,
                expiresAt = now + 7_200_000L,
                isActive = true
            )
        )

        // Seed realistic attendance records so calendar shows Present (green), Absent (red), and On Leave (grey)
        val historicalSessions = sessions.filter { !it.isActive }
        val attendanceRecords = mutableListOf<AttendanceRecordEntity>()
        // Per-student indices of historicalSessions attended (indices 0..11 correspond to 1..12 days ago)
        val attendedIndicesByStudent = mapOf(
            "stu_01" to listOf(0, 1, 3, 4, 7, 8, 10, 11), // Days 2(idx1),1(idx0) Present; idx2(3d ago) & idx9(10d ago) Absent; idx5-6(6-7d ago) On Leave
            "stu_02" to listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10),
            "stu_03" to listOf(0, 2, 4, 7, 9, 11),
            "stu_04" to listOf(0, 1, 2, 3, 6, 7, 8, 9, 10),
            "stu_05" to listOf(0, 1, 3, 5, 8, 10, 11),
            "stu_06" to listOf(0, 1, 2, 4, 5, 6, 8, 9, 10, 11)
        )
        attendedIndicesByStudent.forEach { (studentId, indices) ->
            indices.forEachIndexed { idx, sesIndex ->
                val session = historicalSessions[sesIndex]
                attendanceRecords.add(
                    AttendanceRecordEntity(
                        sessionId = session.sessionId,
                        studentId = studentId,
                        courseId = session.courseId,
                        status = "PRESENT",
                        verificationMethod = AttendanceMethods.TWO_FACTOR_GPS_QR,
                        distanceMeters = 14.5 + (idx * 2.8),
                        capturedLat = session.latitude + 0.0001,
                        capturedLng = session.longitude + 0.0001,
                        verifiedAt = session.startedAt + 240_000L
                    )
                )
            }
        }

        // Leave Requests demonstrating all stages + approved past leaves visible in grey on calendar
        val leaves = listOf(
            LeaveRequestEntity(
                studentId = "stu_01",
                mentorId = "mnt_01",
                leaveType = "Medical Leave",
                startDate = isoDateDaysAgo(7),
                endDate = isoDateDaysAgo(6),
                reason = "Recovered from viral fever with campus clinic note.",
                status = LeaveStatuses.APPROVED,
                mentorRemark = "Medical certificate verified; approved.",
                hodRemark = "Final leave approval granted by HOD.",
                createdAt = now - 9 * dayMs,
                updatedAt = now - 8 * dayMs
            ),
            LeaveRequestEntity(
                studentId = "stu_01",
                mentorId = "mnt_01",
                leaveType = "Medical Leave",
                startDate = isoDateDaysAgo(-2),
                endDate = isoDateDaysAgo(-3),
                reason = "Dental surgery recovery with doctor prescription.",
                status = LeaveStatuses.PENDING_MENTOR,
                createdAt = now - 5 * 3_600_000L,
                updatedAt = now - 5 * 3_600_000L
            ),
            LeaveRequestEntity(
                studentId = "stu_02",
                mentorId = "mnt_01",
                leaveType = "Academic Duty",
                startDate = isoDateDaysAgo(-5),
                endDate = isoDateDaysAgo(-7),
                reason = "Representing department at National Smart Campus Hackathon.",
                status = LeaveStatuses.PENDING_HOD,
                mentorRemark = "Verified official hackathon invitation; recommended for approval.",
                createdAt = now - 2 * dayMs,
                updatedAt = now - dayMs
            ),
            LeaveRequestEntity(
                studentId = "stu_04",
                mentorId = "mnt_02",
                leaveType = "Personal Leave",
                startDate = isoDateDaysAgo(6),
                endDate = isoDateDaysAgo(5),
                reason = "Attending sister's convocation ceremony.",
                status = LeaveStatuses.APPROVED,
                mentorRemark = "Attendance above 80%, approved at mentor level.",
                hodRemark = "Final approval granted by HOD.",
                createdAt = now - 12 * dayMs,
                updatedAt = now - 10 * dayMs
            ),
            LeaveRequestEntity(
                studentId = "stu_03",
                mentorId = "mnt_02",
                leaveType = "Casual Leave",
                startDate = isoDateDaysAgo(-4),
                endDate = isoDateDaysAgo(-5),
                reason = "Out-of-town family travel.",
                status = LeaveStatuses.PENDING_MENTOR,
                createdAt = now - 8 * 3_600_000L,
                updatedAt = now - 8 * 3_600_000L
            ),
            LeaveRequestEntity(
                studentId = "stu_06",
                mentorId = "mnt_03",
                leaveType = "Academic Duty",
                startDate = isoDateDaysAgo(-8),
                endDate = isoDateDaysAgo(-9),
                reason = "Presenting workshop at regional security summit.",
                status = LeaveStatuses.PENDING_HOD,
                mentorRemark = "Approved by mentor; forwarded to HOD for final sign-off.",
                createdAt = now - 3 * dayMs,
                updatedAt = now - 18 * 3_600_000L
            )
        )

        // Certificates for each student
        val certificates = mutableListOf<CertificateEntity>()
        students.forEach { stu ->
            certificates.addAll(
                listOf(
                    CertificateEntity(
                        certificateId = "cert_bon_${stu.studentId}",
                        studentId = stu.studentId,
                        title = "Bonafide Student Certificate",
                        certificateCode = "CB-BON-${stu.rollNumber}",
                        category = "Official Enrollment",
                        issuedDate = "2026-09-12",
                        status = "Verified",
                        description = "Confirms active full-time enrollment in Semester ${stu.semester}, $DEFAULT_DEPARTMENT (${stu.batch})."
                    ),
                    CertificateEntity(
                        certificateId = "cert_grd_${stu.studentId}",
                        studentId = stu.studentId,
                        title = "Semester Grade Transcript",
                        certificateCode = "CB-TRN-${stu.rollNumber}",
                        category = "Academic Record",
                        issuedDate = "2026-11-18",
                        status = "Verified",
                        description = "Provisional cumulative transcript summarizing current semester internal/external scores and CGPA ${stu.cgpa}."
                    ),
                    CertificateEntity(
                        certificateId = "cert_att_${stu.studentId}",
                        studentId = stu.studentId,
                        title = "Attendance Standing Report",
                        certificateCode = "CB-ATT-${stu.rollNumber}",
                        category = "Attendance Verification",
                        issuedDate = "2026-12-01",
                        status = "Verified",
                        description = "Two-factor GPS and Dynamic QR verified attendance clearance dossier."
                    ),
                    CertificateEntity(
                        certificateId = "cert_cnd_${stu.studentId}",
                        studentId = stu.studentId,
                        title = "Character & Conduct Certificate",
                        certificateCode = "CB-CND-${stu.rollNumber}",
                        category = "Department Clearance",
                        issuedDate = "2026-10-05",
                        status = "Verified",
                        description = "Issued by the Office of the Head of Department certifying exemplary academic conduct."
                    )
                )
            )
        }

        // Initial notifications
        val notifications = listOf(
            NotificationEntity(
                userId = "stu_01",
                title = "Live Attendance Session Active",
                message = "CS601 Distributed Systems (LH-201) is accepting 2FA GPS + Dynamic QR check-ins.",
                category = "ATTENDANCE",
                createdAt = now - 300_000L
            ),
            NotificationEntity(
                userId = "stu_01",
                title = "Leave Request Submitted",
                message = "Your Medical Leave (2026-12-04 to 2026-12-05) is awaiting review from Prof. Arjun Kulkarni.",
                category = "LEAVE",
                createdAt = now - 5 * 3_600_000L
            ),
            NotificationEntity(
                userId = "stu_02",
                title = "Mentor Approved Leave",
                message = "Prof. Arjun Kulkarni approved your Academic Duty leave and escalated it to HOD for final sign-off.",
                category = "LEAVE",
                createdAt = now - dayMs
            ),
            NotificationEntity(
                userId = "mnt_01",
                title = "Pending Leave Review",
                message = "Aarav Sharma (CSE23A001) submitted a Medical Leave application requiring your approval.",
                category = "LEAVE",
                createdAt = now - 5 * 3_600_000L
            ),
            NotificationEntity(
                userId = "hod_01",
                title = "2 Leave Requests Awaiting Final Approval",
                message = "Mentor-verified leaves from Ananya Nair and Sneha Joshi are ready for HOD decision.",
                category = "LEAVE",
                createdAt = now - 18 * 3_600_000L
            ),
            // Parent Absence & Remark Notifications
            NotificationEntity(
                userId = "par_01",
                title = "Absence Alert · Aarav Sharma",
                message = "Aarav Sharma (CSE23A001) was marked ABSENT on ${isoDateDaysAgo(3)} for CS603 Network Security (Lab-302) with no 2FA check-in and no approved leave.",
                category = "ABSENT_ALERT",
                createdAt = now - 3 * dayMs + 3_600_000L
            ),
            NotificationEntity(
                userId = "par_01",
                title = "Absence Alert · Aarav Sharma",
                message = "Aarav Sharma (CSE23A001) was marked ABSENT on ${isoDateDaysAgo(10)} for CS605 Database Internals (LH-108) with no approved leave.",
                category = "ABSENT_ALERT",
                isRead = true,
                createdAt = now - 10 * dayMs + 3_600_000L
            ),
            NotificationEntity(
                userId = "par_01",
                title = "New Mentor Remark · Aarav Sharma",
                message = "Prof. Arjun Kulkarni added an Academic remark: Consistent lab performance; shortlisted for distributed systems capstone.",
                category = "REMARK",
                createdAt = now - 2 * dayMs
            ),
            NotificationEntity(
                userId = "par_02",
                title = "Appreciation Remark · Ananya Nair",
                message = "Prof. Arjun Kulkarni commended Ananya Nair for top performance in Algorithms and Mobile Systems Engineering.",
                category = "REMARK",
                createdAt = now - dayMs
            ),
            NotificationEntity(
                userId = "par_03",
                title = "Absence Alert · Kabir Mehta",
                message = "Kabir Mehta (CSE23B014) was marked ABSENT on ${isoDateDaysAgo(2)} for CS602 Machine Learning (LH-204). Overall attendance is below 75%.",
                category = "ABSENT_ALERT",
                createdAt = now - 2 * dayMs + 3_600_000L
            ),
            NotificationEntity(
                userId = "par_03",
                title = "Absence Alert · Kabir Mehta",
                message = "Kabir Mehta (CSE23B014) was marked ABSENT on ${isoDateDaysAgo(4)} for CS604 Mobile Systems Engineering (Lab-105).",
                category = "ABSENT_ALERT",
                createdAt = now - 4 * dayMs + 3_600_000L
            )
        )

        val studentRemarks = listOf(
            StudentRemarkEntity(
                studentId = "stu_01",
                authorId = "mnt_01",
                authorName = "Prof. Arjun Kulkarni",
                authorRole = UserRoles.MENTOR,
                category = RemarkCategories.APPRECIATION,
                remarkText = "Consistent lab performance in CS601 Distributed Systems; shortlisted for the department capstone showcase.",
                createdAt = now - 2 * dayMs
            ),
            StudentRemarkEntity(
                studentId = "stu_01",
                authorId = "mnt_01",
                authorName = "Prof. Arjun Kulkarni",
                authorRole = UserRoles.MENTOR,
                category = RemarkCategories.ATTENDANCE,
                remarkText = "Missed Network Security lab on ${isoDateDaysAgo(3)}. Advised to keep attendance well above 80% before mid-semester practicals.",
                createdAt = now - 3 * dayMs
            ),
            StudentRemarkEntity(
                studentId = "stu_01",
                authorId = "hod_01",
                authorName = "Dr. Kavita Deshmukh",
                authorRole = UserRoles.HOD,
                category = RemarkCategories.ACADEMIC,
                remarkText = "Maintaining Honors standing (8.94 CGPA) in Semester 6. Encouraged to submit SIH certificate verification promptly.",
                createdAt = now - 6 * dayMs
            ),
            StudentRemarkEntity(
                studentId = "stu_02",
                authorId = "mnt_01",
                authorName = "Prof. Arjun Kulkarni",
                authorRole = UserRoles.MENTOR,
                category = RemarkCategories.APPRECIATION,
                remarkText = "Top performer in algorithms and mobile engineering. Representing CSE at the National Smart Campus Hackathon.",
                createdAt = now - dayMs
            ),
            StudentRemarkEntity(
                studentId = "stu_02",
                authorId = "hod_01",
                authorName = "Dr. Kavita Deshmukh",
                authorRole = UserRoles.HOD,
                category = RemarkCategories.ACADEMIC,
                remarkText = "Dean's List distinction with 9.21 CGPA and exemplary punctuality across all subjects.",
                createdAt = now - 5 * dayMs
            ),
            StudentRemarkEntity(
                studentId = "stu_03",
                authorId = "mnt_02",
                authorName = "Dr. Meera Iyer",
                authorRole = UserRoles.MENTOR,
                category = RemarkCategories.ATTENDANCE,
                remarkText = "Needs closer attendance monitoring in morning lectures. Currently below the 75% mandatory attendance threshold.",
                createdAt = now - 2 * dayMs
            ),
            StudentRemarkEntity(
                studentId = "stu_03",
                authorId = "hod_01",
                authorName = "Dr. Kavita Deshmukh",
                authorRole = UserRoles.HOD,
                category = RemarkCategories.CONDUCT,
                remarkText = "Placed on academic attendance watchlist. Parent meeting recommended if attendance does not improve this fortnight.",
                createdAt = now - 4 * dayMs
            )
        )

        val uploadedCertificates = listOf(
            UploadedCertificateEntity(
                studentId = "stu_01",
                mentorId = "mnt_01",
                title = "Smart India Hackathon — Regional Finalist",
                certificateType = "Achievement",
                issuer = "AICTE & Ministry of Education",
                eventDate = isoDateDaysAgo(14),
                localFilePath = "",
                fileName = "SIH_2026_Finalist_Aarav.pdf",
                mimeType = "application/pdf",
                status = CertificateVerificationStatuses.PENDING_VERIFICATION,
                uploadedAt = now - 6 * 3_600_000L
            ),
            UploadedCertificateEntity(
                studentId = "stu_02",
                mentorId = "mnt_01",
                title = "IEEE Cloud & Distributed Systems Workshop",
                certificateType = "Participation",
                issuer = "IEEE Student Chapter",
                eventDate = isoDateDaysAgo(21),
                localFilePath = "",
                fileName = "IEEE_Cloud_Workshop_Ananya.jpg",
                mimeType = "image/jpeg",
                status = CertificateVerificationStatuses.VERIFIED,
                mentorRemark = "Verified original event credential.",
                uploadedAt = now - 10 * dayMs,
                reviewedAt = now - 9 * dayMs
            )
        )

        val extendedProfiles = listOf(
            // Primary student STU202601 starts with basic institutional info only so student fills details at login
            StudentExtendedProfileEntity(
                studentId = "stu_01",
                branch = DEFAULT_DEPARTMENT
            ),
            // Secondary student STU202602 seeded with detailed record as an example
            StudentExtendedProfileEntity(
                studentId = "stu_02",
                dateOfBirth = "2005-04-18",
                branch = DEFAULT_DEPARTMENT,
                academicYear = "3rd Year",
                bloodGroup = "O+",
                fatherName = "Rajesh Nair",
                motherName = "Lakshmi Nair",
                localAddress = "Hostel Block C, Room 214, Campus Bridge University",
                permanentAddress = "42 Marine Drive, Kochi, Kerala 682031",
                fatherPhone = "+91 98470 11223",
                motherPhone = "+91 98470 44556",
                guardianPhone = "+91 98470 11223",
                educationTenth = "CBSE · 96.4% (2021)",
                educationTwelfth = "CBSE · 94.8% PCM (2023)",
                educationOther = "JEE Main 98.6 Percentile"
            )
        )

        val semesterMarkSheets = listOf(
            SemesterMarkSheetEntity(
                studentId = "stu_02",
                semesterNumber = 1,
                sgpaOrPercentage = "9.10 SGPA",
                academicYearLabel = "2023–24",
                fileName = "Sem1_MarkSheet_Ananya.pdf",
                mimeType = "application/pdf",
                uploadedAt = now - 30 * dayMs
            ),
            SemesterMarkSheetEntity(
                studentId = "stu_02",
                semesterNumber = 2,
                sgpaOrPercentage = "9.28 SGPA",
                academicYearLabel = "2023–24",
                fileName = "Sem2_MarkSheet_Ananya.pdf",
                mimeType = "application/pdf",
                uploadedAt = now - 20 * dayMs
            )
        )

        val studyMaterials = listOf(
            StudyMaterialEntity(
                department = DEFAULT_DEPARTMENT,
                courseCode = "CS601",
                courseTitle = "Distributed Systems",
                title = "Unit 3 · Consensus Algorithms, Paxos & Raft Notes",
                description = "Complete lecture notes covering leader election, log replication, safety guarantees, and solved exam questions for Unit 3.",
                category = StudyMaterialCategories.LECTURE_NOTES,
                uploadedByUserId = "mnt_01",
                uploadedByName = "Prof. Arjun Kulkarni",
                uploadedByRole = UserRoles.MENTOR,
                fileName = "CS601_Unit3_Consensus_Raft_Notes.pdf",
                mimeType = "application/pdf",
                createdAt = now - 4 * 3_600_000L,
                updatedAt = now - 4 * 3_600_000L
            ),
            StudyMaterialEntity(
                department = DEFAULT_DEPARTMENT,
                courseCode = "ALL",
                courseTitle = "Department Academic Notice",
                title = "Internal Practical Schedule & Submission Update",
                description = "Mid-semester practical evaluations for Semester 6 labs will begin next Monday. Please bring your signed lab journals and project demos.",
                category = StudyMaterialCategories.UPDATE,
                uploadedByUserId = "hod_01",
                uploadedByName = "Dr. Kavita Deshmukh",
                uploadedByRole = UserRoles.HOD,
                isUpdated = true,
                createdAt = now - 2 * dayMs,
                updatedAt = now - 2 * 3_600_000L
            ),
            StudyMaterialEntity(
                department = DEFAULT_DEPARTMENT,
                courseCode = "CS602",
                courseTitle = "Machine Learning",
                title = "Assignment 4 · Support Vector Machines & Kernel Tricks",
                description = "Solve all 5 numerical problems and submit your Jupyter notebook observations before Friday 5:00 PM.",
                category = StudyMaterialCategories.ASSIGNMENT,
                uploadedByUserId = "mnt_02",
                uploadedByName = "Dr. Meera Iyer",
                uploadedByRole = UserRoles.MENTOR,
                fileName = "CS602_Assignment4_SVM.pdf",
                mimeType = "application/pdf",
                createdAt = now - dayMs,
                updatedAt = now - dayMs
            ),
            StudyMaterialEntity(
                department = DEFAULT_DEPARTMENT,
                courseCode = "CS603",
                courseTitle = "Network Security",
                title = "TLS 1.3 Handshake & Public Key Cryptography Handbook",
                description = "Concise reference sheet on RSA, Diffie-Hellman key exchange, X.509 certificates, and Wireshark packet capture exercises.",
                category = StudyMaterialCategories.SYLLABUS,
                uploadedByUserId = "mnt_03",
                uploadedByName = "Prof. Rohan Verma",
                uploadedByRole = UserRoles.MENTOR,
                fileName = "CS603_TLS13_Crypto_Reference.pdf",
                mimeType = "application/pdf",
                createdAt = now - 3 * dayMs,
                updatedAt = now - 3 * dayMs
            )
        )

        val assignments = listOf(
            AssignmentEntity(
                department = DEFAULT_DEPARTMENT,
                courseId = "crs_cs601",
                courseCode = "CS601",
                courseTitle = "Distributed Systems",
                semester = 6,
                title = "Raft Leader Election & Fault Tolerance Report",
                instructions = "Analyze split-vote scenarios in a 5-node Raft cluster and submit a 2-page PDF diagram with state transition logs.",
                dueDate = isoDateDaysAgo(-4),
                maxMarks = 20,
                createdByUserId = "mnt_01",
                createdByName = "Prof. Arjun Kulkarni",
                fileName = "CS601_Raft_Assignment_Prompt.pdf",
                mimeType = "application/pdf",
                createdAt = now - 2 * dayMs
            ),
            AssignmentEntity(
                department = DEFAULT_DEPARTMENT,
                courseId = "crs_cs602",
                courseCode = "CS602",
                courseTitle = "Machine Learning",
                semester = 6,
                title = "SVM Kernel Comparison & Confusion Matrix Lab",
                instructions = "Compare Linear, RBF, and Polynomial kernels on the Iris & Breast Cancer datasets and upload your evaluation summary.",
                dueDate = isoDateDaysAgo(-6),
                maxMarks = 25,
                createdByUserId = "mnt_02",
                createdByName = "Dr. Meera Iyer",
                createdAt = now - dayMs
            ),
            AssignmentEntity(
                department = DEFAULT_DEPARTMENT,
                courseId = "crs_cs604",
                courseCode = "CS604",
                courseTitle = "Mobile Systems Engineering",
                semester = 6,
                title = "Offline-First Room + Flow Architecture Case Study",
                instructions = "Document your reactive local-first synchronization strategy and submit screenshots or PDF report.",
                dueDate = isoDateDaysAgo(-2),
                maxMarks = 15,
                createdByUserId = "mnt_01",
                createdByName = "Prof. Arjun Kulkarni",
                createdAt = now - 3 * dayMs
            )
        )

        dao.insertUsers(users)
        dao.insertMentors(mentors)
        dao.insertStudents(students)
        dao.insertParentProfiles(parentProfiles)
        dao.insertStudentRemarks(studentRemarks)
        dao.insertStudentExtendedProfiles(extendedProfiles)
        dao.insertSemesterMarkSheets(semesterMarkSheets)
        dao.insertCourses(courses)
        dao.insertMarks(marks)
        dao.insertSessions(sessions)
        dao.insertAttendanceRecords(attendanceRecords)
        dao.insertLeaveRequests(leaves)
        dao.insertCertificates(certificates)
        dao.insertUploadedCertificates(uploadedCertificates)
        dao.insertStudyMaterials(studyMaterials)
        val assignmentIds = dao.insertAssignments(assignments)
        if (assignmentIds.size >= 3) {
            val submissions = listOf(
                AssignmentSubmissionEntity(
                    assignmentId = assignmentIds[0],
                    studentId = "stu_02",
                    submissionNote = "Attached full 5-node Raft election timeline and failover trace.",
                    fileName = "Ananya_CS601_Raft_Report.pdf",
                    mimeType = "application/pdf",
                    status = "GRADED",
                    awardedMarks = 19,
                    mentorFeedback = "Clear diagrams and accurate safety proof.",
                    submittedAt = now - 16 * 3_600_000L
                ),
                AssignmentSubmissionEntity(
                    assignmentId = assignmentIds[0],
                    studentId = "stu_04",
                    submissionNote = "Submitted Raft consensus report with heartbeat timing calculations.",
                    fileName = "Diya_Raft_Analysis.pdf",
                    mimeType = "application/pdf",
                    status = "SUBMITTED",
                    submittedAt = now - 8 * 3_600_000L
                ),
                AssignmentSubmissionEntity(
                    assignmentId = assignmentIds[0],
                    studentId = "stu_06",
                    submissionNote = "Uploaded simulation screenshots and partition recovery summary.",
                    fileName = "Sneha_CS601_Submission.pdf",
                    mimeType = "application/pdf",
                    status = "SUBMITTED",
                    submittedAt = now - 4 * 3_600_000L
                ),
                AssignmentSubmissionEntity(
                    assignmentId = assignmentIds[1],
                    studentId = "stu_02",
                    submissionNote = "RBF kernel achieved 97.4% accuracy; notebook summary attached.",
                    fileName = "Ananya_SVM_Lab.pdf",
                    mimeType = "application/pdf",
                    status = "SUBMITTED",
                    submittedAt = now - 6 * 3_600_000L
                ),
                AssignmentSubmissionEntity(
                    assignmentId = assignmentIds[2],
                    studentId = "stu_01",
                    submissionNote = "Completed Room + StateFlow offline-first case study.",
                    fileName = "Aarav_CS604_RoomFlow.pdf",
                    mimeType = "application/pdf",
                    status = "GRADED",
                    awardedMarks = 14,
                    mentorFeedback = "Well-structured DAO transaction breakdown.",
                    submittedAt = now - 12 * 3_600_000L
                ),
                AssignmentSubmissionEntity(
                    assignmentId = assignmentIds[2],
                    studentId = "stu_02",
                    submissionNote = "Submitted architecture diagram and repository benchmarks.",
                    fileName = "Ananya_CS604_CaseStudy.pdf",
                    mimeType = "application/pdf",
                    status = "SUBMITTED",
                    submittedAt = now - 10 * 3_600_000L
                )
            )
            dao.insertAssignmentSubmissions(submissions)
        }
        dao.insertHodBroadcasts(
            listOf(
                HodBroadcastEntity(
                    department = DEFAULT_DEPARTMENT,
                    senderName = "Dr. Kavita Deshmukh",
                    audienceLabel = "All Department Students",
                    recipientCount = students.size,
                    category = "UPDATE",
                    title = "Internal Practical Schedule & Submission Update",
                    message = "Mid-semester practical evaluations for Semester 6 labs begin next Monday. Carry signed lab journals and project demos.",
                    sentAt = now - 2 * 3_600_000L
                )
            )
        )
        dao.insertNotifications(notifications)
    }
}
