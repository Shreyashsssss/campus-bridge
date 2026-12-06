package com.example.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CourseEntity
import com.example.data.model.MentorSummary
import com.example.data.model.StudentWithMentorDetails
import com.example.data.model.UserAccountEntity
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.CollegeHeaderBanner
import com.example.ui.components.CompactSummaryStrip
import com.example.ui.components.FunctionBlockTile
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.SummaryStatItem
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltDark
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoBg
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

data class RoleBadgeSpec(
    val label: String,
    val icon: ImageVector,
    val tone: BadgeTone
)

data class DepartmentResourceLink(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color = CobaltPrimary,
    val accentBg: Color = CobaltContainer,
    val badgeLabel: String? = null,
    val badgeTone: BadgeTone = BadgeTone.COBALT,
    val testTag: String,
    val onClick: () -> Unit
)

sealed interface UserProfileUiState {
    data object Loading : UserProfileUiState

    data class Student(
        val student: StudentWithMentorDetails,
        val branchLabel: String,
        val overallAttendancePct: Double,
        val enrolledCoursesCount: Int,
        val badges: List<RoleBadgeSpec>,
        val departmentResources: List<DepartmentResourceLink>
    ) : UserProfileUiState

    data class Mentor(
        val mentor: UserAccountEntity,
        val summary: MentorSummary?,
        val assignedMenteesCount: Int,
        val avgMenteeAttendancePct: Double,
        val courses: List<CourseEntity>,
        val pendingApprovalsCount: Int,
        val badges: List<RoleBadgeSpec>,
        val departmentResources: List<DepartmentResourceLink>
    ) : UserProfileUiState
}

/**
 * Unified, reusable UserProfile screen component for both Students and Faculty Mentors.
 * Features minimal cobalt academic line-art doodles, role-based badges, department resource
 * quick links, an animated shimmer loading skeleton, and a smooth zoom-and-fade opening animation.
 */
@Composable
fun UserProfileScreen(
    state: UserProfileUiState,
    onNavigateBack: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    topSlot: (LazyListScope.() -> Unit)? = null,
    extraContent: (LazyListScope.() -> Unit)? = null
) {
    if (onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }

    // Dynamic screen opening animation: smooth zoom and fade expansion
    val entryScale = remember { Animatable(0.93f) }
    val entryAlpha = remember { Animatable(0f) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var isSkeletonTransitioning by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        launch {
            entryScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
            )
        }
        launch {
            entryAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(refreshNonce) {
        isSkeletonTransitioning = true
        delay(360L)
        isSkeletonTransitioning = false
    }

    val effectiveLoading = state is UserProfileUiState.Loading || isSkeletonTransitioning

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = entryScale.value
                scaleY = entryScale.value
                alpha = entryAlpha.value
            }
            .testTag("user_profile_screen_root")
    ) {
        AnimatedContent(
            targetState = if (effectiveLoading) null else state,
            transitionSpec = {
                (fadeIn(tween(durationMillis = 320, easing = FastOutSlowInEasing)) +
                    scaleIn(
                        initialScale = 0.94f,
                        animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing)
                    )) togetherWith
                    (fadeOut(tween(durationMillis = 180)) +
                        scaleOut(targetScale = 0.98f, animationSpec = tween(durationMillis = 180)))
            },
            label = "user_profile_loading_reveal"
        ) { target ->
            if (target == null || target is UserProfileUiState.Loading) {
                UserProfileSkeleton(
                    showBackButton = onNavigateBack != null,
                    onNavigateBack = onNavigateBack
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Bar (Back button when opened from Mentor header + Refresh skeleton action)
                    item {
                        ProfileTopBar(
                            title = if (target is UserProfileUiState.Mentor) "Mentor Profile" else "Student Profile",
                            subtitle = if (target is UserProfileUiState.Mentor) "Faculty ID & Department Hub" else "Academic ID & Department Hub",
                            onNavigateBack = onNavigateBack,
                            onReplaySkeleton = { refreshNonce++ }
                        )
                    }

                    item {
                        CollegeHeaderBanner()
                    }

                    // Doodle Hero Header + Overlapping Avatar + Role-Based Badges
                    item {
                        when (target) {
                            is UserProfileUiState.Student -> {
                                ProfileDoodleHeroCard(
                                    fullName = target.student.fullName,
                                    codeLine = "${target.student.rollNumber} · ${target.student.loginId}",
                                    departmentLine = target.branchLabel,
                                    isMentor = false,
                                    badges = target.badges
                                )
                            }
                            is UserProfileUiState.Mentor -> {
                                ProfileDoodleHeroCard(
                                    fullName = target.mentor.fullName,
                                    codeLine = "${target.mentor.loginId} · ${target.summary?.cabinNumber ?: "Faculty Wing"}",
                                    departmentLine = target.mentor.department,
                                    isMentor = true,
                                    badges = target.badges
                                )
                            }
                            UserProfileUiState.Loading -> Unit
                        }
                    }

                    // Optional Role Top Slot (e.g., Student Profile Completion Progress Card)
                    topSlot?.invoke(this)

                    // Role-Specific Snapshot Strip
                    item {
                        when (target) {
                            is UserProfileUiState.Student -> {
                                CompactSummaryStrip(
                                    items = listOf(
                                        SummaryStatItem(
                                            label = "Attendance",
                                            value = "${target.overallAttendancePct.roundToInt()}%",
                                            valueColor = if (target.overallAttendancePct >= 75.0) VerifiedEmerald else AlertCrimson
                                        ),
                                        SummaryStatItem(
                                            label = "CGPA",
                                            value = String.format(Locale.US, "%.2f", target.student.cgpa),
                                            valueColor = CobaltPrimary
                                        ),
                                        SummaryStatItem(
                                            label = "Courses",
                                            value = target.enrolledCoursesCount.toString(),
                                            valueColor = InkPrimary
                                        )
                                    )
                                )
                            }
                            is UserProfileUiState.Mentor -> {
                                CompactSummaryStrip(
                                    items = listOf(
                                        SummaryStatItem(
                                            label = "Mentees",
                                            value = target.assignedMenteesCount.toString(),
                                            valueColor = CobaltPrimary
                                        ),
                                        SummaryStatItem(
                                            label = "Courses",
                                            value = target.courses.size.toString(),
                                            valueColor = InkPrimary
                                        ),
                                        SummaryStatItem(
                                            label = "Avg Att.",
                                            value = "${target.avgMenteeAttendancePct.roundToInt()}%",
                                            valueColor = if (target.avgMenteeAttendancePct >= 75.0) VerifiedEmerald else AlertCrimson
                                        )
                                    )
                                )
                            }
                            UserProfileUiState.Loading -> Unit
                        }
                    }

                    // Department Resources Quick Links Section with Subtle Doodle Flourish
                    val resources = when (target) {
                        is UserProfileUiState.Student -> target.departmentResources
                        is UserProfileUiState.Mentor -> target.departmentResources
                        UserProfileUiState.Loading -> emptyList()
                    }
                    if (resources.isNotEmpty()) {
                        item {
                            DepartmentResourceDoodleHeader(
                                departmentName = when (target) {
                                    is UserProfileUiState.Student -> target.student.department
                                    is UserProfileUiState.Mentor -> target.mentor.department
                                    UserProfileUiState.Loading -> ""
                                }
                            )
                        }
                        item {
                            DepartmentResourcesGrid(resources = resources)
                        }
                    }

                    // Mentor Details & Assigned Courses Cards (built-in for Mentor role)
                    if (target is UserProfileUiState.Mentor) {
                        item {
                            MentorDetailsCard(
                                mentor = target.mentor,
                                summary = target.summary,
                                pendingApprovalsCount = target.pendingApprovalsCount
                            )
                        }

                        if (target.courses.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    title = "Assigned Courses",
                                    subtitle = "${target.courses.size} active course(s) this term"
                                )
                            }
                            item {
                                CampusCard(contentPadding = 14.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        target.courses.forEachIndexed { idx, course ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${course.code} · ${course.title}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = InkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${course.dayOfWeek} · ${course.timeSlot} · ${course.classroom}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = InkMuted
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                StatusBadge(label = "${course.credits} Cr", tone = BadgeTone.COBALT)
                                            }
                                            if (idx < target.courses.lastIndex) {
                                                HorizontalDivider(color = HairlineOutline)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (onSignOut != null) {
                            item {
                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("mentor_profile_sign_out_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = AlertCrimson)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sign Out", color = AlertCrimson)
                                }
                            }
                        }
                    }

                    // Role-Specific Extra Content Slot (Student detailed records, marksheets, notifications, sign out)
                    extraContent?.invoke(this)

                    item { Spacer(Modifier.height(10.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ProfileTopBar(
    title: String,
    subtitle: String,
    onNavigateBack: (() -> Unit)?,
    onReplaySkeleton: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (onNavigateBack != null) {
                Surface(
                    onClick = onNavigateBack,
                    shape = CircleShape,
                    color = PureWhite,
                    border = BorderStroke(1.dp, HairlineOutline),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("user_profile_back_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
        }
        IconButton(
            onClick = onReplaySkeleton,
            modifier = Modifier.testTag("user_profile_refresh_btn")
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = "Refresh profile",
                tint = CobaltPrimary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileDoodleHeroCard(
    fullName: String,
    codeLine: String,
    departmentLine: String,
    isMentor: Boolean,
    badges: List<RoleBadgeSpec>
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_profile_hero_card"),
        shape = RoundedCornerShape(20.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, HairlineOutline),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Minimal Cobalt Academic Line-Art Banner + Procedural Micro-Doodles + Overlapping Avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                // Static generated minimal cobalt academic doodle illustration
                Image(
                    painter = painterResource(id = R.drawable.img_profile_doodle_banner_1796456872556),
                    contentDescription = "Minimal cobalt academic line-art doodle banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                )

                // Soft blend gradient into crisp white card body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    PureWhite.copy(alpha = 0.35f),
                                    PureWhite
                                )
                            )
                        )
                )

                // Procedural Cobalt Line-Art Accent Flourish (subtle curved arc + sparkle stars)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                ) {
                    val accent = if (isMentor) VerifiedEmerald else CobaltPrimary
                    // Delicate dashed arc swooping gently across upper-right
                    val arcPath = Path().apply {
                        moveTo(size.width * 0.68f, size.height * 0.14f)
                        quadraticTo(
                            size.width * 0.84f,
                            size.height * 0.42f,
                            size.width * 0.96f,
                            size.height * 0.24f
                        )
                    }
                    drawPath(
                        path = arcPath,
                        color = accent.copy(alpha = 0.25f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Minimal 4-point sparkle doodles
                    drawSparkleDoodle(
                        center = Offset(size.width * 0.16f, size.height * 0.28f),
                        radius = 7.dp.toPx(),
                        color = accent.copy(alpha = 0.55f)
                    )
                    drawSparkleDoodle(
                        center = Offset(size.width * 0.85f, size.height * 0.56f),
                        radius = 5.dp.toPx(),
                        color = CobaltPrimary.copy(alpha = 0.45f)
                    )
                }

                // Overlapping Avatar Ring with Role Verification Emblem
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = PureWhite,
                        border = BorderStroke(2.dp, if (isMentor) VerifiedEmerald.copy(alpha = 0.45f) else CobaltPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.size(84.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            InitialsAvatar(
                                fullName = fullName,
                                size = 72.dp,
                                bg = if (isMentor) VerifiedEmeraldBg else CobaltContainer,
                                fg = if (isMentor) VerifiedEmerald else CobaltPrimary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isMentor) VerifiedEmerald else CobaltPrimary,
                        border = BorderStroke(2.dp, PureWhite),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isMentor) Icons.Outlined.WorkspacePremium else Icons.Outlined.School,
                                contentDescription = if (isMentor) "Verified Mentor" else "Verified Student",
                                tint = PureWhite,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Centered Identity + Role-Based Badges
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = fullName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = codeLine,
                    style = MonoCodeStyle,
                    color = CobaltPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = departmentLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )

                if (badges.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_profile_role_badges")
                    ) {
                        badges.forEach { badge ->
                            RoleBadgePill(badge = badge)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun RoleBadgePill(badge: RoleBadgeSpec) {
    val (bg, fg) = when (badge.tone) {
        BadgeTone.COBALT -> CobaltContainer to CobaltDark
        BadgeTone.EMERALD -> VerifiedEmeraldBg to VerifiedEmerald
        BadgeTone.AMBER -> PendingAmberBg to PendingAmber
        BadgeTone.CRIMSON -> AlertCrimsonBg to AlertCrimson
        BadgeTone.NEUTRAL -> InfoIndigoBg to InfoIndigo
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = badge.icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = badge.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DepartmentResourceDoodleHeader(departmentName: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CobaltContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle cobalt vector doodle motif on the trailing edge
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .padding(end = 12.dp)
            ) {
                val startX = size.width - 52.dp.toPx()
                val cy = size.height * 0.5f
                val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                // Open book line-art doodle
                val leftPage = Path().apply {
                    moveTo(startX, cy - 8.dp.toPx())
                    quadraticTo(startX + 10.dp.toPx(), cy - 13.dp.toPx(), startX + 18.dp.toPx(), cy - 6.dp.toPx())
                    lineTo(startX + 18.dp.toPx(), cy + 10.dp.toPx())
                    quadraticTo(startX + 10.dp.toPx(), cy + 4.dp.toPx(), startX, cy + 8.dp.toPx())
                    close()
                }
                val rightPage = Path().apply {
                    moveTo(startX + 36.dp.toPx(), cy - 8.dp.toPx())
                    quadraticTo(startX + 26.dp.toPx(), cy - 13.dp.toPx(), startX + 18.dp.toPx(), cy - 6.dp.toPx())
                    lineTo(startX + 18.dp.toPx(), cy + 10.dp.toPx())
                    quadraticTo(startX + 26.dp.toPx(), cy + 4.dp.toPx(), startX + 36.dp.toPx(), cy + 8.dp.toPx())
                    close()
                }
                drawPath(leftPage, color = CobaltPrimary.copy(alpha = 0.22f), style = stroke)
                drawPath(rightPage, color = CobaltPrimary.copy(alpha = 0.22f), style = stroke)
                drawSparkleDoodle(
                    center = Offset(startX - 10.dp.toPx(), cy - 10.dp.toPx()),
                    radius = 4.dp.toPx(),
                    color = CobaltPrimary.copy(alpha = 0.35f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PureWhite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MenuBook,
                        contentDescription = null,
                        tint = CobaltPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Department Resources",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "Quick links · $departmentName",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DepartmentResourcesGrid(resources: List<DepartmentResourceLink>) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("user_profile_dept_resources_grid")
    ) {
        resources.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { link ->
                    FunctionBlockTile(
                        title = link.title,
                        subtitle = link.subtitle,
                        icon = link.icon,
                        onClick = link.onClick,
                        accent = link.accent,
                        accentBg = link.accentBg,
                        badgeLabel = link.badgeLabel,
                        badgeTone = link.badgeTone,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(link.testTag)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MentorDetailsCard(
    mentor: UserAccountEntity,
    summary: MentorSummary?,
    pendingApprovalsCount: Int
) {
    CampusCard(contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Faculty Details",
                style = MaterialTheme.typography.titleMedium,
                color = CobaltPrimary
            )
            StatusBadge(
                label = if (pendingApprovalsCount > 0) "$pendingApprovalsCount Pending" else "Up to Date",
                tone = if (pendingApprovalsCount > 0) BadgeTone.AMBER else BadgeTone.EMERALD
            )
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = HairlineOutline)
        Spacer(Modifier.height(8.dp))
        IconDetailRow(Icons.Outlined.Badge, "Faculty ID", mentor.loginId)
        IconDetailRow(Icons.Outlined.WorkspacePremium, "Designation", summary?.designation ?: "Faculty Mentor")
        IconDetailRow(Icons.Outlined.Verified, "Specialization", summary?.specialization ?: mentor.department)
        IconDetailRow(Icons.Outlined.Apartment, "Office Cabin", summary?.cabinNumber ?: "Department Faculty Wing")
        IconDetailRow(Icons.Outlined.Email, "Email ID", mentor.email)
        IconDetailRow(Icons.Outlined.Phone, "Phone", mentor.phone.ifBlank { "Not listed" })
    }
}

@Composable
private fun IconDetailRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = InkMuted, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Animated Shimmer Loading Skeleton matching the UserProfile hero, avatar, badges,
 * department quick links, and detail cards.
 */
@Composable
fun UserProfileSkeleton(
    showBackButton: Boolean = false,
    onNavigateBack: (() -> Unit)? = null
) {
    val transition = rememberInfiniteTransition(label = "profile_shimmer")
    val shimmerX by transition.animateFloat(
        initialValue = -300f,
        targetValue = 1100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "profile_shimmer_offset"
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            SubtleSurface,
            PureWhite,
            CobaltContainer.copy(alpha = 0.5f),
            SubtleSurface
        ),
        start = Offset(shimmerX - 240f, 0f),
        end = Offset(shimmerX + 240f, 180f)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("user_profile_loading_skeleton"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Bar Bone
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showBackButton && onNavigateBack != null) {
                    Surface(
                        onClick = onNavigateBack,
                        shape = CircleShape,
                        color = PureWhite,
                        border = BorderStroke(1.dp, HairlineOutline),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = InkMuted)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkeletonBone(width = 140.dp, height = 20.dp, brush = shimmerBrush)
                    SkeletonBone(width = 190.dp, height = 12.dp, brush = shimmerBrush)
                }
            }
        }

        // Hero Doodle + Avatar + Role Badges Bone
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(166.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                                .background(shimmerBrush)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(PureWhite)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(shimmerBrush)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SkeletonBone(width = 164.dp, height = 20.dp, brush = shimmerBrush)
                    Spacer(Modifier.height(6.dp))
                    SkeletonBone(width = 120.dp, height = 12.dp, brush = shimmerBrush)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonBone(width = 84.dp, height = 24.dp, cornerRadius = 999.dp, brush = shimmerBrush)
                        SkeletonBone(width = 96.dp, height = 24.dp, cornerRadius = 999.dp, brush = shimmerBrush)
                        SkeletonBone(width = 76.dp, height = 24.dp, cornerRadius = 999.dp, brush = shimmerBrush)
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }

        // Summary Strip Bone
        item {
            CampusCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    repeat(3) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SkeletonBone(width = 48.dp, height = 20.dp, brush = shimmerBrush)
                            SkeletonBone(width = 64.dp, height = 10.dp, brush = shimmerBrush)
                        }
                    }
                }
            }
        }

        // Department Quick Links 2x2 Grid Bones
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(2) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = PureWhite,
                                border = BorderStroke(1.dp, HairlineOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(116.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        SkeletonBone(width = 40.dp, height = 40.dp, cornerRadius = 12.dp, brush = shimmerBrush)
                                        SkeletonBone(width = 42.dp, height = 18.dp, cornerRadius = 999.dp, brush = shimmerBrush)
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SkeletonBone(width = 96.dp, height = 14.dp, brush = shimmerBrush)
                                        SkeletonBone(width = 78.dp, height = 11.dp, brush = shimmerBrush)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Detail Card Bone
        item {
            CampusCard(contentPadding = 16.dp) {
                SkeletonBone(width = 128.dp, height = 16.dp, brush = shimmerBrush)
                Spacer(Modifier.height(12.dp))
                repeat(4) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SkeletonBone(width = 90.dp, height = 12.dp, brush = shimmerBrush)
                        SkeletonBone(width = 132.dp, height = 12.dp, brush = shimmerBrush)
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonBone(
    width: Dp,
    height: Dp,
    brush: Brush,
    cornerRadius: Dp = 8.dp
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkleDoodle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    )
}
