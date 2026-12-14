package com.tracmio.app.ui.nativeapp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracmio.app.data.*
import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.TransactionEntity
import java.util.*

private fun dashboardMonthStartMillis(nowMillis: Long = System.currentTimeMillis()): Long =
    Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun dashboardMonthlyCategoryTotals(
    transactions: List<TransactionEntity>,
    monthStartMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): List<Pair<String, Long>> {
    val grouped = transactions.asSequence()
        .filter {
            it.type.equals("EXPENSE", ignoreCase = true) &&
                it.timestamp in monthStartMillis..nowMillis &&
                it.amount.isFinite() && it.amount > 0.0
        }
        .groupBy { it.category.ifBlank { "Other" } }
        .map { (category, entries) ->
            val total = entries.fold(0L) { current, tx ->
                val amount = if (tx.amountPaise > 0L) tx.amountPaise else MoneyPaise.toPaise(tx.amount)
                if (amount > Long.MAX_VALUE - current) Long.MAX_VALUE else current + amount
            }
            category to total
        }
        .sortedByDescending { it.second }
    if (grouped.size <= 4) return grouped
    val top = grouped.take(3)
    val others = grouped.drop(3).fold(0L) { current, entry ->
        if (entry.second > Long.MAX_VALUE - current) Long.MAX_VALUE else current + entry.second
    }
    return top + ("Others" to others)
}

private fun dashboardMonthlyTotalPaise(
    transactions: List<TransactionEntity>,
    type: String,
    monthStartMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): Long = transactions.asSequence()
    .filter { it.type.equals(type, ignoreCase = true) && it.timestamp in monthStartMillis..nowMillis && it.amount.isFinite() && it.amount > 0.0 }
    .fold(0L) { total, tx ->
        val amount = if (tx.amountPaise > 0L) tx.amountPaise else MoneyPaise.toPaise(tx.amount)
        if (amount > Long.MAX_VALUE - total) Long.MAX_VALUE else total + amount
    }

@Composable
fun DashboardScreen(
    state: NativeTracmioUiState,
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    viewModel: NativeTracmioViewModel,
    onQuickAdd: () -> Unit,
    onOpenTransactionReceipt: (TransactionEntity) -> Unit,
    onNavigate: (String) -> Unit,
    onQuickTransfer: () -> Unit = onQuickAdd
) {
    val curr = settings.currencySymbol
    val mask = settings.privacyMaskActive
    val stealth = settings.stealthModeActive
    val haptics = rememberTracmioHaptics()

    val pace = remember(state.accounts, state.transactions, state.budgets) {
        NativeIntelligenceCalculators.computeMonthlyPace(state.accounts, state.transactions, state.budgets)
    }
    val safeToSpend = remember(state.accounts, state.transactions) {
        NativeLedgerCalculator.computeSafeToSpend(state.accounts, state.transactions)
    }
    val monthDateFraction = remember {
        val cal = Calendar.getInstance()
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        val currentDay = cal.get(Calendar.DAY_OF_MONTH).coerceIn(1, daysInMonth)
        currentDay.toFloat() / daysInMonth.toFloat()
    }
    val borrowedTotal = remember(state.transactions) {
        MoneyPaise.toRupees(
            state.transactions.filter { it.type.equals("BORROW", true) }
                .sumOf { if (it.amountPaise > 0L) it.amountPaise else MoneyPaise.toPaise(it.amount) }
        )
    }
    val lentTotal = remember(state.transactions) {
        MoneyPaise.toRupees(
            state.transactions.filter { it.type.equals("LEND", true) }
                .sumOf { if (it.amountPaise > 0L) it.amountPaise else MoneyPaise.toPaise(it.amount) }
        )
    }
    val netWorth = remember(state.totalBalance, lentTotal, borrowedTotal) {
        MoneyPaise.toRupees(
            MoneyPaise.toPaise(state.totalBalance) + MoneyPaise.toPaise(lentTotal) - MoneyPaise.toPaise(borrowedTotal)
        )
    }

    var showAddChipDialog by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var smsPasteText by remember { mutableStateOf("") }

    val dashboardCards = remember(state.dashboardCards) {
        state.dashboardCards.ifEmpty { DEFAULT_DASHBOARD_CARDS }
    }
    val visibleCards = remember(dashboardCards) {
        dashboardCards.filter { it.visible }
    }
    val pairedDashboardCards = remember {
        setOf(
            DashboardCardId.MONTHLY_SPENDING,
            DashboardCardId.CASH_FLOW,
            DashboardCardId.MONTHLY_PACE,
            DashboardCardId.SAFE_TO_SPEND
        )
    }
    val cardRows = remember(visibleCards) {
        buildList {
            var index = 0
            while (index < visibleCards.size) {
                val current = visibleCards[index]
                val next = visibleCards.getOrNull(index + 1)
                if (current.id in pairedDashboardCards && next != null && next.id in pairedDashboardCards) {
                    add(listOf(current, next))
                    index += 2
                } else {
                    add(listOf(current))
                    index += 1
                }
            }
        }
    }
    val compactDashboard = settings.dashboardDensity == "compact"
    val monthStartMillis = remember { dashboardMonthStartMillis() }
    val monthlyIncomePaise = remember(state.transactions, monthStartMillis) {
        dashboardMonthlyTotalPaise(state.transactions, "INCOME", monthStartMillis)
    }
    val monthlyExpensePaise = remember(state.transactions, monthStartMillis) {
        dashboardMonthlyTotalPaise(state.transactions, "EXPENSE", monthStartMillis)
    }
    val monthlyCategoryTotals = remember(state.transactions, monthStartMillis) {
        dashboardMonthlyCategoryTotals(state.transactions, monthStartMillis)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("dashboard_list"),
        contentPadding = PaddingValues(
            start = if (compactDashboard) 12.dp else 16.dp,
            end = if (compactDashboard) 12.dp else 16.dp,
            top = if (compactDashboard) 4.dp else 6.dp,
            bottom = 108.dp
        ),
        verticalArrangement = Arrangement.spacedBy(if (compactDashboard) 8.dp else 12.dp)
    ) {
        // Compact Customize Row
        item(key = "dashboard_customize_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OVERVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceElevated.copy(alpha = 0.85f),
                    modifier = Modifier
                        .border(1.dp, palette.surfaceBorder, RoundedCornerShape(14.dp))
                        .clickable { showCustomizeDialog = true }
                        .testTag("dashboard_customize_button")
                ) {
                    Text(
                        text = "⚙️ Customize",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (state.hasPendingLegacyMigration) {
            item(key = "dashboard_pending_legacy_migration") {
                LiquidGlassComponents(
                    settings = settings,
                    palette = palette,
                    modifier = Modifier.testTag("dashboard_pending_legacy_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                "⚠️ Pending Legacy Vault Found",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFBBF24)
                            )
                            Text(
                                "Previous database file was retained safely. Tap Retry to import without losing records.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Button(
                            onClick = { viewModel.retryPendingLegacyMigration() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("dashboard_retry_legacy_button")
                        ) {
                            Text("↻ Retry", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        if (visibleCards.isEmpty()) {
            item(key = "dashboard_empty_customized") {
                LiquidGlassComponents(settings = settings, palette = palette) {
                    TracmioEmptyStateCard(
                        icon = Icons.Rounded.DashboardCustomize,
                        title = "Your home screen is clear",
                        subtitle = "Turn on the cards you love to craft your personal money hub.",
                        palette = palette,
                        actionLabel = "Restore Default Layout",
                        onAction = { viewModel.resetDashboardCustomization() }
                    )
                }
            }
        }

        items(cardRows, key = { row -> row.first().id.name }) { rowCards ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                rowCards.forEach { cardConfig ->
                    Box(
                        modifier = if (rowCards.size == 2) Modifier.weight(1f) else Modifier.fillMaxWidth()
                    ) {
                        when (cardConfig.id) {
                DashboardCardId.TOTAL_BALANCE -> {
                    DashboardHeroBalanceCard(
                        netWorth = netWorth,
                        monthlyIncome = MoneyPaise.toRupees(monthlyIncomePaise),
                        monthlyExpense = MoneyPaise.toRupees(monthlyExpensePaise),
                        monthlySavings = MoneyPaise.toRupees(monthlyIncomePaise - monthlyExpensePaise),
                        settings = settings,
                        palette = palette,
                        curr = curr,
                        stealth = stealth,
                        mask = mask
                    )
                }

                DashboardCardId.SAFE_TO_SPEND -> {
                    LiquidGlassComponents(
                        settings = settings,
                        palette = palette,
                        modifier = Modifier.testTag("dashboard_safe_to_spend_card")
                    ) {
                        if (compactDashboard) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("🛡️", fontSize = 15.sp)
                                    Text("SAFE TO SPEND", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                }
                                AnimatedCurrencyText(
                                    targetValue = safeToSpend.dailyAllowance,
                                    currencySymbol = curr,
                                    stealth = stealth,
                                    mask = mask,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.primary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    settings = settings,
                                    role = MoneyDisplayRole.BALANCE
                                )
                                Text("Per day · ${safeToSpend.remainingDaysInMonth} days left", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("🛡️", fontSize = 15.sp)
                                    Text(
                                        "SAFE-TO-SPEND TODAY",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textSecondary,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp
                                    )
                                }
                                Text(
                                    "${MoneyPaise.formatCurrency(safeToSpend.dailyAllowance, curr, stealth, mask)} / day",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "Spent today: ${MoneyPaise.formatCurrency(safeToSpend.spentToday, curr, stealth, mask)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    "${safeToSpend.remainingDaysInMonth}d left · Unallocated ${MoneyPaise.formatCurrency(safeToSpend.unallocatedBalance, curr, stealth, mask)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }

                DashboardCardId.MONTHLY_PACE -> {
                    DashboardMonthlyPaceCard(
                        pace = pace,
                        monthDateFraction = monthDateFraction,
                        palette = palette,
                        curr = curr,
                        stealth = stealth,
                        mask = mask,
                        onClick = { onNavigate("budgets") }
                    )
                }

                DashboardCardId.QUICK_STATS -> {
                    DashboardQuickStatsSection(
                        borrowedTotal = borrowedTotal,
                        lentTotal = lentTotal,
                        transactionCount = state.transactions.size,
                        palette = palette,
                        curr = curr,
                        stealth = stealth,
                        mask = mask,
                        onNavigate = onNavigate
                    )
                }

                DashboardCardId.MONTHLY_SPENDING -> {
                    val chartColors = listOf(
                        Color(0xFF10DCA0),
                        Color(0xFF22B8F0),
                        Color(0xFFFACC15),
                        Color(0xFFA78BFA)
                    )
                    LiquidGlassComponents(settings = settings, palette = palette, modifier = Modifier.testTag("dashboard_monthly_spending")) {
                        Text("MONTHLY SPENDING", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        AnimatedCurrencyText(
                            targetValue = MoneyPaise.toRupees(monthlyExpensePaise),
                            currencySymbol = curr,
                            stealth = stealth,
                            mask = mask,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            settings = settings,
                            role = MoneyDisplayRole.EXPENSE
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(88.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize().testTag("dashboard_monthly_spending_chart")) {
                                    val total = monthlyCategoryTotals.fold(0L) { current, entry ->
                                        if (entry.second > Long.MAX_VALUE - current) Long.MAX_VALUE else current + entry.second
                                    }
                                    if (total > 0L) {
                                        var startAngle = -90f
                                        monthlyCategoryTotals.forEachIndexed { index, entry ->
                                            val sweep = (entry.second.toDouble() / total.toDouble() * 360.0).toFloat()
                                            drawArc(
                                                color = chartColors[index % chartColors.size],
                                                startAngle = startAngle,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Butt)
                                            )
                                            startAngle += sweep
                                        }
                                    } else {
                                        drawArc(
                                            color = palette.surfaceBorder,
                                            startAngle = -90f,
                                            sweepAngle = 359f,
                                            useCenter = false,
                                            style = Stroke(width = 14.dp.toPx())
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Total", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    Text(
                                        MoneyPaise.formatCurrency(MoneyPaise.toRupees(monthlyExpensePaise), curr, stealth, mask),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (monthlyCategoryTotals.isEmpty()) {
                                    Text("Quiet month so far ✨", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                    Text("Your category mix appears here as you log expenses.", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                } else {
                                    monthlyCategoryTotals.forEachIndexed { index, entry ->
                                        val percent = if (monthlyExpensePaise > 0L) {
                                            (entry.second.toDouble() / monthlyExpensePaise.toDouble() * 100.0).toInt().coerceIn(0, 100)
                                        } else 0
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(Modifier.size(7.dp).clip(CircleShape).background(chartColors[index % chartColors.size]))
                                            Text(entry.first, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, maxLines = 1)
                                            Text("$percent%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DashboardCardId.CASH_FLOW -> {
                    val income = MoneyPaise.toRupees(monthlyIncomePaise)
                    val expense = MoneyPaise.toRupees(monthlyExpensePaise)
                    val maxFlow = maxOf(monthlyIncomePaise, monthlyExpensePaise, 1L)
                    val incomeFraction = (monthlyIncomePaise.toDouble() / maxFlow.toDouble()).toFloat().coerceIn(0f, 1f)
                    val expenseFraction = (monthlyExpensePaise.toDouble() / maxFlow.toDouble()).toFloat().coerceIn(0f, 1f)
                    LiquidGlassComponents(settings = settings, palette = palette, modifier = Modifier.testTag("dashboard_cash_flow")) {
                        Text("CASH FLOW", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                AnimatedCurrencyText(
                                    targetValue = income,
                                    currencySymbol = curr,
                                    stealth = stealth,
                                    mask = mask,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    settings = settings,
                                    role = MoneyDisplayRole.INCOME
                                )
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(64.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(38.dp)
                                            .fillMaxHeight(incomeFraction.coerceAtLeast(0.08f))
                                            .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp))
                                            .background(Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF059669))))
                                    )
                                }
                                Text("Inflow", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                AnimatedCurrencyText(
                                    targetValue = expense,
                                    currencySymbol = curr,
                                    stealth = stealth,
                                    mask = mask,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    settings = settings,
                                    role = MoneyDisplayRole.EXPENSE
                                )
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(64.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(38.dp)
                                            .fillMaxHeight(expenseFraction.coerceAtLeast(0.08f))
                                            .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp))
                                            .background(Brush.verticalGradient(listOf(Color(0xFFFB7185), Color(0xFFBE123C))))
                                    )
                                }
                                Text("Outflow", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }
                }

                DashboardCardId.QUICK_ACTIONS -> {
                    LiquidGlassComponents(settings = settings, palette = palette, modifier = Modifier.testTag("dashboard_quick_actions")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("QUICK ACTIONS", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary, fontWeight = FontWeight.ExtraBold)
                            TextButton(onClick = { onNavigate("tools_hub") }) {
                                Text("See All (${ALL_TOOLS_CATALOG.size})  ›", color = palette.primary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        val actions = listOf(
                            Triple("Add", "add", Icons.Default.Add),
                            Triple("Transfer", "transfer", Icons.Default.SwapHoriz),
                            Triple("Accounts", "accounts", Icons.Default.AccountBalance),
                            Triple("Budgets", "budgets", Icons.Default.Layers),
                            Triple("Goals", "goals", Icons.Default.TrackChanges),
                            Triple("Reports", "reports", Icons.Default.BarChart)
                        )
                        val actionColors = listOf(
                            listOf(Color(0xFF34D399), Color(0xFF047857)),
                            listOf(Color(0xFF38BDF8), Color(0xFF075985)),
                            listOf(Color(0xFFC084FC), Color(0xFF6B21A8)),
                            listOf(Color(0xFFFBBF24), Color(0xFF92400E)),
                            listOf(Color(0xFF2DD4BF), Color(0xFF0F766E)),
                            listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            actions.forEachIndexed { index, (label, route, icon) ->
                                val actionInteraction = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactilePressScale(actionInteraction, pressedScale = 0.90f)
                                        .testTag("dashboard_action_$route"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.clickable(interactionSource = actionInteraction, indication = null) {
                                            haptics.tap()
                                            when (route) {
                                                "add" -> onQuickAdd()
                                                "transfer" -> onQuickTransfer()
                                                else -> onNavigate(route)
                                            }
                                        }.testTag("dashboard_action_${route}_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (settings.liquidGlass.icons) {
                                            TracmioIconBadge(
                                                iconId = route,
                                                settings = settings,
                                                accent = actionColors[index].first(),
                                                sizeDp = 42.dp,
                                                contentDescription = label
                                            )
                                        } else {
                                            GlassBadge3D(
                                                icon = icon,
                                                accent = actionColors[index].first(),
                                                sizeDp = 42.dp,
                                                contentDescription = label
                                            )
                                        }
                                    }
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                DashboardCardId.SAVINGS_GOALS -> {
                    val goals = state.goals.take(2)
                    LiquidGlassComponents(settings = settings, palette = palette, modifier = Modifier.testTag("dashboard_savings_goals")) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("SAVINGS GOALS", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary, fontWeight = FontWeight.ExtraBold)
                            TextButton(onClick = { onNavigate("goals") }) { Text("View all →", color = palette.primary) }
                        }
                        if (goals.isEmpty()) {
                            TracmioEmptyStateCard(
                                icon = Icons.Rounded.Flag,
                                title = "Give your savings a name",
                                subtitle = "Pick a dream trip, gadget, or rainy-day fund and watch it grow.",
                                palette = palette,
                                accent = Color(0xFF34D399),
                                actionLabel = "Start a Goal",
                                onAction = { onNavigate("goals") },
                                compact = true
                            )
                        } else {
                            goals.forEach { goal ->
                                val targetPaise = if (goal.targetPaise > 0L) goal.targetPaise else MoneyPaise.toPaise(goal.targetAmount.coerceAtLeast(0.0))
                                val currentPaise = if (goal.currentPaise > 0L) goal.currentPaise else MoneyPaise.toPaise(goal.currentAmount.coerceAtLeast(0.0))
                                val progress = if (targetPaise > 0L) (currentPaise.toDouble() / targetPaise.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(goal.title.ifBlank { goal.name }, color = palette.textPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text("${(progress * 100).toInt()}%", color = palette.primary, fontWeight = FontWeight.Bold)
                                    }
                                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = palette.primary, trackColor = palette.surfaceBorder)
                                    Text(
                                        "${MoneyPaise.formatCurrency(MoneyPaise.toRupees(currentPaise), curr, stealth, mask)} of ${MoneyPaise.formatCurrency(MoneyPaise.toRupees(targetPaise), curr, stealth, mask)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                DashboardCardId.UPCOMING_BILLS -> {
                    val upcoming = remember(state.subscriptions) {
                        state.subscriptions.filter { it.isActive }.sortedBy { it.nextDueDateMillis }.take(2)
                    }
                    val pendingReminders = state.reminders.count { !it.isCompleted }
                    LiquidGlassComponents(settings = settings, palette = palette, modifier = Modifier.testTag("dashboard_upcoming_bills")) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("UPCOMING BILLS", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary, fontWeight = FontWeight.ExtraBold)
                            TextButton(onClick = { onNavigate("subscriptions") }) { Text("Manage →", color = palette.primary) }
                        }
                        if (upcoming.isEmpty() && pendingReminders == 0) {
                            TracmioEmptyStateCard(
                                icon = Icons.Rounded.CheckCircleOutline,
                                title = "You're all caught up",
                                subtitle = "No bills or reminders due right now. Enjoy the peace of mind.",
                                palette = palette,
                                accent = Color(0xFF38BDF8),
                                actionLabel = "Add a Bill",
                                onAction = { onNavigate("subscriptions") },
                                compact = true
                            )
                        } else {
                            upcoming.forEach { bill ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(bill.name, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(MoneyPaise.formatCurrency(bill.amount, curr, stealth, mask), color = palette.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (pendingReminders > 0) {
                                Text("$pendingReminders pending reminder${if (pendingReminders == 1) "" else "s"}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }
                }

                DashboardCardId.RECENT_TRANSACTIONS -> {
                    val recentTxns = remember(state.transactions) {
                        state.transactions.sortedByDescending { it.timestamp }.take(5)
                    }
                    LiquidGlassComponents(settings = settings, palette = palette, modifier = Modifier.testTag("dashboard_recent_transactions")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🧾 RECENT TRANSACTIONS", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                            Text(
                                "See All →",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.clickable { onNavigate("transactions") }.testTag("dashboard_see_all_transactions")
                            )
                        }
                        if (recentTxns.isEmpty()) {
                            TracmioEmptyStateCard(
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                title = "Ready for your first entry",
                                subtitle = "Tap below or use a 1-Tap chip to log a spend in seconds.",
                                palette = palette,
                                actionLabel = "+ Log Now",
                                onAction = onQuickAdd,
                                compact = true
                            )
                        } else {
                            recentTxns.forEachIndexed { idx, tx ->
                                val isInc = tx.type.equals("INCOME", true) || tx.type.equals("TRANSFER_IN", true) || tx.type.equals("BORROW", true)
                                StaggeredRowEntrance(index = idx) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.surfaceElevated.copy(alpha = 0.55f))
                                            .clickable { onOpenTransactionReceipt(tx) }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tx.category, fontWeight = FontWeight.Bold, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                            if (tx.note.isNotBlank()) {
                                                Text(tx.note, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                                            }
                                        }
                                        Text(
                                            (if (isInc) "+" else "-") + MoneyPaise.formatCurrency(tx.amount, curr, stealth, mask),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isInc) Color(0xFF34D399) else Color(0xFFFB7185)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                DashboardCardId.ACCOUNTS_STRIP -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.testTag("dashboard_accounts_strip")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ACCOUNTS & WALLETS",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = "Manage →",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.clickable { onNavigate("accounts") }
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.accounts, key = { it.id }) { acc ->
                                val accBal = remember(acc, state.transactions) {
                                    FinancialCalculator.balance(acc, state.transactions)
                                }
                                val accIcon = when {
                                    acc.accountType.equals("Cash", true) -> Icons.Default.Payments
                                    acc.accountType.equals("Credit Card", true) -> Icons.Default.CreditCard
                                    acc.accountType.equals("Wallet", true) -> Icons.Default.AccountBalanceWallet
                                    else -> Icons.Default.AccountBalance
                                }
                                val accAccent = when {
                                    acc.accountType.equals("Cash", true) -> Color(0xFF34D399)
                                    acc.accountType.equals("Credit Card", true) -> Color(0xFFFB7185)
                                    acc.accountType.equals("Wallet", true) -> Color(0xFFA855F7)
                                    else -> palette.primary
                                }
                                GlassCard(
                                    settings = settings,
                                    shape = RoundedCornerShape(20.dp),
                                    onClick = { onNavigate("accounts") },
                                    modifier = Modifier.width(160.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            GlassBadge3D(
                                                icon = accIcon,
                                                accent = accAccent,
                                                sizeDp = 28.dp,
                                                contentDescription = acc.accountType
                                            )
                                            Text(
                                                text = acc.accountType.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.primary,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = acc.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = MoneyPaise.formatCurrency(accBal, curr, stealth, mask),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (accBal >= 0) palette.textPrimary else Color(0xFFFB7185),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            item {
                                GlassCard(
                                    settings = settings,
                                    shape = RoundedCornerShape(20.dp),
                                    borderColor = palette.primary.copy(alpha = 0.55f),
                                    onClick = { onNavigate("accounts") },
                                    modifier = Modifier.width(110.dp).height(94.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(10.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("+", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = palette.primary)
                                        Text("Accounts", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                DashboardCardId.QUICK_SPEND_CHIPS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("⚡", fontSize = 18.sp)
                                Text(
                                    "1-TAP QUICK SPEND",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary,
                                    letterSpacing = 0.8.sp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.primary.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .border(1.dp, palette.primary, RoundedCornerShape(16.dp))
                                    .clickable { showAddChipDialog = true }
                                    .testTag("add_quick_chip_button")
                            ) {
                                Text(
                                    "+ Chip",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.quickSpendChips, key = { it.id }) { chip ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(palette.surface.copy(alpha = 0.9f))
                                        .border(1.2.dp, palette.primary.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                                        .clickable { viewModel.executeQuickSpendChip(chip) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("quick_chip_${chip.id}")
                                ) {
                                    Text(chip.emoji)
                                    Text(chip.title, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                    Text("$curr${chip.amount.toInt()}", fontWeight = FontWeight.ExtraBold, color = palette.primary)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFB7185).copy(alpha = 0.25f))
                                            .clickable { viewModel.deleteQuickSpendChip(chip) }
                                    ) {
                                        Text("×", color = Color(0xFFFB7185), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                DashboardCardId.QUICK_INTELLIGENCE -> {
                    val runwaySummary = remember(state.accounts, state.transactions) {
                        NativeLedgerCalculator.computeEmergencyRunway(state.accounts, state.transactions, 3)
                    }
                    val streakDays = remember(state.transactions) {
                        NativeIntelligenceCalculators.computeNoSpendStreakDays(state.transactions)
                    }
                    val activeGoalsCount = state.goals.size
                    val activeSubsCount = state.subscriptions.size

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassCard(
                                settings = settings,
                                onClick = { onNavigate("runway") },
                                modifier = Modifier.weight(1f).fillMaxHeight().testTag("dashboard_quick_runway")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("🛟 Emergency Runway", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${"%.1f".format(runwaySummary.months)} mos",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.primary
                                    )
                                    Text(
                                        if (runwaySummary.months >= 6.0) "Fortress Ready" else "3-mo rolling avg",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            GlassCard(
                                settings = settings,
                                onClick = { onNavigate("goals") },
                                modifier = Modifier.weight(1f).fillMaxHeight().testTag("dashboard_quick_goals")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("🎯 Savings Goals", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.Bold)
                                    Text(
                                        "$activeGoalsCount Active",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF34D399)
                                    )
                                    Text(
                                        if (settings.roundUpEnabled) "🪙 Round-Up Jar ON" else "Tap to manage goals",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassCard(
                                settings = settings,
                                onClick = { onNavigate("subscriptions") },
                                modifier = Modifier.weight(1f).fillMaxHeight().testTag("dashboard_quick_subscriptions")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("🔁 Subscriptions & SIM", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.Bold)
                                    Text(
                                        "$activeSubsCount Tracked",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFA855F7)
                                    )
                                    Text("Recurring & 28/84d SIM", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                            }
                            GlassCard(
                                settings = settings,
                                onClick = { onNavigate("calendar") },
                                modifier = Modifier.weight(1f).fillMaxHeight().testTag("dashboard_quick_streak")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("🔥 No-Spend Streak", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, fontWeight = FontWeight.Bold)
                                    Text(
                                        "$streakDays Days",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFBBF24)
                                    )
                                    Text(
                                        if (streakDays >= 7) "🔥 7d+ Streak" else "Zero-spend days",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                DashboardCardId.SMS_QUICK_LOG -> {
                    LiquidGlassComponents(settings = settings, palette = palette, modifier = Modifier.testTag("dashboard_sms_quick_log")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("📩", fontSize = 16.sp)
                                Column {
                                    Text("PASTE UPI / BANK ALERT QUICK-LOG", style = MaterialTheme.typography.labelMedium, color = palette.primary, fontWeight = FontWeight.ExtraBold)
                                    Text("100% offline parser · Zero SMS permission required", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = smsPasteText,
                                onValueChange = { smsPasteText = it },
                                label = { Text("Paste e.g. 'Rs. 240 debited via UPI to Swiggy'") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("sms_paste_input")
                            )
                            Button(
                                onClick = {
                                    if (viewModel.parseAndLogSmsAlert(smsPasteText)) {
                                        smsPasteText = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("sms_parse_button")
                            ) {
                                Text("⚡ Log", color = palette.background, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                        }
                    }
                }
            }
        }
    }
    }

    if (showCustomizeDialog) {
        CustomizeDashboardDialog(
            cards = dashboardCards,
            palette = palette,
            onSave = { updated -> viewModel.commitDashboardCustomization(updated) },
            onDismiss = { showCustomizeDialog = false },
            dashboardDensity = settings.dashboardDensity,
            onDensitySave = { density -> viewModel.updateSettings { it.copy(dashboardDensity = density) } }
        )
    }

    if (showAddChipDialog) {
        var emoji by remember { mutableStateOf("🍔") }
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddChipDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("⚡ Add 1-Tap Quick Spend Chip", fontWeight = FontWeight.ExtraBold, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = emoji, onValueChange = { emoji = it }, label = { Text("Emoji") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Label (e.g. Metro, Snacks)") }, singleLine = true)
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount ($curr)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amt > 0.0) {
                            viewModel.addQuickSpendChip(emoji.ifBlank { "⚡" }, title.trim(), amt)
                            showAddChipDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) { Text("Save Chip", color = palette.background, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddChipDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }
}

@Composable
private fun DashboardHeroBalanceCard(
    netWorth: Double,
    monthlyIncome: Double,
    monthlyExpense: Double,
    monthlySavings: Double,
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    curr: String,
    stealth: Boolean,
    mask: Boolean
) {
    val heroCorner = settings.cardRadiusPx.coerceIn(14, 32).dp
    val heroShape = RoundedCornerShape(heroCorner)
    val heroLiquid = settings.liquidGlass.enabled && settings.liquidGlass.dashboardCards
    val heroAlpha = if (heroLiquid) (settings.liquidGlass.tintOpacity / 100f).coerceIn(0.45f, 0.96f) else 0.92f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = heroShape,
                ambientColor = palette.primary.copy(alpha = 0.25f),
                spotColor = palette.secondary.copy(alpha = 0.30f)
            )
            .clip(heroShape)
            .background(
                Brush.linearGradient(
                    if (palette.isLight) listOf(palette.surfaceElevated.copy(alpha = heroAlpha), palette.surface.copy(alpha = heroAlpha))
                    else if (heroLiquid) listOf(palette.surfaceElevated.copy(alpha = heroAlpha), palette.backgroundMid.copy(alpha = heroAlpha))
                    else listOf(Color(0xE9103A36), Color(0xE9072029), Color(0xE90B3B32))
                )
            )
            .border(
                width = settings.cardBorderWidthPx.coerceIn(0.8f, 3.0f).dp,
                brush = Brush.linearGradient(
                    if (palette.isLight) {
                        listOf(palette.primary.copy(alpha = 0.65f), palette.secondary.copy(alpha = 0.45f))
                    } else {
                        listOf(Color(0xE67DF5D4), Color(0x887DF5FF), Color(0xCC10B981))
                    }
                ),
                shape = heroShape
            )
            .testTag("dashboard_hero_balance_card")
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "NET WORTH",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp
            )
            if (!settings.personalPhoto.localPath.isNullOrBlank() && settings.personalPhoto.showInNetWorthCard) {
                PersonalPhotoAvatar(
                    photo = settings.personalPhoto,
                    sizeDp = 30.dp,
                    accent = palette.primary,
                    contentDescription = "Personal photo avatar"
                )
            }
        }
        AnimatedCurrencyText(
            targetValue = netWorth,
            currencySymbol = curr,
            stealth = stealth,
            mask = mask,
            style = MaterialTheme.typography.displaySmall,
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary,
            settings = settings,
            role = MoneyDisplayRole.NET_WORTH,
            modifier = Modifier.testTag("dashboard_net_worth_value")
        )
        HorizontalDivider(color = palette.surfaceBorder.copy(alpha = 0.75f), thickness = 1.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (settings.liquidGlass.icons) {
                    TracmioIconBadge("income", settings, Color(0xFF34D399), sizeDp = 26.dp, contentDescription = "Income")
                } else {
                    GlassBadge3D(Icons.Default.ArrowDownward, Color(0xFF34D399), 26.dp, "Income")
                }
                Text("Income", modifier = Modifier.testTag("dashboard_hero_income_label"), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                AnimatedCurrencyText(
                    targetValue = monthlyIncome,
                    currencySymbol = curr,
                    stealth = stealth,
                    mask = mask,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    settings = settings,
                    role = MoneyDisplayRole.INCOME,
                    modifier = Modifier.testTag("dashboard_hero_income_value")
                )
            }
            Box(Modifier.width(1.dp).height(42.dp).background(palette.surfaceBorder))
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (settings.liquidGlass.icons) {
                    TracmioIconBadge("expense", settings, Color(0xFFFB7185), sizeDp = 26.dp, contentDescription = "Expenses")
                } else {
                    GlassBadge3D(Icons.Default.ArrowUpward, Color(0xFFFB7185), 26.dp, "Expenses")
                }
                Text("Expenses", modifier = Modifier.testTag("dashboard_hero_expenses_label"), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                AnimatedCurrencyText(
                    targetValue = monthlyExpense,
                    currencySymbol = curr,
                    stealth = stealth,
                    mask = mask,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    settings = settings,
                    role = MoneyDisplayRole.EXPENSE,
                    modifier = Modifier.testTag("dashboard_hero_expense_value")
                )
            }
            Box(Modifier.width(1.dp).height(42.dp).background(palette.surfaceBorder))
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (settings.liquidGlass.icons) {
                    TracmioIconBadge("goals", settings, Color(0xFF38BDF8), sizeDp = 26.dp, contentDescription = "Savings")
                } else {
                    GlassBadge3D(Icons.Default.AccountBalanceWallet, Color(0xFF38BDF8), 26.dp, "Savings")
                }
                Text("Savings", modifier = Modifier.testTag("dashboard_hero_savings_label"), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                AnimatedCurrencyText(
                    targetValue = monthlySavings,
                    currencySymbol = curr,
                    stealth = stealth,
                    mask = mask,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (monthlySavings >= 0.0) Color(0xFF34D399) else Color(0xFFFB7185),
                    maxLines = 1,
                    settings = settings,
                    role = MoneyDisplayRole.SAVINGS,
                    modifier = Modifier.testTag("dashboard_hero_savings_value")
                )
            }
        }
    }
}

@Composable
private fun DashboardMonthlyPaceCard(
    pace: NativeIntelligenceCalculators.MonthlyPaceResult,
    monthDateFraction: Float,
    palette: ThemePalette,
    curr: String,
    stealth: Boolean,
    mask: Boolean,
    onClick: () -> Unit
) {
    val paceShape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(paceShape)
            .background(
                Brush.linearGradient(
                    if (palette.isLight) listOf(palette.surfaceElevated, palette.surface)
                    else listOf(Color(0xCC122936), Color(0xD90A1824))
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    if (palette.isLight) listOf(palette.primary.copy(alpha = 0.4f), palette.surfaceBorder)
                    else listOf(Color(0x557DF5FF), Color(0x28FFFFFF), Color(0x44A855F7))
                ),
                shape = paceShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("dashboard_monthly_pace_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassBadge3D(
                        icon = Icons.Outlined.Schedule,
                        accent = palette.primary,
                        sizeDp = 28.dp,
                        contentDescription = "Monthly Pace"
                    )
                    Text(
                        text = "MONTHLY PACE",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary.copy(alpha = 0.85f),
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (pace.isOnTrack) Color(0xCC064E3B) else Color(0xCC78350F),
                    modifier = Modifier.border(
                        1.1.dp,
                        if (pace.isOnTrack) Color(0xFF10B981) else Color(0xFFF59E0B),
                        RoundedCornerShape(999.dp)
                    )
                ) {
                    Text(
                        text = if (pace.isOnTrack) "● On Track" else "● Overpace",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pace.isOnTrack) Color(0xFF34D399) else Color(0xFFFBBF24),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            val spentFraction = (pace.spentSoFar / pace.totalBudget.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
            MonthlyPaceNeedleTrack(
                spentFraction = spentFraction,
                expectedFraction = monthDateFraction,
                isOnTrack = pace.isOnTrack,
                primary = palette.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${pace.remainingDays} days left in month",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "${MoneyPaise.formatCurrency(pace.dailySafeLimit, curr, stealth, mask)}/day safe limit",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DashboardQuickStatsSection(
    borrowedTotal: Double,
    lentTotal: Double,
    transactionCount: Int,
    palette: ThemePalette,
    curr: String,
    stealth: Boolean,
    mask: Boolean,
    onNavigate: (String) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("dashboard_quick_stats_section")
    ) {
        Text(
            text = "QUICK STATS",
            style = MaterialTheme.typography.labelLarge,
            color = palette.textPrimary,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.2.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickStatGlassCard(
                iconType = QuickStatIconType.BORROWED,
                valueText = MoneyPaise.formatCurrency(borrowedTotal, curr, stealth, mask),
                label = "Borrowed",
                valueColor = palette.textPrimary,
                palette = palette,
                animatedAmount = borrowedTotal,
                currencySymbol = curr,
                stealth = stealth,
                mask = mask,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("quick_stat_borrowed"),
                onClick = { onNavigate("people") }
            )
            QuickStatGlassCard(
                iconType = QuickStatIconType.LENT,
                valueText = MoneyPaise.formatCurrency(lentTotal, curr, stealth, mask),
                label = "Lent",
                valueColor = palette.textPrimary,
                palette = palette,
                animatedAmount = lentTotal,
                currencySymbol = curr,
                stealth = stealth,
                mask = mask,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("quick_stat_lent"),
                onClick = { onNavigate("people") }
            )
        }
        QuickStatGlassCard(
            iconType = QuickStatIconType.TRANSACTIONS,
            valueText = transactionCount.toString(),
            label = "Transactions",
            valueColor = palette.textPrimary,
            palette = palette,
            modifier = Modifier.fillMaxWidth().testTag("quick_stat_transactions"),
            onClick = { onNavigate("transactions") }
        )
    }
}

@Composable
fun AccountsScreen(
    state: NativeTracmioUiState,
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    viewModel: NativeTracmioViewModel,
    hostCallbacks: NativeHostCallbacks? = null,
    onQuickAddForAccount: ((Long, String) -> Unit)? = null,
    onOpenTransactionReceipt: ((TransactionEntity) -> Unit)? = null
) {
    val curr = settings.currencySymbol
    val mask = settings.privacyMaskActive
    val stealth = settings.stealthModeActive

    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showCreateAccount by remember { mutableStateOf(false) }
    var allocatingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var cashCountingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var reconcilingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var quickActionAccount by remember { mutableStateOf<Pair<AccountEntity, Boolean>?>(null) }
    var transferringFromAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var detailsAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var statementExportAccount by remember { mutableStateOf<AccountEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("accounts_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Accounts & Wallets",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.accounts.size > 1) {
                            OutlinedButton(
                                onClick = { transferringFromAccount = state.accounts.firstOrNull() },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("accounts_quick_transfer_button")
                            ) {
                                Text("⇄ Transfer", color = palette.primary, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }
                        Button(
                            onClick = { showCreateAccount = true },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("accounts_add_button")
                        ) {
                            Text("+ Add", color = palette.background, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // 1-Tap ATM Withdrawal (Bank -> Cash) Card
            item {
                LiquidGlassComponents(settings = settings, palette = palette) {
                    Text("🏧 1-Tap ATM Withdrawal (Bank → Cash)", fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                    Text("Instant atomic transfer from primary Bank to Cash Wallet", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(500.0, 1000.0, 2000.0).forEach { amt ->
                            Button(
                                onClick = { viewModel.performAtmWithdrawal(amt) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceElevated),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("$curr${amt.toInt()}", color = palette.primary, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            items(state.accounts, key = { it.id }) { acc ->
                val computedBalance = FinancialCalculator.balance(acc, state.transactions)
                val allocations = remember(acc.allocationsJson) {
                    NativeLedgerCalculator.parseAllocations(acc.allocationsJson)
                }
                val allocatedSum = allocations.sumOf { it.allocatedAmount }
                val unallocated = (computedBalance - allocatedSum).coerceAtLeast(0.0)
                val isCreditCard = acc.accountType.equals("Credit Card", true)
                val ccUtilization = if (isCreditCard && acc.creditLimit > 0.0) (computedBalance / acc.creditLimit) * 100.0 else 0.0

                LiquidGlassComponents(
                    settings = settings,
                    palette = palette,
                    modifier = Modifier
                        .clickable { detailsAccount = acc }
                        .testTag("account_card_${acc.id}")
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(acc.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                                Surface(shape = RoundedCornerShape(8.dp), color = palette.surfaceElevated) {
                                    Text(acc.accountType, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                }
                            }
                            if (isCreditCard) {
                                Text(
                                    "Stmt Day ${acc.statementDay} · Due Day ${acc.dueDay} · Limit $curr${"%,.0f".format(acc.creditLimit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Text(
                            MoneyPaise.formatCurrency(computedBalance, curr, stealth, mask),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.primary
                        )
                    }

                    if (isCreditCard && ccUtilization > 30.0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF78350F).copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFFBBF24), RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                "⚠️ >30% Credit Utilization (${"%.1f".format(ccUtilization)}%) — Pay early to protect credit score!",
                                modifier = Modifier.padding(8.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFBBF24),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (allocations.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            allocations.forEach { a ->
                                Surface(shape = RoundedCornerShape(10.dp), color = palette.surfaceElevated) {
                                    Text(
                                        "${a.category} · $curr${"%,.0f".format(a.allocatedAmount)}",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = palette.surface) {
                                Text(
                                    "Unallocated · $curr${"%,.0f".format(unallocated)}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { detailsAccount = acc }, shape = RoundedCornerShape(12.dp)) {
                            Text("📄 Details", color = palette.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { statementExportAccount = acc }, shape = RoundedCornerShape(12.dp)) {
                            Text("📥 Statement", color = palette.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { quickActionAccount = acc to true }, shape = RoundedCornerShape(12.dp)) {
                            Text("＋ Deposit", color = Color(0xFF34D399), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { quickActionAccount = acc to false }, shape = RoundedCornerShape(12.dp)) {
                            Text("－ Withdraw", color = Color(0xFFFB7185), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        if (state.accounts.size > 1) {
                            OutlinedButton(onClick = { transferringFromAccount = acc }, shape = RoundedCornerShape(12.dp)) {
                                Text("⇄ Transfer", color = palette.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(onClick = { allocatingAccount = acc }, shape = RoundedCornerShape(12.dp)) {
                            Text("📂 Allocate", color = palette.primary, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { reconcilingAccount = acc }, shape = RoundedCornerShape(12.dp)) {
                            Text("⚖️ Reconcile", color = palette.textPrimary, style = MaterialTheme.typography.labelSmall)
                        }
                        if (acc.accountType.equals("Cash", true) || acc.accountType.equals("Wallet", true)) {
                            OutlinedButton(onClick = { cashCountingAccount = acc }, shape = RoundedCornerShape(12.dp)) {
                                Text("💵 Cash Count", color = palette.primary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        OutlinedButton(onClick = { editingAccount = acc }, shape = RoundedCornerShape(12.dp)) {
                            Text("✏️ Edit", color = palette.textSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (state.archivedAccounts.isNotEmpty()) {
                item(key = "archived_accounts_section") {
                    LiquidGlassComponents(
                        settings = settings,
                        palette = palette,
                        modifier = Modifier.testTag("archived_accounts_section")
                    ) {
                        Text(
                            "📦 Archived Accounts (${state.archivedAccounts.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Text(
                            "Archived accounts preserve all historical transactions and transfers while staying hidden from active selectors.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        state.archivedAccounts.forEach { archAcc ->
                            val histBalance = remember(archAcc, state.transactions) {
                                FinancialCalculator.balance(archAcc, state.transactions)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceElevated.copy(alpha = 0.65f))
                                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("archived_account_row_${archAcc.id}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${archAcc.name} (${archAcc.accountType})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        "Historical balance: ${MoneyPaise.formatCurrency(histBalance, curr, stealth, mask)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.restoreArchivedAccount(archAcc) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("account_restore_button_${archAcc.id}")
                                ) {
                                    Text("↺ Restore", color = palette.primary, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        detailsAccount?.let { selectedAcc ->
            val liveAcc = state.accounts.firstOrNull { it.id == selectedAcc.id } ?: selectedAcc
            AccountDetailsSheet(
                account = liveAcc,
                allAccounts = state.accounts,
                allTransactions = state.transactions,
                settings = settings,
                palette = palette,
                onDismiss = { detailsAccount = null },
                onEdit = { editingAccount = liveAcc },
                onAddTransaction = onQuickAddForAccount?.let { cb ->
                    {
                        detailsAccount = null
                        cb(liveAcc.id, "EXPENSE")
                    }
                },
                onDeposit = { quickActionAccount = liveAcc to true },
                onWithdraw = { quickActionAccount = liveAcc to false },
                onTransfer = if (state.accounts.size > 1) {
                    { transferringFromAccount = liveAcc }
                } else null,
                onReconcile = { reconcilingAccount = liveAcc },
                onCashCount = if (liveAcc.accountType.equals("Cash", true) || liveAcc.accountType.equals("Wallet", true)) {
                    { cashCountingAccount = liveAcc }
                } else null,
                onExportStatement = { statementExportAccount = liveAcc },
                onOpenTransactionReceipt = onOpenTransactionReceipt
            )
        }

        statementExportAccount?.let { scopedAcc ->
            ExportTransactionsSheet(
                title = "${scopedAcc.name} Statement",
                accounts = state.accounts,
                allTransactions = state.transactions,
                scopedAccount = scopedAcc,
                currencySymbol = curr,
                palette = palette,
                hostCallbacks = hostCallbacks,
                onDismiss = { statementExportAccount = null }
            )
        }
        if (showCreateAccount || editingAccount != null) {
            val currentEditing = editingAccount
            AccountEditDialog(
                initialAccount = currentEditing,
                palette = palette,
                onDismiss = {
                    showCreateAccount = false
                    editingAccount = null
                },
                onDelete = if (currentEditing != null && state.accounts.size > 1) {
                    {
                        viewModel.archiveAccount(currentEditing)
                        if (detailsAccount?.id == currentEditing.id) detailsAccount = null
                        showCreateAccount = false
                        editingAccount = null
                    }
                } else null,
                onSave = { name, type, bal, limit, stmt, due ->
                    viewModel.saveAccount(currentEditing?.id, name, type, bal, limit, stmt, due)
                    showCreateAccount = false
                    editingAccount = null
                }
            )
        }
    }

    quickActionAccount?.let { (acc, isDeposit) ->
        var amtText by remember { mutableStateOf("") }
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { quickActionAccount = null },
            containerColor = palette.surfaceElevated,
            title = {
                Text(
                    if (isDeposit) "＋ Quick Deposit to ${acc.name}" else "－ Quick Withdraw from ${acc.name}",
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amtText, onValueChange = { amtText = it }, label = { Text("Amount ($curr)") }, singleLine = true)
                    OutlinedTextField(value = noteText, onValueChange = { noteText = it }, label = { Text("Note (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amtText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            viewModel.quickAccountDepositOrWithdraw(acc.id, isDeposit, amt, noteText)
                            quickActionAccount = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) { Text(if (isDeposit) "Deposit" else "Withdraw", color = palette.background, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { quickActionAccount = null }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    transferringFromAccount?.let { fromAcc ->
        var sourceId by remember(fromAcc.id) { mutableLongStateOf(fromAcc.id) }
        val destinations = state.accounts.filter { it.id != sourceId }
        var targetId by remember(sourceId, destinations) { mutableLongStateOf(destinations.firstOrNull()?.id ?: 0L) }
        var amtText by remember { mutableStateOf("") }
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { transferringFromAccount = null },
            containerColor = palette.surfaceElevated,
            title = { Text("⇄ Transfer Money", fontWeight = FontWeight.ExtraBold, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("From Account:", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.accounts.forEach { src ->
                            val sel = src.id == sourceId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) palette.primary.copy(alpha = 0.22f) else palette.surface)
                                    .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(10.dp))
                                    .clickable { sourceId = src.id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(src.name, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text("To Destination Account:", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        destinations.forEach { dest ->
                            val sel = dest.id == targetId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) palette.primary.copy(alpha = 0.22f) else palette.surface)
                                    .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(10.dp))
                                    .clickable { targetId = dest.id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(dest.name, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    OutlinedTextField(value = amtText, onValueChange = { amtText = it }, label = { Text("Amount ($curr)") }, singleLine = true)
                    OutlinedTextField(value = noteText, onValueChange = { noteText = it }, label = { Text("Note (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amtText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0 && targetId != 0L && sourceId != targetId) {
                            viewModel.transferFunds(sourceId, targetId, amt, noteText.ifBlank { "Account Transfer" })
                            transferringFromAccount = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) { Text("Transfer", color = palette.background, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { transferringFromAccount = null }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    allocatingAccount?.let { acc ->
        AccountAllocationDialog(
            account = acc,
            palette = palette,
            currencySymbol = curr,
            liveBalance = FinancialCalculator.balance(acc, state.transactions),
            onDismiss = { allocatingAccount = null },
            onSaveAllocations = { list ->
                viewModel.updateAccountAllocations(acc, list)
                allocatingAccount = null
            }
        )
    }

    cashCountingAccount?.let { acc ->
        CashCountDenominationDialog(
            account = acc,
            palette = palette,
            currencySymbol = curr,
            onDismiss = { cashCountingAccount = null },
            onApplyReconcile = { _, note, lines ->
                viewModel.applyCashDenominationCount(lines, note, acc.id)
                cashCountingAccount = null
            }
        )
    }

    reconcilingAccount?.let { acc ->
        var actualBalText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reconcilingAccount = null },
            containerColor = palette.surfaceElevated,
            title = { Text("⚖️ Reconcile ${acc.name}", fontWeight = FontWeight.ExtraBold, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter actual current balance to auto-log a Balance Adjustment:", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    OutlinedTextField(
                        value = actualBalText,
                        onValueChange = { actualBalText = it },
                        label = { Text("Actual Balance ($curr)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = actualBalText.toDoubleOrNull()
                        if (target != null) {
                            viewModel.reconcileAccountBalance(acc, target)
                            reconcilingAccount = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) { Text("Reconcile", color = palette.background, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { reconcilingAccount = null }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }
}
