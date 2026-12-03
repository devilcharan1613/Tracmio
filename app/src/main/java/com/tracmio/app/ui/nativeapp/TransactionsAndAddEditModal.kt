package com.tracmio.app.ui.nativeapp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tracmio.app.data.MoneyPaise
import com.tracmio.app.data.NativeLedgerCalculator
import com.tracmio.app.data.NativeTracmioUiState
import com.tracmio.app.data.TransactionFilterCriteria
import com.tracmio.app.data.TransactionFilterEngine
import com.tracmio.app.data.TransactionSortOrder
import com.tracmio.app.data.local.TransactionEntity
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TransactionsListScreen(
    state: NativeTracmioUiState,
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    viewModel: NativeTracmioViewModel,
    hostCallbacks: NativeHostCallbacks? = null,
    initialSearchQuery: String = "",
    onConsumeInitialSearchQuery: () -> Unit = {},
    initialCategoryFilter: String? = null,
    onConsumeInitialCategoryFilter: () -> Unit = {},
    onQuickAdd: () -> Unit = {},
    onOpenReceipt: (TransactionEntity) -> Unit
) {
    val curr = settings.currencySymbol
    val mask = settings.privacyMaskActive
    val stealth = settings.stealthModeActive

    var criteria by remember { mutableStateOf(TransactionFilterCriteria()) }
    var searchExpanded by remember { mutableStateOf(true) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var hashtagModalTag by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSearchQuery) {
        if (initialSearchQuery.isNotBlank()) {
            criteria = criteria.copy(searchQuery = initialSearchQuery)
            searchExpanded = true
            onConsumeInitialSearchQuery()
        }
    }

    LaunchedEffect(initialCategoryFilter) {
        if (!initialCategoryFilter.isNullOrBlank()) {
            criteria = criteria.copy(category = initialCategoryFilter, subcategory = null)
            onConsumeInitialCategoryFilter()
        }
    }

    val accountNamesById = remember(state.accounts) {
        state.accounts.associate { it.id to it.name }
    }

    val hashtagSummaries = remember(state.transactions) {
        NativeLedgerCalculator.summarizeHashtags(state.transactions)
    }

    val filteredList = remember(state.transactions, accountNamesById, criteria) {
        TransactionFilterEngine.filterAndSort(
            transactions = state.transactions,
            accountNamesById = accountNamesById,
            criteria = criteria
        )
    }

    val activeFilterCount = remember(criteria) {
        TransactionFilterEngine.activeFilterCount(criteria)
    }

    val clearAllFilters = {
        criteria = TransactionFilterCriteria(sortOrder = criteria.sortOrder)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("transactions_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Transactions Header: Title + Result Count + Search/Filter/Sort/Export/Add actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Transactions",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )
                            Text(
                                "${filteredList.size} of ${state.transactions.size} transactions",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("transactions_result_count")
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { searchExpanded = !searchExpanded },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (searchExpanded) palette.primary.copy(alpha = 0.20f) else palette.surfaceElevated)
                                    .border(1.dp, palette.surfaceBorder, CircleShape)
                                    .testTag("transactions_search_toggle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search transactions",
                                    tint = palette.primary
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showSortMenu = true },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(palette.surfaceElevated)
                                        .border(1.dp, palette.surfaceBorder, CircleShape)
                                        .testTag("transactions_sort_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SwapVert,
                                        contentDescription = "Sort transactions",
                                        tint = palette.textPrimary
                                    )
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false }
                                ) {
                                    TransactionSortOrder.entries.forEach { order ->
                                        val selected = criteria.sortOrder == order
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    (if (selected) "✓ " else "") + order.label,
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                                    color = if (selected) palette.primary else palette.textPrimary
                                                )
                                            },
                                            onClick = {
                                                criteria = criteria.copy(sortOrder = order)
                                                showSortMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { showExportSheet = true },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceElevated)
                                    .border(1.dp, palette.primary.copy(alpha = 0.55f), CircleShape)
                                    .testTag("transactions_export_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Export transactions",
                                    tint = palette.primary
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.primary,
                                modifier = Modifier
                                    .height(40.dp)
                                    .clickable(onClick = onQuickAdd)
                                    .testTag("transactions_add_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add transaction",
                                        tint = palette.background,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Add",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.background,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    // Filter Bar + Sort summary row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showFilterSheet = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activeFilterCount > 0) palette.primary else palette.surfaceElevated
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(38.dp).testTag("transactions_filter_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filter transactions",
                                tint = if (activeFilterCount > 0) palette.background else palette.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters",
                                color = if (activeFilterCount > 0) palette.background else palette.primary,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        Text(
                            "Sort: ${criteria.sortOrder.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showSortMenu = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Inline Search Input
            if (searchExpanded) {
                item {
                    OutlinedTextField(
                        value = criteria.searchQuery,
                        onValueChange = { criteria = criteria.copy(searchQuery = it) },
                        placeholder = {
                            Text(
                                "Search notes, categories, #tags, UPI, amounts...",
                                color = palette.textSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search transactions",
                                tint = palette.primary
                            )
                        },
                        trailingIcon = {
                            if (criteria.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { criteria = criteria.copy(searchQuery = "") }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = palette.textSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.primary,
                            unfocusedBorderColor = palette.surfaceBorder,
                            focusedContainerColor = palette.surface.copy(alpha = 0.72f),
                            unfocusedContainerColor = palette.surface.copy(alpha = 0.56f),
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transactions_search_input")
                    )
                }
            }

            // Transaction Type Quick Filter Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "All",
                        "INCOME" to "Income",
                        "EXPENSE" to "Expense",
                        "TRANSFER" to "Transfer",
                        "BORROW" to "Borrow",
                        "LEND" to "Lend"
                    ).forEach { (typeKey, label) ->
                        val selected = criteria.txType.equals(typeKey, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.primary else palette.surfaceElevated,
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (selected) palette.primary else palette.surfaceBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { criteria = criteria.copy(txType = typeKey) }
                                .testTag("tx_type_chip_${typeKey.lowercase()}")
                        ) {
                            Text(
                                label,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) palette.background else palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Active Filter Chips Row + Clear All
            if (activeFilterCount > 0 || criteria.searchQuery.isNotBlank()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("transactions_active_filters_row"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!criteria.txType.equals("ALL", true)) {
                            ActiveFilterChip("Type: ${criteria.txType}", palette) {
                                criteria = criteria.copy(txType = "ALL")
                            }
                        }
                        criteria.accountId?.let { accId ->
                            ActiveFilterChip("Account: ${accountNamesById[accId] ?: "#$accId"}", palette) {
                                criteria = criteria.copy(accountId = null)
                            }
                        }
                        criteria.category?.takeIf { it.isNotBlank() }?.let { cat ->
                            ActiveFilterChip("Category: $cat", palette) {
                                criteria = criteria.copy(category = null, subcategory = null)
                            }
                        }
                        criteria.subcategory?.takeIf { it.isNotBlank() }?.let { sub ->
                            ActiveFilterChip("Sub: $sub", palette) {
                                criteria = criteria.copy(subcategory = null)
                            }
                        }
                        criteria.paymentMethod?.takeIf { it.isNotBlank() }?.let { pm ->
                            ActiveFilterChip("Method: $pm", palette) {
                                criteria = criteria.copy(paymentMethod = null)
                            }
                        }
                        if (criteria.quickDateRange != "All dates") {
                            ActiveFilterChip("Date: ${criteria.quickDateRange}", palette) {
                                criteria = criteria.copy(quickDateRange = "All dates")
                            }
                        }
                        if (criteria.fromDate.isNotBlank() || criteria.toDate.isNotBlank()) {
                            ActiveFilterChip("${criteria.fromDate.ifBlank { "…" }} → ${criteria.toDate.ifBlank { "…" }}", palette) {
                                criteria = criteria.copy(fromDate = "", toDate = "")
                            }
                        }
                        if (criteria.minAmount != null || criteria.maxAmount != null) {
                            val minS = criteria.minAmount?.let { "$curr${"%,.0f".format(it)}" } ?: "0"
                            val maxS = criteria.maxAmount?.let { "$curr${"%,.0f".format(it)}" } ?: "∞"
                            ActiveFilterChip("Amount: $minS–$maxS", palette) {
                                criteria = criteria.copy(minAmount = null, maxAmount = null)
                            }
                        }
                        criteria.hashtag?.takeIf { it.isNotBlank() }?.let { tag ->
                            ActiveFilterChip("Tag: $tag", palette) {
                                criteria = criteria.copy(hashtag = null)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFB7185).copy(alpha = 0.2f),
                            modifier = Modifier
                                .border(1.dp, Color(0xFFFB7185), RoundedCornerShape(12.dp))
                                .clickable { clearAllFilters() }
                                .testTag("transactions_clear_all_filters")
                        ) {
                            Text(
                                "✕ Clear All",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFB7185),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // #Hashtag Expense Totals Strip (tap to filter; tap info badge to open summary modal)
            if (hashtagSummaries.isNotEmpty()) {
                item {
                    LiquidGlassComponents(settings = settings, palette = palette) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "🏷️ #Hashtag Filters & Totals",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.primary
                            )
                            Text(
                                "Tap to filter",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            hashtagSummaries.forEach { tagItem ->
                                val isSelected = criteria.hashtag.equals(tagItem.tag, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) palette.primary else palette.surfaceElevated,
                                    modifier = Modifier
                                        .border(
                                            1.dp,
                                            if (isSelected) palette.primary else palette.primary.copy(alpha = 0.45f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            criteria = criteria.copy(hashtag = if (isSelected) null else tagItem.tag)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            "${tagItem.tag} · $curr${"%,.0f".format(tagItem.totalExpense)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) palette.background else palette.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "ⓘ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) palette.background else palette.primary,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.clickable { hashtagModalTag = tagItem.tag }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (filteredList.isEmpty()) {
                item {
                    LiquidGlassComponents(settings = settings, palette = palette) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                "No transactions found for current filters.",
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                "Adjust your search or filters, or log a new transaction right away.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (activeFilterCount > 0 || criteria.searchQuery.isNotBlank()) {
                                    OutlinedButton(onClick = { clearAllFilters() }) {
                                        Text("Clear All Filters", color = Color(0xFFFB7185), fontWeight = FontWeight.Bold)
                                    }
                                }
                                Button(
                                    onClick = onQuickAdd,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                                ) {
                                    Text("+ Add Transaction", color = palette.background, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                val useDayHeaders = criteria.sortOrder == TransactionSortOrder.NEWEST || criteria.sortOrder == TransactionSortOrder.OLDEST
                if (useDayHeaders) {
                    val groupedByDay = filteredList.groupBy { tx ->
                        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(tx.timestamp))
                    }
                    groupedByDay.forEach { (dayLabel, dayTxns) ->
                        item(key = "header_$dayLabel") {
                            val dayNet = dayTxns.sumOf { tx ->
                                val isInc = tx.type.equals("INCOME", true) || tx.type.equals("BORROW", true) || tx.type.equals("TRANSFER_IN", true)
                                if (isInc) tx.amount else -tx.amount
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(dayLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = palette.primary)
                                Text(
                                    (if (dayNet >= 0) "+" else "-") + MoneyPaise.formatCurrency(kotlin.math.abs(dayNet), curr, stealth, mask),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dayNet >= 0) Color(0xFF34D399) else Color(0xFFFB7185)
                                )
                            }
                        }
                        itemsIndexed(dayTxns, key = { _, tx -> tx.id }) { rowIndex, tx ->
                            TransactionLedgerRow(
                                tx = tx,
                                accountName = accountNamesById[tx.accountId],
                                rowIndex = rowIndex,
                                settings = settings,
                                palette = palette,
                                curr = curr,
                                stealth = stealth,
                                mask = mask,
                                onClick = { onOpenReceipt(tx) }
                            )
                        }
                    }
                } else {
                    itemsIndexed(filteredList, key = { _, tx -> tx.id }) { rowIndex, tx ->
                        TransactionLedgerRow(
                            tx = tx,
                            accountName = accountNamesById[tx.accountId],
                            rowIndex = rowIndex,
                            settings = settings,
                            palette = palette,
                            curr = curr,
                            stealth = stealth,
                            mask = mask,
                            onClick = { onOpenReceipt(tx) }
                        )
                    }
                }
            }
        }

        if (showFilterSheet) {
            TransactionFilterSheet(
                state = state,
                initialCriteria = criteria,
                hashtagSummaries = hashtagSummaries,
                currencySymbol = curr,
                palette = palette,
                onApply = { updated ->
                    criteria = updated
                    showFilterSheet = false
                },
                onClearAll = {
                    clearAllFilters()
                    showFilterSheet = false
                },
                onDismiss = { showFilterSheet = false }
            )
        }

        if (showExportSheet) {
            ExportTransactionsSheet(
                title = "Export Transactions",
                accounts = state.accounts,
                allTransactions = state.transactions,
                activeCriteria = criteria,
                currencySymbol = curr,
                palette = palette,
                hostCallbacks = hostCallbacks,
                onDismiss = { showExportSheet = false }
            )
        }
    }

    hashtagModalTag?.let { tag ->
        val summary = hashtagSummaries.firstOrNull { it.tag.equals(tag, true) }
        AlertDialog(
            onDismissRequest = { hashtagModalTag = null },
            containerColor = palette.surfaceElevated,
            title = { Text("🏷️ Hashtag Summary: $tag", fontWeight = FontWeight.ExtraBold, color = palette.primary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Total Spent: $curr${"%,.2f".format(summary?.totalExpense ?: 0.0)}", color = Color(0xFFFB7185), fontWeight = FontWeight.Bold)
                    Text("Total Income: $curr${"%,.2f".format(summary?.totalIncome ?: 0.0)}", color = palette.primary, fontWeight = FontWeight.Bold)
                    Text("Matching Transactions: ${summary?.count ?: 0}", color = palette.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        criteria = criteria.copy(hashtag = tag)
                        hashtagModalTag = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text("Filter by $tag", color = palette.background, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { hashtagModalTag = null }) {
                    Text("Close", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ActiveFilterChip(
    label: String,
    palette: ThemePalette,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.primary.copy(alpha = 0.16f),
        modifier = Modifier
            .border(1.dp, palette.primary.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .clickable(onClick = onRemove)
    ) {
        Text(
            "$label ✕",
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            color = palette.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TransactionLedgerRow(
    tx: TransactionEntity,
    accountName: String?,
    rowIndex: Int,
    settings: LiquidGlassSettings,
    palette: ThemePalette,
    curr: String,
    stealth: Boolean,
    mask: Boolean,
    onClick: () -> Unit
) {
    val isIncome = tx.type.equals("INCOME", true) || tx.type.equals("BORROW", true) || tx.type.equals("TRANSFER_IN", true)
    val dateFormatted = remember(tx.timestamp) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(tx.timestamp))
    }
    StaggeredRowEntrance(index = rowIndex) {
        GlassCard(
            settings = settings,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tx.category, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                        if (tx.subcategory.isNotBlank()) {
                            Text("· ${tx.subcategory}", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                        }
                        if (!tx.attachmentUri.isNullOrBlank()) {
                            Text("📎", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    val accSuffix = if (!accountName.isNullOrBlank()) " · $accountName" else ""
                    Text("$dateFormatted · ${tx.paymentMethod}$accSuffix", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    if (tx.note.isNotBlank()) {
                        Text(tx.note, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    }
                }
                Text(
                    (if (isIncome) "+" else "-") + MoneyPaise.formatCurrency(tx.amount, curr, stealth, mask),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isIncome) palette.primary else Color(0xFFFB7185)
                )
            }
        }
    }
}
