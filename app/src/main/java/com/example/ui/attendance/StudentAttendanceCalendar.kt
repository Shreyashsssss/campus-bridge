package com.example.ui.attendance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecordWithCourse
import com.example.data.model.AttendanceSessionEntity
import com.example.data.model.CourseEntity
import com.example.data.model.LeaveRequestWithNames
import com.example.data.model.LeaveStatuses
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoolAlabaster
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val LeaveGreyFill = Color(0xFF94A3B8)
private val LeaveGreyBg = Color(0xFFF1F5F9)
private val LeaveGreyText = Color(0xFF475569)

enum class DailyAttendanceStatus {
    PRESENT,
    ABSENT,
    ON_LEAVE,
    NO_CLASS
}

data class DailyAttendanceSummary(
    val dateKey: String,
    val status: DailyAttendanceStatus,
    val attendedCourses: List<String> = emptyList(),
    val missedCourses: List<String> = emptyList(),
    val leaveInfo: LeaveRequestWithNames? = null
)

fun dateKeyFromMillis(ms: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date(ms))
}

fun buildDailyAttendanceMap(
    allSessions: List<AttendanceSessionEntity>,
    studentRecords: List<AttendanceRecordWithCourse>,
    studentLeaves: List<LeaveRequestWithNames>,
    courses: List<CourseEntity>
): Map<String, DailyAttendanceSummary> {
    val courseMap = courses.associateBy { it.courseId }
    val result = mutableMapOf<String, DailyAttendanceSummary>()
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    // 1. Collect all dates covered by APPROVED leaves
    val leaveByDate = mutableMapOf<String, LeaveRequestWithNames>()
    studentLeaves
        .filter { it.status == LeaveStatuses.APPROVED }
        .forEach { leave ->
            val start = runCatching { isoFmt.parse(leave.startDate) }.getOrNull()
            val end = runCatching { isoFmt.parse(leave.endDate) }.getOrNull()
            if (start != null && end != null && !end.before(start)) {
                val cal = Calendar.getInstance().apply { time = start }
                var guard = 0
                while (!cal.time.after(end) && guard < 60) {
                    leaveByDate[isoFmt.format(cal.time)] = leave
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                    guard++
                }
            }
        }

    // 2. Group sessions & student attendance records by yyyy-MM-dd
    val sessionsByDate = allSessions.groupBy { dateKeyFromMillis(it.startedAt) }
    val recordsByDate = studentRecords.groupBy { dateKeyFromMillis(it.verifiedAt) }
    val recordsBySessionId = studentRecords.associateBy { it.sessionId }

    val allRelevantDates = (sessionsByDate.keys + recordsByDate.keys + leaveByDate.keys).toSet()

    allRelevantDates.forEach { key ->
        val dayLeave = leaveByDate[key]
        val daySessions = sessionsByDate[key].orEmpty()
        val dayRecords = recordsByDate[key].orEmpty()

        val attendedLabels = dayRecords.map { "${it.courseCode} · ${it.courseTitle}" }.distinct()
        val missedLabels = daySessions
            .filter { !it.isActive && !recordsBySessionId.containsKey(it.sessionId) }
            .map { ses ->
                val c = courseMap[ses.courseId]
                if (c != null) "${c.code} · ${c.title}" else ses.sessionId
            }
            .distinct()

        val status = when {
            dayLeave != null -> DailyAttendanceStatus.ON_LEAVE
            dayRecords.isNotEmpty() -> DailyAttendanceStatus.PRESENT
            daySessions.any { !it.isActive } -> DailyAttendanceStatus.ABSENT
            else -> DailyAttendanceStatus.NO_CLASS
        }

        if (status != DailyAttendanceStatus.NO_CLASS) {
            result[key] = DailyAttendanceSummary(
                dateKey = key,
                status = status,
                attendedCourses = attendedLabels,
                missedCourses = missedLabels,
                leaveInfo = dayLeave
            )
        }
    }

    return result
}

@Composable
fun StudentAttendanceCalendarView(
    allSessions: List<AttendanceSessionEntity>,
    studentRecords: List<AttendanceRecordWithCourse>,
    studentLeaves: List<LeaveRequestWithNames>,
    courses: List<CourseEntity>
) {
    val todayCal = remember { Calendar.getInstance() }
    val todayKey = remember { dateKeyFromMillis(todayCal.timeInMillis) }

    var displayedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) } // 0-indexed
    var selectedDateKey by remember { mutableStateOf(todayKey) }

    val dailyMap = remember(allSessions, studentRecords, studentLeaves, courses) {
        buildDailyAttendanceMap(
            allSessions = allSessions,
            studentRecords = studentRecords,
            studentLeaves = studentLeaves,
            courses = courses
        )
    }

    val monthCalendar = remember(displayedYear, displayedMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val monthTitle = remember(displayedYear, displayedMonth) {
        SimpleDateFormat("MMMM yyyy", Locale.US).format(monthCalendar.time)
    }
    val daysInMonth = monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = monthCalendar.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6

    // Calculate counts for the displayed month
    val monthPrefix = remember(displayedYear, displayedMonth) {
        String.format(Locale.US, "%04d-%02d-", displayedYear, displayedMonth + 1)
    }
    val monthSummaries = remember(dailyMap, monthPrefix) {
        dailyMap.filterKeys { it.startsWith(monthPrefix) }.values
    }
    val presentDays = monthSummaries.count { it.status == DailyAttendanceStatus.PRESENT }
    val absentDays = monthSummaries.count { it.status == DailyAttendanceStatus.ABSENT }
    val leaveDays = monthSummaries.count { it.status == DailyAttendanceStatus.ON_LEAVE }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Monthly Totals Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CalendarStatPill(
                    label = "Present",
                    count = presentDays,
                    dotColor = VerifiedEmerald,
                    bgColor = VerifiedEmeraldBg,
                    textColor = VerifiedEmerald,
                    modifier = Modifier.weight(1f)
                )
                CalendarStatPill(
                    label = "Absent",
                    count = absentDays,
                    dotColor = AlertCrimson,
                    bgColor = AlertCrimsonBg,
                    textColor = AlertCrimson,
                    modifier = Modifier.weight(1f)
                )
                CalendarStatPill(
                    label = "On Leave",
                    count = leaveDays,
                    dotColor = LeaveGreyFill,
                    bgColor = LeaveGreyBg,
                    textColor = LeaveGreyText,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Main Interactive Calendar Card
        item {
            CampusCard(contentPadding = 16.dp) {
                // Month Navigation Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            val cal = (monthCalendar.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                            displayedYear = cal.get(Calendar.YEAR)
                            displayedMonth = cal.get(Calendar.MONTH)
                        },
                        modifier = Modifier.testTag("calendar_prev_month_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = InkPrimary
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "Full-Day Attendance Record",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }

                    IconButton(
                        onClick = {
                            val cal = (monthCalendar.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                            displayedYear = cal.get(Calendar.YEAR)
                            displayedMonth = cal.get(Calendar.MONTH)
                        },
                        modifier = Modifier.testTag("calendar_next_month_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = InkPrimary
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Legend Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CoolAlabaster)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = VerifiedEmerald, label = "Present")
                    LegendDot(color = AlertCrimson, label = "Absent")
                    LegendDot(color = LeaveGreyFill, label = "On Leave")
                }

                Spacer(Modifier.height(14.dp))

                // Weekday Headers
                val weekDays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekDays.forEach { dayName ->
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = InkMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Calendar Rows (6 weeks max)
                val totalCells = firstDayOffset + daysInMonth
                val totalRows = (totalCells + 6) / 7

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (row in 0 until totalRows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (col in 0 until 7) {
                                val cellIndex = row * 7 + col
                                val dayNum = cellIndex - firstDayOffset + 1
                                if (dayNum in 1..daysInMonth) {
                                    val key = String.format(
                                        Locale.US,
                                        "%04d-%02d-%02d",
                                        displayedYear,
                                        displayedMonth + 1,
                                        dayNum
                                    )
                                    val summary = dailyMap[key]
                                    val status = summary?.status ?: DailyAttendanceStatus.NO_CLASS
                                    val isSelected = selectedDateKey == key
                                    val isToday = todayKey == key

                                    CalendarDayCell(
                                        dayNumber = dayNum,
                                        status = status,
                                        isSelected = isSelected,
                                        isToday = isToday,
                                        onClick = { selectedDateKey = key },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("calendar_day_$key")
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Day Detail Card
        item {
            SelectedDayDetailCard(
                dateKey = selectedDateKey,
                summary = dailyMap[selectedDateKey]
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun CalendarStatPill(
    label: String,
    count: Int,
    dotColor: Color,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineOutline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = bgColor
            ) {
                Text(
                    text = "$count days",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = textColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = InkPrimary
        )
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    status: DailyAttendanceStatus,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when (status) {
        DailyAttendanceStatus.PRESENT -> VerifiedEmerald
        DailyAttendanceStatus.ABSENT -> AlertCrimson
        DailyAttendanceStatus.ON_LEAVE -> LeaveGreyFill
        DailyAttendanceStatus.NO_CLASS -> CoolAlabaster
    }
    val textColor = when (status) {
        DailyAttendanceStatus.NO_CLASS -> InkPrimary
        else -> PureWhite
    }
    val borderStrokeColor = when {
        isSelected -> CobaltPrimary
        isToday -> CobaltPrimary.copy(alpha = 0.55f)
        status == DailyAttendanceStatus.NO_CLASS -> HairlineOutline
        else -> Color.Transparent
    }
    val borderWidth = if (isSelected) 2.5.dp else if (isToday) 1.5.dp else 1.dp

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(borderWidth, borderStrokeColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (status != DailyAttendanceStatus.NO_CLASS || isToday) FontWeight.Bold else FontWeight.Medium
                ),
                color = textColor
            )
            if (isToday) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (status == DailyAttendanceStatus.NO_CLASS) CobaltPrimary else PureWhite)
                )
            }
        }
    }
}

@Composable
private fun SelectedDayDetailCard(
    dateKey: String,
    summary: DailyAttendanceSummary?
) {
    val formattedDate = remember(dateKey) {
        val parsed = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey) }.getOrNull()
        if (parsed != null) {
            SimpleDateFormat("EEEE, dd MMM yyyy", Locale.US).format(parsed)
        } else {
            dateKey
        }
    }

    val status = summary?.status ?: DailyAttendanceStatus.NO_CLASS
    val (badgeLabel, badgeTone, icon, accentColor) = when (status) {
        DailyAttendanceStatus.PRESENT -> Quadruple("PRESENT", BadgeTone.EMERALD, Icons.Outlined.CheckCircle, VerifiedEmerald)
        DailyAttendanceStatus.ABSENT -> Quadruple("ABSENT", BadgeTone.CRIMSON, Icons.Outlined.HighlightOff, AlertCrimson)
        DailyAttendanceStatus.ON_LEAVE -> Quadruple("ON LEAVE", BadgeTone.NEUTRAL, Icons.Outlined.EventBusy, LeaveGreyText)
        DailyAttendanceStatus.NO_CLASS -> Quadruple("NO CLASSES", BadgeTone.COBALT, Icons.Outlined.CalendarMonth, CobaltPrimary)
    }

    CampusCard(contentPadding = 16.dp) {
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
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when (status) {
                                DailyAttendanceStatus.PRESENT -> VerifiedEmeraldBg
                                DailyAttendanceStatus.ABSENT -> AlertCrimsonBg
                                DailyAttendanceStatus.ON_LEAVE -> LeaveGreyBg
                                DailyAttendanceStatus.NO_CLASS -> CobaltContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = badgeLabel, tint = accentColor, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(formattedDate, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text(dateKey, style = MonoCodeStyle, color = InkMuted)
                }
            }
            if (status == DailyAttendanceStatus.ON_LEAVE) {
                Surface(shape = RoundedCornerShape(999.dp), color = LeaveGreyBg) {
                    Text(
                        text = "ON LEAVE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LeaveGreyText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                StatusBadge(label = badgeLabel, tone = badgeTone)
            }
        }

        Spacer(Modifier.height(10.dp))

        when (status) {
            DailyAttendanceStatus.PRESENT -> {
                Text(
                    text = "Full-day attendance marked Present via Two-Factor GPS + Dynamic QR verification.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                if (!summary?.attendedCourses.isNullOrEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    summary!!.attendedCourses.forEach { c ->
                        Text("• $c", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                    }
                }
            }
            DailyAttendanceStatus.ABSENT -> {
                Text(
                    text = "Marked Absent — scheduled class session(s) held with no 2FA check-in and no approved leave.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AlertCrimson
                )
                if (!summary?.missedCourses.isNullOrEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    summary!!.missedCourses.forEach { c ->
                        Text("• Missed: $c", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                    }
                }
            }
            DailyAttendanceStatus.ON_LEAVE -> {
                val leave = summary?.leaveInfo
                Text(
                    text = if (leave != null) {
                        "Approved ${leave.leaveType} (${leave.startDate} to ${leave.endDate}): ${leave.reason}"
                    } else {
                        "Marked On Leave (approved by Mentor & HOD)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = LeaveGreyText
                )
            }
            DailyAttendanceStatus.NO_CLASS -> {
                Text(
                    text = "No completed attendance sessions or approved leave recorded for this date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
