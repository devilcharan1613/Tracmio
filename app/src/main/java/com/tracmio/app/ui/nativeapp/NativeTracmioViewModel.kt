package com.tracmio.app.ui.nativeapp

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tracmio.app.data.*
import com.tracmio.app.data.local.*
import com.tracmio.app.data.repository.FinanceRepository
import com.tracmio.app.data.security.AppLockManager
import com.tracmio.app.data.security.TracmioSecurityEngine
import com.tracmio.app.data.services.NativeBackupService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalCoroutinesApi::class)
class NativeTracmioViewModel(application: Application) : AndroidViewModel(application) {
    data class PendingBackupPreview(
        val plainJson: String,
        val report: FinanceRepository.BackupPreviewReport
    )

    private val appContext = application.applicationContext
    private val prefsStore = PreferencesAndThemeStore(appContext)
    private val appLockManager = AppLockManager(appContext)
    private val initializingVault = AtomicBoolean(false)

    private val vaultStateFlow = MutableStateFlow<TracmioSecurityEngine.VaultInitState>(
        TracmioSecurityEngine.VaultInitState.Loading
    )
    private val repositoryFlow = MutableStateFlow<FinanceRepository?>(null)
    private val categoriesFlow = MutableStateFlow<List<CategoryEntity>>(emptyList())

    val settingsFlow: StateFlow<LiquidGlassSettings> = prefsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = prefsStore.getInitialSettings()
    )

    private val quickChipsFlow = MutableStateFlow(prefsStore.getQuickSpendChips())
    private val pendingRefundsFlow = MutableStateFlow(prefsStore.getPendingRefunds())
    private val pinnedToolIdsFlow = MutableStateFlow(prefsStore.getPinnedToolIds())
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val deletedTxFlow = MutableStateFlow<TransactionEntity?>(null)
    private val deletedPairTxFlow = MutableStateFlow<List<TransactionEntity>>(emptyList())
    private val deletedChipFlow = MutableStateFlow<QuickSpendChip?>(null)
    private val isAppLockedFlow = MutableStateFlow(appLockManager.getState().isEnabled)
    private val appLockStateFlow = MutableStateFlow(appLockManager.getState())
    private val pendingNotificationActionFlow = MutableStateFlow<String?>(null)
    private val dailyReminderEnabledFlow = MutableStateFlow(prefsStore.isDailyReminderEnabled())
    private val dailyReminderTimeFlow = MutableStateFlow(prefsStore.getDailyReminderTime())
    private val monthlyBackupEnabledFlow = MutableStateFlow(prefsStore.isMonthlyBackupEnabled())
    private val customSubcategoriesFlow = MutableStateFlow(prefsStore.getCustomSubcategories())
    private val hiddenDefaultCategoriesFlow = MutableStateFlow(prefsStore.getHiddenDefaultCategories())
    private val dashboardCardsFlow = MutableStateFlow(prefsStore.getDashboardCards())
    private val replayWelcomeFlow = MutableStateFlow(false)
    val replayWelcome: StateFlow<Boolean> = replayWelcomeFlow.asStateFlow()

    private val pendingBackupPreviewFlow = MutableStateFlow<PendingBackupPreview?>(null)
    val pendingBackupPreview: StateFlow<PendingBackupPreview?> = pendingBackupPreviewFlow.asStateFlow()

    private val lastRestoreReportFlow = MutableStateFlow<FinanceRepository.RestoreReport?>(null)
    val lastRestoreReport: StateFlow<FinanceRepository.RestoreReport?> = lastRestoreReportFlow.asStateFlow()

    private val pendingLegacyMigrationFlow = MutableStateFlow(LegacyMigrationGuard.hasPendingLegacyMigration(appContext))

    private val coreLedgerFlow = repositoryFlow.flatMapLatest { repo ->
        if (repo == null) {
            flowOf(CoreLedgerSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()))
        } else {
            combine(
                repo.allAccountsIncludingArchived,
                repo.transactions,
                repo.budgets,
                repo.goals,
                repo.loans
            ) { accounts, transactions, budgets, goals, loans ->
                CoreLedgerSnapshot(accounts, transactions, budgets, goals, loans)
            }
        }
    }

    private val planningExtrasFlow = repositoryFlow.flatMapLatest { repo ->
        if (repo == null) {
            flowOf(PlanningExtrasSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()))
        } else {
            combine(
                repo.goalContributions,
                repo.loanPayments,
                repo.persons,
                repo.customTrackers,
                repo.trackerFolders
            ) { contribs, payments, persons, trackers, folders ->
                PlanningExtrasSnapshot(contribs, payments, persons, trackers, folders)
            }
        }
    }

    private val toolsEntitiesFlow = repositoryFlow.flatMapLatest { repo ->
        if (repo == null) {
            flowOf(ToolsEntitiesSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()))
        } else {
            combine(
                repo.subscriptions,
                repo.academicEvents,
                repo.reminders,
                repo.khataEntries,
                repo.wishlistCooldowns
            ) { subs, academic, reminders, khata, wishlist ->
                ToolsEntitiesSnapshot(subs, academic, reminders, khata, wishlist)
            }
        }
    }

    private val cashbackFlow = repositoryFlow.flatMapLatest { it?.cashbackRewards ?: flowOf(emptyList()) }
    private val ppuFlow = repositoryFlow.flatMapLatest { it?.pricePerUseItems ?: flowOf(emptyList()) }
    private val trackerEntriesFlow = repositoryFlow.flatMapLatest { it?.trackerEntries ?: flowOf(emptyList()) }

    private val rewardAndTrackFlow = combine(
        cashbackFlow,
        ppuFlow,
        trackerEntriesFlow,
        quickChipsFlow,
        pendingRefundsFlow
    ) { cashback, ppu, trackerEntries, chips, refunds ->
        RewardAndTrackSnapshot(cashback, ppu, trackerEntries, chips, refunds)
    }

    private val uiFlagsFlow = combine(
        statusMessageFlow,
        deletedTxFlow,
        deletedChipFlow,
        isAppLockedFlow,
        appLockStateFlow
    ) { msg, delTx, delChip, locked, lockState ->
        UiFlagsSnapshot(msg, delTx, delChip, locked, lockState)
    }

    private val dailyReminderCombinedFlow = combine(
        dailyReminderEnabledFlow,
        dailyReminderTimeFlow
    ) { enabled, time -> Triple(enabled, time.first, time.second) }

    private val auxFlagsFlow = combine(
        vaultStateFlow,
        pinnedToolIdsFlow,
        pendingNotificationActionFlow,
        dailyReminderCombinedFlow,
        monthlyBackupEnabledFlow
    ) { vaultState, pinned, action, dailyRemTriple, monthlyBackup ->
        AuxFlagsSnapshot(
            vaultInitState = vaultState,
            pinnedToolIds = pinned,
            pendingNotificationAction = action,
            dailyReminderEnabled = dailyRemTriple.first,
            dailyReminderHour = dailyRemTriple.second,
            dailyReminderMinute = dailyRemTriple.third,
            monthlyBackupEnabled = monthlyBackup
        )
    }

    private val customizationFlow = combine(
        categoriesFlow,
        customSubcategoriesFlow,
        hiddenDefaultCategoriesFlow,
        dashboardCardsFlow,
        pendingLegacyMigrationFlow
    ) { catEntities, subMap, hiddenDefaults, dashCards, pendingLegacy ->
        CustomizationSnapshot(
            categoryEntities = catEntities,
            subcategoriesByCategory = subMap,
            hiddenDefaultCategories = hiddenDefaults,
            dashboardCards = dashCards,
            hasPendingLegacyMigration = pendingLegacy
        )
    }

    val uiState: StateFlow<NativeTracmioUiState> = combine(
        coreLedgerFlow,
        planningExtrasFlow,
        toolsEntitiesFlow,
        rewardAndTrackFlow,
        uiFlagsFlow,
        auxFlagsFlow,
        customizationFlow
    ) { array ->
        val core = array[0] as CoreLedgerSnapshot
        val plan = array[1] as PlanningExtrasSnapshot
        val tools = array[2] as ToolsEntitiesSnapshot
        val rew = array[3] as RewardAndTrackSnapshot
        val flags = array[4] as UiFlagsSnapshot
        val aux = array[5] as AuxFlagsSnapshot
        val cust = array[6] as CustomizationSnapshot

        val activeAccounts = core.accounts.filter { !it.isArchived }
        val archivedAccounts = core.accounts.filter { it.isArchived }
        val totalBal = MoneyPaise.roundRupees(activeAccounts.sumOf { FinancialCalculator.balance(it, core.transactions) })
        val totalInc = MoneyPaise.toRupees(
            core.transactions.filter { it.type.equals("INCOME", true) }
                .sumOf { if (it.amountPaise > 0L) it.amountPaise else MoneyPaise.toPaise(it.amount) }
        )
        val totalExp = MoneyPaise.toRupees(
            core.transactions.filter { it.type.equals("EXPENSE", true) }
                .sumOf { if (it.amountPaise > 0L) it.amountPaise else MoneyPaise.toPaise(it.amount) }
        )

        val mergedCategories = buildList {
            DEFAULT_CATEGORIES.forEach { def ->
                add(def)
            }
            cust.categoryEntities.forEach { ce ->
                if (ce.name.isNotBlank() && none { it.equals(ce.name, ignoreCase = true) }) {
                    add(ce.name)
                }
            }
            if (isEmpty()) add("Other")
        }

        NativeTracmioUiState(
            vaultInitState = aux.vaultInitState,
            accounts = activeAccounts,
            archivedAccounts = archivedAccounts,
            transactions = core.transactions,
            budgets = core.budgets,
            goals = core.goals,
            goalContributions = plan.goalContributions,
            loans = core.loans,
            loanPayments = plan.loanPayments,
            persons = plan.persons,
            customTrackers = plan.customTrackers,
            trackerEntries = rew.trackerEntries,
            trackerFolders = plan.trackerFolders,
            subscriptions = tools.subscriptions,
            academicEvents = tools.academicEvents,
            reminders = tools.reminders,
            khataEntries = tools.khataEntries,
            wishlistCooldowns = tools.wishlistCooldowns,
            cashbackRewards = rew.cashbackRewards,
            pricePerUseItems = rew.pricePerUseItems,
            pendingRefunds = rew.pendingRefunds,
            quickSpendChips = rew.quickSpendChips,
            totalBalance = totalBal,
            totalIncome = totalInc,
            totalExpense = totalExp,
            statusMessage = flags.statusMessage,
            recentlyDeletedTransaction = flags.deletedTx,
            recentlyDeletedChip = flags.deletedChip,
            hasPendingUndo = flags.deletedTx != null || flags.deletedChip != null,
            isAppLocked = flags.isAppLocked,
            appLockState = flags.appLockState,
            categories = mergedCategories,
            categoryEntities = cust.categoryEntities,
            subcategoriesByCategory = cust.subcategoriesByCategory,
            dashboardCards = cust.dashboardCards,
            pendingNotificationAction = aux.pendingNotificationAction,
            pinnedToolIds = aux.pinnedToolIds,
            dailyReminderEnabled = aux.dailyReminderEnabled,
            dailyReminderHour = aux.dailyReminderHour,
            dailyReminderMinute = aux.dailyReminderMinute,
            monthlyBackupEnabled = aux.monthlyBackupEnabled,
            hasPendingLegacyMigration = cust.hasPendingLegacyMigration
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NativeTracmioUiState(
            vaultInitState = vaultStateFlow.value,
            quickSpendChips = quickChipsFlow.value,
            pendingRefunds = pendingRefundsFlow.value,
            isAppLocked = isAppLockedFlow.value,
            appLockState = appLockStateFlow.value,
            subcategoriesByCategory = customSubcategoriesFlow.value,
            dashboardCards = dashboardCardsFlow.value,
            pinnedToolIds = pinnedToolIdsFlow.value,
            dailyReminderEnabled = dailyReminderEnabledFlow.value,
            dailyReminderHour = dailyReminderTimeFlow.value.first,
            dailyReminderMinute = dailyReminderTimeFlow.value.second,
            monthlyBackupEnabled = monthlyBackupEnabledFlow.value
        )
    )

    init {
        repositoryFlow
            .flatMapLatest { it?.categories ?: flowOf(emptyList()) }
            .onEach { categoriesFlow.value = it }
            .launchIn(viewModelScope)
        initializeVault()
    }

    fun retryVaultInitialization() {
        if (repositoryFlow.value != null) return
        initializeVault()
    }

    private fun initializeVault() {
        if (!initializingVault.compareAndSet(false, true)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                vaultStateFlow.value = TracmioSecurityEngine.VaultInitState.Loading
                when (val result = TracmioDatabase.openVaultOrFail(appContext)) {
                    is VaultOpenResult.Success -> {
                        val repo = FinanceRepository(result.database)
                        repositoryFlow.value = repo
                        vaultStateFlow.value = TracmioSecurityEngine.VaultInitState.Ready

                        LegacyMigrationGuard.runOneTimeLegacyMigrationIfNeeded(appContext, repo)
                        pendingLegacyMigrationFlow.value = LegacyMigrationGuard.hasPendingLegacyMigration(appContext)
                        // Clean onboarding: zero fake accounts are auto-seeded on fresh install;
                        // existing user accounts remain untouched.
                    }
                    is VaultOpenResult.Failure -> {
                        repositoryFlow.value = null
                        vaultStateFlow.value = TracmioSecurityEngine.VaultInitState.SecurityError(
                            title = result.title,
                            detail = result.detail,
                            canRetry = true
                        )
                    }
                }
            } finally {
                initializingVault.set(false)
            }
        }
    }

    private fun requireRepo(): FinanceRepository? {
        val repo = repositoryFlow.value
        if (repo == null) {
            statusMessageFlow.value = "Encrypted vault is not unlocked yet"
        }
        return repo
    }

    @androidx.annotation.VisibleForTesting
    internal fun attachRepositoryForTesting(repo: FinanceRepository) {
        repositoryFlow.value = repo
        vaultStateFlow.value = TracmioSecurityEngine.VaultInitState.Ready
    }

    private fun isValidPositiveAmount(v: Double): Boolean = v.isFinite() && v > 0.0
    private fun isValidNonNegativeAmount(v: Double): Boolean = v.isFinite() && v >= 0.0

    fun updateSettings(transform: (LiquidGlassSettings) -> LiquidGlassSettings) = prefsStore.updateSettings(transform)
    fun removeCustomWallpaper() {
        prefsStore.updateSettings { it.copy(customWallpaperPath = null) }
        statusMessageFlow.value = "Removed custom wallpaper photo"
    }
    fun removePersonalPhoto() {
        prefsStore.updateSettings { it.copy(personalPhoto = it.personalPhoto.copy(localPath = null)) }
        statusMessageFlow.value = "Removed personal photo"
    }
    fun applyCustomThemeDesign(design: CustomThemeDesign) {
        prefsStore.updateSettings { cur ->
            val exists = cur.customThemes.any { it.id == design.id }
            val list = if (exists) cur.customThemes else (cur.customThemes + design)
            cur.copy(
                activeCustomThemeId = design.id,
                customThemes = list,
                cardRadiusPx = design.cardRadiusPx,
                cardBorderWidthPx = design.borderWidthPx,
                cardBorderOpacity = design.borderOpacity,
                liquidGlass = cur.liquidGlass.copy(
                    blurPx = design.glassBlurPx,
                    tintOpacity = design.glassOpacity
                )
            )
        }
        statusMessageFlow.value = "Applied custom theme: ${design.name}"
    }
    fun saveCustomThemeDesign(design: CustomThemeDesign) {
        val cleanName = TracmioSecurityEngine.sanitizeInput(design.name, 48).ifBlank { "Custom Theme" }
        val normalized = design.copy(name = cleanName)
        prefsStore.updateSettings { cur ->
            val updated = if (cur.customThemes.any { it.id == normalized.id }) {
                cur.customThemes.map { if (it.id == normalized.id) normalized else it }
            } else {
                cur.customThemes + normalized
            }
            cur.copy(
                customThemes = updated,
                activeCustomThemeId = normalized.id,
                cardRadiusPx = normalized.cardRadiusPx,
                cardBorderWidthPx = normalized.borderWidthPx,
                cardBorderOpacity = normalized.borderOpacity,
                liquidGlass = cur.liquidGlass.copy(
                    blurPx = normalized.glassBlurPx,
                    tintOpacity = normalized.glassOpacity
                )
            )
        }
        statusMessageFlow.value = "Saved custom theme: $cleanName"
    }
    fun deleteCustomThemeDesign(themeId: String) {
        prefsStore.updateSettings { cur ->
            cur.copy(
                customThemes = cur.customThemes.filterNot { it.id == themeId },
                activeCustomThemeId = if (cur.activeCustomThemeId == themeId) null else cur.activeCustomThemeId
            )
        }
        statusMessageFlow.value = "Deleted custom theme"
    }
    fun duplicateCustomThemeDesign(design: CustomThemeDesign) {
        val copyId = "custom_${System.currentTimeMillis()}"
        val duplicated = design.copy(id = copyId, name = "${design.name.take(36)} Copy")
        saveCustomThemeDesign(duplicated)
    }
    fun exportCustomThemesJson(): String {
        return StudioPrefsCodec.encodeCustomThemes(settingsFlow.value.customThemes).toString(2)
    }
    fun importCustomThemesJson(rawJson: String): Int {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) {
            statusMessageFlow.value = "Paste custom theme JSON first"
            return 0
        }
        val imported = runCatching {
            when {
                trimmed.startsWith("[") -> StudioPrefsCodec.decodeCustomThemesArray(JSONArray(trimmed))
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    if (obj.has("customThemes")) {
                        StudioPrefsCodec.decodeCustomThemesArray(obj.optJSONArray("customThemes"))
                    } else {
                        StudioPrefsCodec.decodeCustomThemesArray(JSONArray().put(obj))
                    }
                }
                else -> emptyList()
            }
        }.getOrDefault(emptyList())
        if (imported.isEmpty()) {
            statusMessageFlow.value = "No valid custom themes found in JSON"
            return 0
        }
        prefsStore.updateSettings { cur ->
            val merged = LinkedHashMap<String, CustomThemeDesign>()
            cur.customThemes.forEach { merged[it.id] = it }
            imported.forEach { t ->
                val uniqueId = if (merged.containsKey(t.id)) "${t.id}_${System.currentTimeMillis()}" else t.id
                merged[uniqueId] = t.copy(id = uniqueId)
            }
            cur.copy(customThemes = merged.values.toList())
        }
        statusMessageFlow.value = "Imported ${imported.size} custom theme(s)"
        return imported.size
    }
    fun triggerReplayWelcome() { replayWelcomeFlow.value = true }
    fun dismissReplayWelcome() { replayWelcomeFlow.value = false }
    fun togglePrivacyMask() = prefsStore.updatePrivacyMask(!settingsFlow.value.privacyMaskActive)
    fun toggleStealthMode() = prefsStore.updateStealthMode(!settingsFlow.value.stealthModeActive)
    fun toggleRoundUp(enabled: Boolean) = prefsStore.updateSettings { it.copy(roundUpEnabled = enabled) }
    fun completeOnboarding(name: String, currency: String, starterWallets: Set<String> = emptySet()) {
        val cleanName = TracmioSecurityEngine.sanitizeInput(name, 40).trim()
        val cleanCurrency = TracmioSecurityEngine.sanitizeInput(currency, 6).ifBlank { "₹" }
        prefsStore.completeOnboarding(cleanName, cleanCurrency)
        if (starterWallets.isNotEmpty()) {
            val repo = repositoryFlow.value ?: return
            viewModelScope.launch(Dispatchers.IO) {
                if (repo.accounts.first().isEmpty()) {
                    if ("cash" in starterWallets) {
                        repo.insertAccount(
                            AccountEntity(
                                name = "Cash Wallet",
                                accountType = "Wallet",
                                balance = 0.0,
                                balancePaise = 0L,
                                colorHex = "#00F5D4"
                            )
                        )
                    }
                    if ("bank" in starterWallets) {
                        repo.insertAccount(
                            AccountEntity(
                                name = "Primary Bank",
                                accountType = "Bank",
                                balance = 0.0,
                                balancePaise = 0L,
                                colorHex = "#38BDF8"
                            )
                        )
                    }
                }
            }
        }
    }
    fun triggerNotificationAction(action: String) { pendingNotificationActionFlow.value = action }
    fun consumePendingNotificationAction() { pendingNotificationActionFlow.value = null }
    fun clearStatusMessage() { statusMessageFlow.value = null }
    fun postStatus(message: String) { statusMessageFlow.value = message }

    fun toggleToolPin(toolId: String) {
        val current = pinnedToolIdsFlow.value.toMutableList()
        if (current.contains(toolId)) current.remove(toolId) else current.add(toolId)
        pinnedToolIdsFlow.value = current
        prefsStore.savePinnedToolIds(current)
    }

    fun executeQuickSpendChip(chip: QuickSpendChip) {
        if (!isValidPositiveAmount(chip.amount)) return
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val accounts = repo.accounts.first()
            val targetAcc = accounts.firstOrNull { it.accountType.equals("Wallet", true) || it.accountType.equals("Cash", true) }
                ?: accounts.firstOrNull()
                ?: run {
                    statusMessageFlow.value = "Create an account or wallet first to use Quick Spend"
                    return@launch
                }
            val cleanAmt = MoneyPaise.roundRupees(chip.amount)
            val tx = TransactionEntity(
                accountId = targetAcc.id,
                type = "EXPENSE",
                amount = cleanAmt,
                amountPaise = MoneyPaise.toPaise(cleanAmt),
                category = chip.category,
                paymentMethod = if (targetAcc.accountType.equals("Cash", true)) "Cash" else "UPI",
                note = "${chip.emoji} ${chip.title} (Quick Spend)"
            )
            val id = repo.insertTransaction(tx)
            applyRoundUpIfEnabled(repo, cleanAmt)
            deletedTxFlow.value = tx.copy(id = id)
            deletedChipFlow.value = null
            statusMessageFlow.value = "Logged ${chip.title} (${settingsFlow.value.currencySymbol}${cleanAmt.toInt()})"
        }
    }

    fun addQuickSpendChip(emoji: String, title: String, amount: Double, category: String = "Food & Chai") {
        val cleanTitle = TracmioSecurityEngine.sanitizeInput(title, 30)
        if (cleanTitle.isBlank() || !isValidPositiveAmount(amount)) {
            statusMessageFlow.value = "Enter a valid chip title and positive amount"
            return
        }
        val newChip = QuickSpendChip(
            id = "chip_${System.currentTimeMillis()}",
            emoji = emoji,
            title = cleanTitle,
            amount = MoneyPaise.roundRupees(amount),
            category = TracmioSecurityEngine.sanitizeInput(category, 40).ifBlank { "Food & Chai" }
        )
        val updated = quickChipsFlow.value + newChip
        quickChipsFlow.value = updated
        prefsStore.saveQuickSpendChips(updated)
        statusMessageFlow.value = "Added Quick Spend chip: $cleanTitle"
    }

    fun deleteQuickSpendChip(chip: QuickSpendChip) {
        deletedChipFlow.value = chip
        deletedTxFlow.value = null
        val updated = quickChipsFlow.value.filterNot { it.id == chip.id }
        quickChipsFlow.value = updated
        prefsStore.saveQuickSpendChips(updated)
        statusMessageFlow.value = "Removed chip ${chip.title}"
    }

    fun performPendingUndo() {
        val delChip = deletedChipFlow.value
        if (delChip != null) {
            val restored = quickChipsFlow.value + delChip
            quickChipsFlow.value = restored
            prefsStore.saveQuickSpendChips(restored)
            deletedChipFlow.value = null
            statusMessageFlow.value = "Restored chip ${delChip.title}"
            return
        }
        val repo = requireRepo() ?: return
        val delTx = deletedTxFlow.value
        val delPair = deletedPairTxFlow.value
        if (delPair.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                repo.runInTransaction {
                    delPair.forEach { repo.insertTransaction(it.copy(id = 0)) }
                }
                deletedPairTxFlow.value = emptyList()
                deletedTxFlow.value = null
                statusMessageFlow.value = "Restored transfer pair"
            }
            return
        }
        if (delTx != null) {
            viewModelScope.launch(Dispatchers.IO) {
                val existing = repo.transactions.first().any { it.id == delTx.id }
                if (existing) {
                    repo.deleteTransaction(delTx)
                    statusMessageFlow.value = "Undid quick spend"
                } else {
                    repo.insertTransaction(delTx.copy(id = 0))
                    statusMessageFlow.value = "Restored deleted transaction"
                }
                deletedTxFlow.value = null
            }
        }
    }

    fun saveAccount(
        editingId: Long?,
        name: String,
        accountType: String,
        balance: Double,
        creditLimit: Double = 0.0,
        statementDay: Int = 1,
        dueDay: Int = 15
    ) {
        val cleanName = TracmioSecurityEngine.sanitizeInput(name, 60)
        if (cleanName.isBlank() || !balance.isFinite() || !isValidNonNegativeAmount(creditLimit)) {
            statusMessageFlow.value = "Enter a valid account name and finite balance"
            return
        }
        val repo = requireRepo() ?: return
        val cleanBal = MoneyPaise.roundRupees(balance)
        val cleanLimit = MoneyPaise.roundRupees(creditLimit)
        val safeStatementDay = statementDay.coerceIn(1, 28)
        val safeDueDay = dueDay.coerceIn(1, 28)
        viewModelScope.launch(Dispatchers.IO) {
            if (editingId != null) {
                val old = repo.getAccountById(editingId)
                if (old != null) {
                    repo.updateAccount(
                        old.copy(
                            name = cleanName,
                            accountType = accountType,
                            type = accountType,
                            balance = cleanBal,
                            balancePaise = MoneyPaise.toPaise(cleanBal),
                            creditLimit = cleanLimit,
                            creditLimitPaise = MoneyPaise.toPaise(cleanLimit),
                            statementDay = safeStatementDay,
                            dueDay = safeDueDay,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    statusMessageFlow.value = "Updated account $cleanName"
                    return@launch
                }
            }
            repo.insertAccount(
                AccountEntity(
                    name = cleanName,
                    accountType = accountType,
                    type = accountType,
                    balance = cleanBal,
                    balancePaise = MoneyPaise.toPaise(cleanBal),
                    creditLimit = cleanLimit,
                    creditLimitPaise = MoneyPaise.toPaise(cleanLimit),
                    statementDay = safeStatementDay,
                    dueDay = safeDueDay
                )
            )
            statusMessageFlow.value = "Created account $cleanName"
        }
    }

    fun archiveAccount(account: AccountEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val activeAccounts = repo.accounts.first()
            if (activeAccounts.size <= 1) {
                statusMessageFlow.value = "Cannot archive the last active account"
                return@launch
            }
            repo.archiveAccount(account)
            statusMessageFlow.value = "Archived ${account.name} (transaction history preserved)"
        }
    }

    fun restoreArchivedAccount(account: AccountEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.restoreArchivedAccount(account.id)
            statusMessageFlow.value = "Restored account ${account.name}"
        }
    }

    fun retryPendingLegacyMigration() {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val res = LegacyMigrationGuard.retryPendingLegacyMigration(appContext, repo)
            pendingLegacyMigrationFlow.value = LegacyMigrationGuard.hasPendingLegacyMigration(appContext)
            res.onSuccess { report ->
                if (report != null) {
                    lastRestoreReportFlow.value = report
                    statusMessageFlow.value = "Legacy vault imported: ${report.details}"
                } else {
                    statusMessageFlow.value = "No pending legacy database remained"
                }
            }.onFailure { err ->
                statusMessageFlow.value = "Legacy import retry failed: ${err.localizedMessage ?: "corrupted or encrypted file"}"
            }
        }
    }

    fun deleteAccount(account: AccountEntity) {
        archiveAccount(account)
    }

    fun quickAccountDepositOrWithdraw(accountId: Long, isDeposit: Boolean, amount: Double, note: String) {
        if (!isValidPositiveAmount(amount)) {
            statusMessageFlow.value = "Enter a valid positive amount"
            return
        }
        val repo = requireRepo() ?: return
        val cleanAmt = MoneyPaise.roundRupees(amount)
        viewModelScope.launch(Dispatchers.IO) {
            val acc = repo.getAccountById(accountId) ?: return@launch
            val cleanNote = TracmioSecurityEngine.sanitizeInput(
                note.ifBlank { if (isDeposit) "Quick Deposit to ${acc.name}" else "Quick Withdrawal from ${acc.name}" },
                150
            )
            repo.runInTransaction {
                repo.insertTransaction(
                    TransactionEntity(
                        accountId = accountId,
                        type = if (isDeposit) "INCOME" else "EXPENSE",
                        amount = cleanAmt,
                        amountPaise = MoneyPaise.toPaise(cleanAmt),
                        category = if (isDeposit) "Income / Salary" else "Cash Withdrawal",
                        paymentMethod = acc.accountType,
                        note = cleanNote
                    )
                )
                if (isDeposit) {
                    val splitAcc = NativeLedgerCalculator.applyAutoSplitToAllocations(acc, cleanAmt)
                    if (splitAcc != acc) repo.updateAccount(splitAcc)
                }
            }
            val verb = if (isDeposit) "Deposited" else "Withdrew"
            statusMessageFlow.value = "$verb ${settingsFlow.value.currencySymbol}${"%,.0f".format(cleanAmt)} (${acc.name})"
        }
    }

    fun parseAndLogSmsAlert(smsText: String): Boolean {
        val cleanSms = TracmioSecurityEngine.sanitizeInput(smsText, 400)
        if (cleanSms.isBlank()) {
            statusMessageFlow.value = "Paste a bank or UPI SMS alert first"
            return false
        }
        val amtRegex = Regex("""(?i)(?:rs\.?|inr|₹)\s*([0-9,]+(?:\.[0-9]{1,2})?)""")
        val fallbackRegex = Regex("""([0-9,]+(?:\.[0-9]{1,2})?)""")
        val rawAmtStr = amtRegex.find(cleanSms)?.groupValues?.getOrNull(1)
            ?: fallbackRegex.find(cleanSms)?.groupValues?.getOrNull(1)
        val parsedAmount = rawAmtStr?.replace(",", "")?.toDoubleOrNull() ?: 0.0
        if (!isValidPositiveAmount(parsedAmount)) {
            statusMessageFlow.value = "Could not detect a valid ₹ / INR amount in alert text"
            return false
        }
        val lower = cleanSms.lowercase()
        val isIncome = (lower.contains("credited") || lower.contains("received") || lower.contains("deposited")) &&
            !lower.contains("debited")
        val txType = if (isIncome) "INCOME" else "EXPENSE"
        val isUpi = lower.contains("upi") || lower.contains("vpa") || lower.contains("@")
        val merchantMatch = Regex("""(?i)(?:to|at|from|vpa|info:?)\s+([A-Za-z0-9@_.\-\s]{2,28})""").find(cleanSms)
        val merchant = merchantMatch?.groupValues?.getOrNull(1)?.trim()?.take(26) ?: if (isUpi) "UPI Alert" else "Bank Alert"
        val category = when {
            isIncome -> "Salary / Income"
            lower.contains("swiggy") || lower.contains("zomato") || lower.contains("food") || lower.contains("cafe") -> "Food & Dining"
            lower.contains("uber") || lower.contains("ola") || lower.contains("rapido") || lower.contains("petrol") || lower.contains("fuel") -> "Transport"
            lower.contains("amazon") || lower.contains("flipkart") || lower.contains("myntra") -> "Shopping"
            lower.contains("jio") || lower.contains("airtel") || lower.contains("vi") || lower.contains("electricity") || lower.contains("bill") -> "Bills & Utilities"
            else -> "Other"
        }
        val repo = requireRepo() ?: return false
        val cleanAmt = MoneyPaise.roundRupees(parsedAmount)
        viewModelScope.launch(Dispatchers.IO) {
            val accounts = repo.accounts.first()
            val defaultAcc = accounts.firstOrNull { !it.accountType.equals("Cash", true) }
                ?: accounts.firstOrNull()
                ?: run {
                    statusMessageFlow.value = "Create an account or wallet first before logging SMS alerts"
                    return@launch
                }
            val accId = defaultAcc.id
            repo.runInTransaction {
                repo.insertTransaction(
                    TransactionEntity(
                        accountId = accId,
                        type = txType,
                        amount = cleanAmt,
                        amountPaise = MoneyPaise.toPaise(cleanAmt),
                        category = category,
                        paymentMethod = if (isUpi) "UPI" else "Bank Transfer",
                        upiApp = if (isUpi) "GPay" else "",
                        note = "📩 [$merchant] ${cleanSms.take(90)}"
                    )
                )
                if (txType == "EXPENSE") applyRoundUpIfEnabled(repo, cleanAmt)
            }
            statusMessageFlow.value = "Auto-logged $txType ${settingsFlow.value.currencySymbol}${"%,.0f".format(cleanAmt)} ($category)"
        }
        return true
    }

    fun updateAccountAllocations(account: AccountEntity, allocations: List<AccountAllocation>) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val json = NativeLedgerCalculator.serializeAllocations(allocations)
            repo.updateAccount(account.copy(allocationsJson = json, updatedAt = System.currentTimeMillis()))
            statusMessageFlow.value = "Updated allocations for ${account.name}"
        }
    }

    fun reconcileAccountBalance(account: AccountEntity, targetActualBalance: Double, customNote: String? = null) {
        if (!targetActualBalance.isFinite()) {
            statusMessageFlow.value = "Enter a valid target balance"
            return
        }
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val applied = reconcileAccountBalanceInternal(repo, account, targetActualBalance, customNote)
            if (applied) {
                statusMessageFlow.value = "Reconciled ${account.name}"
            } else {
                statusMessageFlow.value = "${account.name} already matches target balance"
            }
        }
    }

    private suspend fun reconcileAccountBalanceInternal(
        repo: FinanceRepository,
        account: AccountEntity,
        targetActualBalance: Double,
        customNote: String? = null
    ): Boolean {
        val txns = repo.transactions.first()
        val currentBal = FinancialCalculator.balance(account, txns)
        val delta = targetActualBalance - currentBal
        if (kotlin.math.abs(delta) >= 0.01) {
            val cleanAbs = MoneyPaise.roundRupees(kotlin.math.abs(delta))
            val notePrefix = customNote?.takeIf { it.isNotBlank() }?.let { TracmioSecurityEngine.sanitizeInput(it, 120) }
            val finalNote = if (notePrefix != null) {
                "$notePrefix · Reconciled ${account.name} to ${settingsFlow.value.currencySymbol}${"%,.2f".format(targetActualBalance)}"
            } else {
                "Reconciled ${account.name} to ${settingsFlow.value.currencySymbol}${"%,.2f".format(targetActualBalance)}"
            }
            repo.insertTransaction(
                TransactionEntity(
                    accountId = account.id,
                    type = if (delta >= 0) "INCOME" else "EXPENSE",
                    amount = cleanAbs,
                    amountPaise = MoneyPaise.toPaise(cleanAbs),
                    category = "Balance Adjustment",
                    paymentMethod = account.accountType,
                    note = finalNote
                )
            )
            return true
        }
        return false
    }

    fun applyCashDenominationCount(lines: List<CashCountLine>, note: String, accountId: Long?) {
        val total = NativeLedgerCalculator.computeCashDenominationTotal(lines)
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val accounts = repo.accounts.first()
            val target = accounts.firstOrNull { it.id == accountId }
                ?: accounts.firstOrNull { it.accountType.equals("Cash", true) || it.accountType.equals("Wallet", true) }
                ?: return@launch
            reconcileAccountBalanceInternal(repo, target, total, note.ifBlank { "Cash Denomination Count" })
            statusMessageFlow.value = "Cash count applied to ${target.name} (${settingsFlow.value.currencySymbol}${"%,.0f".format(total)})"
        }
    }

    fun performAtmWithdrawal(amount: Double) {
        if (!isValidPositiveAmount(amount)) {
            statusMessageFlow.value = "Enter a positive withdrawal amount"
            return
        }
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val accounts = repo.accounts.first()
            val bank = accounts.firstOrNull { it.accountType.equals("Bank", true) } ?: accounts.firstOrNull() ?: return@launch
            val cash = accounts.firstOrNull { it.accountType.equals("Cash", true) || it.accountType.equals("Wallet", true) }
                ?: accounts.lastOrNull() ?: return@launch
            if (bank.id == cash.id) {
                statusMessageFlow.value = "Add a separate Bank and Cash/Wallet account to withdraw"
                return@launch
            }
            transferFunds(bank.id, cash.id, amount, "🏧 1-Tap ATM Withdrawal")
        }
    }

    fun transferFunds(fromId: Long, toId: Long, amount: Double, note: String) {
        if (!isValidPositiveAmount(amount) || fromId == toId) {
            statusMessageFlow.value = "Select distinct accounts and a positive transfer amount"
            return
        }
        val repo = requireRepo() ?: return
        val cleanAmt = MoneyPaise.roundRupees(amount)
        viewModelScope.launch(Dispatchers.IO) {
            val fromAcc = repo.getAccountById(fromId)
            val toAcc = repo.getAccountById(toId)
            if (fromAcc == null || toAcc == null) {
                statusMessageFlow.value = "Transfer accounts no longer exist"
                return@launch
            }
            val xferId = "xfer_${System.currentTimeMillis()}"
            val cleanNote = TracmioSecurityEngine.sanitizeInput(note, 150)
            repo.runInTransaction {
                repo.insertTransaction(
                    TransactionEntity(
                        accountId = fromId,
                        type = "TRANSFER_OUT",
                        amount = cleanAmt,
                        amountPaise = MoneyPaise.toPaise(cleanAmt),
                        category = "Transfer",
                        transferAccountId = toId,
                        transferId = xferId,
                        paymentMethod = "Bank Transfer",
                        note = cleanNote
                    )
                )
                repo.insertTransaction(
                    TransactionEntity(
                        accountId = toId,
                        type = "TRANSFER_IN",
                        amount = cleanAmt,
                        amountPaise = MoneyPaise.toPaise(cleanAmt),
                        category = "Transfer",
                        transferAccountId = fromId,
                        transferId = xferId,
                        paymentMethod = "Bank Transfer",
                        note = cleanNote
                    )
                )
            }
            statusMessageFlow.value = "Transferred ${settingsFlow.value.currencySymbol}${"%,.0f".format(cleanAmt)}"
        }
    }

    private suspend fun resolveTransactionPerson(repo: FinanceRepository, name: String): PersonEntity? {
        val cleanName = TracmioSecurityEngine.sanitizeInput(name, 60).trim()
        if (cleanName.isBlank()) return null
        val existing = repo.persons.first().firstOrNull { it.name.equals(cleanName, ignoreCase = true) }
        if (existing != null) return existing
        val id = repo.insertPerson(PersonEntity(name = cleanName))
        return PersonEntity(id = id, name = cleanName)
    }

    private suspend fun adjustPersonLedger(repo: FinanceRepository, person: PersonEntity?, type: String, amountPaise: Long) {
        if (person == null || amountPaise == 0L) return
        val direction = if (amountPaise < 0L) -1 else 1
        val magnitude = kotlin.math.abs(amountPaise)
        val next = PersonLedgerCalculator.tryApplyDelta(
            person.netBalancePaise,
            type,
            magnitude,
            direction
        ) ?: throw ArithmeticException("Person balance exceeds the supported paise range")
        repo.updatePerson(person.copy(netBalance = MoneyPaise.toRupees(next), netBalancePaise = next))
    }

    fun saveTransaction(
        editingId: Long?,
        accountId: Long,
        type: String,
        amount: Double,
        category: String,
        subcategory: String,
        paymentMethod: String,
        upiApp: String,
        note: String,
        warrantyDate: String,
        allocationId: String,
        cashPortion: Double,
        upiPortion: Double,
        attachmentUri: String? = null,
        assignedTrackerId: Long? = null,
        personName: String = ""
    ) {
        if (!isValidPositiveAmount(amount) || !cashPortion.isFinite() || !upiPortion.isFinite() || cashPortion < 0.0 || upiPortion < 0.0) {
            statusMessageFlow.value = "Enter a valid positive transaction amount"
            return
        }
        val repo = requireRepo() ?: return
        val cleanAmt = MoneyPaise.roundRupees(amount)
        viewModelScope.launch(Dispatchers.IO) {
            val cleanNote = TracmioSecurityEngine.sanitizeInput(note, 300)
            val hashtags = Regex("#[A-Za-z0-9_]+").findAll(cleanNote).joinToString(" ") { it.value }
            val cleanCategory = TracmioSecurityEngine.sanitizeInput(category, 60).ifBlank { "Other" }
            val cleanSub = TracmioSecurityEngine.sanitizeInput(subcategory, 60)
            val cleanWarranty = TracmioSecurityEngine.sanitizeInput(warrantyDate, 30)

            try {
                if (paymentMethod == "Half-Cash + Half-UPI Split" && editingId == null && (cashPortion > 0.0 || upiPortion > 0.0)) {
                val cashAmt = MoneyPaise.roundRupees(if (cashPortion > 0) cashPortion else cleanAmt / 2.0)
                val upiAmt = MoneyPaise.roundRupees(if (upiPortion > 0) upiPortion else (cleanAmt - cashAmt).coerceAtLeast(0.0))
                val accounts = repo.accounts.first()
                val cashAcc = accounts.firstOrNull { it.accountType.equals("Cash", true) || it.accountType.equals("Wallet", true) }?.id ?: accountId
                repo.runInTransaction {
                    if (cashAmt > 0.0) {
                        repo.insertTransaction(
                            TransactionEntity(
                                accountId = cashAcc, type = type.uppercase(), amount = cashAmt, amountPaise = MoneyPaise.toPaise(cashAmt),
                                category = cleanCategory, subcategory = cleanSub, paymentMethod = "Cash",
                                note = "$cleanNote [Cash Split]".trim(), hashtags = hashtags, warrantyDate = cleanWarranty
                            )
                        )
                    }
                    if (upiAmt > 0.0) {
                        repo.insertTransaction(
                            TransactionEntity(
                                accountId = accountId, type = type.uppercase(), amount = upiAmt, amountPaise = MoneyPaise.toPaise(upiAmt),
                                category = cleanCategory, subcategory = cleanSub, paymentMethod = "UPI",
                                upiApp = upiApp.ifBlank { "UPI" }, note = "$cleanNote [UPI Split]".trim(),
                                hashtags = hashtags, warrantyDate = cleanWarranty
                            )
                        )
                    }
                    if (type.equals("EXPENSE", true)) {
                        applyRoundUpIfEnabled(repo, cashAmt + upiAmt)
                    }
                }
                statusMessageFlow.value = "Saved Half-Cash + Half-UPI split"
                return@launch
            }

            if (editingId != null) {
                repo.runInTransaction {
                    val existing = repo.getTransactionById(editingId)
                    if (existing != null && existing.allocationId.isNotBlank() && !existing.type.equals("TRANSFER", true)) {
                        repo.getAccountById(existing.accountId)?.let { prevAcc ->
                            val reverseType = if (existing.type.equals("INCOME", true)) "EXPENSE" else "INCOME"
                            val revertedAcc = NativeLedgerCalculator.adjustAllocationsForTransaction(
                                prevAcc, existing.allocationId, reverseType, existing.amount
                            )
                            if (revertedAcc != prevAcc) repo.updateAccount(revertedAcc)
                        }
                    }
                    val oldPersonName = existing?.subcategory
                        ?.takeIf { it.startsWith("Person: ", ignoreCase = true) }
                        ?.substringAfter(": ")?.trim().orEmpty()
                    val oldPerson = existing?.let { old ->
                        old.personId?.let { id -> repo.persons.first().firstOrNull { it.id == id } }
                            ?: oldPersonName.takeIf { it.isNotBlank() }?.let { name ->
                                repo.persons.first().firstOrNull { it.name.equals(name, ignoreCase = true) }
                            }
                    }
                    if (existing != null) adjustPersonLedger(
                        repo, oldPerson, existing.type,
                        -PersonLedgerCalculator.effectiveAmountPaise(existing.amountPaise, existing.amount)
                    )
                    val newPerson = if (type.equals("BORROW", true) || type.equals("LEND", true)) {
                        resolveTransactionPerson(repo, personName.ifBlank { oldPerson?.name ?: oldPersonName })
                    } else null
                    if (newPerson != null) adjustPersonLedger(repo, newPerson, type, MoneyPaise.toPaise(cleanAmt))
                    val updated = if (existing != null) {
                        existing.copy(
                            accountId = accountId,
                            personId = newPerson?.id,
                            type = type.uppercase(),
                            amount = cleanAmt,
                            amountPaise = MoneyPaise.toPaise(cleanAmt),
                            category = cleanCategory,
                            subcategory = cleanSub,
                            paymentMethod = paymentMethod,
                            upiApp = upiApp,
                            note = cleanNote,
                            hashtags = hashtags,
                            warrantyDate = cleanWarranty,
                            allocationId = allocationId,
                            attachmentUri = attachmentUri?.takeIf { it.isNotBlank() } ?: existing.attachmentUri
                        )
                    } else {
                        TransactionEntity(
                            id = editingId,
                            accountId = accountId,
                            type = type.uppercase(),
                            amount = cleanAmt,
                            amountPaise = MoneyPaise.toPaise(cleanAmt),
                            category = cleanCategory,
                            subcategory = cleanSub,
                            paymentMethod = paymentMethod,
                            upiApp = upiApp,
                            note = cleanNote,
                            hashtags = hashtags,
                            warrantyDate = cleanWarranty,
                            allocationId = allocationId,
                            personId = newPerson?.id,
                            attachmentUri = attachmentUri ?: ""
                        )
                    }
                    repo.updateTransaction(updated)
                    if (allocationId.isNotBlank() && !type.equals("TRANSFER", true)) {
                        repo.getAccountById(accountId)?.let { newAcc ->
                            val adjustedAcc = NativeLedgerCalculator.adjustAllocationsForTransaction(
                                newAcc, allocationId, type, cleanAmt
                            )
                            if (adjustedAcc != newAcc) repo.updateAccount(adjustedAcc)
                        }
                    }
                }
                statusMessageFlow.value = "Updated transaction"
            } else {
                val targetAccountId = repo.getAccountById(accountId)?.id
                    ?: repo.accounts.first().firstOrNull()?.id
                    ?: run {
                        statusMessageFlow.value = "Create an account or wallet first"
                        return@launch
                    }
                val tx = TransactionEntity(
                    accountId = targetAccountId,
                    type = type.uppercase(),
                    amount = cleanAmt,
                    amountPaise = MoneyPaise.toPaise(cleanAmt),
                    category = cleanCategory,
                    subcategory = cleanSub,
                    paymentMethod = paymentMethod,
                    upiApp = upiApp,
                    note = cleanNote,
                    hashtags = hashtags,
                    warrantyDate = cleanWarranty,
                    allocationId = allocationId,
                    attachmentUri = attachmentUri ?: ""
                )
                repo.runInTransaction {
                    val linkedPerson = if (type.equals("BORROW", true) || type.equals("LEND", true)) {
                        resolveTransactionPerson(repo, personName)
                    } else null
                    if (linkedPerson != null) adjustPersonLedger(repo, linkedPerson, type, tx.amountPaise)
                    repo.insertTransaction(tx.copy(personId = linkedPerson?.id))
                    val acc = repo.getAccountById(targetAccountId)
                    if (acc != null) {
                        if (type.equals("INCOME", true)) {
                            val splitAcc = NativeLedgerCalculator.applyAutoSplitToAllocations(acc, cleanAmt)
                            if (splitAcc != acc) repo.updateAccount(splitAcc)
                        } else if (allocationId.isNotBlank()) {
                            val adjAcc = NativeLedgerCalculator.adjustAllocationsForTransaction(acc, allocationId, type, cleanAmt)
                            if (adjAcc != acc) repo.updateAccount(adjAcc)
                        }
                    }
                    if (type.equals("EXPENSE", true)) applyRoundUpIfEnabled(repo, cleanAmt)
                    if (assignedTrackerId != null) {
                        val tracker = repo.customTrackers.first().firstOrNull { it.id == assignedTrackerId }
                        if (tracker != null) {
                            val entry = CustomTrackerEntryEntity(
                                trackerId = tracker.id,
                                deltaValue = cleanAmt,
                                note = "$cleanCategory${if (cleanNote.isNotBlank()) " · $cleanNote" else ""}",
                                timestamp = tx.timestamp
                            )
                            repo.insertTrackerEntry(entry)
                            repo.updateCustomTracker(CustomTrackersCalculator.applyEntryDelta(tracker, entry))
                        }
                    }
                }
                statusMessageFlow.value = "Saved ${type.lowercase()} (${settingsFlow.value.currencySymbol}${"%,.0f".format(cleanAmt)})"
                }
            } catch (error: ArithmeticException) {
                statusMessageFlow.value = error.message ?: "The person balance exceeds the supported limit. Nothing was saved."
            } catch (error: IllegalStateException) {
                statusMessageFlow.value = error.message ?: "The transaction could not be saved. Nothing was changed."
            }
        }
    }

    fun addCategory(
        name: String,
        type: String = "EXPENSE",
        icon: String = "🏷️",
        colorHex: String = "#00F5D4"
    ) {
        val cleanName = TracmioSecurityEngine.sanitizeInput(name, 60)
        if (cleanName.isBlank()) {
            statusMessageFlow.value = "Enter a category name"
            return
        }
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val hidden = hiddenDefaultCategoriesFlow.value
            val matchingHidden = hidden.firstOrNull { it.equals(cleanName, ignoreCase = true) }
            if (matchingHidden != null) {
                val updatedHidden = hidden - matchingHidden
                hiddenDefaultCategoriesFlow.value = updatedHidden
                prefsStore.saveHiddenDefaultCategories(updatedHidden)
            }
            val existsInDefault = DEFAULT_CATEGORIES.any { it.equals(cleanName, ignoreCase = true) } &&
                matchingHidden == null
            val existsInDb = categoriesFlow.value.any { it.name.equals(cleanName, ignoreCase = true) }
            if (!existsInDefault && !existsInDb) {
                repo.insertCategory(
                    CategoryEntity(
                        name = cleanName,
                        type = type.uppercase(),
                        icon = icon.ifBlank { "🏷️" },
                        colorHex = colorHex.ifBlank { "#00F5D4" }
                    )
                )
            }
            statusMessageFlow.value = "Added category '$cleanName'"
        }
    }

    fun updateCategory(
        entity: CategoryEntity?,
        oldName: String,
        newName: String,
        type: String = entity?.type ?: "EXPENSE",
        icon: String = entity?.icon ?: "🏷️",
        colorHex: String = entity?.colorHex ?: "#00F5D4"
    ) {
        val cleanOld = oldName.trim()
        val cleanNew = TracmioSecurityEngine.sanitizeInput(newName, 60)
        if (cleanNew.isBlank()) {
            statusMessageFlow.value = "Category name cannot be empty"
            return
        }
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.runInTransaction {
                if (entity != null) {
                    repo.insertCategory(
                        entity.copy(
                            name = cleanNew,
                            type = type.uppercase(),
                            icon = icon.ifBlank { "🏷️" },
                            colorHex = colorHex.ifBlank { "#00F5D4" }
                        )
                    )
                } else {
                    if (DEFAULT_CATEGORIES.any { it.equals(cleanOld, ignoreCase = true) }) {
                        val updatedHidden = hiddenDefaultCategoriesFlow.value + cleanOld
                        hiddenDefaultCategoriesFlow.value = updatedHidden
                        prefsStore.saveHiddenDefaultCategories(updatedHidden)
                    }
                    repo.insertCategory(
                        CategoryEntity(
                            name = cleanNew,
                            type = type.uppercase(),
                            icon = icon.ifBlank { "🏷️" },
                            colorHex = colorHex.ifBlank { "#00F5D4" }
                        )
                    )
                }
                if (!cleanOld.equals(cleanNew, ignoreCase = true)) {
                    repo.renameTransactionCategory(cleanOld, cleanNew)
                }
            }
            statusMessageFlow.value = "Updated category '$cleanNew'"
        }
    }

    fun deleteCategory(entity: CategoryEntity?, name: String, reassignToCategory: String = "Other") {
        val cleanName = name.trim()
        if (isBuiltInCategory(cleanName)) {
            statusMessageFlow.value = "Built-in category '$cleanName' is protected and cannot be deleted"
            return
        }
        val safeTarget = reassignToCategory.trim().ifBlank { "Other" }
        if (safeTarget.equals(cleanName, ignoreCase = true)) {
            statusMessageFlow.value = "Choose a different target category to reassign transactions"
            return
        }
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val count = runCatching {
                repo.deleteCustomCategoryWithReassignment(entity, cleanName, safeTarget)
            }.getOrElse { err ->
                statusMessageFlow.value = err.localizedMessage ?: "Failed to delete category"
                return@launch
            }
            val currentSubs = customSubcategoriesFlow.value.toMutableMap()
            val movedSubs = currentSubs.remove(cleanName).orEmpty()
            if (movedSubs.isNotEmpty()) {
                currentSubs[safeTarget] = (currentSubs[safeTarget].orEmpty() + movedSubs).distinct()
            }
            customSubcategoriesFlow.value = currentSubs
            prefsStore.saveCustomSubcategories(currentSubs)
            statusMessageFlow.value = if (count > 0) {
                "Deleted '$cleanName' and reassigned $count transaction(s) to '$safeTarget'"
            } else {
                "Deleted custom category '$cleanName'"
            }
        }
    }

    fun addSubcategory(category: String, subcategory: String) {
        val cleanCat = TracmioSecurityEngine.sanitizeInput(category, 60).ifBlank { "Other" }
        val cleanSub = TracmioSecurityEngine.sanitizeInput(subcategory, 60)
        if (cleanSub.isBlank()) {
            statusMessageFlow.value = "Enter a subcategory name"
            return
        }
        val current = customSubcategoriesFlow.value.toMutableMap()
        val existingList = current[cleanCat].orEmpty()
        if (existingList.none { it.equals(cleanSub, ignoreCase = true) }) {
            current[cleanCat] = existingList + cleanSub
            customSubcategoriesFlow.value = current
            prefsStore.saveCustomSubcategories(current)
        }
        statusMessageFlow.value = "Saved subcategory '$cleanSub'"
    }

    fun commitDashboardCustomization(cards: List<DashboardCardConfig>) {
        val normalized = buildList {
            val seen = mutableSetOf<DashboardCardId>()
            cards.forEach { card ->
                if (seen.add(card.id)) add(card)
            }
            DEFAULT_DASHBOARD_CARDS.forEach { def ->
                if (seen.add(def.id)) add(def)
            }
        }
        dashboardCardsFlow.value = normalized
        prefsStore.saveDashboardCards(normalized)
        statusMessageFlow.value = "Dashboard layout saved"
    }

    fun toggleDashboardCardVisibility(cardId: DashboardCardId) {
        val updated = dashboardCardsFlow.value.map { card ->
            if (card.id == cardId) card.copy(visible = !card.visible) else card
        }
        dashboardCardsFlow.value = updated
        prefsStore.saveDashboardCards(updated)
    }

    fun moveDashboardCard(cardId: DashboardCardId, delta: Int) {
        val list = dashboardCardsFlow.value.toMutableList()
        val idx = list.indexOfFirst { it.id == cardId }
        val target = idx + delta
        if (idx >= 0 && target in list.indices) {
            val item = list.removeAt(idx)
            list.add(target, item)
            dashboardCardsFlow.value = list
            prefsStore.saveDashboardCards(list)
        }
    }

    fun resetDashboardCustomization() {
        val defaults = prefsStore.resetDashboardCards()
        dashboardCardsFlow.value = defaults
        statusMessageFlow.value = "Dashboard layout reset to default"
    }

    private suspend fun applyRoundUpIfEnabled(repo: FinanceRepository, expenseAmount: Double) {
        if (!settingsFlow.value.roundUpEnabled) return
        val spare = NativeLedgerCalculator.computeRoundUpSpareChange(expenseAmount, 10)
        if (spare > 0.0) {
            val firstGoal = repo.goals.first().firstOrNull()
            if (firstGoal != null) {
                val cur = if (firstGoal.currentAmount > 0) firstGoal.currentAmount else MoneyPaise.toRupees(firstGoal.currentPaise)
                val next = MoneyPaise.roundRupees(cur + spare)
                repo.updateGoal(firstGoal.copy(currentAmount = next, currentPaise = MoneyPaise.toPaise(next)))
                repo.insertGoalContribution(GoalContributionEntity(goalId = firstGoal.id, amount = spare, amountPaise = MoneyPaise.toPaise(spare), note = "Round-Up Spare Change"))
            }
        }
    }

    fun repeatTransaction(tx: TransactionEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val repeated = tx.copy(
                id = 0,
                stableUid = UUID.randomUUID().toString(),
                timestamp = System.currentTimeMillis()
            )
            repo.runInTransaction {
                val personName = repeated.subcategory.takeIf { it.startsWith("Person: ", true) }?.substringAfter(": ")?.trim().orEmpty()
                val linkedPerson = repeated.personId?.let { id -> repo.persons.first().firstOrNull { it.id == id } }
                    ?: personName.takeIf { it.isNotBlank() }?.let { name -> repo.persons.first().firstOrNull { it.name.equals(name, true) } }
                if (linkedPerson != null) adjustPersonLedger(
                    repo, linkedPerson, repeated.type,
                    PersonLedgerCalculator.effectiveAmountPaise(repeated.amountPaise, repeated.amount)
                )
                repo.insertTransaction(repeated.copy(personId = linkedPerson?.id))
                val acc = repo.getAccountById(repeated.accountId)
                if (acc != null) {
                    if (repeated.type.equals("INCOME", true)) {
                        val splitAcc = NativeLedgerCalculator.applyAutoSplitToAllocations(acc, repeated.amount)
                        if (splitAcc != acc) repo.updateAccount(splitAcc)
                    } else if (repeated.allocationId.isNotBlank()) {
                        val adjAcc = NativeLedgerCalculator.adjustAllocationsForTransaction(acc, repeated.allocationId, repeated.type, repeated.amount)
                        if (adjAcc != acc) repo.updateAccount(adjAcc)
                    }
                }
                if (repeated.type.equals("EXPENSE", true)) {
                    applyRoundUpIfEnabled(repo, repeated.amount)
                }
            }
            statusMessageFlow.value = "Repeated transaction (${tx.category})"
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            deletedChipFlow.value = null
            val tid = tx.transferId
            if (!tid.isNullOrBlank()) {
                val linked = repo.getTransactionsByTransferId(tid)
                if (linked.size > 1) {
                    deletedPairTxFlow.value = linked
                    deletedTxFlow.value = tx
                    repo.runInTransaction {
                        linked.forEach { repo.deleteTransaction(it) }
                    }
                    statusMessageFlow.value = "Deleted linked transfer pair"
                    return@launch
                }
            }
            deletedPairTxFlow.value = emptyList()
            deletedTxFlow.value = tx
            repo.runInTransaction {
                val legacyPersonName = tx.subcategory.takeIf { it.startsWith("Person: ", true) }?.substringAfter(": ")?.trim().orEmpty()
                val linkedPerson = tx.personId?.let { id -> repo.persons.first().firstOrNull { it.id == id } }
                    ?: legacyPersonName.takeIf { it.isNotBlank() }?.let { name -> repo.persons.first().firstOrNull { it.name.equals(name, true) } }
                adjustPersonLedger(
                    repo, linkedPerson, tx.type,
                    -PersonLedgerCalculator.effectiveAmountPaise(tx.amountPaise, tx.amount)
                )
                if (tx.allocationId.isNotBlank() && !tx.type.equals("TRANSFER", true)) {
                    repo.getAccountById(tx.accountId)?.let { acc ->
                        val reverseType = if (tx.type.equals("INCOME", true)) "EXPENSE" else "INCOME"
                        val reverted = NativeLedgerCalculator.adjustAllocationsForTransaction(
                            acc, tx.allocationId, reverseType, tx.amount
                        )
                        if (reverted != acc) repo.updateAccount(reverted)
                    }
                }
                repo.deleteTransaction(tx)
            }
            statusMessageFlow.value = "Deleted ${tx.category}"
        }
    }

    // Pending Refunds
    fun addPendingRefund(title: String, amount: Double, source: String = "Online Order") {
        val cleanTitle = TracmioSecurityEngine.sanitizeInput(title, 80)
        if (cleanTitle.isBlank() || !isValidPositiveAmount(amount)) {
            statusMessageFlow.value = "Enter a valid refund title and positive amount"
            return
        }
        val next = pendingRefundsFlow.value + PendingRefundItem(
            id = "ref_${System.currentTimeMillis()}",
            title = cleanTitle,
            source = TracmioSecurityEngine.sanitizeInput(source, 50).ifBlank { "Online Order" },
            amount = MoneyPaise.roundRupees(amount)
        )
        pendingRefundsFlow.value = next
        prefsStore.savePendingRefunds(next)
        statusMessageFlow.value = "Added pending refund: $cleanTitle"
    }

    fun markRefundReceived(ref: PendingRefundItem) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val acc = repo.accounts.first().firstOrNull()
            if (acc != null && isValidPositiveAmount(ref.amount)) {
                val amt = MoneyPaise.roundRupees(ref.amount)
                repo.runInTransaction {
                    repo.insertTransaction(
                        TransactionEntity(
                            accountId = acc.id,
                            type = "INCOME",
                            amount = amt,
                            amountPaise = MoneyPaise.toPaise(amt),
                            category = "Other",
                            paymentMethod = "Bank Transfer",
                            note = "📦 Refund received: ${ref.title}"
                        )
                    )
                }
            }
            deletePendingRefund(ref.id)
            statusMessageFlow.value = "Credited refund: ${ref.title}"
        }
    }

    fun deletePendingRefund(id: String) {
        val next = pendingRefundsFlow.value.filterNot { it.id == id }
        pendingRefundsFlow.value = next
        prefsStore.savePendingRefunds(next)
    }

    // People & Khata
    fun addPerson(name: String, upiId: String, openingBalance: Double) {
        val cleanName = TracmioSecurityEngine.sanitizeInput(name, 60)
        if (cleanName.isBlank() || !openingBalance.isFinite()) {
            statusMessageFlow.value = "Enter a valid person name and balance"
            return
        }
        val repo = requireRepo() ?: return
        val cleanBal = MoneyPaise.roundRupees(openingBalance)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertPerson(
                PersonEntity(
                    name = cleanName,
                    upiId = TracmioSecurityEngine.sanitizeInput(upiId, 80),
                    netBalance = cleanBal,
                    netBalancePaise = MoneyPaise.toPaise(cleanBal)
                )
            )
            statusMessageFlow.value = "Added $cleanName"
        }
    }

    fun settlePerson(person: PersonEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repo.runInTransaction {
                    val current = repo.persons.first().firstOrNull { it.id == person.id }
                        ?: throw IllegalStateException("Person no longer exists")
                    val balancePaise = if (current.netBalancePaise != 0L) {
                        current.netBalancePaise
                    } else {
                        MoneyPaise.toPaise(current.netBalance)
                    }
                    val settlementType = PersonLedgerCalculator.settlementTransactionType(balancePaise)
                    if (settlementType == null) {
                        repo.updatePerson(current.copy(netBalance = 0.0, netBalancePaise = 0L))
                        return@runInTransaction
                    }
                    val amountPaise = PersonLedgerCalculator.settlementAmountPaise(balancePaise)
                        ?: throw ArithmeticException("Person balance exceeds the supported paise range")
                    val account = repo.accounts.first().firstOrNull { !it.isArchived }
                        ?: throw IllegalStateException("Create an active account before settling a person")
                    val amount = MoneyPaise.toRupees(amountPaise)
                    repo.insertTransaction(
                        TransactionEntity(
                            accountId = account.id,
                            type = settlementType,
                            amount = amount,
                            amountPaise = amountPaise,
                            category = "Borrow/Lend Settlement",
                            subcategory = "Person: ${current.name}",
                            personId = current.id,
                            paymentMethod = "Cash",
                            note = if (settlementType == "INCOME") {
                                "Received settlement from ${current.name}"
                            } else {
                                "Paid settlement to ${current.name}"
                            }
                        )
                    )
                    repo.updatePerson(current.copy(netBalance = 0.0, netBalancePaise = 0L))
                }
                statusMessageFlow.value = "Settled balance with ${person.name}"
            } catch (error: ArithmeticException) {
                statusMessageFlow.value = "Settlement was not saved because the balance exceeds the supported range"
            } catch (error: IllegalStateException) {
                statusMessageFlow.value = error.message ?: "Could not settle this person"
            }
        }
    }

    fun saveSmartSplit(
        totalBill: Double,
        headCount: Int,
        includeOwnShare: Boolean,
        splitNote: String,
        targetPersonNames: List<String>
    ) {
        if (!isValidPositiveAmount(totalBill) || headCount <= 0) {
            statusMessageFlow.value = "Enter a valid bill total and people count"
            return
        }
        val repo = requireRepo() ?: return
        val shareCount = if (includeOwnShare) (headCount - 1).coerceAtLeast(1) else headCount
        val perPerson = MoneyPaise.roundRupees(totalBill / headCount.toDouble())
        val cleanNames = targetPersonNames
            .map { TracmioSecurityEngine.sanitizeInput(it, 60) }
            .filter { it.isNotBlank() }
        val resolvedNames = if (cleanNames.isNotEmpty()) {
            cleanNames
        } else {
            listOf("Split Group ($shareCount people)")
        }
        val cleanTitle = TracmioSecurityEngine.sanitizeInput(splitNote, 80).ifBlank { "Smart Split" }

        viewModelScope.launch(Dispatchers.IO) {
            val perRecipient = if (cleanNames.isNotEmpty()) {
                perPerson
            } else {
                MoneyPaise.roundRupees(perPerson * shareCount)
            }
            try {
                repo.runInTransaction {
                    val activeAccountId = PersonLedgerCalculator.firstActiveAccountId(repo.accounts.first())
                        ?: throw IllegalStateException("Create an active account before saving Smart Split")
                    resolvedNames.forEach { personName ->
                        val person = resolveTransactionPerson(repo, personName)
                            ?: throw IllegalStateException("Could not resolve split recipient")
                        val amountPaise = MoneyPaise.toPaise(perRecipient)
                        adjustPersonLedger(repo, person, "LEND", amountPaise)
                        repo.insertTransaction(
                            TransactionEntity(
                                accountId = activeAccountId,
                                type = "LEND",
                                amount = perRecipient,
                                amountPaise = amountPaise,
                                category = "Smart Split",
                                subcategory = "Person: $personName",
                                personId = person.id,
                                paymentMethod = "UPI",
                                note = "⚡ $cleanTitle · Split with $personName"
                            )
                        )
                    }
                }
            } catch (_: ArithmeticException) {
                statusMessageFlow.value = "Smart Split was not saved because a person's balance exceeds the supported range"
                return@launch
            } catch (error: IllegalStateException) {
                statusMessageFlow.value = error.message ?: "Smart Split could not resolve a recipient"
                return@launch
            }
            statusMessageFlow.value = "Saved Smart Split (${settingsFlow.value.currencySymbol}${"%,.0f".format(perRecipient * resolvedNames.size)} lent)"
        }
    }

    fun addKhataEntry(shopOrFriend: String, itemDescription: String, amount: Double) {
        val cleanShop = TracmioSecurityEngine.sanitizeInput(shopOrFriend, 60)
        if (cleanShop.isBlank() || !isValidPositiveAmount(amount)) {
            statusMessageFlow.value = "Enter a valid shop/friend name and positive amount"
            return
        }
        val repo = requireRepo() ?: return
        val cleanAmt = MoneyPaise.roundRupees(amount)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertKhataEntry(
                KhataEntryEntity(
                    shopOrFriend = cleanShop,
                    itemDescription = TracmioSecurityEngine.sanitizeInput(itemDescription, 100),
                    amount = cleanAmt
                )
            )
            statusMessageFlow.value = "Added Khata entry for $cleanShop"
        }
    }

    fun settleKhataEntry(entry: KhataEntryEntity) {
        if (entry.isSettled) return
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val acc = repo.accounts.first().firstOrNull()
            repo.runInTransaction {
                repo.updateKhataEntry(entry.copy(isSettled = true))
                if (acc != null && isValidPositiveAmount(entry.amount)) {
                    val cleanAmt = MoneyPaise.roundRupees(entry.amount)
                    repo.insertTransaction(
                        TransactionEntity(
                            accountId = acc.id,
                            type = "EXPENSE",
                            amount = cleanAmt,
                            amountPaise = MoneyPaise.toPaise(cleanAmt),
                            category = "Khata & Kirana",
                            paymentMethod = "UPI",
                            note = "Cleared Khata: ${entry.shopOrFriend} (${entry.itemDescription})"
                        )
                    )
                }
            }
            statusMessageFlow.value = "Cleared Khata for ${entry.shopOrFriend}"
        }
    }

    fun deleteKhataEntry(entry: KhataEntryEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) { repo.deleteKhataEntry(entry) }
    }

    // Budgets, Goals, Loans, Wishlist, Cashback, PPU
    fun addBudget(category: String, limit: Double) {
        val cleanCategory = TracmioSecurityEngine.sanitizeInput(category, 60)
        if (cleanCategory.isBlank() || !isValidPositiveAmount(limit)) {
            statusMessageFlow.value = "Enter a valid category and positive monthly limit"
            return
        }
        val repo = requireRepo() ?: return
        val currentMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        viewModelScope.launch(Dispatchers.IO) {
            repo.upsertBudget(cleanCategory, limit, currentMonthKey)
            statusMessageFlow.value = "Saved budget for $cleanCategory ($currentMonthKey)"
        }
    }

    fun addGoal(title: String, target: Double) {
        val cleanTitle = TracmioSecurityEngine.sanitizeInput(title, 60)
        if (cleanTitle.isBlank() || !isValidPositiveAmount(target)) {
            statusMessageFlow.value = "Enter a valid goal name and positive target"
            return
        }
        val repo = requireRepo() ?: return
        val cleanTarget = MoneyPaise.roundRupees(target)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertGoal(
                GoalEntity(
                    name = cleanTitle,
                    title = cleanTitle,
                    targetAmount = cleanTarget,
                    targetPaise = MoneyPaise.toPaise(cleanTarget)
                )
            )
            statusMessageFlow.value = "Created goal: $cleanTitle"
        }
    }

    fun contributeToGoal(goal: GoalEntity, amount: Double) {
        if (!isValidPositiveAmount(amount)) return
        val repo = requireRepo() ?: return
        val cleanAmt = MoneyPaise.roundRupees(amount)
        viewModelScope.launch(Dispatchers.IO) {
            repo.runInTransaction {
                val cur = if (goal.currentAmount > 0) goal.currentAmount else MoneyPaise.toRupees(goal.currentPaise)
                val next = MoneyPaise.roundRupees(cur + cleanAmt)
                repo.updateGoal(goal.copy(currentAmount = next, currentPaise = MoneyPaise.toPaise(next)))
                repo.insertGoalContribution(
                    GoalContributionEntity(
                        goalId = goal.id,
                        amount = cleanAmt,
                        amountPaise = MoneyPaise.toPaise(cleanAmt),
                        note = "Manual deposit"
                    )
                )
            }
            statusMessageFlow.value = "Added ${settingsFlow.value.currencySymbol}${cleanAmt.toInt()} to ${goal.title.ifBlank { goal.name }}"
        }
    }

    fun addLoan(name: String, principal: Double, apr: Double, monthlyEmi: Double) {
        val cleanName = TracmioSecurityEngine.sanitizeInput(name, 60)
        if (cleanName.isBlank() || !isValidPositiveAmount(principal) || !isValidNonNegativeAmount(apr) || !isValidPositiveAmount(monthlyEmi)) {
            statusMessageFlow.value = "Enter valid loan name, principal, APR, and EMI"
            return
        }
        val repo = requireRepo() ?: return
        val cleanPrincipal = MoneyPaise.roundRupees(principal)
        val cleanEmi = MoneyPaise.roundRupees(monthlyEmi)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertLoan(
                LoanEntity(
                    name = cleanName,
                    lender = cleanName,
                    principal = cleanPrincipal,
                    principalPaise = MoneyPaise.toPaise(cleanPrincipal),
                    interestRate = apr,
                    monthlyPayment = cleanEmi,
                    emiPaise = MoneyPaise.toPaise(cleanEmi)
                )
            )
            statusMessageFlow.value = "Added loan: $cleanName"
        }
    }

    fun recordLoanRepayment(loan: LoanEntity, amount: Double) {
        if (!isValidPositiveAmount(amount)) return
        val repo = requireRepo() ?: return
        val cleanAmt = MoneyPaise.roundRupees(amount)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertLoanPayment(
                LoanPaymentEntity(
                    loanId = loan.id,
                    amount = cleanAmt,
                    amountPaise = MoneyPaise.toPaise(cleanAmt)
                )
            )
            statusMessageFlow.value = "Recorded loan payment for ${loan.name.ifBlank { loan.lender }}"
        }
    }

    fun addWishlistCooldown(item: String, price: Double) {
        val cleanItem = TracmioSecurityEngine.sanitizeInput(item, 80)
        if (cleanItem.isBlank() || !isValidPositiveAmount(price)) {
            statusMessageFlow.value = "Enter a valid wishlist item and price"
            return
        }
        val repo = requireRepo() ?: return
        val cleanPrice = MoneyPaise.roundRupees(price)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertWishlistCooldown(WishlistCooldownEntity(itemName = cleanItem, price = cleanPrice))
            statusMessageFlow.value = "Started 24h cooldown for $cleanItem"
        }
    }

    fun skipWishlistAndSave(item: WishlistCooldownEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateWishlistCooldown(item.copy(status = "SKIPPED_SAVED"))
            statusMessageFlow.value = "Skipped ${item.itemName} and saved ${settingsFlow.value.currencySymbol}${item.price.toInt()}!"
        }
    }

    fun buyWishlistItemNow(item: WishlistCooldownEntity) {
        val repo = requireRepo() ?: return
        val cleanPrice = MoneyPaise.roundRupees(item.price)
        viewModelScope.launch(Dispatchers.IO) {
            val accId = repo.accounts.first().firstOrNull()?.id ?: run {
                statusMessageFlow.value = "Create an account or wallet first before logging purchases"
                return@launch
            }
            repo.runInTransaction {
                repo.updateWishlistCooldown(item.copy(status = "PURCHASED"))
                repo.insertTransaction(
                    TransactionEntity(
                        accountId = accId,
                        type = "EXPENSE",
                        amount = cleanPrice,
                        amountPaise = MoneyPaise.toPaise(cleanPrice),
                        category = "Shopping",
                        paymentMethod = "UPI",
                        note = "🛒 Wishlist Purchase: ${item.itemName}"
                    )
                )
                applyRoundUpIfEnabled(repo, cleanPrice)
            }
            statusMessageFlow.value = "Purchased & logged ${item.itemName} (${settingsFlow.value.currencySymbol}${cleanPrice.toInt()})"
        }
    }

    fun addCashbackReward(app: String, amount: Double) {
        val cleanApp = TracmioSecurityEngine.sanitizeInput(app, 60)
        if (cleanApp.isBlank() || !isValidPositiveAmount(amount)) {
            statusMessageFlow.value = "Enter a valid source app and cashback amount"
            return
        }
        val repo = requireRepo() ?: return
        val cleanAmt = MoneyPaise.roundRupees(amount)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertCashbackReward(CashbackRewardEntity(sourceApp = cleanApp, amount = cleanAmt))
            statusMessageFlow.value = "Logged ${settingsFlow.value.currencySymbol}${cleanAmt.toInt()} cashback from $cleanApp"
        }
    }

    fun addPricePerUseItem(name: String, price: Double) {
        val cleanName = TracmioSecurityEngine.sanitizeInput(name, 80)
        if (cleanName.isBlank() || !isValidPositiveAmount(price)) {
            statusMessageFlow.value = "Enter a valid item name and purchase price"
            return
        }
        val repo = requireRepo() ?: return
        val cleanPrice = MoneyPaise.roundRupees(price)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertPricePerUseItem(PricePerUseEntity(itemName = cleanName, purchasePrice = cleanPrice))
            statusMessageFlow.value = "Tracking value for $cleanName"
        }
    }

    fun incrementItemUse(item: PricePerUseEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.updatePricePerUseItem(item.copy(usageCount = item.usageCount + 1))
        }
    }

    // Subscriptions, Academic, Reminders, Trackers
    fun addSubscription(name: String, amount: Double, cycle: String, isSim: Boolean = false, validityDays: Int = 28) {
        val cleanName = TracmioSecurityEngine.sanitizeInput(name, 80)
        if (cleanName.isBlank() || !isValidPositiveAmount(amount) || validityDays <= 0) {
            statusMessageFlow.value = "Enter a valid subscription name, amount, and validity days"
            return
        }
        val repo = requireRepo() ?: return
        val cleanAmt = MoneyPaise.roundRupees(amount)
        viewModelScope.launch(Dispatchers.IO) {
            val due = System.currentTimeMillis() + (validityDays.toLong() * 86_400_000L)
            repo.insertSubscription(
                SubscriptionEntity(
                    name = cleanName,
                    amount = cleanAmt,
                    amountPaise = MoneyPaise.toPaise(cleanAmt),
                    billingCycle = cycle,
                    nextDueDateMillis = due,
                    isSimOrWifi = isSim,
                    validityDays = validityDays
                )
            )
            statusMessageFlow.value = "Added $cleanName"
        }
    }

    fun deleteSubscription(sub: SubscriptionEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) { repo.deleteSubscription(sub) }
    }

    fun paySubscriptionNow(sub: SubscriptionEntity) {
        val repo = requireRepo() ?: return
        val cleanAmt = MoneyPaise.roundRupees(sub.amount)
        viewModelScope.launch(Dispatchers.IO) {
            val accId = repo.accounts.first().firstOrNull()?.id ?: run {
                statusMessageFlow.value = "Create an account or wallet first before paying subscriptions"
                return@launch
            }
            val stepMillis = sub.validityDays.coerceAtLeast(1).toLong() * 86_400_000L
            val nextBase = maxOf(System.currentTimeMillis(), sub.nextDueDateMillis)
            val nextDue = nextBase + stepMillis
            repo.runInTransaction {
                repo.updateSubscription(sub.copy(nextDueDateMillis = nextDue))
                repo.insertTransaction(
                    TransactionEntity(
                        accountId = accId,
                        type = "EXPENSE",
                        amount = cleanAmt,
                        amountPaise = MoneyPaise.toPaise(cleanAmt),
                        category = if (sub.isSimOrWifi) "Recharge / SIM" else "Subscriptions",
                        paymentMethod = "UPI",
                        note = "🔄 Paid ${sub.name} (${sub.billingCycle})"
                    )
                )
                applyRoundUpIfEnabled(repo, cleanAmt)
            }
            statusMessageFlow.value = "Logged ${sub.name} payment & advanced next due date"
        }
    }

    fun addAcademicEvent(title: String, fee: Double, dueDate: String, semester: String) {
        val cleanTitle = TracmioSecurityEngine.sanitizeInput(title, 80)
        if (cleanTitle.isBlank() || !isValidNonNegativeAmount(fee)) {
            statusMessageFlow.value = "Enter a valid academic event title and fee"
            return
        }
        val repo = requireRepo() ?: return
        val cleanFee = MoneyPaise.roundRupees(fee)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertAcademicEvent(
                AcademicEventEntity(
                    title = cleanTitle,
                    feeAmount = cleanFee,
                    dueDate = TracmioSecurityEngine.sanitizeInput(dueDate, 30),
                    semester = TracmioSecurityEngine.sanitizeInput(semester, 30)
                )
            )
            statusMessageFlow.value = "Added academic event: $cleanTitle"
        }
    }

    fun markAcademicEventPaid(event: AcademicEventEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateAcademicEvent(event.copy(isPaid = true, paidAmount = event.feeAmount))
            statusMessageFlow.value = "Marked ${event.title} paid"
        }
    }

    fun addReminder(title: String, amount: Double, dueDate: String) {
        val cleanTitle = TracmioSecurityEngine.sanitizeInput(title, 80)
        if (cleanTitle.isBlank() || !isValidNonNegativeAmount(amount)) {
            statusMessageFlow.value = "Enter a valid reminder title and amount"
            return
        }
        val repo = requireRepo() ?: return
        val cleanAmt = MoneyPaise.roundRupees(amount)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertReminder(
                ReminderItemEntity(
                    title = cleanTitle,
                    amount = cleanAmt,
                    dueDate = TracmioSecurityEngine.sanitizeInput(dueDate, 30)
                )
            )
            statusMessageFlow.value = "Added reminder: $cleanTitle"
        }
    }

    fun toggleReminderCompleted(rem: ReminderItemEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.updateReminder(rem.copy(isCompleted = !rem.isCompleted))
        }
    }

    fun deleteReminder(rem: ReminderItemEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) { repo.deleteReminder(rem) }
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        val (curHour, curMin) = dailyReminderTimeFlow.value
        setDailyReminderConfig(enabled, curHour, curMin)
    }

    fun setDailyReminderConfig(enabled: Boolean, hour: Int, minute: Int) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        dailyReminderEnabledFlow.value = enabled
        dailyReminderTimeFlow.value = safeHour to safeMinute
        prefsStore.saveDailyReminderConfig(enabled, safeHour, safeMinute)
    }

    fun setMonthlyBackupEnabled(enabled: Boolean) {
        monthlyBackupEnabledFlow.value = enabled
        prefsStore.saveMonthlyBackupEnabled(enabled)
    }

    fun resetAllVaultData(onComplete: () -> Unit = {}) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.clearAllTablesForReset()
            val defaultChips = listOf(
                QuickSpendChip("q1", "☕", "Tea", 20.0, "Food & Chai"),
                QuickSpendChip("q2", "🚌", "Auto", 50.0, "Transport & Travel"),
                QuickSpendChip("q3", "🍽️", "Lunch", 120.0, "Food & Chai"),
                QuickSpendChip("q4", "📱", "Recharge", 199.0, "SIM, WiFi & Bills")
            )
            quickChipsFlow.value = defaultChips
            prefsStore.saveQuickSpendChips(defaultChips)
            pendingRefundsFlow.value = emptyList()
            prefsStore.savePendingRefunds(emptyList())
            pinnedToolIdsFlow.value = emptyList()
            prefsStore.savePinnedToolIds(emptyList())
            hiddenDefaultCategoriesFlow.value = emptySet()
            prefsStore.saveHiddenDefaultCategories(emptySet())
            dashboardCardsFlow.value = prefsStore.resetDashboardCards()
            deletedTxFlow.value = null
            deletedPairTxFlow.value = emptyList()
            deletedChipFlow.value = null
            statusMessageFlow.value = "All vault data cleared cleanly"
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    fun addCustomTracker(title: String, type: String, target: Double) {
        val cleanTitle = TracmioSecurityEngine.sanitizeInput(title, 60)
        if (cleanTitle.isBlank() || !isValidPositiveAmount(target)) {
            statusMessageFlow.value = "Enter a valid tracker title and positive target"
            return
        }
        val repo = requireRepo() ?: return
        val cleanTarget = MoneyPaise.roundRupees(target)
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertCustomTracker(
                CustomTrackerEntity(
                    title = cleanTitle,
                    trackerType = type,
                    targetValue = cleanTarget,
                    unit = if (type == "SAVINGS") settingsFlow.value.currencySymbol else "pts"
                )
            )
            statusMessageFlow.value = "Started tracker: $cleanTitle"
        }
    }

    fun incrementCustomTracker(tracker: CustomTrackerEntity, delta: Double) {
        if (!delta.isFinite() || delta == 0.0) return
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val entry = CustomTrackerEntryEntity(trackerId = tracker.id, deltaValue = delta)
            repo.runInTransaction {
                repo.insertTrackerEntry(entry)
                repo.updateCustomTracker(CustomTrackersCalculator.applyEntryDelta(tracker, entry))
            }
        }
    }

    fun deleteCustomTracker(tracker: CustomTrackerEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) { repo.deleteCustomTracker(tracker) }
    }

    fun addTrackerFolder(folderName: String, icon: String) {
        val cleanName = TracmioSecurityEngine.sanitizeInput(folderName, 40)
        if (cleanName.isBlank()) return
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repo.insertTrackerFolder(TrackerFolderEntity(folderName = cleanName, icon = icon))
        }
    }

    fun deleteTrackerFolder(folder: TrackerFolderEntity) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) { repo.deleteTrackerFolder(folder) }
    }

    // App Lock & Security Audit
    fun refreshAppLockState() {
        appLockStateFlow.value = appLockManager.getState()
    }

    fun enableAppLock(pin: String, biometric: Boolean, question: String, answer: String): String {
        return runCatching {
            val recoveryKey = appLockManager.enableLock(pin, biometric, question, answer)
            appLockStateFlow.value = appLockManager.getState()
            statusMessageFlow.value = "App Lock enabled. Store your recovery key safely."
            recoveryKey
        }.getOrElse { err ->
            appLockStateFlow.value = appLockManager.getState()
            statusMessageFlow.value = err.localizedMessage ?: "Unable to enable App Lock"
            ""
        }
    }

    fun verifyCurrentPinForSensitiveAction(pin: String): Boolean {
        val ok = appLockManager.verifyPin(pin)
        appLockStateFlow.value = appLockManager.getState()
        return ok
    }

    fun disableAppLock() {
        runCatching {
            appLockManager.disableLock()
            appLockStateFlow.value = appLockManager.getState()
            isAppLockedFlow.value = false
            statusMessageFlow.value = "App Lock disabled"
        }.onFailure { err ->
            appLockStateFlow.value = appLockManager.getState()
            statusMessageFlow.value = err.localizedMessage ?: "Failed to disable App Lock"
        }
    }

    fun unlockWithPin(pin: String): Boolean {
        val ok = appLockManager.verifyPin(pin)
        appLockStateFlow.value = appLockManager.getState()
        if (ok) isAppLockedFlow.value = false
        return ok
    }

    fun unlockWithBiometricSuccess() {
        appLockManager.resetLockoutOnBiometricSuccess()
        appLockStateFlow.value = appLockManager.getState()
        isAppLockedFlow.value = false
    }

    fun recoverPinWithSecret(secret: String, newPin: String?): Boolean {
        return runCatching {
            val ok = appLockManager.verifyRecoveryAndReset(secret, newPin)
            appLockStateFlow.value = appLockManager.getState()
            if (ok) {
                isAppLockedFlow.value = false
                statusMessageFlow.value = if (newPin.isNullOrBlank()) "App Lock reset & unlocked" else "PIN updated & unlocked"
            }
            ok
        }.getOrElse { err ->
            statusMessageFlow.value = err.localizedMessage ?: "Recovery failed"
            false
        }
    }

    fun runDatabaseHealthReport(): TracmioSecurityEngine.DatabaseHealthReport {
        val repo = repositoryFlow.value
        if (repo == null) {
            return TracmioSecurityEngine.DatabaseHealthReport(
                isHealthy = false,
                pragmaIntegrity = "vault_locked",
                foreignKeyErrors = 0,
                accountCount = 0,
                transactionCount = 0,
                trackerCount = 0,
                orphanedTransactions = 0,
                diagnosticSummary = "Encrypted vault is unavailable or locked."
            )
        }
        val st = uiState.value
        return repo.runDatabaseHealthCheck(st.accounts.size, st.transactions.size, st.customTrackers.size)
    }

    fun repairDatabaseOrphans(onComplete: (TracmioSecurityEngine.DatabaseHealthReport) -> Unit) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val repaired = runCatching { repo.repairOrphanRecords() }.getOrDefault(0)
            val st = uiState.value
            val refreshed = repo.runDatabaseHealthCheck(st.accounts.size, st.transactions.size, st.customTrackers.size)
            statusMessageFlow.value = if (repaired > 0) {
                "Repaired $repaired orphan/UID records"
            } else {
                "No orphan records needed repair"
            }
            withContext(Dispatchers.Main) {
                onComplete(refreshed)
            }
        }
    }

    fun buildBackupJson(): String {
        return NativeBackupService.buildFullBackupJson(
            state = uiState.value,
            settings = settingsFlow.value,
            appFilesDir = appContext.filesDir,
            categories = categoriesFlow.value
        )
    }

    fun prepareBackupPreview(rawText: String, password: CharArray? = null) {
        val passCopy = password?.copyOf()
        val repo = requireRepo()
        if (repo == null) {
            passCopy?.fill('\u0000')
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val isEncrypted = rawText.contains("\"cipherText\"")
                if (isEncrypted && (passCopy == null || passCopy.isEmpty())) {
                    statusMessageFlow.value = "This backup is encrypted. Use 'Import Encrypted' and enter your password."
                    return@launch
                }
                val plain = runCatching {
                    if (isEncrypted && passCopy != null) {
                        TracmioSecurityEngine.decryptBackup(rawText, passCopy)
                    } else {
                        rawText
                    }
                }.getOrElse {
                    statusMessageFlow.value = "Backup decrypt failed: wrong password or corrupted envelope"
                    return@launch
                }

                val preview = runCatching { repo.inspectBackupPayload(plain) }.getOrElse { err ->
                    statusMessageFlow.value = err.localizedMessage ?: "Invalid backup JSON format"
                    return@launch
                }
                pendingBackupPreviewFlow.value = PendingBackupPreview(plainJson = plain, report = preview)
            } finally {
                passCopy?.fill('\u0000')
            }
        }
    }

    fun dismissBackupPreview() {
        pendingBackupPreviewFlow.value = null
    }

    fun confirmBackupRestore(mode: FinanceRepository.BackupRestoreMode) {
        val pending = pendingBackupPreviewFlow.value ?: return
        val repo = requireRepo() ?: return
        pendingBackupPreviewFlow.value = null
        viewModelScope.launch(Dispatchers.IO) {
            val report = runCatching {
                repo.restoreBackupJson(
                    jsonText = pending.plainJson,
                    mode = mode,
                    appFilesDir = appContext.filesDir
                )
            }.getOrElse { err ->
                statusMessageFlow.value = "Restore failed: ${err.localizedMessage ?: "invalid payload"}"
                return@launch
            }
            applyPreferencesFromBackupJson(pending.plainJson, report.restoredAttachmentMap)
            lastRestoreReportFlow.value = report
            statusMessageFlow.value = report.details
        }
    }

    fun importBackupJsonText(rawText: String, password: CharArray? = null) {
        val passCopy = password?.copyOf()
        val repo = requireRepo()
        if (repo == null) {
            passCopy?.fill('\u0000')
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val plain = runCatching {
                    if (passCopy != null && rawText.contains("\"cipherText\"")) {
                        TracmioSecurityEngine.decryptBackup(rawText, passCopy)
                    } else {
                        rawText
                    }
                }.getOrElse {
                    statusMessageFlow.value = "Import failed: wrong password or corrupted backup"
                    return@launch
                }
                val report = runCatching {
                    repo.restoreBackupJson(
                        jsonText = plain,
                        mode = FinanceRepository.BackupRestoreMode.SAFE_MERGE,
                        appFilesDir = appContext.filesDir
                    )
                }.getOrElse { err ->
                    statusMessageFlow.value = "Import failed: ${err.localizedMessage ?: "invalid backup"}"
                    return@launch
                }
                applyPreferencesFromBackupJson(plain, report.restoredAttachmentMap)
                lastRestoreReportFlow.value = report
                statusMessageFlow.value = report.details
            } finally {
                passCopy?.fill('\u0000')
            }
        }
    }

    fun importLegacyJsonText(rawText: String) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val report = runCatching {
                LegacyMigrationGuard.importLegacyJsonSnapshotToRepo(rawText, repo)
            }.getOrElse { err ->
                statusMessageFlow.value = "Legacy JSON import failed: ${err.localizedMessage}"
                return@launch
            }
            lastRestoreReportFlow.value = report
            statusMessageFlow.value = "Legacy JSON imported: ${report.details}"
        }
    }

    fun importLegacyDatabaseUri(uri: Uri) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val report = runCatching {
                LegacyMigrationGuard.importLegacySqliteDbUri(appContext, uri, repo)
            }.getOrElse { err ->
                statusMessageFlow.value = "Legacy DB import failed: ${err.localizedMessage}"
                return@launch
            }
            lastRestoreReportFlow.value = report
            statusMessageFlow.value = "Legacy DB imported: ${report.details}"
        }
    }

    private fun applyPreferencesFromBackupJson(plain: String, attachmentMap: Map<String, String>) {
        runCatching {
            val obj = JSONObject(plain)
            obj.optJSONObject("appPreferences")?.let { p ->
                val rawWallpaperPath = if (p.has("customWallpaperPath") && !p.isNull("customWallpaperPath")) {
                    p.optString("customWallpaperPath", "").takeIf { it.isNotBlank() }
                } else null
                val mappedWallpaper = rawWallpaperPath?.let { attachmentMap[it] ?: it }
                val rootCanon = appContext.filesDir.canonicalPath
                val validatedWallpaper = mappedWallpaper?.let { candidate ->
                    runCatching {
                        val f = File(candidate)
                        val canon = f.canonicalPath
                        if (f.exists() && f.isFile && canon.startsWith(rootCanon + File.separator)) canon else null
                    }.getOrNull()
                }

                val rawPhotoObj = p.optJSONObject("personalPhoto")
                val decodedPhoto = StudioPrefsCodec.decodePersonalPhotoObj(rawPhotoObj)
                val mappedPhotoPath = decodedPhoto.localPath?.let { attachmentMap[it] ?: it }
                val validatedPhotoPath = mappedPhotoPath?.let { candidate ->
                    runCatching {
                        val f = File(candidate)
                        val canon = f.canonicalPath
                        if (f.exists() && f.isFile && canon.startsWith(rootCanon + File.separator)) canon else null
                    }.getOrNull()
                }

                prefsStore.updateSettings { cur ->
                    val restoredCustomThemes = if (p.has("customThemes")) {
                        StudioPrefsCodec.decodeCustomThemesArray(p.optJSONArray("customThemes"))
                    } else {
                        cur.customThemes
                    }
                    val restoredActiveCustomId = if (p.has("activeCustomThemeId") && !p.isNull("activeCustomThemeId")) {
                        p.optString("activeCustomThemeId", "").takeIf { it.isNotBlank() }
                    } else if (p.has("activeCustomThemeId")) {
                        null
                    } else {
                        cur.activeCustomThemeId
                    }
                    val restoredMoney = if (p.has("moneyStyle")) {
                        StudioPrefsCodec.decodeMoneyStyleObj(p.optJSONObject("moneyStyle"))
                    } else {
                        cur.moneyStyle
                    }
                    val restoredPhoto = if (rawPhotoObj != null) {
                        decodedPhoto.copy(localPath = validatedPhotoPath ?: cur.personalPhoto.localPath)
                    } else {
                        cur.personalPhoto
                    }
                    val restoredLiquidGlass = if (p.has("liquidGlass")) {
                        StudioPrefsCodec.decodeLiquidGlassObj(p.optJSONObject("liquidGlass"))
                    } else {
                        cur.liquidGlass
                    }
                    val uiScaleLevel = p.optDouble("uiScaleLevel", cur.uiScaleLevel.toDouble()).toFloat().coerceIn(3.0f, 7.0f)
                    val uiScale = if (p.has("uiScaleLevel")) uiScaleFromLevel(uiScaleLevel) else {
                        p.optDouble("uiScale", cur.uiScale.toDouble()).toFloat().coerceIn(0.8f, 1.3f)
                    }
                    val importedName = if (p.has("userName")) {
                        TracmioSecurityEngine.sanitizeInput(p.optString("userName", ""), 40)
                    } else {
                        cur.userName
                    }

                    cur.copy(
                        userName = importedName,
                        currencySymbol = TracmioSecurityEngine.sanitizeInput(p.optString("currencySymbol", cur.currencySymbol), 6).ifBlank { cur.currencySymbol },
                        themePreset = p.optString("themePreset", cur.themePreset),
                        glassUiStyle = p.optString("glassUiStyle", cur.glassUiStyle),
                        wallpaperPreset = p.optString("wallpaperPreset", cur.wallpaperPreset),
                        backgroundVisibility = p.optDouble("backgroundVisibility", cur.backgroundVisibility.toDouble()).toFloat().coerceIn(0.05f, 1.0f),
                        wallpaperBlurDp = p.optDouble("wallpaperBlurDp", cur.wallpaperBlurDp.toDouble()).toFloat().coerceIn(0f, 30f),
                        glowIntensity = p.optDouble("glowIntensity", cur.glowIntensity.toDouble()).toFloat().coerceIn(0.1f, 1.2f),
                        uiScale = uiScale,
                        uiScaleLevel = uiScaleLevel,
                        deviceMotionEnabled = p.optBoolean("deviceMotionEnabled", cur.deviceMotionEnabled),
                        animationStyle = p.optInt("animationStyle", cur.animationStyle),
                        customPrimaryHex = TracmioSecurityEngine.sanitizeInput(p.optString("customPrimaryHex", cur.customPrimaryHex), 16).ifBlank { cur.customPrimaryHex },
                        customSecondaryHex = TracmioSecurityEngine.sanitizeInput(p.optString("customSecondaryHex", cur.customSecondaryHex), 16).ifBlank { cur.customSecondaryHex },
                        customWallpaperPath = validatedWallpaper ?: cur.customWallpaperPath,
                        roundUpEnabled = p.optBoolean("roundUpEnabled", cur.roundUpEnabled),
                        activeCustomThemeId = restoredActiveCustomId,
                        customThemes = restoredCustomThemes,
                        moneyStyle = restoredMoney,
                        personalPhoto = restoredPhoto,
                        iconScalePct = p.optInt("iconScalePct", cur.iconScalePct).coerceIn(80, 120),
                        iconFrameStyle = p.optString("iconFrameStyle", cur.iconFrameStyle),
                        iconGlowPct = p.optInt("iconGlowPct", cur.iconGlowPct).coerceIn(0, 150),
                        cardSize = p.optString("cardSize", cur.cardSize),
                        cardShape = p.optString("cardShape", cur.cardShape),
                        cardRadiusPx = p.optInt("cardRadiusPx", cur.cardRadiusPx).coerceIn(8, 32),
                        cardBorderWidthPx = p.optDouble("cardBorderWidthPx", cur.cardBorderWidthPx.toDouble()).toFloat().coerceIn(0.8f, 3.0f),
                        cardBorderOpacity = p.optInt("cardBorderOpacity", cur.cardBorderOpacity).coerceIn(10, 90),
                        parallaxIntensity = p.optInt("parallaxIntensity", cur.parallaxIntensity).coerceIn(0, 150),
                        liquidGlass = restoredLiquidGlass
                    )
                }
                if (p.has("dailyReminderEnabled")) {
                    setDailyReminderEnabled(p.optBoolean("dailyReminderEnabled", false))
                }
                if (p.has("monthlyBackupEnabled")) {
                    setMonthlyBackupEnabled(p.optBoolean("monthlyBackupEnabled", false))
                }
                p.optJSONArray("dashboardCards")?.let { dashArr ->
                    val parsedCards = prefsStore.parseDashboardCardsJson(dashArr)
                    dashboardCardsFlow.value = parsedCards
                    prefsStore.saveDashboardCards(parsedCards)
                }
            }
            obj.optJSONArray("dashboardCards")?.let { dashArr ->
                val parsedCards = prefsStore.parseDashboardCardsJson(dashArr)
                dashboardCardsFlow.value = parsedCards
                prefsStore.saveDashboardCards(parsedCards)
            }
            obj.optJSONArray("quickSpendChips")?.let { arr ->
                val chips = (0 until arr.length()).map { idx ->
                    val c = arr.getJSONObject(idx)
                    QuickSpendChip(
                        id = c.optString("id", "q_$idx"),
                        emoji = c.optString("emoji", "⚡"),
                        title = TracmioSecurityEngine.sanitizeInput(c.optString("title", "Spend"), 30),
                        amount = c.optDouble("amount", 0.0),
                        category = TracmioSecurityEngine.sanitizeInput(c.optString("category", "Other"), 40)
                    )
                }.filter { it.amount.isFinite() && it.amount > 0.0 }
                if (chips.isNotEmpty()) {
                    quickChipsFlow.value = chips
                    prefsStore.saveQuickSpendChips(chips)
                }
            }
            obj.optJSONArray("pendingRefunds")?.let { arr ->
                val refs = (0 until arr.length()).map { idx ->
                    val r = arr.getJSONObject(idx)
                    PendingRefundItem(
                        id = r.optString("id", "ref_$idx"),
                        title = TracmioSecurityEngine.sanitizeInput(r.optString("title", "Refund"), 80),
                        source = TracmioSecurityEngine.sanitizeInput(r.optString("source", "Store / App"), 50),
                        amount = r.optDouble("amount", 0.0),
                        expectedDate = TracmioSecurityEngine.sanitizeInput(r.optString("expectedDate", "Soon"), 30),
                        isReceived = r.optBoolean("isReceived", false)
                    )
                }.filter { it.amount.isFinite() && it.amount > 0.0 }
                pendingRefundsFlow.value = refs
                prefsStore.savePendingRefunds(refs)
            }
            obj.optJSONArray("pinnedToolIds")?.let { arr ->
                val pins = (0 until arr.length()).map { arr.getString(it) }
                pinnedToolIdsFlow.value = pins
                prefsStore.savePinnedToolIds(pins)
            }
        }
    }

    fun importCsvText(csvText: String) {
        val repo = requireRepo() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val defaultAccId = repo.accounts.first().firstOrNull()?.id ?: run {
                statusMessageFlow.value = "Create an account or wallet first before importing CSV transactions"
                return@launch
            }
            val parsed = CsvParser.parseCsvTransactions(csvText, defaultAccId)
            repo.runInTransaction {
                parsed.forEach { repo.insertTransaction(it) }
            }
            statusMessageFlow.value = "Imported ${parsed.size} CSV transactions"
        }
    }

    private data class CoreLedgerSnapshot(
        val accounts: List<AccountEntity>,
        val transactions: List<TransactionEntity>,
        val budgets: List<BudgetEntity>,
        val goals: List<GoalEntity>,
        val loans: List<LoanEntity>
    )

    private data class PlanningExtrasSnapshot(
        val goalContributions: List<GoalContributionEntity>,
        val loanPayments: List<LoanPaymentEntity>,
        val persons: List<PersonEntity>,
        val customTrackers: List<CustomTrackerEntity>,
        val trackerFolders: List<TrackerFolderEntity>
    )

    private data class ToolsEntitiesSnapshot(
        val subscriptions: List<SubscriptionEntity>,
        val academicEvents: List<AcademicEventEntity>,
        val reminders: List<ReminderItemEntity>,
        val khataEntries: List<KhataEntryEntity>,
        val wishlistCooldowns: List<WishlistCooldownEntity>
    )

    private data class RewardAndTrackSnapshot(
        val cashbackRewards: List<CashbackRewardEntity>,
        val pricePerUseItems: List<PricePerUseEntity>,
        val trackerEntries: List<CustomTrackerEntryEntity>,
        val quickSpendChips: List<QuickSpendChip>,
        val pendingRefunds: List<PendingRefundItem>
    )

    private data class UiFlagsSnapshot(
        val statusMessage: String?,
        val deletedTx: TransactionEntity?,
        val deletedChip: QuickSpendChip?,
        val isAppLocked: Boolean,
        val appLockState: AppLockState
    )

    private data class AuxFlagsSnapshot(
        val vaultInitState: TracmioSecurityEngine.VaultInitState,
        val pinnedToolIds: List<String>,
        val pendingNotificationAction: String?,
        val dailyReminderEnabled: Boolean,
        val dailyReminderHour: Int,
        val dailyReminderMinute: Int,
        val monthlyBackupEnabled: Boolean
    )

    private data class CustomizationSnapshot(
        val categoryEntities: List<CategoryEntity>,
        val subcategoriesByCategory: Map<String, List<String>>,
        val hiddenDefaultCategories: Set<String>,
        val dashboardCards: List<DashboardCardConfig>,
        val hasPendingLegacyMigration: Boolean = false
    )
}
