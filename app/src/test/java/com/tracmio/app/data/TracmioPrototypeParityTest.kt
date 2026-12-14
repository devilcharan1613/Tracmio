package com.tracmio.app.data

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.tracmio.app.data.QuickSpendChip
import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.TransactionEntity
import com.tracmio.app.data.local.TracmioDatabase
import com.tracmio.app.data.repository.FinanceRepository
import com.tracmio.app.data.security.DeviceSecurityCapability
import com.tracmio.app.data.security.TracmioSecurityEngine
import com.tracmio.app.data.services.NativeBackupService
import com.tracmio.app.ui.nativeapp.ALL_TOOLS_CATALOG
import com.tracmio.app.ui.nativeapp.AddEditTransactionSheet
import com.tracmio.app.ui.nativeapp.CustomThemeDesign
import com.tracmio.app.ui.nativeapp.DashboardScreen
import com.tracmio.app.ui.nativeapp.IconStudioScreen
import com.tracmio.app.ui.nativeapp.LiquidGlassSelectiveConfig
import com.tracmio.app.ui.nativeapp.LiquidGlassSettings
import com.tracmio.app.ui.nativeapp.MoneyDisplayStyle
import com.tracmio.app.ui.nativeapp.MoneyTypographyPresets
import com.tracmio.app.ui.nativeapp.NativeHostCallbacks
import com.tracmio.app.ui.nativeapp.NativeTracmioViewModel
import com.tracmio.app.ui.nativeapp.OnboardingDialog
import com.tracmio.app.ui.nativeapp.PersonalPhotoConfig
import com.tracmio.app.ui.nativeapp.SavedCustomThemeTemplates
import com.tracmio.app.ui.nativeapp.ThemePresets
import com.tracmio.app.ui.nativeapp.ThemesStudioScreen
import com.tracmio.app.ui.nativeapp.TracmioIconCatalog
import com.tracmio.app.ui.nativeapp.TracmioNativeTheme
import com.tracmio.app.ui.nativeapp.TransactionsListScreen
import com.tracmio.app.ui.nativeapp.levelFromUiScale
import com.tracmio.app.ui.nativeapp.uiScaleFromLevel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class TracmioPrototypeParityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun all15Themes48IconsAndScaleMathMatchPrototype() {
        assertEquals(15, ThemePresets.ALL_THEMES.size)
        assertEquals(11, ThemePresets.ORIGINAL_THEMES.size)
        assertEquals(4, ThemePresets.APPLE_THEMES.size)
        assertEquals(setOf("apple_frost", "apple_obsidian", "apple_aurora", "apple_rose"), ThemePresets.APPLE_THEME_IDS)

        val custom = SavedCustomThemeTemplates.STARTERS.first()
        val effective = ThemePresets.resolveEffectivePalette(
            LiquidGlassSettings(
                themePreset = "dark",
                activeCustomThemeId = custom.id,
                customThemes = listOf(custom)
            )
        )
        assertEquals("custom", effective.id)
        assertEquals(custom.name, effective.displayName)

        assertEquals(0.82f, uiScaleFromLevel(3.0f), 0.001f)
        assertEquals(1.0f, uiScaleFromLevel(5.0f), 0.001f)
        assertEquals(1.18f, uiScaleFromLevel(7.0f), 0.001f)
        assertEquals(5.0f, levelFromUiScale(1.0f), 0.05f)

        assertEquals(48, TracmioIconCatalog.ALL_ICONS.size)
        assertEquals(48, TracmioIconCatalog.ALL_ICONS.map { it.id }.distinct().size)
        TracmioIconCatalog.ALL_ICONS.forEach { spec ->
            assertNotEquals("Missing drawable for ${spec.id}", 0, TracmioIconCatalog.resolveDrawableRes(spec.id))
        }
        listOf("nav_add_fab", "nav_dock_home_selected", "nav_home_selected", "nav_home_unselected").forEach { navId ->
            assertNotEquals("Missing nav drawable for $navId", 0, TracmioIconCatalog.resolveDrawableRes(navId))
        }
        assertEquals(5, MoneyTypographyPresets.ALL.size)
        assertEquals(4, SavedCustomThemeTemplates.STARTERS.size)
    }

    @Test
    fun freshInstallHasZeroDefaultNameAndBackupRoundTripsAllStudioPreferencesAndEncryptedAuth() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("tracmio_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val db = Room.inMemoryDatabaseBuilder(context, TracmioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val photoFile = File(context.filesDir, "personal_photo/test_avatar.png").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        try {
            val initial = PreferencesAndThemeStore(context).getInitialSettings()
            assertEquals("", initial.userName)
            assertFalse(initial.hasCompletedOnboarding)

            val repo = FinanceRepository(db)
            assertTrue("Fresh repository must contain 0 auto-seeded accounts", repo.accounts.first().isEmpty())

            // Existing user data survives migration/store read
            repo.insertAccount(AccountEntity(name = "Existing Savings", accountType = "Bank", balance = 42000.0, balancePaise = 4_200_000L))
            assertEquals(1, repo.accounts.first().size)

            val customTheme = CustomThemeDesign(id = "custom_1", name = "Sapphire Test")
            val settings = LiquidGlassSettings(
                userName = "Riya",
                themePreset = "apple_aurora",
                activeCustomThemeId = customTheme.id,
                customThemes = listOf(customTheme),
                moneyStyle = MoneyDisplayStyle(preset = "emerald_glass", fontFamily = "mono", treatment = "glass_glow"),
                personalPhoto = PersonalPhotoConfig(localPath = photoFile.absolutePath, zoomPct = 130, showInWelcome = true),
                iconScalePct = 110,
                iconFrameStyle = "neon",
                iconGlowPct = 125,
                cardSize = "large",
                cardShape = "pill",
                cardRadiusPx = 28,
                cardBorderWidthPx = 2.0f,
                cardBorderOpacity = 55,
                uiScaleLevel = 5.5f,
                uiScale = uiScaleFromLevel(5.5f),
                parallaxIntensity = 70,
                liquidGlass = LiquidGlassSelectiveConfig(enabled = true, blurPx = 26, tintOpacity = 80)
            )
            val uiState = NativeTracmioUiState(accounts = repo.accounts.first())
            val encrypted = NativeBackupService.exportEncryptedBackupJson(
                state = uiState,
                settings = settings,
                password = "StrongBackupPass!2026".toCharArray(),
                appFilesDir = context.filesDir
            )
            assertTrue(runCatching {
                TracmioSecurityEngine.decryptBackup(encrypted, "WrongPass".toCharArray())
            }.isFailure)

            val decrypted = TracmioSecurityEngine.decryptBackup(encrypted, "StrongBackupPass!2026".toCharArray())
            val obj = JSONObject(decrypted)
            val appPrefs = obj.getJSONObject("appPreferences")
            assertEquals("apple_aurora", appPrefs.getString("themePreset"))
            assertEquals("custom_1", appPrefs.getString("activeCustomThemeId"))
            assertEquals(1, appPrefs.getJSONArray("customThemes").length())
            assertEquals("mono", appPrefs.getJSONObject("moneyStyle").getString("fontFamily"))
            assertEquals(130, appPrefs.getJSONObject("personalPhoto").getInt("zoomPct"))
            assertEquals("neon", appPrefs.getString("iconFrameStyle"))
            assertEquals(5.5, appPrefs.getDouble("uiScaleLevel"), 0.01)
            assertTrue(appPrefs.getJSONObject("liquidGlass").getBoolean("enabled"))
            assertTrue(obj.getJSONArray("attachments").length() >= 1)
        } finally {
            db.close()
            photoFile.delete()
            prefs.edit().clear().commit()
        }
    }

    @Test
    fun onboardingStartsCleanWithoutPrefillAndHonorsOptInStarterWallets() {
        var capturedName: String? = null
        var capturedWallets: Set<String> = setOf("unexpected")

        composeRule.setContent {
            val settings = LiquidGlassSettings()
            val palette = ThemePresets.resolveEffectivePalette(settings)
            TracmioNativeTheme(settings) {
                OnboardingDialog(
                    settings = settings,
                    palette = palette,
                    onStarterWalletsSelected = { capturedWallets = it },
                    onComplete = { name, _ -> capturedName = name }
                )
            }
        }

        composeRule.onNodeWithTag("welcome_splash_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_skip_empty_button").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_starter_wallet_cash").performClick()
        composeRule.onNodeWithTag("welcome_name_input").performTextInput("Meera")
        composeRule.onNodeWithTag("welcome_get_started_button").performClick()

        assertEquals("Meera", capturedName)
        assertEquals(setOf("cash"), capturedWallets)
    }

    @Test
    fun iconStudioRendersAll48IconsAndFilter() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NativeTracmioViewModel(app)

        composeRule.setContent {
            val settings = LiquidGlassSettings()
            val palette = ThemePresets.resolveEffectivePalette(settings)
            TracmioNativeTheme(settings) {
                IconStudioScreen(
                    settings = settings,
                    palette = palette,
                    viewModel = vm,
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("icon_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("icon_frame_neon").performClick()
        composeRule.onNodeWithTag("icon_studio_search_input").performTextInput("receipt")
        composeRule.onNodeWithTag("icon_tile_receipt").assertIsDisplayed()
    }

    @Test
    fun themesStudioRendersAll15ThemesAndStudios() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NativeTracmioViewModel(app)
        val fakeCallbacks = fakeHostCallbacks()

        composeRule.setContent {
            val settings = LiquidGlassSettings()
            val palette = ThemePresets.resolveEffectivePalette(settings)
            TracmioNativeTheme(settings) {
                ThemesStudioScreen(
                    settings = settings,
                    palette = palette,
                    viewModel = vm,
                    hostCallbacks = fakeCallbacks,
                    onBack = {},
                    onOpenIconStudio = {}
                )
            }
        }
        composeRule.onNodeWithTag("themes_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("themes_studio_screen").performScrollToNode(hasText("Color Themes (15 Presets)", substring = true))
        composeRule.onNodeWithText("Color Themes (15 Presets)", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("theme_preset_apple_frost").assertExists()
        composeRule.onNodeWithTag("themes_studio_screen").performScrollToNode(hasText("Money Fonts", substring = true))
        composeRule.onNodeWithTag("themes_open_money_studio_button").assertIsDisplayed()
        composeRule.onNodeWithTag("themes_open_photo_studio_button").assertIsDisplayed()
        composeRule.onNodeWithTag("themes_open_icon_studio_button").assertIsDisplayed()
    }

    @Test
    fun emptyVaultBlocksOrphanTransactionsAcrossQuickActionsAndCsv() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, TracmioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = FinanceRepository(db)
            val vm = NativeTracmioViewModel(app)
            vm.attachRepositoryForTesting(repo)

            vm.executeQuickSpendChip(QuickSpendChip(id = "c1", emoji = "☕", title = "Coffee", amount = 60.0))
            delay(150)
            assertTrue("Quick spend with 0 accounts must insert 0 orphan transactions", repo.transactions.first().isEmpty())

            vm.parseAndLogSmsAlert("Rs. 250 debited via UPI to Cafe")
            delay(150)
            assertTrue("SMS parser with 0 accounts must insert 0 orphan transactions", repo.transactions.first().isEmpty())

            vm.saveTransaction(
                editingId = null,
                accountId = 1L,
                type = "EXPENSE",
                amount = 100.0,
                category = "Food & Chai",
                subcategory = "",
                paymentMethod = "UPI",
                upiApp = "GPay",
                note = "Orphan guard test",
                warrantyDate = "",
                allocationId = "",
                cashPortion = 0.0,
                upiPortion = 0.0,
                attachmentUri = null,
                assignedTrackerId = null,
                personName = ""
            )
            delay(150)
            assertTrue("saveTransaction with 0 accounts must insert 0 orphan transactions", repo.transactions.first().isEmpty())

            vm.importCsvText("date,type,amount,category,note\n2026-12-01,EXPENSE,120,Food,CSV Guard")
            delay(150)
            assertTrue("CSV import with 0 accounts must insert 0 orphan transactions", repo.transactions.first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun addEditTransactionSheetShowsEmptyAccountNoticeWhenNoAccountsExist() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings()
        val palette = ThemePresets.resolveEffectivePalette(settings)

        composeRule.setContent {
            TracmioNativeTheme(settings) {
                AddEditTransactionSheet(
                    state = NativeTracmioUiState(accounts = emptyList()),
                    settings = settings,
                    palette = palette,
                    viewModel = vm,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("add_tx_empty_accounts_notice").assertIsDisplayed()
        composeRule.onNodeWithText("No accounts yet — tap + Add Wallet or + Add Account above before saving.").assertIsDisplayed()
    }

    @Test
    fun dashboardShowsDynamicToolsCatalogCount() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(
            cardSize = "compact",
            liquidGlass = LiquidGlassSelectiveConfig(enabled = true, transactionCards = false)
        )
        val palette = ThemePresets.resolveEffectivePalette(settings)

        composeRule.setContent {
            TracmioNativeTheme(settings) {
                DashboardScreen(
                    state = NativeTracmioUiState(),
                    settings = settings,
                    palette = palette,
                    viewModel = vm,
                    onQuickAdd = {},
                    onOpenTransactionReceipt = {},
                    onNavigate = {}
                )
            }
        }

        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasText("See All (${ALL_TOOLS_CATALOG.size})  ›"))
        composeRule.onNodeWithText("See All (${ALL_TOOLS_CATALOG.size})  ›").assertIsDisplayed()
    }

    @Test
    fun transactionsListScreenRendersRowsWithCustomCardSettings() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = NativeTracmioViewModel(app)
        val settings = LiquidGlassSettings(
            cardSize = "compact",
            liquidGlass = LiquidGlassSelectiveConfig(enabled = true, transactionCards = false)
        )
        val palette = ThemePresets.resolveEffectivePalette(settings)

        composeRule.setContent {
            TracmioNativeTheme(settings) {
                TransactionsListScreen(
                    state = NativeTracmioUiState(
                        accounts = listOf(AccountEntity(id = 1L, name = "Wallet", accountType = "Cash", balance = 500.0)),
                        transactions = listOf(TransactionEntity(id = 10L, accountId = 1L, type = "EXPENSE", amount = 85.0, amountPaise = 8500L, category = "Food & Chai", note = "Tea"))
                    ),
                    settings = settings,
                    palette = palette,
                    viewModel = vm,
                    onOpenReceipt = {}
                )
            }
        }
        composeRule.onNodeWithText("Food & Chai", substring = true).assertIsDisplayed()
    }

    private fun fakeHostCallbacks(): NativeHostCallbacks = object : NativeHostCallbacks {
        override fun chooseWallpaperImage() {}
        override fun captureWallpaperImage() {}
        override fun pickPersonalPhotoImage() {}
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
            accounts: List<com.tracmio.app.data.local.AccountEntity>,
            transactions: List<com.tracmio.app.data.local.TransactionEntity>,
            onComplete: (Boolean, String) -> Unit
        ) {}
        override fun exportTransactionsCsv(
            fileName: String,
            transactions: List<com.tracmio.app.data.local.TransactionEntity>,
            onComplete: (Boolean, String) -> Unit
        ) {}
        override fun exportTransactionsPdf(
            fileName: String,
            accounts: List<com.tracmio.app.data.local.AccountEntity>,
            transactions: List<com.tracmio.app.data.local.TransactionEntity>,
            onComplete: (Boolean, String) -> Unit
        ) {}
        override fun shareExportFile(fileName: String, mimeType: String, bytes: ByteArray): Result<String> = Result.success("")
        override fun openExportFile(fileName: String, mimeType: String, bytes: ByteArray): Result<String> = Result.success("")
        override fun importCsv() {}
        override fun printReceipt(tx: com.tracmio.app.data.local.TransactionEntity, accountName: String) {}
        override fun printStatement(accounts: List<com.tracmio.app.data.local.AccountEntity>, transactions: List<com.tracmio.app.data.local.TransactionEntity>) {}
        override fun printCustomReport(jobName: String, title: String, lines: List<Pair<String, Boolean>>) {}
        override fun copyToClipboard(text: String) {}
        override fun readClipboardText(): String? = null
        override fun requestNotificationPermission() {}
        override fun hasNotificationPermission(): Boolean = true
        override fun hasCameraPermission(): Boolean = true
        override fun getDeviceSecurityCapability(): DeviceSecurityCapability = DeviceSecurityCapability.NONE
        override fun authenticateBiometric(onSuccess: () -> Unit, onFailure: (String) -> Unit) {}
        override fun authenticateDeviceCredential(onSuccess: () -> Unit, onFailure: (String) -> Unit) {}
        override fun scheduleDailyReminder(enabled: Boolean, hour: Int, minute: Int, userName: String) {}
        override fun dispatchTestReminder() {}
        override fun scheduleCalendarEventReminder(title: String, message: String, triggerAtMillis: Long, eventId: String) {}
        override fun scheduleMonthlyBackupReminder(enabled: Boolean, dayOfMonth: Int, hour: Int, minute: Int) {}
    }
}
