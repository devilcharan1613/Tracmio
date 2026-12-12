package com.tracmio.app.data

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.tracmio.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LauncherBrandingResourceTest {
    @Test
    fun manifestUsesTracmioLauncherAndLaunchThemeResources() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appInfo = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA
        )
        assertEquals(R.mipmap.ic_launcher, appInfo.icon)
        assertEquals(R.style.Theme_Tracmio_Launch, appInfo.theme)
        assertNotNull(context.getDrawable(appInfo.icon))
        assertNotNull(context.getDrawable(R.mipmap.ic_launcher_round))
    }

    @Test
    fun suppliedTracmioBrandLockupIsPackagedAsAReadableDrawable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.tracmio_brand_lockup)
        assertNotNull("The onboarding logo must be bundled with the app", bitmap)
        assertTrue("The onboarding logo must have a positive width", bitmap.width > 0)
        assertEquals("The lockup drawable should keep its source pixel density", Bitmap.DENSITY_NONE, bitmap.density)
        assertEquals("The onboarding lockup should retain its square artwork", bitmap.width, bitmap.height)
    }
}

