package com.example.ui.parent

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.AttendanceRecordWithCourse
import com.example.data.model.AttendanceSessionEntity
import com.example.data.model.CourseEntity
import com.example.data.model.LeaveRequestWithNames
import com.example.data.model.NotificationEntity
import com.example.data.model.ParentProfileEntity
import com.example.data.model.RemarkCategories
import com.example.data.model.StudentRemarkEntity
import com.example.data.model.StudentWithMentorDetails
import com.example.data.model.UserAccountEntity
import com.example.ui.attendance.DailyAttendanceStatus
import com.example.ui.attendance.StudentAttendanceCalendarView
import com.example.ui.attendance.buildDailyAttendanceMap
import com.example.ui.components.AttendanceRing
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.CollegeHeaderBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FunctionBlockTile
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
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

@Composable
fun ParentDashboardScreen(
    parent: UserAccountEntity,
    parentProfile: ParentProfileEntity?,
    child: StudentWithMentorDetails?,
    childAttendancePct: Double,
    allSessions: List<AttendanceSessionEntity>,
    childRecords: List<AttendanceRecordWithCourse>,
    childLeaves: List<LeaveRequestWithNames>,
    courses: List<CourseEntity>,
    remarks: List<StudentRemarkEntity>,
    notifications: List<NotificationEntity>,
    onOpenCalendar: () -> Unit,
    onOpenRemarks: () -> Unit,
    onOpenAlerts: () -> Unit,
    onSignOut: () -> Unit
) {
    val dailyMap = remember(allSessions, childRecords, childLeaves, courses) {
        buildDailyAttendanceMap(
            allSessions = allSessions,
            studentRecords = childRecords,
            studentLeaves = childLeaves,
            courses = courses
        )
    }
    val presentDays = dailyMap.values.count { it.status == DailyAttendanceStatus.PRESENT }
    val absentDays = dailyMap.values.count { it.status == DailyAttendanceStatus.ABSENT }
    val absenceAlerts = remember(notifications) { notifications.filter { it.category == "ABSENT_ALERT" } }
    val unreadAbsenceAlerts = remember(absenceAlerts) { absenceAlerts.filter { !it.isRead } }
    val latestAbsence = absenceAlerts.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CollegeHeaderBanner()
        }

        // Parent Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusBadge(label = "PARENT PORTAL · ${parent.loginId}", tone = BadgeTone.AMBER)
                    Spacer(Modifier.height(6.dp))
                    Text(parent.fullName, style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                    val relationLabel = parentProfile?.relation ?: "Guardian"
                    Text(
                        text = if (child != null) "$relationLabel of ${child.fullName} (${child.rollNumber})" else parent.department,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("parent_sign_out_icon")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = InkMuted)
                }
            }
        }

        // High-visibility Absence Alert Card whenever child has an absence alert
        if (latestAbsence != null) {
            item {
                CampusCard(
                    containerColor = AlertCrimsonBg,
                    borderColor = AlertCrimson.copy(alpha = 0.55f),
                    contentPadding = 16.dp,
                    onClick = onOpenAlerts,
                    modifier = Modifier.testTag("parent_absence_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(20.dp))
                            Text(
                                text = if (unreadAbsenceAlerts.isNotEmpty()) {
                                    "${unreadAbsenceAlerts.size} New Absence Notification(s)"
                                } else {
                                    "Recent Absence Alert"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AlertCrimson
                            )
                        }
                        StatusBadge(label = "ABSENT ALERT", tone = BadgeTone.CRIMSON)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = latestAbsence.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(formatTimestamp(latestAbsence.createdAt), style = MonoCodeStyle, color = InkMuted)
                        Text(
                            text = "View All Alerts →",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = AlertCrimson
                        )
                    }
                }
            }
        }

        // Child Academic & Attendance Overview Card
        if (child != null) {
            item {
                CampusCard(
                    contentPadding = 16.dp,
                    borderColor = CobaltPrimary.copy(alpha = 0.3f),
                    modifier = Modifier.testTag("parent_child_overview_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AttendanceRing(percentage = childAttendancePct, size = 78.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(child.fullName, style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                            Text(
                                text = "${child.rollNumber} · Sem ${child.semester} · Sec ${child.section}",
                                style = MonoCodeStyle,
                                color = CobaltPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "CGPA ${String.format(Locale.US, "%.2f", child.cgpa)} · ${child.academicStanding}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkPrimary
                            )
                            Text(
                                text = "Mentor: ${child.mentorName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                }
            }
        }

        // Clean 2-Column Function Blocks
        item {
            SectionHeader(
                title = "Parent Services",
                subtitle = "Attendance calendar, remarks & absence alerts"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FunctionBlockTile(
                        title = "Presenty Calendar",
                        subtitle = "Green · Red · Grey daily",
                        icon = Icons.Outlined.CalendarMonth,
                        onClick = onOpenCalendar,
                        accent = CobaltPrimary,
                        accentBg = CobaltContainer,
                        badgeLabel = "${presentDays}P · ${absentDays}A",
                        badgeTone = if (absentDays > 0) BadgeTone.AMBER else BadgeTone.EMERALD,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_dash_open_calendar_btn")
                    )
                    FunctionBlockTile(
                        title = "Kid's Remarks",
                        subtitle = "Mentor & HOD feedback",
                        icon = Icons.Outlined.Comment,
                        onClick = onOpenRemarks,
                        accent = VerifiedEmerald,
                        accentBg = VerifiedEmeraldBg,
                        badgeLabel = "${remarks.size}",
                        badgeTone = BadgeTone.EMERALD,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_dash_open_remarks_btn")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FunctionBlockTile(
                        title = "Absence Alerts",
                        subtitle = "Instant absent notices",
                        icon = Icons.Outlined.NotificationsActive,
                        onClick = onOpenAlerts,
                        accent = if (unreadAbsenceAlerts.isNotEmpty()) AlertCrimson else PendingAmber,
                        accentBg = if (unreadAbsenceAlerts.isNotEmpty()) AlertCrimsonBg else PendingAmberBg,
                        badgeLabel = if (unreadAbsenceAlerts.isNotEmpty()) "${unreadAbsenceAlerts.size} New" else "${absenceAlerts.size}",
                        badgeTone = if (unreadAbsenceAlerts.isNotEmpty()) BadgeTone.CRIMSON else BadgeTone.NEUTRAL,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_dash_open_alerts_btn")
                    )
                    FunctionBlockTile(
                        title = "Daily Record",
                        subtitle = "$presentDays present · $absentDays absent",
                        icon = Icons.Outlined.CheckCircle,
                        onClick = onOpenCalendar,
                        accent = if (childAttendancePct >= 75.0) VerifiedEmerald else AlertCrimson,
                        accentBg = if (childAttendancePct >= 75.0) VerifiedEmeraldBg else AlertCrimsonBg,
                        badgeLabel = "${childAttendancePct.toInt()}%",
                        badgeTone = if (childAttendancePct >= 75.0) BadgeTone.EMERALD else BadgeTone.CRIMSON,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parent_dash_summary_block")
                    )
                }
            }
        }

        // Latest Kid Remarks Preview
        item {
            SectionHeader(
                title = "Latest Faculty & HOD Remarks",
                subtitle = "Academic, attendance & conduct feedback",
                actionLabel = "View All",
                onAction = onOpenRemarks
            )
        }

        if (remarks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Comment,
                    title = "No Remarks Yet",
                    message = "Mentor and HOD remarks for your child will appear here live."
                )
            }
        } else {
            items(remarks.take(2), key = { it.remarkId }) { remark ->
                ParentRemarkCard(remark = remark)
            }
        }
    }
}

@Composable
fun ParentPresentyCalendarScreen(
    child: StudentWithMentorDetails?,
    allSessions: List<AttendanceSessionEntity>,
    childRecords: List<AttendanceRecordWithCourse>,
    childLeaves: List<LeaveRequestWithNames>,
    courses: List<CourseEntity>
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
        ) {
            StatusBadge(label = "FULL-DAY PRESENTY CALENDAR", tone = BadgeTone.COBALT)
            Spacer(Modifier.height(6.dp))
            Text(
                text = child?.let { "${it.fullName}'s Attendance" } ?: "Child Attendance Calendar",
                style = MaterialTheme.typography.headlineMedium,
                color = InkPrimary
            )
            Text(
                text = "Green = Present · Red = Absent · Grey = Approved Leave. Tap any date for class details.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }

        StudentAttendanceCalendarView(
            allSessions = allSessions,
            studentRecords = childRecords,
            studentLeaves = childLeaves,
            courses = courses
        )
    }
}

@Composable
fun ParentRemarksScreen(
    child: StudentWithMentorDetails?,
    remarks: List<StudentRemarkEntity>
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val filteredRemarks = remember(remarks, selectedCategory) {
        if (selectedCategory == "All") remarks else remarks.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                StatusBadge(label = "MENTOR & HOD REMARKS", tone = BadgeTone.COBALT)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = child?.let { "Remarks · ${it.fullName}" } ?: "Student Remarks",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary
                )
                Text(
                    text = "Live performance notes, attendance remarks, and faculty feedback",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }

        if (child != null && child.mentorNote.isNotBlank()) {
            item {
                CampusCard(
                    contentPadding = 16.dp,
                    borderColor = CobaltPrimary.copy(alpha = 0.35f),
                    containerColor = CobaltContainer.copy(alpha = 0.35f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InitialsAvatar(fullName = child.mentorName, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Latest Mentor Summary", style = MaterialTheme.typography.labelLarge, color = CobaltPrimary)
                            Text("${child.mentorName} · ${child.mentorDesignation}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(child.mentorNote, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == "All",
                        onClick = { selectedCategory = "All" },
                        label = { Text("All (${remarks.size})") }
                    )
                }
                items(RemarkCategories.ALL) { cat ->
                    val count = remarks.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text("$cat ($count)") }
                    )
                }
            }
        }

        if (filteredRemarks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Comment,
                    title = "No Remarks Found",
                    message = "There are no remarks in this category yet."
                )
            }
        } else {
            items(filteredRemarks, key = { it.remarkId }) { remark ->
                ParentRemarkCard(remark = remark)
            }
        }
    }
}

@Composable
private fun ParentRemarkCard(remark: StudentRemarkEntity) {
    val tone = when (remark.category) {
        RemarkCategories.APPRECIATION -> BadgeTone.EMERALD
        RemarkCategories.ATTENDANCE -> BadgeTone.CRIMSON
        RemarkCategories.CONDUCT -> BadgeTone.AMBER
        else -> BadgeTone.COBALT
    }
    CampusCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Person, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                Column {
                    Text(remark.authorName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    Text("${remark.authorRole} · ${formatTimestamp(remark.createdAt)}", style = MonoCodeStyle, color = InkMuted)
                }
            }
            StatusBadge(label = remark.category.uppercase(), tone = tone)
        }
        Spacer(Modifier.height(8.dp))
        Text(remark.remarkText, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
    }
}

@Composable
fun ParentNotificationsScreen(
    parent: UserAccountEntity,
    notifications: List<NotificationEntity>,
    onMarkAllRead: () -> Unit,
    onSignOut: () -> Unit
) {
    var filter by remember { mutableStateOf("ALL") }
    val filtered = remember(notifications, filter) {
        when (filter) {
            "ABSENT" -> notifications.filter { it.category == "ABSENT_ALERT" }
            "REMARK" -> notifications.filter { it.category == "REMARK" }
            else -> notifications
        }
    }
    val unreadCount = notifications.count { !it.isRead }
    val absenceCount = notifications.count { it.category == "ABSENT_ALERT" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusBadge(label = "PARENT NOTIFICATIONS", tone = BadgeTone.CRIMSON)
                    Spacer(Modifier.height(6.dp))
                    Text("Absence Alerts & Updates", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                    Text(
                        text = if (unreadCount > 0) "$unreadCount unread alert(s)" else "All notifications read",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                if (unreadCount > 0) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("parent_mark_all_read_btn")
                    ) {
                        Text("Mark Read")
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filter == "ALL",
                        onClick = { filter = "ALL" },
                        label = { Text("All (${notifications.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = filter == "ABSENT",
                        onClick = { filter = "ABSENT" },
                        label = { Text("Absence Alerts ($absenceCount)") },
                        modifier = Modifier.testTag("parent_filter_absent_alerts")
                    )
                }
                item {
                    FilterChip(
                        selected = filter == "REMARK",
                        onClick = { filter = "REMARK" },
                        label = { Text("Remarks (${notifications.count { it.category == "REMARK" }})") }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "No Notifications",
                    message = "You will automatically receive alerts here if your child is absent or receives a new remark."
                )
            }
        } else {
            items(filtered, key = { it.notificationId }) { notif ->
                val isAbsent = notif.category == "ABSENT_ALERT"
                CampusCard(
                    contentPadding = 14.dp,
                    containerColor = if (isAbsent && !notif.isRead) AlertCrimsonBg else PureWhite,
                    borderColor = when {
                        isAbsent -> AlertCrimson.copy(alpha = if (notif.isRead) 0.3f else 0.7f)
                        !notif.isRead -> CobaltPrimary.copy(alpha = 0.45f)
                        else -> HairlineOutline
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isAbsent) Icons.Outlined.WarningAmber else Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = if (isAbsent) AlertCrimson else CobaltPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isAbsent) AlertCrimson else InkPrimary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(
                            label = if (isAbsent) "ABSENT" else notif.category,
                            tone = if (isAbsent) BadgeTone.CRIMSON else BadgeTone.COBALT
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(notif.message, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatTimestamp(notif.createdAt), style = MonoCodeStyle, color = InkMuted)
                        if (!notif.isRead) {
                            Text("UNREAD", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isAbsent) AlertCrimson else CobaltPrimary)
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(color = HairlineOutline)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("parent_alerts_sign_out_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out (${parent.loginId})")
            }
        }
    }
}
