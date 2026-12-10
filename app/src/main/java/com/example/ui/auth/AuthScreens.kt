package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.UserAccountEntity
import com.example.data.model.UserRoles
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.CollegeHeaderBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltDark
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoolAlabaster
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedLoginScreen(
    allAccounts: List<UserAccountEntity>,
    errorMessage: String?,
    isAuthenticating: Boolean = false,
    onClearError: () -> Unit = {},
    onSubmitLogin: (identifier: String, password: String, requireOtp: Boolean) -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var requireOtp by remember { mutableStateOf(false) }
    var showAccountsSheet by remember { mutableStateOf(false) }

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
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Official College Institutional Banner (TGPCET — DTE 4151 · NAAC A+ · NBA)
            CollegeHeaderBanner()

            // Minimalist Crisp White + Cobalt Editorial Hero Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_campus_hero_1796236511005),
                        contentDescription = "Edu Bridge architectural banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    )
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusBadge(label = "EDU BRIDGE ERP", tone = BadgeTone.COBALT)
                            StatusBadge(label = "UNIFIED RBAC", tone = BadgeTone.EMERALD)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "One Portal for Every Role",
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Sign in with your Student, Parent, Mentor, HOD, or Admin credentials to launch your role-scoped dashboard automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                }
            }

            // Unified Login Card
            CampusCard(contentPadding = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Institutional Sign In",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    StatusBadge(label = "ROLE ROUTING", tone = BadgeTone.EMERALD)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Authenticates and redirects directly to Student, Parent, Mentor, HOD, or Admin dashboard based on your backend role.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = identifier,
                    onValueChange = {
                        identifier = it
                        onClearError()
                    },
                    label = { Text("Institutional ID or Email") },
                    placeholder = { Text("e.g. STU202601, MNT101, HOD01, or ADMIN01") },
                    leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                    enabled = !isAuthenticating,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_identifier_input")
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        onClearError()
                    },
                    label = { Text("Password") },
                    placeholder = { Text("Enter password") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    enabled = !isAuthenticating,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_password_input")
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "2-Step OTP Verification",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "Verify with a 6-digit security code before opening portal",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    Switch(
                        checked = requireOtp,
                        onCheckedChange = { requireOtp = it },
                        modifier = Modifier.testTag("login_otp_switch")
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = AlertCrimsonBg,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = { onSubmitLogin(identifier, password, requireOtp) },
                    enabled = !isAuthenticating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("login_submit_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isAuthenticating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = PureWhite
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Authenticating…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign In to Dashboard", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showAccountsSheet = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("demo_accounts_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Quick-Fill Campus Accounts")
                }
            }

            // Quick role reference strip
            CampusCard(contentPadding = 14.dp) {
                Text(
                    text = "Quick Credential Reference",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Student: STU202601 / student123  ·  Parent: PAR202601 / parent123\nMentor: MNT101 / mentor123  ·  HOD: HOD01 / hod123\nAdmin: ADMIN01 / admin123",
                    style = MonoCodeStyle,
                    color = InkMuted
                )
            }
        }
    }

    if (showAccountsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAccountsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Edu Bridge Directory",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary
                )
                Text(
                    text = "Tap any account to populate the unified login form",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.height(380.dp)
                ) {
                    items(allAccounts, key = { it.id }) { account ->
                        val roleTone = when (account.role) {
                            UserRoles.ADMIN -> BadgeTone.CRIMSON
                            UserRoles.HOD -> BadgeTone.COBALT
                            UserRoles.MENTOR -> BadgeTone.EMERALD
                            UserRoles.PARENT -> BadgeTone.AMBER
                            else -> BadgeTone.NEUTRAL
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CoolAlabaster,
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    identifier = account.loginId
                                    password = account.password
                                    showAccountsSheet = false
                                }
                                .testTag("account_fill_${account.loginId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = account.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "${account.loginId} · ${account.email}",
                                        style = MonoCodeStyle,
                                        color = InkMuted
                                    )
                                }
                                StatusBadge(label = account.role, tone = roleTone)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OtpVerificationScreen(
    pendingUser: UserAccountEntity,
    generatedOtp: String,
    errorMessage: String?,
    onVerifyOtp: (String) -> Unit,
    onBack: () -> Unit
) {
    var code by remember { mutableStateOf("") }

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
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("otp_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to login", tint = InkPrimary)
            }

            CampusCard(contentPadding = 22.dp) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CobaltContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = CobaltPrimary)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Two-Step Verification",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Verifying ${pendingUser.fullName} (${pendingUser.role}) · ${pendingUser.email}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )

                Spacer(Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CobaltContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Local Session OTP", style = MaterialTheme.typography.labelMedium, color = CobaltDark)
                        Text(
                            text = generatedOtp,
                            style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                            color = CobaltPrimary
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) code = it },
                    label = { Text("Enter 6-digit OTP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("otp_code_input")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = { onVerifyOtp(code) },
                    enabled = code.length == 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("otp_verify_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Verify & Enter Portal")
                }
            }
        }
    }
}

@Composable
fun RoleOnboardingScreen(
    user: UserAccountEntity,
    onContinue: () -> Unit
) {
    val highlights = when (user.role) {
        UserRoles.STUDENT -> listOf(
            Triple(Icons.Outlined.FactCheck, "Attendance & Presenty Calendar", "Track your subject-wise attendance percentage and color-coded daily presenty calendar."),
            Triple(Icons.Outlined.School, "Live Academics & Certificates", "Inspect marks, track two-stage leave approvals, and export verified PDFs."),
            Triple(Icons.Outlined.Groups, "Direct Mentor Visibility", "Your assigned mentor and mentoring notes stay synced live with department updates.")
        )
        UserRoles.PARENT -> listOf(
            Triple(Icons.Outlined.Groups, "Faculty & HOD Remarks", "Read up-to-date academic, attendance, conduct, and appreciation remarks for your child."),
            Triple(Icons.Outlined.School, "Full-Day Presenty Calendar", "Track daily attendance color-coded Green (Present), Red (Absent), and Grey (On Leave)."),
            Triple(Icons.Outlined.Security, "Instant Absence Notifications", "Receive immediate alerts whenever your child is marked absent from a scheduled class.")
        )
        UserRoles.MENTOR -> listOf(
            Triple(Icons.Outlined.FactCheck, "Direct Class Roll Call", "Open a class session and mark student attendance in seconds with automatic parent absence alerts."),
            Triple(Icons.Outlined.Groups, "Assigned Mentee Roster", "Track your assigned students' attendance, marks, and performance notes."),
            Triple(Icons.Outlined.Security, "First-Stage Leave Review", "Approve or decline mentee leaves and escalate verified applications to the HOD.")
        )
        UserRoles.ADMIN -> listOf(
            Triple(Icons.Outlined.Security, "System Health & Threat Audit", "Monitor live ERP health score, security posture, and failed-login anomaly alerts."),
            Triple(Icons.Outlined.FactCheck, "Errors & Bug Diagnostics", "Filter, investigate, and resolve active runtime errors, UI bugs, and performance warnings."),
            Triple(Icons.Outlined.School, "Statistical System Telemetry", "Analyze incident trends, module density charts, and live Grafana OTLP / Neon status.")
        )
        else -> listOf(
            Triple(Icons.Outlined.Groups, "Live Mentor Assignment", "Edit department student records and reassign mentors with instant cross-role propagation."),
            Triple(Icons.Outlined.School, "Department Analytics", "Monitor attendance health, mentor workload balance, and at-risk students in real time."),
            Triple(Icons.Outlined.Security, "Final Leave & PDF Reports", "Grant final leave approvals and export formatted department PDF reports.")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CoolAlabaster)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Spacer(Modifier.height(8.dp))
                StatusBadge(label = "${user.role} WORKSPACE READY", tone = BadgeTone.COBALT)
                Text(
                    text = "Welcome, ${user.fullName}",
                    style = MaterialTheme.typography.displaySmall,
                    color = InkPrimary
                )
                Text(
                    text = "${user.department} · ${user.loginId}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )

                Spacer(Modifier.height(8.dp))

                highlights.forEach { (icon, title, desc) ->
                    CampusCard(contentPadding = 16.dp) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CobaltContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Spacer(Modifier.height(2.dp))
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_continue_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Open ${user.role.lowercase().replaceFirstChar(Char::uppercase)} Dashboard")
            }
        }
    }
}
