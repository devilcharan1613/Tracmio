package com.tracmio.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tracmio.app.ui.nativeapp.LiquidGlassSettings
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
            val selected = LiquidGlassSettings(
                themePreset = "custom",
                glassUiStyle = "ui10",
                wallpaperPreset = "wp3",
                animationStyle = 9,
                customPrimaryHex = "#123456",
                customSecondaryHex = "#ABCDEF",
                customWallpaperPath = "/tmp/tracmio-theme-test.jpg",
                wallpaperBlurDp = 12f,
                glowIntensity = 0.6f
            )
            PreferencesAndThemeStore(context).updateSettings { selected }

            // Recreate the store to exercise disk-backed SharedPreferences loading,
            // rather than merely asserting the in-memory StateFlow value.
            val restored = PreferencesAndThemeStore(context).getInitialSettings()

            assertEquals(selected.themePreset, restored.themePreset)
            assertEquals(selected.glassUiStyle, restored.glassUiStyle)
            assertEquals(selected.wallpaperPreset, restored.wallpaperPreset)
            assertEquals(selected.animationStyle, restored.animationStyle)
            assertEquals(selected.customPrimaryHex, restored.customPrimaryHex)
            assertEquals(selected.customSecondaryHex, restored.customSecondaryHex)
            assertEquals(selected.customWallpaperPath, restored.customWallpaperPath)
            assertEquals(selected.wallpaperBlurDp, restored.wallpaperBlurDp, 0f)
            assertEquals(selected.glowIntensity, restored.glowIntensity, 0f)
        } finally {
            preferences.edit().clear().commit()
        }
    }
}
