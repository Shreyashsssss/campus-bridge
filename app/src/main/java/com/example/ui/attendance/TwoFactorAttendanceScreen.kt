package com.example.ui.attendance

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.ActiveSessionWithCourse
import com.example.data.model.AttendanceRecordWithCourse
import com.example.data.model.AttendanceSessionEntity
import com.example.data.model.CourseEntity
import com.example.data.model.LeaveRequestWithNames
import com.example.data.model.SubjectAttendanceSummary
import com.example.domain.CameraQrAnalyzer
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.CobaltBorder
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import com.example.viewmodel.GpsGeofenceState
import com.example.viewmodel.QrVerificationState
import com.example.viewmodel.TwoFactorUiState
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

@Composable
fun StudentAttendanceTwoFactorScreen(
    selectedSubTab: Int,
    onSubTabSelected: (Int) -> Unit,
    activeSessions: List<ActiveSessionWithCourse>,
    allSessions: List<AttendanceSessionEntity>,
    courses: List<CourseEntity>,
    studentLeaves: List<LeaveRequestWithNames>,
    subjectSummaries: List<SubjectAttendanceSummary>,
    attendanceHistory: List<AttendanceRecordWithCourse>,
    twoFactorState: TwoFactorUiState,
    onSelectSession: (String) -> Unit,
    onVerifyGps: (ActiveSessionWithCourse) -> Unit,
    onStartQrScan: () -> Unit,
    onQrDecoded: (String) -> Unit,
    onResetVerification: () -> Unit
) {
    val context = LocalContext.current
    var locationPermissionDenied by remember { mutableStateOf(false) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    val selectedSession = remember(activeSessions, twoFactorState.selectedSessionId) {
        activeSessions.firstOrNull { it.sessionId == twoFactorState.selectedSessionId }
            ?: activeSessions.firstOrNull()
    }

    LaunchedEffect(selectedSession?.sessionId) {
        if (selectedSession != null && twoFactorState.selectedSessionId == null) {
            onSelectSession(selectedSession.sessionId)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationPermissionDenied = !granted
        if (granted && selectedSession != null) {
            onVerifyGps(selectedSession)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraPermissionDenied = !granted
        if (granted) {
            onStartQrScan()
        }
    }

    fun requestLocationAndVerify(session: ActiveSessionWithCourse) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            locationPermissionDenied = false
            onVerifyGps(session)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    fun requestCameraAndScan() {
        val hasCamera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCamera) {
            cameraPermissionDenied = false
            onStartQrScan()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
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
                StatusBadge(label = "2FA LIVE SECURITY", tone = BadgeTone.COBALT)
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
                    modifier = Modifier.testTag("attendance_tab_two_factor")
                ) {
                    Text("2FA Check-In")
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
            item {
                Text(
                    text = "Verify your live device GPS inside the campus geofence first, then scan the faculty's rotating 30-second QR code.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            }

        // Active live sessions selector
        item {
            if (activeSessions.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.VerifiedUser,
                    title = "No Live Attendance Sessions",
                    message = "When a Mentor opens a live classroom session, it will appear here for two-factor verification."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Active Classroom Session",
                        subtitle = "${activeSessions.size} live session(s) accepting check-ins"
                    )
                    activeSessions.forEach { session ->
                        val isSelected = session.sessionId == selectedSession?.sessionId
                        CampusCard(
                            onClick = { onSelectSession(session.sessionId) },
                            borderColor = if (isSelected) CobaltPrimary else HairlineOutline,
                            containerColor = if (isSelected) CobaltContainer.copy(alpha = 0.45f) else PureWhite,
                            modifier = Modifier.testTag("active_session_card_${session.sessionId}")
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
                                        text = "${session.classroom} · ${session.campusName} · ${session.mentorName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                }
                                StatusBadge(label = "LIVE", tone = BadgeTone.EMERALD)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Geofence Anchor: %.5f, %.5f  ·  Radius: %dm",
                                    session.latitude,
                                    session.longitude,
                                    session.radiusMeters.roundToInt()
                                ),
                                style = MonoCodeStyle,
                                color = InkMuted
                            )
                        }
                    }
                }
            }
        }

        // Factor 1: Live Campus GPS Geofence Verification
        if (selectedSession != null) {
            item {
                FactorOneGeofenceCard(
                    session = selectedSession,
                    gpsState = twoFactorState.gpsState,
                    permissionDenied = locationPermissionDenied,
                    onVerifyClick = { requestLocationAndVerify(selectedSession) }
                )
            }

            // Factor 2: Live CameraX Dynamic QR Scanner & Backend Session Validation
            item {
                FactorTwoQrScannerCard(
                    gpsState = twoFactorState.gpsState,
                    qrState = twoFactorState.qrState,
                    cameraPermissionDenied = cameraPermissionDenied,
                    onOpenScanner = { requestCameraAndScan() },
                    onQrDecoded = onQrDecoded,
                    onReset = onResetVerification
                )
            }
        }

        // Subject-wise attendance overview
        item {
            SectionHeader(
                title = "Subject Attendance Standing",
                subtitle = "Minimum 75% required per department policy"
            )
        }
        items(subjectSummaries, key = { it.courseId }) { summary ->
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
                            text = "${summary.attendedClasses} of ${summary.totalSessions} verified sessions",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    val tone = when {
                        summary.percentage >= 80.0 -> BadgeTone.EMERALD
                        summary.percentage >= 75.0 -> BadgeTone.COBALT
                        else -> BadgeTone.CRIMSON
                    }
                    StatusBadge(
                        label = "${summary.percentage.roundToInt()}%",
                        tone = tone
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (summary.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (summary.percentage >= 75.0) CobaltPrimary else AlertCrimson,
                    trackColor = HairlineOutline
                )
            }
        }

        // Recent verified attendance logs
        item {
            SectionHeader(
                title = "Verification Audit Log",
                subtitle = "Recorded method, GPS distance, and session timestamp"
            )
        }
        items(attendanceHistory.take(8), key = { it.recordId }) { record ->
            CampusCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${record.courseCode} · ${record.classroom}",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = formatTimestamp(record.verifiedAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    StatusBadge(label = record.status, tone = BadgeTone.EMERALD)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "%s · %s · %.1fm from anchor",
                        record.sessionId,
                        record.verificationMethod,
                        record.distanceMeters
                    ),
                    style = MonoCodeStyle,
                    color = InkMuted
                )
            }
        }

            item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun FactorOneGeofenceCard(
    session: ActiveSessionWithCourse,
    gpsState: GpsGeofenceState,
    permissionDenied: Boolean,
    onVerifyClick: () -> Unit
) {
    val isPassed = gpsState is GpsGeofenceState.InsideGeofence
    val borderColor = when (gpsState) {
        is GpsGeofenceState.InsideGeofence -> VerifiedEmerald
        is GpsGeofenceState.OutsideGeofence, is GpsGeofenceState.Error -> AlertCrimson
        else -> HairlineOutline
    }

    CampusCard(borderColor = borderColor) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isPassed) VerifiedEmeraldBg else CobaltContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPassed) Icons.Filled.CheckCircle else Icons.Filled.GpsFixed,
                        contentDescription = "Factor 1 GPS Geofence",
                        tint = if (isPassed) VerifiedEmerald else CobaltPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Factor 1 · Campus GPS Geofence",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "Permitted zone: ${session.classroom} (${session.radiusMeters.roundToInt()}m radius)",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
            StatusBadge(
                label = when (gpsState) {
                    is GpsGeofenceState.InsideGeofence -> "VERIFIED"
                    is GpsGeofenceState.OutsideGeofence -> "OUTSIDE"
                    is GpsGeofenceState.Locating -> "LOCATING"
                    is GpsGeofenceState.Error -> "FAILED"
                    GpsGeofenceState.Idle -> "STEP 1"
                },
                tone = when (gpsState) {
                    is GpsGeofenceState.InsideGeofence -> BadgeTone.EMERALD
                    is GpsGeofenceState.OutsideGeofence, is GpsGeofenceState.Error -> BadgeTone.CRIMSON
                    is GpsGeofenceState.Locating -> BadgeTone.AMBER
                    GpsGeofenceState.Idle -> BadgeTone.COBALT
                }
            )
        }

        Spacer(Modifier.height(12.dp))

        when (gpsState) {
            GpsGeofenceState.Idle -> {
                Text(
                    text = "Tap below to verify your real-time GPS coordinates against the active classroom geofence before unlocking the QR scanner.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            GpsGeofenceState.Locating -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = CobaltPrimary)
                    Text(
                        text = "Acquiring live high-accuracy GPS coordinates…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkPrimary
                    )
                }
            }
            is GpsGeofenceState.InsideGeofence -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VerifiedEmeraldBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Inside permitted campus geofence · ${gpsState.distanceMeters.roundToInt()}m from ${session.classroom}",
                            style = MaterialTheme.typography.labelLarge,
                            color = VerifiedEmerald
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Device GPS: %.5f, %.5f (±%.0fm accuracy)",
                                gpsState.latitude,
                                gpsState.longitude,
                                gpsState.accuracyMeters
                            ),
                            style = MonoCodeStyle,
                            color = InkPrimary
                        )
                    }
                }
            }
            is GpsGeofenceState.OutsideGeofence -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlertCrimsonBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Outside campus geofence (${gpsState.distanceMeters.roundToInt()}m away; max ${gpsState.radiusMeters.roundToInt()}m)",
                            style = MaterialTheme.typography.labelLarge,
                            color = AlertCrimson
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Your GPS: %.5f, %.5f  |  Anchor: %.5f, %.5f",
                                gpsState.latitude,
                                gpsState.longitude,
                                session.latitude,
                                session.longitude
                            ),
                            style = MonoCodeStyle,
                            color = InkPrimary
                        )
                        Text(
                            text = "Move inside the classroom/campus boundary or ask your Mentor to start a live session anchored at your classroom GPS.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                }
            }
            is GpsGeofenceState.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlertCrimsonBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = AlertCrimson)
                        Text(gpsState.message, style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                    }
                }
            }
        }

        if (permissionDenied) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Location permission is required for Factor 1 live GPS verification. Grant foreground location access and retry.",
                style = MaterialTheme.typography.bodySmall,
                color = AlertCrimson
            )
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onVerifyClick,
            enabled = gpsState !is GpsGeofenceState.Locating,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("verify_gps_geofence_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isPassed) VerifiedEmerald else CobaltPrimary
            )
        ) {
            Icon(
                imageVector = if (isPassed) Icons.Outlined.Refresh else Icons.Outlined.LocationOn,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = when {
                    gpsState is GpsGeofenceState.Locating -> "Checking GPS…"
                    isPassed -> "Re-verify Live GPS"
                    else -> "Check Live GPS Location"
                }
            )
        }
    }
}

@Composable
private fun FactorTwoQrScannerCard(
    gpsState: GpsGeofenceState,
    qrState: QrVerificationState,
    cameraPermissionDenied: Boolean,
    onOpenScanner: () -> Unit,
    onQrDecoded: (String) -> Unit,
    onReset: () -> Unit
) {
    val unlocked = gpsState is GpsGeofenceState.InsideGeofence
    val borderColor = when (qrState) {
        is QrVerificationState.Verified -> VerifiedEmerald
        is QrVerificationState.Rejected -> AlertCrimson
        is QrVerificationState.Scanning -> CobaltPrimary
        else -> HairlineOutline
    }

    CampusCard(borderColor = borderColor) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                qrState is QrVerificationState.Verified -> VerifiedEmeraldBg
                                unlocked -> CobaltContainer
                                else -> HairlineOutline.copy(alpha = 0.6f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            qrState is QrVerificationState.Verified -> Icons.Filled.CheckCircle
                            unlocked -> Icons.Filled.QrCodeScanner
                            else -> Icons.Filled.Lock
                        },
                        contentDescription = "Factor 2 Dynamic QR",
                        tint = when {
                            qrState is QrVerificationState.Verified -> VerifiedEmerald
                            unlocked -> CobaltPrimary
                            else -> InkMuted
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Factor 2 · Dynamic QR & Validation",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "Validates 30s signed token, timetable & duplicates",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
            StatusBadge(
                label = when (qrState) {
                    QrVerificationState.Locked -> "LOCKED"
                    QrVerificationState.ReadyToScan -> "UNLOCKED"
                    QrVerificationState.Scanning -> "SCANNING"
                    QrVerificationState.Validating -> "CHECKING"
                    is QrVerificationState.Verified -> "RECORDED"
                    is QrVerificationState.Rejected -> "REJECTED"
                },
                tone = when (qrState) {
                    QrVerificationState.Locked -> BadgeTone.NEUTRAL
                    QrVerificationState.ReadyToScan, QrVerificationState.Scanning -> BadgeTone.COBALT
                    QrVerificationState.Validating -> BadgeTone.AMBER
                    is QrVerificationState.Verified -> BadgeTone.EMERALD
                    is QrVerificationState.Rejected -> BadgeTone.CRIMSON
                }
            )
        }

        Spacer(Modifier.height(12.dp))

        when (qrState) {
            QrVerificationState.Locked -> {
                Text(
                    text = "Complete Factor 1 (Campus GPS Geofence verification) above to unlock the live camera QR scanner.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            QrVerificationState.ReadyToScan -> {
                Text(
                    text = "GPS geofence cleared. Open the camera to scan the time-sensitive QR code displayed on your faculty Mentor's screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onOpenScanner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_qr_scanner_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Launch Live QR Scanner")
                }
            }
            QrVerificationState.Scanning -> {
                Text(
                    text = "Align the faculty's dynamic QR code inside the cobalt brackets. Scanning automatically…",
                    style = MaterialTheme.typography.bodySmall,
                    color = CobaltPrimary
                )
                Spacer(Modifier.height(10.dp))
                LiveCameraQrViewfinder(
                    onQrDetected = onQrDecoded,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancel Scan")
                }
            }
            QrVerificationState.Validating -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = CobaltPrimary)
                    Text(
                        text = "Validating session, 30s cryptographic token, timetable & duplicate guard…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkPrimary
                    )
                }
            }
            is QrVerificationState.Verified -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VerifiedEmeraldBg,
                    border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Attendance Recorded Successfully",
                            style = MaterialTheme.typography.titleMedium,
                            color = VerifiedEmerald
                        )
                        Text(
                            text = "${qrState.outcome.courseCode} · ${qrState.outcome.courseTitle} (${qrState.outcome.classroom})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "Session: %s · Distance: %.1fm · %s",
                                qrState.outcome.sessionId,
                                qrState.outcome.distanceMeters,
                                formatTimestamp(qrState.outcome.verifiedAt)
                            ),
                            style = MonoCodeStyle,
                            color = InkMuted
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Done")
                }
            }
            is QrVerificationState.Rejected -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlertCrimsonBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Blocked at ${qrState.stage}",
                            style = MaterialTheme.typography.labelLarge,
                            color = AlertCrimson
                        )
                        Text(
                            text = qrState.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onOpenScanner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retry_qr_scan_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan Fresh Dynamic QR")
                }
            }
        }

        if (cameraPermissionDenied) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Camera permission is required to scan the dynamic faculty QR code.",
                style = MaterialTheme.typography.bodySmall,
                color = AlertCrimson
            )
        }
    }
}

@Composable
private fun LiveCameraQrViewfinder(
    onQrDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor, CameraQrAnalyzer(onQrDetected))
                    }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            }
        }
        cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching { cameraProviderFuture.get().unbindAll() }
            cameraExecutor.shutdown()
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )
        // Minimalist Cobalt Viewfinder Targeting Brackets
        Canvas(modifier = Modifier.fillMaxSize()) {
            val boxSize = size.minDimension * 0.62f
            val left = (size.width - boxSize) / 2f
            val top = (size.height - boxSize) / 2f
            val right = left + boxSize
            val bottom = top + boxSize
            val corner = 28.dp.toPx()
            val stroke = 4.dp.toPx()

            // Top-Left
            drawLine(CobaltPrimary, Offset(left, top), Offset(left + corner, top), stroke, StrokeCap.Round)
            drawLine(CobaltPrimary, Offset(left, top), Offset(left, top + corner), stroke, StrokeCap.Round)
            // Top-Right
            drawLine(CobaltPrimary, Offset(right, top), Offset(right - corner, top), stroke, StrokeCap.Round)
            drawLine(CobaltPrimary, Offset(right, top), Offset(right, top + corner), stroke, StrokeCap.Round)
            // Bottom-Left
            drawLine(CobaltPrimary, Offset(left, bottom), Offset(left + corner, bottom), stroke, StrokeCap.Round)
            drawLine(CobaltPrimary, Offset(left, bottom), Offset(left, bottom - corner), stroke, StrokeCap.Round)
            // Bottom-Right
            drawLine(CobaltPrimary, Offset(right, bottom), Offset(right - corner, bottom), stroke, StrokeCap.Round)
            drawLine(CobaltPrimary, Offset(right, bottom), Offset(right, bottom - corner), stroke, StrokeCap.Round)
        }
        Surface(
            color = InkPrimary.copy(alpha = 0.78f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        ) {
            Text(
                text = "Point camera at Mentor's rotating QR",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}
