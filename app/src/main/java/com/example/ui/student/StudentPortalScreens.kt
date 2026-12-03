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
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EventNote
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
import com.example.data.model.SemesterMarkSheetEntity
import com.example.data.model.StudentExtendedProfileEntity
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
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LeaveStatusPipeline
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.components.leaveStatusLabelAndTone
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltDark
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import java.util.Locale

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
    onOpenAttendance: () -> Unit,
    onOpenAttendanceCalendar: () -> Unit,
    onOpenLeave: () -> Unit,
    onOpenStudyMaterial: () -> Unit,
    onOpenAssignments: () -> Unit,
    onOpenAcademics: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header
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
                InitialsAvatar(fullName = student.fullName, size = 48.dp)
            }
        }

        // Active Live 2FA Attendance Banner
        if (activeSessions.isNotEmpty()) {
            val topSession = activeSessions.first()
            item {
                CampusCard(
                    containerColor = CobaltPrimary,
                    borderColor = CobaltPrimary,
                    onClick = onOpenAttendance,
                    modifier = Modifier.testTag("student_live_checkin_cta")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = PureWhite.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "LIVE 2FA SESSION · ${topSession.classroom}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "${topSession.courseCode} · ${topSession.courseTitle}",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite
                            )
                            Text(
                                text = "Verify campus GPS geofence + scan rotating QR",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PureWhite),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.QrCodeScanner,
                                contentDescription = "Open 2FA Attendance",
                                tint = CobaltPrimary
                            )
                        }
                    }
                }
            }
        }

        // Attendance Health + KPI Grid
        item {
            CampusCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AttendanceRing(percentage = overallAttendancePct, size = 82.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "2FA Verified Attendance",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = if (overallAttendancePct >= 75.0) {
                                "Standing is healthy and above the 75% department requirement."
                            } else {
                                "Below 75% threshold — attend upcoming sessions to recover."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        StatusBadge(
                            label = student.academicStanding,
                            tone = if (student.academicStanding == "Watchlist") BadgeTone.AMBER else BadgeTone.EMERALD
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    title = "Cumulative GPA",
                    value = String.format(Locale.US, "%.2f", student.cgpa),
                    subtitle = "Semester ${student.semester}",
                    icon = Icons.Outlined.School,
                    accent = CobaltPrimary,
                    accentBg = CobaltContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Active Leaves",
                    value = activeLeaveCount.toString(),
                    subtitle = "${leaves.size} total requests",
                    icon = Icons.Outlined.EventNote,
                    accent = PendingAmber,
                    accentBg = PendingAmberBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Assigned Mentor Card (Reflects HOD Mentor Reassignment Live!)
        item {
            CampusCard(
                onClick = onOpenProfile,
                modifier = Modifier.testTag("student_assigned_mentor_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Assigned Faculty Mentor",
                        style = MaterialTheme.typography.labelMedium,
                        color = CobaltPrimary
                    )
                    StatusBadge(label = "SYNCED LIVE", tone = BadgeTone.COBALT)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InitialsAvatar(
                        fullName = student.mentorName,
                        size = 44.dp,
                        bg = VerifiedEmeraldBg,
                        fg = VerifiedEmerald
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = student.mentorName,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = "${student.mentorDesignation} · ${student.mentorCabin}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                }
                if (student.mentorNote.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = CobaltContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Note: ${student.mentorNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // Study Material & Updates Block (Notes + Faculty Updates visible to all students)
        item {
            CampusCard(
                contentPadding = 16.dp,
                borderColor = CobaltPrimary.copy(alpha = 0.35f),
                modifier = Modifier.testTag("student_study_material_block")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CobaltContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.MenuBook, contentDescription = null, tint = CobaltPrimary)
                        }
                        Column {
                            Text(
                                text = "Study Material & Updates",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Text(
                                text = "${studyMaterials.size} faculty notes & updates available",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                    StatusBadge(label = "LIVE SYNC", tone = BadgeTone.COBALT)
                }

                if (studyMaterials.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = HairlineOutline)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        studyMaterials.take(2).forEach { mat ->
                            Surface(
                                color = CobaltContainer.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(10.dp),
                                onClick = onOpenStudyMaterial,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusBadge(
                                                label = mat.category.uppercase(),
                                                tone = if (mat.category == StudyMaterialCategories.UPDATE) BadgeTone.AMBER else BadgeTone.COBALT
                                            )
                                            if (mat.isUpdated) {
                                                StatusBadge(label = "UPDATED", tone = BadgeTone.EMERALD)
                                            }
                                        }
                                        Text(mat.courseCode, style = MonoCodeStyle, color = CobaltPrimary)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(mat.title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                    Text(
                                        text = "${mat.uploadedByName} · ${formatTimestamp(mat.updatedAt)}",
                                        style = MonoCodeStyle,
                                        color = InkMuted
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenStudyMaterial,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("student_open_study_material_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Study Material")
                    }
                    OutlinedButton(
                        onClick = onOpenAssignments,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("student_open_assignments_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Assignment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (pendingAssignmentsCount > 0) "Tasks ($pendingAssignmentsCount)" else "Assignments"
                        )
                    }
                }
            }
        }

        // Quick Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpenAttendanceCalendar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("student_quick_calendar_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("View Daily Attendance Calendar", color = CobaltPrimary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenLeave,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("student_quick_leave_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.EventNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Apply Leave")
                    }
                    OutlinedButton(
                        onClick = onOpenAcademics,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("student_quick_docs_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Certificates")
                    }
                }
            }
        }

        // Weekly Timetable
        item {
            SectionHeader(
                title = "Course Timetable",
                subtitle = "${courses.size} enrolled courses"
            )
        }
        items(courses, key = { it.courseId }) { course ->
            CampusCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${course.code} · ${course.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = "${course.dayOfWeek} · ${course.timeSlot} · ${course.classroom}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    StatusBadge(label = "${course.credits} Cr", tone = BadgeTone.COBALT)
                }
            }
        }

        // Recent Notifications preview
        if (notifications.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent Alerts",
                    subtitle = if (unreadCount > 0) "$unreadCount unread" else "All caught up",
                    actionLabel = "View All",
                    onAction = onOpenProfile
                )
            }
            items(notifications.take(2), key = { it.notificationId }) { item ->
                CampusCard(contentPadding = 14.dp) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(item.message, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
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
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Academics & Study Material",
            style = MaterialTheme.typography.headlineMedium,
            color = InkPrimary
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
        Spacer(Modifier.height(16.dp))
        Text("Leave Applications", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
        Text(
            text = "Two-stage approval: Mentor ($assignedMentorName) -> HOD Final Sign-Off",
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted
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
    extendedProfile: StudentExtendedProfileEntity?,
    markSheets: List<SemesterMarkSheetEntity>,
    profileCompletion: StudentProfileCompletion,
    notifications: List<NotificationEntity>,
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (student != null) {
            // Profile Completion Progress Bar — shown EXCLUSIVELY in the Profile section
            item {
                StudentProfileCompletionCard(
                    completion = profileCompletion,
                    onEditDetails = { showEditDetailsSheet = true }
                )
            }

            // Personal & Academic Details Card
            item {
                CampusCard(contentPadding = 18.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        InitialsAvatar(fullName = student.fullName, size = 56.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.fullName, style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                            Text("${student.rollNumber} · ${student.loginId}", style = MonoCodeStyle, color = CobaltPrimary)
                            Text(
                                text = extendedProfile?.branch?.ifBlank { student.department } ?: student.department,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = HairlineOutline)
                    Spacer(Modifier.height(12.dp))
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
