package com.tracmio.app.ui.nativeapp

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tracmio.app.R
import java.io.File

data class TracmioIconSpec(
    val id: String,
    val label: String,
    val row: Int,
    val category: String,
    val accentHex: String,
    val usage: String
)

object TracmioIconCatalog {
    val CATEGORIES: List<Pair<Int?, String>> = listOf(
        null to "All (48)",
        1 to "Core & Flow",
        2 to "Planning & Ledger",
        3 to "Analytics & Studios",
        4 to "System & Utilities"
    )

    val ALL_ICONS: List<TracmioIconSpec> = listOf(
        TracmioIconSpec("home", "Home", 1, "Core & Flow", "#18FF8E", "Bottom Nav Slot 1 (Filled green squircle when selected)"),
        TracmioIconSpec("accounts", "Accounts", 1, "Core & Flow", "#38BDF8", "Bottom Nav Slot 2 & Quick Actions Tile 3"),
        TracmioIconSpec("wallets", "Wallets", 1, "Core & Flow", "#0EA5E9", "Cash & Digital Wallets cards, Quick Wallet modal"),
        TracmioIconSpec("transactions", "Transactions", 1, "Core & Flow", "#A855F7", "Bottom Nav Slot 4 & Ledger screen header"),
        TracmioIconSpec("add", "Add", 1, "Core & Flow", "#18FF8E", "Center Elevated Floating FAB & Quick Actions Tile 1"),
        TracmioIconSpec("income", "Income", 1, "Core & Flow", "#22FF88", "Hero Income stat badge & Add Transaction Type 2"),
        TracmioIconSpec("expense", "Expense", 1, "Core & Flow", "#FF5B73", "Hero Expense stat badge & Add Transaction Type 1"),
        TracmioIconSpec("transfer", "Transfer", 1, "Core & Flow", "#38BDF8", "Quick Actions Tile 2 & Internal Transfer modal"),
        TracmioIconSpec("borrow", "Borrow", 1, "Core & Flow", "#FBBF24", "Add Transaction Type 4 & Borrowed stat tile"),
        TracmioIconSpec("lend", "Lend", 1, "Core & Flow", "#C084FC", "Add Transaction Type 5 & People Receivable"),
        TracmioIconSpec("categories", "Categories", 1, "Core & Flow", "#00F5D4", "Manage Categories sheet & Filter drawer"),
        TracmioIconSpec("subcategories", "Subcategories", 1, "Core & Flow", "#22D3EE", "Quick Subcategory chip creator & Ledger filter"),

        TracmioIconSpec("budgets", "Budgets", 2, "Planning & Ledger", "#6366F1", "Quick Actions Tile 4 & Planning Tab 1"),
        TracmioIconSpec("goals", "Savings Goals", 2, "Planning & Ledger", "#22FF88", "Quick Actions Tile 5 & Round-Up sweep target"),
        TracmioIconSpec("loans", "Loans & EMI", 2, "Planning & Ledger", "#FF5B73", "Loans tracker & EMI payment button"),
        TracmioIconSpec("credit_cards", "Credit Cards", 2, "Planning & Ledger", "#38BDF8", "Card accounts & >30% Utilization alert"),
        TracmioIconSpec("subscriptions", "Subscriptions", 2, "Planning & Ledger", "#818CF8", "Recurring OTT/SIM/WiFi bills screen"),
        TracmioIconSpec("trackers", "Trackers", 2, "Planning & Ledger", "#18FF8E", "Custom Event & Habit Trackers folders"),
        TracmioIconSpec("reports", "Reports", 2, "Planning & Ledger", "#C084FC", "Quick Actions Tile 6 & 6M Cashflow Pulse"),
        TracmioIconSpec("charts", "Charts", 2, "Planning & Ledger", "#38BDF8", "Monthly Spending Donut & 4-Style Chart Switcher"),
        TracmioIconSpec("reminders", "Reminders", 2, "Planning & Ledger", "#FBBF24", "TopBar Bell trigger & Offline daily nudges"),
        TracmioIconSpec("streak", "No-Spend Streak", 2, "Planning & Ledger", "#FB923C", "Calendar Heatmap & Milestone badges"),
        TracmioIconSpec("people", "People (Borrow/Lend)", 2, "Planning & Ledger", "#A855F7", "People & Smart Split hub"),
        TracmioIconSpec("debt_planner", "Debt Planner", 2, "Planning & Ledger", "#FBBF24", "Snowball vs Avalanche payoff simulator"),

        TracmioIconSpec("cashflow", "Cashflow", 3, "Analytics & Studios", "#18FF8E", "Dashboard Cash Flow bars & Runway cushion"),
        TracmioIconSpec("insights", "Insights", 3, "Analytics & Studios", "#00F5D4", "10-Point X-Ray & Cashback rewards"),
        TracmioIconSpec("tools_hub", "Tools Hub", 3, "Analytics & Studios", "#00F5D4", "More tab featured launcher (24 tools)"),
        TracmioIconSpec("customize_dash", "Customize Dashboard", 3, "Analytics & Studios", "#22D3EE", "Dashboard greeting right pill & Settings"),
        TracmioIconSpec("theme_studio", "Theme Studio", 3, "Analytics & Studios", "#FBBF24", "15 Color Themes + Custom Neon Studio"),
        TracmioIconSpec("icon_studio", "Icon Studio", 3, "Analytics & Studios", "#00F5D4", "48-Icon Neon Glass System inspector"),
        TracmioIconSpec("animation_studio", "Animation Studio", 3, "Analytics & Studios", "#6366F1", "10 Motion Curves & Tilt Parallax"),
        TracmioIconSpec("backup", "Backup & Restore", 3, "Analytics & Studios", "#00F5D4", "Full JSON & AES-256-GCM vault backup"),
        TracmioIconSpec("security", "Security / App Lock", 3, "Analytics & Studios", "#22FF88", "Safe-to-Spend shield & PIN Lock guard"),
        TracmioIconSpec("biometric", "Biometric", 3, "Analytics & Studios", "#A855F7", "Lock screen fingerprint / face prompt"),
        TracmioIconSpec("export_pdf", "Export (PDF/Excel)", 3, "Analytics & Studios", "#FF5B73", "Filtered Statements & Receipt Print PDF"),
        TracmioIconSpec("import_data", "Import", 3, "Analytics & Studios", "#38BDF8", "JSON / Encrypted Backup Restore Preview"),

        TracmioIconSpec("settings", "Settings", 4, "System & Utilities", "#22D3EE", "More tab dedicated Settings control card"),
        TracmioIconSpec("guide", "Help / Guide", 4, "System & Utilities", "#38BDF8", "App Guide & Manual with Open quick-jumps"),
        TracmioIconSpec("about", "About", 4, "System & Utilities", "#C084FC", "Net Worth info trigger & Version details"),
        TracmioIconSpec("search", "Search", 4, "System & Utilities", "#00F5D4", "Global Offline Search & Ledger search bar"),
        TracmioIconSpec("calendar", "Calendar", 4, "System & Utilities", "#22FF88", "Monthly heatmap & Quick Date presets"),
        TracmioIconSpec("tags", "Tags", 4, "System & Utilities", "#38BDF8", "#Hashtag expense totals & drilldown modal"),
        TracmioIconSpec("receipt", "Receipt", 4, "System & Utilities", "#38BDF8", "Digital Expense Receipt viewer"),
        TracmioIconSpec("bank_upi", "Bank & UPI", 4, "System & Utilities", "#00F5D4", "UPI app chips (GPay, PhonePe, Paytm, CRED)"),
        TracmioIconSpec("currency", "Currency", 4, "System & Utilities", "#00F5D4", "Welcome currency selector & Round-Up Jar"),
        TracmioIconSpec("sync", "Sync", 4, "System & Utilities", "#22FF88", "1-Tap Repeat Receipt & Pending Refunds"),
        TracmioIconSpec("data", "Data", 4, "System & Utilities", "#38BDF8", "Privacy & DB Integrity Scanner"),
        TracmioIconSpec("more", "More", 4, "System & Utilities", "#C084FC", "Bottom Nav Slot 5 (4-dot grid)")
    )

    @DrawableRes
    fun resolveDrawableRes(iconId: String): Int = when (iconId) {
        "home" -> R.drawable.ic_tracmio_home
        "accounts" -> R.drawable.ic_tracmio_accounts
        "wallets" -> R.drawable.ic_tracmio_wallets
        "transactions" -> R.drawable.ic_tracmio_transactions
        "add" -> R.drawable.ic_tracmio_add
        "income" -> R.drawable.ic_tracmio_income
        "expense" -> R.drawable.ic_tracmio_expense
        "transfer" -> R.drawable.ic_tracmio_transfer
        "borrow" -> R.drawable.ic_tracmio_borrow
        "lend" -> R.drawable.ic_tracmio_lend
        "categories" -> R.drawable.ic_tracmio_categories
        "subcategories" -> R.drawable.ic_tracmio_subcategories
        "budgets" -> R.drawable.ic_tracmio_budgets
        "goals" -> R.drawable.ic_tracmio_goals
        "loans" -> R.drawable.ic_tracmio_loans
        "credit_cards" -> R.drawable.ic_tracmio_credit_cards
        "subscriptions" -> R.drawable.ic_tracmio_subscriptions
        "trackers" -> R.drawable.ic_tracmio_trackers
        "reports" -> R.drawable.ic_tracmio_reports
        "charts" -> R.drawable.ic_tracmio_charts
        "reminders" -> R.drawable.ic_tracmio_reminders
        "streak" -> R.drawable.ic_tracmio_streak
        "people" -> R.drawable.ic_tracmio_people
        "debt_planner" -> R.drawable.ic_tracmio_debt_planner
        "cashflow" -> R.drawable.ic_tracmio_cashflow
        "insights" -> R.drawable.ic_tracmio_insights
        "tools_hub" -> R.drawable.ic_tracmio_tools_hub
        "customize_dash" -> R.drawable.ic_tracmio_customize_dash
        "theme_studio" -> R.drawable.ic_tracmio_theme_studio
        "icon_studio" -> R.drawable.ic_tracmio_icon_studio
        "animation_studio" -> R.drawable.ic_tracmio_animation_studio
        "backup" -> R.drawable.ic_tracmio_backup
        "security" -> R.drawable.ic_tracmio_security
        "biometric" -> R.drawable.ic_tracmio_biometric
        "export_pdf" -> R.drawable.ic_tracmio_export_pdf
        "import_data" -> R.drawable.ic_tracmio_import_data
        "settings" -> R.drawable.ic_tracmio_settings
        "guide" -> R.drawable.ic_tracmio_guide
        "about" -> R.drawable.ic_tracmio_about
        "search" -> R.drawable.ic_tracmio_search
        "calendar" -> R.drawable.ic_tracmio_calendar
        "tags" -> R.drawable.ic_tracmio_tags
        "receipt" -> R.drawable.ic_tracmio_receipt
        "bank_upi" -> R.drawable.ic_tracmio_bank_upi
        "currency" -> R.drawable.ic_tracmio_currency
        "sync" -> R.drawable.ic_tracmio_sync
        "data" -> R.drawable.ic_tracmio_data
        "more" -> R.drawable.ic_tracmio_more
        "nav_add_fab" -> R.drawable.ic_tracmio_nav_add_fab
        "nav_dock_home_selected" -> R.drawable.ic_tracmio_nav_dock_home_selected
        "nav_home_selected" -> R.drawable.ic_tracmio_nav_home_selected
        "nav_home_unselected" -> R.drawable.ic_tracmio_nav_home_unselected
        else -> R.drawable.ic_tracmio_icon_studio
    }
}

@Composable
fun TracmioIconBadge(
    iconId: String,
    settings: LiquidGlassSettings,
    accent: Color,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 40.dp,
    selected: Boolean = false,
    contentDescription: String? = null
) {
    val scale = (settings.iconScalePct.coerceIn(80, 120) / 100f)
    val glowRatio = (settings.iconGlowPct.coerceIn(0, 150) / 100f)
    val isGlassActive = settings.liquidGlass.enabled && settings.liquidGlass.icons
    val frame = settings.iconFrameStyle

    val shape: Shape = RoundedCornerShape((sizeDp.value * 0.30f).dp)
    val bgBrush = when (frame) {
        "neon" -> Brush.linearGradient(
            listOf(
                accent.copy(alpha = if (selected) 0.42f else 0.24f),
                accent.copy(alpha = if (selected) 0.22f else 0.10f)
            )
        )
        "minimal" -> Brush.linearGradient(
            listOf(
                Color.Transparent,
                accent.copy(alpha = if (selected) 0.14f else 0.04f)
            )
        )
        else -> Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (isGlassActive) 0.28f else 0.16f),
                accent.copy(alpha = if (selected) 0.34f else if (isGlassActive) 0.22f else 0.14f)
            )
        )
    }

    val borderAlpha = when (frame) {
        "minimal" -> if (selected) 0.55f else 0.16f
        "neon" -> (0.55f * glowRatio).coerceIn(0.25f, 0.95f)
        else -> if (isGlassActive) 0.62f else (0.38f + 0.18f * glowRatio).coerceIn(0.2f, 0.9f)
    }

    val elevation = if (frame == "minimal") 0.dp else (4f * glowRatio).coerceIn(0f, 10f).dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp)
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = accent.copy(alpha = (0.35f * glowRatio).coerceIn(0f, 0.7f)),
                spotColor = accent.copy(alpha = (0.45f * glowRatio).coerceIn(0f, 0.8f))
            )
            .clip(shape)
            .background(bgBrush)
            .border(
                width = if (frame == "neon") 1.5.dp else 1.1.dp,
                color = if (selected) accent.copy(alpha = 0.9f) else accent.copy(alpha = borderAlpha),
                shape = shape
            )
    ) {
        Image(
            painter = painterResource(id = TracmioIconCatalog.resolveDrawableRes(iconId)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding((sizeDp.value * 0.12f).dp)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale
                )
        )
    }
}

@Composable
fun PersonalPhotoAvatar(
    photo: PersonalPhotoConfig,
    sizeDp: Dp,
    accent: Color,
    modifier: Modifier = Modifier,
    contentDescription: String = "Personal photo avatar"
) {
    val path = photo.localPath ?: return
    val bitmap = remember(path) {
        runCatching {
            val file = File(path)
            if (!file.exists() || !file.isFile) return@runCatching null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > 512) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, decodeOpts)?.asImageBitmap()
        }.getOrNull()
    } ?: return

    val shape: Shape = when (photo.shape) {
        "squircle" -> RoundedCornerShape((sizeDp.value * 0.28f).dp)
        "rounded" -> RoundedCornerShape((sizeDp.value * 0.18f).dp)
        else -> CircleShape
    }
    val zoom = (photo.zoomPct.coerceIn(100, 220) / 100f)
    val panXNorm = ((photo.posX.coerceIn(0, 100) - 50) / 50f)
    val panYNorm = ((photo.posY.coerceIn(0, 100) - 50) / 50f)
    val overlayAlpha = when (photo.overlayStrength) {
        "soft" -> 0.08f
        "deep" -> 0.30f
        else -> 0.18f
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp)
            .clip(shape)
            .border(1.5.dp, accent.copy(alpha = 0.78f), shape)
            .testTag("personal_photo_avatar")
    ) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panXNorm * size.width * 0.22f
                    translationY = panYNorm * size.height * 0.22f
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = overlayAlpha * 0.55f),
                            accent.copy(alpha = overlayAlpha)
                        )
                    )
                )
        )
    }
}
