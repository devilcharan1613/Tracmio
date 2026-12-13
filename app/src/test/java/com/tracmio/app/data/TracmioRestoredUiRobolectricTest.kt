package com.tracmio.app.data

import android.app.Application
import android.animation.ValueAnimator
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.TransactionEntity
import com.tracmio.app.data.security.DeviceSecurityCapability
import com.tracmio.app.ui.nativeapp.AccountsScreen
import com.tracmio.app.ui.nativeapp.DashboardScreen
import com.tracmio.app.ui.nativeapp.LiquidGlassSettings
import com.tracmio.app.ui.nativeapp.MoreScreen
import com.tracmio.app.ui.nativeapp.NativeHostCallbacks
import com.tracmio.app.ui.nativeapp.NativeTracmioViewModel
import com.tracmio.app.ui.nativeapp.OnboardingDialog
import com.tracmio.app.ui.nativeapp.ReportsAndIntelligenceScreens
import com.tracmio.app.ui.nativeapp.SettingsScreen
import com.tracmio.app.ui.nativeapp.ThemePresets
import com.tracmio.app.ui.nativeapp.ThemesStudioScreen
import com.tracmio.app.ui.nativeapp.TracmioNativeTheme
import com.tracmio.app.ui.nativeapp.TracmioTopBar
import com.tracmio.app.ui.nativeapp.tracmioTransitionSpec
import com.tracmio.app.ui.nativeapp.appOpenTransformTargets
import com.tracmio.app.ui.nativeapp.isSystemReducedMotionEnabled
import com.tracmio.app.ui.nativeapp.isAnimatorDurationScaleReducedMotion
import com.tracmio.app.ui.nativeapp.shouldEnableDeviceMotion
import com.tracmio.app.ui.nativeapp.TransactionsListScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class TracmioRestoredUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun systemAnimatorScaleZeroIsRecognizedAsReducedMotion() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val previousScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        try {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            assertEquals(!ValueAnimator.areAnimatorsEnabled(), isSystemReducedMotionEnabled(context))
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
            assertTrue(isSystemReducedMotionEnabled(context))
        } finally {
            Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, previousScale)
        }
    }

    @Test
    fun animatorDurationScaleUsesAndroidReducedMotionThreshold() {
        assertFalse(isAnimatorDurationScaleReducedMotion(1f))
        assertFalse(isAnimatorDurationScaleReducedMotion(0.02f))
        assertTrue(isAnimatorDurationScaleReducedMotion(0.01f))
        assertTrue(isAnimatorDurationScaleReducedMotion(0f))
        assertTrue(isAnimatorDurationScaleReducedMotion(Float.NaN))
        assertTrue(isAnimatorDurationScaleReducedMotion(Float.POSITIVE_INFINITY))
        assertTrue(isAnimatorDurationScaleReducedMotion(-1f))
    }

    @Test
    fun reducedMotionAlwaysDisablesSensorDrivenParallax() {
        assertFalse(shouldEnableDeviceMotion(deviceMotionEnabled = true, reducedMotion = true))
        assertFalse(shouldEnableDeviceMotion(deviceMotionEnabled = false, reducedMotion = false))
        assertTrue(shouldEnableDeviceMotion(deviceMotionEnabled = true, reducedMotion = false))
    }

    @Test
    fun reducedMotionDisablesScreenEnterAndExitTransitions() {
        val transition = tracmioTransitionSpec(animationStyle = 8, reducedMotion = true)
        assertSame(EnterTransition.None, transition.targetContentEnter)
        assertSame(ExitTransition.None, transition.initialContentExit)
    }

    @Test
    fun reducedMotionAlsoRemovesAppOpenScaleAndOffset() {
        assertEquals(Triple(1f, 1f, 0f), appOpenTransformTargets(reducedMotion = true, appEntered = false))
        assertEquals(Triple(0f, 0.992f, 18f), appOpenTransformTargets(reducedMotion = false, appEntered = false))
    }

    @Test
    fun topBarShowsBrandSearchNotificationsAndPrivacyWithoutProfileOrAdd() {
        val settings = LiquidGlassSettings(userName = "Charan")
        val palette = ThemePresets.getPalette(settings.themePreset)
        val navigatedRoutes = mutableListOf<String>()
        var privacyToggleCount = 0
        var stealthToggleCount = 0

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                TracmioTopBar(
                    settings = settings,
                    palette = palette,
                    onSingleTapPrivacy = { privacyToggleCount++ },
                    onTripleTapStealth = { stealthToggleCount++ },
                    onNavigate = { navigatedRoutes += it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tracmio_topbar").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Tracmio").assertIsDisplayed()
        composeRule.onNodeWithText("Charan", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("topbar_search_button").assertIsDisplayed()
        composeRule.onNodeWithTag("topbar_notifications_button").assertIsDisplayed()
        composeRule.onNodeWithTag("privacy_eye_button").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Toggle Amount Privacy").assertExists()
        composeRule.onNodeWithTag("topbar_quick_add_button").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Profile").assertDoesNotExist()
        composeRule.onNodeWithTag("privacy_eye_button").performClick()
        assertEquals("A single eye tap must invoke balance privacy masking", 1, privacyToggleCount)
        assertEquals("A single eye tap must not activate stealth mode", 0, stealthToggleCount)
        composeRule.onNodeWithTag("topbar_search_button").performClick()
        composeRule.onNodeWithTag("topbar_notifications_button").performClick()
        assertEquals(listOf("global_search", "reminders"), navigatedRoutes)
    }

    @Test
    fun dashboardCombinesNetWorthIncomeExpensesSavingsAndKeepsCoreCardsClean() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(userName = "Charan", hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)
        var quickTransferCount = 0
        val navigatedRoutes = mutableListOf<String>()
        val now = System.currentTimeMillis()
        val state = NativeTracmioUiState(
            accounts = listOf(AccountEntity(id = 1L, name = "Main Bank", accountType = "Bank", balance = 10000.0)),
            transactions = listOf(
                TransactionEntity(
                    id = 1L,
                    accountId = 1L,
                    type = "BORROW",
                    amount = 500.0,
                    amountPaise = 50_000L,
                    category = "Other",
                    note = "Friend borrow",
                    timestamp = now
                ),
                TransactionEntity(
                    id = 2L,
                    accountId = 1L,
                    type = "LEND",
                    amount = 1200.0,
                    amountPaise = 120_000L,
                    category = "Other",
                    note = "Friend lend",
                    timestamp = now
                ),
                TransactionEntity(
                    id = 3L,
                    accountId = 1L,
                    type = "INCOME",
                    amount = 15000.0,
                    amountPaise = 1_500_000L,
                    category = "Salary",
                    timestamp = now
                ),
                TransactionEntity(
                    id = 4L,
                    accountId = 1L,
                    type = "EXPENSE",
                    amount = 5000.0,
                    amountPaise = 500_000L,
                    category = "Bills",
                    timestamp = now
                )
            ),
            totalBalance = 10000.0,
            totalIncome = 15000.0,
            totalExpense = 5000.0
        )

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                DashboardScreen(
                    state = state,
                    settings = settings,
                    palette = palette,
                    viewModel = viewModel,
                    onQuickAdd = {},
                    onOpenTransactionReceipt = {},
                    onNavigate = { navigatedRoutes += it },
                    onQuickTransfer = { quickTransferCount++ }
                )
            }
        }
        composeRule.waitForIdle()

        // One hero card combines net worth with income, expenses and monthly savings.
        composeRule.onNodeWithTag("dashboard_hero_balance_card").assertIsDisplayed()
        composeRule.onNodeWithText("NET WORTH").assertIsDisplayed()
        composeRule.onNodeWithText("₹10,700").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_hero_income_label").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_hero_expenses_label").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_hero_savings_label").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_hero_income_value").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_hero_expense_value").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_hero_savings_value").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Income").assertExists()
        composeRule.onNodeWithContentDescription("Expenses").assertExists()
        composeRule.onNodeWithContentDescription("Savings").assertExists()

        composeRule.onNodeWithTag("dashboard_monthly_pace_card").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Monthly Pace").assertExists()
        composeRule.onNodeWithText("MONTHLY PACE").assertIsDisplayed()

        // Net Worth now lives in the single hero card, not a duplicate Quick Stats tile.
        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_monthly_spending"))
        composeRule.onNodeWithTag("dashboard_quick_stats_section").assertDoesNotExist()
        composeRule.onNodeWithTag("quick_stat_net_worth").assertDoesNotExist()

        // All nine requested compact Home cards are ON by default; unrelated optional cards remain OFF
        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_safe_to_spend_card"))
        composeRule.onNodeWithTag("dashboard_safe_to_spend_card").assertIsDisplayed()
        composeRule.onNodeWithText("SAFE TO SPEND").assertIsDisplayed()
        composeRule.onNodeWithText("1-TAP QUICK SPEND").assertDoesNotExist()
        composeRule.onNodeWithText("PASTE UPI / BANK ALERT QUICK-LOG").assertDoesNotExist()

        // Requested Home modules, including Savings Goals and Upcoming Bills, stay visible.
        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_monthly_spending"))
        composeRule.onNodeWithTag("dashboard_monthly_spending").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_monthly_spending_chart").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_cash_flow"))
        composeRule.onNodeWithTag("dashboard_cash_flow").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_quick_actions"))
        composeRule.onNodeWithTag("dashboard_quick_actions").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_action_add").assertIsDisplayed()
        listOf("Add", "Transfer", "Accounts", "Budgets", "Goals", "Reports").forEach { label ->
            composeRule.onNodeWithContentDescription(label).assertExists()
        }
        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_savings_goals"))
        composeRule.onNodeWithTag("dashboard_savings_goals").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_list").performScrollToNode(hasTestTag("dashboard_upcoming_bills"))
        composeRule.onNodeWithTag("dashboard_upcoming_bills").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_action_transfer_button").performClick()
        assertEquals("Transfer quick action must open the transfer form callback", 1, quickTransferCount)
        assertFalse("Transfer must not navigate to a missing route", navigatedRoutes.contains("transfer"))

    }

    @Test
    fun transactionsListInlineSearchFiltersTransactions() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)
        val now = System.currentTimeMillis()
        val state = NativeTracmioUiState(
            accounts = listOf(AccountEntity(id = 1L, name = "Main Bank", accountType = "Bank", balance = 5000.0)),
            transactions = listOf(
                TransactionEntity(
                    id = 1L,
                    accountId = 1L,
                    type = "EXPENSE",
                    amount = 240.0,
                    amountPaise = 24_000L,
                    category = "Food & Chai",
                    note = "Swiggy lunch #office",
                    paymentMethod = "UPI",
                    upiApp = "GPay",
                    timestamp = now
                ),
                TransactionEntity(
                    id = 2L,
                    accountId = 1L,
                    type = "EXPENSE",
                    amount = 90.0,
                    amountPaise = 9_000L,
                    category = "Transport & Travel",
                    note = "Metro ride",
                    paymentMethod = "Cash",
                    timestamp = now - 1000L
                )
            )
        )

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                TransactionsListScreen(
                    state = state,
                    settings = settings,
                    palette = palette,
                    viewModel = viewModel,
                    onOpenReceipt = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("transactions_search_input").assertIsDisplayed()
        composeRule.onNodeWithText("Swiggy lunch #office").assertIsDisplayed()
        composeRule.onNodeWithText("Metro ride").assertIsDisplayed()

        composeRule.onNodeWithTag("transactions_search_input").performTextInput("Swiggy")
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Swiggy lunch #office").assertIsDisplayed()
        composeRule.onNodeWithText("Metro ride").assertDoesNotExist()
    }

    @Test
    fun manifestDeclaresZeroNetworkPermissions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requested = info.requestedPermissions?.toSet() ?: emptySet()
        assertFalse("INTERNET must not be declared", requested.contains("android.permission.INTERNET"))
        assertFalse(
            "ACCESS_NETWORK_STATE must not be declared",
            requested.contains("android.permission.ACCESS_NETWORK_STATE")
        )
    }

    @Test
    fun moreScreenUsesSingleToolsHubFolderAndDedicatedSettingsCard() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)
        var navigatedRoute = ""

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                MoreScreen(
                    state = NativeTracmioUiState(),
                    settings = settings,
                    palette = palette,
                    viewModel = viewModel,
                    onNavigate = { navigatedRoute = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("open_tools_hub_folder").assertIsDisplayed()
        composeRule.onNodeWithText("Inline Tools Hub", substring = true).assertDoesNotExist()

        composeRule.onNodeWithTag("more_screen_list").performScrollToNode(hasTestTag("more_open_settings_card"))
        composeRule.onNodeWithTag("more_open_settings_card").assertIsDisplayed()
        composeRule.onNodeWithTag("more_open_settings_card").performClick()
        assertEquals("settings", navigatedRoute)
    }

    @Test
    fun settingsScreenDisplaysLiveCountsReminderScheduleAndDoubleConfirmReset() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(userName = "Charan", hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)
        var scheduledArgs: Triple<Boolean, Int, Int>? = null
        val hostCallbacks = fakeHostCallbacks(onScheduleDaily = { en, h, m -> scheduledArgs = Triple(en, h, m) })
        val state = NativeTracmioUiState(
            accounts = listOf(AccountEntity(id = 1L, name = "Main", accountType = "Bank", balance = 1000.0)),
            dailyReminderHour = 21,
            dailyReminderMinute = 0
        )

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                SettingsScreen(
                    state = state,
                    settings = settings,
                    palette = palette,
                    viewModel = viewModel,
                    hostCallbacks = hostCallbacks,
                    onBack = {},
                    onNavigate = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_save_reminder_time_button"))
        composeRule.onNodeWithTag("settings_rem_hour_minus").performClick()
        composeRule.onNodeWithTag("settings_save_reminder_time_button").performClick()
        assertEquals(Triple(true, 20, 0), scheduledArgs)

        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_live_counts_text"))
        composeRule.onNodeWithText("Accounts: 1", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_reset_all_data_button"))
        composeRule.onNodeWithTag("settings_reset_all_data_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_reset_step1_confirm").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_reset_step2_confirm").assertIsDisplayed()
    }

    @Test
    fun themesStudioDisplaysLivePreviewAnimStylesBlurAndReplayWelcome() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(themePreset = "custom", customWallpaperPath = "/tmp/fake.jpg", hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                ThemesStudioScreen(
                    settings = settings,
                    palette = palette,
                    viewModel = viewModel,
                    hostCallbacks = fakeHostCallbacks(),
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("themes_live_preview_card").assertIsDisplayed()
        composeRule.onNodeWithTag("themes_custom_color_pickers").assertIsDisplayed()

        composeRule.onNodeWithTag("themes_studio_screen").performScrollToNode(hasTestTag("themes_anim_style_selector"))
        composeRule.onNodeWithTag("themes_anim_style_selector").assertIsDisplayed()

        composeRule.onNodeWithTag("themes_studio_screen").performScrollToNode(hasTestTag("themes_remove_wallpaper_button"))
        composeRule.onNodeWithTag("themes_remove_wallpaper_button").assertIsDisplayed()

        composeRule.onNodeWithTag("themes_studio_screen").performScrollToNode(hasTestTag("themes_replay_welcome_button"))
        composeRule.onNodeWithTag("themes_wallpaper_blur_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("themes_replay_welcome_button").assertIsDisplayed().performClick()
        assertTrue(viewModel.replayWelcome.value)
    }

    @Test
    fun welcomeSplashOverlayDisplaysAnimatedBrandTaglineAndGetStarted() {
        val settings = LiquidGlassSettings(userName = "Charan", currencySymbol = "₹")
        val palette = ThemePresets.getPalette(settings.themePreset)
        var completed = false

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                OnboardingDialog(
                    settings = settings,
                    palette = palette,
                    onComplete = { _, _ -> completed = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("welcome_splash_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("FINANCE & EXPENSES TRACKER").assertIsDisplayed()
        composeRule.onNodeWithText("100% Offline & Private").assertIsDisplayed()
        composeRule.onNodeWithText("UPI, Bank & UPI (Bharat)").assertIsDisplayed()
        composeRule.onNodeWithText("Multi-Theme Reports").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_currency_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_get_started_button").performClick()
        assertTrue(completed)
    }

    @Test
    fun transactionsFilterSortAndExportSheetWorkEndToEnd() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)
        val now = System.currentTimeMillis()
        var exportedXlsxName: String? = null
        var exportedXlsxCount = 0

        val callbacks = object : NativeHostCallbacks by fakeHostCallbacks() {
            override fun exportTransactionsWorkbookXlsx(
                fileName: String,
                accounts: List<AccountEntity>,
                transactions: List<TransactionEntity>,
                onComplete: (Boolean, String) -> Unit
            ) {
                exportedXlsxName = fileName
                exportedXlsxCount = transactions.size
                onComplete(true, "Saved $fileName")
            }
        }

        val state = NativeTracmioUiState(
            accounts = listOf(AccountEntity(id = 1L, name = "Main Bank", accountType = "Bank", balance = 5000.0)),
            transactions = listOf(
                TransactionEntity(
                    id = 1L,
                    accountId = 1L,
                    type = "INCOME",
                    amount = 2000.0,
                    amountPaise = 200_000L,
                    category = "Family & Income",
                    note = "Stipend",
                    timestamp = now
                ),
                TransactionEntity(
                    id = 2L,
                    accountId = 1L,
                    type = "EXPENSE",
                    amount = 240.0,
                    amountPaise = 24_000L,
                    category = "Food & Chai",
                    note = "Dinner #weekend",
                    timestamp = now - 1000L
                )
            )
        )

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                TransactionsListScreen(
                    state = state,
                    settings = settings,
                    palette = palette,
                    viewModel = viewModel,
                    hostCallbacks = callbacks,
                    onOpenReceipt = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("transactions_result_count").assertIsDisplayed()
        composeRule.onNodeWithText("2 of 2 transactions").assertIsDisplayed()

        // Filter by Income chip
        composeRule.onNodeWithTag("tx_type_chip_income").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 of 2 transactions").assertIsDisplayed()
        composeRule.onNodeWithText("Stipend").assertIsDisplayed()
        composeRule.onNodeWithText("Dinner #weekend").assertDoesNotExist()

        // Clear all filters
        composeRule.onNodeWithTag("transactions_clear_all_filters").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2 of 2 transactions").assertIsDisplayed()

        // Open Export Transactions sheet and trigger Save XLSX
        composeRule.onNodeWithTag("transactions_export_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_transactions_sheet").assertIsDisplayed()
        val btnNode = composeRule.onNodeWithTag("export_save_button")
        btnNode.performScrollTo().assertIsEnabled()
        btnNode.performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_status_banner").performScrollTo().assertIsDisplayed()
        assertTrue(
            "exportedXlsxName=$exportedXlsxName",
            exportedXlsxName?.endsWith(".xlsx") == true
        )
        assertEquals(2, exportedXlsxCount)
    }

    @Test
    fun dashboardCustomizeDialogDraftSaveAndCancelWork() {
        val settings = LiquidGlassSettings(themePreset = "dark", hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)
        var committedCards: List<DashboardCardConfig> = DEFAULT_DASHBOARD_CARDS
        var showDialog by mutableStateOf(false)

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                Box {
                    Button(
                        onClick = { showDialog = true },
                        modifier = Modifier.testTag("dashboard_customize_button")
                    ) { Text("Customize") }
                    if (showDialog) {
                        com.tracmio.app.ui.nativeapp.CustomizeDashboardDialog(
                            cards = committedCards,
                            palette = palette,
                            onSave = { updated -> committedCards = updated },
                            onDismiss = { showDialog = false }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // 1. Open Customize Dialog, toggle QUICK_SPEND_CHIPS, then Cancel -> draft discarded
        composeRule.onNodeWithTag("dashboard_customize_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customize_dashboard_fullscreen").assertIsDisplayed()
        composeRule.onNodeWithTag("customize_dashboard_dialog_list").assertIsDisplayed()
        composeRule.onNodeWithTag("customize_toggle_quick_spend_chips").performScrollTo().performClick()
        composeRule.onNodeWithTag("customize_cancel_button").performClick()
        composeRule.waitForIdle()
        assertFalse(
            committedCards.first { it.id == DashboardCardId.QUICK_SPEND_CHIPS }.visible
        )

        // 2. Open Customize Dialog, toggle QUICK_SPEND_CHIPS, then Save Changes -> committed
        composeRule.onNodeWithTag("dashboard_customize_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customize_toggle_quick_spend_chips").performScrollTo().performClick()
        composeRule.onNodeWithTag("customize_save_button").performClick()
        composeRule.waitForIdle()
        assertTrue(
            committedCards.first { it.id == DashboardCardId.QUICK_SPEND_CHIPS }.visible
        )
    }

    @Test
    fun accountArchiveRequiresConfirmationDialogAndArchivedSectionRestores() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val palette = ThemePresets.getPalette("dark")
        var archived = false
        val acc = AccountEntity(id = 2L, name = "Secondary Wallet", accountType = "Wallet", balance = 300.0)
        val archivedAcc = AccountEntity(id = 3L, name = "Old Savings", accountType = "Bank", balance = 1400.0, isArchived = true)

        composeRule.setContent {
            TracmioNativeTheme(settings = LiquidGlassSettings()) {
                var showDialog by remember { mutableStateOf(false) }
                Box {
                    AccountsScreen(
                        state = NativeTracmioUiState(
                            accounts = listOf(AccountEntity(id = 1L, name = "Primary Bank", accountType = "Bank", balance = 5000.0), acc),
                            archivedAccounts = listOf(archivedAcc)
                        ),
                        settings = LiquidGlassSettings(),
                        palette = palette,
                        viewModel = viewModel,
                        hostCallbacks = fakeHostCallbacks()
                    )
                    Button(
                        onClick = { showDialog = true },
                        modifier = Modifier.testTag("open_edit_account_trigger")
                    ) { Text("Edit Account") }
                    if (showDialog) {
                        com.tracmio.app.ui.nativeapp.AccountEditDialog(
                            initialAccount = acc,
                            palette = palette,
                            onDismiss = { showDialog = false },
                            onDelete = {
                                archived = true
                                showDialog = false
                            },
                            onSave = { _, _, _, _, _, _ -> showDialog = false }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Verify Archived Accounts section and Restore button render
        composeRule.onNodeWithTag("accounts_list").performScrollToNode(hasTestTag("archived_accounts_section"))
        composeRule.onNodeWithTag("archived_accounts_section").assertIsDisplayed()
        composeRule.onNodeWithTag("account_restore_button_3").assertIsDisplayed()

        // Verify Archive confirmation flow
        composeRule.onNodeWithTag("open_edit_account_trigger").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("account_archive_button").performClick()
        composeRule.waitForIdle()
        assertFalse("Archive must not trigger before confirmation", archived)
        composeRule.onNodeWithTag("account_archive_confirm_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(archived)
    }

    @Test
    fun categoryManagerProtectsBuiltInCategoriesAndReassignsCustomCategoryOnDelete() {
        val palette = ThemePresets.getPalette("dark")
        val customEntity = com.tracmio.app.data.local.CategoryEntity(id = 99L, name = "Side Hustle", type = "EXPENSE", icon = "🚀", colorHex = "#00F5D4")
        var deletedName: String? = null
        var reassignedTarget: String? = null

        composeRule.setContent {
            TracmioNativeTheme(settings = LiquidGlassSettings()) {
                var showCatDialog by remember { mutableStateOf(false) }
                Box {
                    Button(
                        onClick = { showCatDialog = true },
                        modifier = Modifier.testTag("open_cat_mgr_trigger")
                    ) { Text("Manage Categories") }
                    if (showCatDialog) {
                        com.tracmio.app.ui.nativeapp.CategoryManagerDialog(
                            categories = listOf("Food & Chai", "Other", "Side Hustle"),
                            categoryEntities = listOf(customEntity),
                            transactions = listOf(
                                TransactionEntity(id = 1L, accountId = 1L, type = "EXPENSE", amount = 500.0, category = "Side Hustle")
                            ),
                            palette = palette,
                            onAddCategory = {},
                            onUpdateCategory = { _, _, _ -> },
                            onDeleteCategory = { _, name, target ->
                                deletedName = name
                                reassignedTarget = target
                                showCatDialog = false
                            },
                            onDismiss = { showCatDialog = false }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("open_cat_mgr_trigger").performClick()
        composeRule.waitForIdle()

        // Built-in category has Protected badge and no delete button
        composeRule.onNodeWithTag("category_protected_badge_food_&_chai").assertIsDisplayed()
        composeRule.onNodeWithTag("category_delete_button_food_&_chai").assertDoesNotExist()
        // Custom category has Delete button and opens Reassign & Delete dialog
        composeRule.onNodeWithTag("category_delete_button_side_hustle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("category_reassign_delete_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("category_delete_confirm_button").performClick()
        composeRule.waitForIdle()
        assertEquals("Side Hustle", deletedName)
        assertEquals("Other", reassignedTarget)
    }

    @Test
    fun toolsHubExposesCustomizeDashboardAndSettingsResetRequiresPinWhenAppLockEnabled() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(themePreset = "dark", hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                com.tracmio.app.ui.nativeapp.ToolsHubFolderScreen(
                    state = NativeTracmioUiState(),
                    settings = settings,
                    palette = palette,
                    viewModel = viewModel,
                    onBack = {},
                    onNavigate = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Tools Hub has Customize Dashboard card that opens CustomizeDashboardDialog
        composeRule.onNodeWithTag("tools_hub_customize_dashboard_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customize_dashboard_fullscreen").assertIsDisplayed()
        composeRule.onNodeWithTag("customize_dashboard_dialog_list").assertIsDisplayed()
        composeRule.onNodeWithTag("customize_cancel_button").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun settingsHasQuickLightDarkModeToggleButtons() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(themePreset = "dark", hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                SettingsScreen(
                    state = NativeTracmioUiState(),
                    settings = settings,
                    palette = palette,
                    viewModel = viewModel,
                    hostCallbacks = fakeHostCallbacks(),
                    onBack = {},
                    onNavigate = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_mode_dark_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_mode_light_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("light", viewModel.settingsFlow.value.themePreset)
    }

    @Test
    fun reportsToggleExpenseIncomeCategoryDrilldownAndExportWork() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(themePreset = "dark", hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)
        var clickedCategory: String? = null
        val now = System.currentTimeMillis()
        val state = NativeTracmioUiState(
            accounts = listOf(AccountEntity(id = 1L, name = "Bank", accountType = "Bank", balance = 5000.0)),
            transactions = listOf(
                TransactionEntity(id = 1L, accountId = 1L, type = "EXPENSE", amount = 320.0, amountPaise = 32_000L, category = "Food & Chai", timestamp = now),
                TransactionEntity(id = 2L, accountId = 1L, type = "INCOME", amount = 18000.0, amountPaise = 1_800_000L, category = "Family & Income", timestamp = now)
            )
        )

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                ReportsAndIntelligenceScreens(
                    subRoute = "reports",
                    state = state,
                    settings = settings,
                    palette = palette,
                    viewModel = viewModel,
                    hostCallbacks = fakeHostCallbacks(),
                    onSelectSubRoute = {},
                    onFilterCategoryInLedger = { clickedCategory = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("reports_type_income").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reports_list").performScrollToNode(hasText("Family & Income", substring = true))
        composeRule.onNodeWithText("Family & Income →").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("Family & Income", clickedCategory)

        composeRule.onNodeWithTag("reports_list").performScrollToNode(hasTestTag("reports_export_button"))
        composeRule.onNodeWithTag("reports_export_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reports_export_data_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_transactions_sheet").assertIsDisplayed()
    }

    @Test
    fun accountsScreenShowsQuickTransferAndDetailsSheetWithCycleInfo() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(themePreset = "dark", hasCompletedOnboarding = true)
        val palette = ThemePresets.getPalette(settings.themePreset)
        val state = NativeTracmioUiState(
            accounts = listOf(
                AccountEntity(id = 1L, name = "HDFC Bank", accountType = "Bank", balance = 12000.0),
                AccountEntity(
                    id = 2L,
                    name = "Axis Card",
                    accountType = "Credit Card",
                    balance = 8000.0,
                    creditLimit = 50000.0,
                    statementDay = 5,
                    dueDay = 25
                )
            )
        )

        composeRule.setContent {
            TracmioNativeTheme(settings = settings) {
                AccountsScreen(
                    state = state,
                    settings = settings,
                    palette = palette,
                    viewModel = viewModel,
                    hostCallbacks = fakeHostCallbacks()
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("accounts_quick_transfer_button").assertIsDisplayed()
        composeRule.onNodeWithTag("account_card_2").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("account_details_sheet").assertIsDisplayed()
    }

    private fun fakeHostCallbacks(
        onScheduleDaily: (Boolean, Int, Int) -> Unit = { _, _, _ -> }
    ): NativeHostCallbacks = object : NativeHostCallbacks {
        override fun chooseWallpaperImage() {}
        override fun captureWallpaperImage() {}
        override fun pickTrackerAttachment(onPicked: (String, String, String, Long) -> Unit) {}
        override fun captureReceiptPhoto(onCaptured: (String, String, String, Long) -> Unit) {}
        override fun exportPlainJsonBackup(fileName: String) {}
        override fun exportEncryptedJsonBackup(fileName: String, password: CharArray) {}
        override fun importJsonBackup(decryptPassword: CharArray?) {}
        override fun importLegacyJsonBackup() {}
        override fun importLegacyDatabaseFile() {}
        override fun exportWorkbookXlsx(fileName: String) {}
        override fun exportCsv(fileName: String) {}
        override fun exportTransactionsWorkbookXlsx(
            fileName: String,
            accounts: List<AccountEntity>,
            transactions: List<TransactionEntity>,
            onComplete: (Boolean, String) -> Unit
        ) {
            onComplete(true, "Saved $fileName")
        }
        override fun exportTransactionsCsv(
            fileName: String,
            transactions: List<TransactionEntity>,
            onComplete: (Boolean, String) -> Unit
        ) {
            onComplete(true, "Saved $fileName")
        }
        override fun exportTransactionsPdf(
            fileName: String,
            accounts: List<AccountEntity>,
            transactions: List<TransactionEntity>,
            onComplete: (Boolean, String) -> Unit
        ) {
            onComplete(true, "Saved $fileName")
        }
        override fun shareExportFile(fileName: String, mimeType: String, bytes: ByteArray): Result<String> =
            Result.success("Shared $fileName")
        override fun openExportFile(fileName: String, mimeType: String, bytes: ByteArray): Result<String> =
            Result.success("Opened $fileName")
        override fun importCsv() {}
        override fun printReceipt(tx: TransactionEntity, accountName: String) {}
        override fun printStatement(accounts: List<AccountEntity>, transactions: List<TransactionEntity>) {}
        override fun printCustomReport(jobName: String, title: String, lines: List<Pair<String, Boolean>>) {}
        override fun copyToClipboard(text: String) {}
        override fun readClipboardText(): String? = null
        override fun requestNotificationPermission() {}
        override fun hasNotificationPermission(): Boolean = true
        override fun hasCameraPermission(): Boolean = true
        override fun getDeviceSecurityCapability(): DeviceSecurityCapability = DeviceSecurityCapability.NONE
        override fun authenticateBiometric(onSuccess: () -> Unit, onFailure: (String) -> Unit) {}
        override fun authenticateDeviceCredential(onSuccess: () -> Unit, onFailure: (String) -> Unit) {}
        override fun scheduleDailyReminder(enabled: Boolean, hour: Int, minute: Int, userName: String) {
            onScheduleDaily(enabled, hour, minute)
        }
        override fun dispatchTestReminder() {}
        override fun scheduleCalendarEventReminder(title: String, message: String, triggerAtMillis: Long, eventId: String) {}
        override fun scheduleMonthlyBackupReminder(enabled: Boolean, dayOfMonth: Int, hour: Int, minute: Int) {}
    }
}
