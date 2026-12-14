package com.tracmio.app.ui.nativeapp

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracmio.app.data.FinancialCalculator
import com.tracmio.app.data.NativeLedgerCalculator
import com.tracmio.app.data.NativeTracmioUiState
import com.tracmio.app.data.isBuiltInCategory
import com.tracmio.app.data.local.CategoryEntity
import com.tracmio.app.data.local.TransactionEntity
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AddEditTransactionSheet(
    state: NativeTracmioUiState,
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    viewModel: NativeTracmioViewModel,
    editingTransaction: TransactionEntity? = null,
    initialType: String = "EXPENSE",
    initialAccountId: Long? = null,
    hostCallbacks: NativeHostCallbacks? = null,
    onDismiss: () -> Unit
) {
    val curr = settings.currencySymbol
    val haptics = rememberTracmioHaptics()
    var txType by remember { mutableStateOf(editingTransaction?.type ?: initialType) }
    var amountExpression by remember { mutableStateOf(editingTransaction?.amount?.toString() ?: "") }
    var calcError by remember { mutableStateOf<String?>(null) }
    var selectedAccountId by remember {
        mutableLongStateOf(editingTransaction?.accountId ?: initialAccountId ?: state.accounts.firstOrNull()?.id ?: 1L)
    }
    var transferToAccountId by remember {
        mutableLongStateOf(
            editingTransaction?.transferAccountId
                ?: state.accounts.firstOrNull { it.id != selectedAccountId }?.id
                ?: selectedAccountId
        )
    }
    var selectedCategory by remember { mutableStateOf(editingTransaction?.category ?: "Select Category") }
    var subcategory by remember { mutableStateOf(editingTransaction?.subcategory ?: "") }
    var paymentMethod by remember { mutableStateOf(editingTransaction?.paymentMethod ?: "UPI") }
    var upiApp by remember { mutableStateOf(editingTransaction?.upiApp ?: "GPay") }
    var showCustomUpiInput by remember { mutableStateOf(false) }
    var incomeSource by remember { mutableStateOf("💼 Own Earnings / Freelance") }
    var selectedPersonName by remember {
        mutableStateOf(
            editingTransaction?.subcategory
                ?.takeIf { it.startsWith("Person: ", ignoreCase = true) }
                ?.substringAfter(": ")?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: state.persons.firstOrNull { it.id == editingTransaction?.personId }?.name.orEmpty()
        )
    }
    var noteText by remember { mutableStateOf(editingTransaction?.note ?: "") }
    var warrantyDate by remember { mutableStateOf(editingTransaction?.warrantyDate ?: "") }
    var selectedAllocationId by remember { mutableStateOf(editingTransaction?.allocationId ?: "") }
    var attachmentUri by remember { mutableStateOf(editingTransaction?.attachmentUri) }
    var assignedTrackerId by remember { mutableStateOf<Long?>(null) }

    var cashPortionText by remember { mutableStateOf("") }
    var upiPortionText by remember { mutableStateOf("") }

    var showCreateAccountDialog by remember { mutableStateOf(false) }
    var createAccountDefaultType by remember { mutableStateOf("Wallet") }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }
    var showAddSubcategoryDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    LaunchedEffect(state.accounts) {
        if (state.accounts.isNotEmpty() && state.accounts.none { it.id == selectedAccountId }) {
            val firstId = state.accounts.first().id
            selectedAccountId = firstId
            transferToAccountId = state.accounts.firstOrNull { it.id != firstId }?.id ?: firstId
        }
    }

    val selectedAccount = state.accounts.firstOrNull { it.id == selectedAccountId }
    val accountAllocations = remember(selectedAccount) {
        NativeLedgerCalculator.parseAllocations(selectedAccount?.allocationsJson)
    }
    val categorySubcategories = remember(state.subcategoriesByCategory, selectedCategory) {
        if (selectedCategory == "Select Category") emptyList()
        else state.subcategoriesByCategory[selectedCategory].orEmpty()
    }
    val suggestedTags = remember(state.transactions) {
        val fromTxns = NativeLedgerCalculator.summarizeHashtags(state.transactions).map { it.tag }
        (fromTxns + listOf("#food", "#trip", "#office", "#bills", "#college")).distinct().take(8)
    }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val animatedDragY by animateFloatAsState(targetValue = dragOffsetY, label = "sheet_pull_dismiss")

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(onClick = onDismiss)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(9f)
                .graphicsLayer { translationY = animatedDragY.coerceAtLeast(0f) },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = palette.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Pull-down drag handle + Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragOffsetY > 140f) onDismiss() else dragOffsetY = 0f
                                },
                                onDragCancel = { dragOffsetY = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                                }
                            )
                        }
                        .testTag("add_tx_sheet_drag_handle"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.textSecondary.copy(alpha = 0.45f))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (editingTransaction == null) "➕ Add Transaction" else "✏️ Edit Transaction",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        TextButton(onClick = onDismiss) {
                            Text("✕ Close", color = palette.textSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 5-Card Transaction Type Grid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("INCOME", "EXPENSE", "TRANSFER", "BORROW", "LEND").forEach { type ->
                        val sel = txType.equals(type, true)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary else palette.surface)
                                .clickable {
                                    haptics.tap()
                                    txType = type
                                }
                                .padding(vertical = 10.dp)
                                .testTag("add_tx_type_${type.lowercase()}")
                        ) {
                            Text(
                                type.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (sel) palette.background else palette.textPrimary
                            )
                        }
                    }
                }

                // Amount with Safe Inline Math & = Calc button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = amountExpression,
                        onValueChange = {
                            amountExpression = it
                            calcError = null
                        },
                        label = { Text("Amount ($curr) · Supports 120+45+30") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("add_tx_amount_input")
                    )
                    Button(
                        onClick = {
                            val result = FinancialCalculator.evaluateMathExpression(amountExpression)
                            if (result != null && result.isFinite() && result > 0.0) {
                                amountExpression = if (result % 1.0 == 0.0) result.toLong().toString() else "%.2f".format(Locale.US, result)
                                calcError = null
                            } else {
                                calcError = "Enter a valid positive amount or math expression (e.g. 120+45)"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.surface),
                        modifier = Modifier.testTag("add_tx_calc_button")
                    ) {
                        Text("= Calc", color = palette.primary, fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (calcError != null) {
                    Text(calcError!!, style = MaterialTheme.typography.labelSmall, color = Color(0xFFFB7185))
                }

                if (txType.equals("INCOME", true)) {
                    Text("Income Source", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("💼 Own Earnings / Freelance", "🏠 Parent / Family Pocket-Money").forEach { src ->
                            val sel = incomeSource == src
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) palette.primary.copy(alpha = 0.22f) else palette.surface)
                                    .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                    .clickable { incomeSource = src }
                                    .padding(10.dp)
                            ) {
                                Text(src, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Account / Wallet Selector + Quick Add Wallet / Account
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Account / Wallet", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surface,
                            modifier = Modifier.clickable {
                                createAccountDefaultType = "Wallet"
                                showCreateAccountDialog = true
                            }
                        ) {
                            Text("+ Add Wallet", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = palette.primary, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surface,
                            modifier = Modifier.clickable {
                                createAccountDefaultType = "Bank"
                                showCreateAccountDialog = true
                            }
                        ) {
                            Text("+ Add Account", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = palette.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (state.accounts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x33FBBF24))
                            .border(1.dp, Color(0xFFFBBF24), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                            .testTag("add_tx_empty_accounts_notice")
                    ) {
                        Text(
                            "No accounts yet — tap + Add Wallet or + Add Account above before saving.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFDE68A),
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.accounts.forEach { acc ->
                            val sel = selectedAccountId == acc.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) palette.primary else palette.surface)
                                    .clickable {
                                        selectedAccountId = acc.id
                                        if (transferToAccountId == acc.id) {
                                            transferToAccountId = state.accounts.firstOrNull { it.id != acc.id }?.id ?: acc.id
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(acc.name, color = if (sel) palette.background else palette.textPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                if (txType.equals("TRANSFER", true) && editingTransaction == null) {
                    val destAccounts = state.accounts.filter { it.id != selectedAccountId }
                    Text("Transfer To Account / Wallet", style = MaterialTheme.typography.labelMedium, color = palette.primary)
                    if (destAccounts.isEmpty()) {
                        Text(
                            "Add a second account/wallet above to transfer funds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFBBF24)
                        )
                    } else {
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            destAccounts.forEach { acc ->
                                val sel = transferToAccountId == acc.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (sel) palette.primary else palette.surface)
                                        .clickable { transferToAccountId = acc.id }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(acc.name, color = if (sel) palette.background else palette.textPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                if (accountAllocations.isNotEmpty()) {
                    Text("Deduct / Credit Account Allocation Bucket", style = MaterialTheme.typography.labelMedium, color = palette.primary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        accountAllocations.forEach { alloc ->
                            val sel = selectedAllocationId == alloc.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) palette.primary else palette.surface)
                                    .clickable { selectedAllocationId = if (sel) "" else alloc.id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "${alloc.category} ($curr${"%,.0f".format(alloc.allocatedAmount)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) palette.background else palette.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Category Section with + Add Category & Manage Categories
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Category", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surface,
                            modifier = Modifier
                                .clickable { showAddCategoryDialog = true }
                                .testTag("add_tx_add_category_button")
                        ) {
                            Text("+ Category", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = palette.primary, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surface,
                            modifier = Modifier
                                .clickable { showManageCategoriesDialog = true }
                                .testTag("add_tx_manage_categories_button")
                        ) {
                            Text("⚙️ Manage", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (listOf("Select Category") + state.categories).forEach { cat ->
                        val sel = selectedCategory.equals(cat, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary else palette.surface)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(cat, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.background else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Subcategory selection + Add Subcategory
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Subcategory (Optional)", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surface,
                        modifier = Modifier
                            .clickable { showAddSubcategoryDialog = true }
                            .testTag("add_tx_add_subcategory_button")
                    ) {
                        Text("+ Subcategory", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = palette.primary, fontWeight = FontWeight.Bold)
                    }
                }

                if (categorySubcategories.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        categorySubcategories.forEach { sub ->
                            val sel = subcategory.equals(sub, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) palette.primary.copy(alpha = 0.25f) else palette.surface)
                                    .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(10.dp))
                                    .clickable { subcategory = if (sel) "" else sub }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(sub, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = subcategory,
                    onValueChange = { subcategory = it },
                    label = { Text("Subcategory (Optional · e.g. Swiggy, Metro)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_tx_subcategory_input")
                )

                // Payment Method including Half-Cash + Half-UPI Split
                Text("Payment Method", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("UPI", "Cash", "Card", "Bank Transfer", "NetBanking", "Half-Cash + Half-UPI Split").forEach { pm ->
                        val sel = paymentMethod == pm
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary else palette.surface)
                                .clickable { paymentMethod = pm }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(pm, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.background else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (txType.equals("BORROW", true) || txType.equals("LEND", true)) {
                    Text("Person / Split Contact", style = MaterialTheme.typography.labelMedium, color = palette.primary)
                    if (state.persons.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.persons.forEach { p ->
                                val sel = selectedPersonName == p.name
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) palette.primary.copy(alpha = 0.25f) else palette.surface)
                                        .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(10.dp))
                                        .clickable { selectedPersonName = if (sel) "" else p.name }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("👤 ${p.name}", style = MaterialTheme.typography.labelSmall, color = if (sel) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = selectedPersonName,
                        onValueChange = { selectedPersonName = it },
                        label = { Text("Person Name (for Borrow / Lend)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (paymentMethod == "UPI") {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("GPay", "PhonePe", "Paytm", "BHIM", "CRED", "Amazon Pay").forEach { app ->
                            val sel = upiApp == app && !showCustomUpiInput
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) palette.primary.copy(alpha = 0.25f) else palette.surface)
                                    .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        showCustomUpiInput = false
                                        upiApp = app
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(app, style = MaterialTheme.typography.labelSmall, color = if (sel) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (showCustomUpiInput) palette.primary.copy(alpha = 0.25f) else palette.surface)
                                .border(1.dp, if (showCustomUpiInput) palette.primary else palette.surfaceBorder, RoundedCornerShape(10.dp))
                                .clickable { showCustomUpiInput = !showCustomUpiInput }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("+ Custom UPI", style = MaterialTheme.typography.labelSmall, color = palette.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (showCustomUpiInput) {
                        OutlinedTextField(
                            value = upiApp,
                            onValueChange = { upiApp = it },
                            label = { Text("Custom UPI App Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (paymentMethod == "Half-Cash + Half-UPI Split") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cashPortionText,
                            onValueChange = { cashPortionText = it },
                            label = { Text("Cash Portion ($curr)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = upiPortionText,
                            onValueChange = { upiPortionText = it },
                            label = { Text("UPI Portion ($curr)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Notes & Quick #Hashtag Chips
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Notes & #Hashtags (e.g. Coffee #cafe #weekend)") },
                    modifier = Modifier.fillMaxWidth().testTag("add_tx_note_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestedTags.forEach { tag ->
                        val active = noteText.contains(tag, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.primary.copy(alpha = 0.24f) else palette.surface)
                                .border(1.dp, if (active) palette.primary else palette.surfaceBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    noteText = if (active) {
                                        noteText.replace(tag, "", ignoreCase = true).replace(Regex("\\s+"), " ").trim()
                                    } else {
                                        "${noteText.trim()} $tag".trim()
                                    }
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(tag, style = MaterialTheme.typography.labelSmall, color = if (active) palette.primary else palette.textSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Custom Tracker Assignment
                if (state.customTrackers.isNotEmpty() && editingTransaction == null && !txType.equals("TRANSFER", true)) {
                    Text("Assign to Custom Tracker (Optional)", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val noneSel = assignedTrackerId == null
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (noneSel) palette.primary else palette.surface)
                                .clickable { assignedTrackerId = null }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("None", style = MaterialTheme.typography.labelSmall, color = if (noneSel) palette.background else palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                        state.customTrackers.forEach { tracker ->
                            val sel = assignedTrackerId == tracker.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) palette.primary else palette.surface)
                                    .clickable { assignedTrackerId = if (sel) null else tracker.id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("${tracker.icon} ${tracker.title}", style = MaterialTheme.typography.labelSmall, color = if (sel) palette.background else palette.textPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = warrantyDate,
                    onValueChange = { warrantyDate = it },
                    label = { Text("Warranty / Return Deadline Date (Optional YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (hostCallbacks != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { hostCallbacks.pickTrackerAttachment { _, _, localPath, _ -> attachmentUri = localPath } },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("🖼️ Attach Photo", color = palette.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { hostCallbacks.captureReceiptPhoto { _, _, localPath, _ -> attachmentUri = localPath } },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("📷 Camera Receipt", color = palette.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (!attachmentUri.isNullOrBlank()) {
                        Text("📎 Receipt Photo Attached", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = {
                        if (isSubmitting) return@Button
                        if (state.accounts.none { it.id == selectedAccountId }) {
                            haptics.error()
                            calcError = "Add an account or wallet above before saving."
                            return@Button
                        }
                        val evaluated = FinancialCalculator.evaluateMathExpression(amountExpression)
                            ?: amountExpression.toDoubleOrNull()
                            ?: 0.0
                        if (!evaluated.isFinite() || evaluated <= 0.0) {
                            haptics.error()
                            calcError = "Pop in an amount above zero to save."
                            return@Button
                        }
                        if (txType.equals("TRANSFER", true) && editingTransaction == null) {
                            if (transferToAccountId == selectedAccountId) {
                                haptics.error()
                                viewModel.postStatus("Pick a different destination account for your transfer.")
                                return@Button
                            }
                            haptics.confirm()
                            isSubmitting = true
                            viewModel.transferFunds(
                                fromId = selectedAccountId,
                                toId = transferToAccountId,
                                amount = evaluated,
                                note = noteText.trim().ifBlank { "Account Transfer" }
                            )
                            onDismiss()
                            return@Button
                        }
                        haptics.confirm()
                        isSubmitting = true
                        val finalCat = if (selectedCategory == "Select Category") "Other" else selectedCategory
                        val finalSubcat = subcategory.trim().ifBlank {
                            when {
                                txType.equals("INCOME", true) -> incomeSource
                                selectedPersonName.isNotBlank() -> "Person: ${selectedPersonName.trim()}"
                                else -> ""
                            }
                        }
                        viewModel.saveTransaction(
                            editingId = editingTransaction?.id,
                            accountId = selectedAccountId,
                            type = txType,
                            amount = evaluated,
                            category = finalCat,
                            subcategory = finalSubcat,
                            paymentMethod = paymentMethod,
                            upiApp = if (paymentMethod == "UPI") upiApp else "",
                            note = noteText.trim(),
                            warrantyDate = warrantyDate.trim(),
                            allocationId = selectedAllocationId,
                            cashPortion = cashPortionText.toDoubleOrNull() ?: 0.0,
                            upiPortion = upiPortionText.toDoubleOrNull() ?: 0.0,
                            attachmentUri = attachmentUri,
                            assignedTrackerId = assignedTrackerId,
                            personName = selectedPersonName
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("add_tx_save_button")
                ) {
                    Text(
                        if (editingTransaction == null) "Save Transaction" else "Update Transaction",
                        color = palette.background,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (showCreateAccountDialog) {
        AccountEditDialog(
            initialAccount = null,
            palette = palette,
            onDismiss = { showCreateAccountDialog = false },
            onSave = { name, type, bal, limit, stmt, due ->
                viewModel.saveAccount(null, name, type.ifBlank { createAccountDefaultType }, bal, limit, stmt, due)
                showCreateAccountDialog = false
            }
        )
    }
    }

    if (showAddCategoryDialog) {
        var newCatName by remember { mutableStateOf("") }
        var newCatIcon by remember { mutableStateOf("🏷️") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("➕ Add Category", fontWeight = FontWeight.ExtraBold, color = palette.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newCatName,
                        onValueChange = { newCatName = it },
                        label = { Text("Category Name (e.g. Gym & Fitness)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_category_input")
                    )
                    OutlinedTextField(
                        value = newCatIcon,
                        onValueChange = { newCatIcon = it },
                        label = { Text("Emoji Icon") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCatName.trim()
                        if (trimmed.isNotBlank()) {
                            viewModel.addCategory(trimmed, txType, newCatIcon.trim().ifBlank { "🏷️" })
                            selectedCategory = trimmed
                            showAddCategoryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    modifier = Modifier.testTag("quick_add_category_confirm")
                ) {
                    Text("Save Category", color = palette.background, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    if (showAddSubcategoryDialog) {
        val targetCat = if (selectedCategory == "Select Category") "Other" else selectedCategory
        var newSubName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSubcategoryDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("➕ Add Subcategory", fontWeight = FontWeight.ExtraBold, color = palette.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("For category: $targetCat", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    OutlinedTextField(
                        value = newSubName,
                        onValueChange = { newSubName = it },
                        label = { Text("Subcategory Name (e.g. Swiggy Instamart)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quick_add_subcategory_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newSubName.trim()
                        if (trimmed.isNotBlank()) {
                            if (selectedCategory == "Select Category") selectedCategory = "Other"
                            viewModel.addSubcategory(targetCat, trimmed)
                            subcategory = trimmed
                            showAddSubcategoryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    modifier = Modifier.testTag("quick_add_subcategory_confirm")
                ) {
                    Text("Save Subcategory", color = palette.background, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubcategoryDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    if (showManageCategoriesDialog) {
        CategoryManagerDialog(
            categories = state.categories,
            categoryEntities = state.categoryEntities,
            transactions = state.transactions,
            palette = palette,
            onAddCategory = { name -> viewModel.addCategory(name, txType) },
            onUpdateCategory = { entity, oldName, newName ->
                viewModel.updateCategory(entity, oldName, newName)
                if (selectedCategory.equals(oldName, ignoreCase = true)) {
                    selectedCategory = newName
                }
            },
            onDeleteCategory = { entity, name, targetCategory ->
                viewModel.deleteCategory(entity, name, targetCategory)
                if (selectedCategory.equals(name, ignoreCase = true)) {
                    selectedCategory = targetCategory
                }
            },
            onDismiss = { showManageCategoriesDialog = false }
        )
    }
}

@Composable
fun CategoryManagerDialog(
    categories: List<String>,
    categoryEntities: List<CategoryEntity>,
    transactions: List<TransactionEntity> = emptyList(),
    palette: ThemePalette,
    onAddCategory: (String) -> Unit,
    onUpdateCategory: (CategoryEntity?, String, String) -> Unit,
    onDeleteCategory: (CategoryEntity?, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var newCategoryText by remember { mutableStateOf("") }
    var editingTarget by remember { mutableStateOf<Pair<CategoryEntity?, String>?>(null) }
    var editNameText by remember { mutableStateOf("") }
    var deleteConfirmTarget by remember { mutableStateOf<Pair<CategoryEntity?, String>?>(null) }

    val activeEdit = editingTarget
    val activeDelete = deleteConfirmTarget
    val reassignTargets = remember(categories, activeDelete?.second) {
        val deletingName = activeDelete?.second.orEmpty()
        categories.filter { !it.equals(deletingName, ignoreCase = true) }.ifEmpty { listOf("Other") }
    }
    val affectedCount = remember(transactions, activeDelete?.second) {
        val deletingName = activeDelete?.second.orEmpty()
        transactions.count { it.category.equals(deletingName, ignoreCase = true) }
    }
    var targetCategory by remember(activeDelete?.second, reassignTargets) {
        mutableStateOf(reassignTargets.firstOrNull { it.equals("Other", ignoreCase = true) } ?: reassignTargets.first())
    }

    androidx.activity.compose.BackHandler {
        when {
            activeEdit != null -> editingTarget = null
            activeDelete != null -> deleteConfirmTarget = null
            else -> onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
        ,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        when {
                            activeEdit != null -> editingTarget = null
                            activeDelete != null -> deleteConfirmTarget = null
                            else -> onDismiss()
                        }
                    }
                )
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surfaceElevated,
            border = androidx.compose.foundation.BorderStroke(1.2.dp, palette.surfaceBorder),
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
                .widthIn(max = 500.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    activeEdit != null -> Text("Rename Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                    activeDelete != null -> Text("Reassign & Delete '${activeDelete.second}'", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFB7185))
                    else -> Text("⚙️ Manage Categories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = palette.primary)
                }

                when {
                    activeEdit != null -> {
                        OutlinedTextField(
                            value = editNameText,
                            onValueChange = { editNameText = it },
                            label = { Text("Category Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    activeDelete != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("category_reassign_delete_dialog"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                if (affectedCount > 0) {
                                    "$affectedCount linked transaction(s) will be reassigned before deleting this custom category. Choose the replacement category:"
                                } else {
                                    "Choose a fallback category for any linked budgets/subcategories before deleting '${activeDelete.second}':"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                reassignTargets.forEach { option ->
                                    val selected = targetCategory.equals(option, ignoreCase = true)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) palette.primary.copy(alpha = 0.2f) else palette.surface)
                                            .border(1.dp, if (selected) palette.primary else palette.surfaceBorder, RoundedCornerShape(10.dp))
                                            .clickable { targetCategory = option }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(option, color = if (selected) palette.primary else palette.textPrimary, fontWeight = FontWeight.Bold)
                                        if (selected) Text("✓", color = palette.primary, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState())
                                .testTag("category_manager_dialog"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newCategoryText,
                                    onValueChange = { newCategoryText = it },
                                    label = { Text("New Custom Category") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("category_manager_add_input")
                                )
                                Button(
                                    onClick = {
                                        val clean = newCategoryText.trim()
                                        if (clean.isNotBlank()) {
                                            onAddCategory(clean)
                                            newCategoryText = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                                    modifier = Modifier.testTag("category_manager_add_button")
                                ) {
                                    Text("+ Add", color = palette.background, fontWeight = FontWeight.Bold)
                                }
                            }
                            HorizontalDivider(color = palette.surfaceBorder)
                            categories.forEach { catName ->
                                val entity = categoryEntities.firstOrNull { it.name.equals(catName, ignoreCase = true) }
                                val isBuiltIn = isBuiltInCategory(catName)
                                val txCount = remember(transactions, catName) {
                                    transactions.count { it.category.equals(catName, ignoreCase = true) }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.surface)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entity?.icon ?: "🏷️"} $catName",
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isBuiltIn) "Built-in · $txCount txn(s)" else "Custom · $txCount txn(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                    if (isBuiltIn) {
                                        Text(
                                            text = "Protected",
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(palette.primary.copy(alpha = 0.14f))
                                                .border(1.dp, palette.primary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                .testTag("category_protected_badge_${catName.lowercase().replace(" ", "_")}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.primary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(
                                                onClick = {
                                                    editingTarget = entity to catName
                                                    editNameText = catName
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text("Edit", color = palette.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                            TextButton(
                                                onClick = { deleteConfirmTarget = entity to catName },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("category_delete_button_${catName.lowercase().replace(" ", "_")}")
                                            ) {
                                                Text("Delete", color = Color(0xFFFB7185), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        activeEdit != null -> {
                            TextButton(onClick = { editingTarget = null }) {
                                Text("Cancel", color = palette.textSecondary)
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val trimmed = editNameText.trim()
                                    if (trimmed.isNotBlank()) {
                                        onUpdateCategory(activeEdit.first, activeEdit.second, trimmed)
                                        editingTarget = null
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                            ) {
                                Text("Save", color = palette.background, fontWeight = FontWeight.Bold)
                            }
                        }
                        activeDelete != null -> {
                            TextButton(onClick = { deleteConfirmTarget = null }) {
                                Text("Cancel", color = palette.textSecondary)
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onDeleteCategory(activeDelete.first, activeDelete.second, targetCategory)
                                    deleteConfirmTarget = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFB7185)),
                                modifier = Modifier.testTag("category_delete_confirm_button")
                            ) {
                                Text("Reassign & Delete", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        else -> {
                            TextButton(onClick = onDismiss) {
                                Text("Done", color = palette.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseReceiptModal(
    transaction: TransactionEntity,
    palette: ThemePalette,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onDelete: (TransactionEntity) -> Unit,
    onEdit: (TransactionEntity) -> Unit,
    onRepeat: (TransactionEntity) -> Unit,
    onPrint: ((TransactionEntity) -> Unit)? = null
) {
    val dateFormatted = remember(transaction.timestamp) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(transaction.timestamp))
    }
    val haptics = rememberTracmioHaptics()
    val scope = rememberCoroutineScope()
    var showHoldHint by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HoldToDeleteCircleButton(
                        onDelete = { onDelete(transaction) },
                        size = 42.dp,
                        onQuickTapHint = {
                            scope.flashTemporaryHint { showHoldHint = it }
                        },
                        modifier = Modifier.testTag("receipt_hold_delete_button")
                    )
                    Text("Digital Receipt", fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                    Surface(
                        shape = CircleShape,
                        color = palette.surface,
                        modifier = Modifier
                            .size(42.dp)
                            .border(1.dp, palette.primary, CircleShape)
                            .clickable {
                                haptics.tap()
                                onEdit(transaction)
                            }
                            .testTag("receipt_edit_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Transaction",
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                HoldHintPill(
                    visible = showHoldHint,
                    text = "Hold trash icon to delete",
                    palette = palette
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "$currencySymbol${"%,.2f".format(transaction.amount)}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (transaction.type.equals("INCOME", true)) palette.primary else Color(0xFFFB7185)
                )
                Text("Type: ${transaction.type}", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                Text("Category: ${transaction.category}${if (transaction.subcategory.isNotBlank()) " · ${transaction.subcategory}" else ""}", color = palette.textPrimary)
                Text("Payment: ${transaction.paymentMethod}${if (transaction.upiApp.isNotBlank()) " (${transaction.upiApp})" else ""}", color = palette.textSecondary)
                Text("Date: $dateFormatted", color = palette.textSecondary)
                if (transaction.note.isNotBlank()) {
                    Text("Note: ${transaction.note}", color = palette.textPrimary)
                }
                if (transaction.warrantyDate.isNotBlank()) {
                    Text("Warranty / Return Deadline: ${transaction.warrantyDate}", color = palette.primary, fontWeight = FontWeight.Bold)
                }

                Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                    drawLine(
                        color = palette.surfaceBorder,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                }

                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = {
                        haptics.confirm()
                        onRepeat(transaction)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        tint = palette.background,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Repeat This Entry", color = palette.background, fontWeight = FontWeight.ExtraBold)
                }
                if (onPrint != null) {
                    OutlinedButton(
                        onClick = {
                            haptics.tap()
                            onPrint(transaction)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Print,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Print Receipt PDF", color = palette.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                haptics.tap()
                onDismiss()
            }) {
                Text("Done", color = palette.textSecondary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
