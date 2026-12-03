package com.example.ui.mentor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AssignmentEntity
import com.example.data.model.AssignmentSubmissionEntity
import com.example.data.model.CourseEntity
import com.example.data.model.StudentWithMentorDetails
import com.example.data.model.StudyMaterialEntity
import com.example.domain.CertificateFileStorage
import com.example.domain.StoredCertificateFile
import com.example.ui.academics.StudyMaterialCard
import com.example.ui.academics.StudyMaterialEditorSheet
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CobaltContainer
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
 * Mentor Academics Workspace with 3 dedicated options:
 * 1) Upload Notes (Study Material & Faculty Updates visible to all students)
 * 2) Create Assignments (Subject-specific assignments pushed to enrolled students)
 * 3) Track Assignments (Live Submitted vs Pending student status + grading)
 */
@Composable
fun MentorAcademicsScreen(
    selectedOption: Int,
    onOptionSelected: (Int) -> Unit,
    mentorCourses: List<CourseEntity>,
    allDepartmentCourses: List<CourseEntity>,
    departmentStudents: List<StudentWithMentorDetails>,
    studyMaterials: List<StudyMaterialEntity>,
    assignments: List<AssignmentEntity>,
    submissions: List<AssignmentSubmissionEntity>,
    onPublishStudyMaterial: (
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onUpdateStudyMaterial: (
        materialId: Long,
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onDeleteStudyMaterial: (Long) -> Unit,
    onCreateAssignment: (
        course: CourseEntity,
        title: String,
        instructions: String,
        dueDate: String,
        maxMarks: Int,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onDeleteAssignment: (Long) -> Unit,
    onGradeSubmission: (
        submissionId: Long,
        studentId: String,
        assignmentTitle: String,
        courseCode: String,
        awardedMarks: Int?,
        maxMarks: Int,
        feedback: String
    ) -> Unit,
    onNotify: (String) -> Unit
) {
    val availableCourses = remember(mentorCourses, allDepartmentCourses) {
        (mentorCourses + allDepartmentCourses).distinctBy { it.courseId }
    }
    var selectedTrackAssignmentId by remember { mutableStateOf<Long?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
        ) {
            StatusBadge(label = "FACULTY ACADEMICS HUB", tone = BadgeTone.COBALT)
            Spacer(Modifier.height(6.dp))
            Text("Academics", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
            Text(
                text = "Upload notes & updates, create subject assignments, and track student submissions live.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
            Spacer(Modifier.height(12.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedOption == 0,
                    onClick = { onOptionSelected(0) },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                    modifier = Modifier.testTag("mentor_academics_upload_notes_tab")
                ) {
                    Text("Upload Notes", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                SegmentedButton(
                    selected = selectedOption == 1,
                    onClick = { onOptionSelected(1) },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                    modifier = Modifier.testTag("mentor_academics_create_assign_tab")
                ) {
                    Text("Create Assign.", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                SegmentedButton(
                    selected = selectedOption == 2,
                    onClick = { onOptionSelected(2) },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    modifier = Modifier.testTag("mentor_academics_track_assign_tab")
                ) {
                    Text("Track Assign.", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        when (selectedOption) {
            0 -> MentorUploadNotesPane(
                courses = availableCourses,
                materials = studyMaterials,
                onPublish = onPublishStudyMaterial,
                onUpdate = onUpdateStudyMaterial,
                onDelete = onDeleteStudyMaterial,
                onNotify = onNotify
            )
            1 -> MentorCreateAssignmentsPane(
                courses = availableCourses,
                assignments = assignments,
                onCreateAssignment = onCreateAssignment,
                onDeleteAssignment = onDeleteAssignment,
                onTrackAssignment = { assignmentId ->
                    selectedTrackAssignmentId = assignmentId
                    onOptionSelected(2)
                }
            )
            else -> MentorTrackAssignmentsPane(
                assignments = assignments,
                submissions = submissions,
                departmentStudents = departmentStudents,
                selectedAssignmentId = selectedTrackAssignmentId,
                onSelectAssignment = { selectedTrackAssignmentId = it },
                onGradeSubmission = onGradeSubmission,
                onNotify = onNotify
            )
        }
    }
}

@Composable
private fun MentorUploadNotesPane(
    courses: List<CourseEntity>,
    materials: List<StudyMaterialEntity>,
    onPublish: (
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onUpdate: (
        materialId: Long,
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onDelete: (Long) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingMaterial by remember { mutableStateOf<StudyMaterialEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = { showCreateSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("mentor_upload_notes_cta"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Upload Notes / Post Study Update")
            }
        }

        item {
            SectionHeader(
                title = "Published Study Material (${materials.size})",
                subtitle = "Visible immediately to all department students"
            )
        }

        if (materials.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = "No Notes Published Yet",
                    message = "Tap \"Upload Notes / Post Study Update\" above to share lecture notes or academic updates."
                )
            }
        } else {
            items(materials, key = { it.materialId }) { item ->
                StudyMaterialCard(
                    material = item,
                    onOpenAttachment = { target ->
                        if (target.localFilePath.isNotBlank()) {
                            CertificateFileStorage.openStoredFile(context, target.localFilePath, target.mimeType)
                                .onFailure { onNotify(it.message ?: "Unable to open file.") }
                        } else {
                            onNotify("Seeded note preview: ${target.fileName}")
                        }
                    },
                    trailingActions = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = { editingMaterial = item },
                                modifier = Modifier.testTag("mentor_edit_material_${item.materialId}")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Update")
                            }
                            IconButton(
                                onClick = { onDelete(item.materialId) },
                                modifier = Modifier.testTag("mentor_delete_material_${item.materialId}")
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete material", tint = AlertCrimson)
                            }
                        }
                    }
                )
            }
        }
    }

    if (showCreateSheet) {
        StudyMaterialEditorSheet(
            courses = courses,
            existingMaterial = null,
            onDismiss = { showCreateSheet = false },
            onSave = { code, courseTitle, title, desc, cat, path, name, mime ->
                onPublish(code, courseTitle, title, desc, cat, path, name, mime)
                showCreateSheet = false
            }
        )
    }

    editingMaterial?.let { target ->
        StudyMaterialEditorSheet(
            courses = courses,
            existingMaterial = target,
            onDismiss = { editingMaterial = null },
            onSave = { code, courseTitle, title, desc, cat, path, name, mime ->
                onUpdate(target.materialId, code, courseTitle, title, desc, cat, path, name, mime)
                editingMaterial = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MentorCreateAssignmentsPane(
    courses: List<CourseEntity>,
    assignments: List<AssignmentEntity>,
    onCreateAssignment: (
        course: CourseEntity,
        title: String,
        instructions: String,
        dueDate: String,
        maxMarks: Int,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onDeleteAssignment: (Long) -> Unit,
    onTrackAssignment: (Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCourse by remember(courses) { mutableStateOf(courses.firstOrNull()) }
    var title by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("2026-12-12") }
    var maxMarksText by remember { mutableStateOf("20") }
    var storedFile by remember { mutableStateOf<StoredCertificateFile?>(null) }
    var isCopying by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isCopying = true
            formError = null
            scope.launch {
                CertificateFileStorage.copyAssignmentFileUriToAppStorage(context, uri)
                    .onSuccess { storedFile = it }
                    .onFailure { formError = it.message ?: "Unable to copy attachment." }
                isCopying = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CampusCard(contentPadding = 18.dp) {
                Text("Create Subject Assignment", style = MaterialTheme.typography.titleMedium, color = CobaltPrimary)
                Text(
                    text = "Assigned students for the chosen subject will see this immediately in their Assignments section.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Spacer(Modifier.height(12.dp))

                Text("Select Subject / Course", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    courses.forEach { course ->
                        FilterChip(
                            selected = selectedCourse?.courseId == course.courseId,
                            onClick = { selectedCourse = course },
                            label = { Text("${course.code} · ${course.title}") },
                            modifier = Modifier.testTag("assign_course_chip_${course.code}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Assignment Title") },
                    placeholder = { Text("e.g. Unit 4 Distributed Transactions Lab") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_assignment_title_input")
                )

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions & Deliverables") },
                    placeholder = { Text("Describe questions, formatting expectations, and submission deliverables") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_assignment_instructions_input")
                )

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("Due Date") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("create_assignment_due_input")
                    )
                    OutlinedTextField(
                        value = maxMarksText,
                        onValueChange = { if (it.length <= 3) maxMarksText = it.filter(Char::isDigit) },
                        label = { Text("Max Marks") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("create_assignment_marks_input")
                    )
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("application/pdf", "image/*", "*/*")) },
                    enabled = !isCopying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("create_assignment_pick_file_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            isCopying -> "Saving file…"
                            storedFile != null -> "Attached: ${storedFile!!.fileName}"
                            else -> "Attach Question Sheet / PDF (Optional)"
                        }
                    )
                }

                if (!formError.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(formError!!, style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val course = selectedCourse
                        if (course == null) {
                            formError = "Select a subject for this assignment."
                        } else if (title.trim().length < 3 || instructions.trim().length < 5) {
                            formError = "Enter an assignment title and clear instructions."
                        } else if (dueDate.isBlank()) {
                            formError = "Enter a valid due date."
                        } else {
                            formError = null
                            onCreateAssignment(
                                course,
                                title,
                                instructions,
                                dueDate,
                                maxMarksText.toIntOrNull()?.coerceIn(1, 100) ?: 20,
                                storedFile?.localFilePath.orEmpty(),
                                storedFile?.fileName.orEmpty(),
                                storedFile?.mimeType.orEmpty()
                            )
                            title = ""
                            instructions = ""
                            storedFile = null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_assignment_submit_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Publish Assignment to Students")
                }
            }
        }

        item {
            SectionHeader(
                title = "Active Subject Assignments (${assignments.size})",
                subtitle = "Tap Track to inspect submitted & pending students"
            )
        }

        if (assignments.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Assignment,
                    title = "No Assignments Created Yet",
                    message = "Use the form above to publish a subject assignment for students."
                )
            }
        } else {
            items(assignments, key = { it.assignmentId }) { item ->
                CampusCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(label = "${item.courseCode} · Sem ${item.semester}", tone = BadgeTone.COBALT)
                        Text("Due ${item.dueDate} · ${item.maxMarks}M", style = MonoCodeStyle, color = InkMuted)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text(item.instructions, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { onTrackAssignment(item.assignmentId) },
                            modifier = Modifier.testTag("jump_track_assignment_${item.assignmentId}")
                        ) {
                            Icon(Icons.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Track Submissions")
                        }
                        IconButton(
                            onClick = { onDeleteAssignment(item.assignmentId) },
                            modifier = Modifier.testTag("delete_assignment_${item.assignmentId}")
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete assignment", tint = AlertCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MentorTrackAssignmentsPane(
    assignments: List<AssignmentEntity>,
    submissions: List<AssignmentSubmissionEntity>,
    departmentStudents: List<StudentWithMentorDetails>,
    selectedAssignmentId: Long?,
    onSelectAssignment: (Long) -> Unit,
    onGradeSubmission: (
        submissionId: Long,
        studentId: String,
        assignmentTitle: String,
        courseCode: String,
        awardedMarks: Int?,
        maxMarks: Int,
        feedback: String
    ) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var statusFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Submitted, 2 = Pending
    var gradingTarget by remember { mutableStateOf<Pair<StudentWithMentorDetails, AssignmentSubmissionEntity>?>(null) }

    if (assignments.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            EmptyStateCard(
                icon = Icons.Outlined.FactCheck,
                title = "No Assignments to Track",
                message = "Switch to Create Assign. to publish a subject assignment first."
            )
        }
        return
    }

    val activeAssignment = assignments.firstOrNull { it.assignmentId == selectedAssignmentId }
        ?: assignments.first()

    val enrolledStudents = remember(departmentStudents, activeAssignment.semester) {
        departmentStudents.filter { it.semester == activeAssignment.semester }
    }
    val submissionByStudentId = remember(submissions, activeAssignment.assignmentId) {
        submissions
            .filter { it.assignmentId == activeAssignment.assignmentId }
            .associateBy { it.studentId }
    }

    val submittedStudents = enrolledStudents.filter { submissionByStudentId.containsKey(it.studentId) }
    val pendingStudents = enrolledStudents.filter { !submissionByStudentId.containsKey(it.studentId) }
    val progress = if (enrolledStudents.isEmpty()) 0f else submittedStudents.size.toFloat() / enrolledStudents.size.toFloat()

    val displayedStudents = when (statusFilter) {
        1 -> submittedStudents
        2 -> pendingStudents
        else -> enrolledStudents
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Assignment Selector Row
        item {
            Text("Select Assignment to Track", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(assignments, key = { it.assignmentId }) { item ->
                    val count = submissions.count { it.assignmentId == item.assignmentId }
                    val total = departmentStudents.count { it.semester == item.semester }.coerceAtLeast(1)
                    FilterChip(
                        selected = item.assignmentId == activeAssignment.assignmentId,
                        onClick = { onSelectAssignment(item.assignmentId) },
                        label = { Text("${item.courseCode}: ${item.title.take(22)} ($count/$total)") },
                        modifier = Modifier.testTag("track_select_assignment_${item.assignmentId}")
                    )
                }
            }
        }

        // Summary Progress Card
        item {
            CampusCard(contentPadding = 16.dp, borderColor = CobaltPrimary.copy(alpha = 0.35f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${activeAssignment.courseCode} · ${activeAssignment.courseTitle}", style = MonoCodeStyle, color = CobaltPrimary)
                        Text(activeAssignment.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text(
                            text = "Due ${activeAssignment.dueDate} · Max ${activeAssignment.maxMarks} Marks · Sem ${activeAssignment.semester}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    StatusBadge(
                        label = "${(progress * 100).toInt()}%",
                        tone = if (pendingStudents.isEmpty()) BadgeTone.EMERALD else BadgeTone.COBALT
                    )
                }

                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (pendingStudents.isEmpty()) VerifiedEmerald else CobaltPrimary,
                    trackColor = CobaltContainer,
                    strokeCap = StrokeCap.Round
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = VerifiedEmeraldBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Submitted", style = MaterialTheme.typography.labelSmall, color = VerifiedEmerald)
                            Text(
                                text = "${submittedStudents.size} / ${enrolledStudents.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = VerifiedEmerald
                            )
                        }
                    }
                    Surface(
                        color = PendingAmberBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Pending", style = MaterialTheme.typography.labelSmall, color = PendingAmber)
                            Text(
                                text = "${pendingStudents.size} / ${enrolledStudents.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = PendingAmber
                            )
                        }
                    }
                }
            }
        }

        // Filter Chips: All / Submitted / Pending
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = statusFilter == 0,
                    onClick = { statusFilter = 0 },
                    label = { Text("All (${enrolledStudents.size})") },
                    modifier = Modifier.testTag("track_filter_all")
                )
                FilterChip(
                    selected = statusFilter == 1,
                    onClick = { statusFilter = 1 },
                    label = { Text("Submitted (${submittedStudents.size})") },
                    modifier = Modifier.testTag("track_filter_submitted")
                )
                FilterChip(
                    selected = statusFilter == 2,
                    onClick = { statusFilter = 2 },
                    label = { Text("Pending (${pendingStudents.size})") },
                    modifier = Modifier.testTag("track_filter_pending")
                )
            }
        }

        if (displayedStudents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.FactCheck,
                    title = "No Students in This Filter",
                    message = "Switch filter tabs above to view all student statuses."
                )
            }
        } else {
            items(displayedStudents, key = { it.studentId }) { student ->
                val submission = submissionByStudentId[student.studentId]
                val isSubmitted = submission != null
                val isGraded = submission?.status == "GRADED"

                CampusCard(
                    contentPadding = 14.dp,
                    borderColor = when {
                        isGraded -> VerifiedEmerald.copy(alpha = 0.4f)
                        isSubmitted -> CobaltPrimary.copy(alpha = 0.35f)
                        else -> PendingAmber.copy(alpha = 0.4f)
                    },
                    modifier = Modifier.testTag("track_student_row_${student.studentId}")
                ) {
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
                            InitialsAvatar(fullName = student.fullName, size = 40.dp)
                            Column {
                                Text(student.fullName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text(
                                    text = "${student.rollNumber} · Sec ${student.section}",
                                    style = MonoCodeStyle,
                                    color = InkMuted
                                )
                            }
                        }
                        StatusBadge(
                            label = when {
                                isGraded && submission?.awardedMarks != null -> "GRADED ${submission.awardedMarks}/${activeAssignment.maxMarks}"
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

                    if (submission != null) {
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = HairlineOutline)
                        Spacer(Modifier.height(8.dp))
                        if (submission.submissionNote.isNotBlank()) {
                            Text(submission.submissionNote, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                        }
                        Text(
                            text = "Submitted ${formatTimestamp(submission.submittedAt)}" +
                                if (submission.fileName.isNotBlank()) " · ${submission.fileName}" else "",
                            style = MonoCodeStyle,
                            color = InkMuted
                        )
                        if (submission.mentorFeedback.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Remark: ${submission.mentorFeedback}",
                                style = MaterialTheme.typography.bodySmall,
                                color = VerifiedEmerald
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (submission.localFilePath.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        CertificateFileStorage.openStoredFile(context, submission.localFilePath, submission.mimeType)
                                            .onFailure { onNotify(it.message ?: "Unable to open submission file.") }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Open File")
                                }
                            }
                            Button(
                                onClick = { gradingTarget = student to submission },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("grade_submission_btn_${student.studentId}")
                            ) {
                                Text(if (isGraded) "Edit Grade" else "Grade / Review")
                            }
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = CoolAlabaster,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Submission pending · Due ${activeAssignment.dueDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    gradingTarget?.let { (student, submission) ->
        var marksText by remember(submission.submissionId) {
            mutableStateOf(submission.awardedMarks?.toString().orEmpty())
        }
        var feedback by remember(submission.submissionId) {
            mutableStateOf(submission.mentorFeedback)
        }
        AlertDialog(
            onDismissRequest = { gradingTarget = null },
            containerColor = PureWhite,
            title = {
                Text("Grade Submission · ${student.fullName}", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${activeAssignment.courseCode}: ${activeAssignment.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                    OutlinedTextField(
                        value = marksText,
                        onValueChange = { if (it.length <= 3) marksText = it.filter(Char::isDigit) },
                        label = { Text("Marks (out of ${activeAssignment.maxMarks})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = feedback,
                        onValueChange = { feedback = it },
                        label = { Text("Mentor Feedback (Optional)") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedMarks = marksText.toIntOrNull()?.coerceIn(0, activeAssignment.maxMarks)
                        onGradeSubmission(
                            submission.submissionId,
                            student.studentId,
                            activeAssignment.title,
                            activeAssignment.courseCode,
                            parsedMarks,
                            activeAssignment.maxMarks,
                            feedback
                        )
                        gradingTarget = null
                    }
                ) {
                    Text("Save Grade")
                }
            },
            dismissButton = {
                TextButton(onClick = { gradingTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
