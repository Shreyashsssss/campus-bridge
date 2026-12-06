package com.example.ui.attendance

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveSessionWithCourse
import com.example.data.model.AttendanceRecordWithCourse
import com.example.data.model.AttendanceSessionEntity
import com.example.data.model.CourseEntity
import com.example.data.model.LeaveRequestWithNames
import com.example.data.model.SubjectAttendanceSummary
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.VerifiedEmerald
import kotlin.math.roundToInt

@Composable
fun StudentAttendanceScreen(
    selectedSubTab: Int,
    onSubTabSelected: (Int) -> Unit,
    activeSessions: List<ActiveSessionWithCourse>,
    allSessions: List<AttendanceSessionEntity>,
    courses: List<CourseEntity>,
    studentLeaves: List<LeaveRequestWithNames>,
    subjectSummaries: List<SubjectAttendanceSummary>,
    attendanceHistory: List<AttendanceRecordWithCourse>,
    onMarkPresent: (sessionId: String) -> Unit
) {
    val attendedSessionIds = remember(attendanceHistory) {
        attendanceHistory.map { it.sessionId }.toSet()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusBadge(label = "CLASS ATTENDANCE", tone = BadgeTone.COBALT)
                StatusBadge(label = "DAILY TRACKER", tone = BadgeTone.EMERALD)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Attendance",
                style = MaterialTheme.typography.headlineMedium,
                color = InkPrimary
            )
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedSubTab == 0,
                    onClick = { onSubTabSelected(0) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("attendance_tab_overview")
                ) {
                    Text("Overview")
                }
                SegmentedButton(
                    selected = selectedSubTab == 1,
                    onClick = { onSubTabSelected(1) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("attendance_tab_calendar")
                ) {
                    Text("Daily Calendar")
                }
            }
        }

        if (selectedSubTab == 1) {
            StudentAttendanceCalendarView(
                allSessions = allSessions,
                studentRecords = attendanceHistory,
                studentLeaves = studentLeaves,
                courses = courses
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Active Class Sessions (Direct 1-tap check-in without GPS or QR)
                item {
                    SectionHeader(
                        title = "Open Class Sessions",
                        subtitle = "Active classes opened by faculty mentors"
                    )
                }

                if (activeSessions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.FactCheck,
                            title = "No Open Sessions Right Now",
                            message = "When a Mentor opens a class attendance session, it will appear here."
                        )
                    }
                } else {
                    items(activeSessions, key = { it.sessionId }) { session ->
                        val isMarked = session.sessionId in attendedSessionIds
                        CampusCard(
                            borderColor = if (isMarked) VerifiedEmerald else CobaltPrimary,
                            contentPadding = 16.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${session.courseCode} · ${session.courseTitle}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "${session.classroom} · ${session.mentorName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                }
                                StatusBadge(
                                    label = if (isMarked) "PRESENT" else "OPEN",
                                    tone = if (isMarked) BadgeTone.EMERALD else BadgeTone.COBALT
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            if (isMarked) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Marked present",
                                        tint = VerifiedEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Your attendance has been marked Present for this session.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VerifiedEmerald
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { onMarkPresent(session.sessionId) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("student_mark_present_${session.sessionId}"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.HowToReg,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Mark Present")
                                }
                            }
                        }
                    }
                }

                // Subject-Wise Attendance Breakdown
                item {
                    SectionHeader(
                        title = "Subject-Wise Attendance",
                        subtitle = "${subjectSummaries.size} enrolled courses"
                    )
                }

                items(subjectSummaries, key = { it.courseId }) { summary ->
                    val pct = summary.percentage.coerceIn(0.0, 100.0)
                    val tone = if (pct >= 75.0) BadgeTone.EMERALD else BadgeTone.CRIMSON
                    val barColor = if (pct >= 75.0) VerifiedEmerald else AlertCrimson
                    CampusCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${summary.courseCode} · ${summary.courseTitle}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "${summary.attendedClasses} of ${summary.totalSessions} classes attended",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            StatusBadge(label = "${pct.roundToInt()}%", tone = tone)
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (pct / 100.0).toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = barColor,
                            trackColor = HairlineOutline
                        )
                    }
                }

                // Attendance History
                item {
                    SectionHeader(
                        title = "Recent Attendance Records",
                        subtitle = "${attendanceHistory.size} recorded classes"
                    )
                }

                if (attendanceHistory.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = "No Attendance Records Yet",
                            message = "Your marked classes will appear here."
                        )
                    }
                } else {
                    items(attendanceHistory.take(15), key = { it.recordId }) { rec ->
                        CampusCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${rec.courseCode} · ${rec.courseTitle}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "${rec.classroom} · ${formatTimestamp(rec.verifiedAt)}",
                                        style = MonoCodeStyle,
                                        color = InkMuted
                                    )
                                }
                                StatusBadge(label = rec.status, tone = BadgeTone.EMERALD)
                            }
                        }
                    }
                }
            }
        }
    }
}
