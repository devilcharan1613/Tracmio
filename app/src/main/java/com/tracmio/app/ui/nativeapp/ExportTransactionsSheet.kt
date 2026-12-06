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
import com.tracmio.app.data.*
import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.TransactionEntity
import com.tracmio.app.data.services.NativeStatementPdf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExportTransactionsSheet(
    title: String = "Export Transactions",
    accounts: List<AccountEntity>,
    allTransactions: List<TransactionEntity>,
    activeCriteria: TransactionFilterCriteria? = null,
    scopedAccount: AccountEntity? = null,
    currencySymbol: String,
    palette: ThemePalette,
    hostCallbacks: NativeHostCallbacks?,
    onDismiss: () -> Unit
) {
    val accountNamesById = remember(accounts) { accounts.associate { it.id to it.name } }
    val hasActiveFilters = remember(activeCriteria) {
        activeCriteria != null &&
            (TransactionFilterEngine.activeFilterCount(activeCriteria) > 0 || activeCriteria.searchQuery.isNotBlank())
    }

    var selectedPreset by remember {
        mutableStateOf(if (hasActiveFilters) ExportDatePreset.ALL else ExportDatePreset.THIS_MONTH)
    }
    var customFrom by remember { mutableStateOf(activeCriteria?.fromDate ?: "") }
    var customTo by remember { mutableStateOf(activeCriteria?.toDate ?: "") }
    var selectedFormat by remember { mutableStateOf(ExportFormat.XLSX) }
    var applyActiveFilters by remember { mutableStateOf(hasActiveFilters || scopedAccount != null) }
    var feedbackMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val effectiveCriteria = remember(activeCriteria, scopedAccount) {
        when {
            scopedAccount != null -> (activeCriteria ?: TransactionFilterCriteria()).copy(accountId = scopedAccount.id)
            else -> activeCriteria
        }
    }

    val exportTransactions = remember(
        allTransactions,
        selectedPreset,
        customFrom,
        customTo,
        effectiveCriteria,
        accountNamesById,
        applyActiveFilters
    ) {
        TransactionFilterEngine.filterForExport(
            transactions = allTransactions,
            preset = selectedPreset,
            customFrom = customFrom,
            customTo = customTo,
            baseCriteria = effectiveCriteria,
            accountNamesById = accountNamesById,
            applyActiveFilters = applyActiveFilters
        )
    }

    val exportAccounts = remember(accounts, scopedAccount) {
        if (scopedAccount != null) listOf(scopedAccount) else accounts
    }

    val preview = remember(exportTransactions) {
        TransactionFilterEngine.summarizeExport(exportTransactions)
    }

    val customRangeInvalid = remember(selectedPreset, customFrom, customTo) {
        if (selectedPreset != ExportDatePreset.CUSTOM) {
            false
        } else {
            val fromValid = customFrom.isBlank() || TransactionFilterEngine.parseDateStartMillis(customFrom) != null
            val toValid = customTo.isBlank() || TransactionFilterEngine.parseDateEndMillis(customTo) != null
            val fromMs = TransactionFilterEngine.parseDateStartMillis(customFrom)
            val toMs = TransactionFilterEngine.parseDateEndMillis(customTo)
            !fromValid || !toValid || (fromMs != null && toMs != null && fromMs > toMs)
        }
    }

    fun buildExportFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val prefix = scopedAccount?.name
            ?.lowercase(Locale.US)
            ?.replace(Regex("[^a-z0-9]+"), "_")
            ?.trim('_')
            ?.takeIf { it.isNotBlank() }
            ?: "tracmio_transactions"
        return "${prefix}_${stamp}.${selectedFormat.extension}"
    }

    fun generateBytesOrError(): Result<ByteArray> = runCatching {
        check(exportTransactions.isNotEmpty()) { "No matching transactions to export for this range." }
        check(!customRangeInvalid) { "Enter valid YYYY-MM-DD dates where From <= To." }
        when (selectedFormat) {
            ExportFormat.XLSX -> XlsxExporter.createWorkbookBytes(exportAccounts, exportTransactions)
            ExportFormat.CSV -> CsvParser.exportTransactionsToCsv(exportTransactions).toByteArray(Charsets.UTF_8)
            ExportFormat.PDF -> NativeStatementPdf.buildStatementPdfResult(
                accounts = exportAccounts,
                transactions = exportTransactions,
                currencySymbol = currencySymbol
            ).bytes
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .testTag("export_transactions_sheet")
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
                .weight(5.2f),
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
                    Column {
                        Text(
                            "📥 $title",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        if (scopedAccount != null) {
                            Text(
                                "Account: ${scopedAccount.name} (${scopedAccount.accountType})",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text("✕ Close", color = palette.textSecondary, fontWeight = FontWeight.Bold)
                    }
                }

                // Date Range Presets
                Text("Date Range", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ExportDatePreset.TODAY,
                        ExportDatePreset.THIS_WEEK,
                        ExportDatePreset.THIS_MONTH,
                        ExportDatePreset.CUSTOM,
                        ExportDatePreset.ALL
                    ).forEach { preset ->
                        val sel = selectedPreset == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) palette.primary else palette.surface)
                                .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { selectedPreset = preset }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("export_preset_${preset.name.lowercase(Locale.US)}")
                        ) {
                            Text(
                                preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) palette.background else palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (selectedPreset == ExportDatePreset.CUSTOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customFrom,
                            onValueChange = { customFrom = it },
                            label = { Text("From (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("export_custom_from_input")
                        )
                        OutlinedTextField(
                            value = customTo,
                            onValueChange = { customTo = it },
                            label = { Text("To (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("export_custom_to_input")
                        )
                    }
                    if (customRangeInvalid) {
                        Text(
                            "Enter valid YYYY-MM-DD dates (From must be on or before To).",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFB7185),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (hasActiveFilters && scopedAccount == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Apply Active Ledger Filters", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text(
                                "Respects selected type, account, category, method, amount & tags",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = applyActiveFilters,
                            onCheckedChange = { applyActiveFilters = it }
                        )
                    }
                }

                // File Format Selector
                Text("Export Format", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExportFormat.entries.forEach { fmt ->
                        val sel = selectedFormat == fmt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (sel) palette.primary else palette.surface)
                                .border(1.dp, if (sel) palette.primary else palette.surfaceBorder, RoundedCornerShape(14.dp))
                                .clickable { selectedFormat = fmt }
                                .padding(vertical = 10.dp)
                                .testTag("export_format_${fmt.name.lowercase(Locale.US)}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                fmt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) palette.background else palette.textPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Live Export Preview Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.surfaceBorder, RoundedCornerShape(18.dp))
                        .testTag("export_preview_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Export Preview", fontWeight = FontWeight.ExtraBold, color = palette.primary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Records", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                Text(
                                    "${preview.recordCount}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total Income", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                Text(
                                    "+$currencySymbol${"%,.2f".format(preview.totalIncome)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF34D399)
                                )
                            }
                        }
                        HorizontalDivider(color = palette.surfaceBorder)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Total Expense", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                Text(
                                    "-$currencySymbol${"%,.2f".format(preview.totalExpense)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFB7185)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Net Amount", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                val netSign = if (preview.netAmount >= 0.0) "+" else "-"
                                Text(
                                    "$netSign$currencySymbol${"%,.2f".format(kotlin.math.abs(preview.netAmount))}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (preview.netAmount >= 0.0) palette.primary else Color(0xFFFB7185)
                                )
                            }
                        }
                    }
                }

                feedbackMessage?.let { (ok, msg) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (ok) palette.primary.copy(alpha = 0.16f) else Color(0xFFFB7185).copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (ok) palette.primary else Color(0xFFFB7185),
                                RoundedCornerShape(12.dp)
                            )
                            .testTag("export_status_banner")
                    ) {
                        Text(
                            msg,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ok) palette.primary else Color(0xFFFB7185),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Save / Share / Open Buttons
                val actionsEnabled = hostCallbacks != null && preview.recordCount > 0 && !customRangeInvalid
                Button(
                    enabled = actionsEnabled,
                    onClick = {
                        if (hostCallbacks == null) return@Button
                        val fileName = buildExportFileName()
                        when (selectedFormat) {
                            ExportFormat.XLSX -> hostCallbacks.exportTransactionsWorkbookXlsx(
                                fileName = fileName,
                                accounts = exportAccounts,
                                transactions = exportTransactions
                            ) { ok, msg -> feedbackMessage = ok to msg }
                            ExportFormat.CSV -> hostCallbacks.exportTransactionsCsv(
                                fileName = fileName,
                                transactions = exportTransactions
                            ) { ok, msg -> feedbackMessage = ok to msg }
                            ExportFormat.PDF -> hostCallbacks.exportTransactionsPdf(
                                fileName = fileName,
                                accounts = exportAccounts,
                                transactions = exportTransactions
                            ) { ok, msg -> feedbackMessage = ok to msg }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_save_button")
                ) {
                    Text("💾 Save ${selectedFormat.label}", color = palette.background, fontWeight = FontWeight.ExtraBold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = actionsEnabled,
                        onClick = {
                            if (hostCallbacks == null) return@OutlinedButton
                            val bytesRes = generateBytesOrError()
                            bytesRes.onSuccess { bytes ->
                                val shareRes = hostCallbacks.shareExportFile(buildExportFileName(), selectedFormat.mimeType, bytes)
                                shareRes.onSuccess { feedbackMessage = true to it }
                                    .onFailure { feedbackMessage = false to (it.localizedMessage ?: "Share failed") }
                            }.onFailure {
                                feedbackMessage = false to (it.localizedMessage ?: "Unable to prepare export")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("export_share_button")
                    ) {
                        Text("📤 Share", color = palette.primary, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        enabled = actionsEnabled,
                        onClick = {
                            if (hostCallbacks == null) return@OutlinedButton
                            val bytesRes = generateBytesOrError()
                            bytesRes.onSuccess { bytes ->
                                val openRes = hostCallbacks.openExportFile(buildExportFileName(), selectedFormat.mimeType, bytes)
                                openRes.onSuccess { feedbackMessage = true to it }
                                    .onFailure { feedbackMessage = false to (it.localizedMessage ?: "No viewer app available") }
                            }.onFailure {
                                feedbackMessage = false to (it.localizedMessage ?: "Unable to open export")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("export_open_button")
                    ) {
                        Text("📂 Open", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }

                if (selectedFormat == ExportFormat.PDF && hostCallbacks != null) {
                    TextButton(
                        enabled = preview.recordCount > 0 && !customRangeInvalid,
                        onClick = {
                            hostCallbacks.printStatement(exportAccounts, exportTransactions)
                            feedbackMessage = true to "Sent PDF statement to Android Print / Save as PDF"
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text("🖨️ Print via System Print Manager", color = palette.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
