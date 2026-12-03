package com.tracmio.app.ui.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tracmio.app.data.NativeLedgerCalculator
import com.tracmio.app.data.NativeTracmioUiState
import com.tracmio.app.data.TransactionFilterCriteria
import com.tracmio.app.data.TransactionFilterEngine

@Composable
fun TransactionFilterSheet(
    state: NativeTracmioUiState,
    initialCriteria: TransactionFilterCriteria,
    hashtagSummaries: List<NativeLedgerCalculator.HashtagSummary>,
    currencySymbol: String,
    palette: ThemePalette,
    onApply: (TransactionFilterCriteria) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(initialCriteria) { mutableStateOf(initialCriteria) }
    var minAmountText by remember(initialCriteria) {
        mutableStateOf(initialCriteria.minAmount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "")
    }
    var maxAmountText by remember(initialCriteria) {
        mutableStateOf(initialCriteria.maxAmount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "")
    }

    val knownSubcategories = remember(state.transactions, state.subcategoriesByCategory, draft.category) {
        val fromTxns = state.transactions
            .filter { draft.category.isNullOrBlank() || it.category.equals(draft.category, ignoreCase = true) }
            .map { it.subcategory.trim() }
            .filter { it.isNotBlank() }
        val fromSaved = if (draft.category.isNullOrBlank()) {
            state.subcategoriesByCategory.values.flatten()
        } else {
            state.subcategoriesByCategory[draft.category].orEmpty()
        }
        (fromSaved + fromTxns).distinct()
    }

    val accountNamesById = remember(state.accounts) { state.accounts.associate { it.id to it.name } }
    val previewCount = remember(state.transactions, accountNamesById, draft, minAmountText, maxAmountText) {
        val evaluated = draft.copy(
            minAmount = minAmountText.toDoubleOrNull(),
            maxAmount = maxAmountText.toDoubleOrNull()
        )
        TransactionFilterEngine.filterAndSort(state.transactions, accountNamesById, evaluated).size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .testTag("transaction_filter_sheet")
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
                .weight(6f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = palette.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.textSecondary.copy(alpha = 0.45f))
                        .align(Alignment.CenterHorizontally)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Filter Transactions",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                minAmountText = ""
                                maxAmountText = ""
                                onClearAll()
                            },
                            modifier = Modifier.testTag("filter_sheet_clear_all")
                        ) {
                            Text("Clear All", color = Color(0xFFFB7185), fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onDismiss) {
                            Text("✕", color = palette.textSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Transaction Type
                Text("Transaction Type", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "INCOME" to "Income", "EXPENSE" to "Expense", "TRANSFER" to "Transfer", "BORROW" to "Borrow", "LEND" to "Lend").forEach { (key, label) ->
                        val sel = draft.txType.equals(key, ignoreCase = true)
                        FilterChipPill(
                            label = label,
                            selected = sel,
                            palette = palette,
                            onClick = { draft = draft.copy(txType = key) },
                            tag = "filter_type_${key.lowercase()}"
                        )
                    }
                }

                // Account Filter
                Text("Account / Wallet", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChipPill(
                        label = "All Accounts",
                        selected = draft.accountId == null,
                        palette = palette,
                        onClick = { draft = draft.copy(accountId = null) }
                    )
                    state.accounts.forEach { acc ->
                        FilterChipPill(
                            label = acc.name,
                            selected = draft.accountId == acc.id,
                            palette = palette,
                            onClick = { draft = draft.copy(accountId = if (draft.accountId == acc.id) null else acc.id) }
                        )
                    }
                }

                // Category Filter
                Text("Category", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChipPill(
                        label = "All Categories",
                        selected = draft.category.isNullOrBlank(),
                        palette = palette,
                        onClick = { draft = draft.copy(category = null, subcategory = null) }
                    )
                    state.categories.forEach { cat ->
                        val sel = draft.category.equals(cat, ignoreCase = true)
                        FilterChipPill(
                            label = cat,
                            selected = sel,
                            palette = palette,
                            onClick = {
                                draft = draft.copy(
                                    category = if (sel) null else cat,
                                    subcategory = null
                                )
                            }
                        )
                    }
                }

                // Subcategory Filter
                if (knownSubcategories.isNotEmpty()) {
                    Text("Subcategory", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChipPill(
                            label = "All Subcategories",
                            selected = draft.subcategory.isNullOrBlank(),
                            palette = palette,
                            onClick = { draft = draft.copy(subcategory = null) }
                        )
                        knownSubcategories.forEach { sub ->
                            val sel = draft.subcategory.equals(sub, ignoreCase = true)
                            FilterChipPill(
                                label = sub,
                                selected = sel,
                                palette = palette,
                                onClick = { draft = draft.copy(subcategory = if (sel) null else sub) }
                            )
                        }
                    }
                }

                // Payment Method Filter
                Text("Payment Method", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "All Methods", "UPI" to "UPI", "Cash" to "Cash", "Card" to "Card", "Bank Transfer" to "Bank Transfer", "NetBanking" to "NetBanking").forEach { (key, label) ->
                        val sel = (key == null && draft.paymentMethod.isNullOrBlank()) ||
                            (key != null && draft.paymentMethod.equals(key, ignoreCase = true))
                        FilterChipPill(
                            label = label,
                            selected = sel,
                            palette = palette,
                            onClick = { draft = draft.copy(paymentMethod = key) }
                        )
                    }
                }

                // Date Range Presets + Custom Dates
                Text("Date Range", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All dates", "Today", "Yesterday", "This week", "Last 7 days", "This month").forEach { range ->
                        FilterChipPill(
                            label = range,
                            selected = draft.quickDateRange == range,
                            palette = palette,
                            onClick = { draft = draft.copy(quickDateRange = range) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.fromDate,
                        onValueChange = { draft = draft.copy(fromDate = it) },
                        label = { Text("From (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("filter_from_date_input")
                    )
                    OutlinedTextField(
                        value = draft.toDate,
                        onValueChange = { draft = draft.copy(toDate = it) },
                        label = { Text("To (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("filter_to_date_input")
                    )
                }

                // Min & Max Amount
                Text("Amount Range ($currencySymbol)", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minAmountText,
                        onValueChange = { minAmountText = it },
                        label = { Text("Min Amount") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("filter_min_amount_input")
                    )
                    OutlinedTextField(
                        value = maxAmountText,
                        onValueChange = { maxAmountText = it },
                        label = { Text("Max Amount") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("filter_max_amount_input")
                    )
                }

                // Hashtag Filter
                if (hashtagSummaries.isNotEmpty()) {
                    Text("Hashtag", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChipPill(
                            label = "All Hashtags",
                            selected = draft.hashtag.isNullOrBlank(),
                            palette = palette,
                            onClick = { draft = draft.copy(hashtag = null) }
                        )
                        hashtagSummaries.forEach { h ->
                            val sel = draft.hashtag.equals(h.tag, ignoreCase = true)
                            FilterChipPill(
                                label = h.tag,
                                selected = sel,
                                palette = palette,
                                onClick = { draft = draft.copy(hashtag = if (sel) null else h.tag) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        onApply(
                            draft.copy(
                                minAmount = minAmountText.toDoubleOrNull(),
                                maxAmount = maxAmountText.toDoubleOrNull()
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("filter_sheet_apply_button")
                ) {
                    Text("Apply Filters ($previewCount matching)", color = palette.background, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    palette: ThemePalette,
    onClick: () -> Unit,
    tag: String? = null
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.primary else palette.surface)
            .border(1.dp, if (selected) palette.primary else palette.surfaceBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp)
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) palette.background else palette.textPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}
