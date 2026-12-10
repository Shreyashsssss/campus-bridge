package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.CertificateVerificationStatuses
import com.example.data.model.LeaveStatuses
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRoles
import com.example.ui.admin.AdminDashboardScreen
import com.example.ui.admin.AdminErrorsAndBugsScreen
import com.example.ui.admin.AdminSecurityAuditScreen
import com.example.ui.admin.AdminSystemAnalyticsScreen
import com.example.ui.attendance.StudentAttendanceScreen
import com.example.ui.auth.OtpVerificationScreen
import com.example.ui.auth.RoleOnboardingScreen
import com.example.ui.auth.UnifiedLoginScreen
import com.example.ui.components.BadgeTone
import com.example.ui.components.FunctionDoodle
import com.example.ui.fees.FeesAndScholarshipScreen
import com.example.ui.hod.HodAnalyticsAndReportsScreen
import com.example.ui.hod.HodDashboardScreen
import com.example.ui.hod.HodLeaveApprovalsScreen
import com.example.ui.hod.HodMentorsScreen
import com.example.ui.hod.HodStudentsEditorScreen
import com.example.ui.mentor.MentorAcademicsScreen
import com.example.ui.mentor.MentorAttendanceScreen
import com.example.ui.mentor.MentorDashboardScreen
import com.example.ui.mentor.MentorLeaveRequestsScreen
import com.example.ui.mentor.MentorStudentsScreen
import com.example.ui.parent.ParentDashboardScreen
import com.example.ui.parent.ParentNotificationsScreen
import com.example.ui.parent.ParentPresentyCalendarScreen
import com.example.ui.parent.ParentRemarksScreen
import com.example.ui.profile.DepartmentResourceLink
import com.example.ui.profile.RoleBadgeSpec
import com.example.ui.profile.UserProfileScreen
import com.example.ui.profile.UserProfileUiState
import com.example.ui.student.StudentAcademicsAndDocsScreen
import com.example.ui.student.StudentDashboardScreen
import com.example.ui.student.StudentLeaveScreen
import com.example.ui.student.StudentLoginDetailsSetupScreen
import com.example.ui.student.StudentProfileAndNotificationsScreen
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoolAlabaster
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import com.example.viewmodel.AuthStep
import com.example.viewmodel.CampusViewModel

private data class PortalSection(
    val routeId: String,
    val label: String
)

@Composable
fun CampusBridgeApp(viewModel: CampusViewModel = viewModel()) {
    val authStep by viewModel.authStep.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isAuthenticating by viewModel.isAuthenticating.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    when (val step = authStep) {
        AuthStep.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CoolAlabaster),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CobaltPrimary)
            }
        }
        AuthStep.Login -> {
            UnifiedLoginScreen(
                allAccounts = allAccounts,
                errorMessage = authError,
                isAuthenticating = isAuthenticating,
                onClearError = viewModel::clearAuthError,
                onSubmitLogin = viewModel::submitLogin
            )
        }
        is AuthStep.OtpVerification -> {
            OtpVerificationScreen(
                pendingUser = step.pendingUser,
                generatedOtp = step.generatedOtp,
                errorMessage = authError,
                onVerifyOtp = viewModel::verifyOtp,
                onBack = viewModel::cancelOtp
            )
        }
        is AuthStep.Onboarding -> {
            RoleOnboardingScreen(
                user = step.user,
                onContinue = viewModel::completeOnboarding
            )
        }
        is AuthStep.StudentDetailsSetup -> {
            val extendedProfile by viewModel.studentExtendedProfile.collectAsStateWithLifecycle()
            val markSheets by viewModel.studentSemesterMarkSheets.collectAsStateWithLifecycle()
            StudentLoginDetailsSetupScreen(
                user = step.user,
                extendedProfile = extendedProfile,
                markSheets = markSheets,
                onSaveAndContinue = { draft ->
                    viewModel.saveStudentExtendedDetails(
                        fullName = draft.fullName,
                        email = draft.email,
                        studentPhone = draft.studentPhone,
                        dateOfBirth = draft.dateOfBirth,
                        branch = draft.branch,
                        academicYear = draft.academicYear,
                        bloodGroup = draft.bloodGroup,
                        fatherName = draft.fatherName,
                        motherName = draft.motherName,
                        localAddress = draft.localAddress,
                        permanentAddress = draft.permanentAddress,
                        fatherPhone = draft.fatherPhone,
                        motherPhone = draft.motherPhone,
                        guardianPhone = draft.guardianPhone,
                        educationTenth = draft.educationTenth,
                        educationTwelfth = draft.educationTwelfth,
                        educationOther = draft.educationOther,
                        finishLoginFlow = true
                    )
                },
                onSkipForNow = viewModel::skipStudentDetailsSetup,
                onAddMarkSheet = viewModel::addSemesterMarkSheet,
                onDeleteMarkSheet = viewModel::deleteSemesterMarkSheet,
                onNotify = viewModel::showBanner
            )
        }
        is AuthStep.Authenticated -> {
            RoleScopedPortalScaffold(
                user = step.user,
                viewModel = viewModel,
                snackbarHostState = snackbarHostState
            )
        }
    }
}

@Composable
private fun RoleScopedPortalScaffold(
    user: UserAccountEntity,
    viewModel: CampusViewModel,
    snackbarHostState: SnackbarHostState
) {
    val sections = remember(user.role) {
        when (user.role) {
            UserRoles.STUDENT -> listOf(
                PortalSection("student_dashboard", "Home"),
                PortalSection("student_attendance", "Attendance"),
                PortalSection("student_academics", "Academics"),
                PortalSection("student_leave", "Leave"),
                PortalSection("student_profile", "Profile")
            )
            UserRoles.PARENT -> listOf(
                PortalSection("parent_dashboard", "Home"),
                PortalSection("parent_calendar", "Presenty"),
                PortalSection("parent_fees", "Fees & Scholarship"),
                PortalSection("parent_remarks", "Remarks"),
                PortalSection("parent_alerts", "Alerts")
            )
            UserRoles.MENTOR -> listOf(
                PortalSection("mentor_dashboard", "Home"),
                PortalSection("mentor_students", "Mentees"),
                PortalSection("mentor_attendance", "Attendance"),
                PortalSection("mentor_academics", "Academics"),
                PortalSection("mentor_leaves", "Approvals")
            )
            UserRoles.ADMIN -> listOf(
                PortalSection("admin_dashboard", "System Overview"),
                PortalSection("admin_issues", "Errors & Bug Tracker"),
                PortalSection("admin_security", "Security Audit"),
                PortalSection("admin_analytics", "System Statistics")
            )
            else -> listOf(
                PortalSection("hod_dashboard", "Home"),
                PortalSection("hod_students", "Students"),
                PortalSection("hod_mentors", "Mentors"),
                PortalSection("hod_analytics", "Analytics"),
                PortalSection("hod_leaves", "Approvals")
            )
        }
    }

    var selectedTab by rememberSaveable(user.id) { mutableIntStateOf(0) }
    var studentAttendanceSubTab by rememberSaveable(user.id) { mutableIntStateOf(0) }
    var studentAcademicsSubTab by rememberSaveable(user.id) { mutableIntStateOf(0) }
    var showStudentFees by rememberSaveable(user.id) { mutableStateOf(false) }
    var mentorAcademicsSubTab by rememberSaveable(user.id) { mutableIntStateOf(0) }
    var mentorApprovalsSubTab by rememberSaveable(user.id) { mutableIntStateOf(0) }
    var showMentorProfile by rememberSaveable(user.id) { mutableStateOf(false) }
    val safeTab = selectedTab.coerceIn(0, sections.lastIndex)

    // Collect shared & role flows
    val parentProfile by viewModel.parentProfile.collectAsStateWithLifecycle()
    val studentDetails by viewModel.studentDetails.collectAsStateWithLifecycle()
    val studentMarks by viewModel.studentMarks.collectAsStateWithLifecycle()
    val studentAttendanceRecords by viewModel.studentAttendanceRecords.collectAsStateWithLifecycle()
    val studentSubjectAttendance by viewModel.studentSubjectAttendance.collectAsStateWithLifecycle()
    val studentLeaves by viewModel.studentLeaves.collectAsStateWithLifecycle()
    val studentRemarks by viewModel.studentRemarks.collectAsStateWithLifecycle()
    val studentFeeItems by viewModel.studentFeeItems.collectAsStateWithLifecycle()
    val studentScholarshipUpdates by viewModel.studentScholarshipUpdates.collectAsStateWithLifecycle()
    val studentCertificates by viewModel.studentCertificates.collectAsStateWithLifecycle()
    val studentUploadedCertificates by viewModel.studentUploadedCertificates.collectAsStateWithLifecycle()
    val studentExtendedProfile by viewModel.studentExtendedProfile.collectAsStateWithLifecycle()
    val studentSemesterMarkSheets by viewModel.studentSemesterMarkSheets.collectAsStateWithLifecycle()
    val studentProfileCompletion by viewModel.studentProfileCompletion.collectAsStateWithLifecycle()
    val studentAssignmentSubmissions by viewModel.studentAssignmentSubmissions.collectAsStateWithLifecycle()
    val notifications by viewModel.userNotifications.collectAsStateWithLifecycle()

    val mentorStudents by viewModel.mentorStudents.collectAsStateWithLifecycle()
    val mentorCourses by viewModel.mentorCourses.collectAsStateWithLifecycle()
    val mentorLeaves by viewModel.mentorLeaves.collectAsStateWithLifecycle()
    val mentorUploadedCertificates by viewModel.mentorUploadedCertificates.collectAsStateWithLifecycle()

    val departmentCourses by viewModel.departmentCourses.collectAsStateWithLifecycle()
    val departmentStudents by viewModel.departmentStudents.collectAsStateWithLifecycle()
    val departmentMentors by viewModel.departmentMentors.collectAsStateWithLifecycle()
    val departmentLeaves by viewModel.departmentLeaves.collectAsStateWithLifecycle()
    val departmentStudyMaterials by viewModel.departmentStudyMaterials.collectAsStateWithLifecycle()
    val departmentAssignments by viewModel.departmentAssignments.collectAsStateWithLifecycle()
    val departmentBroadcasts by viewModel.departmentBroadcasts.collectAsStateWithLifecycle()
    val allAssignmentSubmissions by viewModel.allAssignmentSubmissions.collectAsStateWithLifecycle()
    val allMarks by viewModel.allMarks.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val activeSessions by viewModel.activeSessions.collectAsStateWithLifecycle()
    val allAttendanceRecords by viewModel.allAttendanceRecords.collectAsStateWithLifecycle()
    val attendanceByStudent by viewModel.attendancePercentByStudent.collectAsStateWithLifecycle()

    // Admin System Diagnostics & Cloud Telemetry flows
    val adminSystemEvents by viewModel.adminSystemEvents.collectAsStateWithLifecycle()
    val adminTelemetrySnapshot by viewModel.adminTelemetrySnapshot.collectAsStateWithLifecycle()
    val isRunningAdminAudit by viewModel.isRunningAdminAudit.collectAsStateWithLifecycle()
    val neonSyncStatus by viewModel.neonSyncStatus.collectAsStateWithLifecycle()
    val neonAuthStatus by viewModel.neonAuthStatus.collectAsStateWithLifecycle()
    val s3StorageStatus by viewModel.s3StorageStatus.collectAsStateWithLifecycle()
    val grafanaTelemetryStatus by viewModel.grafanaTelemetryStatus.collectAsStateWithLifecycle()

    val showSubscreenBackBar = safeTab != 0 && !showStudentFees && !showMentorProfile

    if (showSubscreenBackBar) {
        BackHandler { selectedTab = 0 }
    }

    Scaffold(
        containerColor = CoolAlabaster,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
            ) {
                if (showSubscreenBackBar) {
                    Surface(
                        color = PureWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { selectedTab = 0 },
                                    modifier = Modifier.testTag("subscreen_back_to_home")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Home",
                                        tint = InkPrimary
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = sections[safeTab].label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                            }
                            HorizontalDivider(color = HairlineOutline)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (user.role) {
                        UserRoles.STUDENT -> {
                            val stuAttendancePct = attendanceByStudent[user.id] ?: 0.0
                            if (showStudentFees) {
                                BackHandler { showStudentFees = false }
                                FeesAndScholarshipScreen(
                                    student = studentDetails,
                                    feeItems = studentFeeItems,
                                    scholarships = studentScholarshipUpdates,
                                    isParentView = false,
                                    onBack = { showStudentFees = false }
                                )
                            } else {
                                    when (safeTab) {
                                        0 -> StudentDashboardScreen(
                                            student = studentDetails,
                                            overallAttendancePct = stuAttendancePct,
                                            courses = departmentCourses,
                                            activeSessions = activeSessions,
                                            leaves = studentLeaves,
                                            studyMaterials = departmentStudyMaterials,
                                            assignments = departmentAssignments,
                                            submissions = studentAssignmentSubmissions,
                                            notifications = notifications,
                                            feeItems = studentFeeItems,
                                            scholarships = studentScholarshipUpdates,
                                            onOpenAttendance = {
                                                studentAttendanceSubTab = 0
                                                selectedTab = 1
                                            },
                                            onOpenAttendanceCalendar = {
                                                studentAttendanceSubTab = 1
                                                selectedTab = 1
                                            },
                                            onOpenLeave = { selectedTab = 3 },
                                            onOpenMarks = {
                                                studentAcademicsSubTab = 0
                                                selectedTab = 2
                                            },
                                            onOpenStudyMaterial = {
                                                studentAcademicsSubTab = 1
                                                selectedTab = 2
                                            },
                                            onOpenAssignments = {
                                                studentAcademicsSubTab = 2
                                                selectedTab = 2
                                            },
                                            onOpenAcademics = {
                                                studentAcademicsSubTab = 3
                                                selectedTab = 2
                                            },
                                            onOpenFees = { showStudentFees = true },
                                            onOpenProfile = { selectedTab = 4 }
                                        )
                                        1 -> StudentAttendanceScreen(
                                            selectedSubTab = studentAttendanceSubTab,
                                            onSubTabSelected = { studentAttendanceSubTab = it },
                                            activeSessions = activeSessions,
                                            allSessions = allSessions,
                                            courses = departmentCourses,
                                            studentLeaves = studentLeaves,
                                            subjectSummaries = studentSubjectAttendance,
                                            attendanceHistory = studentAttendanceRecords,
                                            onMarkPresent = viewModel::checkInStudentToSession
                                        )
                                        2 -> StudentAcademicsAndDocsScreen(
                                            selectedSegment = studentAcademicsSubTab,
                                            onSegmentSelected = { studentAcademicsSubTab = it },
                                            student = studentDetails,
                                            overallAttendancePct = stuAttendancePct,
                                            courses = departmentCourses,
                                            marks = studentMarks,
                                            studyMaterials = departmentStudyMaterials,
                                            assignments = departmentAssignments,
                                            submissions = studentAssignmentSubmissions,
                                            certificates = studentCertificates,
                                            uploadedCertificates = studentUploadedCertificates,
                                            onSubmitAssignment = viewModel::submitAssignmentAsStudent,
                                            onUploadCertificate = viewModel::uploadStudentCertificate,
                                            onNotify = viewModel::showBanner
                                        )
                                        3 -> StudentLeaveScreen(
                                            leaves = studentLeaves,
                                            assignedMentorName = studentDetails?.mentorName ?: "Assigned Mentor",
                                            onSubmitLeave = viewModel::submitStudentLeave
                                        )
                                        4 -> {
                                            val submittedIds = remember(studentAssignmentSubmissions) {
                                                studentAssignmentSubmissions.map { it.assignmentId }.toSet()
                                            }
                                            val stuSem = studentDetails?.semester
                                            val pendingAssigns = if (stuSem == null) 0 else {
                                                departmentAssignments.count { it.semester == stuSem && it.assignmentId !in submittedIds }
                                            }
                                            StudentProfileAndNotificationsScreen(
                                                student = studentDetails,
                                                overallAttendancePct = stuAttendancePct,
                                                coursesCount = departmentCourses.size,
                                                studyMaterialsCount = departmentStudyMaterials.size,
                                                pendingAssignmentsCount = pendingAssigns,
                                                extendedProfile = studentExtendedProfile,
                                                markSheets = studentSemesterMarkSheets,
                                                profileCompletion = studentProfileCompletion,
                                                notifications = notifications,
                                                onOpenStudyMaterial = {
                                                    studentAcademicsSubTab = 1
                                                    selectedTab = 2
                                                },
                                                onOpenAssignments = {
                                                    studentAcademicsSubTab = 2
                                                    selectedTab = 2
                                                },
                                                onOpenAttendanceCalendar = {
                                                    studentAttendanceSubTab = 1
                                                    selectedTab = 1
                                                },
                                                onOpenMarks = {
                                                    studentAcademicsSubTab = 0
                                                    selectedTab = 2
                                                },
                                                onOpenCertificates = {
                                                    studentAcademicsSubTab = 3
                                                    selectedTab = 2
                                                },
                                                onOpenLeave = { selectedTab = 3 },
                                                onOpenFees = { showStudentFees = true },
                                                onSaveStudentDetails = { draft ->
                                                    viewModel.saveStudentExtendedDetails(
                                                        fullName = draft.fullName,
                                                        email = draft.email,
                                                        studentPhone = draft.studentPhone,
                                                        dateOfBirth = draft.dateOfBirth,
                                                        branch = draft.branch,
                                                        academicYear = draft.academicYear,
                                                        bloodGroup = draft.bloodGroup,
                                                        fatherName = draft.fatherName,
                                                        motherName = draft.motherName,
                                                        localAddress = draft.localAddress,
                                                        permanentAddress = draft.permanentAddress,
                                                        fatherPhone = draft.fatherPhone,
                                                        motherPhone = draft.motherPhone,
                                                        guardianPhone = draft.guardianPhone,
                                                        educationTenth = draft.educationTenth,
                                                        educationTwelfth = draft.educationTwelfth,
                                                        educationOther = draft.educationOther,
                                                        finishLoginFlow = false
                                                    )
                                                },
                                                onAddMarkSheet = viewModel::addSemesterMarkSheet,
                                                onDeleteMarkSheet = viewModel::deleteSemesterMarkSheet,
                                                onNotify = viewModel::showBanner,
                                                onMarkAllRead = viewModel::markNotificationsRead,
                                                onSignOut = viewModel::signOut
                                            )
                                        }
                                    }
                                }
                            }
                            UserRoles.PARENT -> {
                                val childAttPct = parentProfile?.studentId?.let { attendanceByStudent[it] } ?: 0.0
                                when (safeTab) {
                                    0 -> ParentDashboardScreen(
                                        parent = user,
                                        parentProfile = parentProfile,
                                        child = studentDetails,
                                        childAttendancePct = childAttPct,
                                        allSessions = allSessions,
                                        childRecords = studentAttendanceRecords,
                                        childLeaves = studentLeaves,
                                        courses = departmentCourses,
                                        remarks = studentRemarks,
                                        notifications = notifications,
                                        feeItems = studentFeeItems,
                                        scholarships = studentScholarshipUpdates,
                                        onOpenCalendar = { selectedTab = 1 },
                                        onOpenFees = { selectedTab = 2 },
                                        onOpenRemarks = { selectedTab = 3 },
                                        onOpenAlerts = { selectedTab = 4 },
                                        onSignOut = viewModel::signOut
                                    )
                                    1 -> ParentPresentyCalendarScreen(
                                        child = studentDetails,
                                        allSessions = allSessions,
                                        childRecords = studentAttendanceRecords,
                                        childLeaves = studentLeaves,
                                        courses = departmentCourses
                                    )
                                    2 -> FeesAndScholarshipScreen(
                                        student = studentDetails,
                                        feeItems = studentFeeItems,
                                        scholarships = studentScholarshipUpdates,
                                        isParentView = true
                                    )
                                    3 -> ParentRemarksScreen(
                                        child = studentDetails,
                                        remarks = studentRemarks
                                    )
                                    4 -> ParentNotificationsScreen(
                                        parent = user,
                                        notifications = notifications,
                                        onMarkAllRead = viewModel::markNotificationsRead,
                                        onSignOut = viewModel::signOut
                                    )
                                }
                            }
                            UserRoles.MENTOR -> {
                                AnimatedContent(
                                    targetState = showMentorProfile,
                                    transitionSpec = {
                                        (fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                                            scaleIn(
                                                initialScale = 0.93f,
                                                animationSpec = tween(320, easing = FastOutSlowInEasing)
                                            )) togetherWith
                                            (fadeOut(tween(180)) +
                                                scaleOut(targetScale = 0.97f, animationSpec = tween(180)))
                                    },
                                    label = "mentor_profile_zoom_fade"
                                ) { viewingProfile ->
                                    if (viewingProfile) {
                                        BackHandler { showMentorProfile = false }
                                        val mentorSummary = departmentMentors.firstOrNull { it.mentorId == user.id }
                                        val avgMenteeAtt = if (mentorStudents.isEmpty()) 0.0 else {
                                            mentorStudents.map { attendanceByStudent[it.studentId] ?: 0.0 }.average()
                                        }
                                        val pendingLeaveCount = mentorLeaves.count { it.status == LeaveStatuses.PENDING_MENTOR }
                                        val pendingCertCount = mentorUploadedCertificates.count {
                                            it.status == CertificateVerificationStatuses.PENDING_VERIFICATION
                                        }
                                        val totalPendingApprovals = pendingLeaveCount + pendingCertCount
                                        val myActiveSession = activeSessions.any { it.mentorId == user.id }
                                        val mentorBadges = buildList {
                                            add(RoleBadgeSpec("FACULTY MENTOR", Icons.Outlined.WorkspacePremium, BadgeTone.EMERALD))
                                            mentorSummary?.designation?.takeIf { it.isNotBlank() }?.let {
                                                add(RoleBadgeSpec(it, Icons.Outlined.Badge, BadgeTone.COBALT))
                                            }
                                            add(
                                                RoleBadgeSpec(
                                                    label = if (myActiveSession) "SESSION OPEN" else "ROLL CALL HOST",
                                                    icon = Icons.Outlined.Verified,
                                                    tone = if (myActiveSession) BadgeTone.EMERALD else BadgeTone.NEUTRAL
                                                )
                                            )
                                            add(
                                                RoleBadgeSpec(
                                                    label = "${mentorStudents.size} Mentees",
                                                    icon = Icons.Outlined.Groups,
                                                    tone = BadgeTone.COBALT
                                                )
                                            )
                                        }
                                        val mentorResources = listOf(
                                            DepartmentResourceLink(
                                                id = "mentor_upload_notes",
                                                title = "Upload Notes",
                                                doodle = FunctionDoodle.UPLOAD_NOTES,
                                                accent = VerifiedEmerald,
                                                accentBg = VerifiedEmeraldBg,
                                                badgeLabel = "${departmentStudyMaterials.size}",
                                                badgeTone = BadgeTone.EMERALD,
                                                testTag = "mentor_profile_res_notes",
                                                onClick = {
                                                    showMentorProfile = false
                                                    mentorAcademicsSubTab = 0
                                                    selectedTab = 3
                                                }
                                            ),
                                            DepartmentResourceLink(
                                                id = "mentor_create_assignment",
                                                title = "Create Assignment",
                                                doodle = FunctionDoodle.CREATE_ASSIGNMENT,
                                                accent = CobaltPrimary,
                                                accentBg = CobaltContainer,
                                                badgeLabel = "${departmentAssignments.size}",
                                                badgeTone = BadgeTone.COBALT,
                                                testTag = "mentor_profile_res_assign",
                                                onClick = {
                                                    showMentorProfile = false
                                                    mentorAcademicsSubTab = 1
                                                    selectedTab = 3
                                                }
                                            ),
                                            DepartmentResourceLink(
                                                id = "mentor_track_assignments",
                                                title = "Track Assignments",
                                                doodle = FunctionDoodle.TRACK_ASSIGNMENTS,
                                                accent = PendingAmber,
                                                accentBg = PendingAmberBg,
                                                testTag = "mentor_profile_res_track",
                                                onClick = {
                                                    showMentorProfile = false
                                                    mentorAcademicsSubTab = 2
                                                    selectedTab = 3
                                                }
                                            ),
                                            DepartmentResourceLink(
                                                id = "mentor_class_attendance",
                                                title = "Class Attendance",
                                                doodle = FunctionDoodle.CLASS_ATTENDANCE,
                                                accent = CobaltPrimary,
                                                accentBg = CobaltContainer,
                                                badgeLabel = if (myActiveSession) "OPEN" else null,
                                                badgeTone = BadgeTone.EMERALD,
                                                testTag = "mentor_profile_res_attendance",
                                                onClick = {
                                                    showMentorProfile = false
                                                    selectedTab = 2
                                                }
                                            ),
                                            DepartmentResourceLink(
                                                id = "mentor_mentees",
                                                title = "Assigned Mentees",
                                                doodle = FunctionDoodle.STUDENTS_ROSTER,
                                                accent = CobaltPrimary,
                                                accentBg = CobaltContainer,
                                                badgeLabel = "${mentorStudents.size}",
                                                badgeTone = BadgeTone.COBALT,
                                                testTag = "mentor_profile_res_mentees",
                                                onClick = {
                                                    showMentorProfile = false
                                                    selectedTab = 1
                                                }
                                            ),
                                            DepartmentResourceLink(
                                                id = "mentor_approvals",
                                                title = "Leave Approval",
                                                doodle = FunctionDoodle.LEAVE_APPROVAL,
                                                accent = if (totalPendingApprovals > 0) PendingAmber else VerifiedEmerald,
                                                accentBg = if (totalPendingApprovals > 0) PendingAmberBg else VerifiedEmeraldBg,
                                                badgeLabel = if (totalPendingApprovals > 0) "$totalPendingApprovals Pending" else "Clear",
                                                badgeTone = if (totalPendingApprovals > 0) BadgeTone.AMBER else BadgeTone.EMERALD,
                                                testTag = "mentor_profile_res_approvals",
                                                onClick = {
                                                    showMentorProfile = false
                                                    mentorApprovalsSubTab = if (pendingCertCount > 0 && pendingLeaveCount == 0) 1 else 0
                                                    selectedTab = 4
                                                }
                                            )
                                        )
                                        UserProfileScreen(
                                            state = UserProfileUiState.Mentor(
                                                mentor = user,
                                                summary = mentorSummary,
                                                assignedMenteesCount = mentorStudents.size,
                                                avgMenteeAttendancePct = avgMenteeAtt,
                                                courses = mentorCourses.ifEmpty { departmentCourses },
                                                pendingApprovalsCount = totalPendingApprovals,
                                                badges = mentorBadges,
                                                departmentResources = mentorResources
                                            ),
                                            onNavigateBack = { showMentorProfile = false },
                                            onSignOut = viewModel::signOut
                                        )
                                    } else {
                                        when (safeTab) {
                                            0 -> MentorDashboardScreen(
                                                mentor = user,
                                                assignedStudents = mentorStudents,
                                                attendanceByStudent = attendanceByStudent,
                                                pendingLeaves = mentorLeaves,
                                                uploadedCertificates = mentorUploadedCertificates,
                                                activeSessions = activeSessions,
                                                studyMaterialsCount = departmentStudyMaterials.size,
                                                assignmentsCount = departmentAssignments.size,
                                                onOpenStudents = { selectedTab = 1 },
                                                onOpenAttendance = { selectedTab = 2 },
                                                onOpenAcademics = { option ->
                                                    mentorAcademicsSubTab = option
                                                    selectedTab = 3
                                                },
                                                onOpenLeaves = {
                                                    mentorApprovalsSubTab = 0
                                                    selectedTab = 4
                                                },
                                                onOpenCertificateApprovals = {
                                                    mentorApprovalsSubTab = 1
                                                    selectedTab = 4
                                                },
                                                onOpenProfile = { showMentorProfile = true },
                                                onSignOut = viewModel::signOut
                                            )
                                            1 -> MentorStudentsScreen(
                                                assignedStudents = mentorStudents,
                                                attendanceByStudent = attendanceByStudent,
                                                allMarks = allMarks,
                                                allLeaves = departmentLeaves,
                                                onSaveMentorNote = viewModel::saveMentorNote,
                                                onAddStudentRemark = viewModel::addStudentRemark,
                                                onSendParentAbsenceAlert = viewModel::sendParentAbsenceAlert
                                            )
                                            2 -> MentorAttendanceScreen(
                                                mentor = user,
                                                courses = mentorCourses.ifEmpty { departmentCourses },
                                                departmentStudents = departmentStudents,
                                                activeSessions = activeSessions,
                                                allAttendanceRecords = allAttendanceRecords,
                                                onStartSession = viewModel::startMentorAttendanceSession,
                                                onToggleStudentPresent = viewModel::toggleStudentAttendanceInSession,
                                                onMarkAllPresent = viewModel::markAllStudentsPresentInSession,
                                                onCloseSession = viewModel::closeMentorSession
                                            )
                                            3 -> MentorAcademicsScreen(
                                                selectedOption = mentorAcademicsSubTab,
                                                onOptionSelected = { mentorAcademicsSubTab = it },
                                                mentorCourses = mentorCourses,
                                                allDepartmentCourses = departmentCourses,
                                                departmentStudents = departmentStudents,
                                                studyMaterials = departmentStudyMaterials,
                                                assignments = departmentAssignments,
                                                submissions = allAssignmentSubmissions,
                                                onPublishStudyMaterial = viewModel::publishStudyMaterial,
                                                onUpdateStudyMaterial = viewModel::updateStudyMaterial,
                                                onDeleteStudyMaterial = viewModel::deleteStudyMaterial,
                                                onCreateAssignment = viewModel::createAssignment,
                                                onDeleteAssignment = viewModel::deleteAssignment,
                                                onGradeSubmission = viewModel::gradeAssignmentSubmission,
                                                onNotify = viewModel::showBanner
                                            )
                                            4 -> MentorLeaveRequestsScreen(
                                                selectedSubTab = mentorApprovalsSubTab,
                                                onSubTabSelected = { mentorApprovalsSubTab = it },
                                                leaves = mentorLeaves,
                                                uploadedCertificates = mentorUploadedCertificates,
                                                onDecide = viewModel::decideLeaveAsMentor,
                                                onReviewCertificate = viewModel::reviewUploadedCertificateAsMentor,
                                                onNotify = viewModel::showBanner
                                            )
                                        }
                                    }
                                }
                            }
                            UserRoles.ADMIN -> {
                                when (safeTab) {
                                    0 -> AdminDashboardScreen(
                                        adminUser = user,
                                        events = adminSystemEvents,
                                        telemetry = adminTelemetrySnapshot,
                                        neonStatus = neonSyncStatus,
                                        neonAuthStatus = neonAuthStatus,
                                        s3Status = s3StorageStatus,
                                        grafanaStatus = grafanaTelemetryStatus,
                                        isRunningAudit = isRunningAdminAudit,
                                        onRunSystemAudit = viewModel::runAdminSystemAudit,
                                        onSyncNeonNow = viewModel::syncWithNeonNow,
                                        onVerifyNeonAuth = viewModel::verifyNeonAuthAndDataApi,
                                        onTestS3Bucket = viewModel::testS3StorageUpload,
                                        onSendGrafanaPing = viewModel::sendGrafanaTestTelemetry,
                                        onOpenErrorsTab = { selectedTab = 1 },
                                        onOpenSecurityTab = { selectedTab = 2 },
                                        onOpenAnalyticsTab = { selectedTab = 3 },
                                        onSignOut = viewModel::signOut
                                    )
                                    1 -> AdminErrorsAndBugsScreen(
                                        events = adminSystemEvents,
                                        onUpdateStatus = viewModel::updateAdminEventStatus
                                    )
                                    2 -> AdminSecurityAuditScreen(
                                        events = adminSystemEvents,
                                        neonStatus = neonSyncStatus,
                                        s3Status = s3StorageStatus,
                                        grafanaStatus = grafanaTelemetryStatus,
                                        onUpdateStatus = viewModel::updateAdminEventStatus
                                    )
                                    3 -> AdminSystemAnalyticsScreen(
                                        events = adminSystemEvents,
                                        telemetry = adminTelemetrySnapshot,
                                        onRefreshSnapshot = viewModel::refreshAdminTelemetrySnapshot
                                    )
                                }
                            }
                            else -> {
                                when (safeTab) {
                                    0 -> HodDashboardScreen(
                                        hod = user,
                                        students = departmentStudents,
                                        mentors = departmentMentors,
                                        courses = departmentCourses,
                                        attendanceByStudent = attendanceByStudent,
                                        leaves = departmentLeaves,
                                        broadcasts = departmentBroadcasts,
                                        onSendMessageToStudents = viewModel::sendHodMessageToStudents,
                                        onPublishStudyMaterial = viewModel::publishStudyMaterial,
                                        onOpenStudents = { selectedTab = 1 },
                                        onOpenMentors = { selectedTab = 2 },
                                        onOpenAnalytics = { selectedTab = 3 },
                                        onOpenLeaves = { selectedTab = 4 },
                                        onSignOut = viewModel::signOut
                                    )
                                    1 -> HodStudentsEditorScreen(
                                        students = departmentStudents,
                                        mentors = departmentMentors,
                                        attendanceByStudent = attendanceByStudent,
                                        onSaveStudentEdit = viewModel::hodUpdateStudentAndMentor
                                    )
                                    2 -> HodMentorsScreen(
                                        mentors = departmentMentors,
                                        students = departmentStudents,
                                        attendanceByStudent = attendanceByStudent
                                    )
                                    3 -> HodAnalyticsAndReportsScreen(
                                        hod = user,
                                        students = departmentStudents,
                                        mentors = departmentMentors,
                                        courses = departmentCourses,
                                        sessions = allSessions,
                                        records = allAttendanceRecords,
                                        attendanceByStudent = attendanceByStudent,
                                        leaves = departmentLeaves,
                                        onNotify = viewModel::showBanner
                                    )
                                    4 -> HodLeaveApprovalsScreen(
                                        leaves = departmentLeaves,
                                        onDecide = viewModel::decideLeaveAsHod
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
