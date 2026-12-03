package com.example.ui.academics

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AssignmentEntity
import com.example.data.model.AssignmentSubmissionEntity
import com.example.data.model.CourseEntity
import com.example.data.model.StudyMaterialCategories
import com.example.data.model.StudyMaterialEntity
import com.example.domain.CertificateFileStorage
import com.example.domain.StoredCertificateFile
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltDark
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
import kotlinx.coroutines.launch

/**
 * Student-facing Study Material & Faculty Updates list.
 * Displays all notes, lecture slides, assignments, and academic updates uploaded by teachers.
 */
@Composable
fun StudentStudyMaterialView(
    materials: List<StudyMaterialEntity>,
    courses: List<CourseEntity>,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedCourseCode by remember { mutableStateOf("ALL_FILTER") }

    val filtered = remember(materials, searchQuery, selectedCategory, selectedCourseCode) {
        materials.filter { item ->
            val matchCat = selectedCategory == "All" || item.category == selectedCategory
            val matchCourse = selectedCourseCode == "ALL_FILTER" || item.courseCode == selectedCourseCode
            val matchSearch = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.description.contains(searchQuery, ignoreCase = true) ||
                item.courseCode.contains(searchQuery, ignoreCase = true) ||
                item.uploadedByName.contains(searchQuery, ignoreCase = true)
            matchCat && matchCourse && matchSearch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search notes, subject, or faculty updates") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_study_material_search")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == "All",
                        onClick = { selectedCategory = "All" },
                        label = { Text("All (${materials.size})") }
                    )
                }
                items(StudyMaterialCategories.ALL) { cat ->
                    val count = materials.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text("$cat ($count)") }
                    )
                }
            }
        }

        if (courses.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCourseCode == "ALL_FILTER",
                            onClick = { selectedCourseCode = "ALL_FILTER" },
                            label = { Text("All Subjects") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCourseCode == "ALL",
                            onClick = { selectedCourseCode = "ALL" },
                            label = { Text("General Updates") }
                        )
                    }
                    items(courses, key = { it.courseId }) { course ->
                        FilterChip(
                            selected = selectedCourseCode == course.code,
                            onClick = { selectedCourseCode = course.code },
                            label = { Text(course.code) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = "No Study Material Found",
                    message = "Notes and academic updates uploaded by your faculty will appear here automatically."
                )
            }
        } else {
            items(filtered, key = { it.materialId }) { material ->
                StudyMaterialCard(
                    material = material,
                    onOpenAttachment = { target ->
                        if (target.localFilePath.isNotBlank()) {
                            CertificateFileStorage.openStoredFile(context, target.localFilePath, target.mimeType)
                                .onFailure { onNotify(it.message ?: "Unable to open file.") }
                        } else {
                            onNotify("Preview file \"${target.fileName}\" is a seeded reference note.")
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun StudyMaterialCard(
    material: StudyMaterialEntity,
    onOpenAttachment: (StudyMaterialEntity) -> Unit,
    trailingActions: (@Composable () -> Unit)? = null
) {
    val categoryTone = when (material.category) {
        StudyMaterialCategories.UPDATE -> BadgeTone.AMBER
        StudyMaterialCategories.ASSIGNMENT -> BadgeTone.EMERALD
        StudyMaterialCategories.SYLLABUS -> BadgeTone.NEUTRAL
        else -> BadgeTone.COBALT
    }
    val previewBitmap = remember(material.localFilePath, material.mimeType) {
        if (material.localFilePath.isNotBlank() && material.mimeType.startsWith("image/")) {
            CertificateFileStorage.loadThumbnailBitmap(material.localFilePath)
        } else {
            null
        }
    }

    CampusCard(
        contentPadding = 16.dp,
        borderColor = if (material.category == StudyMaterialCategories.UPDATE) {
            PendingAmber.copy(alpha = 0.45f)
        } else {
            HairlineOutline
        },
        modifier = Modifier.testTag("study_material_card_${material.materialId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(label = material.category.uppercase(), tone = categoryTone)
                if (material.isUpdated) {
                    StatusBadge(label = "UPDATED", tone = BadgeTone.EMERALD)
                }
            }
            Text(
                text = material.courseCode,
                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                color = CobaltPrimary
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = material.title,
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary
        )
        Text(
            text = "${material.courseTitle} · By ${material.uploadedByName} (${material.uploadedByRole})",
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted
        )

        if (material.description.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = material.description,
                style = MaterialTheme.typography.bodySmall,
                color = InkPrimary
            )
        }

        if (previewBitmap != null) {
            Spacer(Modifier.height(10.dp))
            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "Attached note preview for ${material.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        }

        if (material.fileName.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CoolAlabaster,
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            tint = CobaltPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = material.fileName,
                            style = MonoCodeStyle,
                            color = InkPrimary
                        )
                    }
                    if (material.localFilePath.isNotBlank()) {
                        TextButton(
                            onClick = { onOpenAttachment(material) },
                            modifier = Modifier.testTag("open_material_file_${material.materialId}")
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = (if (material.isUpdated) "Updated " else "Posted ") + formatTimestamp(material.updatedAt),
                style = MonoCodeStyle,
                color = InkMuted
            )
            trailingActions?.invoke()
        }
    }
}

/**
 * Student-facing Subject Assignments screen.
 * Shows subject-specific assignments created by faculty mentors with live Submit & Grading status.
 */
@Composable
fun StudentAssignmentsView(
    studentSemester: Int,
    assignments: List<AssignmentEntity>,
    submissions: List<AssignmentSubmissionEntity>,
    courses: List<CourseEntity>,
    onSubmitAssignment: (
        assignmentId: Long,
        submissionNote: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedCourseCode by remember { mutableStateOf("ALL") }
    var submittingTarget by remember { mutableStateOf<AssignmentEntity?>(null) }

    val subjectAssignments = remember(assignments, studentSemester) {
        assignments.filter { it.semester == studentSemester }
    }
    val submissionByAssignmentId = remember(submissions) {
        submissions.associateBy { it.assignmentId }
    }
    val submittedCount = subjectAssignments.count { submissionByAssignmentId.containsKey(it.assignmentId) }
    val pendingCount = (subjectAssignments.size - submittedCount).coerceAtLeast(0)

    val filtered = remember(subjectAssignments, selectedCourseCode) {
        if (selectedCourseCode == "ALL") subjectAssignments
        else subjectAssignments.filter { it.courseCode == selectedCourseCode }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PendingAmberBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Pending", style = MaterialTheme.typography.labelMedium, color = PendingAmber)
                        Text(
                            text = pendingCount.toString(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = PendingAmber
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VerifiedEmeraldBg,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Submitted", style = MaterialTheme.typography.labelMedium, color = VerifiedEmerald)
                        Text(
                            text = submittedCount.toString(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = VerifiedEmerald
                        )
                    }
                }
            }
        }

        if (courses.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCourseCode == "ALL",
                            onClick = { selectedCourseCode = "ALL" },
                            label = { Text("All Subjects (${subjectAssignments.size})") }
                        )
                    }
                    items(courses, key = { it.courseId }) { course ->
                        val count = subjectAssignments.count { it.courseCode == course.code }
                        FilterChip(
                            selected = selectedCourseCode == course.code,
                            onClick = { selectedCourseCode = course.code },
                            label = { Text("${course.code} ($count)") }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Assignment,
                    title = "No Subject Assignments",
                    message = "Assignments created by your faculty for your enrolled subjects will appear here."
                )
            }
        } else {
            items(filtered, key = { it.assignmentId }) { assignment ->
                val submission = submissionByAssignmentId[assignment.assignmentId]
                val isSubmitted = submission != null
                val isGraded = submission?.status == "GRADED"

                CampusCard(
                    contentPadding = 16.dp,
                    borderColor = when {
                        isGraded -> VerifiedEmerald.copy(alpha = 0.45f)
                        isSubmitted -> CobaltPrimary.copy(alpha = 0.45f)
                        else -> PendingAmber.copy(alpha = 0.45f)
                    },
                    modifier = Modifier.testTag("student_assignment_card_${assignment.assignmentId}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            label = "${assignment.courseCode} · ${assignment.maxMarks} Marks",
                            tone = BadgeTone.COBALT
                        )
                        StatusBadge(
                            label = when {
                                isGraded && submission?.awardedMarks != null -> "GRADED ${submission.awardedMarks}/${assignment.maxMarks}"
                                isGraded -> "GRADED"
                                isSubmitted -> "SUBMITTED"
                                else -> "PENDING"
                            },
                            tone = when {
                                isGraded -> BadgeTone.EMERALD
                                isSubmitted -> BadgeTone.COBALT
                                else -> BadgeTone.AMBER
                            }
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(assignment.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text(
                        text = "${assignment.courseTitle} · Due ${assignment.dueDate} · By ${assignment.createdByName}",
                        style = MonoCodeStyle,
                        color = InkMuted
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(assignment.instructions, style = MaterialTheme.typography.bodySmall, color = InkPrimary)

                    if (assignment.localFilePath.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                CertificateFileStorage.openStoredFile(context, assignment.localFilePath, assignment.mimeType)
                                    .onFailure { onNotify(it.message ?: "Unable to open assignment prompt.") }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Attachment (${assignment.fileName})")
                        }
                    }

                    if (submission != null) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = if (isGraded) VerifiedEmeraldBg else CobaltContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isGraded) VerifiedEmerald else CobaltPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Submitted ${formatTimestamp(submission.submittedAt)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isGraded) VerifiedEmerald else CobaltDark
                                    )
                                }
                                if (submission.submissionNote.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = submission.submissionNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkPrimary
                                    )
                                }
                                if (submission.fileName.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "File: ${submission.fileName}",
                                        style = MonoCodeStyle,
                                        color = InkMuted
                                    )
                                }
                                if (submission.mentorFeedback.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Faculty Feedback: ${submission.mentorFeedback}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = VerifiedEmerald
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { submittingTarget = assignment },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_assignment_btn_${assignment.assignmentId}"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Submit Assignment")
                        }
                    }
                }
            }
        }
    }

    submittingTarget?.let { target ->
        SubmitAssignmentBottomSheet(
            assignment = target,
            onDismiss = { submittingTarget = null },
            onSubmit = { note, file ->
                onSubmitAssignment(
                    target.assignmentId,
                    note,
                    file?.localFilePath.orEmpty(),
                    file?.fileName.orEmpty(),
                    file?.mimeType.orEmpty()
                )
                submittingTarget = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubmitAssignmentBottomSheet(
    assignment: AssignmentEntity,
    onDismiss: () -> Unit,
    onSubmit: (submissionNote: String, file: StoredCertificateFile?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var note by remember { mutableStateOf("") }
    var storedFile by remember { mutableStateOf<StoredCertificateFile?>(null) }
    var isCopying by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isCopying = true
            errorMsg = null
            scope.launch {
                CertificateFileStorage.copyAssignmentFileUriToAppStorage(context, uri)
                    .onSuccess { storedFile = it }
                    .onFailure { errorMsg = it.message ?: "Unable to copy file." }
                isCopying = false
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatusBadge(label = "${assignment.courseCode} · DUE ${assignment.dueDate}", tone = BadgeTone.COBALT)
            Text("Submit Assignment", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
            Text(assignment.title, style = MaterialTheme.typography.bodyMedium, color = InkMuted)

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Submission Notes / Answer Summary") },
                placeholder = { Text("Add brief notes or link/explanation for your faculty mentor") },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assignment_submission_note_input")
            )

            OutlinedButton(
                onClick = { filePicker.launch(arrayOf("application/pdf", "image/*", "*/*")) },
                enabled = !isCopying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("assignment_submission_pick_file_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        isCopying -> "Saving file…"
                        storedFile != null -> "Replace File (${storedFile!!.fileName})"
                        else -> "Attach PDF / Image / Document (Optional)"
                    }
                )
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                        if (note.trim().length < 3 && storedFile == null) {
                            errorMsg = "Enter submission notes or attach your assignment file."
                        } else {
                            onSubmit(note, storedFile)
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("assignment_confirm_submit_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Submit Now")
                }
            }
        }
    }
}

/**
 * Shared Bottom Sheet used by Teachers (Mentors & HOD) to upload new Study Material / Notes / Updates
 * or edit and post an update to an existing Study Material item.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudyMaterialEditorSheet(
    courses: List<CourseEntity>,
    existingMaterial: StudyMaterialEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCategory by remember(existingMaterial) {
        mutableStateOf(existingMaterial?.category ?: StudyMaterialCategories.LECTURE_NOTES)
    }
    var selectedCourseCode by remember(existingMaterial) {
        mutableStateOf(existingMaterial?.courseCode ?: courses.firstOrNull()?.code ?: "ALL")
    }
    var selectedCourseTitle by remember(existingMaterial) {
        mutableStateOf(
            existingMaterial?.courseTitle
                ?: courses.firstOrNull()?.title
                ?: "Department Academic Notice"
        )
    }
    var title by remember(existingMaterial) { mutableStateOf(existingMaterial?.title.orEmpty()) }
    var description by remember(existingMaterial) { mutableStateOf(existingMaterial?.description.orEmpty()) }
    var localFilePath by remember(existingMaterial) { mutableStateOf(existingMaterial?.localFilePath.orEmpty()) }
    var fileName by remember(existingMaterial) { mutableStateOf(existingMaterial?.fileName.orEmpty()) }
    var mimeType by remember(existingMaterial) { mutableStateOf(existingMaterial?.mimeType.orEmpty()) }
    var isCopying by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isCopying = true
            errorMsg = null
            scope.launch {
                CertificateFileStorage.copyStudyMaterialUriToAppStorage(context, uri)
                    .onSuccess { stored ->
                        localFilePath = stored.localFilePath
                        fileName = stored.fileName
                        mimeType = stored.mimeType
                    }
                    .onFailure { errorMsg = it.message ?: "Unable to copy selected note file." }
                isCopying = false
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingMaterial == null) "Upload Notes / Post Update" else "Update Study Material",
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
            Text(
                text = "Immediately visible to all department students in their Study Material section with live alerts.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )

            Text("Category", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudyMaterialCategories.ALL.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        modifier = Modifier.testTag("material_cat_chip_${cat.replace(" ", "_")}")
                    )
                }
            }

            Text("Subject / Scope", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCourseCode == "ALL",
                    onClick = {
                        selectedCourseCode = "ALL"
                        selectedCourseTitle = "Department Academic Notice"
                    },
                    label = { Text("All / General") }
                )
                courses.forEach { course ->
                    FilterChip(
                        selected = selectedCourseCode == course.code,
                        onClick = {
                            selectedCourseCode = course.code
                            selectedCourseTitle = course.title
                        },
                        label = { Text("${course.code} · ${course.title}") }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title (e.g. Unit 4 Lecture Notes / Exam Update)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_material_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Notes Summary or Update Message") },
                placeholder = { Text("Write key notes, chapter highlights, or important announcements for students") },
                minLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_material_desc_input")
            )

            HorizontalDivider(color = HairlineOutline)

            OutlinedButton(
                onClick = { filePicker.launch(arrayOf("application/pdf", "image/*", "*/*")) },
                enabled = !isCopying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("study_material_pick_file_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        isCopying -> "Saving note file…"
                        fileName.isNotBlank() -> "Replace File ($fileName)"
                        else -> "Attach Notes File (PDF / Image / Doc)"
                    }
                )
            }

            if (fileName.isNotBlank()) {
                Surface(
                    color = CobaltContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = CobaltDark, modifier = Modifier.size(18.dp))
                        Text(fileName, style = MonoCodeStyle, color = CobaltDark, modifier = Modifier.weight(1f))
                    }
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                        if (title.trim().length < 3) {
                            errorMsg = "Enter a clear title (at least 3 characters)."
                        } else if (description.isBlank() && fileName.isBlank()) {
                            errorMsg = "Enter update/note details or attach a file."
                        } else {
                            onSave(
                                selectedCourseCode,
                                selectedCourseTitle,
                                title,
                                description,
                                selectedCategory,
                                localFilePath,
                                fileName,
                                mimeType
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("study_material_publish_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (existingMaterial == null) "Publish to Students" else "Post Update")
                }
            }
        }
    }
}
