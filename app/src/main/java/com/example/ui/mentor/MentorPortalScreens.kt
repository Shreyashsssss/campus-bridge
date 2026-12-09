package com.example.ui.mentor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicMarkWithCourse
import com.example.data.model.ActiveSessionWithCourse
import com.example.data.model.AttendanceRecordWithCourse
import com.example.data.model.CertificateVerificationStatuses
import com.example.data.model.CourseEntity
import com.example.data.model.LeaveRequestWithNames
import com.example.data.model.LeaveStatuses
import com.example.data.model.RemarkCategories
import com.example.data.model.StudentWithMentorDetails
import com.example.data.model.UploadedCertificateWithStudent
import com.example.data.model.UserAccountEntity
import com.example.ui.certificates.MentorCertificateVerificationView
import com.example.ui.components.AttendanceRing
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.CollegeHeaderBanner
import com.example.ui.components.CompactSummaryStrip
import com.example.ui.components.DoodleModuleHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FunctionBlockTile
import com.example.ui.components.FunctionDoodle
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.SummaryStatItem
import com.example.ui.components.formatTimestamp
import com.example.ui.components.leaveStatusLabelAndTone
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.CobaltContainer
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
import kotlin.math.roundToInt

@Composable
fun MentorDashboardScreen(
    mentor: UserAccountEntity,
    assignedStudents: List<StudentWithMentorDetails>,
    attendanceByStudent: Map<String, Double>,
    pendingLeaves: List<LeaveRequestWithNames>,
    uploadedCertificates: List<UploadedCertificateWithStudent>,
    activeSessions: List<ActiveSessionWithCourse>,
    studyMaterialsCount: Int,
    assignmentsCount: Int,
    onOpenStudents: () -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenAcademics: (optionIndex: Int) -> Unit,
    onOpenLeaves: () -> Unit,
    onOpenCertificateApprovals: () -> Unit,
    onOpenProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    val myActiveSession = activeSessions.firstOrNull { it.mentorId == mentor.id }
    val avgAttendance = if (assignedStudents.isEmpty()) 0.0 else {
        assignedStudents.map { attendanceByStudent[it.studentId] ?: 0.0 }.average()
    }
    val atRiskStudents = assignedStudents.filter { (attendanceByStudent[it.studentId] ?: 0.0) < 75.0 }
    val pendingCount = pendingLeaves.count { it.status == LeaveStatuses.PENDING_MENTOR }
    val pendingCertCount = uploadedCertificates.count { it.status == CertificateVerificationStatuses.PENDING_VERIFICATION }
    val totalPendingApprovals = pendingCount + pendingCertCount

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CollegeHeaderBanner()
        }

        // Minimalist Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusBadge(label = "FACULTY MENTOR · ${mentor.loginId}", tone = BadgeTone.EMERALD)
                    Spacer(Modifier.height(6.dp))
                    Text(mentor.fullName, style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                    Text(mentor.department, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onOpenProfile,
                        shape = CircleShape,
                        color = CobaltContainer,
                        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mentor_open_profile_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = "Open Mentor Profile",
                                tint = CobaltPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("mentor_sign_out_icon")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = InkMuted)
                    }
                }
            }
        }

        // Compact KPI Summary Strip
        item {
            CompactSummaryStrip(
                items = listOf(
                    SummaryStatItem("Mentees", assignedStudents.size.toString(), CobaltPrimary),
                    SummaryStatItem(
                        "Avg Attendance",
                        "${avgAttendance.roundToInt()}%",
                        if (avgAttendance >= 75.0) VerifiedEmerald else AlertCrimson
                    ),
                    SummaryStatItem(
                        "Below 75%",
                        atRiskStudents.size.toString(),
                        if (atRiskStudents.isNotEmpty()) AlertCrimson else VerifiedEmerald
                    )
                )
            )
        }

        // Compact Active Attendance Session Strip (only when active)
        if (myActiveSession != null) {
            item {
                CampusCard(
                    containerColor = CobaltPrimary,
                    borderColor = CobaltPrimary,
                    contentPadding = 14.dp,
                    onClick = onOpenAttendance
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PureWhite),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.FactCheck, contentDescription = null, tint = CobaltPrimary)
                            }
                            Column {
                                Text(
                                    text = "CLASS SESSION OPEN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "${myActiveSession.courseCode} · ${myActiveSession.classroom}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                            }
                        }
                        Text(
                            text = "Roll Call →",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )
                    }
                }
            }
        }

        // Faculty Functions 4x2 SVG Doodle Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FunctionBlockTile(
                        title = "Attendance",
                        doodle = FunctionDoodle.CLASS_ATTENDANCE,
                        onClick = onOpenAttendance,
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        badgeLabel = if (myActiveSession != null) "OPEN" else null,
                        badgeTone = BadgeTone.EMERALD,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mentor_open_attendance_card")
                    )
                    FunctionBlockTile(
                        title = "Upload Notes",
                        doodle = FunctionDoodle.UPLOAD_NOTES,
                        onClick = { onOpenAcademics(0) },
                        accent = VerifiedEmerald,
                        accentBg = VerifiedEmeraldBg,
                        badgeLabel = "$studyMaterialsCount",
                        badgeTone = BadgeTone.EMERALD,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mentor_dash_upload_notes_btn")
                    )
                    FunctionBlockTile(
                        title = "Assignments",
                        doodle = FunctionDoodle.CREATE_ASSIGNMENT,
                        onClick = { onOpenAcademics(1) },
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        badgeLabel = "$assignmentsCount",
                        badgeTone = BadgeTone.COBALT,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mentor_dash_create_assign_btn")
                    )
                    FunctionBlockTile(
                        title = "Track Tasks",
                        doodle = FunctionDoodle.TRACK_ASSIGNMENTS,
                        onClick = { onOpenAcademics(2) },
                        accent = PendingAmber,
                        accentBg = PendingAmberBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mentor_dash_track_assign_btn")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FunctionBlockTile(
                        title = "Mentees",
                        doodle = FunctionDoodle.STUDENTS_ROSTER,
                        onClick = onOpenStudents,
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        badgeLabel = "${assignedStudents.size}",
                        badgeTone = BadgeTone.COBALT,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mentor_dash_mentees_block")
                    )
                    FunctionBlockTile(
                        title = "Leave Approval",
                        doodle = FunctionDoodle.LEAVE_APPROVAL,
                        onClick = onOpenLeaves,
                        accent = if (pendingCount > 0) PendingAmber else VerifiedEmerald,
                        accentBg = if (pendingCount > 0) PendingAmberBg else VerifiedEmeraldBg,
                        badgeLabel = if (pendingCount > 0) "$pendingCount" else "Clear",
                        badgeTone = if (pendingCount > 0) BadgeTone.AMBER else BadgeTone.EMERALD,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mentor_dash_approvals_block")
                    )
                    FunctionBlockTile(
                        title = "Certificates",
                        doodle = FunctionDoodle.CERTIFICATES,
                        onClick = onOpenCertificateApprovals,
                        accent = if (pendingCertCount > 0) PendingAmber else VerifiedEmerald,
                        accentBg = if (pendingCertCount > 0) PendingAmberBg else VerifiedEmeraldBg,
                        badgeLabel = if (pendingCertCount > 0) "$pendingCertCount" else "Clear",
                        badgeTone = if (pendingCertCount > 0) BadgeTone.AMBER else BadgeTone.EMERALD,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mentor_dash_certificates_block")
                    )
                    FunctionBlockTile(
                        title = "My Profile",
                        doodle = FunctionDoodle.PROFILE_ALERTS,
                        onClick = onOpenProfile,
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mentor_dash_profile_block")
                    )
                }
            }
        }

        if (pendingCertCount > 0) {
            item {
                OutlinedButton(
                    onClick = onOpenCertificateApprovals,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mentor_dash_verify_certs_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Verify $pendingCertCount Pending Student Certificate(s)")
                }
            }
        }

        // Concise Assigned Mentees Preview
        item {
            SectionHeader(
                title = "Assigned Mentees",
                subtitle = "Synced live with HOD roster",
                actionLabel = "All (${assignedStudents.size})",
                onAction = onOpenStudents
            )
        }
        if (assignedStudents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Groups,
                    title = "No Mentees Assigned",
                    message = "Students assigned to you by the HOD will appear here immediately."
                )
            }
        } else {
            items(assignedStudents.take(3), key = { it.studentId }) { stu ->
                val att = attendanceByStudent[stu.studentId] ?: 0.0
                CampusCard(contentPadding = 14.dp, onClick = onOpenStudents) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            InitialsAvatar(fullName = stu.fullName, size = 38.dp)
                            Column {
                                Text(stu.fullName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text(
                                    text = "${stu.rollNumber} · Sem ${stu.semester} · CGPA ${String.format(Locale.US, "%.2f", stu.cgpa)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                        }
                        StatusBadge(
                            label = "${att.roundToInt()}%",
                            tone = if (att >= 75.0) BadgeTone.EMERALD else BadgeTone.CRIMSON
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MentorStudentsScreen(
    assignedStudents: List<StudentWithMentorDetails>,
    attendanceByStudent: Map<String, Double>,
    allMarks: List<AcademicMarkWithCourse>,
    allLeaves: List<LeaveRequestWithNames>,
    onSaveMentorNote: (studentId: String, note: String) -> Unit,
    onAddStudentRemark: (studentId: String, category: String, remarkText: String) -> Unit,
    onSendParentAbsenceAlert: (studentId: String, subjectLabel: String, note: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStudentId by remember { mutableStateOf<String?>(null) }

    val selectedStudent = assignedStudents.firstOrNull { it.studentId == selectedStudentId }

    if (selectedStudent != null) {
        BackHandler { selectedStudentId = null }
        MentorStudentDetailView(
            student = selectedStudent,
            attendancePct = attendanceByStudent[selectedStudent.studentId] ?: 0.0,
            marks = allMarks.filter { it.studentId == selectedStudent.studentId },
            leaves = allLeaves.filter { it.studentId == selectedStudent.studentId },
            onSaveNote = { onSaveMentorNote(selectedStudent.studentId, it) },
            onAddRemark = { cat, text -> onAddStudentRemark(selectedStudent.studentId, cat, text) },
            onSendAbsenceAlert = { subj, note -> onSendParentAbsenceAlert(selectedStudent.studentId, subj, note) },
            onBack = { selectedStudentId = null }
        )
        return
    }

    val filtered = remember(assignedStudents, searchQuery) {
        if (searchQuery.isBlank()) assignedStudents
        else assignedStudents.filter {
            it.fullName.contains(searchQuery, ignoreCase = true) ||
                it.rollNumber.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Assigned Mentees", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
        Text("Tap any student to inspect results, attendance & log notes", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by student name or roll no.") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.Groups,
                title = "No Mentees Found",
                message = "Try adjusting your search query."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.studentId }) { stu ->
                    val att = attendanceByStudent[stu.studentId] ?: 0.0
                    CampusCard(
                        onClick = { selectedStudentId = stu.studentId },
                        modifier = Modifier.testTag("mentor_student_card_${stu.studentId}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                InitialsAvatar(fullName = stu.fullName)
                                Column {
                                    Text(stu.fullName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                    Text("${stu.rollNumber} · Sem ${stu.semester} · Sec ${stu.section}", style = MonoCodeStyle, color = InkMuted)
                                    Text("CGPA ${String.format(Locale.US, "%.2f", stu.cgpa)} · ${stu.academicStanding}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                }
                            }
                            StatusBadge(
                                label = "${att.roundToInt()}% Att",
                                tone = if (att >= 75.0) BadgeTone.EMERALD else BadgeTone.CRIMSON
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MentorStudentDetailView(
    student: StudentWithMentorDetails,
    attendancePct: Double,
    marks: List<AcademicMarkWithCourse>,
    leaves: List<LeaveRequestWithNames>,
    onSaveNote: (String) -> Unit,
    onAddRemark: (category: String, remarkText: String) -> Unit,
    onSendAbsenceAlert: (subjectLabel: String, note: String) -> Unit,
    onBack: () -> Unit
) {
    var noteDraft by remember(student.studentId, student.mentorNote) { mutableStateOf(student.mentorNote) }
    var remarkCategory by remember(student.studentId) { mutableStateOf(RemarkCategories.ACADEMIC) }
    var absenceSubject by remember(student.studentId) { mutableStateOf("Full-Day / Scheduled Lecture") }
    var absenceNote by remember(student.studentId) { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to mentees")
                }
                Column {
                    Text(student.fullName, style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                    Text("${student.rollNumber} · ${student.email}", style = MonoCodeStyle, color = InkMuted)
                }
            }
        }

        item {
            CampusCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AttendanceRing(percentage = attendancePct, size = 78.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Performance Summary", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text(
                            text = "CGPA ${String.format(Locale.US, "%.2f", student.cgpa)} · ${student.academicStanding}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CobaltPrimary
                        )
                        Text("Phone: ${student.phone}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                }
            }
        }

        item {
            CampusCard {
                Text("Student Remark (Visible to Parent, Student & HOD)", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RemarkCategories.ALL) { cat ->
                        FilterChip(
                            selected = remarkCategory == cat,
                            onClick = { remarkCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Remark / Performance Note") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onAddRemark(remarkCategory, noteDraft)
                    },
                    enabled = noteDraft.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_mentor_note_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Remark & Notify Parent")
                }
            }
        }

        item {
            CampusCard(borderColor = AlertCrimson.copy(alpha = 0.4f)) {
                Text("Report Absence to Parent", style = MaterialTheme.typography.titleMedium, color = AlertCrimson)
                Text(
                    text = "Immediately sends an Absence Alert notification to the linked Parent portal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = absenceSubject,
                    onValueChange = { absenceSubject = it },
                    label = { Text("Missed Subject / Session") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = absenceNote,
                    onValueChange = { absenceNote = it },
                    label = { Text("Absence Details (Optional)") },
                    placeholder = { Text("e.g. Absent without prior leave notice") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        onSendAbsenceAlert(absenceSubject.ifBlank { "Scheduled Class" }, absenceNote)
                        absenceNote = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mentor_send_parent_absence_alert_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Absence Notification to Parent", color = AlertCrimson)
                }
            }
        }

        item { SectionHeader(title = "Academic Results", subtitle = "${marks.size} subjects") }
        items(marks, key = { it.markId }) { m ->
            CampusCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${m.courseCode} · ${m.courseTitle}", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text("Internal ${m.internalScore}/40 · External ${m.externalScore}/60", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    StatusBadge(label = "${m.internalScore + m.externalScore}% (${m.grade})", tone = BadgeTone.COBALT)
                }
            }
        }

        if (leaves.isNotEmpty()) {
            item { SectionHeader(title = "Leave History", subtitle = "${leaves.size} records") }
            items(leaves, key = { it.leaveId }) { req ->
                val (lbl, tone) = leaveStatusLabelAndTone(req.status)
                CampusCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${req.leaveType} (${req.startDate}–${req.endDate})", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        StatusBadge(label = lbl, tone = tone)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(req.reason, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
            }
        }
    }
}

@Composable
fun MentorAttendanceScreen(
    mentor: UserAccountEntity,
    courses: List<CourseEntity>,
    departmentStudents: List<StudentWithMentorDetails>,
    activeSessions: List<ActiveSessionWithCourse>,
    allAttendanceRecords: List<AttendanceRecordWithCourse>,
    onStartSession: (course: CourseEntity, campusName: String) -> Unit,
    onToggleStudentPresent: (sessionId: String, studentId: String, present: Boolean) -> Unit,
    onMarkAllPresent: (sessionId: String, studentIds: List<String>) -> Unit,
    onCloseSession: (sessionId: String) -> Unit
) {
    val myActiveSession = activeSessions.firstOrNull { it.mentorId == mentor.id }
    var selectedCourse by remember(courses) { mutableStateOf(courses.firstOrNull()) }
    var campusName by remember { mutableStateOf("Main Academic Block") }
    val courseSemester = myActiveSession?.let { active ->
        courses.firstOrNull { it.courseId == active.courseId }?.semester
    }
    val enrolledStudents = remember(departmentStudents, courseSemester) {
        if (courseSemester == null) departmentStudents
        else departmentStudents.filter { it.semester == courseSemester }.ifEmpty { departmentStudents }
    }
    val sessionRecords = remember(allAttendanceRecords, myActiveSession?.sessionId) {
        val activeId = myActiveSession?.sessionId ?: return@remember emptyList()
        allAttendanceRecords.filter { it.sessionId == activeId }
    }
    val presentIds = remember(sessionRecords) {
        sessionRecords.map { it.studentId }.toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DoodleModuleHeader(
                title = "Class Attendance",
                doodle = FunctionDoodle.CLASS_ATTENDANCE,
                badgeLabel = if (myActiveSession != null) "OPEN" else "FACULTY",
                badgeTone = if (myActiveSession != null) BadgeTone.EMERALD else BadgeTone.COBALT
            )
        }

        if (myActiveSession != null) {
            item {
                CampusCard(borderColor = CobaltPrimary, contentPadding = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${myActiveSession.courseCode} · ${myActiveSession.courseTitle}",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary
                            )
                            Text(
                                "${myActiveSession.classroom} · ${myActiveSession.campusName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                        StatusBadge(
                            label = "${presentIds.size}/${enrolledStudents.size} PRESENT",
                            tone = BadgeTone.EMERALD
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onMarkAllPresent(
                                myActiveSession.sessionId,
                                enrolledStudents.map { it.studentId }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("mentor_mark_all_present_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Mark All Present")
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onCloseSession(myActiveSession.sessionId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("close_live_session_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = null, tint = AlertCrimson)
                        Spacer(Modifier.width(6.dp))
                        Text("End Session & Notify Parents of Absentees", color = AlertCrimson)
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Student Roll Call (${enrolledStudents.size})",
                    subtitle = "Toggle each student Present or Absent"
                )
            }

            items(enrolledStudents, key = { it.studentId }) { stu ->
                val isPresent = stu.studentId in presentIds
                CampusCard(
                    borderColor = if (isPresent) VerifiedEmerald.copy(alpha = 0.5f) else HairlineOutline,
                    contentPadding = 14.dp,
                    modifier = Modifier.testTag("roll_call_student_${stu.studentId}")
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
                            InitialsAvatar(fullName = stu.fullName, size = 40.dp)
                            Column {
                                Text(stu.fullName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                Text(
                                    "${stu.rollNumber} · Sec ${stu.section}",
                                    style = MonoCodeStyle,
                                    color = InkMuted
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusBadge(
                                label = if (isPresent) "PRESENT" else "ABSENT",
                                tone = if (isPresent) BadgeTone.EMERALD else BadgeTone.CRIMSON
                            )
                            Switch(
                                checked = isPresent,
                                onCheckedChange = { checked ->
                                    onToggleStudentPresent(myActiveSession.sessionId, stu.studentId, checked)
                                },
                                modifier = Modifier.testTag("roll_call_switch_${stu.studentId}")
                            )
                        }
                    }
                }
            }
        } else {
            item {
                CampusCard(contentPadding = 18.dp) {
                    Text("Select Course to Open Roll Call", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Spacer(Modifier.height(8.dp))
                    courses.forEach { c ->
                        FilterChip(
                            selected = selectedCourse?.courseId == c.courseId,
                            onClick = { selectedCourse = c },
                            label = { Text("${c.code} · ${c.title} (${c.classroom})") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = campusName,
                        onValueChange = { campusName = it },
                        label = { Text("Classroom / Academic Block") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val c = selectedCourse ?: return@Button
                            onStartSession(c, campusName)
                        },
                        enabled = selectedCourse != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_attendance_session_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Start Attendance Session")
                    }
                }
            }
        }
    }
}

@Composable
fun MentorLeaveRequestsScreen(
    selectedSubTab: Int,
    onSubTabSelected: (Int) -> Unit,
    leaves: List<LeaveRequestWithNames>,
    uploadedCertificates: List<UploadedCertificateWithStudent>,
    onDecide: (leaveId: Long, approve: Boolean, remark: String) -> Unit,
    onReviewCertificate: (uploadId: Long, approve: Boolean, remark: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val pending = leaves.filter { it.status == LeaveStatuses.PENDING_MENTOR }
    val reviewed = leaves.filter { it.status != LeaveStatuses.PENDING_MENTOR }
    val pendingCertsCount = uploadedCertificates.count { it.status == CertificateVerificationStatuses.PENDING_VERIFICATION }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
        ) {
            DoodleModuleHeader(
                title = if (selectedSubTab == 1) "Certificates" else "Leave Approval",
                doodle = if (selectedSubTab == 1) FunctionDoodle.CERTIFICATES else FunctionDoodle.LEAVE_APPROVAL,
                badgeLabel = if (pending.isNotEmpty() || pendingCertsCount > 0) "${pending.size + pendingCertsCount} Pending" else "Clear",
                badgeTone = if (pending.isNotEmpty() || pendingCertsCount > 0) BadgeTone.AMBER else BadgeTone.EMERALD
            )
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedSubTab == 0,
                    onClick = { onSubTabSelected(0) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("mentor_approvals_leaves_tab")
                ) {
                    Text("Leaves (${pending.size})")
                }
                SegmentedButton(
                    selected = selectedSubTab == 1,
                    onClick = { onSubTabSelected(1) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("mentor_approvals_certs_tab")
                ) {
                    Text("Certificates ($pendingCertsCount)")
                }
            }
        }

        if (selectedSubTab == 1) {
            MentorCertificateVerificationView(
                certificates = uploadedCertificates,
                onReview = onReviewCertificate,
                onNotify = onNotify
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (pending.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.CheckCircle,
                            title = "No Pending Leave Reviews",
                            message = "All mentee leave applications have been processed."
                        )
                    }
                } else {
                    items(pending, key = { it.leaveId }) { req ->
                        var remark by remember(req.leaveId) { mutableStateOf("") }
                        CampusCard(borderColor = PendingAmber.copy(alpha = 0.5f), contentPadding = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.studentName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                    Text("${req.studentRollNumber} · ${req.leaveType}", style = MonoCodeStyle, color = CobaltPrimary)
                                }
                                StatusBadge(label = "PENDING MENTOR", tone = BadgeTone.AMBER)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("${req.startDate} -> ${req.endDate}", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text(req.reason, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = remark,
                                onValueChange = { remark = it },
                                label = { Text("Mentor Remark (Optional)") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { onDecide(req.leaveId, false, remark) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("mentor_reject_leave_${req.leaveId}"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Decline", color = AlertCrimson)
                                }
                                Button(
                                    onClick = { onDecide(req.leaveId, true, remark) },
                                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("mentor_approve_leave_${req.leaveId}"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Approve -> HOD")
                                }
                            }
                        }
                    }
                }

                if (reviewed.isNotEmpty()) {
                    item { SectionHeader(title = "Processed Requests", subtitle = "${reviewed.size} history items") }
                    items(reviewed, key = { it.leaveId }) { req ->
                        val (lbl, tone) = leaveStatusLabelAndTone(req.status)
                        CampusCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${req.studentName} · ${req.leaveType}", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                StatusBadge(label = lbl, tone = tone)
                            }
                            Text("${req.startDate} -> ${req.endDate}", style = MonoCodeStyle, color = InkMuted)
                            if (req.mentorRemark.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Your remark: ${req.mentorRemark}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}
