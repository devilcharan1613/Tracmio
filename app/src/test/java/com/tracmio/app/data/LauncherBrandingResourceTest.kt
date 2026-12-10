package com.tracmio.app.data

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.tracmio.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
        assertEquals(R.mipmap.ic_launcher_round, appInfo.roundIcon)
        assertEquals(R.style.Theme_Tracmio_Launch, appInfo.theme)

        // Resolve the adaptive icon through Android resources, not just a path/name check.
        assertNotNull(context.getDrawable(appInfo.icon))
        assertNotNull(context.getDrawable(appInfo.roundIcon))
    }
}
