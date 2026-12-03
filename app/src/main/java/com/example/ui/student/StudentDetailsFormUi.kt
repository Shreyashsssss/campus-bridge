package com.example.ui.student

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.data.model.SemesterMarkSheetEntity
import com.example.data.model.StudentExtendedProfileEntity
import com.example.data.model.StudentProfileCompletion
import com.example.data.model.UserAccountEntity
import com.example.domain.CertificateFileStorage
import com.example.domain.StoredCertificateFile
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.StatusBadge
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
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import kotlinx.coroutines.launch

data class StudentDetailsDraft(
    val fullName: String,
    val dateOfBirth: String,
    val email: String,
    val branch: String,
    val academicYear: String,
    val bloodGroup: String,
    val fatherName: String,
    val motherName: String,
    val localAddress: String,
    val permanentAddress: String,
    val fatherPhone: String,
    val motherPhone: String,
    val guardianPhone: String,
    val studentPhone: String,
    val educationTenth: String,
    val educationTwelfth: String,
    val educationOther: String
)

private val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
private val ACADEMIC_YEARS = listOf("1st Year", "2nd Year", "3rd Year", "4th Year")
private val COMMON_BRANCHES = listOf(
    "Computer Science & Engineering",
    "Information Technology",
    "Electronics & Comm.",
    "Mechanical Engineering",
    "Civil Engineering"
)

/**
 * Displayed during Student login so the student can fill in their complete personal,
 * family, address, contact, education, and semester-wise mark sheet details.
 * Note: Intentionally does NOT render any completion progress bar here — the progress bar
 * is shown exclusively in the Student Profile section.
 */
@Composable
fun StudentLoginDetailsSetupScreen(
    user: UserAccountEntity,
    extendedProfile: StudentExtendedProfileEntity?,
    markSheets: List<SemesterMarkSheetEntity>,
    onSaveAndContinue: (StudentDetailsDraft) -> Unit,
    onSkipForNow: () -> Unit,
    onAddMarkSheet: (
        semesterNumber: Int,
        sgpaOrPercentage: String,
        academicYearLabel: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onDeleteMarkSheet: (Long) -> Unit,
    onNotify: (String) -> Unit
) {
    var draft by remember(user.id, extendedProfile?.updatedAt) {
        mutableStateOf(
            StudentDetailsDraft(
                fullName = user.fullName,
                dateOfBirth = extendedProfile?.dateOfBirth.orEmpty(),
                email = user.email,
                branch = extendedProfile?.branch.orEmpty().ifBlank { user.department },
                academicYear = extendedProfile?.academicYear.orEmpty(),
                bloodGroup = extendedProfile?.bloodGroup.orEmpty(),
                fatherName = extendedProfile?.fatherName.orEmpty(),
                motherName = extendedProfile?.motherName.orEmpty(),
                localAddress = extendedProfile?.localAddress.orEmpty(),
                permanentAddress = extendedProfile?.permanentAddress.orEmpty(),
                fatherPhone = extendedProfile?.fatherPhone.orEmpty(),
                motherPhone = extendedProfile?.motherPhone.orEmpty(),
                guardianPhone = extendedProfile?.guardianPhone.orEmpty(),
                studentPhone = user.phone,
                educationTenth = extendedProfile?.educationTenth.orEmpty(),
                educationTwelfth = extendedProfile?.educationTwelfth.orEmpty(),
                educationOther = extendedProfile?.educationOther.orEmpty()
            )
        )
    }
    var showAddMarkSheetDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onSkipForNow)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CoolAlabaster)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
        ) {
            // Top Header
            Surface(
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusBadge(label = "STUDENT LOGIN SETUP", tone = BadgeTone.COBALT)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Complete Student Details",
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = "${user.loginId} · Fill your profile details or skip and finish in Profile anytime",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    TextButton(
                        onClick = onSkipForNow,
                        modifier = Modifier.testTag("student_setup_skip_top_btn")
                    ) {
                        Text("Skip")
                    }
                }
            }

            // Scrollable Form Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StudentDetailsFormSections(
                    draft = draft,
                    onDraftChange = { draft = it },
                    markSheets = markSheets,
                    onRequestAddMarkSheet = { showAddMarkSheetDialog = true },
                    onDeleteMarkSheet = onDeleteMarkSheet,
                    onNotify = onNotify
                )
                Spacer(Modifier.height(12.dp))
            }

            // Bottom Action Bar
            Surface(
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSkipForNow,
                        modifier = Modifier
                            .weight(0.4f)
                            .height(50.dp)
                            .testTag("student_setup_skip_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Skip for Now")
                    }
                    Button(
                        onClick = { onSaveAndContinue(draft) },
                        modifier = Modifier
                            .weight(0.6f)
                            .height(50.dp)
                            .testTag("student_setup_save_continue_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save & Continue")
                    }
                }
            }
        }
    }

    if (showAddMarkSheetDialog) {
        AddSemesterMarkSheetDialog(
            existingSemesters = markSheets.map { it.semesterNumber }.toSet(),
            onDismiss = { showAddMarkSheetDialog = false },
            onSave = { sem, score, yearLabel, file ->
                onAddMarkSheet(
                    sem,
                    score,
                    yearLabel,
                    file?.localFilePath.orEmpty(),
                    file?.fileName.orEmpty(),
                    file?.mimeType.orEmpty()
                )
                showAddMarkSheetDialog = false
            }
        )
    }
}

/**
 * Modal bottom sheet launched from the Student Profile tab to update/complete any of the 16 details.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditStudentDetailsSheet(
    initialDraft: StudentDetailsDraft,
    markSheets: List<SemesterMarkSheetEntity>,
    onDismiss: () -> Unit,
    onSave: (StudentDetailsDraft) -> Unit,
    onAddMarkSheet: (
        semesterNumber: Int,
        sgpaOrPercentage: String,
        academicYearLabel: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) -> Unit,
    onDeleteMarkSheet: (Long) -> Unit,
    onNotify: (String) -> Unit
) {
    var draft by remember { mutableStateOf(initialDraft) }
    var showAddMarkSheetDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CoolAlabaster
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Edit Student Details",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = "Update personal, family, address, education & mark sheets",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StudentDetailsFormSections(
                    draft = draft,
                    onDraftChange = { draft = it },
                    markSheets = markSheets,
                    onRequestAddMarkSheet = { showAddMarkSheetDialog = true },
                    onDeleteMarkSheet = onDeleteMarkSheet,
                    onNotify = onNotify
                )
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onSave(draft) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_save_details_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Student Details")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showAddMarkSheetDialog) {
        AddSemesterMarkSheetDialog(
            existingSemesters = markSheets.map { it.semesterNumber }.toSet(),
            onDismiss = { showAddMarkSheetDialog = false },
            onSave = { sem, score, yearLabel, file ->
                onAddMarkSheet(
                    sem,
                    score,
                    yearLabel,
                    file?.localFilePath.orEmpty(),
                    file?.fileName.orEmpty(),
                    file?.mimeType.orEmpty()
                )
                showAddMarkSheetDialog = false
            }
        )
    }
}

/**
 * Profile Completion Progress Bar Card — displayed EXCLUSIVELY in the Student Profile section.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentProfileCompletionCard(
    completion: StudentProfileCompletion,
    onEditDetails: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = completion.progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "profile_completion_progress"
    )
    val accentColor = when {
        completion.isComplete -> VerifiedEmerald
        completion.percentage >= 60 -> CobaltPrimary
        else -> PendingAmber
    }
    val badgeTone = when {
        completion.isComplete -> BadgeTone.EMERALD
        completion.percentage >= 60 -> BadgeTone.COBALT
        else -> BadgeTone.AMBER
    }

    CampusCard(
        contentPadding = 18.dp,
        borderColor = if (completion.isComplete) VerifiedEmerald.copy(alpha = 0.4f) else CobaltPrimary.copy(alpha = 0.35f),
        modifier = Modifier.testTag("profile_completion_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Profile Details Completion",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
                Text(
                    text = "${completion.completedCount} of ${completion.totalCount} required details completed",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            StatusBadge(
                label = "${completion.percentage}%",
                tone = badgeTone
            )
        }

        Spacer(Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .testTag("profile_completion_progress_bar"),
            color = accentColor,
            trackColor = CobaltContainer.copy(alpha = 0.65f),
            strokeCap = StrokeCap.Round
        )

        if (completion.missingItems.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Remaining (${completion.missingItems.size}):",
                style = MaterialTheme.typography.labelMedium,
                color = InkMuted
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                completion.missingItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CoolAlabaster,
                        border = BorderStroke(1.dp, HairlineOutline)
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        } else {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = VerifiedEmeraldBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = VerifiedEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "All 16 student details and semester mark sheets are complete.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VerifiedEmerald
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onEditDetails,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("profile_complete_details_btn"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (completion.isComplete) "Edit Student Details" else "Complete Remaining Details")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentDetailsFormSections(
    draft: StudentDetailsDraft,
    onDraftChange: (StudentDetailsDraft) -> Unit,
    markSheets: List<SemesterMarkSheetEntity>,
    onRequestAddMarkSheet: () -> Unit,
    onDeleteMarkSheet: (Long) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var sameAsLocal by remember(draft.localAddress, draft.permanentAddress) {
        mutableStateOf(
            draft.localAddress.isNotBlank() && draft.localAddress == draft.permanentAddress
        )
    }

    // Section 1: Personal & Academic Information
    CampusCard(contentPadding = 16.dp) {
        Text(
            text = "1. Personal & Academic Details",
            style = MaterialTheme.typography.titleMedium,
            color = CobaltPrimary
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = draft.fullName,
            onValueChange = { onDraftChange(draft.copy(fullName = it)) },
            label = { Text("Full Name") },
            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_name_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.dateOfBirth,
            onValueChange = { onDraftChange(draft.copy(dateOfBirth = it)) },
            label = { Text("Date of Birth (DOB)") },
            placeholder = { Text("DD/MM/YYYY or YYYY-MM-DD") },
            leadingIcon = { Icon(Icons.Outlined.Cake, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_dob_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.email,
            onValueChange = { onDraftChange(draft.copy(email = it)) },
            label = { Text("Email ID") },
            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_email_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.branch,
            onValueChange = { onDraftChange(draft.copy(branch = it)) },
            label = { Text("Branch") },
            placeholder = { Text("e.g. Computer Science & Engineering") },
            leadingIcon = { Icon(Icons.Outlined.School, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_branch_input")
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            COMMON_BRANCHES.forEach { branchOption ->
                FilterChip(
                    selected = draft.branch.equals(branchOption, ignoreCase = true),
                    onClick = { onDraftChange(draft.copy(branch = branchOption)) },
                    label = { Text(branchOption, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Academic Year", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ACADEMIC_YEARS.forEach { yearOption ->
                FilterChip(
                    selected = draft.academicYear == yearOption,
                    onClick = { onDraftChange(draft.copy(academicYear = yearOption)) },
                    label = { Text(yearOption) },
                    modifier = Modifier.testTag("year_chip_${yearOption.replace(" ", "_")}")
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Blood Group", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BLOOD_GROUPS.forEach { group ->
                FilterChip(
                    selected = draft.bloodGroup == group,
                    onClick = { onDraftChange(draft.copy(bloodGroup = group)) },
                    label = { Text(group) },
                    modifier = Modifier.testTag("blood_chip_$group")
                )
            }
        }
    }

    // Section 2: Family & Contact Numbers
    CampusCard(contentPadding = 16.dp) {
        Text(
            text = "2. Family & Contact Numbers",
            style = MaterialTheme.typography.titleMedium,
            color = CobaltPrimary
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = draft.studentPhone,
            onValueChange = { onDraftChange(draft.copy(studentPhone = it)) },
            label = { Text("Student Contact Number") },
            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_student_phone_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.fatherName,
            onValueChange = { onDraftChange(draft.copy(fatherName = it)) },
            label = { Text("Father's Name") },
            leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_father_name_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.fatherPhone,
            onValueChange = { onDraftChange(draft.copy(fatherPhone = it)) },
            label = { Text("Father's Contact Number") },
            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_father_phone_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.motherName,
            onValueChange = { onDraftChange(draft.copy(motherName = it)) },
            label = { Text("Mother's Name") },
            leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_mother_name_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.motherPhone,
            onValueChange = { onDraftChange(draft.copy(motherPhone = it)) },
            label = { Text("Mother's Contact Number") },
            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_mother_phone_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.guardianPhone,
            onValueChange = { onDraftChange(draft.copy(guardianPhone = it)) },
            label = { Text("Guardian's Contact Number") },
            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_guardian_phone_input")
        )
    }

    // Section 3: Local & Permanent Addresses
    CampusCard(contentPadding = 16.dp) {
        Text(
            text = "3. Address Details",
            style = MaterialTheme.typography.titleMedium,
            color = CobaltPrimary
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = draft.localAddress,
            onValueChange = { updated ->
                onDraftChange(
                    if (sameAsLocal) {
                        draft.copy(localAddress = updated, permanentAddress = updated)
                    } else {
                        draft.copy(localAddress = updated)
                    }
                )
            },
            label = { Text("Local Address (Hostel / PG / Local Residence)") },
            leadingIcon = { Icon(Icons.Outlined.Home, contentDescription = null) },
            minLines = 2,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_local_address_input")
        )
        Spacer(Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(
                checked = sameAsLocal,
                onCheckedChange = { checked ->
                    sameAsLocal = checked
                    if (checked) {
                        onDraftChange(draft.copy(permanentAddress = draft.localAddress))
                    }
                },
                modifier = Modifier.testTag("same_as_local_address_checkbox")
            )
            Text(
                text = "Permanent address is same as local address",
                style = MaterialTheme.typography.bodySmall,
                color = InkPrimary
            )
        }
        Spacer(Modifier.height(6.dp))

        OutlinedTextField(
            value = draft.permanentAddress,
            onValueChange = {
                sameAsLocal = false
                onDraftChange(draft.copy(permanentAddress = it))
            },
            label = { Text("Permanent Address") },
            leadingIcon = { Icon(Icons.Outlined.Home, contentDescription = null) },
            minLines = 2,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_permanent_address_input")
        )
    }

    // Section 4: Education Details
    CampusCard(contentPadding = 16.dp) {
        Text(
            text = "4. Education Details",
            style = MaterialTheme.typography.titleMedium,
            color = CobaltPrimary
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = draft.educationTenth,
            onValueChange = { onDraftChange(draft.copy(educationTenth = it)) },
            label = { Text("10th Board, School & Percentage / CGPA") },
            placeholder = { Text("e.g. CBSE · 94.2% (2021)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_edu_10th_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.educationTwelfth,
            onValueChange = { onDraftChange(draft.copy(educationTwelfth = it)) },
            label = { Text("12th / Diploma Board & Percentage") },
            placeholder = { Text("e.g. State Board · 91.5% PCM (2023)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_edu_12th_input")
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = draft.educationOther,
            onValueChange = { onDraftChange(draft.copy(educationOther = it)) },
            label = { Text("Entrance Exam / Additional Education (Optional)") },
            placeholder = { Text("e.g. JEE Main 97.4 Percentile / CET Rank") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_detail_edu_other_input")
        )
    }

    // Section 5: Semester-Wise Mark Sheets
    CampusCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "5. Semester-Wise Mark Sheets",
                    style = MaterialTheme.typography.titleMedium,
                    color = CobaltPrimary
                )
                Text(
                    text = "${markSheets.size} semester sheet(s) stored in app",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            OutlinedButton(
                onClick = onRequestAddMarkSheet,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("add_semester_marksheet_btn")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Sheet")
            }
        }

        if (markSheets.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = CoolAlabaster,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No semester mark sheets added yet. Tap \"Add Sheet\" to record SGPA/percentage and attach your PDF or image mark sheet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                markSheets.forEach { sheet ->
                    SemesterMarkSheetRow(
                        sheet = sheet,
                        onOpen = {
                            if (sheet.localFilePath.isNotBlank()) {
                                CertificateFileStorage.openStoredFile(context, sheet.localFilePath, sheet.mimeType)
                                    .onFailure { onNotify(it.message ?: "Unable to open mark sheet.") }
                            } else {
                                onNotify("No file attachment stored for Semester ${sheet.semesterNumber}.")
                            }
                        },
                        onDelete = { onDeleteMarkSheet(sheet.sheetId) }
                    )
                }
            }
        }
    }
}

@Composable
fun SemesterMarkSheetRow(
    sheet: SemesterMarkSheetEntity,
    onOpen: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CoolAlabaster,
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CobaltContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "S${sheet.semesterNumber}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = CobaltPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Semester ${sheet.semesterNumber}",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    StatusBadge(label = sheet.sgpaOrPercentage, tone = BadgeTone.EMERALD)
                }
                val sub = buildString {
                    if (sheet.academicYearLabel.isNotBlank()) append("${sheet.academicYearLabel} · ")
                    append(sheet.fileName.ifBlank { "Score entry (no attachment)" })
                }
                Text(
                    text = sub,
                    style = MonoCodeStyle,
                    color = InkMuted
                )
            }
            if (sheet.localFilePath.isNotBlank()) {
                IconButton(
                    onClick = onOpen,
                    modifier = Modifier.testTag("open_marksheet_${sheet.sheetId}")
                ) {
                    Icon(
                        Icons.Outlined.OpenInNew,
                        contentDescription = "Open mark sheet file",
                        tint = CobaltPrimary
                    )
                }
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_marksheet_${sheet.sheetId}")
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete mark sheet",
                        tint = AlertCrimson
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSemesterMarkSheetDialog(
    existingSemesters: Set<Int>,
    onDismiss: () -> Unit,
    onSave: (
        semesterNumber: Int,
        sgpaOrPercentage: String,
        academicYearLabel: String,
        storedFile: StoredCertificateFile?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val defaultSem = (1..8).firstOrNull { it !in existingSemesters } ?: 1
    var selectedSem by remember { mutableIntStateOf(defaultSem) }
    var scoreText by remember { mutableStateOf("") }
    var yearLabel by remember { mutableStateOf("2025–26") }
    var storedFile by remember { mutableStateOf<StoredCertificateFile?>(null) }
    var fileError by remember { mutableStateOf<String?>(null) }
    var isCopying by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isCopying = true
            fileError = null
            scope.launch {
                CertificateFileStorage.copyMarkSheetUriToAppStorage(context, uri)
                    .onSuccess { storedFile = it }
                    .onFailure { fileError = it.message ?: "Unable to save selected mark sheet." }
                isCopying = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Text("Add Semester Mark Sheet", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Select Semester", style = MaterialTheme.typography.labelLarge, color = InkPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (1..8).forEach { sem ->
                        FilterChip(
                            selected = selectedSem == sem,
                            onClick = { selectedSem = sem },
                            label = { Text("Sem $sem") },
                            modifier = Modifier.testTag("marksheet_sem_chip_$sem")
                        )
                    }
                }

                OutlinedTextField(
                    value = scoreText,
                    onValueChange = { scoreText = it },
                    label = { Text("SGPA / Percentage") },
                    placeholder = { Text("e.g. 8.95 SGPA or 86.4%") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marksheet_score_input")
                )

                OutlinedTextField(
                    value = yearLabel,
                    onValueChange = { yearLabel = it },
                    label = { Text("Exam Session / Year (Optional)") },
                    placeholder = { Text("e.g. 2024–25") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marksheet_year_input")
                )

                HorizontalDivider(color = HairlineOutline)

                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("image/*", "application/pdf")) },
                    enabled = !isCopying,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("marksheet_pick_file_btn")
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            isCopying -> "Saving file to app…"
                            storedFile != null -> "Replace File (${storedFile!!.fileName})"
                            else -> "Attach Mark Sheet (PDF / Image)"
                        }
                    )
                }

                if (storedFile != null) {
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
                            Icon(
                                Icons.Outlined.Description,
                                contentDescription = null,
                                tint = CobaltDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = storedFile!!.fileName,
                                style = MonoCodeStyle,
                                color = CobaltDark,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (!fileError.isNullOrBlank()) {
                    Text(fileError!!, style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedScore = scoreText.trim()
                    if (trimmedScore.isBlank()) {
                        fileError = "Enter your SGPA or percentage for Semester $selectedSem."
                    } else {
                        onSave(selectedSem, trimmedScore, yearLabel, storedFile)
                    }
                },
                modifier = Modifier.testTag("marksheet_dialog_save_btn")
            ) {
                Text("Save Mark Sheet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
