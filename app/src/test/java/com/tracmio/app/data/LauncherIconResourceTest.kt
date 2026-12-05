package com.tracmio.app.data

import com.tracmio.app.R
import com.tracmio.app.ui.nativeapp.ThemePresets
import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LauncherIconResourceTest {

    @Test
    fun launcherIconUsesAdaptiveForegroundAndBackground() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val icon = context.getDrawable(R.mipmap.ic_launcher)

        assertNotNull(icon)
        assertTrue("Launcher icon should use Android adaptive masking", icon is AdaptiveIconDrawable)

        val adaptiveIcon = icon as AdaptiveIconDrawable
        assertNotNull("Adaptive icon background must be present", adaptiveIcon.background)
        assertNotNull("Adaptive icon foreground must be present", adaptiveIcon.foreground)
        assertNotNull("Android 13 themed icon must have a monochrome layer", adaptiveIcon.monochrome)
    }

    @Test
    fun android12SplashUsesTracmioBrandAndDarkBackground() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val theme = context.resources.newTheme().apply {
            applyStyle(R.style.Theme_Tracmio_Launch, true)
        }
        val attrs = intArrayOf(
            android.R.attr.windowSplashScreenBackground,
            android.R.attr.windowSplashScreenAnimatedIcon,
            android.R.attr.windowSplashScreenIconBackgroundColor
        )
        val styled = theme.obtainStyledAttributes(attrs)
        try {
            assertTrue("Splash background must be defined", styled.hasValue(0))
            assertTrue("Splash icon must use the Tracmio mark", styled.hasValue(1))
            assertTrue("Splash icon background must be defined", styled.hasValue(2))
        } finally {
            styled.recycle()
        }
    }

    @Test
    fun roundLauncherIconUsesAdaptiveForegroundAndBackground() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val icon = context.getDrawable(R.mipmap.ic_launcher_round)

        assertNotNull(icon)
        assertTrue("Round launcher icon should use adaptive masking", icon is AdaptiveIconDrawable)

        val adaptiveIcon = icon as AdaptiveIconDrawable
        assertNotNull(adaptiveIcon.background)
        assertNotNull(adaptiveIcon.foreground)
        assertNotNull(adaptiveIcon.monochrome)
    }
    @Test
    fun themePresetsHaveUniqueIdsAndIncludeNewStyles() {
        val themes = ThemePresets.ALL_THEMES
        assertTrue("Theme IDs must be unique", themes.map { it.id }.distinct().size == themes.size)
        assertTrue(themes.any { it.id == "rose_gold" })
        assertTrue(themes.any { it.id == "forest" })
        assertTrue(themes.any { it.id == "slate" })
    }
}
