package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CampusDatabase
import com.example.data.local.CampusSeedData
import com.example.data.local.SessionPreferences
import com.example.data.model.AcademicMarkWithCourse
import com.example.data.model.ActiveSessionWithCourse
import com.example.data.model.AdminSystemEventEntity
import com.example.data.model.AdminSystemTelemetrySnapshot
import com.example.data.model.AssignmentEntity
import com.example.data.model.AssignmentSubmissionEntity
import com.example.data.model.AttendanceRecordWithCourse
import com.example.data.model.AttendanceSessionEntity
import com.example.data.model.CertificateEntity
import com.example.data.model.CourseEntity
import com.example.data.model.HodBroadcastEntity
import com.example.data.model.LeaveRequestWithNames
import com.example.data.model.MentorSummary
import com.example.data.model.NotificationEntity
import com.example.data.model.ParentProfileEntity
import com.example.data.model.ScholarshipUpdateEntity
import com.example.data.model.SemesterMarkSheetEntity
import com.example.data.model.StudentExtendedProfileEntity
import com.example.data.model.StudentFeeItemEntity
import com.example.data.model.StudentProfileCompletion
import com.example.data.model.StudentRemarkEntity
import com.example.data.model.StudentWithMentorDetails
import com.example.data.model.StudyMaterialEntity
import com.example.data.model.SubjectAttendanceSummary
import com.example.data.model.SystemEventCategories
import com.example.data.model.SystemEventSeverities
import com.example.data.model.SystemEventStatuses
import com.example.data.model.UploadedCertificateEntity
import com.example.data.model.UploadedCertificateWithStudent
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRoles
import com.example.data.model.computeStudentProfileCompletion
import com.example.data.remote.CloudInfrastructureCoordinator
import com.example.data.remote.GrafanaTelemetryStatus
import com.example.data.remote.NeonAuthApiStatus
import com.example.data.remote.NeonSyncStatus
import com.example.data.remote.S3StorageStatus
import com.example.data.repository.AttendanceCheckInOutcome
import com.example.data.repository.CampusRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

fun resolveRoleDashboardRoute(role: String): String = when (role.trim().uppercase()) {
    UserRoles.STUDENT -> "(student)/dashboard"
    UserRoles.MENTOR -> "(mentor)/dashboard"
    UserRoles.HOD -> "(hod)/dashboard"
    UserRoles.PARENT -> "(parent)/dashboard"
    UserRoles.ADMIN -> "(admin)/dashboard"
    else -> "(student)/dashboard"
}

sealed interface AuthStep {
    data object Loading : AuthStep
    data object Login : AuthStep
    data class OtpVerification(
        val pendingUser: UserAccountEntity,
        val generatedOtp: String
    ) : AuthStep
    data class Onboarding(val user: UserAccountEntity) : AuthStep
    data class StudentDetailsSetup(val user: UserAccountEntity) : AuthStep
    data class Authenticated(
        val user: UserAccountEntity,
        val dashboardRoute: String = resolveRoleDashboardRoute(user.role)
    ) : AuthStep
}

@OptIn(ExperimentalCoroutinesApi::class)
class CampusViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CampusDatabase.getInstance(application)
    val repository = CampusRepository(database.campusDao())
    private val cloudCoordinator = CloudInfrastructureCoordinator(database.campusDao())
    private val sessionPrefs = SessionPreferences(application)

    val neonSyncStatus: StateFlow<NeonSyncStatus> = cloudCoordinator.neonStatus
    val neonAuthStatus: StateFlow<NeonAuthApiStatus> = cloudCoordinator.neonAuthStatus
    val s3StorageStatus: StateFlow<S3StorageStatus> = cloudCoordinator.s3Status
    val grafanaTelemetryStatus: StateFlow<GrafanaTelemetryStatus> = cloudCoordinator.grafanaStatus

    private val _authStep = MutableStateFlow<AuthStep>(AuthStep.Loading)
    val authStep: StateFlow<AuthStep> = _authStep.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    private val _activeUserId = MutableStateFlow<String?>(null)

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    // Directory of all seeded accounts (for unified login quick-reference drawer)
    val allAccounts: StateFlow<List<UserAccountEntity>> = repository.observeAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Admin System Diagnostics & Security Audit Flows
    val adminSystemEvents: StateFlow<List<AdminSystemEventEntity>> = repository.observeAllAdminSystemEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _adminTelemetrySnapshot = MutableStateFlow(AdminSystemTelemetrySnapshot())
    val adminTelemetrySnapshot: StateFlow<AdminSystemTelemetrySnapshot> = _adminTelemetrySnapshot.asStateFlow()

    private val _isRunningAdminAudit = MutableStateFlow(false)
    val isRunningAdminAudit: StateFlow<Boolean> = _isRunningAdminAudit.asStateFlow()

    val currentUser: StateFlow<UserAccountEntity?> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeUserById(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Parent profile (links logged-in Parent to their child studentId)
    val parentProfile: StateFlow<ParentProfileEntity?> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeParentProfile(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Resolves to active student's ID when logged in as STUDENT, or linked child's ID when logged in as PARENT
    private val effectiveStudentId: StateFlow<String?> = combine(currentUser, parentProfile) { user, parent ->
        when (user?.role) {
            UserRoles.STUDENT -> user.id
            UserRoles.PARENT -> parent?.studentId
            else -> null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Student (or Parent's linked child) reactive flows
    val studentDetails: StateFlow<StudentWithMentorDetails?> = effectiveStudentId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeStudentDetails(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val studentMarks: StateFlow<List<AcademicMarkWithCourse>> = effectiveStudentId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentMarks(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentAttendanceRecords: StateFlow<List<AttendanceRecordWithCourse>> = effectiveStudentId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentAttendance(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentLeaves: StateFlow<List<LeaveRequestWithNames>> = effectiveStudentId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentLeaves(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentRemarks: StateFlow<List<StudentRemarkEntity>> = effectiveStudentId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentRemarks(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Student & Parent ONLY: Fees & Scholarship reactive flows
    val studentFeeItems: StateFlow<List<StudentFeeItemEntity>> = effectiveStudentId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentFeeItems(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentScholarshipUpdates: StateFlow<List<ScholarshipUpdateEntity>> = effectiveStudentId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentScholarshipUpdates(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentCertificates: StateFlow<List<CertificateEntity>> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentCertificates(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentUploadedCertificates: StateFlow<List<UploadedCertificateEntity>> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentUploadedCertificates(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentExtendedProfile: StateFlow<StudentExtendedProfileEntity?> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeStudentExtendedProfile(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val studentSemesterMarkSheets: StateFlow<List<SemesterMarkSheetEntity>> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentSemesterMarkSheets(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentProfileCompletion: StateFlow<StudentProfileCompletion> = combine(
        currentUser,
        studentExtendedProfile,
        studentSemesterMarkSheets
    ) { user, extended, sheets ->
        computeStudentProfileCompletion(
            fullName = user?.fullName.orEmpty(),
            email = user?.email.orEmpty(),
            studentPhone = user?.phone.orEmpty(),
            extended = extended,
            markSheets = sheets
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        computeStudentProfileCompletion("", "", "", null, emptyList())
    )

    val userNotifications: StateFlow<List<NotificationEntity>> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeNotifications(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Mentor reactive flows
    val mentorStudents: StateFlow<List<StudentWithMentorDetails>> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentsByMentor(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mentorCourses: StateFlow<List<CourseEntity>> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeMentorCourses(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mentorLeaves: StateFlow<List<LeaveRequestWithNames>> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeMentorLeaves(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mentorUploadedCertificates: StateFlow<List<UploadedCertificateWithStudent>> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeMentorUploadedCertificates(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Department / HOD / Global reactive flows
    val departmentCourses: StateFlow<List<CourseEntity>> = repository
        .observeDepartmentCourses(CampusSeedData.DEFAULT_DEPARTMENT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val departmentStudents: StateFlow<List<StudentWithMentorDetails>> = repository
        .observeDepartmentStudents(CampusSeedData.DEFAULT_DEPARTMENT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val departmentMentors: StateFlow<List<MentorSummary>> = repository
        .observeDepartmentMentors(CampusSeedData.DEFAULT_DEPARTMENT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val departmentLeaves: StateFlow<List<LeaveRequestWithNames>> = repository
        .observeDepartmentLeaves(CampusSeedData.DEFAULT_DEPARTMENT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val departmentStudyMaterials: StateFlow<List<StudyMaterialEntity>> = repository
        .observeDepartmentStudyMaterials(CampusSeedData.DEFAULT_DEPARTMENT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val departmentAssignments: StateFlow<List<AssignmentEntity>> = repository
        .observeDepartmentAssignments(CampusSeedData.DEFAULT_DEPARTMENT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAssignmentSubmissions: StateFlow<List<AssignmentSubmissionEntity>> = repository
        .observeAllAssignmentSubmissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studentAssignmentSubmissions: StateFlow<List<AssignmentSubmissionEntity>> = _activeUserId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStudentAssignmentSubmissions(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val departmentBroadcasts: StateFlow<List<HodBroadcastEntity>> = repository
        .observeDepartmentBroadcasts(CampusSeedData.DEFAULT_DEPARTMENT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMarks: StateFlow<List<AcademicMarkWithCourse>> = repository
        .observeAllMarks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSessions: StateFlow<List<AttendanceSessionEntity>> = repository
        .observeAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSessions: StateFlow<List<ActiveSessionWithCourse>> = repository
        .observeActiveSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAttendanceRecords: StateFlow<List<AttendanceRecordWithCourse>> = repository
        .observeAllAttendanceRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Derived: per-student attendance percentage across all sessions
    val attendancePercentByStudent: StateFlow<Map<String, Double>> = combine(
        departmentStudents,
        allSessions,
        allAttendanceRecords
    ) { students, sessions, records ->
        val totalHeld = sessions.count { !it.isActive }.coerceAtLeast(1)
        val recordsByStudent = records.groupBy { it.studentId }
        students.associate { stu ->
            val present = recordsByStudent[stu.studentId]?.size ?: 0
            val denom = maxOf(totalHeld, present)
            stu.studentId to (present.toDouble() / denom.toDouble() * 100.0).coerceAtMost(100.0)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Derived: subject-wise attendance for currently signed-in student
    val studentSubjectAttendance: StateFlow<List<SubjectAttendanceSummary>> = combine(
        departmentCourses,
        allSessions,
        studentAttendanceRecords
    ) { courses, sessions, records ->
        courses.map { course ->
            val courseSessions = sessions.filter { it.courseId == course.courseId }
            val attended = records.count { it.courseId == course.courseId }
            val total = maxOf(courseSessions.count { !it.isActive }, attended, 1)
            SubjectAttendanceSummary(
                courseId = course.courseId,
                courseCode = course.code,
                courseTitle = course.title,
                attendedClasses = attended,
                totalSessions = total,
                percentage = (attended.toDouble() / total.toDouble() * 100.0).coerceAtMost(100.0)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var hasSeenOnboarding = false

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _adminTelemetrySnapshot.value = repository.computeAdminTelemetrySnapshot()
            if (cloudCoordinator.isNeonConfigured()) {
                launch(Dispatchers.IO) {
                    cloudCoordinator.syncFullSnapshotToNeon()
                }
            }
            if (cloudCoordinator.isNeonAuthDataApiConfigured()) {
                launch(Dispatchers.IO) {
                    cloudCoordinator.verifyNeonAuthAndDataApi()
                }
            }
            if (cloudCoordinator.isGrafanaOtlpConfigured()) {
                val startNano = System.currentTimeMillis() * 1_000_000L
                launch(Dispatchers.IO) {
                    cloudCoordinator.recordGrafanaTelemetryEvent(
                        spanName = "erp.app.startup",
                        metricName = "erp.app.launches",
                        metricDescription = "Total Edu Bridge ERP app launches",
                        metricValue = 1L,
                        logMessage = "Edu Bridge ERP initialized and connected to Grafana OTLP gateway.",
                        startTimeUnixNano = startNano,
                        attributes = mapOf("app.module" to "campus_bridge_erp")
                    )
                }
            }
            sessionPrefs.sessionFlow.collect { session ->
                hasSeenOnboarding = session.hasSeenOnboarding
                val savedId = session.userId
                if (savedId != null) {
                    _activeUserId.value = savedId
                    val user = database.campusDao().getUserById(savedId)
                    if (user != null) {
                        _authStep.value = AuthStep.Authenticated(user)
                    } else {
                        _authStep.value = AuthStep.Login
                    }
                } else {
                    if (_authStep.value is AuthStep.Loading || _authStep.value is AuthStep.Authenticated) {
                        _authStep.value = AuthStep.Login
                    }
                }
            }
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    private fun scheduleNeonMirror() {
        if (!cloudCoordinator.isNeonConfigured()) return
        viewModelScope.launch(Dispatchers.IO) {
            cloudCoordinator.mirrorSnapshotIfConfigured()
        }
    }

    fun syncWithNeonNow() {
        viewModelScope.launch(Dispatchers.IO) {
            cloudCoordinator.syncFullSnapshotToNeon()
                .onSuccess { count ->
                    showBanner("Neon PostgreSQL synced ($count ERP records).")
                }
                .onFailure { err ->
                    showBanner(err.message ?: "Neon sync unavailable.")
                }
        }
    }

    fun testS3StorageUpload() {
        viewModelScope.launch(Dispatchers.IO) {
            cloudCoordinator.testS3UploadAndPresign()
                .onSuccess { verified ->
                    showBanner(
                        "Bucket \"${verified.bucket}\" verified: uploaded ${verified.objectKey}, " +
                            "listed ${verified.listedKeys.size} object(s), and read content back."
                    )
                }
                .onFailure { err ->
                    showBanner(err.message ?: "Neon Object Storage test unavailable.")
                }
        }
    }

    fun verifyNeonAuthAndDataApi() {
        viewModelScope.launch(Dispatchers.IO) {
            cloudCoordinator.verifyNeonAuthAndDataApi()
                .onSuccess { (_, dataHost) ->
                    showBanner("Neon Auth & Data API reachable ($dataHost).")
                }
                .onFailure { err ->
                    showBanner(err.message ?: "Unable to verify Neon Auth & Data API.")
                }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    // Unified Login: authenticates credentials and routes Student -> (student)/dashboard,
    // Mentor -> (mentor)/dashboard, HOD -> (hod)/dashboard, Parent -> (parent)/dashboard based on backend role.
    fun submitLogin(identifier: String, password: String, requireOtp: Boolean) {
        if (_isAuthenticating.value) return
        viewModelScope.launch {
            _authError.value = null
            val trimmedId = identifier.trim()
            val trimmedPass = password.trim()
            if (trimmedId.isBlank() || trimmedPass.isBlank()) {
                _authError.value = "Enter both your institutional ID/email and password."
                return@launch
            }
            _isAuthenticating.value = true
            val loginStartNano = System.currentTimeMillis() * 1_000_000L
            try {
                val user = repository.authenticate(trimmedId, trimmedPass)
                if (user == null) {
                    _authError.value = "Invalid credentials. Check ID/email or view Campus Accounts below."
                    repository.logAdminSystemEvent(
                        category = SystemEventCategories.SECURITY,
                        severity = SystemEventSeverities.MEDIUM,
                        module = "Auth & RBAC",
                        title = "Failed authentication attempt",
                        details = "Rejected invalid credentials for login identifier '$trimmedId'. Monitor for credential stuffing or account lockouts.",
                        affectedComponent = "CampusViewModel.submitLogin"
                    )
                    if (cloudCoordinator.isGrafanaOtlpConfigured()) {
                        launch(Dispatchers.IO) {
                            cloudCoordinator.recordGrafanaTelemetryEvent(
                                spanName = "erp.auth.login",
                                metricName = "erp.auth.login_failures",
                                metricDescription = "Failed ERP authentication attempts",
                                metricValue = 1L,
                                logMessage = "Login failed for identifier=$trimmedId",
                                startTimeUnixNano = loginStartNano,
                                attributes = mapOf("auth.outcome" to "invalid_credentials"),
                                isError = true,
                                statusMessage = "Invalid credentials"
                            )
                        }
                    }
                    return@launch
                }
                if (cloudCoordinator.isNeonAuthDataApiConfigured()) {
                    launch(Dispatchers.IO) {
                        cloudCoordinator.signInNeonAuth(user.email, trimmedPass)
                    }
                }
                if (cloudCoordinator.isGrafanaOtlpConfigured()) {
                    val targetRoute = resolveRoleDashboardRoute(user.role)
                    launch(Dispatchers.IO) {
                        cloudCoordinator.recordGrafanaTelemetryEvent(
                            spanName = "erp.auth.login",
                            metricName = "erp.auth.logins",
                            metricDescription = "Successful ERP portal logins by role",
                            metricValue = 1L,
                            logMessage = "Authenticated ${user.role} (${user.loginId}) -> $targetRoute",
                            startTimeUnixNano = loginStartNano,
                            attributes = mapOf(
                                "auth.outcome" to "success",
                                "user.role" to user.role,
                                "dashboard.route" to targetRoute,
                                "department" to user.department
                            )
                        )
                    }
                }
                if (requireOtp) {
                    val otp = (100000..999999).random().toString()
                    _authStep.value = AuthStep.OtpVerification(pendingUser = user, generatedOtp = otp)
                } else {
                    completeSignIn(user)
                }
            } finally {
                _isAuthenticating.value = false
            }
        }
    }

    fun verifyOtp(enteredOtp: String) {
        val current = _authStep.value as? AuthStep.OtpVerification ?: return
        if (enteredOtp.trim() == current.generatedOtp) {
            _authError.value = null
            viewModelScope.launch {
                completeSignIn(current.pendingUser)
            }
        } else {
            _authError.value = "Incorrect 6-digit verification code. Please check and retry."
        }
    }

    fun cancelOtp() {
        _authError.value = null
        _authStep.value = AuthStep.Login
    }

    private suspend fun completeSignIn(user: UserAccountEntity) {
        _activeUserId.value = user.id
        sessionPrefs.markOnboardingSeen()
        sessionPrefs.saveSignedInUser(user.id)
        val destinationRoute = resolveRoleDashboardRoute(user.role)
        _authStep.value = AuthStep.Authenticated(
            user = user,
            dashboardRoute = destinationRoute
        )
    }

    fun completeOnboarding() {
        val current = _authStep.value as? AuthStep.Onboarding ?: return
        viewModelScope.launch {
            sessionPrefs.markOnboardingSeen()
            sessionPrefs.saveSignedInUser(current.user.id)
            _authStep.value = AuthStep.Authenticated(current.user)
        }
    }

    fun skipStudentDetailsSetup() {
        val current = _authStep.value as? AuthStep.StudentDetailsSetup ?: return
        viewModelScope.launch {
            sessionPrefs.markOnboardingSeen()
            sessionPrefs.saveSignedInUser(current.user.id)
            val freshUser = database.campusDao().getUserById(current.user.id) ?: current.user
            _authStep.value = AuthStep.Authenticated(freshUser)
        }
    }

    fun saveStudentExtendedDetails(
        fullName: String,
        email: String,
        studentPhone: String,
        dateOfBirth: String,
        branch: String,
        academicYear: String,
        bloodGroup: String,
        fatherName: String,
        motherName: String,
        localAddress: String,
        permanentAddress: String,
        fatherPhone: String,
        motherPhone: String,
        guardianPhone: String,
        educationTenth: String,
        educationTwelfth: String,
        educationOther: String,
        finishLoginFlow: Boolean = false
    ) {
        val studentId = _activeUserId.value
            ?: (_authStep.value as? AuthStep.StudentDetailsSetup)?.user?.id
            ?: return
        viewModelScope.launch {
            repository.saveStudentExtendedDetails(
                studentId = studentId,
                fullName = fullName,
                email = email,
                studentPhone = studentPhone,
                dateOfBirth = dateOfBirth,
                branch = branch,
                academicYear = academicYear,
                bloodGroup = bloodGroup,
                fatherName = fatherName,
                motherName = motherName,
                localAddress = localAddress,
                permanentAddress = permanentAddress,
                fatherPhone = fatherPhone,
                motherPhone = motherPhone,
                guardianPhone = guardianPhone,
                educationTenth = educationTenth,
                educationTwelfth = educationTwelfth,
                educationOther = educationOther
            )
            if (finishLoginFlow) {
                sessionPrefs.markOnboardingSeen()
                sessionPrefs.saveSignedInUser(studentId)
                val freshUser = database.campusDao().getUserById(studentId)
                if (freshUser != null) {
                    _authStep.value = AuthStep.Authenticated(freshUser)
                }
                showBanner("Student details saved to your profile.")
            } else {
                showBanner("Profile details updated.")
            }
        }
    }

    fun addSemesterMarkSheet(
        semesterNumber: Int,
        sgpaOrPercentage: String,
        academicYearLabel: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        val studentId = _activeUserId.value
            ?: (_authStep.value as? AuthStep.StudentDetailsSetup)?.user?.id
            ?: return
        viewModelScope.launch {
            repository.addSemesterMarkSheet(
                studentId = studentId,
                semesterNumber = semesterNumber,
                sgpaOrPercentage = sgpaOrPercentage,
                academicYearLabel = academicYearLabel,
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType
            )
            if (cloudCoordinator.isS3Configured() && localFilePath.isNotBlank()) {
                launch(Dispatchers.IO) {
                    cloudCoordinator.uploadAttachmentToS3IfConfigured(
                        categoryFolder = "marksheets/$studentId",
                        localFilePath = localFilePath,
                        fileName = fileName,
                        mimeType = mimeType
                    )
                }
            }
            showBanner("Semester $semesterNumber mark sheet saved.")
        }
    }

    fun deleteSemesterMarkSheet(sheetId: Long) {
        viewModelScope.launch {
            repository.deleteSemesterMarkSheet(sheetId)
            showBanner("Mark sheet removed.")
        }
    }

    fun signOut() {
        viewModelScope.launch {
            launch(Dispatchers.IO) {
                cloudCoordinator.signOutNeonAuth()
            }
            sessionPrefs.clearSession()
            _activeUserId.value = null
            _authError.value = null
            _authStep.value = AuthStep.Login
        }
    }

    // Student Direct Attendance Check-In (No GPS or QR)
    fun checkInStudentToSession(sessionId: String) {
        val studentId = _activeUserId.value ?: return
        val startNano = System.currentTimeMillis() * 1_000_000L
        viewModelScope.launch {
            when (val outcome = repository.recordDirectAttendance(sessionId = sessionId, studentId = studentId)) {
                is AttendanceCheckInOutcome.Recorded -> {
                    scheduleNeonMirror()
                    if (cloudCoordinator.isGrafanaOtlpConfigured()) {
                        launch(Dispatchers.IO) {
                            cloudCoordinator.recordGrafanaTelemetryEvent(
                                spanName = "erp.attendance.checkin",
                                metricName = "erp.attendance.checkins",
                                metricDescription = "Student attendance check-ins recorded",
                                metricValue = 1L,
                                logMessage = "Student $studentId marked present for ${outcome.courseCode} (${outcome.classroom})",
                                startTimeUnixNano = startNano,
                                attributes = mapOf(
                                    "course.code" to outcome.courseCode,
                                    "classroom" to outcome.classroom,
                                    "session.id" to outcome.sessionId
                                )
                            )
                        }
                    }
                    showBanner("Marked Present for ${outcome.courseCode} (${outcome.classroom}).")
                }
                is AttendanceCheckInOutcome.Rejected -> {
                    showBanner(outcome.reason)
                }
            }
        }
    }

    // Mentor Direct Attendance Session & Roll Call Actions
    fun startMentorAttendanceSession(
        course: CourseEntity,
        campusName: String
    ) {
        val mentorId = _activeUserId.value ?: return
        viewModelScope.launch {
            repository.startAttendanceSession(
                courseId = course.courseId,
                mentorId = mentorId,
                classroom = course.classroom,
                campusName = campusName.trim().ifEmpty { "Main Campus" }
            )
            scheduleNeonMirror()
            showBanner("Attendance session opened for ${course.code} (${course.classroom}).")
        }
    }

    fun toggleStudentAttendanceInSession(
        sessionId: String,
        studentId: String,
        present: Boolean
    ) {
        viewModelScope.launch {
            repository.toggleStudentAttendanceInSession(sessionId, studentId, present)
            scheduleNeonMirror()
        }
    }

    fun markAllStudentsPresentInSession(
        sessionId: String,
        studentIds: List<String>
    ) {
        viewModelScope.launch {
            val added = repository.markAllStudentsPresent(sessionId, studentIds)
            scheduleNeonMirror()
            showBanner(
                if (added > 0) "Marked $added student(s) present."
                else "All enrolled students are already marked present."
            )
        }
    }

    fun closeMentorSession(sessionId: String) {
        viewModelScope.launch {
            val alertsSent = repository.closeAttendanceSession(sessionId)
            scheduleNeonMirror()
            showBanner(
                if (alertsSent > 0) {
                    "Session closed. Sent $alertsSent absence alert(s) to parents of absent students."
                } else {
                    "Attendance session closed."
                }
            )
        }
    }

    // Student Leave & Notifications
    fun submitStudentLeave(
        leaveType: String,
        startDate: String,
        endDate: String,
        reason: String
    ) {
        val studentId = _activeUserId.value ?: return
        viewModelScope.launch {
            repository.submitLeaveRequest(studentId, leaveType, startDate, endDate, reason)
                .onSuccess {
                    scheduleNeonMirror()
                    showBanner("Leave application submitted to your mentor.")
                }
                .onFailure { showBanner(it.message ?: "Unable to submit leave.") }
        }
    }

    fun markNotificationsRead() {
        val userId = _activeUserId.value ?: return
        viewModelScope.launch {
            repository.markAllNotificationsRead(userId)
        }
    }

    // Mentor Actions
    fun decideLeaveAsMentor(leaveId: Long, approve: Boolean, remark: String) {
        viewModelScope.launch {
            repository.mentorDecideLeave(leaveId, approve, remark)
            scheduleNeonMirror()
            showBanner(if (approve) "Leave approved and forwarded to HOD." else "Leave request declined.")
        }
    }

    fun saveMentorNote(studentId: String, note: String) {
        viewModelScope.launch {
            repository.updateMentorNote(studentId, note, currentUser.value)
            scheduleNeonMirror()
            showBanner("Remark saved — synced to Student, Parent & HOD.")
        }
    }

    fun addStudentRemark(studentId: String, category: String, remarkText: String) {
        val author = currentUser.value ?: return
        viewModelScope.launch {
            repository.addStudentRemark(studentId, author, category, remarkText)
            scheduleNeonMirror()
            showBanner("$category remark added and parent notified.")
        }
    }

    fun sendParentAbsenceAlert(studentId: String, subjectLabel: String, note: String) {
        val reporter = currentUser.value ?: return
        viewModelScope.launch {
            val count = repository.sendParentAbsenceAlert(
                studentId = studentId,
                subjectLabel = subjectLabel,
                note = note,
                reporterName = reporter.fullName
            )
            showBanner(
                if (count > 0) "Absence notification sent to parent ($count linked guardian)."
                else "Absence logged (no parent account linked to this student)."
            )
        }
    }

    // HOD Actions
    fun decideLeaveAsHod(leaveId: Long, approve: Boolean, remark: String) {
        viewModelScope.launch {
            repository.hodDecideLeave(leaveId, approve, remark)
            scheduleNeonMirror()
            showBanner(if (approve) "Final HOD approval granted." else "Leave request rejected by HOD.")
        }
    }

    fun hodUpdateStudentAndMentor(
        student: StudentWithMentorDetails,
        fullName: String,
        phone: String,
        semester: Int,
        section: String,
        cgpa: Double,
        newMentor: MentorSummary,
        academicStanding: String,
        mentorNote: String
    ) {
        viewModelScope.launch {
            repository.hodUpdateStudentAndMentor(
                studentId = student.studentId,
                fullName = fullName,
                phone = phone,
                semester = semester,
                section = section,
                cgpa = cgpa,
                newMentorId = newMentor.mentorId,
                oldMentorId = student.mentorId,
                newMentorName = newMentor.fullName,
                academicStanding = academicStanding,
                mentorNote = mentorNote
            )
            val mentorChanged = newMentor.mentorId != student.mentorId
            showBanner(
                if (mentorChanged) {
                    "Updated ${fullName.trim()} and reassigned mentor to ${newMentor.fullName}. Synced live across Student & Analytics."
                } else {
                    "Saved academic profile updates for ${fullName.trim()}."
                }
            )
        }
    }

    // Student & Mentor Participation/Achievement Certificate Actions
    fun uploadStudentCertificate(
        title: String,
        certificateType: String,
        issuer: String,
        eventDate: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        val studentId = _activeUserId.value ?: return
        viewModelScope.launch {
            repository.submitUploadedCertificate(
                studentId = studentId,
                title = title,
                certificateType = certificateType,
                issuer = issuer,
                eventDate = eventDate,
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType
            ).onSuccess {
                scheduleNeonMirror()
                if (cloudCoordinator.isS3Configured() && localFilePath.isNotBlank()) {
                    launch(Dispatchers.IO) {
                        cloudCoordinator.uploadAttachmentToS3IfConfigured(
                            categoryFolder = "certificates/$studentId",
                            localFilePath = localFilePath,
                            fileName = fileName,
                            mimeType = mimeType
                        )
                    }
                }
                showBanner("$certificateType certificate stored and sent to your mentor for verification.")
            }.onFailure {
                showBanner(it.message ?: "Unable to store certificate.")
            }
        }
    }

    fun reviewUploadedCertificateAsMentor(uploadId: Long, approve: Boolean, remark: String) {
        viewModelScope.launch {
            repository.mentorReviewUploadedCertificate(uploadId, approve, remark)
            scheduleNeonMirror()
            showBanner(
                if (approve) "Certificate marked Verified. Student notified."
                else "Certificate rejected. Student notified to re-upload."
            )
        }
    }

    // Teacher (Mentor / HOD) Study Material & Updates Actions
    fun publishStudyMaterial(
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        val teacher = currentUser.value ?: return
        viewModelScope.launch {
            repository.publishStudyMaterial(
                department = teacher.department,
                courseCode = courseCode,
                courseTitle = courseTitle,
                title = title,
                description = description,
                category = category,
                uploadedByUserId = teacher.id,
                uploadedByName = teacher.fullName,
                uploadedByRole = teacher.role,
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType
            )
            scheduleNeonMirror()
            if (cloudCoordinator.isS3Configured() && localFilePath.isNotBlank()) {
                launch(Dispatchers.IO) {
                    cloudCoordinator.uploadAttachmentToS3IfConfigured(
                        categoryFolder = "study-materials/$courseCode",
                        localFilePath = localFilePath,
                        fileName = fileName,
                        mimeType = mimeType
                    )
                }
            }
            showBanner("Published \"$title\" — visible to all students now.")
        }
    }

    fun updateStudyMaterial(
        materialId: Long,
        courseCode: String,
        courseTitle: String,
        title: String,
        description: String,
        category: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        val teacher = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateStudyMaterial(
                materialId = materialId,
                department = teacher.department,
                courseCode = courseCode,
                courseTitle = courseTitle,
                title = title,
                description = description,
                category = category,
                updatedByName = teacher.fullName,
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType
            )
            scheduleNeonMirror()
            if (cloudCoordinator.isS3Configured() && localFilePath.isNotBlank()) {
                launch(Dispatchers.IO) {
                    cloudCoordinator.uploadAttachmentToS3IfConfigured(
                        categoryFolder = "study-materials/$courseCode",
                        localFilePath = localFilePath,
                        fileName = fileName,
                        mimeType = mimeType
                    )
                }
            }
            showBanner("Updated \"$title\" — all students notified.")
        }
    }

    fun deleteStudyMaterial(materialId: Long) {
        viewModelScope.launch {
            repository.deleteStudyMaterial(materialId)
            showBanner("Study material removed.")
        }
    }

    // Subject Assignments (Create, Student Submit, Mentor Track & Grade)
    fun createAssignment(
        course: CourseEntity,
        title: String,
        instructions: String,
        dueDate: String,
        maxMarks: Int,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        val teacher = currentUser.value ?: return
        viewModelScope.launch {
            repository.createAssignment(
                course = course,
                title = title,
                instructions = instructions,
                dueDate = dueDate,
                maxMarks = maxMarks,
                createdByUserId = teacher.id,
                createdByName = teacher.fullName,
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType
            )
            scheduleNeonMirror()
            if (cloudCoordinator.isS3Configured() && localFilePath.isNotBlank()) {
                launch(Dispatchers.IO) {
                    cloudCoordinator.uploadAttachmentToS3IfConfigured(
                        categoryFolder = "assignments/${course.code}",
                        localFilePath = localFilePath,
                        fileName = fileName,
                        mimeType = mimeType
                    )
                }
            }
            showBanner("Created ${course.code} assignment \"$title\" for Sem ${course.semester} students.")
        }
    }

    fun deleteAssignment(assignmentId: Long) {
        viewModelScope.launch {
            repository.deleteAssignment(assignmentId)
            showBanner("Assignment deleted.")
        }
    }

    fun submitAssignmentAsStudent(
        assignmentId: Long,
        submissionNote: String,
        localFilePath: String,
        fileName: String,
        mimeType: String
    ) {
        val studentId = _activeUserId.value ?: return
        viewModelScope.launch {
            repository.submitStudentAssignment(
                assignmentId = assignmentId,
                studentId = studentId,
                submissionNote = submissionNote,
                localFilePath = localFilePath,
                fileName = fileName,
                mimeType = mimeType
            )
            if (cloudCoordinator.isS3Configured() && localFilePath.isNotBlank()) {
                launch(Dispatchers.IO) {
                    cloudCoordinator.uploadAttachmentToS3IfConfigured(
                        categoryFolder = "submissions/$assignmentId/$studentId",
                        localFilePath = localFilePath,
                        fileName = fileName,
                        mimeType = mimeType
                    )
                }
            }
            showBanner("Assignment submitted! Status updated for your faculty mentor.")
        }
    }

    fun gradeAssignmentSubmission(
        submissionId: Long,
        studentId: String,
        assignmentTitle: String,
        courseCode: String,
        awardedMarks: Int?,
        maxMarks: Int,
        feedback: String
    ) {
        viewModelScope.launch {
            repository.gradeStudentAssignmentSubmission(
                submissionId = submissionId,
                studentId = studentId,
                assignmentTitle = assignmentTitle,
                courseCode = courseCode,
                awardedMarks = awardedMarks,
                maxMarks = maxMarks,
                feedback = feedback
            )
            showBanner("Submission reviewed and student notified.")
        }
    }

    // HOD Messaging & Student Notifications
    fun sendHodMessageToStudents(
        targetStudentIds: List<String>,
        audienceLabel: String,
        category: String,
        title: String,
        message: String,
        alsoPostToStudyMaterialUpdates: Boolean
    ) {
        val hod = currentUser.value ?: return
        viewModelScope.launch {
            val count = repository.sendHodMessageToStudents(
                hod = hod,
                targetStudentIds = targetStudentIds,
                audienceLabel = audienceLabel,
                category = category,
                title = title,
                message = message,
                alsoPostToStudyMaterialUpdates = alsoPostToStudyMaterialUpdates
            )
            if (count > 0) {
                scheduleNeonMirror()
                showBanner("Sent \"$title\" to $count student(s).")
            } else {
                showBanner("No matching students found for this audience.")
            }
        }
    }

    // =========================================================================
    // ADMIN Portal: Live System Diagnostics, Statistical Audit & Incident Ops
    // =========================================================================
    fun refreshAdminTelemetrySnapshot() {
        viewModelScope.launch {
            _adminTelemetrySnapshot.value = repository.computeAdminTelemetrySnapshot()
        }
    }

    fun updateAdminEventStatus(eventId: Long, newStatus: String) {
        viewModelScope.launch {
            repository.updateAdminSystemEventStatus(eventId, newStatus)
            if (cloudCoordinator.isGrafanaOtlpConfigured()) {
                launch(Dispatchers.IO) {
                    cloudCoordinator.recordGrafanaTelemetryEvent(
                        spanName = "erp.admin.incident_status_updated",
                        metricName = "erp.admin.incident_updates",
                        metricDescription = "Admin incident status transitions",
                        metricValue = 1L,
                        logMessage = "Admin updated incident #$eventId status -> $newStatus",
                        attributes = mapOf(
                            "incident.id" to eventId.toString(),
                            "incident.status" to newStatus
                        )
                    )
                }
            }
            val label = when (newStatus) {
                SystemEventStatuses.RESOLVED -> "marked Resolved"
                SystemEventStatuses.INVESTIGATING -> "moved to Investigating"
                else -> "reopened"
            }
            showBanner("System incident #$eventId $label.")
        }
    }

    fun runAdminSystemAudit() {
        if (_isRunningAdminAudit.value) return
        viewModelScope.launch {
            _isRunningAdminAudit.value = true
            val startNano = System.currentTimeMillis() * 1_000_000L
            try {
                val snapshot = repository.computeAdminTelemetrySnapshot()
                _adminTelemetrySnapshot.value = snapshot

                var findingsLogged = 0
                if (snapshot.incompleteProfilesCount > 0) {
                    repository.logAdminSystemEvent(
                        category = SystemEventCategories.BUG,
                        severity = SystemEventSeverities.LOW,
                        module = "Student Directory",
                        title = "Incomplete student profiles detected (${snapshot.incompleteProfilesCount})",
                        details = "Live audit found ${snapshot.incompleteProfilesCount} of ${snapshot.studentCount} student profile(s) missing DOB, local address, or parent emergency phone.",
                        affectedComponent = "StudentExtendedProfileEntity"
                    )
                    findingsLogged++
                }
                if (snapshot.pendingLeavesCount >= 2) {
                    repository.logAdminSystemEvent(
                        category = SystemEventCategories.PERFORMANCE,
                        severity = SystemEventSeverities.MEDIUM,
                        module = "Leave Workflow",
                        title = "Pending leave approval queue (${snapshot.pendingLeavesCount} open)",
                        details = "Detected ${snapshot.pendingLeavesCount} unactioned leave request(s) awaiting Mentor/HOD sign-off.",
                        affectedComponent = "LeaveRequestEntity"
                    )
                    findingsLogged++
                }
                if (!cloudCoordinator.isGrafanaOtlpConfigured()) {
                    repository.logAdminSystemEvent(
                        category = SystemEventCategories.INTEGRATION,
                        severity = SystemEventSeverities.MEDIUM,
                        module = "Grafana OTLP",
                        title = "Grafana OTLP credential missing in Secrets",
                        details = "Set GRAFANA_OTLP_AUTH_HEADER in AI Studio Secrets to enable live streaming to Grafana Cloud (service 'erp tgpcet').",
                        affectedComponent = "GrafanaOtlpTelemetryClient"
                    )
                    findingsLogged++
                } else {
                    launch(Dispatchers.IO) {
                        cloudCoordinator.recordGrafanaTelemetryEvent(
                            spanName = "erp.admin.system_audit",
                            metricName = "erp.admin.audits_run",
                            metricDescription = "Full system diagnostic audits executed by Admin",
                            metricValue = 1L,
                            logMessage = "Admin audit completed: ${snapshot.totalUsers} users, ${snapshot.totalAttendanceRecords} attendance records, $findingsLogged finding(s).",
                            startTimeUnixNano = startNano,
                            attributes = mapOf(
                                "audit.users" to snapshot.totalUsers.toString(),
                                "audit.findings" to findingsLogged.toString()
                            )
                        )
                    }
                }
                showBanner(
                    if (findingsLogged > 0) {
                        "System audit complete: $findingsLogged diagnostic finding(s) logged."
                    } else {
                        "System audit complete: all core subsystems healthy."
                    }
                )
            } finally {
                _isRunningAdminAudit.value = false
            }
        }
    }

    fun sendGrafanaTestTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            val startNano = System.currentTimeMillis() * 1_000_000L
            cloudCoordinator.recordGrafanaTelemetryEvent(
                spanName = "erp.admin.grafana_healthcheck",
                metricName = "erp.admin.healthchecks",
                metricDescription = "Admin manual Grafana OTLP connectivity checks",
                metricValue = 1L,
                logMessage = "Manual Grafana OTLP healthcheck sent from Admin Portal (service: erp tgpcet).",
                startTimeUnixNano = startNano,
                attributes = mapOf(
                    "check.source" to "admin_portal",
                    "check.type" to "manual_otlp_ping"
                )
            ).onSuccess {
                showBanner("Grafana OTLP trace, metric & log exported to 'erp tgpcet'.")
            }.onFailure { err ->
                showBanner(err.message ?: "Configure GRAFANA_OTLP_AUTH_HEADER in AI Studio Secrets.")
            }
        }
    }
}
