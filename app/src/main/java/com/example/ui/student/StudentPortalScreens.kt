package com.example.ui.student

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicMarkWithCourse
import com.example.data.model.ActiveSessionWithCourse
import com.example.data.model.AssignmentEntity
import com.example.data.model.AssignmentSubmissionEntity
import com.example.data.model.CertificateEntity
import com.example.data.model.CourseEntity
import com.example.data.model.LeaveRequestWithNames
import com.example.data.model.LeaveStatuses
import com.example.data.model.NotificationEntity
import com.example.data.model.ScholarshipUpdateEntity
import com.example.data.model.SemesterMarkSheetEntity
import com.example.data.model.StudentExtendedProfileEntity
import com.example.data.model.StudentFeeItemEntity
import com.example.data.model.StudentProfileCompletion
import com.example.data.model.StudentWithMentorDetails
import com.example.data.model.StudyMaterialCategories
import com.example.data.model.StudyMaterialEntity
import com.example.data.model.UploadedCertificateEntity
import com.example.domain.CertificateFileStorage
import com.example.domain.PdfExportService
import com.example.ui.academics.StudentAssignmentsView
import com.example.ui.academics.StudentStudyMaterialView
import com.example.ui.certificates.StudentUploadedCertificateCard
import com.example.ui.certificates.UploadCertificateBottomSheet
import com.example.ui.components.AttendanceRing
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.CollegeHeaderBanner
import com.example.ui.components.DoodleModuleHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FunctionBlockTile
import com.example.ui.components.FunctionDoodle
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LeaveStatusPipeline
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.components.leaveStatusLabelAndTone
import com.example.ui.fees.FeesSummaryBannerCard
import com.example.ui.profile.DepartmentResourceLink
import com.example.ui.profile.RoleBadgeSpec
import com.example.ui.profile.UserProfileScreen
import com.example.ui.profile.UserProfileUiState
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltDark
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoBg
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StudentDashboardScreen(
    student: StudentWithMentorDetails?,
    overallAttendancePct: Double,
    courses: List<CourseEntity>,
    activeSessions: List<ActiveSessionWithCourse>,
    leaves: List<LeaveRequestWithNames>,
    studyMaterials: List<StudyMaterialEntity>,
    assignments: List<AssignmentEntity>,
    submissions: List<AssignmentSubmissionEntity>,
    notifications: List<NotificationEntity>,
    feeItems: List<StudentFeeItemEntity>,
    scholarships: List<ScholarshipUpdateEntity>,
    onOpenAttendance: () -> Unit,
    onOpenAttendanceCalendar: () -> Unit,
    onOpenLeave: () -> Unit,
    onOpenMarks: () -> Unit,
    onOpenStudyMaterial: () -> Unit,
    onOpenAssignments: () -> Unit,
    onOpenAcademics: () -> Unit,
    onOpenFees: () -> Unit,
    onOpenProfile: () -> Unit
) {
    if (student == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Loading student workspace…", color = InkMuted)
        }
        return
    }

    val unreadCount = notifications.count { !it.isRead }
    val activeLeaveCount = leaves.count {
        it.status == LeaveStatuses.PENDING_MENTOR || it.status == LeaveStatuses.PENDING_HOD
    }
    val semesterAssignments = remember(assignments, student.semester) {
        assignments.filter { it.semester == student.semester }
    }
    val submittedIds = remember(submissions) { submissions.map { it.assignmentId }.toSet() }
    val pendingAssignmentsCount = semesterAssignments.count { it.assignmentId !in submittedIds }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CollegeHeaderBanner()
        }

        // Minimalist Student Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${student.rollNumber} · Sem ${student.semester} · Sec ${student.section}",
                        style = MonoCodeStyle,
                        color = CobaltPrimary
                    )
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = student.department,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Surface(
                    onClick = onOpenProfile,
                    shape = RoundedCornerShape(999.dp),
                    color = CobaltContainer
                ) {
                    InitialsAvatar(fullName = student.fullName, size = 46.dp)
                }
            }
        }

        // Compact Overview Card (Attendance + CGPA + Mentor in one clean card)
        item {
            CampusCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AttendanceRing(percentage = overallAttendancePct, size = 76.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "CGPA ${String.format(Locale.US, "%.2f", student.cgpa)}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary
                            )
                            StatusBadge(
                                label = student.academicStanding,
                                tone = if (student.academicStanding == "Watchlist") BadgeTone.AMBER else BadgeTone.EMERALD
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Mentor: ${student.mentorName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                        Text(
                            text = "${student.mentorDesignation} · ${student.mentorCabin}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }
            }
        }

        // Open Class Attendance Strip (only when a session is open)
        if (activeSessions.isNotEmpty()) {
            val topSession = activeSessions.first()
            item {
                CampusCard(
                    containerColor = CobaltPrimary,
                    borderColor = CobaltPrimary,
                    contentPadding = 14.dp,
                    onClick = onOpenAttendance,
                    modifier = Modifier.testTag("student_live_checkin_cta")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OPEN SESSION · ${topSession.classroom}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${topSession.courseCode} · ${topSession.courseTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Text(
                                text = "Tap to mark attendance or view class status",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PureWhite),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.FactCheck,
                                contentDescription = "Open Attendance",
                                tint = CobaltPrimary
                            )
                        }
                    }
                }
            }
        }

        // Student Services 4x2 SVG Doodle Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FunctionBlockTile(
                        title = "Attendance",
                        doodle = FunctionDoodle.CLASS_ATTENDANCE,
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        badgeLabel = if (activeSessions.isNotEmpty()) "OPEN" else "${overallAttendancePct.roundToInt()}%",
                        badgeTone = if (activeSessions.isNotEmpty()) BadgeTone.EMERALD else BadgeTone.COBALT,
                        onClick = onOpenAttendance,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_block_attendance")
                    )
                    FunctionBlockTile(
                        title = "Calendar",
                        doodle = FunctionDoodle.PRESENTY_CALENDAR,
                        accent = VerifiedEmerald,
                        accentBg = VerifiedEmeraldBg,
                        onClick = onOpenAttendanceCalendar,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_quick_calendar_btn")
                    )
                    FunctionBlockTile(
                        title = "Study Notes",
                        doodle = FunctionDoodle.STUDY_MATERIAL,
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        badgeLabel = "${studyMaterials.size}",
                        badgeTone = BadgeTone.COBALT,
                        onClick = onOpenStudyMaterial,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_open_study_material_btn")
                    )
                    FunctionBlockTile(
                        title = "Assignments",
                        doodle = FunctionDoodle.CREATE_ASSIGNMENT,
                        accent = PendingAmber,
                        accentBg = PendingAmberBg,
                        badgeLabel = if (pendingAssignmentsCount > 0) "$pendingAssignmentsCount Due" else "Done",
                        badgeTone = if (pendingAssignmentsCount > 0) BadgeTone.AMBER else BadgeTone.EMERALD,
                        onClick = onOpenAssignments,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_open_assignments_btn")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FunctionBlockTile(
                        title = "Marks",
                        doodle = FunctionDoodle.MARKS_GRADES,
                        accent = InfoIndigo,
                        accentBg = InfoIndigoBg,
                        badgeLabel = String.format(Locale.US, "%.1f", student.cgpa),
                        badgeTone = BadgeTone.NEUTRAL,
                        onClick = onOpenMarks,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_block_marks")
                    )
                    FunctionBlockTile(
                        title = "Certificates",
                        doodle = FunctionDoodle.CERTIFICATES,
                        accent = VerifiedEmerald,
                        accentBg = VerifiedEmeraldBg,
                        onClick = onOpenAcademics,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_quick_docs_btn")
                    )
                    FunctionBlockTile(
                        title = "Leave",
                        doodle = FunctionDoodle.LEAVE_APPROVAL,
                        accent = PendingAmber,
                        accentBg = PendingAmberBg,
                        badgeLabel = if (activeLeaveCount > 0) "$activeLeaveCount" else null,
                        badgeTone = BadgeTone.AMBER,
                        onClick = onOpenLeave,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_quick_leave_btn")
                    )
                    FunctionBlockTile(
                        title = "Profile",
                        doodle = FunctionDoodle.PROFILE_ALERTS,
                        accent = if (unreadCount > 0) AlertCrimson else CobaltPrimary,
                        accentBg = if (unreadCount > 0) AlertCrimsonBg else CobaltContainer,
                        badgeLabel = if (unreadCount > 0) "$unreadCount" else null,
                        badgeTone = BadgeTone.CRIMSON,
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_block_profile")
                    )
                }
            }
        }

        // Fees & Scholarship Overview Banner (Student & Parent exclusive)
        item {
            FeesSummaryBannerCard(
                feeItems = feeItems,
                scholarships = scholarships,
                isParentView = false,
                onClick = onOpenFees,
                modifier = Modifier.testTag("student_fees_banner_card")
            )
        }

        // Latest Study Material / Update Highlight (single crisp card)
        val latestMaterial = studyMaterials.firstOrNull()
        if (latestMaterial != null) {
            item {
                CampusCard(
                    contentPadding = 14.dp,
                    onClick = onOpenStudyMaterial,
                    modifier = Modifier.testTag("student_study_material_block")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(
                                label = latestMaterial.category.uppercase(),
                                tone = if (latestMaterial.category == StudyMaterialCategories.UPDATE) BadgeTone.AMBER else BadgeTone.COBALT
                            )
                            if (latestMaterial.isUpdated) {
                                StatusBadge(label = "UPDATED", tone = BadgeTone.EMERALD)
                            }
                        }
                        Text(latestMaterial.courseCode, style = MonoCodeStyle, color = CobaltPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(latestMaterial.title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    Text(
                        text = "${latestMaterial.uploadedByName} · ${formatTimestamp(latestMaterial.updatedAt)}",
                        style = MonoCodeStyle,
                        color = InkMuted
                    )
                }
            }
        }

        // Mentor Note (compact)
        if (student.mentorNote.isNotBlank()) {
            item {
                CampusCard(
                    contentPadding = 14.dp,
                    onClick = onOpenProfile,
                    modifier = Modifier.testTag("student_assigned_mentor_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mentor Remark · ${student.mentorName}", style = MaterialTheme.typography.labelLarge, color = CobaltPrimary)
                        StatusBadge(label = "SYNCED", tone = BadgeTone.COBALT)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(student.mentorNote, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                }
            }
        }

        // Compact Course Timetable Strip
        if (courses.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Enrolled Courses",
                    subtitle = "${courses.size} subjects · Sem ${student.semester}"
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(courses, key = { it.courseId }) { course ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PureWhite,
                            border = androidx.compose.foundation.BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier.width(210.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(course.code, style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = CobaltPrimary)
                                    StatusBadge(label = "${course.credits} Cr", tone = BadgeTone.COBALT)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(course.title, style = MaterialTheme.typography.titleSmall, color = InkPrimary, maxLines = 1)
                                Spacer(Modifier.height(2.dp))
                                Text("${course.dayOfWeek} · ${course.classroom}", style = MaterialTheme.typography.bodySmall, color = InkMuted, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
fun StudentAcademicsAndDocsScreen(
    selectedSegment: Int,
    onSegmentSelected: (Int) -> Unit,
    student: StudentWithMentorDetails?,
    overallAttendancePct: Double,
    courses: List<CourseEntity>,
    marks: List<AcademicMarkWithCourse>,
    studyMaterials: List<StudyMaterialEntity>,
    assignments: List<AssignmentEntity>,
    submissions: List<AssignmentSubmissionEntity>,
    certificates: List<CertificateEntity>,
    uploadedCertificates: List<UploadedCertificateEntity>,
    onSubmitAssignment: (
        assignmentId: Long,
        submissionNote: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onUploadCertificate: (
        title: String,
        certificateType: String,
        issuer: String,
        eventDate: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var showUploadSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        val (acadTitle, acadDoodle) = when (selectedSegment) {
            1 -> "Study Material" to FunctionDoodle.STUDY_MATERIAL
            2 -> "Assignments" to FunctionDoodle.CREATE_ASSIGNMENT
            3 -> "Certificates" to FunctionDoodle.CERTIFICATES
            else -> "Marks & Grades" to FunctionDoodle.MARKS_GRADES
        }
        DoodleModuleHeader(
            title = acadTitle,
            doodle = acadDoodle
        )
        Spacer(Modifier.height(10.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedSegment == 0,
                    onClick = { onSegmentSelected(0) },
                    label = { Text("Marks") },
                    modifier = Modifier.testTag("segment_academics")
                )
            }
            item {
                FilterChip(
                    selected = selectedSegment == 1,
                    onClick = { onSegmentSelected(1) },
                    label = { Text("Study Material (${studyMaterials.size})") },
                    modifier = Modifier.testTag("segment_study_material")
                )
            }
            item {
                val semesterAssignCount = assignments.count { it.semester == (student?.semester ?: 6) }
                FilterChip(
                    selected = selectedSegment == 2,
                    onClick = { onSegmentSelected(2) },
                    label = { Text("Assignments ($semesterAssignCount)") },
                    modifier = Modifier.testTag("segment_assignments")
                )
            }
            item {
                FilterChip(
                    selected = selectedSegment == 3,
                    onClick = { onSegmentSelected(3) },
                    label = { Text("Certificates") },
                    modifier = Modifier.testTag("segment_certificates")
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when (selectedSegment) {
            0 -> {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (student != null) {
                    item {
                        CampusCard(containerColor = CobaltContainer.copy(alpha = 0.5f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Cumulative GPA", style = MaterialTheme.typography.labelMedium, color = CobaltDark)
                                    Text(
                                        text = String.format(Locale.US, "%.2f / 10.0", student.cgpa),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = CobaltPrimary
                                    )
                                }
                                StatusBadge(label = student.academicStanding, tone = BadgeTone.COBALT)
                            }
                        }
                    }
                }
                items(marks, key = { it.markId }) { mark ->
                    val total = mark.internalScore + mark.externalScore
                    CampusCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${mark.courseCode} · ${mark.courseTitle}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Internal ${mark.internalScore}/40  ·  External ${mark.externalScore}/60  ·  ${mark.credits} Credits",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                StatusBadge(
                                    label = "Grade ${mark.grade}",
                                    tone = if (total >= 80) BadgeTone.EMERALD else BadgeTone.COBALT
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "$total / ${mark.maxScore}",
                                    style = MonoCodeStyle,
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                }
            }
            }
            1 -> {
                StudentStudyMaterialView(
                    materials = studyMaterials,
                    courses = courses,
                    onNotify = onNotify
                )
            }
            2 -> {
                StudentAssignmentsView(
                    studentSemester = student?.semester ?: 6,
                    assignments = assignments,
                    submissions = submissions,
                    courses = courses,
                    onSubmitAssignment = onSubmitAssignment,
                    onNotify = onNotify
                )
            }
            else -> {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Button(
                        onClick = { showUploadSheet = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_upload_certificate_sheet_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Upload Participation / Achievement Certificate")
                    }
                }

                item {
                    SectionHeader(
                        title = "Uploaded Certificates (${uploadedCertificates.size})",
                        subtitle = "Stored locally in app · Verified by ${student?.mentorName ?: "your mentor"}"
                    )
                }

                if (uploadedCertificates.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.UploadFile,
                            title = "No Uploaded Certificates Yet",
                            message = "Upload your hackathon, workshop, or achievement certificates above for mentor verification."
                        )
                    }
                } else {
                    items(uploadedCertificates, key = { it.uploadId }) { uploaded ->
                        StudentUploadedCertificateCard(
                            cert = uploaded,
                            onOpenFile = { target ->
                                CertificateFileStorage.openStoredFile(context, target.localFilePath, target.mimeType)
                                    .onFailure { onNotify(it.message ?: "Unable to open stored certificate.") }
                            }
                        )
                    }
                }

                item {
                    SectionHeader(
                        title = "Official College Certificates",
                        subtitle = "Generate and download verified PDF documents"
                    )
                }

                items(certificates, key = { it.certificateId }) { cert ->
                    CampusCard(contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusBadge(label = cert.category, tone = BadgeTone.COBALT)
                                Spacer(Modifier.height(8.dp))
                                Text(cert.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Spacer(Modifier.height(2.dp))
                                Text(cert.description, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "${cert.certificateCode} · Issued ${cert.issuedDate}",
                                    style = MonoCodeStyle,
                                    color = InkMuted
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (student != null) {
                                    PdfExportService.exportStudentCertificate(
                                        context = context,
                                        student = student,
                                        certificate = cert,
                                        overallAttendancePct = overallAttendancePct,
                                        marks = marks
                                    ).onSuccess { file ->
                                        PdfExportService.sharePdfFile(context, file, cert.title)
                                        onNotify("Generated ${cert.title} PDF.")
                                    }.onFailure {
                                        onNotify("Could not export PDF: ${it.message}")
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("download_cert_${cert.certificateId}"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Download Official PDF")
                        }
                    }
                }
            }
            }
        }
    }

    if (showUploadSheet) {
        UploadCertificateBottomSheet(
            assignedMentorName = student?.mentorName ?: "Assigned Mentor",
            onDismiss = { showUploadSheet = false },
            onSubmit = { title, type, issuer, date, file ->
                onUploadCertificate(
                    title,
                    type,
                    issuer,
                    date,
                    file.localFilePath,
                    file.fileName,
                    file.mimeType
                )
                showUploadSheet = false
            }
        )
    }
}

@Composable
fun StudentLeaveScreen(
    leaves: List<LeaveRequestWithNames>,
    assignedMentorName: String,
    onSubmitLeave: (leaveType: String, startDate: String, endDate: String, reason: String) -> Unit
) {
    var selectedSegment by remember { mutableIntStateOf(0) }
    val leaveTypes = listOf("Medical Leave", "Academic Duty", "Personal Leave", "Casual Leave")
    var selectedType by remember { mutableStateOf(leaveTypes.first()) }
    var startDate by remember { mutableStateOf("2026-12-09") }
    var endDate by remember { mutableStateOf("2026-12-10") }
    var reason by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        DoodleModuleHeader(
            title = "Leave Requests",
            doodle = FunctionDoodle.LEAVE_APPROVAL,
            badgeLabel = "${leaves.size} Total",
            badgeTone = BadgeTone.AMBER
        )
        Spacer(Modifier.height(12.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = selectedSegment == 0,
                onClick = { selectedSegment = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                modifier = Modifier.testTag("leave_tab_history")
            ) {
                Text("Status & History (${leaves.size})")
            }
            SegmentedButton(
                selected = selectedSegment == 1,
                onClick = { selectedSegment = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                modifier = Modifier.testTag("leave_tab_apply")
            ) {
                Text("Apply Leave")
            }
        }

        Spacer(Modifier.height(14.dp))

        if (selectedSegment == 0) {
            if (leaves.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "No Leave Requests Yet",
                    message = "Switch to Apply Leave to submit an application to your mentor."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(leaves, key = { it.leaveId }) { req ->
                        val (label, tone) = leaveStatusLabelAndTone(req.status)
                        CampusCard(contentPadding = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(req.leaveType, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                StatusBadge(label = label, tone = tone)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${req.startDate} -> ${req.endDate}  ·  Mentor: ${req.mentorName}",
                                style = MonoCodeStyle,
                                color = InkMuted
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(req.reason, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                            Spacer(Modifier.height(12.dp))
                            LeaveStatusPipeline(status = req.status)
                            if (req.mentorRemark.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Mentor Remark: ${req.mentorRemark}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            if (req.hodRemark.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "HOD Remark: ${req.hodRemark}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CobaltDark
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    CampusCard(contentPadding = 18.dp) {
                        Text("Leave Category", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            leaveTypes.take(2).forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type },
                                    label = { Text(type) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            leaveTypes.drop(2).forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type },
                                    label = { Text(type) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = startDate,
                                onValueChange = { startDate = it },
                                label = { Text("Start Date") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("leave_start_date_input")
                            )
                            OutlinedTextField(
                                value = endDate,
                                onValueChange = { endDate = it },
                                label = { Text("End Date") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("leave_end_date_input")
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it },
                            label = { Text("Reason for Leave") },
                            placeholder = { Text("Provide concise details for your mentor & HOD") },
                            minLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("leave_reason_input")
                        )

                        if (!formError.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(formError!!, style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                        }

                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                if (startDate.isBlank() || endDate.isBlank() || reason.trim().length < 5) {
                                    formError = "Enter valid dates and a brief reason (at least 5 characters)."
                                } else {
                                    formError = null
                                    onSubmitLeave(selectedType, startDate, endDate, reason)
                                    reason = ""
                                    selectedSegment = 0
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_leave_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Submit Leave Request")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentProfileAndNotificationsScreen(
    student: StudentWithMentorDetails?,
    overallAttendancePct: Double,
    coursesCount: Int,
    studyMaterialsCount: Int,
    pendingAssignmentsCount: Int,
    extendedProfile: StudentExtendedProfileEntity?,
    markSheets: List<SemesterMarkSheetEntity>,
    profileCompletion: StudentProfileCompletion,
    notifications: List<NotificationEntity>,
    onOpenStudyMaterial: () -> Unit,
    onOpenAssignments: () -> Unit,
    onOpenAttendanceCalendar: () -> Unit,
    onOpenMarks: () -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenLeave: () -> Unit,
    onOpenFees: () -> Unit,
    onSaveStudentDetails: (StudentDetailsDraft) -> Unit,
    onAddMarkSheet: (
        semesterNumber: Int,
        sgpaOrPercentage: String,
        academicYearLabel: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onDeleteMarkSheet: (Long) -> Unit,
    onNotify: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showEditDetailsSheet by remember { mutableStateOf(false) }
    var showAddMarkSheetDialog by remember { mutableStateOf(false) }

    val profileState = remember(
        student,
        extendedProfile,
        overallAttendancePct,
        coursesCount,
        studyMaterialsCount,
        pendingAssignmentsCount,
        profileCompletion.percentage
    ) {
        if (student == null) {
            UserProfileUiState.Loading
        } else {
            val badges = buildList {
                add(RoleBadgeSpec("STUDENT", Icons.Outlined.School, BadgeTone.COBALT))
                add(
                    RoleBadgeSpec(
                        label = student.academicStanding,
                        icon = Icons.Outlined.Verified,
                        tone = if (student.academicStanding == "Watchlist") BadgeTone.AMBER else BadgeTone.EMERALD
                    )
                )
                add(
                    RoleBadgeSpec(
                        label = "Sem ${student.semester} · Sec ${student.section}",
                        icon = Icons.Outlined.Badge,
                        tone = BadgeTone.NEUTRAL
                    )
                )
                if (profileCompletion.percentage == 100) {
                    add(RoleBadgeSpec("Profile 100%", Icons.Outlined.CheckCircle, BadgeTone.EMERALD))
                }
            }
            val deptResources = listOf(
                DepartmentResourceLink(
                    id = "study_material",
                    title = "Study Material",
                    doodle = FunctionDoodle.STUDY_MATERIAL,
                    accent = CobaltPrimary,
                    accentBg = CobaltContainer,
                    badgeLabel = "$studyMaterialsCount",
                    badgeTone = BadgeTone.COBALT,
                    testTag = "profile_resource_study_material",
                    onClick = onOpenStudyMaterial
                ),
                DepartmentResourceLink(
                    id = "assignments",
                    title = "Assignments",
                    doodle = FunctionDoodle.CREATE_ASSIGNMENT,
                    accent = if (pendingAssignmentsCount > 0) PendingAmber else VerifiedEmerald,
                    accentBg = if (pendingAssignmentsCount > 0) PendingAmberBg else VerifiedEmeraldBg,
                    badgeLabel = if (pendingAssignmentsCount > 0) "$pendingAssignmentsCount Due" else "All Done",
                    badgeTone = if (pendingAssignmentsCount > 0) BadgeTone.AMBER else BadgeTone.EMERALD,
                    testTag = "profile_resource_assignments",
                    onClick = onOpenAssignments
                ),
                DepartmentResourceLink(
                    id = "presenty_calendar",
                    title = "Presenty Calendar",
                    doodle = FunctionDoodle.PRESENTY_CALENDAR,
                    accent = VerifiedEmerald,
                    accentBg = VerifiedEmeraldBg,
                    testTag = "profile_resource_calendar",
                    onClick = onOpenAttendanceCalendar
                ),
                DepartmentResourceLink(
                    id = "marks_grades",
                    title = "Marks & Grades",
                    doodle = FunctionDoodle.MARKS_GRADES,
                    accent = CobaltPrimary,
                    accentBg = CobaltContainer,
                    testTag = "profile_resource_marks",
                    onClick = onOpenMarks
                ),
                DepartmentResourceLink(
                    id = "certificates",
                    title = "Certificates",
                    doodle = FunctionDoodle.CERTIFICATES,
                    accent = VerifiedEmerald,
                    accentBg = VerifiedEmeraldBg,
                    testTag = "profile_resource_certificates",
                    onClick = onOpenCertificates
                ),
                DepartmentResourceLink(
                    id = "leave_portal",
                    title = "Leave Requests",
                    doodle = FunctionDoodle.LEAVE_APPROVAL,
                    accent = PendingAmber,
                    accentBg = PendingAmberBg,
                    testTag = "profile_resource_leave",
                    onClick = onOpenLeave
                ),
                DepartmentResourceLink(
                    id = "fees_scholarship",
                    title = "Fees & Grants",
                    doodle = FunctionDoodle.FEES_SCHOLARSHIP,
                    accent = VerifiedEmerald,
                    accentBg = VerifiedEmeraldBg,
                    testTag = "profile_resource_fees",
                    onClick = onOpenFees
                )
            )
            UserProfileUiState.Student(
                student = student,
                branchLabel = extendedProfile?.branch?.ifBlank { student.department } ?: student.department,
                overallAttendancePct = overallAttendancePct,
                enrolledCoursesCount = coursesCount,
                badges = badges,
                departmentResources = deptResources
            )
        }
    }

    UserProfileScreen(
        state = profileState,
        topSlot = {
            if (student != null) {
                // Profile Completion Progress Bar — shown EXCLUSIVELY in the Profile section
                item {
                    StudentProfileCompletionCard(
                        completion = profileCompletion,
                        onEditDetails = { showEditDetailsSheet = true }
                    )
                }
            }
        },
        extraContent = {
            if (student != null) {
                // Personal & Academic Details Card
                item {
                    CampusCard(contentPadding = 18.dp) {
                        Text(
                            text = "Personal & Academic Details",
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaltPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = HairlineOutline)
                        Spacer(Modifier.height(10.dp))
                        ProfileDetailRow("Date of Birth", extendedProfile?.dateOfBirth.orEmpty().ifBlank { "Not added" })
                        ProfileDetailRow("Email ID", student.email)
                        ProfileDetailRow("Branch", extendedProfile?.branch.orEmpty().ifBlank { "Not added" })
                        ProfileDetailRow("Year", extendedProfile?.academicYear.orEmpty().ifBlank { "Not added" })
                        ProfileDetailRow("Blood Group", extendedProfile?.bloodGroup.orEmpty().ifBlank { "Not added" })
                        ProfileDetailRow("Semester / Section", "Semester ${student.semester} · Section ${student.section} (${student.batch})")
                        ProfileDetailRow("Assigned Mentor", "${student.mentorName} (${student.mentorDesignation})")
                        ProfileDetailRow("Mentor Cabin", student.mentorCabin)
                        ProfileDetailRow("Mentor Contact", student.mentorEmail)
                    }
                }

                // Family & Contact Numbers Card
                item {
                    CampusCard(contentPadding = 18.dp) {
                        Text(
                            text = "Family & Contact Numbers",
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaltPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        ProfileDetailRow("Student Contact", student.phone.ifBlank { "Not added" })
                        ProfileDetailRow("Father's Name", extendedProfile?.fatherName.orEmpty().ifBlank { "Not added" })
                        ProfileDetailRow("Father's Contact", extendedProfile?.fatherPhone.orEmpty().ifBlank { "Not added" })
                        ProfileDetailRow("Mother's Name", extendedProfile?.motherName.orEmpty().ifBlank { "Not added" })
                        ProfileDetailRow("Mother's Contact", extendedProfile?.motherPhone.orEmpty().ifBlank { "Not added" })
                        ProfileDetailRow("Guardian's Contact", extendedProfile?.guardianPhone.orEmpty().ifBlank { "Not added" })
                    }
                }

                // Address Details Card
                item {
                    CampusCard(contentPadding = 18.dp) {
                        Text(
                            text = "Address Details",
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaltPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        ProfileMultilineDetail("Local Address", extendedProfile?.localAddress.orEmpty().ifBlank { "Not added" })
                        Spacer(Modifier.height(8.dp))
                        ProfileMultilineDetail("Permanent Address", extendedProfile?.permanentAddress.orEmpty().ifBlank { "Not added" })
                    }
                }

                // Education Details Card
                item {
                    CampusCard(contentPadding = 18.dp) {
                        Text(
                            text = "Education Details",
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaltPrimary
                        )
                        Spacer(Modifier.height(10.dp))
                        ProfileDetailRow("10th Standard", extendedProfile?.educationTenth.orEmpty().ifBlank { "Not added" })
                        ProfileDetailRow("12th / Diploma", extendedProfile?.educationTwelfth.orEmpty().ifBlank { "Not added" })
                        if (!extendedProfile?.educationOther.isNullOrBlank()) {
                            ProfileDetailRow("Additional", extendedProfile?.educationOther.orEmpty())
                        }
                    }
                }

                // Semester-Wise Mark Sheets Card
                item {
                    CampusCard(contentPadding = 18.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Semester-Wise Mark Sheets",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CobaltPrimary
                                )
                                Text(
                                    text = "${markSheets.size} semester sheet(s) saved",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            OutlinedButton(
                                onClick = { showAddMarkSheetDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("profile_add_marksheet_btn")
                            ) {
                                Text("+ Add Sheet")
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        if (markSheets.isEmpty()) {
                            Text(
                                text = "No semester mark sheets uploaded yet. Tap \"+ Add Sheet\" to store your semester-wise results.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                markSheets.forEach { sheet ->
                                    SemesterMarkSheetRow(
                                        sheet = sheet,
                                        onOpen = {
                                            if (sheet.localFilePath.isNotBlank()) {
                                                CertificateFileStorage.openStoredFile(context, sheet.localFilePath, sheet.mimeType)
                                                    .onFailure { onNotify(it.message ?: "Unable to open mark sheet.") }
                                            } else {
                                                onNotify("No file attachment stored for Semester ${sheet.semesterNumber}.")
                                            }
                                        },
                                        onDelete = { onDeleteMarkSheet(sheet.sheetId) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Notifications",
                    subtitle = "${notifications.count { !it.isRead }} unread",
                    actionLabel = if (notifications.any { !it.isRead }) "Mark Read" else null,
                    onAction = onMarkAllRead
                )
            }

            if (notifications.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Notifications,
                        title = "No Notifications",
                        message = "Mentor reassignments, leave decisions, and attendance confirmations will appear here."
                    )
                }
            } else {
                items(notifications, key = { it.notificationId }) { notif ->
                    CampusCard(
                        contentPadding = 14.dp,
                        borderColor = if (!notif.isRead) CobaltPrimary.copy(alpha = 0.45f) else HairlineOutline
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (!notif.isRead) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = InkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            StatusBadge(
                                label = notif.category,
                                tone = if (!notif.isRead) BadgeTone.COBALT else BadgeTone.NEUTRAL
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(notif.message, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        Spacer(Modifier.height(6.dp))
                        Text(formatTimestamp(notif.createdAt), style = MonoCodeStyle, color = InkMuted)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("student_sign_out_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = AlertCrimson)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = AlertCrimson)
                }
            }
        }
    )

    if (showEditDetailsSheet && student != null) {
        EditStudentDetailsSheet(
            initialDraft = StudentDetailsDraft(
                fullName = student.fullName,
                dateOfBirth = extendedProfile?.dateOfBirth.orEmpty(),
                email = student.email,
                branch = extendedProfile?.branch.orEmpty().ifBlank { student.department },
                academicYear = extendedProfile?.academicYear.orEmpty(),
                bloodGroup = extendedProfile?.bloodGroup.orEmpty(),
                fatherName = extendedProfile?.fatherName.orEmpty(),
                motherName = extendedProfile?.motherName.orEmpty(),
                localAddress = extendedProfile?.localAddress.orEmpty(),
                permanentAddress = extendedProfile?.permanentAddress.orEmpty(),
                fatherPhone = extendedProfile?.fatherPhone.orEmpty(),
                motherPhone = extendedProfile?.motherPhone.orEmpty(),
                guardianPhone = extendedProfile?.guardianPhone.orEmpty(),
                studentPhone = student.phone,
                educationTenth = extendedProfile?.educationTenth.orEmpty(),
                educationTwelfth = extendedProfile?.educationTwelfth.orEmpty(),
                educationOther = extendedProfile?.educationOther.orEmpty()
            ),
            markSheets = markSheets,
            onDismiss = { showEditDetailsSheet = false },
            onSave = { updated ->
                onSaveStudentDetails(updated)
                showEditDetailsSheet = false
            },
            onAddMarkSheet = onAddMarkSheet,
            onDeleteMarkSheet = onDeleteMarkSheet,
            onNotify = onNotify
        )
    }

    if (showAddMarkSheetDialog) {
        AddSemesterMarkSheetDialog(
            existingSemesters = markSheets.map { it.semesterNumber }.toSet(),
            onDismiss = { showAddMarkSheetDialog = false },
            onSave = { sem, score, yearLabel, file ->
                onAddMarkSheet(
                    sem,
                    score,
                    yearLabel,
                    file?.localFilePath.orEmpty(),
                    file?.fileName.orEmpty(),
                    file?.mimeType.orEmpty()
                )
                showAddMarkSheetDialog = false
            }
        )
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (value == "Not added") InkMuted else InkPrimary
        )
    }
}

@Composable
private fun ProfileMultilineDetail(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkMuted)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = if (value == "Not added") InkMuted else InkPrimary
        )
    }
}
