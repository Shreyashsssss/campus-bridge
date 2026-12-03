package com.example.ui.mentor

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.example.domain.AttendanceSecurityEngine
import com.example.ui.certificates.MentorCertificateVerificationView
import com.example.ui.components.AttendanceRing
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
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
import com.example.viewmodel.MentorGpsAnchorState
import kotlinx.coroutines.delay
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
    onSignOut: () -> Unit
) {
    val myActiveSession = activeSessions.firstOrNull { it.mentorId == mentor.id }
    val avgAttendance = if (assignedStudents.isEmpty()) 0.0 else {
        assignedStudents.map { attendanceByStudent[it.studentId] ?: 0.0 }.average()
    }
    val atRiskStudents = assignedStudents.filter { (attendanceByStudent[it.studentId] ?: 0.0) < 75.0 }
    val pendingCount = pendingLeaves.count { it.status == LeaveStatuses.PENDING_MENTOR }
    val pendingCertCount = uploadedCertificates.count { it.status == CertificateVerificationStatuses.PENDING_VERIFICATION }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("mentor_sign_out_icon")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = InkMuted)
                }
            }
        }

        // Dynamic QR Attendance Shortcut Card
        item {
            CampusCard(
                containerColor = CobaltPrimary,
                borderColor = CobaltPrimary,
                onClick = onOpenAttendance,
                modifier = Modifier.testTag("mentor_open_qr_console_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (myActiveSession != null) "LIVE QR SESSION ACTIVE" else "START 2FA ATTENDANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = myActiveSession?.let { "${it.courseCode} · ${it.classroom}" }
                                ?: "Launch GPS-Anchored Dynamic QR",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite
                        )
                        Text(
                            text = "Time-limited 30s QR tokens with live classroom geofence",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PureWhite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, tint = CobaltPrimary)
                    }
                }
            }
        }

        // KPI Tiles
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    title = "Assigned Mentees",
                    value = assignedStudents.size.toString(),
                    subtitle = "Synced with HOD",
                    icon = Icons.Outlined.Groups,
                    accent = CobaltPrimary,
                    accentBg = CobaltContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Pending Leaves",
                    value = pendingCount.toString(),
                    subtitle = "Awaiting your review",
                    icon = Icons.Outlined.EventNote,
                    accent = PendingAmber,
                    accentBg = PendingAmberBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    title = "Mentee Attendance",
                    value = "${avgAttendance.roundToInt()}%",
                    subtitle = "2FA verified average",
                    icon = Icons.Outlined.CheckCircle,
                    accent = VerifiedEmerald,
                    accentBg = VerifiedEmeraldBg,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Below 75% Alert",
                    value = atRiskStudents.size.toString(),
                    subtitle = "Require follow-up",
                    icon = Icons.Outlined.WarningAmber,
                    accent = AlertCrimson,
                    accentBg = AlertCrimsonBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Mentor Academics Block — 3 Options: Upload Notes, Create Assignments, Track Assignments
        item {
            CampusCard(
                contentPadding = 16.dp,
                borderColor = CobaltPrimary.copy(alpha = 0.35f),
                modifier = Modifier.testTag("mentor_dashboard_academics_card")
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
                            Text("Academics Hub", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text(
                                text = "$studyMaterialsCount notes/updates · $assignmentsCount active assignments",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                    StatusBadge(label = "3 TOOLS", tone = BadgeTone.COBALT)
                }

                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onOpenAcademics(0) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("mentor_dash_upload_notes_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("1. Upload Notes & Study Updates")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onOpenAcademics(1) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mentor_dash_create_assign_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Assignment, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("2. Create Assign.")
                        }
                        OutlinedButton(
                            onClick = { onOpenAcademics(2) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mentor_dash_track_assign_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("3. Track Assign.")
                        }
                    }
                }
            }
        }

        // At-risk students
        item {
            SectionHeader(
                title = "Assigned Mentees Overview",
                subtitle = "Automatically reflects HOD reassignments",
                actionLabel = "All Mentees",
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
            items(assignedStudents, key = { it.studentId }) { stu ->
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
                            InitialsAvatar(fullName = stu.fullName, size = 40.dp)
                            Column {
                                Text(stu.fullName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text(
                                    text = "${stu.rollNumber} · Sem ${stu.semester} Sec ${stu.section} · CGPA ${String.format(Locale.US, "%.2f", stu.cgpa)}",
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

        if (pendingCertCount > 0) {
            item {
                Button(
                    onClick = onOpenCertificateApprovals,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mentor_dash_verify_certs_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Verify $pendingCertCount Pending Certificate(s)")
                }
            }
        }

        if (pendingCount > 0) {
            item {
                OutlinedButton(
                    onClick = onOpenLeaves,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Review $pendingCount Pending Leave Request(s)")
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
fun MentorAttendanceBroadcasterScreen(
    mentor: UserAccountEntity,
    courses: List<CourseEntity>,
    activeSessions: List<ActiveSessionWithCourse>,
    allAttendanceRecords: List<AttendanceRecordWithCourse>,
    gpsAnchorState: MentorGpsAnchorState,
    onCaptureLiveGps: () -> Unit,
    onLaunchSession: (course: CourseEntity, campusName: String, radiusMeters: Double) -> Unit,
    onCloseSession: (sessionId: String) -> Unit
) {
    val context = LocalContext.current
    val myActiveSession = activeSessions.firstOrNull { it.mentorId == mentor.id }
    var selectedCourse by remember(courses) { mutableStateOf(courses.firstOrNull()) }
    var selectedRadius by remember { mutableDoubleStateOf(150.0) }
    var campusName by remember { mutableStateOf("Main Academic Block") }
    var locationDenied by remember { mutableStateOf(false) }

    val locLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationDenied = !granted
        if (granted) onCaptureLiveGps()
    }

    fun requestLiveAnchor() {
        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (ok) {
            locationDenied = false
            onCaptureLiveGps()
        } else {
            locLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    // 1-second ticker to rotate Dynamic QR every 30 seconds
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(myActiveSession?.sessionId) {
        while (myActiveSession != null) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                StatusBadge(label = "FACULTY 2FA BROADCASTER", tone = BadgeTone.COBALT)
                Spacer(Modifier.height(6.dp))
                Text("Dynamic QR Attendance", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                Text(
                    text = "Anchor the classroom geofence to your live GPS and broadcast a rotating 30-second QR code for students to scan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }

        if (myActiveSession != null) {
            val sessionRecords = allAttendanceRecords.filter { it.sessionId == myActiveSession.sessionId }

            item {
                val secondsLeft = AttendanceSecurityEngine.secondsRemainingInWindow(nowMs)
                val bucket = AttendanceSecurityEngine.currentTimeBucket(nowMs)
                val qrPayload = remember(myActiveSession.sessionId, bucket) {
                    AttendanceSecurityEngine.buildDynamicQrPayload(
                        sessionId = myActiveSession.sessionId,
                        courseId = myActiveSession.courseId,
                        secretSeed = myActiveSession.secretSeed,
                        nowMs = nowMs
                    )
                }
                val qrBitmap = remember(qrPayload) {
                    AttendanceSecurityEngine.generateQrBitmap(qrPayload, 540)
                }

                CampusCard(borderColor = CobaltPrimary, contentPadding = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${myActiveSession.courseCode} · ${myActiveSession.courseTitle}", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                            Text("${myActiveSession.classroom} · ${myActiveSession.campusName}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        StatusBadge(label = "ROTATES IN ${secondsLeft}s", tone = BadgeTone.EMERALD)
                    }

                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { secondsLeft / 30f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = CobaltPrimary,
                        trackColor = HairlineOutline
                    )

                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(PureWhite)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Dynamic time-sensitive attendance QR code",
                            modifier = Modifier.size(230.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "Session: %s\nGeofence: %.5f, %.5f (Radius %dm)",
                            myActiveSession.sessionId,
                            myActiveSession.latitude,
                            myActiveSession.longitude,
                            myActiveSession.radiusMeters.roundToInt()
                        ),
                        style = MonoCodeStyle,
                        color = InkMuted
                    )

                    Spacer(Modifier.height(14.dp))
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
                        Text("End Live Attendance Session", color = AlertCrimson)
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Verified Check-Ins (${sessionRecords.size})",
                    subtitle = "Students verified via GPS geofence + Dynamic QR"
                )
            }
            if (sessionRecords.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.QrCode2,
                        title = "Waiting for Student Scans",
                        message = "Students inside the ${myActiveSession.radiusMeters.roundToInt()}m geofence will appear here the moment they scan the QR."
                    )
                }
            } else {
                items(sessionRecords, key = { it.recordId }) { rec ->
                    CampusCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(rec.studentName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text("${rec.rollNumber} · ${formatTimestamp(rec.verifiedAt)}", style = MonoCodeStyle, color = InkMuted)
                            }
                            StatusBadge(label = "${rec.distanceMeters.roundToInt()}m · 2FA", tone = BadgeTone.EMERALD)
                        }
                    }
                }
            }
        } else {
            item {
                CampusCard(contentPadding = 18.dp) {
                    Text("1. Select Course & Geofence Radius", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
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
                        label = { Text("Campus Block / Building Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))
                    Text("Permitted Geofence Radius", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(50.0, 100.0, 150.0, 250.0).forEach { r ->
                            FilterChip(
                                selected = selectedRadius == r,
                                onClick = { selectedRadius = r },
                                label = { Text("${r.toInt()}m") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = HairlineOutline)
                    Spacer(Modifier.height(14.dp))

                    Text("2. Anchor Classroom Live GPS", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Spacer(Modifier.height(6.dp))
                    when (gpsAnchorState) {
                        MentorGpsAnchorState.Idle -> Text(
                            "Capture your real device GPS coordinates to define the classroom geofence.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        MentorGpsAnchorState.Capturing -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Locking classroom GPS…", style = MaterialTheme.typography.bodySmall)
                        }
                        is MentorGpsAnchorState.Captured -> Surface(
                            color = VerifiedEmeraldBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Classroom Anchor Locked: %.5f, %.5f (±%.0fm)",
                                    gpsAnchorState.lat,
                                    gpsAnchorState.lng,
                                    gpsAnchorState.accuracyMeters
                                ),
                                style = MonoCodeStyle,
                                color = VerifiedEmerald,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        is MentorGpsAnchorState.Error -> Text(
                            text = gpsAnchorState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson
                        )
                    }

                    if (locationDenied) {
                        Spacer(Modifier.height(6.dp))
                        Text("Location permission is required to lock the classroom geofence.", style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { requestLiveAnchor() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("capture_mentor_gps_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Lock Current Classroom GPS")
                    }

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val c = selectedCourse ?: return@Button
                            onLaunchSession(c, campusName, selectedRadius)
                        },
                        enabled = selectedCourse != null && gpsAnchorState is MentorGpsAnchorState.Captured,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_dynamic_qr_session_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Launch Dynamic QR Session")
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
            Text("Mentor Approvals", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
            Text(
                text = "Review mentee leave applications and verify uploaded certificates",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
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
