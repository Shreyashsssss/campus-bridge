package com.example.ui.fees

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FeeCategories
import com.example.data.model.ScholarshipStatuses
import com.example.data.model.ScholarshipUpdateEntity
import com.example.data.model.StudentFeeItemEntity
import com.example.data.model.StudentWithMentorDetails
import com.example.ui.components.BadgeTone
import com.example.ui.components.CampusCard
import com.example.ui.components.DoodleModuleHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FunctionDoodle
import com.example.ui.components.FunctionDoodleIllustration
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonBg
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CoolAlabaster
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
import kotlin.math.roundToInt

private val CategoryTeal = Color(0xFF0D9488)
private val CategoryTealBg = Color(0xFFCCFBF1)
private val CategoryViolet = Color(0xFF7C3AED)
private val CategoryVioletBg = Color(0xFFEDE9FE)
private val CategoryOrange = Color(0xFFEA580C)
private val CategoryOrangeBg = Color(0xFFFFEDD5)

private data class FeeSlice(
    val label: String,
    val amount: Int,
    val color: Color
)

private data class CategoryVisualSpec(
    val icon: ImageVector,
    val accent: Color,
    val accentBg: Color,
    val shortTitle: String
)

private fun categoryVisualSpec(categoryKey: String): CategoryVisualSpec = when (categoryKey) {
    FeeCategories.COLLEGE -> CategoryVisualSpec(
        icon = Icons.Outlined.School,
        accent = CobaltPrimary,
        accentBg = CobaltContainer,
        shortTitle = "College Fees"
    )
    FeeCategories.BUS -> CategoryVisualSpec(
        icon = Icons.Outlined.DirectionsBus,
        accent = PendingAmber,
        accentBg = PendingAmberBg,
        shortTitle = "Bus Fees"
    )
    FeeCategories.EXAM -> CategoryVisualSpec(
        icon = Icons.Outlined.EditNote,
        accent = InfoIndigo,
        accentBg = InfoIndigoBg,
        shortTitle = "Exam Fees"
    )
    FeeCategories.LIBRARY -> CategoryVisualSpec(
        icon = Icons.Outlined.LocalLibrary,
        accent = VerifiedEmerald,
        accentBg = VerifiedEmeraldBg,
        shortTitle = "Library Fees"
    )
    FeeCategories.LAB -> CategoryVisualSpec(
        icon = Icons.Outlined.Science,
        accent = CategoryTeal,
        accentBg = CategoryTealBg,
        shortTitle = "Lab & Tech"
    )
    else -> CategoryVisualSpec(
        icon = Icons.Outlined.AccountBalance,
        accent = CategoryViolet,
        accentBg = CategoryVioletBg,
        shortTitle = "Activity & Dev"
    )
}

/**
 * Formats an integer amount in Indian Rupee grouping (e.g. 125000 -> "₹1,25,000").
 */
fun formatInr(amount: Int): String {
    val negative = amount < 0
    val digits = kotlin.math.abs(amount).toString()
    val formatted = if (digits.length <= 3) {
        digits
    } else {
        val lastThree = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        "$groupedRest,$lastThree"
    }
    return if (negative) "-₹$formatted" else "₹$formatted"
}

/**
 * Compact overview banner placed on Student & Parent Dashboards for quick access to Fees & Scholarship.
 */
@Composable
fun FeesSummaryBannerCard(
    feeItems: List<StudentFeeItemEntity>,
    scholarships: List<ScholarshipUpdateEntity>,
    isParentView: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalFees = remember(feeItems) { feeItems.sumOf { it.totalAmount } }
    val totalPaid = remember(feeItems) { feeItems.sumOf { it.paidAmount } }
    val totalScholarship = remember(feeItems) { feeItems.sumOf { it.scholarshipApplied } }
    val totalDue = remember(feeItems) { feeItems.sumOf { it.pendingAmount } }
    val settledFraction = if (totalFees > 0) {
        ((totalPaid + totalScholarship).toFloat() / totalFees.toFloat()).coerceIn(0f, 1f)
    } else 1f
    val activeScholarshipCount = scholarships.size

    CampusCard(
        onClick = onClick,
        contentPadding = 14.dp,
        borderColor = if (totalDue > 0) PendingAmber.copy(alpha = 0.55f) else VerifiedEmerald.copy(alpha = 0.45f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FunctionDoodleIllustration(
                doodle = FunctionDoodle.FEES_SCHOLARSHIP,
                contentDescription = "Fees and Scholarship",
                modifier = Modifier.size(54.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isParentView) "Child Fees & Scholarship" else "Fees & Scholarship",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    StatusBadge(
                        label = if (totalDue > 0) "DUE ${formatInr(totalDue)}" else "ALL PAID",
                        tone = if (totalDue > 0) BadgeTone.CRIMSON else BadgeTone.EMERALD
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Paid ${formatInr(totalPaid)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = VerifiedEmerald
                    )
                    if (totalScholarship > 0 || activeScholarshipCount > 0) {
                        Text(
                            text = "Scholarship ${formatInr(totalScholarship)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = InfoIndigo
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { settledFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (totalDue == 0) VerifiedEmerald else CobaltPrimary,
                    trackColor = HairlineOutline
                )
            }
        }
    }
}

/**
 * Full Fees & Scholarship Screen — strictly scoped to Student & Parent portals ONLY.
 * Includes:
 * 1. Paid / Pending Due / Scholarship summary
 * 2. Total Fees Distribution Graph (Donut Chart with Payment Split & Category Distribution toggle)
 * 3. 3x2 Fee Category Grid (College Fees, Bus Fees, Exam Fees, Library Fees, Lab & Tech, Activity & Dev)
 * 4. Interactive selected-category breakdown & receipt panel
 * 5. Scholarship Updates feed
 */
@Composable
fun FeesAndScholarshipScreen(
    student: StudentWithMentorDetails?,
    feeItems: List<StudentFeeItemEntity>,
    scholarships: List<ScholarshipUpdateEntity>,
    isParentView: Boolean,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val totalFees = remember(feeItems) { feeItems.sumOf { it.totalAmount } }
    val totalPaid = remember(feeItems) { feeItems.sumOf { it.paidAmount } }
    val totalScholarship = remember(feeItems) { feeItems.sumOf { it.scholarshipApplied } }
    val totalDue = remember(feeItems) { feeItems.sumOf { it.pendingAmount } }
    val settledPct = if (totalFees > 0) {
        (((totalPaid + totalScholarship) * 100.0) / totalFees.toDouble()).roundToInt().coerceIn(0, 100)
    } else 100

    // 0 = Payment Split (Paid / Scholarship / Due), 1 = Category Share (6 categories)
    var chartMode by remember { mutableIntStateOf(0) }
    var selectedCategoryKey by remember(feeItems) {
        mutableStateOf(
            feeItems.firstOrNull { it.pendingAmount > 0 }?.categoryKey
                ?: feeItems.firstOrNull()?.categoryKey
                ?: FeeCategories.COLLEGE
        )
    }
    val selectedCategory = remember(feeItems, selectedCategoryKey) {
        feeItems.firstOrNull { it.categoryKey == selectedCategoryKey } ?: feeItems.firstOrNull()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fees_and_scholarship_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Module Header with SVG Doodle + Optional Back Button (Student drill-in)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, HairlineOutline)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("fees_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = InkPrimary
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    DoodleModuleHeader(
                        title = "Fees & Scholarship",
                        doodle = FunctionDoodle.FEES_SCHOLARSHIP,
                        badgeLabel = if (isParentView) "PARENT FEE LEDGER" else "AY 2025–26 LEDGER",
                        badgeTone = if (totalDue > 0) BadgeTone.AMBER else BadgeTone.EMERALD
                    )
                }
            }
        }

        // Top Financial Overview Card (Total, Paid, Pending Due, Scholarship)
        item {
            CampusCard(
                contentPadding = 16.dp,
                borderColor = CobaltPrimary.copy(alpha = 0.28f),
                modifier = Modifier.testTag("fees_summary_overview_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = student?.fullName ?: "Student Fee Account",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                        Text(
                            text = if (student != null) "${student.rollNumber} · Sem ${student.semester} · AY 2025–26" else "AY 2025–26",
                            style = MonoCodeStyle,
                            color = InkMuted
                        )
                    }
                    StatusBadge(
                        label = if (totalDue == 0) "NO DUES" else "$settledPct% SETTLED",
                        tone = if (totalDue == 0) BadgeTone.EMERALD else BadgeTone.COBALT
                    )
                }

                Spacer(Modifier.height(14.dp))

                // 3 Primary KPI Chips: Paid / Pending Due / Scholarship
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeeStatPill(
                        label = "Fees Paid",
                        amount = formatInr(totalPaid),
                        accent = VerifiedEmerald,
                        container = VerifiedEmeraldBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fees_kpi_paid")
                    )
                    FeeStatPill(
                        label = "Pending Due",
                        amount = formatInr(totalDue),
                        accent = if (totalDue > 0) AlertCrimson else VerifiedEmerald,
                        container = if (totalDue > 0) AlertCrimsonBg else VerifiedEmeraldBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fees_kpi_due")
                    )
                    FeeStatPill(
                        label = "Scholarship",
                        amount = formatInr(totalScholarship),
                        accent = InfoIndigo,
                        container = InfoIndigoBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fees_kpi_scholarship")
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total Academic Year Fees",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted
                    )
                    Text(
                        text = formatInr(totalFees),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                }
            }
        }

        // Total Fees Distribution Graph Card
        item {
            val paymentSlices = remember(totalPaid, totalScholarship, totalDue) {
                listOf(
                    FeeSlice("Fees Paid", totalPaid, VerifiedEmerald),
                    FeeSlice("Scholarship", totalScholarship, InfoIndigo),
                    FeeSlice("Pending Due", totalDue, AlertCrimson)
                ).filter { it.amount > 0 }
            }
            val categorySlices = remember(feeItems) {
                feeItems.map { item ->
                    val spec = categoryVisualSpec(item.categoryKey)
                    FeeSlice(spec.shortTitle, item.totalAmount, spec.accent)
                }.filter { it.amount > 0 }
            }
            val activeSlices = if (chartMode == 0) paymentSlices else categorySlices

            CampusCard(
                contentPadding = 16.dp,
                modifier = Modifier.testTag("fees_distribution_graph_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Total Fees Distribution",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                        Text(
                            text = if (chartMode == 0) "Paid vs Scholarship vs Pending Due" else "Proportional share across 6 fee heads",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = chartMode == 0,
                        onClick = { chartMode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("fees_chart_tab_status")
                    ) {
                        Text("Payment Split", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = chartMode == 1,
                        onClick = { chartMode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("fees_chart_tab_category")
                    ) {
                        Text("By Category", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(Modifier.height(16.dp))

                FeeDistributionDonutChart(
                    slices = activeSlices,
                    totalAmount = totalFees,
                    centerHeadline = if (chartMode == 0) "$settledPct%" else formatInr(totalFees),
                    centerSubtext = if (chartMode == 0) "Settled" else "Total Fees"
                )
            }
        }

        // 3x2 Fee Categories Section Header
        item {
            SectionHeader(
                title = "Fee Categories",
                subtitle = "Tap any category to inspect paid, due & receipt details"
            )
        }

        // 3x2 Grid of 6 Specific Categories (College Fees, Bus Fees, Exam Fees, Library, Lab, Activity & Dev)
        item {
            if (feeItems.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "No Fee Ledger Found",
                    message = "Academic fee records for this student will appear once synced."
                )
            } else {
                val ordered = remember(feeItems) {
                    val rank = listOf(
                        FeeCategories.COLLEGE,
                        FeeCategories.BUS,
                        FeeCategories.EXAM,
                        FeeCategories.LIBRARY,
                        FeeCategories.LAB,
                        FeeCategories.HOSTEL_MISC
                    )
                    feeItems.sortedBy { item ->
                        rank.indexOf(item.categoryKey).let { if (it == -1) 99 else it }
                    }
                }
                val rows = ordered.chunked(3)
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("fees_category_grid_3x2")
                ) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { item ->
                                FeeCategoryGridTile(
                                    item = item,
                                    isSelected = item.categoryKey == selectedCategory?.categoryKey,
                                    onClick = { selectedCategoryKey = item.categoryKey },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("fee_category_tile_${item.categoryKey.lowercase()}")
                                )
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Interactive Selected Category Detail Card
        if (selectedCategory != null) {
            item {
                SelectedFeeCategoryDetailCard(item = selectedCategory)
            }
        }

        // Scholarship Updates Section
        item {
            val totalSanctioned = scholarships.sumOf { it.sanctionedAmount }
            val totalDisbursed = scholarships.sumOf { it.disbursedAmount }
            SectionHeader(
                title = "Scholarship Updates",
                subtitle = if (scholarships.isNotEmpty()) {
                    "Sanctioned ${formatInr(totalSanctioned)} · Disbursed ${formatInr(totalDisbursed)}"
                } else {
                    "Government & Institute scholarship status"
                }
            )
        }

        if (scholarships.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.WorkspacePremium,
                    title = "No Scholarship Applications",
                    message = "MahaDBT, NSP, and Institute merit scholarship updates will appear here."
                )
            }
        } else {
            items(scholarships, key = { it.scholarshipId }) { scholarship ->
                ScholarshipUpdateCard(scholarship = scholarship)
            }
        }
    }
}

@Composable
private fun FeeStatPill(
    label: String,
    amount: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeeDistributionDonutChart(
    slices: List<FeeSlice>,
    totalAmount: Int,
    centerHeadline: String,
    centerSubtext: String
) {
    var startAnim by remember(slices) { mutableStateOf(false) }
    LaunchedEffect(slices) { startAnim = true }
    val sweepProgress by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "donut_sweep"
    )

    val sliceTotal = remember(slices) { slices.sumOf { it.amount }.coerceAtLeast(1) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(144.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 22.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                // Background track
                drawArc(
                    color = SubtleSurface,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                var startAngle = -90f
                val gapDegrees = if (slices.size > 1) 3.5f else 0f
                slices.forEach { slice ->
                    val rawSweep = (slice.amount.toFloat() / sliceTotal.toFloat()) * 360f
                    val drawSweep = ((rawSweep - gapDegrees).coerceAtLeast(1.5f)) * sweepProgress
                    drawArc(
                        color = slice.color,
                        startAngle = startAngle,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += rawSweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerHeadline,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (centerHeadline.length > 6) 15.sp else 22.sp
                    ),
                    color = InkPrimary,
                    maxLines = 1
                )
                Text(
                    text = centerSubtext,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEach { slice ->
                val pct = ((slice.amount * 100.0) / totalAmount.coerceAtLeast(1).toDouble()).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(slice.color)
                        )
                        Text(
                            text = slice.label,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formatInr(slice.amount),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeeCategoryGridTile(
    item: StudentFeeItemEntity,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = categoryVisualSpec(item.categoryKey)
    val settledFraction = if (item.totalAmount > 0) {
        ((item.paidAmount + item.scholarshipApplied).toFloat() / item.totalAmount.toFloat()).coerceIn(0f, 1f)
    } else 1f
    val borderColor = if (isSelected) spec.accent else HairlineOutline
    val containerColor = if (isSelected) spec.accentBg.copy(alpha = 0.42f) else PureWhite

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.8.dp else 1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(spec.accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = item.categoryTitle,
                    tint = spec.accent,
                    modifier = Modifier.size(21.dp)
                )
            }

            Text(
                text = item.categoryTitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp
                ),
                color = InkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = if (item.isFullySettled) "Paid" else "Due ${formatInr(item.pendingAmount)}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                color = if (item.isFullySettled) VerifiedEmerald else AlertCrimson,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            LinearProgressIndicator(
                progress = { settledFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (item.isFullySettled) VerifiedEmerald else spec.accent,
                trackColor = HairlineOutline
            )

            Text(
                text = "of ${formatInr(item.totalAmount)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = InkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectedFeeCategoryDetailCard(item: StudentFeeItemEntity) {
    val spec = categoryVisualSpec(item.categoryKey)
    CampusCard(
        contentPadding = 16.dp,
        borderColor = spec.accent.copy(alpha = 0.45f),
        modifier = Modifier.testTag("fees_selected_category_detail")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(spec.accentBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(spec.icon, contentDescription = null, tint = spec.accent)
                }
                Column {
                    Text(
                        text = item.categoryTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Text(
                        text = item.academicYear,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
            StatusBadge(
                label = if (item.isFullySettled) "CLEARED" else "PENDING DUE",
                tone = if (item.isFullySettled) BadgeTone.EMERALD else BadgeTone.CRIMSON
            )
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = HairlineOutline)
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DetailAmountColumn(label = "Total Fee", value = formatInr(item.totalAmount), color = InkPrimary)
            DetailAmountColumn(label = "Paid", value = formatInr(item.paidAmount), color = VerifiedEmerald)
            if (item.scholarshipApplied > 0) {
                DetailAmountColumn(label = "Scholarship", value = formatInr(item.scholarshipApplied), color = InfoIndigo)
            }
            DetailAmountColumn(
                label = "Balance Due",
                value = formatInr(item.pendingAmount),
                color = if (item.pendingAmount > 0) AlertCrimson else VerifiedEmerald
            )
        }

        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CoolAlabaster,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (item.isFullySettled) Icons.Outlined.ReceiptLong else Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = if (item.isFullySettled) VerifiedEmerald else PendingAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (item.isFullySettled) {
                            "Receipt: ${item.receiptNumber.ifBlank { "Verified" }}"
                        } else {
                            "Due Date: ${item.dueDate}"
                        },
                        style = MonoCodeStyle,
                        color = InkPrimary
                    )
                }
                if (item.lastPaidDate.isNotBlank()) {
                    Text(
                        text = "Last paid ${item.lastPaidDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailAmountColumn(
    label: String,
    value: String,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Composable
private fun ScholarshipUpdateCard(scholarship: ScholarshipUpdateEntity) {
    val (statusLabel, statusTone, accentColor) = when (scholarship.status) {
        ScholarshipStatuses.DISBURSED -> Triple("DISBURSED", BadgeTone.EMERALD, VerifiedEmerald)
        ScholarshipStatuses.APPROVED -> Triple("APPROVED", BadgeTone.COBALT, CobaltPrimary)
        else -> Triple("VERIFICATION", BadgeTone.AMBER, PendingAmber)
    }

    CampusCard(
        contentPadding = 16.dp,
        borderColor = accentColor.copy(alpha = 0.35f),
        modifier = Modifier.testTag("scholarship_card_${scholarship.scholarshipId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when (scholarship.status) {
                                ScholarshipStatuses.DISBURSED -> VerifiedEmeraldBg
                                ScholarshipStatuses.APPROVED -> CobaltContainer
                                else -> PendingAmberBg
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (scholarship.status == ScholarshipStatuses.DISBURSED) {
                            Icons.Outlined.CheckCircle
                        } else {
                            Icons.Outlined.WorkspacePremium
                        },
                        contentDescription = null,
                        tint = accentColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scholarship.schemeName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary
                    )
                    Text(
                        text = scholarship.provider,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StatusBadge(label = statusLabel, tone = statusTone)
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DetailAmountColumn(
                label = "Sanctioned",
                value = formatInr(scholarship.sanctionedAmount),
                color = CobaltPrimary
            )
            DetailAmountColumn(
                label = "Disbursed",
                value = formatInr(scholarship.disbursedAmount),
                color = if (scholarship.disbursedAmount > 0) VerifiedEmerald else InkMuted
            )
            DetailAmountColumn(
                label = "Updated",
                value = scholarship.updatedDate,
                color = InkPrimary
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = scholarship.remark,
            style = MaterialTheme.typography.bodySmall,
            color = InkPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "App ID: ${scholarship.applicationNo} · ${scholarship.academicYear}",
            style = MonoCodeStyle,
            color = InkMuted
        )
    }
}
