package com.example.ui.certificates

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CertificateVerificationStatuses
import com.example.data.model.UploadedCertificateEntity
import com.example.data.model.UploadedCertificateWithStudent
import com.example.domain.CertificateFileStorage
import com.example.domain.StoredCertificateFile
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.EmptyStateCard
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
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import kotlinx.coroutines.launch

fun certificateStatusBadge(status: String): Pair<String, BadgeTone> = when (status) {
    CertificateVerificationStatuses.VERIFIED -> "Verified by Mentor" to BadgeTone.EMERALD
    CertificateVerificationStatuses.REJECTED -> "Rejected" to BadgeTone.CRIMSON
    else -> "Pending Mentor" to BadgeTone.AMBER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadCertificateBottomSheet(
    assignedMentorName: String,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        certificateType: String,
        issuer: String,
        eventDate: String,
        file: StoredCertificateFile
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedType by remember { mutableStateOf("Achievement") }
    var title by remember { mutableStateOf("") }
    var issuer by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("2026-12-01") }
    var storedFile by remember { mutableStateOf<StoredCertificateFile?>(null) }
    var isCopyingFile by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isCopyingFile = true
            formError = null
            scope.launch {
                CertificateFileStorage.copyUriToAppStorage(context, uri)
                    .onSuccess { copied ->
                        storedFile = copied
                    }
                    .onFailure { err ->
                        formError = err.message ?: "Failed to import certificate file."
                    }
                isCopyingFile = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Upload Certificate",
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
            Text(
                text = "Stored securely inside Campus Bridge and routed to $assignedMentorName for verification.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )

            Text("Certificate Type", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("Achievement", "Participation").forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (type == "Achievement") Icons.Outlined.EmojiEvents else Icons.Outlined.Verified,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cert_type_${type.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Certificate / Event Title") },
                placeholder = { Text("e.g. National Hackathon Winner / Cloud Bootcamp") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_cert_title_input")
            )

            OutlinedTextField(
                value = issuer,
                onValueChange = { issuer = it },
                label = { Text("Issuing Organization") },
                placeholder = { Text("e.g. IEEE, Google Developer Group, College TechFest") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_cert_issuer_input")
            )

            OutlinedTextField(
                value = eventDate,
                onValueChange = { eventDate = it },
                label = { Text("Event / Issue Date (YYYY-MM-DD)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_cert_date_input")
            )

            // Zero-permission SAF Document / Image Picker
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CoolAlabaster,
                border = BorderStroke(1.dp, if (storedFile != null) VerifiedEmerald else HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = null,
                            tint = if (storedFile != null) VerifiedEmerald else CobaltPrimary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = storedFile?.fileName ?: "No file attached yet",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkPrimary
                            )
                            Text(
                                text = storedFile?.mimeType ?: "Supports PDF, JPG, PNG stored locally in app",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }

                    val previewBitmap = remember(storedFile?.localFilePath) {
                        val f = storedFile
                        if (f != null && f.mimeType.startsWith("image/")) {
                            CertificateFileStorage.loadThumbnailBitmap(f.localFilePath, 600)
                        } else null
                    }
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Selected certificate preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            documentPicker.launch(arrayOf("image/*", "application/pdf"))
                        },
                        enabled = !isCopyingFile,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_certificate_file_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isCopyingFile) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Saving file to app…")
                        } else {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (storedFile != null) "Replace Certificate File" else "Select Certificate File (Image / PDF)")
                        }
                    }
                }
            }

            if (!formError.isNullOrBlank()) {
                Surface(color = AlertCrimsonBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = formError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertCrimson,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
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
                        val file = storedFile
                        when {
                            title.trim().length < 3 -> formError = "Enter a descriptive certificate title."
                            issuer.trim().length < 2 -> formError = "Enter the issuing organization."
                            file == null -> formError = "Please attach a certificate image or PDF file."
                            else -> {
                                formError = null
                                onSubmit(title, selectedType, issuer, eventDate, file)
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("submit_uploaded_certificate_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Store & Send to Mentor")
                }
            }
        }
    }
}

@Composable
fun StudentUploadedCertificateCard(
    cert: UploadedCertificateEntity,
    onOpenFile: (UploadedCertificateEntity) -> Unit
) {
    val (statusLabel, statusTone) = certificateStatusBadge(cert.status)
    val typeTone = if (cert.certificateType == "Achievement") BadgeTone.COBALT else BadgeTone.NEUTRAL
    val thumbBitmap = remember(cert.localFilePath, cert.mimeType) {
        if (cert.localFilePath.isNotBlank() && cert.mimeType.startsWith("image/")) {
            CertificateFileStorage.loadThumbnailBitmap(cert.localFilePath, 600)
        } else null
    }

    CampusCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusBadge(label = cert.certificateType, tone = typeTone)
            StatusBadge(label = statusLabel, tone = statusTone)
        }
        Spacer(Modifier.height(8.dp))
        Text(cert.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
        Text("${cert.issuer} · Event: ${cert.eventDate}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Stored file: ${cert.fileName} · Uploaded ${formatTimestamp(cert.uploadedAt)}",
            style = MonoCodeStyle,
            color = InkMuted
        )

        if (thumbBitmap != null) {
            Spacer(Modifier.height(10.dp))
            Image(
                bitmap = thumbBitmap.asImageBitmap(),
                contentDescription = "${cert.title} preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        }

        if (cert.mentorRemark.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = if (cert.status == CertificateVerificationStatuses.VERIFIED) VerifiedEmeraldBg else AlertCrimsonBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Mentor Remark: ${cert.mentorRemark}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (cert.status == CertificateVerificationStatuses.VERIFIED) VerifiedEmerald else AlertCrimson,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        if (cert.localFilePath.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { onOpenFile(cert) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_student_cert_${cert.uploadId}"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = if (cert.mimeType.contains("pdf")) Icons.Outlined.PictureAsPdf else Icons.Outlined.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("View Stored Certificate")
            }
        }
    }
}

@Composable
fun MentorCertificateVerificationView(
    certificates: List<UploadedCertificateWithStudent>,
    onReview: (uploadId: Long, approve: Boolean, remark: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val pending = certificates.filter { it.status == CertificateVerificationStatuses.PENDING_VERIFICATION }
    val reviewed = certificates.filter { it.status != CertificateVerificationStatuses.PENDING_VERIFICATION }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (pending.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CheckCircle,
                    title = "No Certificates Pending Verification",
                    message = "Participation and Achievement certificates uploaded by your assigned mentees will appear here for review."
                )
            }
        } else {
            item {
                SectionHeader(
                    title = "Awaiting Verification (${pending.size})",
                    subtitle = "Inspect stored student certificates and verify or reject"
                )
            }
            items(pending, key = { it.uploadId }) { cert ->
                var remark by remember(cert.uploadId) { mutableStateOf("") }
                val thumbBitmap = remember(cert.localFilePath, cert.mimeType) {
                    if (cert.localFilePath.isNotBlank() && cert.mimeType.startsWith("image/")) {
                        CertificateFileStorage.loadThumbnailBitmap(cert.localFilePath, 600)
                    } else null
                }

                CampusCard(borderColor = PendingAmber.copy(alpha = 0.5f), contentPadding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cert.studentName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text("${cert.studentRollNumber} · Sec ${cert.studentSection}", style = MonoCodeStyle, color = CobaltPrimary)
                        }
                        StatusBadge(label = cert.certificateType, tone = BadgeTone.COBALT)
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(cert.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text("Issuer: ${cert.issuer} · Date: ${cert.eventDate}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    Spacer(Modifier.height(4.dp))
                    Text("File: ${cert.fileName}", style = MonoCodeStyle, color = InkMuted)

                    if (thumbBitmap != null) {
                        Spacer(Modifier.height(10.dp))
                        Image(
                            bitmap = thumbBitmap.asImageBitmap(),
                            contentDescription = "${cert.title} attachment preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }

                    if (cert.localFilePath.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                CertificateFileStorage.openStoredFile(context, cert.localFilePath, cert.mimeType)
                                    .onFailure { onNotify(it.message ?: "Unable to open stored file.") }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("mentor_open_cert_file_${cert.uploadId}"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Stored Certificate File")
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = CobaltContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Pre-seeded record (${cert.fileName}) · Ready to verify",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = remark,
                        onValueChange = { remark = it },
                        label = { Text("Mentor Verification Remark (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onReview(cert.uploadId, false, remark) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mentor_reject_cert_${cert.uploadId}"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Reject", color = AlertCrimson)
                        }
                        Button(
                            onClick = { onReview(cert.uploadId, true, remark) },
                            colors = ButtonDefaults.buttonColors(containerColor = VerifiedEmerald),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mentor_verify_cert_${cert.uploadId}"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Verify")
                        }
                    }
                }
            }
        }

        if (reviewed.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Reviewed Certificates (${reviewed.size})",
                    subtitle = "Verification history for assigned mentees"
                )
            }
            items(reviewed, key = { it.uploadId }) { cert ->
                val (label, tone) = certificateStatusBadge(cert.status)
                CampusCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${cert.studentName} · ${cert.certificateType}", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                            Text(cert.title, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                            Text("${cert.issuer} · ${cert.eventDate}", style = MonoCodeStyle, color = InkMuted)
                        }
                        StatusBadge(label = label, tone = tone)
                    }
                    if (cert.mentorRemark.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Remark: ${cert.mentorRemark}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                }
            }
        }
    }
}
