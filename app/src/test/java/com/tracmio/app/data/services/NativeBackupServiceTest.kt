package com.tracmio.app.data.services

import com.tracmio.app.BuildConfig
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class NativeBackupServiceTest {
    @Test
    fun backupVersionMetadataMatchesTheBuildingApkVariant() {
        val backup = JSONObject()

        NativeBackupService.putBuildVersionMetadata(backup)

        assertEquals(BuildConfig.VERSION_NAME, backup.getString("versionName"))
        assertEquals(BuildConfig.VERSION_CODE, backup.getInt("versionCode"))
    }
}
