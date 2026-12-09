package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.PureWhite

/**
 * Library of simple, crisp SVG Vector Drawable doodles for every main EDU BRIDGE module.
 * Stored as native Android Vector Drawables (`res/drawable/doodle_*.xml`).
 */
enum class FunctionDoodle(@DrawableRes val drawableRes: Int) {
    LEAVE_APPROVAL(R.drawable.doodle_leave),
    MESSAGING_BROADCAST(R.drawable.doodle_messaging),
    STUDENTS_ROSTER(R.drawable.doodle_students),
    ANALYTICS_REPORT(R.drawable.doodle_analytics),
    FACULTY_MENTORS(R.drawable.doodle_mentors),
    STUDY_MATERIAL(R.drawable.doodle_study_material),
    CLASS_ATTENDANCE(R.drawable.doodle_attendance),
    UPLOAD_NOTES(R.drawable.doodle_upload_notes),
    CREATE_ASSIGNMENT(R.drawable.doodle_assignments),
    TRACK_ASSIGNMENTS(R.drawable.doodle_track_assignments),
    PRESENTY_CALENDAR(R.drawable.doodle_calendar),
    MARKS_GRADES(R.drawable.doodle_marks_grades),
    CERTIFICATES(R.drawable.doodle_certificates),
    PROFILE_ALERTS(R.drawable.doodle_profile),
    REMARKS_FEEDBACK(R.drawable.doodle_remarks),
    ABSENCE_ALERTS(R.drawable.doodle_alerts),
    DAILY_RECORD(R.drawable.doodle_daily_record),
    FEES_SCHOLARSHIP(R.drawable.doodle_fees)
}

/**
 * Renders an SVG Vector Drawable doodle from the EDU BRIDGE doodle library.
 */
@Composable
fun FunctionDoodleIllustration(
    doodle: FunctionDoodle,
    accent: Color = CobaltPrimary,
    accentBg: Color = CobaltContainer,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = doodle.drawableRes),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

/**
 * Compact visual module header card pairing an SVG doodle with a bold module heading
 * (replaces plain text headers on Attendance, Leave, Assignments, Analytics, and other screens).
 */
@Composable
fun DoodleModuleHeader(
    title: String,
    doodle: FunctionDoodle,
    modifier: Modifier = Modifier,
    badgeLabel: String? = null,
    badgeTone: BadgeTone = BadgeTone.COBALT,
    trailing: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineOutline),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FunctionDoodleIllustration(
                doodle = doodle,
                contentDescription = title,
                modifier = Modifier.size(52.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                if (!badgeLabel.isNullOrBlank()) {
                    StatusBadge(label = badgeLabel, tone = badgeTone)
                    Spacer(Modifier.size(4.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}
