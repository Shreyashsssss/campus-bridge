package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.NeonAuthApiStatus
import com.example.data.remote.NeonSyncStatus
import com.example.data.remote.S3StorageStatus
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.VerifiedEmerald

@Composable
fun CloudInfrastructureCard(
    neonAuthStatus: NeonAuthApiStatus,
    neonStatus: NeonSyncStatus,
    s3Status: S3StorageStatus,
    onVerifyNeonAuth: () -> Unit,
    onSyncNeonNow: () -> Unit,
    onTestS3Upload: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_infrastructure_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = "Cloud database and storage",
                        tint = CobaltPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Cloud Database & Storage",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary
                    )
                }
                StatusBadge(label = "NEON + S3", tone = BadgeTone.COBALT)
            }

            // Neon Auth & Data API (PostgREST + RLS) row
            NeonAuthApiStatusRow(
                status = neonAuthStatus,
                onVerify = onVerifyNeonAuth
            )

            HorizontalDivider(color = HairlineOutline)

            // Neon PostgreSQL SQL sync row
            NeonStatusRow(
                status = neonStatus,
                onSyncNow = onSyncNeonNow
            )

            HorizontalDivider(color = HairlineOutline)

            // S3 Object Storage row
            S3StatusRow(
                status = s3Status,
                onTestUpload = onTestS3Upload
            )
        }
    }
}

@Composable
private fun NeonAuthApiStatusRow(
    status: NeonAuthApiStatus,
    onVerify: () -> Unit
) {
    val (badgeLabel, badgeTone, subtitle, iconTint) = when (status) {
        NeonAuthApiStatus.NotConfigured -> Tuple4(
            "NOT SET",
            BadgeTone.AMBER,
            "Neon Auth & Data API URLs not configured.",
            PendingAmber
        )
        is NeonAuthApiStatus.Checking -> Tuple4(
            "CHECKING",
            BadgeTone.COBALT,
            status.message,
            CobaltPrimary
        )
        is NeonAuthApiStatus.Ready -> Tuple4(
            if (status.authenticatedEmail != null) "RLS SIGNED IN" else "ENDPOINTS READY",
            BadgeTone.EMERALD,
            buildString {
                append(status.dataApiHost)
                status.authenticatedEmail?.let { append(" · Token active for $it") }
                status.lastCheckedAtMs?.let { append(" · Verified ${formatTimestamp(it)}") }
            },
            VerifiedEmerald
        )
        is NeonAuthApiStatus.Error -> Tuple4(
            "UNREACHABLE",
            BadgeTone.CRIMSON,
            status.message,
            AlertCrimson
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                if (status is NeonAuthApiStatus.Checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = CobaltPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = "Neon Auth and Data API status",
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "Neon Auth & Data API",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
            }
            StatusBadge(label = badgeLabel, tone = badgeTone)
        }

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (status !is NeonAuthApiStatus.NotConfigured) {
            OutlinedButton(
                onClick = onVerify,
                enabled = status !is NeonAuthApiStatus.Checking,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.testTag("neon_auth_verify_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = "Verify Neon Auth and Data API",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Verify Data API", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun NeonStatusRow(
    status: NeonSyncStatus,
    onSyncNow: () -> Unit
) {
    val (badgeLabel, badgeTone, subtitle, icon, iconTint) = when (status) {
        NeonSyncStatus.NotConfigured -> Tuple5(
            "LOCAL MODE",
            BadgeTone.AMBER,
            "Add NEON_DATABASE_URL in AI Studio Secrets to enable live PostgreSQL sync.",
            Icons.Outlined.CloudOff,
            PendingAmber
        )
        is NeonSyncStatus.Syncing -> Tuple5(
            "SYNCING",
            BadgeTone.COBALT,
            status.message,
            Icons.Outlined.CloudSync,
            CobaltPrimary
        )
        is NeonSyncStatus.Connected -> Tuple5(
            "CONNECTED",
            BadgeTone.EMERALD,
            "DB ${status.databaseName} · ${status.syncedRecordCount} records synced · ${formatTimestamp(status.lastSyncedAtMs)}",
            Icons.Outlined.CloudDone,
            VerifiedEmerald
        )
        is NeonSyncStatus.Error -> Tuple5(
            "SYNC ERROR",
            BadgeTone.CRIMSON,
            status.message,
            Icons.Outlined.CloudOff,
            AlertCrimson
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                if (status is NeonSyncStatus.Syncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = CobaltPrimary
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = "Neon PostgreSQL status",
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "Neon PostgreSQL",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
            }
            StatusBadge(label = badgeLabel, tone = badgeTone)
        }

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (status !is NeonSyncStatus.NotConfigured) {
            OutlinedButton(
                onClick = onSyncNow,
                enabled = status !is NeonSyncStatus.Syncing,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.testTag("neon_sync_now_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudSync,
                    contentDescription = "Sync with Neon PostgreSQL",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Sync Neon Now", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun S3StatusRow(
    status: S3StorageStatus,
    onTestUpload: () -> Unit
) {
    val (badgeLabel, badgeTone, subtitle, iconTint) = when (status) {
        S3StorageStatus.NotConfigured -> Tuple4(
            "LOCAL FILES",
            BadgeTone.AMBER,
            "Add S3_ENDPOINT, S3_ACCESS_KEY_ID & S3_SECRET_ACCESS_KEY in AI Studio Secrets for cloud object uploads.",
            PendingAmber
        )
        is S3StorageStatus.Uploading -> Tuple4(
            "UPLOADING",
            BadgeTone.COBALT,
            status.label,
            CobaltPrimary
        )
        is S3StorageStatus.Ready -> Tuple4(
            "BUCKET READY",
            BadgeTone.EMERALD,
            buildString {
                append("Bucket \"${status.bucket}\" (path-style)")
                if (status.uploadedCount > 0) {
                    append(" · ${status.uploadedCount} uploaded")
                }
                status.lastObjectKey?.let { append(" · Latest: $it") }
            },
            VerifiedEmerald
        )
        is S3StorageStatus.Error -> Tuple4(
            "UPLOAD ERROR",
            BadgeTone.CRIMSON,
            status.message,
            AlertCrimson
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                if (status is S3StorageStatus.Uploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = CobaltPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CloudUpload,
                        contentDescription = "S3 Object Storage status",
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "S3 Object Storage",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
            }
            StatusBadge(label = badgeLabel, tone = badgeTone)
        }

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (status is S3StorageStatus.Ready && !status.lastPresignedUrl.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SubtleSurface,
                border = BorderStroke(1.dp, CobaltContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "1-hr Presigned GetObject URL generated for ${status.lastObjectKey ?: "latest file"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CobaltPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        if (status !is S3StorageStatus.NotConfigured) {
            OutlinedButton(
                onClick = onTestUpload,
                enabled = status !is S3StorageStatus.Uploading,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.testTag("s3_test_upload_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudUpload,
                    contentDescription = "Test S3 PutObject and Presigned URL",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Verify S3 Upload", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
