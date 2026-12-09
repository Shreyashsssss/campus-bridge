package com.example.ui.hod

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupervisorAccount
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecordWithCourse
import com.example.data.model.AttendanceSessionEntity
import com.example.data.model.CourseEntity
import com.example.data.model.HodBroadcastEntity
import com.example.data.model.LeaveRequestWithNames
import com.example.data.model.LeaveStatuses
import com.example.data.model.MentorSummary
import com.example.data.model.StudentWithMentorDetails
import com.example.data.model.UserAccountEntity
import com.example.domain.PdfExportService
import com.example.ui.academics.StudyMaterialEditorSheet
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
import com.example.ui.theme.CoolAlabaster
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HodDashboardScreen(
    hod: UserAccountEntity,
    students: List<StudentWithMentorDetails>,
    mentors: List<MentorSummary>,
    courses: List<CourseEntity>,
    attendanceByStudent: Map<String, Double>,
    leaves: List<LeaveRequestWithNames>,
    broadcasts: List<HodBroadcastEntity>,
    onSendMessageToStudents: (
        targetStudentIds: List<String>,
        audienceLabel: String,
        category: String,
        title: String,
        message: String,
        alsoPostToStudyMaterialUpdates: Boolean
    ) -> Unit,
    onPublishStudyMaterial: (
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onOpenStudents: () -> Unit,
    onOpenMentors: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenLeaves: () -> Unit,
    onSignOut: () -> Unit
) {
    var showPublishMaterialSheet by remember { mutableStateOf(false) }
    var showMessagingSheet by remember { mutableStateOf(false) }
    var selectedAudience by remember { mutableStateOf("ALL") }
    var selectedSpecificStudentId by remember(students) { mutableStateOf(students.firstOrNull()?.studentId) }
    var selectedCategory by remember { mutableStateOf("UPDATE") }
    var messageTitle by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }
    var alsoMirrorToUpdates by remember { mutableStateOf(true) }

    val avgAttendance = if (students.isEmpty()) 0.0 else {
        students.map { attendanceByStudent[it.studentId] ?: 0.0 }.average()
    }
    val pendingFinalLeaves = leaves.count { it.status == LeaveStatuses.PENDING_HOD }
    val atRiskStudents = students.filter { (attendanceByStudent[it.studentId] ?: 0.0) < 75.0 }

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
                    StatusBadge(label = "HOD · SUPER ADMIN CONSOLE", tone = BadgeTone.COBALT)
                    Spacer(Modifier.height(6.dp))
                    Text(hod.fullName, style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                    Text(hod.department, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("hod_sign_out_icon")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = InkMuted)
                }
            }
        }

        // Compact KPI Summary Strip
        item {
            CompactSummaryStrip(
                items = listOf(
                    SummaryStatItem("Students", students.size.toString(), CobaltPrimary),
                    SummaryStatItem(
                        "Avg Attendance",
                        "${avgAttendance.roundToInt()}%",
                        if (avgAttendance >= 75.0) VerifiedEmerald else AlertCrimson
                    ),
                    SummaryStatItem(
                        "At-Risk <75%",
                        atRiskStudents.size.toString(),
                        if (atRiskStudents.isNotEmpty()) AlertCrimson else VerifiedEmerald
                    )
                )
            )
        }

        // Department Functions 4x2 SVG Doodle Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FunctionBlockTile(
                        title = "Messaging",
                        doodle = FunctionDoodle.MESSAGING_BROADCAST,
                        onClick = { showMessagingSheet = true },
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        badgeLabel = "${broadcasts.size}",
                        badgeTone = BadgeTone.COBALT,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hod_messaging_section_card")
                    )
                    FunctionBlockTile(
                        title = "Students",
                        doodle = FunctionDoodle.STUDENTS_ROSTER,
                        onClick = onOpenStudents,
                        accent = VerifiedEmerald,
                        accentBg = VerifiedEmeraldBg,
                        badgeLabel = "${students.size}",
                        badgeTone = BadgeTone.EMERALD,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hod_quick_edit_roster_card")
                    )
                    FunctionBlockTile(
                        title = "Leave Approval",
                        doodle = FunctionDoodle.LEAVE_APPROVAL,
                        onClick = onOpenLeaves,
                        accent = if (pendingFinalLeaves > 0) PendingAmber else VerifiedEmerald,
                        accentBg = if (pendingFinalLeaves > 0) PendingAmberBg else VerifiedEmeraldBg,
                        badgeLabel = if (pendingFinalLeaves > 0) "$pendingFinalLeaves" else "Clear",
                        badgeTone = if (pendingFinalLeaves > 0) BadgeTone.AMBER else BadgeTone.EMERALD,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hod_dash_approvals_block")
                    )
                    FunctionBlockTile(
                        title = "Analytics",
                        doodle = FunctionDoodle.ANALYTICS_REPORT,
                        onClick = onOpenAnalytics,
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hod_dash_analytics_block")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FunctionBlockTile(
                        title = "Mentors",
                        doodle = FunctionDoodle.FACULTY_MENTORS,
                        onClick = onOpenMentors,
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        badgeLabel = "${mentors.size}",
                        badgeTone = BadgeTone.COBALT,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hod_dash_mentors_block")
                    )
                    FunctionBlockTile(
                        title = "Study Notes",
                        doodle = FunctionDoodle.STUDY_MATERIAL,
                        onClick = { showPublishMaterialSheet = true },
                        accent = VerifiedEmerald,
                        accentBg = VerifiedEmeraldBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hod_publish_study_material_btn")
                    )
                    FunctionBlockTile(
                        title = "At-Risk",
                        doodle = FunctionDoodle.ABSENCE_ALERTS,
                        onClick = {
                            selectedAudience = "AT_RISK"
                            alsoMirrorToUpdates = false
                            showMessagingSheet = true
                        },
                        accent = if (atRiskStudents.isNotEmpty()) AlertCrimson else VerifiedEmerald,
                        accentBg = if (atRiskStudents.isNotEmpty()) AlertCrimsonBg else VerifiedEmeraldBg,
                        badgeLabel = if (atRiskStudents.isNotEmpty()) "${atRiskStudents.size}" else "0",
                        badgeTone = if (atRiskStudents.isNotEmpty()) BadgeTone.CRIMSON else BadgeTone.EMERALD,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hod_dash_at_risk_block")
                    )
                    FunctionBlockTile(
                        title = "Dept Report",
                        doodle = FunctionDoodle.CERTIFICATES,
                        onClick = onOpenAnalytics,
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        badgeLabel = "PDF",
                        badgeTone = BadgeTone.COBALT,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hod_dash_pdf_block")
                    )
                }
            }
        }

        // Compact At-Risk Attention Strip
        if (atRiskStudents.isNotEmpty()) {
            item {
                CampusCard(
                    containerColor = AlertCrimsonBg,
                    borderColor = AlertCrimson.copy(alpha = 0.4f),
                    contentPadding = 14.dp,
                    onClick = {
                        selectedAudience = "AT_RISK"
                        alsoMirrorToUpdates = false
                        showMessagingSheet = true
                    }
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
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = AlertCrimson)
                            Column {
                                Text(
                                    text = "${atRiskStudents.size} Student(s) Below 75% Attendance",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AlertCrimson
                                )
                                Text(
                                    text = "Tap to send a targeted attendance alert",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkPrimary
                                )
                            }
                        }
                        Text("Notify →", style = MaterialTheme.typography.labelMedium, color = AlertCrimson)
                    }
                }
            }
        }

        // Recent Sent Messages Preview
        item {
            SectionHeader(
                title = "Recent Department Updates",
                subtitle = "Delivered to student notifications",
                actionLabel = "Compose",
                onAction = { showMessagingSheet = true }
            )
        }
        if (broadcasts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Campaign,
                    title = "No Updates Sent Yet",
                    message = "Tap Messaging & Updates above to notify students."
                )
            }
        } else {
            items(broadcasts.take(2), key = { it.broadcastId }) { b ->
                CampusCard(contentPadding = 14.dp, onClick = { showMessagingSheet = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = b.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(label = b.category, tone = BadgeTone.COBALT)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(b.message, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${b.audienceLabel} · ${b.recipientCount} student(s) · ${formatTimestamp(b.sentAt)}",
                        style = MonoCodeStyle,
                        color = InkMuted
                    )
                }
            }
        }
    }

    if (showMessagingSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMessagingSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Messaging & Student Updates", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                        Text(
                            "Send instant notifications and department updates",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    StatusBadge(label = "BROADCAST", tone = BadgeTone.COBALT)
                }

                Text("Target Audience", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedAudience == "ALL",
                            onClick = {
                                selectedAudience = "ALL"
                                alsoMirrorToUpdates = true
                            },
                            label = { Text("All Students (${students.size})") },
                            modifier = Modifier.testTag("hod_msg_audience_all")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedAudience == "AT_RISK",
                            onClick = {
                                selectedAudience = "AT_RISK"
                                alsoMirrorToUpdates = false
                            },
                            label = { Text("At-Risk <75% (${atRiskStudents.size})") },
                            modifier = Modifier.testTag("hod_msg_audience_risk")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedAudience == "SINGLE",
                            onClick = {
                                selectedAudience = "SINGLE"
                                alsoMirrorToUpdates = false
                            },
                            label = { Text("Specific Student") },
                            modifier = Modifier.testTag("hod_msg_audience_single")
                        )
                    }
                }

                if (selectedAudience == "SINGLE" && students.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(students, key = { it.studentId }) { stu ->
                            FilterChip(
                                selected = selectedSpecificStudentId == stu.studentId,
                                onClick = { selectedSpecificStudentId = stu.studentId },
                                label = { Text("${stu.fullName} (${stu.rollNumber})") }
                            )
                        }
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("UPDATE", "NOTICE", "ACADEMIC", "ATTENDANCE")) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                OutlinedTextField(
                    value = messageTitle,
                    onValueChange = { messageTitle = it },
                    label = { Text("Notification Title") },
                    placeholder = { Text("e.g. Exam Schedule Update or Seminar Alert") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hod_msg_title_input")
                )

                OutlinedTextField(
                    value = messageBody,
                    onValueChange = { messageBody = it },
                    label = { Text("Message / Department Update") },
                    placeholder = { Text("Write instructions or announcement for students...") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hod_msg_body_input")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = alsoMirrorToUpdates,
                        onCheckedChange = { alsoMirrorToUpdates = it },
                        modifier = Modifier.testTag("hod_msg_mirror_checkbox")
                    )
                    Text(
                        text = "Also post in Student Study Material Updates",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary
                    )
                }

                val resolvedTargets = when (selectedAudience) {
                    "ALL" -> students.map { it.studentId } to "All Department Students"
                    "AT_RISK" -> atRiskStudents.map { it.studentId } to "At-Risk Students (<75%)"
                    else -> {
                        val stu = students.firstOrNull { it.studentId == selectedSpecificStudentId }
                        if (stu != null) listOf(stu.studentId) to "${stu.fullName} (${stu.rollNumber})"
                        else emptyList<String>() to "Selected Student"
                    }
                }

                Button(
                    onClick = {
                        onSendMessageToStudents(
                            resolvedTargets.first,
                            resolvedTargets.second,
                            selectedCategory,
                            messageTitle,
                            messageBody,
                            alsoMirrorToUpdates
                        )
                        messageTitle = ""
                        messageBody = ""
                        showMessagingSheet = false
                    },
                    enabled = messageTitle.isNotBlank() && messageBody.isNotBlank() && resolvedTargets.first.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("hod_send_broadcast_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Notification & Update (${resolvedTargets.first.size})")
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showPublishMaterialSheet) {
        StudyMaterialEditorSheet(
            courses = courses,
            existingMaterial = null,
            onDismiss = { showPublishMaterialSheet = false },
            onSave = { code, courseTitle, title, desc, cat, path, name, mime ->
                onPublishStudyMaterial(code, courseTitle, title, desc, cat, path, name, mime)
                showPublishMaterialSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HodStudentsEditorScreen(
    students: List<StudentWithMentorDetails>,
    mentors: List<MentorSummary>,
    attendanceByStudent: Map<String, Double>,
    onSaveStudentEdit: (
        student: StudentWithMentorDetails,
        fullName: String,
        phone: String,
        semester: Int,
        section: String,
        cgpa: Double,
        newMentor: MentorSummary,
        academicStanding: String,
        mentorNote: String
    ) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMentorId by remember { mutableStateOf<String?>(null) }
    var editingStudent by remember { mutableStateOf<StudentWithMentorDetails?>(null) }

    val filtered = remember(students, searchQuery, filterMentorId) {
        students.filter { stu ->
            val matchesMentor = filterMentorId == null || stu.mentorId == filterMentorId
            val matchesQuery = searchQuery.isBlank() ||
                stu.fullName.contains(searchQuery, ignoreCase = true) ||
                stu.rollNumber.contains(searchQuery, ignoreCase = true) ||
                stu.mentorName.contains(searchQuery, ignoreCase = true)
            matchesMentor && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Department Students", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
        Text(
            "Tap any student to edit academic details or reassign their Mentor — updates reflect live everywhere.",
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search student, roll no., or mentor") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hod_student_search_input")
        )

        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = filterMentorId == null,
                    onClick = { filterMentorId = null },
                    label = { Text("All (${students.size})") }
                )
            }
            items(mentors, key = { it.mentorId }) { m ->
                val count = students.count { it.mentorId == m.mentorId }
                FilterChip(
                    selected = filterMentorId == m.mentorId,
                    onClick = { filterMentorId = if (filterMentorId == m.mentorId) null else m.mentorId },
                    label = { Text("${m.fullName.substringAfter(" ")} ($count)") }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(filtered, key = { it.studentId }) { stu ->
                val att = attendanceByStudent[stu.studentId] ?: 0.0
                CampusCard(
                    onClick = { editingStudent = stu },
                    contentPadding = 14.dp,
                    modifier = Modifier.testTag("hod_student_row_${stu.studentId}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            InitialsAvatar(fullName = stu.fullName, size = 42.dp)
                            Column {
                                Text(stu.fullName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text(
                                    text = "${stu.rollNumber} · Sem ${stu.semester} · Sec ${stu.section} · CGPA ${String.format(Locale.US, "%.2f", stu.cgpa)}",
                                    style = MonoCodeStyle,
                                    color = InkMuted
                                )
                            }
                        }
                        StatusBadge(
                            label = "${att.roundToInt()}%",
                            tone = if (att >= 75.0) BadgeTone.EMERALD else BadgeTone.CRIMSON
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = CobaltContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.SupervisorAccount, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Mentor: ${stu.mentorName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkPrimary
                                )
                            }
                            Text(
                                text = "Edit / Reassign",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CobaltPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    editingStudent?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { editingStudent = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PureWhite
        ) {
            HodEditStudentSheetContent(
                student = target,
                mentors = mentors,
                onDismiss = { editingStudent = null },
                onSave = { name, phone, sem, sec, cgpa, newMentor, standing, note ->
                    onSaveStudentEdit(target, name, phone, sem, sec, cgpa, newMentor, standing, note)
                    editingStudent = null
                }
            )
        }
    }
}

@Composable
private fun HodEditStudentSheetContent(
    student: StudentWithMentorDetails,
    mentors: List<MentorSummary>,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        phone: String,
        semester: Int,
        section: String,
        cgpa: Double,
        newMentor: MentorSummary,
        academicStanding: String,
        mentorNote: String
    ) -> Unit
) {
    var fullName by remember(student.studentId) { mutableStateOf(student.fullName) }
    var phone by remember(student.studentId) { mutableStateOf(student.phone) }
    var semesterText by remember(student.studentId) { mutableStateOf(student.semester.toString()) }
    var section by remember(student.studentId) { mutableStateOf(student.section) }
    var cgpaText by remember(student.studentId) { mutableStateOf(String.format(Locale.US, "%.2f", student.cgpa)) }
    var selectedMentorId by remember(student.studentId) { mutableStateOf(student.mentorId) }
    var standing by remember(student.studentId) { mutableStateOf(student.academicStanding) }
    var note by remember(student.studentId) { mutableStateOf(student.mentorNote) }

    val standings = listOf("Dean's List", "Honors", "Good Standing", "Watchlist")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Edit Student & Reassign Mentor", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
        Text(
            "${student.rollNumber} · Live changes update the Student dashboard, Mentor rosters & HOD Analytics immediately.",
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted
        )

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Student Full Name") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hod_edit_name_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = semesterText,
                onValueChange = { if (it.length <= 2) semesterText = it.filter(Char::isDigit) },
                label = { Text("Semester") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = section,
                onValueChange = { if (it.length <= 2) section = it.uppercase() },
                label = { Text("Section") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = cgpaText,
                onValueChange = { cgpaText = it },
                label = { Text("CGPA") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone Number") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Assign Faculty Mentor", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            mentors.forEach { m ->
                val selected = m.mentorId == selectedMentorId
                Surface(
                    onClick = { selectedMentorId = m.mentorId },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) CobaltContainer else CoolAlabaster,
                    border = BorderStroke(1.dp, if (selected) CobaltPrimary else HairlineOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hod_select_mentor_${m.mentorId}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.fullName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                            Text("${m.designation} · ${m.specialization}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                        if (selected) {
                            StatusBadge(label = "ASSIGNED", tone = BadgeTone.COBALT)
                        }
                    }
                }
            }
        }

        Text("Academic Standing", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(standings) { st ->
                FilterChip(
                    selected = standing == st,
                    onClick = { standing = st },
                    label = { Text(st) }
                )
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Advisor / Department Note") },
            minLines = 2,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 16.dp)) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val chosenMentor = mentors.firstOrNull { it.mentorId == selectedMentorId } ?: mentors.first()
                    val parsedSem = semesterText.toIntOrNull()?.coerceIn(1, 8) ?: student.semester
                    val parsedCgpa = cgpaText.toDoubleOrNull()?.coerceIn(0.0, 10.0) ?: student.cgpa
                    onSave(
                        fullName.ifBlank { student.fullName },
                        phone.ifBlank { student.phone },
                        parsedSem,
                        section.ifBlank { student.section },
                        parsedCgpa,
                        chosenMentor,
                        standing,
                        note
                    )
                },
                modifier = Modifier
                    .weight(1.4f)
                    .height(48.dp)
                    .testTag("hod_save_student_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save & Sync Live")
            }
        }
    }
}

@Composable
fun HodMentorsScreen(
    mentors: List<MentorSummary>,
    students: List<StudentWithMentorDetails>,
    attendanceByStudent: Map<String, Double>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Department Mentors", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                Text("${mentors.size} faculty mentors overseeing ${students.size} students", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
        }

        items(mentors, key = { it.mentorId }) { mentor ->
            val assigned = students.filter { it.mentorId == mentor.mentorId }
            val avgAtt = if (assigned.isEmpty()) 0.0 else assigned.map { attendanceByStudent[it.studentId] ?: 0.0 }.average()

            CampusCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        InitialsAvatar(fullName = mentor.fullName, size = 46.dp, bg = VerifiedEmeraldBg, fg = VerifiedEmerald)
                        Column {
                            Text(mentor.fullName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text("${mentor.designation} · ${mentor.employeeCode}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            Text("${mentor.specialization} · ${mentor.cabinNumber}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                    StatusBadge(label = "${assigned.size} Mentees", tone = BadgeTone.COBALT)
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = HairlineOutline)
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mentee Avg Attendance", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    Text("${avgAtt.roundToInt()}%", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = CobaltPrimary)
                }

                if (assigned.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(assigned, key = { it.studentId }) { stu ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CoolAlabaster,
                                border = BorderStroke(1.dp, HairlineOutline)
                            ) {
                                Text(
                                    text = "${stu.fullName} (${stu.rollNumber})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HodAnalyticsAndReportsScreen(
    hod: UserAccountEntity,
    students: List<StudentWithMentorDetails>,
    mentors: List<MentorSummary>,
    courses: List<CourseEntity>,
    sessions: List<AttendanceSessionEntity>,
    records: List<AttendanceRecordWithCourse>,
    attendanceByStudent: Map<String, Double>,
    leaves: List<LeaveRequestWithNames>,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val pendingLeaves = leaves.count { it.status == LeaveStatuses.PENDING_HOD || it.status == LeaveStatuses.PENDING_MENTOR }
    val approvedLeaves = leaves.count { it.status == LeaveStatuses.APPROVED }
    val avgCgpa = if (students.isEmpty()) 0.0 else students.map { it.cgpa }.average()
    val avgAttendance = if (students.isEmpty()) 0.0 else students.map { attendanceByStudent[it.studentId] ?: 0.0 }.average()

    val mentorLoads = remember(mentors, students) {
        mentors.map { m ->
            val count = students.count { it.mentorId == m.mentorId }
            m.fullName.substringAfter(" ") to count
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DoodleModuleHeader(
                title = "Department Analytics",
                doodle = FunctionDoodle.ANALYTICS_REPORT,
                badgeLabel = "LIVE",
                badgeTone = BadgeTone.COBALT
            )
        }

        // Export Department PDF Report CTA
        item {
            Button(
                onClick = {
                    PdfExportService.exportHodDepartmentReport(
                        context = context,
                        department = hod.department,
                        hodName = hod.fullName,
                        students = students,
                        mentors = mentors,
                        attendanceByStudentId = attendanceByStudent,
                        pendingLeavesCount = pendingLeaves
                    ).onSuccess { file ->
                        PdfExportService.sharePdfFile(context, file, "Edu Bridge Department Report")
                        onNotify("Department PDF report generated.")
                    }.onFailure {
                        onNotify("Export failed: ${it.message}")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("hod_export_pdf_report_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Generate & Export Department PDF Report")
            }
        }

        // Summary Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    title = "Dept Avg CGPA",
                    value = String.format(Locale.US, "%.2f", avgCgpa),
                    subtitle = "${students.size} active students",
                    icon = Icons.Outlined.School,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Dept Attendance",
                    value = "${avgAttendance.roundToInt()}%",
                    subtitle = "${records.size} attendance records",
                    icon = Icons.Outlined.CheckCircle,
                    accent = VerifiedEmerald,
                    accentBg = VerifiedEmeraldBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Live Mentor Load Chart (Canvas)
        item {
            CampusCard(contentPadding = 16.dp) {
                Text("Mentor Workload Distribution (Live)", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Text("Recalculates instantly after any mentor reassignment in Students tab", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Spacer(Modifier.height(14.dp))
                val maxLoad = (mentorLoads.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val count = mentorLoads.size.coerceAtLeast(1)
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.44f).coerceAtMost(56.dp.toPx())
                    val maxBarHeight = size.height - 20.dp.toPx()

                    mentorLoads.forEachIndexed { idx, (_, load) ->
                        val fraction = load.toFloat() / maxLoad.toFloat()
                        val barH = (maxBarHeight * fraction).coerceAtLeast(10.dp.toPx())
                        val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val y = size.height - barH

                        drawRoundRect(
                            color = CobaltContainer,
                            topLeft = Offset(x, 8.dp.toPx()),
                            size = Size(barWidth, size.height - 8.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx())
                        )
                        drawRoundRect(
                            color = CobaltPrimary,
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(10.dp.toPx())
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    mentorLoads.forEach { (shortName, load) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$load", style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = CobaltPrimary)
                            Text(shortName, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        }
                    }
                }
            }
        }

        // Subject-wise Attendance Performance
        item {
            CampusCard(contentPadding = 16.dp) {
                Text("Course-Wise Attendance", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Spacer(Modifier.height(12.dp))
                courses.forEach { course ->
                    val heldSessions = sessions.count { it.courseId == course.courseId && !it.isActive }.coerceAtLeast(1)
                    val courseCheckIns = records.count { it.courseId == course.courseId }
                    val expected = (heldSessions * students.size).coerceAtLeast(1)
                    val pct = (courseCheckIns.toDouble() / expected.toDouble() * 100.0).coerceIn(0.0, 100.0)
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${course.code} · ${course.title}", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                            Text("${pct.roundToInt()}%", style = MonoCodeStyle, color = CobaltPrimary)
                        }
                        Spacer(Modifier.height(5.dp))
                        LinearProgressIndicator(
                            progress = { (pct / 100.0).toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (pct >= 75.0) CobaltPrimary else PendingAmber,
                            trackColor = HairlineOutline
                        )
                    }
                }
            }
        }

        // Leave Pipeline Summary
        item {
            CampusCard(contentPadding = 16.dp) {
                Text("Leave Governance Breakdown", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusBadge(label = "$approvedLeaves Approved", tone = BadgeTone.EMERALD)
                    StatusBadge(label = "${leaves.count { it.status == LeaveStatuses.PENDING_HOD }} Awaiting HOD", tone = BadgeTone.COBALT)
                    StatusBadge(label = "${leaves.count { it.status == LeaveStatuses.PENDING_MENTOR }} At Mentor", tone = BadgeTone.AMBER)
                }
            }
        }
    }
}

@Composable
fun HodLeaveApprovalsScreen(
    leaves: List<LeaveRequestWithNames>,
    onDecide: (leaveId: Long, approve: Boolean, remark: String) -> Unit
) {
    val awaitingHod = leaves.filter { it.status == LeaveStatuses.PENDING_HOD }
    val others = leaves.filter { it.status != LeaveStatuses.PENDING_HOD }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DoodleModuleHeader(
                title = "Leave Approval",
                doodle = FunctionDoodle.LEAVE_APPROVAL,
                badgeLabel = if (awaitingHod.isNotEmpty()) "${awaitingHod.size} Pending" else "Clear",
                badgeTone = if (awaitingHod.isNotEmpty()) BadgeTone.AMBER else BadgeTone.EMERALD
            )
        }

        if (awaitingHod.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CheckCircle,
                    title = "No Pending Leave Approvals",
                    message = "All mentor-approved leave requests have been finalized."
                )
            }
        } else {
            items(awaitingHod, key = { it.leaveId }) { req ->
                var remark by remember(req.leaveId) { mutableStateOf("") }
                CampusCard(borderColor = CobaltPrimary.copy(alpha = 0.5f), contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.studentName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text("${req.studentRollNumber} · Sec ${req.studentSection} · Mentor: ${req.mentorName}", style = MonoCodeStyle, color = CobaltPrimary)
                        }
                        StatusBadge(label = "READY FOR HOD", tone = BadgeTone.COBALT)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("${req.leaveType} · ${req.startDate} -> ${req.endDate}", style = MaterialTheme.typography.labelMedium, color = InkPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(req.reason, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                    if (req.mentorRemark.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Surface(color = VerifiedEmeraldBg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Mentor Verified: ${req.mentorRemark}",
                                style = MaterialTheme.typography.bodySmall,
                                color = VerifiedEmerald,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = remark,
                        onValueChange = { remark = it },
                        label = { Text("HOD Final Remark (Optional)") },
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
                                .testTag("hod_reject_leave_${req.leaveId}"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Reject", color = AlertCrimson)
                        }
                        Button(
                            onClick = { onDecide(req.leaveId, true, remark) },
                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hod_approve_leave_${req.leaveId}"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Final Approve")
                        }
                    }
                }
            }
        }

        if (others.isNotEmpty()) {
            item { SectionHeader(title = "All Department Leave Records", subtitle = "${others.size} items") }
            items(others, key = { it.leaveId }) { req ->
                val (lbl, tone) = leaveStatusLabelAndTone(req.status)
                CampusCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${req.studentName} · ${req.leaveType}", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text("${req.startDate} -> ${req.endDate} · Mentor: ${req.mentorName}", style = MonoCodeStyle, color = InkMuted)
                        }
                        StatusBadge(label = lbl, tone = tone)
                    }
                }
            }
        }
    }
}
