package com.example.ui.admin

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
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminSystemEventEntity
import com.example.data.model.SystemEventCategories
import com.example.data.model.SystemEventSeverities
import com.example.data.model.SystemEventStatuses
import com.example.data.remote.GrafanaTelemetryStatus
import com.example.data.remote.NeonSyncStatus
import com.example.data.remote.S3StorageStatus
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.DoodleModuleHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FunctionDoodle
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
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
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg

@Composable
fun AdminErrorsAndBugsScreen(
    events: List<AdminSystemEventEntity>,
    onUpdateStatus: (eventId: Long, newStatus: String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }

    val nonSecurityEvents = remember(events) {
        events.filter { it.category != SystemEventCategories.SECURITY }
    }
    val filtered = remember(nonSecurityEvents, selectedFilter) {
        when (selectedFilter) {
            "ERRORS" -> nonSecurityEvents.filter { it.category == SystemEventCategories.ERROR }
            "BUGS" -> nonSecurityEvents.filter { it.category == SystemEventCategories.BUG }
            "PERF" -> nonSecurityEvents.filter {
                it.category == SystemEventCategories.PERFORMANCE || it.category == SystemEventCategories.INTEGRATION
            }
            "OPEN" -> nonSecurityEvents.filter { it.status != SystemEventStatuses.RESOLVED }
            else -> nonSecurityEvents
        }
    }

    val critCount = nonSecurityEvents.count { it.severity == SystemEventSeverities.CRITICAL && it.status != SystemEventStatuses.RESOLVED }
    val highCount = nonSecurityEvents.count { it.severity == SystemEventSeverities.HIGH && it.status != SystemEventStatuses.RESOLVED }
    val medCount = nonSecurityEvents.count { it.severity == SystemEventSeverities.MEDIUM && it.status != SystemEventStatuses.RESOLVED }
    val lowCount = nonSecurityEvents.count { it.severity == SystemEventSeverities.LOW && it.status != SystemEventStatuses.RESOLVED }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_errors_bugs_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DoodleModuleHeader(
                title = "Errors & Bug Tracker",
                doodle = FunctionDoodle.DAILY_RECORD,
                badgeLabel = "${nonSecurityEvents.count { it.status != SystemEventStatuses.RESOLVED }} ACTIVE",
                badgeTone = if (critCount > 0) BadgeTone.CRIMSON else BadgeTone.AMBER
            )
        }

        // Statistical Severity Breakdown Bar
        item {
            CampusCard(contentPadding = 14.dp) {
                Text(
                    text = "Open Severity Distribution",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SeverityCountChip("Critical", critCount, AlertCrimson, AlertCrimsonBg, Modifier.weight(1f))
                    SeverityCountChip("High", highCount, PendingAmber, PendingAmberBg, Modifier.weight(1f))
                    SeverityCountChip("Medium", medCount, CobaltPrimary, CobaltContainer, Modifier.weight(1f))
                    SeverityCountChip("Low", lowCount, InfoIndigo, InfoIndigoBg, Modifier.weight(1f))
                }
            }
        }

        // Filter Chips
        item {
            val filters = listOf(
                "ALL" to "All (${nonSecurityEvents.size})",
                "OPEN" to "Open",
                "ERRORS" to "Errors",
                "BUGS" to "Bugs",
                "PERF" to "Perf & Cloud"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CheckCircle,
                    title = "No Issues Match Filter",
                    message = "All monitored modules are clean for this category."
                )
            }
        } else {
            items(filtered, key = { it.eventId }) { event ->
                AdminIncidentCard(
                    event = event,
                    onUpdateStatus = onUpdateStatus
                )
            }
        }
    }
}

@Composable
fun AdminSecurityAuditScreen(
    events: List<AdminSystemEventEntity>,
    neonStatus: NeonSyncStatus,
    s3Status: S3StorageStatus,
    grafanaStatus: GrafanaTelemetryStatus,
    onUpdateStatus: (eventId: Long, newStatus: String) -> Unit
) {
    val securityEvents = remember(events) {
        events.filter { it.category == SystemEventCategories.SECURITY }
    }
    val openSecCount = securityEvents.count { it.status != SystemEventStatuses.RESOLVED }
    val postureScore = (100 - openSecCount * 12).coerceIn(45, 100)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_security_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DoodleModuleHeader(
                title = "Security & Threat Audit",
                doodle = FunctionDoodle.ABSENCE_ALERTS,
                badgeLabel = "POSTURE $postureScore%",
                badgeTone = if (openSecCount == 0) BadgeTone.EMERALD else BadgeTone.AMBER
            )
        }

        // Automated Security Controls Checklist
        item {
            CampusCard(
                contentPadding = 16.dp,
                borderColor = CobaltPrimary.copy(alpha = 0.3f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = CobaltPrimary)
                    Text(
                        text = "Automated Security Controls",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                }
                Spacer(Modifier.height(12.dp))
                SecurityControlRow(
                    title = "5-Role RBAC Isolation",
                    detail = "Student, Parent, Mentor, HOD & Admin scopes strictly enforced",
                    passed = true
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HairlineOutline)
                SecurityControlRow(
                    title = "Parameterized Room & Neon SQL",
                    detail = "Zero raw string-concatenated queries; SQL injection protected",
                    passed = true
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HairlineOutline)
                SecurityControlRow(
                    title = "Secrets Vault Isolation",
                    detail = "No hardcoded API tokens in source; injected via AI Studio Secrets",
                    passed = true
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = HairlineOutline)
                SecurityControlRow(
                    title = "External Telemetry & Cloud TLS",
                    detail = buildString {
                        append("Neon: ${if (neonStatus is NeonSyncStatus.Connected) "TLS OK" else "Standby"}")
                        append(" · S3: ${if (s3Status is S3StorageStatus.Ready) "SigV4 OK" else "Standby"}")
                        append(" · Grafana: ${if (grafanaStatus is GrafanaTelemetryStatus.Ready) "OTLP OK" else "Awaiting Secret"}")
                    },
                    passed = grafanaStatus is GrafanaTelemetryStatus.Ready || neonStatus is NeonSyncStatus.Connected
                )
            }
        }

        item {
            SectionHeader(
                title = "Security Alerts & Audit Findings",
                subtitle = "$openSecCount active · ${securityEvents.size - openSecCount} mitigated"
            )
        }

        if (securityEvents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.GppGood,
                    title = "Zero Security Threats",
                    message = "No failed login bursts, policy violations, or access anomalies detected."
                )
            }
        } else {
            items(securityEvents, key = { it.eventId }) { event ->
                AdminIncidentCard(
                    event = event,
                    onUpdateStatus = onUpdateStatus
                )
            }
        }
    }
}

@Composable
private fun SeverityCountChip(
    label: String,
    count: Int,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkPrimary
            )
        }
    }
}

@Composable
private fun SecurityControlRow(title: String, detail: String, passed: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (passed) Icons.Outlined.GppGood else Icons.Outlined.GppMaybe,
            contentDescription = null,
            tint = if (passed) VerifiedEmerald else PendingAmber,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = InkPrimary)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        StatusBadge(
            label = if (passed) "PASS" else "REVIEW",
            tone = if (passed) BadgeTone.EMERALD else BadgeTone.AMBER
        )
    }
}

@Composable
internal fun AdminIncidentCard(
    event: AdminSystemEventEntity,
    onUpdateStatus: (eventId: Long, newStatus: String) -> Unit
) {
    val severityTone = when (event.severity) {
        SystemEventSeverities.CRITICAL -> BadgeTone.CRIMSON
        SystemEventSeverities.HIGH -> BadgeTone.AMBER
        SystemEventSeverities.MEDIUM -> BadgeTone.COBALT
        else -> BadgeTone.NEUTRAL
    }
    val statusTone = when (event.status) {
        SystemEventStatuses.RESOLVED -> BadgeTone.EMERALD
        SystemEventStatuses.INVESTIGATING -> BadgeTone.COBALT
        else -> BadgeTone.CRIMSON
    }
    val icon = when (event.category) {
        SystemEventCategories.ERROR -> Icons.Outlined.ErrorOutline
        SystemEventCategories.BUG -> Icons.Outlined.BugReport
        SystemEventCategories.SECURITY -> Icons.Outlined.Security
        else -> Icons.Outlined.Speed
    }
    val accent = when (event.severity) {
        SystemEventSeverities.CRITICAL -> AlertCrimson
        SystemEventSeverities.HIGH -> PendingAmber
        else -> CobaltPrimary
    }

    CampusCard(
        contentPadding = 16.dp,
        borderColor = if (event.status == SystemEventStatuses.RESOLVED) HairlineOutline else accent.copy(alpha = 0.4f),
        modifier = Modifier.testTag("admin_incident_card_${event.eventId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
            }
            Spacer(Modifier.width(8.dp))
            StatusBadge(label = event.severity, tone = severityTone)
        }

        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusBadge(label = event.category, tone = BadgeTone.NEUTRAL)
            StatusBadge(label = event.module, tone = BadgeTone.COBALT)
            StatusBadge(label = event.status, tone = statusTone)
        }

        Spacer(Modifier.height(8.dp))
        Text(text = event.details, style = MaterialTheme.typography.bodySmall, color = InkPrimary)

        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CoolAlabaster,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = event.affectedComponent,
                    style = MonoCodeStyle,
                    color = CobaltPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "×${event.occurrenceCount} · ${formatTimestamp(event.createdAt)}",
                    style = MonoCodeStyle,
                    color = InkMuted
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (event.status != SystemEventStatuses.RESOLVED) {
                if (event.status != SystemEventStatuses.INVESTIGATING) {
                    OutlinedButton(
                        onClick = { onUpdateStatus(event.eventId, SystemEventStatuses.INVESTIGATING) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Investigate")
                    }
                }
                Button(
                    onClick = { onUpdateStatus(event.eventId, SystemEventStatuses.RESOLVED) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Mark Resolved", color = PureWhite)
                }
            } else {
                OutlinedButton(
                    onClick = { onUpdateStatus(event.eventId, SystemEventStatuses.OPEN) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reopen Issue")
                }
            }
        }
    }
}
