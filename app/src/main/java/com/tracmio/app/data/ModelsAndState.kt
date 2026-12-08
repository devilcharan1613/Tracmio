package com.tracmio.app.data

import com.tracmio.app.data.local.*

data class AccountAllocation(
    val id: String = "1",
    val category: String,
    val allocatedAmount: Double = 0.0,
    val percentage: Double = 0.0
) {
    constructor(category: String, percentage: Double) : this("1", category, 0.0, percentage)
}

data class QuickSpendChip(
    val id: String,
    val emoji: String,
    val title: String,
    val amount: Double,
    val category: String = "Food & Chai"
)

data class PendingRefundItem(
    val id: String = "",
    val title: String,
    val source: String = "Store / App",
    val amount: Double,
    val expectedDate: String = "Soon",
    val isReceived: Boolean = false
)

enum class SpendingChartWindow {
    DAILY, WEEKLY, MONTHLY, YEARLY
}

data class UpiSmsDraft(
    val merchant: String,
    val amount: Double,
    val type: String,
    val upiApp: String,
    val paymentMethod: String = "UPI"
)

data class AppLockState(
    val isEnabled: Boolean = false,
    val pin: String = "",
    val pinLength: Int = 4,
    val biometricEnabled: Boolean = false,
    val securityQuestion: String = "",
    val securityAnswerHash: String = "",
    val recoveryKey: String = "",
    val failedAttempts: Int = 0,
    val lockoutRemainingSeconds: Int = 0,
    val secureStorageAvailable: Boolean = true
)

enum class DashboardCardId(val defaultTitle: String, val description: String) {
    TOTAL_BALANCE("Total Balance", "Aurora balance hero card with Income & Expense totals"),
    SAFE_TO_SPEND("Safe to Spend Today", "Daily spending allowance from monthly budget & income"),
    MONTHLY_PACE("Monthly Pace", "Monthly spend pace bar with target needle"),
    QUICK_STATS("Quick Stats (2×2)", "Borrowed, Lent, Net Worth & Transactions tiles"),
    RECENT_TRANSACTIONS("Recent Transactions", "Latest 4 ledger entries"),
    ACCOUNTS_STRIP("Accounts & Wallets Strip", "Horizontal wallet quick overview"),
    QUICK_SPEND_CHIPS("1-Tap Quick Spend", "Instant one-tap expense chips"),
    QUICK_INTELLIGENCE("Quick Intelligence", "Financial X-Ray, Story, Spending DNA & Calendar"),
    SMS_QUICK_LOG("UPI / SMS Quick-Log", "Offline UPI & bank alert parser"),
    MONTHLY_SPENDING("Monthly Spending", "Current-month expense total and category view"),
    QUICK_ACTIONS("Quick Actions", "Shortcuts for common finance tasks"),
    SAVINGS_GOALS("Savings Goals", "Progress on active savings targets"),
    UPCOMING_BILLS("Upcoming Bills", "Active subscriptions and scheduled reminders"),
    CASH_FLOW("Cash Flow", "Current-month income versus expense")
}

data class DashboardCardConfig(
    val id: DashboardCardId,
    val visible: Boolean = true
)

val DEFAULT_DASHBOARD_CARDS: List<DashboardCardConfig> = listOf(
    DashboardCardConfig(DashboardCardId.TOTAL_BALANCE, true),
    DashboardCardConfig(DashboardCardId.MONTHLY_SPENDING, true),
    DashboardCardConfig(DashboardCardId.CASH_FLOW, true),
    DashboardCardConfig(DashboardCardId.MONTHLY_PACE, true),
    DashboardCardConfig(DashboardCardId.SAFE_TO_SPEND, true),
    DashboardCardConfig(DashboardCardId.QUICK_ACTIONS, true),
    DashboardCardConfig(DashboardCardId.RECENT_TRANSACTIONS, true),
    DashboardCardConfig(DashboardCardId.QUICK_STATS, false),
    DashboardCardConfig(DashboardCardId.SAVINGS_GOALS, false),
    DashboardCardConfig(DashboardCardId.UPCOMING_BILLS, false),
    DashboardCardConfig(DashboardCardId.ACCOUNTS_STRIP, false),
    DashboardCardConfig(DashboardCardId.QUICK_SPEND_CHIPS, false),
    DashboardCardConfig(DashboardCardId.QUICK_INTELLIGENCE, false),
    DashboardCardConfig(DashboardCardId.SMS_QUICK_LOG, false)
)

val DEFAULT_CATEGORIES: List<String> = listOf(
    "Food & Chai",
    "Khata & Kirana",
    "Transport & Travel",
    "SIM, WiFi & Bills",
    "College & Exams",
    "Family & Income",
    "Shopping & Personal",
    "Health & Medical",
    "Entertainment",
    "Investment",
    "Fuel & Commute",
    "Rent & Housing",
    "Recharge & WiFi",
    "Gifts & Celebrations",
    "Business & Studio",
    "Pets & Care",
    "Other"
)

fun isBuiltInCategory(name: String): Boolean =
    DEFAULT_CATEGORIES.any { it.equals(name.trim(), ignoreCase = true) }

data class NativeTracmioUiState(
    val vaultInitState: com.tracmio.app.data.security.TracmioSecurityEngine.VaultInitState =
        com.tracmio.app.data.security.TracmioSecurityEngine.VaultInitState.Ready,
    val accounts: List<AccountEntity> = emptyList(),
    val archivedAccounts: List<AccountEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val goalContributions: List<GoalContributionEntity> = emptyList(),
    val loans: List<LoanEntity> = emptyList(),
    val loanPayments: List<LoanPaymentEntity> = emptyList(),
    val persons: List<PersonEntity> = emptyList(),
    val customTrackers: List<CustomTrackerEntity> = emptyList(),
    val trackerEntries: List<CustomTrackerEntryEntity> = emptyList(),
    val trackerFolders: List<TrackerFolderEntity> = emptyList(),
    val subscriptions: List<SubscriptionEntity> = emptyList(),
    val academicEvents: List<AcademicEventEntity> = emptyList(),
    val reminders: List<ReminderItemEntity> = emptyList(),
    val khataEntries: List<KhataEntryEntity> = emptyList(),
    val wishlistCooldowns: List<WishlistCooldownEntity> = emptyList(),
    val cashbackRewards: List<CashbackRewardEntity> = emptyList(),
    val pricePerUseItems: List<PricePerUseEntity> = emptyList(),
    val pendingRefunds: List<PendingRefundItem> = emptyList(),
    val quickSpendChips: List<QuickSpendChip> = listOf(
        QuickSpendChip("q1", "☕", "Tea", 20.0, "Food & Chai"),
        QuickSpendChip("q2", "🚌", "Auto", 50.0, "Transport & Travel"),
        QuickSpendChip("q3", "🍽️", "Lunch", 120.0, "Food & Chai"),
        QuickSpendChip("q4", "📱", "Recharge", 199.0, "SIM, WiFi & Bills")
    ),
    val totalBalance: Double = 0.0,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val statusMessage: String? = null,
    val recentlyDeletedTransaction: TransactionEntity? = null,
    val recentlyDeletedChip: QuickSpendChip? = null,
    val hasPendingUndo: Boolean = false,
    val isAppLocked: Boolean = false,
    val appLockState: AppLockState = AppLockState(),
    val categories: List<String> = DEFAULT_CATEGORIES,
    val categoryEntities: List<CategoryEntity> = emptyList(),
    val subcategoriesByCategory: Map<String, List<String>> = emptyMap(),
    val dashboardCards: List<DashboardCardConfig> = DEFAULT_DASHBOARD_CARDS,
    val pendingNotificationAction: String? = null,
    val pinnedToolIds: List<String> = emptyList(),
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 21,
    val dailyReminderMinute: Int = 0,
    val monthlyBackupEnabled: Boolean = false,
    val hasPendingLegacyMigration: Boolean = false
)
