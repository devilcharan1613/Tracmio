package com.tracmio.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tracmio.app.data.local.*
import com.tracmio.app.data.repository.FinanceRepository
import com.tracmio.app.data.services.NativeStatementPdf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
class TracmioAuditAndUpgradeTest {

    @Test
    fun transactionFilterEngineHandlesAllFiltersSortOrdersAndDatePresets() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 17, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = nowCal.timeInMillis
        val yesterday = now - 1L * 86_400_000L
        val tenDaysAgo = now - 10L * 86_400_000L
        val accountsMap = mapOf(1L to "HDFC Bank", 2L to "Cash Wallet")

        val txs = listOf(
            TransactionEntity(
                id = 1L,
                accountId = 1L,
                type = "EXPENSE",
                amount = 450.0,
                amountPaise = 45_000L,
                category = "Food & Chai",
                subcategory = "Lunch",
                note = "Team lunch #office",
                hashtags = "#office",
                paymentMethod = "UPI",
                upiApp = "GPay",
                timestamp = now
            ),
            TransactionEntity(
                id = 2L,
                accountId = 2L,
                type = "INCOME",
                amount = 15000.0,
                amountPaise = 1_500_000L,
                category = "Family & Income",
                subcategory = "Allowance",
                note = "Monthly stipend",
                paymentMethod = "Bank Transfer",
                timestamp = yesterday
            ),
            TransactionEntity(
                id = 3L,
                accountId = 1L,
                transferAccountId = 2L,
                type = "TRANSFER",
                amount = 2000.0,
                amountPaise = 200_000L,
                category = "Transfer",
                note = "ATM withdrawal",
                paymentMethod = "Bank Transfer",
                timestamp = tenDaysAgo
            ),
            TransactionEntity(
                id = 4L,
                accountId = 2L,
                type = "LEND",
                amount = 800.0,
                amountPaise = 80_000L,
                category = "Other",
                note = "Lent to Arjun #friend",
                hashtags = "#friend",
                paymentMethod = "Cash",
                timestamp = yesterday - 1000L
            )
        )

        // Type filter
        assertEquals(
            1,
            TransactionFilterEngine.filterAndSort(txs, accountsMap, TransactionFilterCriteria(txType = "EXPENSE")).size
        )
        assertEquals(
            1,
            TransactionFilterEngine.filterAndSort(txs, accountsMap, TransactionFilterCriteria(txType = "TRANSFER")).size
        )

        // Category + Subcategory filter
        val subFiltered = TransactionFilterEngine.filterAndSort(
            txs,
            accountsMap,
            TransactionFilterCriteria(category = "Food & Chai", subcategory = "Lunch")
        )
        assertEquals(1, subFiltered.size)
        assertEquals(1L, subFiltered.first().id)

        // Payment Method + Amount Min/Max + Hashtag filter
        val complexCriteria = TransactionFilterCriteria(
            paymentMethod = "UPI",
            minAmount = 100.0,
            maxAmount = 500.0,
            hashtag = "#office"
        )
        assertEquals(3, TransactionFilterEngine.activeFilterCount(complexCriteria))
        val complexResult = TransactionFilterEngine.filterAndSort(txs, accountsMap, complexCriteria)
        assertEquals(1, complexResult.size)
        assertEquals(1L, complexResult.first().id)

        // Sort orders
        val byHighest = TransactionFilterEngine.filterAndSort(
            txs,
            accountsMap,
            TransactionFilterCriteria(sortOrder = TransactionSortOrder.HIGHEST_AMOUNT)
        )
        assertEquals(15000.0, byHighest.first().amount, 0.01)

        val byOldest = TransactionFilterEngine.filterAndSort(
            txs,
            accountsMap,
            TransactionFilterCriteria(sortOrder = TransactionSortOrder.OLDEST)
        )
        assertEquals(3L, byOldest.first().id)

        // Export presets & summary
        val todayExport = TransactionFilterEngine.filterForExport(
            transactions = txs,
            preset = ExportDatePreset.TODAY,
            customFrom = "",
            customTo = "",
            baseCriteria = null,
            accountNamesById = accountsMap,
            applyActiveFilters = false,
            nowMillis = now
        )
        assertEquals(1, todayExport.size)

        val weekExport = TransactionFilterEngine.filterForExport(
            transactions = txs,
            preset = ExportDatePreset.THIS_WEEK,
            customFrom = "",
            customTo = "",
            baseCriteria = null,
            accountNamesById = accountsMap,
            applyActiveFilters = false,
            nowMillis = now
        )
        assertEquals(3, weekExport.size)

        val customExport = TransactionFilterEngine.filterForExport(
            transactions = txs,
            preset = ExportDatePreset.CUSTOM,
            customFrom = "2026-06-16",
            customTo = "2026-06-17",
            baseCriteria = null,
            accountNamesById = accountsMap,
            applyActiveFilters = false,
            nowMillis = now
        )
        assertEquals(3, customExport.size)

        val summary = TransactionFilterEngine.summarizeExport(customExport)
        assertEquals(3, summary.recordCount)
        assertEquals(15000.0, summary.totalIncome, 0.01)
        assertEquals(450.0, summary.totalExpense, 0.01)
        assertEquals(14550.0, summary.netAmount, 0.01)
    }

    @Test
    fun exportServicesProduceValidXlsxCsvAndPdfPayloads() {
        val acc = AccountEntity(id = 1L, name = "Main Bank", accountType = "Bank", balance = 10000.0)
        val txs = listOf(
            TransactionEntity(
                id = 1L,
                accountId = 1L,
                type = "INCOME",
                amount = 5000.0,
                amountPaise = 500_000L,
                category = "Family & Income",
                note = "Freelance",
                timestamp = System.currentTimeMillis()
            ),
            TransactionEntity(
                id = 2L,
                accountId = 1L,
                type = "EXPENSE",
                amount = 1200.0,
                amountPaise = 120_000L,
                category = "Food & Chai",
                note = "Groceries",
                timestamp = System.currentTimeMillis()
            )
        )

        val xlsxBytes = XlsxExporter.createWorkbookBytes(listOf(acc), txs)
        assertTrue(xlsxBytes.size > 200)
        assertEquals('P'.code.toByte(), xlsxBytes[0])
        assertEquals('K'.code.toByte(), xlsxBytes[1])

        val csv = CsvParser.exportTransactionsToCsv(txs)
        assertTrue(csv.contains("Freelance"))
        assertTrue(csv.contains("Groceries"))

        // PdfDocument JNI byte rendering requires Android framework libandroid_runtime on device/emulator;
        // verify full StatementPdfPlan layout, totals, and paginated transaction lines on JVM.
        val pdfPlan = NativeStatementPdf.buildStatementPlan(listOf(acc), txs)
        assertTrue(pdfPlan.pages.isNotEmpty())
        assertEquals(5000.0, pdfPlan.totalIncome, 0.01)
        assertEquals(1200.0, pdfPlan.totalExpense, 0.01)
        val allText = pdfPlan.pages.flatMap { it.lines }.joinToString("\n") { it.text }
        assertTrue(allText.contains("Freelance"))
        assertTrue(allText.contains("Groceries"))
    }

    @Test
    fun dashboardCustomizationAndSubcategoryPreferencesPersistAndReset() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PreferencesAndThemeStore(context)
        store.resetDashboardCards()

        val initial = store.getDashboardCards()
        assertEquals(
            listOf(
                DashboardCardId.TOTAL_BALANCE,
                DashboardCardId.SAFE_TO_SPEND,
                DashboardCardId.MONTHLY_PACE,
                DashboardCardId.QUICK_STATS,
                DashboardCardId.RECENT_TRANSACTIONS,
                DashboardCardId.ACCOUNTS_STRIP
            ),
            initial.filter { it.visible }.map { it.id }
        )
        assertFalse(initial.first { it.id == DashboardCardId.QUICK_SPEND_CHIPS }.visible)
        assertFalse(initial.first { it.id == DashboardCardId.QUICK_INTELLIGENCE }.visible)
        assertFalse(initial.first { it.id == DashboardCardId.SMS_QUICK_LOG }.visible)

        val toggled = initial.map {
            when (it.id) {
                DashboardCardId.SMS_QUICK_LOG -> it.copy(visible = true)
                DashboardCardId.ACCOUNTS_STRIP -> it.copy(visible = false)
                else -> it
            }
        }
        val reordered = toggled.toMutableList().apply {
            val idx = indexOfFirst { it.id == DashboardCardId.QUICK_STATS }
            val item = removeAt(idx)
            add(1, item)
        }
        store.saveDashboardCards(reordered)

        val reloaded = store.getDashboardCards()
        assertEquals(DashboardCardId.QUICK_STATS, reloaded[1].id)
        assertTrue(reloaded.first { it.id == DashboardCardId.SMS_QUICK_LOG }.visible)
        assertFalse(reloaded.first { it.id == DashboardCardId.ACCOUNTS_STRIP }.visible)

        store.resetDashboardCards()
        val afterReset = store.getDashboardCards()
        assertEquals(DEFAULT_DASHBOARD_CARDS, afterReset)

        // Custom subcategories persist
        store.saveCustomSubcategories(mapOf("Food & Chai" to listOf("Filter Coffee", "Late Dinner")))
        val subs = store.getCustomSubcategories()
        assertTrue(subs["Food & Chai"]?.contains("Filter Coffee") == true)
    }

    @Test
    fun accountArchiveRestoreCategoryReassignmentAndDashboardBackupRoundTripWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PreferencesAndThemeStore(context)
        val db = Room.inMemoryDatabaseBuilder(context, TracmioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = FinanceRepository(db)
            val bankId = repo.insertAccount(AccountEntity(name = "HDFC", accountType = "Bank", balance = 5000.0, balancePaise = 500_000L))
            val walletId = repo.insertAccount(AccountEntity(name = "Paytm Wallet", accountType = "Wallet", balance = 800.0, balancePaise = 80_000L))

            // Add transaction linked to walletId
            repo.insertTransaction(
                TransactionEntity(
                    accountId = walletId,
                    type = "EXPENSE",
                    amount = 200.0,
                    amountPaise = 20_000L,
                    category = "Custom Gaming",
                    note = "Steam purchase"
                )
            )

            // Archive walletId: hidden from active accounts, present in allAccountsIncludingArchived, transaction preserved!
            val walletAcc = repo.getAccountById(walletId)!!
            repo.archiveAccount(walletAcc)
            assertEquals(1, repo.accounts.first().size)
            val allWithArchived = repo.allAccountsIncludingArchived.first()
            assertEquals(2, allWithArchived.size)
            assertTrue(allWithArchived.first { it.id == walletId }.isArchived)
            assertEquals(1, repo.transactions.first().size)

            // Restore archived wallet
            repo.restoreArchivedAccount(walletId)
            assertEquals(2, repo.accounts.first().size)
            assertFalse(repo.getAccountById(walletId)!!.isArchived)

            // Built-in categories are protected from deletion
            assertTrue(isBuiltInCategory("Food & Chai"))
            assertTrue(
                runCatching {
                    repo.deleteCustomCategoryWithReassignment(null, "Food & Chai", "Other")
                }.isFailure
            )

            // Custom category deletion atomically reassigns transactions and budgets
            val customCatId = repo.insertCategory(CategoryEntity(name = "Custom Gaming", type = "EXPENSE", icon = "🎮", colorHex = "#A855F7"))
            repo.upsertBudget("Custom Gaming", 2000.0, "2026-12")
            val customCatEntity = repo.categories.first().first { it.id == customCatId }
            val reassignedCount = repo.deleteCustomCategoryWithReassignment(
                entity = customCatEntity,
                categoryName = "Custom Gaming",
                targetCategory = "Entertainment"
            )
            assertEquals(1, reassignedCount)
            assertEquals("Entertainment", repo.transactions.first().first().category)
            assertEquals("Entertainment", repo.budgets.first().first().category)
            assertFalse(repo.categories.first().any { it.name.equals("Custom Gaming", ignoreCase = true) })

            // Backup & restore round-trip includes dashboardCards customization and archived accounts
            repo.archiveAccount(walletAcc)
            val customCards = DEFAULT_DASHBOARD_CARDS.map {
                if (it.id == DashboardCardId.QUICK_SPEND_CHIPS) it.copy(visible = true) else it
            }.reversed()
            val backupJson = com.tracmio.app.data.services.NativeBackupService.buildFullBackupJson(
                state = NativeTracmioUiState(
                    accounts = repo.accounts.first(),
                    archivedAccounts = repo.allAccountsIncludingArchived.first().filter { it.isArchived },
                    transactions = repo.transactions.first(),
                    dashboardCards = customCards
                ),
                settings = com.tracmio.app.ui.nativeapp.LiquidGlassSettings()
            )
            val parsedRoot = org.json.JSONObject(backupJson)
            assertEquals(31, parsedRoot.getInt("versionCode"))
            val restoredCards = store.parseDashboardCardsJson(parsedRoot.optJSONArray("dashboardCards"))
            assertEquals(customCards, restoredCards)
        } finally {
            db.close()
        }
    }

    @Test
    fun roomCategoryCrudAtomicTransferAndBackupRoundTripWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, TracmioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = FinanceRepository(db)
            val bankId = repo.insertAccount(AccountEntity(name = "HDFC", accountType = "Bank", balance = 5000.0, balancePaise = 500_000L))
            val cashId = repo.insertAccount(AccountEntity(name = "Cash", accountType = "Cash", balance = 500.0, balancePaise = 50_000L))

            // Category CRUD & rename propagation
            val catId = repo.insertCategory(CategoryEntity(name = "Coffee & Snacks", type = "EXPENSE", icon = "☕", colorHex = "#00F5D4"))
            assertTrue(catId > 0L)
            repo.insertTransaction(
                TransactionEntity(
                    accountId = bankId,
                    type = "EXPENSE",
                    amount = 150.0,
                    amountPaise = 15_000L,
                    category = "Coffee & Snacks",
                    note = "Cold brew"
                )
            )
            repo.renameTransactionCategory("Coffee & Snacks", "Cafe & Drinks")
            val txsAfterRename = repo.transactions.first()
            assertEquals("Cafe & Drinks", txsAfterRename.first().category)

            // Atomic transfer pair keeps combined balance unchanged
            repo.runInTransaction {
                repo.insertTransaction(
                    TransactionEntity(
                        accountId = bankId,
                        transferAccountId = cashId,
                        type = "TRANSFER_OUT",
                        amount = 1000.0,
                        amountPaise = 100_000L,
                        category = "Transfer",
                        note = "ATM",
                        transferId = "tx_atomic_1"
                    )
                )
                repo.insertTransaction(
                    TransactionEntity(
                        accountId = cashId,
                        transferAccountId = bankId,
                        type = "TRANSFER_IN",
                        amount = 1000.0,
                        amountPaise = 100_000L,
                        category = "Transfer",
                        note = "ATM",
                        transferId = "tx_atomic_1"
                    )
                )
            }
            val accounts = repo.accounts.first()
            val allTxns = repo.transactions.first()
            val bankBal = FinancialCalculator.balance(accounts.first { it.id == bankId }, allTxns)
            val cashBal = FinancialCalculator.balance(accounts.first { it.id == cashId }, allTxns)
            assertEquals(3850.0, bankBal, 0.01)
            assertEquals(1500.0, cashBal, 0.01)

            // Backup & restore roundtrip preserves categories and transactions
            val json = com.tracmio.app.data.services.NativeBackupService.buildFullBackupJson(
                state = NativeTracmioUiState(accounts = accounts, transactions = allTxns),
                settings = com.tracmio.app.ui.nativeapp.LiquidGlassSettings(),
                categories = repo.categories.first()
            )
            repo.clearAllTablesForReset()
            assertEquals(0, repo.accounts.first().size)

            val report = repo.restoreBackupJson(json, FinanceRepository.BackupRestoreMode.CLEAN_REPLACE)
            assertTrue(report.insertedCount >= 5)
            assertEquals(2, repo.accounts.first().size)
            assertTrue(repo.categories.first().any { it.name == "Coffee & Snacks" })
            assertEquals(3, repo.transactions.first().size)

            // Delete category
            val cat = repo.categories.first().first { it.name == "Coffee & Snacks" }
            repo.deleteCategory(cat)
            assertFalse(repo.categories.first().any { it.id == cat.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun incomeAndExpenseDistributionFiltersSeparately() {
        val now = System.currentTimeMillis()
        val txs = listOf(
            TransactionEntity(id = 1L, accountId = 1L, type = "EXPENSE", amount = 300.0, category = "Food & Chai", timestamp = now),
            TransactionEntity(id = 2L, accountId = 1L, type = "INCOME", amount = 4000.0, category = "Family & Income", timestamp = now)
        )
        val expMap = NativeLedgerCalculator.computeSpendingDistribution(txs, emptyList(), SpendingChartWindow.MONTHLY, now, typeFilter = "EXPENSE")
        val incMap = NativeLedgerCalculator.computeSpendingDistribution(txs, emptyList(), SpendingChartWindow.MONTHLY, now, typeFilter = "INCOME")
        assertEquals(1, expMap.size)
        assertEquals(300.0, expMap["Food & Chai"] ?: 0.0, 0.01)
        assertEquals(1, incMap.size)
        assertEquals(4000.0, incMap["Family & Income"] ?: 0.0, 0.01)
    }


    @Test
    fun manifestKeepsOfflinePrivacyAndDisablesPlatformBackup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val requestedPermissions = packageInfo.requestedPermissions.orEmpty().toSet()

        assertFalse("Tracmio must not request network access", requestedPermissions.contains("android.permission.INTERNET"))
        assertFalse("Tracmio must not request network-state access", requestedPermissions.contains("android.permission.ACCESS_NETWORK_STATE"))

        val applicationInfo = context.packageManager.getApplicationInfo(context.packageName, 0)
        assertEquals(
            "Financial records must not be included in Android's automatic app backup",
            0,
            applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP
        )
    }

    @Test
    fun appReceiversAndFileProviderKeepExplicitExportBoundaries() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val packageManager = context.packageManager
        val packageInfo = packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_RECEIVERS
        )
        val receivers = packageInfo.receivers.orEmpty().associateBy { it.name }

        fun receiver(name: String) = receivers["${context.packageName}.$name"]
            ?: fail("Expected receiver ${context.packageName}.$name to be declared")

        // Read the public Android framework field reflectively to remain compatible
        // with the compile-time stubs used by the project's Robolectric test target.
        fun isExported(componentInfo: Any): Boolean =
            componentInfo.javaClass.getField("exported").getBoolean(componentInfo)

        assertFalse("Daily reminders are app-internal", isExported(receiver("DailyReminderReceiver")))
        assertFalse("Notification actions are app-internal", isExported(receiver("ReminderNotificationActionReceiver")))
        assertFalse("Event reminders are app-internal", isExported(receiver("EventReminderReceiver")))
        assertTrue(
            "Boot receiver must remain exported for protected system broadcasts",
            isExported(receiver("ReminderBootReceiver"))
        )

        val provider = packageManager.getProviderInfo(
            android.content.ComponentName(
                context.packageName,
                "androidx.core.content.FileProvider"
            ),
            0
        )
        assertFalse("Shared files must be exposed only through temporary URI grants", isExported(provider))
        assertTrue("FileProvider must grant URI permissions", provider.grantUriPermissions)
    }


    @Test
    fun launcherActivityRemainsExplicitlyExportedForAndroidEntryPoint() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_ACTIVITIES
        )
        val launcher = packageInfo.activities.orEmpty().firstOrNull {
            it.name == "${context.packageName}.MainActivity"
        }

        assertNotNull("MainActivity must remain declared as the app entry point", launcher)
        assertTrue(
            "Android must be able to launch the explicitly exported main activity",
            launcher!!.javaClass.getField("exported").getBoolean(launcher)
        )
    }

}
