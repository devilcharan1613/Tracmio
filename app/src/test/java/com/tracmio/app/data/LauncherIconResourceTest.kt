package com.tracmio.app.data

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
}
