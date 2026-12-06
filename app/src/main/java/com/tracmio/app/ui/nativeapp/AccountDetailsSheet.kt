package com.tracmio.app.ui.nativeapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracmio.app.data.FinancialCalculator
import com.tracmio.app.data.MoneyPaise
import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.TransactionEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun daysUntilNextDayOfMonth(targetDay: Int): Int {
    val safeDay = targetDay.coerceIn(1, 28)
    val now = Calendar.getInstance()
    val todayStart = Calendar.getInstance().apply {
        timeInMillis = now.timeInMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val next = Calendar.getInstance().apply {
        timeInMillis = todayStart.timeInMillis
        set(Calendar.DAY_OF_MONTH, safeDay)
    }
    if (next.before(todayStart)) {
        next.add(Calendar.MONTH, 1)
    }
    val diffMs = next.timeInMillis - todayStart.timeInMillis
    return ((diffMs + 43_200_000L) / 86_400_000L).toInt().coerceAtLeast(0)
}

@Composable
fun AccountDetailsSheet(
    account: AccountEntity,
    allAccounts: List<AccountEntity>,
    allTransactions: List<TransactionEntity>,
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onAddTransaction: (() -> Unit)? = null,
    onDeposit: () -> Unit,
    onWithdraw: () -> Unit,
    onTransfer: (() -> Unit)? = null,
    onReconcile: () -> Unit,
    onCashCount: (() -> Unit)? = null,
    onExportStatement: () -> Unit,
    onOpenTransactionReceipt: ((TransactionEntity) -> Unit)? = null
) {
    BackHandler { onDismiss() }

    val curr = settings.currencySymbol
    val mask = settings.privacyMaskActive
    val stealth = settings.stealthModeActive
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    val accountTransactions = remember(account.id, allTransactions) {
        allTransactions
            .filter { it.accountId == account.id || it.transferAccountId == account.id }
            .sortedByDescending { it.timestamp }
    }
    val liveBalance = remember(account, allTransactions) {
        FinancialCalculator.balance(account, allTransactions)
    }
    val totalIn = remember(account.id, accountTransactions) {
        accountTransactions.sumOf { tx ->
            val amt = if (tx.amountPaise > 0L) MoneyPaise.toRupees(tx.amountPaise) else tx.amount
            when {
                tx.accountId == account.id && (tx.type.equals("INCOME", true) || tx.type.equals("BORROW", true) || tx.type.equals("TRANSFER_IN", true)) -> amt
                tx.transferAccountId == account.id && tx.type.equals("TRANSFER", true) -> amt
                else -> 0.0
            }
        }
    }
    val totalOut = remember(account.id, accountTransactions) {
        accountTransactions.sumOf { tx ->
            val amt = if (tx.amountPaise > 0L) MoneyPaise.toRupees(tx.amountPaise) else tx.amount
            when {
                tx.accountId == account.id && (tx.type.equals("EXPENSE", true) || tx.type.equals("LEND", true) || tx.type.equals("TRANSFER", true) || tx.type.equals("TRANSFER_OUT", true)) -> amt
                else -> 0.0
            }
        }
    }
    val isCreditCard = account.accountType.equals("Credit Card", true)
    val utilization = if (isCreditCard && account.creditLimit > 0.0) (liveBalance / account.creditLimit) * 100.0 else 0.0
    val availableCredit = (account.creditLimit - liveBalance).coerceAtLeast(0.0)
    val daysToStmt = remember(account.statementDay) { daysUntilNextDayOfMonth(account.statementDay) }
    val daysToDue = remember(account.dueDay) { daysUntilNextDayOfMonth(account.dueDay) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.96f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .systemBarsPadding()
            .testTag("account_details_sheet")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("account_details_back_button")
                        ) {
                            Text("← Back", color = palette.primary, fontWeight = FontWeight.ExtraBold)
                        }
                        Column {
                            Text(account.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                            Text("${account.accountType} · ${accountTransactions.size} txns", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("account_details_edit_button")
                    ) {
                        Text("✏️ Edit", color = palette.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Balance Summary Card
            item {
                LiquidGlassComponents(settings = settings, palette = palette) {
                    Text(
                        if (isCreditCard) "CURRENT CARD DUES" else "LIVE ACCOUNT BALANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        MoneyPaise.formatCurrency(liveBalance, curr, stealth, mask),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.primary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(palette.surface).padding(10.dp)) {
                            Column {
                                Text("Total Inflow", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                Text(MoneyPaise.formatCurrency(totalIn, curr, stealth, mask), fontWeight = FontWeight.ExtraBold, color = Color(0xFF34D399))
                            }
                        }
                        Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(palette.surface).padding(10.dp)) {
                            Column {
                                Text("Total Outflow", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                Text(MoneyPaise.formatCurrency(totalOut, curr, stealth, mask), fontWeight = FontWeight.ExtraBold, color = Color(0xFFFB7185))
                            }
                        }
                    }
                }
            }

            // Credit Card Cycle Card
            if (isCreditCard) {
                item {
                    LiquidGlassComponents(settings = settings, palette = palette, modifier = Modifier.testTag("account_credit_card_cycle")) {
                        Text("💳 Credit Card Cycle & Limit", fontWeight = FontWeight.ExtraBold, color = palette.primary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Statement Day ${account.statementDay} (in ${daysToStmt}d)", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                            Text("Due Day ${account.dueDay} (in ${daysToDue}d)", style = MaterialTheme.typography.bodySmall, color = if (daysToDue <= 5) Color(0xFFFB7185) else palette.primary, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { (utilization / 100.0).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (utilization > 30.0) Color(0xFFFBBF24) else palette.primary,
                            trackColor = palette.surface
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Utilized: ${"%.1f".format(utilization)}%", style = MaterialTheme.typography.labelSmall, color = if (utilization > 30.0) Color(0xFFFBBF24) else palette.textSecondary, fontWeight = FontWeight.Bold)
                            Text("Available: ${MoneyPaise.formatCurrency(availableCredit, curr, stealth, mask)} / ${MoneyPaise.formatCurrency(account.creditLimit, curr, stealth, mask)}", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                        }
                    }
                }
            }

            // Account Shortcuts & Statement Export
            item {
                LiquidGlassComponents(settings = settings, palette = palette) {
                    Text("⚡ Quick Account Actions", fontWeight = FontWeight.ExtraBold, color = palette.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onAddTransaction != null) {
                            Button(
                                onClick = onAddTransaction,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("+ Transaction", color = palette.background, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }
                        OutlinedButton(onClick = onDeposit, shape = RoundedCornerShape(12.dp)) {
                            Text("＋ Deposit", color = Color(0xFF34D399), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onWithdraw, shape = RoundedCornerShape(12.dp)) {
                            Text("－ Withdraw", color = Color(0xFFFB7185), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        if (onTransfer != null && allAccounts.size > 1) {
                            OutlinedButton(onClick = onTransfer, shape = RoundedCornerShape(12.dp)) {
                                Text("⇄ Transfer", color = palette.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        OutlinedButton(onClick = onReconcile, shape = RoundedCornerShape(12.dp)) {
                            Text("⚖️ Reconcile", color = palette.textPrimary, fontSize = 12.sp)
                        }
                        if (onCashCount != null) {
                            OutlinedButton(onClick = onCashCount, shape = RoundedCornerShape(12.dp)) {
                                Text("💵 Cash Count", color = palette.primary, fontSize = 12.sp)
                            }
                        }
                    }
                    Button(
                        onClick = onExportStatement,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceElevated),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("account_details_export_statement")
                    ) {
                        Text("📥 Export Account Statement (XLSX / PDF / CSV)", color = palette.primary, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            item {
                Text(
                    "Transaction History (${accountTransactions.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
            }

            if (accountTransactions.isEmpty()) {
                item {
                    LiquidGlassComponents(settings = settings, palette = palette) {
                        Text(
                            "No transactions recorded for ${account.name} yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        if (onAddTransaction != null) {
                            Button(
                                onClick = onAddTransaction,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("+ Log First Transaction", color = palette.background, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            } else {
                items(accountTransactions, key = { it.id }) { tx ->
                    val isIncoming = (tx.accountId == account.id && (tx.type.equals("INCOME", true) || tx.type.equals("BORROW", true) || tx.type.equals("TRANSFER_IN", true))) ||
                        (tx.transferAccountId == account.id && tx.type.equals("TRANSFER", true))
                    val amt = if (tx.amountPaise > 0L) MoneyPaise.toRupees(tx.amountPaise) else tx.amount
                    LiquidGlassComponents(
                        settings = settings,
                        palette = palette,
                        modifier = Modifier.clickable(enabled = onOpenTransactionReceipt != null) {
                            onOpenTransactionReceipt?.invoke(tx)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.category, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                if (tx.note.isNotBlank()) {
                                    Text(tx.note, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                                }
                                Text(
                                    "${dateFmt.format(Date(tx.timestamp))} · ${tx.paymentMethod}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            Text(
                                (if (isIncoming) "+" else "-") + MoneyPaise.formatCurrency(amt, curr, stealth, mask),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isIncoming) Color(0xFF34D399) else Color(0xFFFB7185)
                            )
                        }
                    }
                }
            }
        }
    }
}
