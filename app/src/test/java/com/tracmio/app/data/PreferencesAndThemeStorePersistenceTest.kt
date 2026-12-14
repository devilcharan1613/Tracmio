package com.tracmio.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tracmio.app.ui.nativeapp.CustomThemeDesign
import com.tracmio.app.ui.nativeapp.LiquidGlassSelectiveConfig
import com.tracmio.app.ui.nativeapp.LiquidGlassSettings
import com.tracmio.app.ui.nativeapp.MoneyDisplayStyle
import com.tracmio.app.ui.nativeapp.PersonalPhotoConfig
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreferencesAndThemeStorePersistenceTest {

    @Test
    fun themeGlassAnimationAndCustomAppearanceSurviveStoreRecreation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("tracmio_prefs", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()

        try {
            val customTheme = CustomThemeDesign(
                id = "custom_aurora_test",
                name = "Aurora Test",
                mode = "dark",
                primaryHex = "#00F5D4",
                secondaryHex = "#38BDF8",
                cardRadiusPx = 26,
                borderWidthPx = 2.0f,
                borderOpacity = 60,
                glassBlurPx = 24,
                glassOpacity = 82
            )
            val selected = LiquidGlassSettings(
                themePreset = "apple_frost",
                glassUiStyle = "ui10",
                wallpaperPreset = "wp3",
                animationStyle = 9,
                customPrimaryHex = "#123456",
                customSecondaryHex = "#ABCDEF",
                customWallpaperPath = "/tmp/tracmio-theme-test.jpg",
                wallpaperBlurDp = 12f,
                backgroundVisibility = 0.72f,
                glowIntensity = 0.6f,
                uiScale = 1.15f,
                deviceMotionEnabled = true,
                privacyMaskEnabled = true,
                privacyMaskActive = true,
                stealthModeActive = true,
                userName = "Test User",
                currencySymbol = "$",
                hasCompletedOnboarding = true,
                roundUpEnabled = true,
                dashboardDensity = "comfortable",
                activeCustomThemeId = customTheme.id,
                customThemes = listOf(customTheme),
                moneyStyle = MoneyDisplayStyle(
                    preset = "royal_gold",
                    fontFamily = "editorial",
                    fontWeight = 700,
                    sizeScalePct = 108,
                    letterSpacing = "wide",
                    treatment = "gradient",
                    netWorthColorHex = "#FBBF24",
                    incomeColorHex = "#34D399"
                ),
                personalPhoto = PersonalPhotoConfig(
                    localPath = "/tmp/avatar_test.jpg",
                    zoomPct = 145,
                    posX = 40,
                    posY = 60,
                    shape = "squircle",
                    overlayStrength = "deep",
                    showInProfile = true,
                    showInWelcome = true,
                    showInNetWorthCard = true
                ),
                iconScalePct = 115,
                iconFrameStyle = "neon",
                iconGlowPct = 135,
                cardSize = "large",
                cardShape = "pill",
                cardRadiusPx = 28,
                cardBorderWidthPx = 2.2f,
                cardBorderOpacity = 65,
                uiScaleLevel = 5.5f,
                parallaxIntensity = 80,
                liquidGlass = LiquidGlassSelectiveConfig(
                    enabled = true,
                    icons = true,
                    dashboardCards = false,
                    transactionCards = true,
                    navigation = true,
                    surfaces = false,
                    blurPx = 28,
                    tintOpacity = 84
                )
            )
            PreferencesAndThemeStore(context).updateSettings { selected }

            val restored = PreferencesAndThemeStore(context).getInitialSettings()

            assertEquals(selected.themePreset, restored.themePreset)
            assertEquals(selected.glassUiStyle, restored.glassUiStyle)
            assertEquals(selected.wallpaperPreset, restored.wallpaperPreset)
            assertEquals(selected.animationStyle, restored.animationStyle)
            assertEquals(selected.customPrimaryHex, restored.customPrimaryHex)
            assertEquals(selected.customSecondaryHex, restored.customSecondaryHex)
            assertEquals(selected.customWallpaperPath, restored.customWallpaperPath)
            assertEquals(selected.wallpaperBlurDp, restored.wallpaperBlurDp, 0f)
            assertEquals(selected.backgroundVisibility, restored.backgroundVisibility, 0f)
            assertEquals(selected.glowIntensity, restored.glowIntensity, 0f)
            assertEquals(selected.uiScale, restored.uiScale, 0f)
            assertEquals(selected.deviceMotionEnabled, restored.deviceMotionEnabled)
            assertEquals(selected.privacyMaskEnabled, restored.privacyMaskEnabled)
            assertEquals(selected.privacyMaskActive, restored.privacyMaskActive)
            assertEquals(selected.stealthModeActive, restored.stealthModeActive)
            assertEquals(selected.userName, restored.userName)
            assertEquals(selected.currencySymbol, restored.currencySymbol)
            assertEquals(selected.hasCompletedOnboarding, restored.hasCompletedOnboarding)
            assertEquals(selected.roundUpEnabled, restored.roundUpEnabled)
            assertEquals(selected.dashboardDensity, restored.dashboardDensity)
            assertEquals(selected.activeCustomThemeId, restored.activeCustomThemeId)
            assertEquals(selected.customThemes, restored.customThemes)
            assertEquals(selected.moneyStyle, restored.moneyStyle)
            assertEquals(selected.personalPhoto, restored.personalPhoto)
            assertEquals(selected.iconScalePct, restored.iconScalePct)
            assertEquals(selected.iconFrameStyle, restored.iconFrameStyle)
            assertEquals(selected.iconGlowPct, restored.iconGlowPct)
            assertEquals(selected.cardSize, restored.cardSize)
            assertEquals(selected.cardShape, restored.cardShape)
            assertEquals(selected.cardRadiusPx, restored.cardRadiusPx)
            assertEquals(selected.cardBorderWidthPx, restored.cardBorderWidthPx, 0.01f)
            assertEquals(selected.cardBorderOpacity, restored.cardBorderOpacity)
            assertEquals(selected.uiScaleLevel, restored.uiScaleLevel, 0.01f)
            assertEquals(selected.parallaxIntensity, restored.parallaxIntensity)
            assertEquals(selected.liquidGlass, restored.liquidGlass)
        } finally {
            preferences.edit().clear().commit()
        }
    }
}
