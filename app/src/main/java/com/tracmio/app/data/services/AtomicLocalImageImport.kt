package com.tracmio.app.data.services

import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.IOException
import java.util.UUID

/**
 * Imports a picked image without ever truncating or deleting the previously saved image.
 * The temporary file is created in the destination directory so the final rename stays
 * on the same filesystem.
 */
object AtomicLocalImageImport {
    fun copy(input: InputStream, directory: File, requestedName: String, maxBytes: Long): File {
        require(maxBytes > 0L) { "Image size limit must be positive" }
        check(directory.isDirectory || directory.mkdirs()) { "Unable to create image directory" }

        val rawExtension = requestedName.substringAfterLast('.', "jpg")
        val extension = rawExtension.replace(Regex("[^A-Za-z0-9]"), "").take(8).ifBlank { "jpg" }
        val rawBase = requestedName.substringBeforeLast('.', requestedName)
        val base = rawBase.replace(Regex("[^A-Za-z0-9_-]"), "_").trim('_').take(48).ifBlank { "image" }
        val temporary = File.createTempFile(".tracmio-image-", ".part", directory)

        try {
            var totalBytes = 0L
            input.use { source ->
                FileOutputStream(temporary).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        if (count == 0) continue
                        totalBytes += count
                        require(totalBytes <= maxBytes) { "Image exceeds 10 MB limit" }
                        output.write(buffer, 0, count)
                    }
                    require(totalBytes > 0L) { "Selected image is empty" }
                    output.flush()
                    output.fd.sync()
                }
            }

            val destination = File(directory, "$base-${UUID.randomUUID()}.$extension")
            if (destination.exists() || !temporary.renameTo(destination)) {
                throw IOException("Unable to finalize imported image")
            }
            return destination
        } catch (failure: Throwable) {
            temporary.delete()
            throw failure
        }
    }
}
