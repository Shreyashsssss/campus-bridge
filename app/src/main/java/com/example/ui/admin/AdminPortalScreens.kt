package com.example.ui.admin

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdminSystemEventEntity
import com.example.data.model.AdminSystemTelemetrySnapshot
import com.example.data.model.SystemEventCategories
import com.example.data.model.SystemEventSeverities
import com.example.data.model.SystemEventStatuses
import com.example.data.model.UserAccountEntity
import com.example.data.remote.GrafanaTelemetryStatus
import com.example.data.remote.NeonAuthApiStatus
import com.example.data.remote.NeonSyncStatus
import com.example.data.remote.S3StorageStatus
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.CollegeHeaderBanner
import com.example.ui.components.DoodleModuleHeader
import com.example.ui.components.FunctionDoodle
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.fees.formatInr
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoolAlabaster
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoBg
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import kotlin.math.roundToInt

internal fun computeSystemHealthScore(events: List<AdminSystemEventEntity>): Int {
    val active = events.filter { it.status != SystemEventStatuses.RESOLVED }
    var penalty = 0
    active.forEach { ev ->
        penalty += when (ev.severity) {
            SystemEventSeverities.CRITICAL -> 14
            SystemEventSeverities.HIGH -> 8
            SystemEventSeverities.MEDIUM -> 4
            else -> 2
        }
    }
    return (100 - penalty).coerceIn(28, 100)
}

@Composable
fun AdminDashboardScreen(
    adminUser: UserAccountEntity,
    events: List<AdminSystemEventEntity>,
    telemetry: AdminSystemTelemetrySnapshot,
    neonStatus: NeonSyncStatus,
    neonAuthStatus: NeonAuthApiStatus,
    s3Status: S3StorageStatus,
    grafanaStatus: GrafanaTelemetryStatus,
    isRunningAudit: Boolean,
    onRunSystemAudit: () -> Unit,
    onSyncNeonNow: () -> Unit,
    onVerifyNeonAuth: () -> Unit,
    onTestS3Bucket: () -> Unit,
    onSendGrafanaPing: () -> Unit,
    onOpenErrorsTab: () -> Unit,
    onOpenSecurityTab: () -> Unit,
    onOpenAnalyticsTab: () -> Unit,
    onSignOut: () -> Unit
) {
    val healthScore = remember(events) { computeSystemHealthScore(events) }
    val openEvents = remember(events) { events.filter { it.status != SystemEventStatuses.RESOLVED } }
    val resolvedEvents = remember(events) { events.filter { it.status == SystemEventStatuses.RESOLVED } }
    val openErrorsCount = openEvents.count { it.category == SystemEventCategories.ERROR }
    val openBugsCount = openEvents.count { it.category == SystemEventCategories.BUG }
    val openSecurityCount = openEvents.count { it.category == SystemEventCategories.SECURITY }
    val openPerfIntCount = openEvents.count {
        it.category == SystemEventCategories.PERFORMANCE || it.category == SystemEventCategories.INTEGRATION
    }
    val resolutionRate = if (events.isEmpty()) 100 else {
        ((resolvedEvents.size * 100.0) / events.size.toDouble()).roundToInt()
    }
    val healthTone = when {
        healthScore >= 85 -> BadgeTone.EMERALD
        healthScore >= 65 -> BadgeTone.AMBER
        else -> BadgeTone.CRIMSON
    }
    val healthColor = when {
        healthScore >= 85 -> VerifiedEmerald
        healthScore >= 65 -> PendingAmber
        else -> AlertCrimson
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { CollegeHeaderBanner() }

        // Admin Portal Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StatusBadge(label = "ADMIN OPS · ${adminUser.loginId}", tone = BadgeTone.COBALT)
                    Spacer(Modifier.height(6.dp))
                    Text(adminUser.fullName, style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                    Text(
                        text = "System Health, Error Telemetry & Security Command Center",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("admin_sign_out_icon")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = InkMuted)
                }
            }
        }

        // System Health Score Hero Card + Live Audit Scan CTA
        item {
            CampusCard(
                contentPadding = 16.dp,
                borderColor = healthColor.copy(alpha = 0.45f),
                modifier = Modifier.testTag("admin_health_hero_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HealthGaugeRing(score = healthScore, ringColor = healthColor)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusBadge(
                            label = when {
                                healthScore >= 85 -> "SYSTEM HEALTHY"
                                healthScore >= 65 -> "ATTENTION NEEDED"
                                else -> "ACTION REQUIRED"
                            },
                            tone = healthTone
                        )
                        Text(
                            text = "${openEvents.size} Active Issue(s)",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                        Text(
                            text = "${resolvedEvents.size} resolved ($resolutionRate% fix rate) · ${telemetry.totalUsers} users monitored",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        telemetry.lastAuditTimestampMs?.let { ts ->
                            Text(
                                text = "Last scan ${formatTimestamp(ts)}",
                                style = MonoCodeStyle,
                                color = CobaltPrimary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onRunSystemAudit,
                    enabled = !isRunningAudit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("admin_run_audit_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isRunningAudit) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = PureWhite
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Scanning ERP Subsystems…")
                    } else {
                        Icon(Icons.Outlined.MonitorHeart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Run Live Diagnostic Audit")
                    }
                }
            }
        }

        // 4x2 Statistical System KPI Grid
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("admin_kpi_grid_4x2")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminCompactMetricCard(
                        label = "Errors",
                        value = "$openErrorsCount",
                        accent = if (openErrorsCount > 0) AlertCrimson else VerifiedEmerald,
                        container = if (openErrorsCount > 0) AlertCrimsonBg else VerifiedEmeraldBg,
                        onClick = onOpenErrorsTab,
                        modifier = Modifier.weight(1f)
                    )
                    AdminCompactMetricCard(
                        label = "Bugs",
                        value = "$openBugsCount",
                        accent = if (openBugsCount > 0) PendingAmber else VerifiedEmerald,
                        container = if (openBugsCount > 0) PendingAmberBg else VerifiedEmeraldBg,
                        onClick = onOpenErrorsTab,
                        modifier = Modifier.weight(1f)
                    )
                    AdminCompactMetricCard(
                        label = "Security",
                        value = "$openSecurityCount",
                        accent = if (openSecurityCount > 0) AlertCrimson else VerifiedEmerald,
                        container = if (openSecurityCount > 0) AlertCrimsonBg else VerifiedEmeraldBg,
                        onClick = onOpenSecurityTab,
                        modifier = Modifier.weight(1f)
                    )
                    AdminCompactMetricCard(
                        label = "Perf/Int",
                        value = "$openPerfIntCount",
                        accent = InfoIndigo,
                        container = InfoIndigoBg,
                        onClick = onOpenErrorsTab,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminCompactMetricCard(
                        label = "Resolved",
                        value = "$resolutionRate%",
                        accent = VerifiedEmerald,
                        container = VerifiedEmeraldBg,
                        onClick = onOpenAnalyticsTab,
                        modifier = Modifier.weight(1f)
                    )
                    AdminCompactMetricCard(
                        label = "Accounts",
                        value = "${telemetry.totalUsers}",
                        accent = CobaltPrimary,
                        container = CobaltContainer,
                        onClick = onOpenAnalyticsTab,
                        modifier = Modifier.weight(1f)
                    )
                    AdminCompactMetricCard(
                        label = "Sessions",
                        value = "${telemetry.totalAttendanceSessions}",
                        accent = CobaltPrimary,
                        container = CobaltContainer,
                        onClick = onOpenAnalyticsTab,
                        modifier = Modifier.weight(1f)
                    )
                    AdminCompactMetricCard(
                        label = "Anomalies",
                        value = "${telemetry.incompleteProfilesCount + telemetry.pendingLeavesCount}",
                        accent = PendingAmber,
                        container = PendingAmberBg,
                        onClick = onOpenAnalyticsTab,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Statistical Issue Category Distribution Donut Chart
        item {
            AdminIssueDistributionCard(events = events)
        }

        // 7-Day Stability & Incident Trend Chart
        item {
            AdminIncidentTrendCard(events = events)
        }

        // Live Cloud, Database & Grafana OTLP Telemetry Status (Exclusive to Admin)
        item {
            AdminInfrastructureHealthPanel(
                telemetry = telemetry,
                neonStatus = neonStatus,
                neonAuthStatus = neonAuthStatus,
                s3Status = s3Status,
                grafanaStatus = grafanaStatus,
                onSyncNeonNow = onSyncNeonNow,
                onVerifyNeonAuth = onVerifyNeonAuth,
                onTestS3Bucket = onTestS3Bucket,
                onSendGrafanaPing = onSendGrafanaPing
            )
        }
    }
}

@Composable
private fun HealthGaugeRing(score: Int, ringColor: Color) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(score) { started = true }
    val sweep by animateFloatAsState(
        targetValue = if (started) (score / 100f) * 360f else 0f,
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "health_ring"
    )
    Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2f
            val sz = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = SubtleSurface,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = sz,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = sz,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score%",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = InkPrimary
            )
            Text(
                text = "HEALTH",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = InkMuted
            )
        }
    }
}

@Composable
private fun AdminCompactMetricCard(
    label: String,
    value: String,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(container)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent,
                    maxLines = 1
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp),
                color = InkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminIssueDistributionCard(events: List<AdminSystemEventEntity>) {
    val slices = remember(events) {
        listOf(
            Triple("Errors", events.count { it.category == SystemEventCategories.ERROR }, AlertCrimson),
            Triple("Bugs", events.count { it.category == SystemEventCategories.BUG }, PendingAmber),
            Triple("Security", events.count { it.category == SystemEventCategories.SECURITY }, InfoIndigo),
            Triple(
                "Perf & Cloud",
                events.count {
                    it.category == SystemEventCategories.PERFORMANCE ||
                        it.category == SystemEventCategories.INTEGRATION
                },
                CobaltPrimary
            )
        ).filter { it.second > 0 }
    }
    val total = events.size.coerceAtLeast(1)

    CampusCard(contentPadding = 16.dp, modifier = Modifier.testTag("admin_issue_donut_card")) {
        Text(
            text = "Statistical Issue Breakdown",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = InkPrimary
        )
        Text(
            text = "Distribution of detected errors, bugs, security & integration issues",
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.size(124.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 18.dp.toPx()
                    val diameter = size.minDimension - strokeW
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)
                    drawArc(
                        color = SubtleSurface,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW)
                    )
                    var startAngle = -90f
                    slices.forEach { (_, count, color) ->
                        val sweep = (count.toFloat() / total.toFloat()) * 360f
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = (sweep - 3f).coerceAtLeast(2f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${events.size}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkPrimary
                    )
                    Text("TOTAL", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = InkMuted)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                slices.forEach { (label, count, color) ->
                    val pct = ((count * 100.0) / total.toDouble()).roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(label, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                        }
                        Text(
                            text = "$count ($pct%)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminIncidentTrendCard(events: List<AdminSystemEventEntity>) {
    // Compute 6-day buckets ending today from real event timestamps
    val buckets = remember(events) {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        (5 downTo 0).map { daysAgo ->
            val start = now - (daysAgo + 1) * dayMs
            val end = now - daysAgo * dayMs
            val dayEvents = events.filter { it.createdAt in start..end }
            val label = if (daysAgo == 0) "Today" else "D-$daysAgo"
            Triple(
                label,
                dayEvents.count { it.status != SystemEventStatuses.RESOLVED },
                dayEvents.count { it.status == SystemEventStatuses.RESOLVED }
            )
        }
    }
    val maxVal = remember(buckets) {
        buckets.maxOfOrNull { maxOf(it.second, it.third) }?.coerceAtLeast(3) ?: 3
    }

    CampusCard(contentPadding = 16.dp, modifier = Modifier.testTag("admin_trend_chart_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "6-Day Incident & Resolution Trend",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Text(
                    text = "Active detections vs resolved fixes",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LegendDot(color = AlertCrimson, label = "Open")
                LegendDot(color = VerifiedEmerald, label = "Fixed")
            }
        }
        Spacer(Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            val h = size.height - 22.dp.toPx()
            val w = size.width
            val stepX = if (buckets.size > 1) w / (buckets.size - 1).toFloat() else w

            // Horizontal guide lines
            for (g in 0..3) {
                val y = h * (g / 3f)
                drawLine(
                    color = HairlineOutline,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            fun drawSeries(values: List<Int>, lineColor: Color) {
                val pts = values.mapIndexed { idx, v ->
                    Offset(idx * stepX, h - (v.toFloat() / maxVal.toFloat()) * (h - 10.dp.toPx()))
                }
                val area = Path().apply {
                    pts.firstOrNull()?.let { moveTo(it.x, h); lineTo(it.x, it.y) }
                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                    pts.lastOrNull()?.let { lineTo(it.x, h); close() }
                }
                drawPath(
                    path = area,
                    brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.22f), Color.Transparent))
                )
                for (i in 0 until pts.lastIndex) {
                    drawLine(
                        color = lineColor,
                        start = pts[i],
                        end = pts[i + 1],
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                pts.forEach { pt ->
                    drawCircle(color = PureWhite, radius = 4.5.dp.toPx(), center = pt)
                    drawCircle(color = lineColor, radius = 3.dp.toPx(), center = pt)
                }
            }

            drawSeries(buckets.map { it.third }, VerifiedEmerald)
            drawSeries(buckets.map { it.second }, AlertCrimson)
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            buckets.forEach { (label, _, _) ->
                Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
    }
}

@Composable
private fun AdminInfrastructureHealthPanel(
    telemetry: AdminSystemTelemetrySnapshot,
    neonStatus: NeonSyncStatus,
    neonAuthStatus: NeonAuthApiStatus,
    s3Status: S3StorageStatus,
    grafanaStatus: GrafanaTelemetryStatus,
    onSyncNeonNow: () -> Unit,
    onVerifyNeonAuth: () -> Unit,
    onTestS3Bucket: () -> Unit,
    onSendGrafanaPing: () -> Unit
) {
    CampusCard(contentPadding = 16.dp, modifier = Modifier.testTag("admin_infrastructure_panel")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Storage, contentDescription = null, tint = CobaltPrimary)
                Text(
                    text = "Live System & Telemetry Stack",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
            }
            StatusBadge(label = "ADMIN ONLY", tone = BadgeTone.COBALT)
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = HairlineOutline)
        Spacer(Modifier.height(12.dp))

        // 1. Grafana Cloud OTLP
        val (grafLabel, grafTone, grafSub) = when (grafanaStatus) {
            is GrafanaTelemetryStatus.Ready -> Triple(
                "CONNECTED",
                BadgeTone.EMERALD,
                "Service '${grafanaStatus.serviceName}' · ${grafanaStatus.exportedSpans} spans, ${grafanaStatus.exportedMetrics} metrics"
            )
            is GrafanaTelemetryStatus.Error -> Triple("ERROR", BadgeTone.CRIMSON, grafanaStatus.message)
            GrafanaTelemetryStatus.NotConfigured -> Triple(
                "SECRET NEEDED",
                BadgeTone.AMBER,
                "Set GRAFANA_OTLP_AUTH_HEADER in AI Studio Secrets"
            )
        }
        InfrastructureRow(
            title = "Grafana Cloud OTLP",
            subtitle = grafSub,
            statusLabel = grafLabel,
            statusTone = grafTone,
            actionLabel = "Send Test Trace",
            onAction = onSendGrafanaPing
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = HairlineOutline)
        Spacer(Modifier.height(10.dp))

        // 2. Neon PostgreSQL
        val (neonLabel, neonTone, neonSub) = when (neonStatus) {
            is NeonSyncStatus.Connected -> Triple("CONNECTED", BadgeTone.EMERALD, "${neonStatus.databaseName} · ${neonStatus.syncedRecordCount} synced")
            is NeonSyncStatus.Syncing -> Triple("SYNCING", BadgeTone.COBALT, neonStatus.message)
            is NeonSyncStatus.Error -> Triple("ERROR", BadgeTone.CRIMSON, neonStatus.message)
            NeonSyncStatus.NotConfigured -> Triple("LOCAL ONLY", BadgeTone.NEUTRAL, "NEON_DATABASE_URL not set in Secrets")
        }
        InfrastructureRow(
            title = "Neon PostgreSQL",
            subtitle = neonSub,
            statusLabel = neonLabel,
            statusTone = neonTone,
            actionLabel = "Sync Now",
            onAction = onSyncNeonNow
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = HairlineOutline)
        Spacer(Modifier.height(10.dp))

        // 3. Neon Auth & Data API
        val (authLabel, authTone, authSub) = when (neonAuthStatus) {
            is NeonAuthApiStatus.Ready -> Triple("READY", BadgeTone.EMERALD, neonAuthStatus.dataApiHost)
            is NeonAuthApiStatus.Checking -> Triple("CHECKING", BadgeTone.COBALT, neonAuthStatus.message)
            is NeonAuthApiStatus.Error -> Triple("ERROR", BadgeTone.CRIMSON, neonAuthStatus.message)
            NeonAuthApiStatus.NotConfigured -> Triple("OFFLINE", BadgeTone.NEUTRAL, "Not configured")
        }
        InfrastructureRow(
            title = "Neon Auth & Data API",
            subtitle = authSub,
            statusLabel = authLabel,
            statusTone = authTone,
            actionLabel = "Verify API",
            onAction = onVerifyNeonAuth
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = HairlineOutline)
        Spacer(Modifier.height(10.dp))

        // 4. Neon S3 Object Storage
        val (s3Label, s3Tone, s3Sub) = when (s3Status) {
            is S3StorageStatus.Ready -> Triple("READY", BadgeTone.EMERALD, "Bucket '${s3Status.bucket}' · ${s3Status.uploadedCount} object(s)")
            is S3StorageStatus.Uploading -> Triple("TESTING", BadgeTone.COBALT, s3Status.label)
            is S3StorageStatus.Error -> Triple("ERROR", BadgeTone.CRIMSON, s3Status.message)
            S3StorageStatus.NotConfigured -> Triple("SECRET NEEDED", BadgeTone.AMBER, "Configure AWS_ACCESS_KEY_ID & SECRET in Secrets")
        }
        InfrastructureRow(
            title = "Neon Object Storage (S3)",
            subtitle = s3Sub,
            statusLabel = s3Label,
            statusTone = s3Tone,
            actionLabel = "Test Bucket",
            onAction = onTestS3Bucket
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = HairlineOutline)
        Spacer(Modifier.height(10.dp))

        // 5. On-Device Room Engine
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Room Local SQLite Engine", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
                Text(
                    text = "${telemetry.totalUsers} accounts · ${telemetry.totalAttendanceRecords} attendance logs · ${telemetry.totalLeavesCount} leaves",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            StatusBadge(label = "ONLINE", tone = BadgeTone.EMERALD)
        }
    }
}

@Composable
private fun InfrastructureRow(
    title: String,
    subtitle: String,
    statusLabel: String,
    statusTone: BadgeTone,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            StatusBadge(label = statusLabel, tone = statusTone)
        }
        OutlinedButton(
            onClick = onAction,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.height(34.dp)
        ) {
            Text(actionLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun AdminSystemAnalyticsScreen(
    events: List<AdminSystemEventEntity>,
    telemetry: AdminSystemTelemetrySnapshot,
    onRefreshSnapshot: () -> Unit
) {
    val moduleStats = remember(events) {
        events.groupBy { it.module }
            .map { (module, list) ->
                Triple(
                    module,
                    list.count { it.status != SystemEventStatuses.RESOLVED },
                    list.size
                )
            }
            .sortedByDescending { it.third }
    }
    val maxModuleCount = moduleStats.maxOfOrNull { it.third }?.coerceAtLeast(1) ?: 1

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_analytics_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DoodleModuleHeader(
                title = "System Statistics",
                doodle = FunctionDoodle.ANALYTICS_REPORT,
                badgeLabel = "DEEP TELEMETRY",
                badgeTone = BadgeTone.COBALT,
                trailing = {
                    IconButton(onClick = onRefreshSnapshot) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Stats", tint = CobaltPrimary)
                    }
                }
            )
        }

        // Module-Wise Issue Density Bar Chart
        item {
            CampusCard(contentPadding = 16.dp) {
                Text(
                    text = "Module-Wise Issue Density",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Text(
                    text = "Identifies which ERP subsystems produce the most errors, bugs, and alerts",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    moduleStats.forEach { (module, openCount, totalCount) ->
                        val fraction = (totalCount.toFloat() / maxModuleCount.toFloat()).coerceIn(0.08f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(module, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = InkPrimary)
                                Text(
                                    text = "$openCount open / $totalCount total",
                                    style = MonoCodeStyle,
                                    color = if (openCount > 0) AlertCrimson else VerifiedEmerald
                                )
                            }
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = if (openCount > 0) CobaltPrimary else VerifiedEmerald,
                                trackColor = SubtleSurface
                            )
                        }
                    }
                }
            }
        }

        // Account & Role Distribution Statistics
        item {
            CampusCard(contentPadding = 16.dp) {
                Text(
                    text = "Portal Role Distribution",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Text(
                    text = "Active institutional accounts across all 5 RBAC portals",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Spacer(Modifier.height(12.dp))
                val roles = listOf(
                    Triple("Students", telemetry.studentCount, CobaltPrimary),
                    Triple("Parents", telemetry.parentCount, PendingAmber),
                    Triple("Mentors", telemetry.mentorCount, VerifiedEmerald),
                    Triple("HODs", telemetry.hodCount, InfoIndigo),
                    Triple("Admins", telemetry.adminCount, AlertCrimson)
                )
                val maxRole = roles.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    roles.forEach { (role, count, color) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = role,
                                style = MaterialTheme.typography.labelMedium,
                                color = InkPrimary,
                                modifier = Modifier.width(68.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(SubtleSurface)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = (count.toFloat() / maxRole.toFloat()).coerceIn(0.05f, 1f))
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(color)
                                )
                            }
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary,
                                modifier = Modifier.width(24.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }

        // Data Integrity & Operational Anomalies Card
        item {
            CampusCard(contentPadding = 16.dp) {
                Text(
                    text = "Data Integrity & Anomaly Scan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Spacer(Modifier.height(10.dp))
                AnomalyRow(
                    title = "Incomplete Student Profiles",
                    detail = "${telemetry.incompleteProfilesCount} of ${telemetry.studentCount} missing extended fields",
                    isHealthy = telemetry.incompleteProfilesCount == 0
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HairlineOutline)
                AnomalyRow(
                    title = "Pending Leave Approvals",
                    detail = "${telemetry.pendingLeavesCount} open of ${telemetry.totalLeavesCount} total requests",
                    isHealthy = telemetry.pendingLeavesCount <= 1
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HairlineOutline)
                AnomalyRow(
                    title = "Pending Certificate Verifications",
                    detail = "${telemetry.pendingCertificatesCount} awaiting review (${telemetry.totalCertificatesCount} uploaded)",
                    isHealthy = telemetry.pendingCertificatesCount == 0
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HairlineOutline)
                AnomalyRow(
                    title = "Outstanding Fee Ledgers",
                    detail = "${telemetry.feeLedgersWithDueCount} student account(s) · ${formatInr(telemetry.totalFeeDueInr)} total due",
                    isHealthy = telemetry.totalFeeDueInr == 0
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HairlineOutline)
                AnomalyRow(
                    title = "Active Academic Content",
                    detail = "${telemetry.studyMaterialsCount} notes · ${telemetry.assignmentsCount} assignments · ${telemetry.activeAttendanceSessions} live class session(s)",
                    isHealthy = true
                )
            }
        }
    }
}

@Composable
private fun AnomalyRow(title: String, detail: String, isHealthy: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = InkPrimary)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        Spacer(Modifier.width(8.dp))
        StatusBadge(
            label = if (isHealthy) "NORMAL" else "FLAGGED",
            tone = if (isHealthy) BadgeTone.EMERALD else BadgeTone.AMBER
        )
    }
}
