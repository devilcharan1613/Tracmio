package com.tracmio.app.ui.nativeapp

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Stable icon identity for every first-party Tracmio destination.
 * Keeping this mapping separate from labels/emojis prevents the UI from
 * changing iconography when copy or translations are updated.
 */
internal fun tracmioIconKeyFor(moduleId: String): String = when (moduleId) {
    "home", "dashboard" -> "home"
    "accounts", "cash_counter" -> "accounts"
    "wallets" -> "wallet"
    "transactions" -> "transactions"
    "add" -> "add"
    "income" -> "income"
    "expense" -> "expense"
    "transfer" -> "transfer"
    "borrow" -> "borrow"
    "lend" -> "lend"
    "categories" -> "categories"
    "subcategories" -> "layers"
    "budgets" -> "budgets"
    "savings_goals", "goals", "custom_trackers" -> "goals"
    "loans_emi", "debt_planner", "runway" -> "debt"
    "credit_cards" -> "credit_card"
    "subscriptions", "recharge" -> "subscriptions"
    "trackers", "calendar" -> "trackers"
    "reports", "data_export" -> "reports"
    "charts", "cashback", "cashflow" -> "charts"
    "reminders" -> "reminders"
    "no_spend_streak" -> "streak"
    "people", "khata" -> "people"
    "insights", "financial_xray", "money_story", "spending_dna" -> "insights"
    "tools_hub" -> "tools"
    "customize_dashboard" -> "dashboard_custom"
    "theme_studio", "themes" -> "theme"
    "icon_studio" -> "layers"
    "animation_studio" -> "animation"
    "backup_restore", "data_backup" -> "backup"
    "security", "app_lock", "permissions" -> "security"
    "biometric" -> "biometric"
    "export" -> "export"
    "import" -> "import"
    "settings" -> "settings"
    "help", "guide" -> "help"
    "about" -> "about"
    "search", "global_search" -> "search"
    "refunds", "warranty_vault" -> "receipt"
    "wishlist" -> "wishlist"
    "cashback_rewards" -> "rewards"
    "price_per_use", "calculator" -> "calculator"
    "round_up" -> "savings"
    "time_machine" -> "calendar"
    "sync" -> "sync"
    "data" -> "data"
    "more" -> "more"
    else -> "default"
}

internal fun tracmioIconFor(moduleId: String): ImageVector = when (tracmioIconKeyFor(moduleId)) {
    "home" -> Icons.Filled.Home
    "accounts" -> Icons.Filled.AccountBalance
    "wallet" -> Icons.Filled.AccountBalanceWallet
    "transactions" -> Icons.AutoMirrored.Filled.ReceiptLong
    "add" -> Icons.Filled.AddCircle
    "income" -> Icons.Filled.ArrowDownward
    "expense" -> Icons.Filled.ArrowUpward
    "transfer" -> Icons.Filled.SwapHoriz
    "borrow" -> Icons.Filled.ArrowDownward
    "lend" -> Icons.Filled.ArrowUpward
    "categories" -> Icons.Filled.Category
    "layers" -> Icons.Filled.Layers
    "budgets" -> Icons.Filled.PieChart
    "goals" -> Icons.Filled.TrackChanges
    "debt" -> Icons.Filled.Calculate
    "credit_card" -> Icons.Filled.CreditCard
    "subscriptions" -> Icons.Filled.CalendarToday
    "trackers" -> Icons.Filled.ShowChart
    "reports" -> Icons.Filled.BarChart
    "charts" -> Icons.Filled.PieChart
    "reminders" -> Icons.Filled.Notifications
    "streak" -> Icons.Filled.TrendingUp
    "people" -> Icons.Filled.Groups
    "insights" -> Icons.Filled.AutoAwesome
    "tools" -> Icons.Filled.AutoAwesomeMosaic
    "dashboard_custom" -> Icons.Filled.Dashboard
    "theme" -> Icons.Filled.Palette
    "animation" -> Icons.Filled.PlayArrow
    "backup" -> Icons.Filled.CloudUpload
    "security" -> Icons.Filled.Security
    "biometric" -> Icons.Filled.Fingerprint
    "export" -> Icons.Filled.PictureAsPdf
    "import" -> Icons.Filled.FileDownload
    "settings" -> Icons.Filled.Settings
    "help" -> Icons.AutoMirrored.Filled.MenuBook
    "about" -> Icons.Filled.Info
    "search" -> Icons.Filled.Search
    "receipt" -> Icons.AutoMirrored.Filled.ReceiptLong
    "wishlist" -> Icons.Filled.Favorite
    "rewards" -> Icons.Filled.Star
    "calculator" -> Icons.Filled.Calculate
    "savings" -> Icons.Filled.Savings
    "calendar" -> Icons.Filled.CalendarToday
    "sync" -> Icons.Filled.Sync
    "data" -> Icons.Filled.Storage
    "more" -> Icons.Filled.MoreHoriz
    else -> Icons.Filled.AutoAwesome
}

/** Module ids represented by the app icon sheet and the live Tools Hub. */
internal val TRACMIO_ICON_CATALOG_IDS = setOf(
    "home", "accounts", "wallets", "transactions", "add", "income", "expense", "transfer",
    "borrow", "lend", "categories", "subcategories", "budgets", "savings_goals", "loans_emi",
    "credit_cards", "subscriptions", "trackers", "reports", "charts", "reminders",
    "no_spend_streak", "people", "debt_planner", "cashflow", "insights", "tools_hub",
    "customize_dashboard", "theme_studio", "icon_studio", "animation_studio", "backup_restore",
    "security", "biometric", "export", "import", "settings", "help", "about", "search",
    "khata", "recharge", "refunds", "wishlist", "cashback", "price_per_use", "round_up",
    "runway", "warranty_vault", "financial_xray", "money_story", "global_search", "spending_dna",
    "calendar", "time_machine", "data_export", "app_lock", "permissions", "custom_trackers", "themes",
    "cash_counter", "guide"
)
