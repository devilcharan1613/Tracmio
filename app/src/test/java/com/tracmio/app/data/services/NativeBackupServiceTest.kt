package com.tracmio.app.data.services

import com.tracmio.app.BuildConfig
import com.tracmio.app.data.NativeTracmioUiState
import com.tracmio.app.ui.nativeapp.LiquidGlassSettings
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

    @Test
    fun fullBackupExportsTheVersionOfTheBuildingApkVariant() {
        val backup = JSONObject(
            NativeBackupService.buildFullBackupJson(
                state = NativeTracmioUiState(),
                settings = LiquidGlassSettings()
            )
        )

        assertEquals(BuildConfig.VERSION_NAME, backup.getString("versionName"))
        assertEquals(BuildConfig.VERSION_CODE, backup.getInt("versionCode"))
        assertEquals(NativeBackupService.BACKUP_FORMAT_VERSION, backup.getInt("backupFormatVersion"))
    }
}
