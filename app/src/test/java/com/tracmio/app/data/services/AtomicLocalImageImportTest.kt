package com.tracmio.app.data.services

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files

class AtomicLocalImageImportTest {
    @Test
    fun successfulImportCreatesUniqueFileAndPreservesPreviousImage() {
        val directory = Files.createTempDirectory("tracmio-image-import").toFile()
        try {
            val previous = File(directory, "custom_wallpaper.jpg")
            val previousBytes = byteArrayOf(9, 8, 7)
            previous.writeBytes(previousBytes)

            val importedBytes = byteArrayOf(1, 2, 3, 4)
            val saved = AtomicLocalImageImport.copy(
                ByteArrayInputStream(importedBytes), directory, "custom_wallpaper.jpg", 1024L
            )

            assertTrue(saved.isFile)
            assertNotEquals(previous, saved)
            assertArrayEquals(importedBytes, saved.readBytes())
            assertArrayEquals(previousBytes, previous.readBytes())
            assertTrue(directory.listFiles()!!.none { it.name.endsWith(".part") })
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun oversizedImportRemovesOnlyTemporaryFileAndPreservesPreviousImage() {
        val directory = Files.createTempDirectory("tracmio-image-import-limit").toFile()
        try {
            val previous = File(directory, "custom_wallpaper.jpg")
            val previousBytes = byteArrayOf(5, 4, 3, 2, 1)
            previous.writeBytes(previousBytes)

            val failure = runCatching {
                AtomicLocalImageImport.copy(
                    ByteArrayInputStream(ByteArray(11)), directory, "custom_wallpaper.jpg", 10L
                )
            }.exceptionOrNull()

            assertTrue(failure is IllegalArgumentException)
            assertArrayEquals(previousBytes, previous.readBytes())
            assertEquals(listOf("custom_wallpaper.jpg"), directory.listFiles()!!.map { it.name })
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun emptyImportDoesNotLeaveAFile() {
        val directory = Files.createTempDirectory("tracmio-image-import-empty").toFile()
        try {
            val failure = runCatching {
                AtomicLocalImageImport.copy(
                    ByteArrayInputStream(byteArrayOf()), directory, "receipt.jpg", 1024L
                )
            }.exceptionOrNull()

            assertTrue(failure is IllegalArgumentException)
            assertFalse(directory.listFiles()!!.any())
        } finally {
            directory.deleteRecursively()
        }
    }
}
