package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.LeaveStatuses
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
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class BadgeTone { COBALT, EMERALD, AMBER, CRIMSON, NEUTRAL }

@Composable
fun CollegeHeaderBanner(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("college_header_banner"),
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineOutline),
        tonalElevation = 0.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_college_header_banner),
            contentDescription = "Tulsiramji Gaikwad-Patil College of Engineering & Technology — An Autonomous Institute (DTE 4151, NAAC A+, NBA, AICTE IDEALab)",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(800f / 144f)
        )
    }
}

@Composable
fun CampusCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PureWhite,
    borderColor: Color = HairlineOutline,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (tone) {
        BadgeTone.COBALT -> CobaltContainer to CobaltDark
        BadgeTone.EMERALD -> VerifiedEmeraldBg to VerifiedEmerald
        BadgeTone.AMBER -> PendingAmberBg to PendingAmber
        BadgeTone.CRIMSON -> AlertCrimsonBg to AlertCrimson
        BadgeTone.NEUTRAL -> InfoIndigoBg to InfoIndigo
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color = CobaltPrimary,
    accentBg: Color = CobaltContainer,
    modifier: Modifier = Modifier
) {
    CampusCard(modifier = modifier, contentPadding = 14.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = InkPrimary,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FunctionBlockTile(
    title: String,
    doodle: FunctionDoodle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = CobaltPrimary,
    accentBg: Color = CobaltContainer,
    badgeLabel: String? = null,
    badgeTone: BadgeTone = BadgeTone.COBALT
) {
    val (pillBg, pillFg) = when (badgeTone) {
        BadgeTone.EMERALD -> VerifiedEmeraldBg to VerifiedEmerald
        BadgeTone.AMBER -> PendingAmberBg to PendingAmber
        BadgeTone.CRIMSON -> AlertCrimsonBg to AlertCrimson
        BadgeTone.COBALT -> CobaltContainer to CobaltPrimary
        BadgeTone.NEUTRAL -> SubtleSurface to InkMuted
    }
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp),
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineOutline),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            if (!badgeLabel.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pillBg,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 11.sp
                        ),
                        color = pillFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (!badgeLabel.isNullOrBlank()) 12.dp else 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                FunctionDoodleIllustration(
                    doodle = doodle,
                    accent = accent,
                    accentBg = accentBg,
                    contentDescription = title,
                    modifier = Modifier.size(46.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 13.5.sp
                    ),
                    color = InkPrimary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

data class SummaryStatItem(
    val label: String,
    val value: String,
    val valueColor: Color = InkPrimary
)

@Composable
fun CompactSummaryStrip(
    items: List<SummaryStatItem>,
    modifier: Modifier = Modifier
) {
    CampusCard(modifier = modifier, contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = item.value,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = item.valueColor,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (index < items.lastIndex) {
                    VerticalDivider(
                        modifier = Modifier.height(30.dp),
                        thickness = 1.dp,
                        color = HairlineOutline
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = CobaltPrimary
                )
            }
        }
    }
}

@Composable
fun AttendanceRing(
    percentage: Double,
    size: Dp = 76.dp,
    strokeWidth: Dp = 8.dp
) {
    val clamped = percentage.coerceIn(0.0, 100.0).toFloat()
    val strokeColor = when {
        clamped >= 80f -> VerifiedEmerald
        clamped >= 75f -> CobaltPrimary
        clamped >= 65f -> PendingAmber
        else -> AlertCrimson
    }
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = HairlineOutline,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = strokeColor,
                startAngle = -90f,
                sweepAngle = (clamped / 100f) * 360f,
                useCenter = false,
                style = stroke
            )
        }
        Text(
            text = "${clamped.toInt()}%",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = InkPrimary
        )
    }
}

@Composable
fun LeaveStatusPipeline(status: String) {
    val mentorDone = status in listOf(LeaveStatuses.PENDING_HOD, LeaveStatuses.APPROVED, LeaveStatuses.REJECTED_HOD)
    val mentorRejected = status == LeaveStatuses.REJECTED_MENTOR
    val hodApproved = status == LeaveStatuses.APPROVED
    val hodRejected = status == LeaveStatuses.REJECTED_HOD

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PipelineChip(
            label = "Submitted",
            icon = Icons.Outlined.CheckCircle,
            tint = VerifiedEmerald,
            bg = VerifiedEmeraldBg,
            modifier = Modifier.weight(1f)
        )
        PipelineChip(
            label = when {
                mentorRejected -> "Mentor Declined"
                mentorDone -> "Mentor OK"
                else -> "Mentor Wait"
            },
            icon = when {
                mentorRejected -> Icons.Outlined.HighlightOff
                mentorDone -> Icons.Outlined.CheckCircle
                else -> Icons.Outlined.HourglassTop
            },
            tint = when {
                mentorRejected -> AlertCrimson
                mentorDone -> VerifiedEmerald
                else -> PendingAmber
            },
            bg = when {
                mentorRejected -> AlertCrimsonBg
                mentorDone -> VerifiedEmeraldBg
                else -> PendingAmberBg
            },
            modifier = Modifier.weight(1f)
        )
        PipelineChip(
            label = when {
                hodApproved -> "HOD Approved"
                hodRejected -> "HOD Declined"
                mentorRejected -> "Closed"
                else -> "HOD Final"
            },
            icon = when {
                hodApproved -> Icons.Outlined.CheckCircle
                hodRejected || mentorRejected -> Icons.Outlined.HighlightOff
                else -> Icons.Outlined.HourglassTop
            },
            tint = when {
                hodApproved -> VerifiedEmerald
                hodRejected || mentorRejected -> AlertCrimson
                status == LeaveStatuses.PENDING_HOD -> CobaltPrimary
                else -> InkMuted
            },
            bg = when {
                hodApproved -> VerifiedEmeraldBg
                hodRejected || mentorRejected -> AlertCrimsonBg
                status == LeaveStatuses.PENDING_HOD -> CobaltContainer
                else -> HairlineOutline.copy(alpha = 0.5f)
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PipelineChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun InitialsAvatar(
    fullName: String,
    size: Dp = 44.dp,
    bg: Color = CobaltContainer,
    fg: Color = CobaltPrimary
) {
    val initials = fullName.trim().split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "EB" }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = fg
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    CampusCard(modifier = modifier, contentPadding = 24.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(CobaltContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = CobaltPrimary, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
            Spacer(Modifier.height(4.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
    }
}

fun leaveStatusLabelAndTone(status: String): Pair<String, BadgeTone> = when (status) {
    LeaveStatuses.PENDING_MENTOR -> "Pending Mentor" to BadgeTone.AMBER
    LeaveStatuses.PENDING_HOD -> "Pending HOD" to BadgeTone.COBALT
    LeaveStatuses.APPROVED -> "Approved" to BadgeTone.EMERALD
    LeaveStatuses.REJECTED_MENTOR -> "Declined (Mentor)" to BadgeTone.CRIMSON
    LeaveStatuses.REJECTED_HOD -> "Declined (HOD)" to BadgeTone.CRIMSON
    else -> status to BadgeTone.NEUTRAL
}

fun formatTimestamp(ms: Long): String {
    val fmt = SimpleDateFormat("dd MMM · hh:mm a", Locale.US)
    return fmt.format(Date(ms))
}
