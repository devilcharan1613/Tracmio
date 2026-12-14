package com.tracmio.app.ui.nativeapp

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.tracmio.app.DailyReminderReceiver
import com.tracmio.app.TracmioReminderScheduler
import com.tracmio.app.data.CsvParser
import com.tracmio.app.data.XlsxExporter
import com.tracmio.app.data.local.AccountEntity
import com.tracmio.app.data.local.TransactionEntity
import com.tracmio.app.data.security.DeviceSecurityCapability
import com.tracmio.app.data.security.TracmioSecurityEngine
import com.tracmio.app.data.services.NativeStatementPdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class NativeHostCallbacksImpl(
    private val activity: FragmentActivity,
    private val viewModel: NativeTracmioViewModel,
    private val onLaunchCreateDoc: (mimeType: String, suggestedName: String, onUriReady: (Uri) -> Unit) -> Unit,
    private val onLaunchOpenDoc: (mimeTypes: Array<String>, onUriReady: (Uri) -> Unit) -> Unit,
    private val onLaunchPickVisualMedia: (onUriReady: (Uri) -> Unit) -> Unit,
    private val onLaunchTakePicture: (outputUri: Uri, onCaptured: (Boolean) -> Unit) -> Unit,
    private val onRequestPermission: (permission: String, onResult: (Boolean) -> Unit) -> Unit
) : NativeHostCallbacks {

    private fun saveUriImageLocally(uri: Uri, folderName: String, fileName: String): Triple<String, String, Long>? {
        val dir = File(activity.filesDir, folderName).apply { mkdirs() }
        val outFile = File(dir, fileName)
        val copied = runCatching {
            var totalBytes = 0L
            activity.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        totalBytes += n
                        if (totalBytes > MAX_IMAGE_IMPORT_BYTES) {
                            throw IllegalArgumentException("Image exceeds 10 MB limit")
                        }
                        output.write(buf, 0, n)
                    }
                    output.flush()
                }
            } ?: throw IllegalStateException("Cannot open selected image stream")
            totalBytes
        }.getOrElse {
            runCatching { outFile.delete() }
            return null
        }
        if (copied <= 0L) {
            runCatching { outFile.delete() }
            return null
        }
        return Triple(outFile.name, outFile.absolutePath, outFile.length())
    }

    override fun chooseWallpaperImage() {
        onLaunchPickVisualMedia { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                val saved = saveUriImageLocally(uri, "wallpapers", "custom_wallpaper.jpg")
                if (saved != null) {
                    viewModel.updateSettings { it.copy(customWallpaperPath = saved.second) }
                    viewModel.postStatus("Custom Liquid Glass wallpaper applied")
                } else {
                    viewModel.postStatus("Failed to read selected wallpaper image")
                }
            }
        }
    }

    override fun pickPersonalPhotoImage() {
        onLaunchPickVisualMedia { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                val saved = saveUriImageLocally(
                    uri = uri,
                    folderName = "personal_photo",
                    fileName = "avatar_${System.currentTimeMillis()}.jpg"
                )
                if (saved != null) {
                    viewModel.updateSettings {
                        it.copy(personalPhoto = it.personalPhoto.copy(localPath = saved.second))
                    }
                    viewModel.postStatus("Personal photo saved")
                } else {
                    viewModel.postStatus("Failed to read selected personal photo")
                }
            }
        }
    }

    override fun captureWallpaperImage() {
        val captureAction = {
            val dir = File(activity.filesDir, "wallpapers").apply { mkdirs() }
            val photoFile = File(dir, "custom_wallpaper_cam.jpg")
            val photoUri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", photoFile)
            onLaunchTakePicture(photoUri) { ok ->
                if (ok && photoFile.exists() && photoFile.length() > 0L) {
                    viewModel.updateSettings { it.copy(customWallpaperPath = photoFile.absolutePath) }
                    viewModel.postStatus("Captured wallpaper applied")
                }
            }
        }
        if (hasCameraPermission()) {
            captureAction()
        } else {
            onRequestPermission(Manifest.permission.CAMERA) { granted ->
                if (granted) captureAction() else viewModel.postStatus("Camera permission required to capture wallpaper")
            }
        }
    }

    override fun pickTrackerAttachment(onPicked: (fileName: String, mimeType: String, localPath: String, sizeBytes: Long) -> Unit) {
        onLaunchPickVisualMedia { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                val ts = System.currentTimeMillis()
                val saved = saveUriImageLocally(uri, "tracker_attachments", "att_$ts.jpg")
                if (saved != null) {
                    onPicked(saved.first, "image/jpeg", saved.second, saved.third)
                } else {
                    viewModel.postStatus("Unable to attach selected image")
                }
            }
        }
    }

    override fun captureReceiptPhoto(onCaptured: (fileName: String, mimeType: String, localPath: String, sizeBytes: Long) -> Unit) {
        val action = {
            val dir = File(activity.filesDir, "tracker_attachments").apply { mkdirs() }
            val photoFile = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", photoFile)
            onLaunchTakePicture(uri) { ok ->
                if (ok && photoFile.exists() && photoFile.length() > 0L) {
                    onCaptured(photoFile.name, "image/jpeg", photoFile.absolutePath, photoFile.length())
                }
            }
        }
        if (hasCameraPermission()) {
            action()
        } else {
            onRequestPermission(Manifest.permission.CAMERA) { granted ->
                if (granted) action() else viewModel.postStatus("Camera permission denied")
            }
        }
    }

    override fun exportPlainJsonBackup(fileName: String) {
        val json = viewModel.buildBackupJson()
        onLaunchCreateDoc("application/json", fileName) { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                runCatching {
                    val bytes = json.toByteArray(Charsets.UTF_8)
                    check(bytes.isNotEmpty()) { "Backup payload is empty" }
                    activity.contentResolver.openOutputStream(uri)?.use {
                        it.write(bytes)
                        it.flush()
                    } ?: throw IllegalStateException("Cannot open output destination")
                }.onSuccess {
                    viewModel.postStatus("Exported Backup v2 JSON")
                }.onFailure {
                    viewModel.postStatus("Export failed: ${it.localizedMessage}")
                }
            }
        }
    }

    override fun exportEncryptedJsonBackup(fileName: String, password: CharArray) {
        val plain = viewModel.buildBackupJson()
        onLaunchCreateDoc("application/json", fileName) { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                runCatching {
                    val encrypted = TracmioSecurityEngine.encryptBackup(plain, password)
                    val bytes = encrypted.toByteArray(Charsets.UTF_8)
                    check(bytes.isNotEmpty()) { "Encrypted backup payload is empty" }
                    activity.contentResolver.openOutputStream(uri)?.use {
                        it.write(bytes)
                        it.flush()
                    } ?: throw IllegalStateException("Cannot open output destination")
                }.onSuccess {
                    viewModel.postStatus("Exported AES-256-GCM encrypted backup")
                }.onFailure {
                    viewModel.postStatus("Encrypted export failed: ${it.localizedMessage}")
                }.also {
                    password.fill('\u0000')
                }
            }
        }
    }

    override fun importJsonBackup(decryptPassword: CharArray?) {
        onLaunchOpenDoc(arrayOf("application/json", "*/*")) { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                val text = runCatching {
                    activity.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (!text.isNullOrBlank()) {
                    viewModel.prepareBackupPreview(text, decryptPassword)
                } else {
                    viewModel.postStatus("Selected backup file is empty or unreadable")
                }
                decryptPassword?.fill('\u0000')
            }
        }
    }

    override fun importLegacyJsonBackup() {
        onLaunchOpenDoc(arrayOf("application/json", "*/*")) { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                val text = runCatching {
                    activity.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (!text.isNullOrBlank()) {
                    viewModel.importLegacyJsonText(text)
                } else {
                    viewModel.postStatus("Selected legacy JSON file is empty")
                }
            }
        }
    }

    override fun importLegacyDatabaseFile() {
        onLaunchOpenDoc(arrayOf("application/octet-stream", "*/*")) { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                viewModel.importLegacyDatabaseUri(uri)
            }
        }
    }

    override fun exportWorkbookXlsx(fileName: String) {
        val st = viewModel.uiState.value
        exportTransactionsWorkbookXlsx(fileName, st.accounts, st.transactions)
    }

    override fun exportTransactionsWorkbookXlsx(
        fileName: String,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        onComplete: (Boolean, String) -> Unit
    ) {
        val safeName = sanitizeExportFileName(fileName, "xlsx")
        onLaunchCreateDoc("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", safeName) { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                runCatching {
                    val bytes = XlsxExporter.createWorkbookBytes(accounts, transactions)
                    check(bytes.isNotEmpty()) { "Workbook output is empty" }
                    activity.contentResolver.openOutputStream(uri)?.use {
                        it.write(bytes)
                        it.flush()
                    } ?: throw IllegalStateException("Cannot open output destination")
                }.onSuccess {
                    val msg = "Exported ${transactions.size} transactions to Excel (.xlsx)"
                    viewModel.postStatus(msg)
                    onComplete(true, msg)
                }.onFailure {
                    val msg = "Excel export failed: ${it.localizedMessage ?: "Unknown error"}"
                    viewModel.postStatus(msg)
                    onComplete(false, msg)
                }
            }
        }
    }

    override fun exportCsv(fileName: String) {
        val st = viewModel.uiState.value
        exportTransactionsCsv(fileName, st.transactions)
    }

    override fun exportTransactionsCsv(
        fileName: String,
        transactions: List<TransactionEntity>,
        onComplete: (Boolean, String) -> Unit
    ) {
        val safeName = sanitizeExportFileName(fileName, "csv")
        onLaunchCreateDoc("text/csv", safeName) { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                runCatching {
                    val csv = CsvParser.exportTransactionsToCsv(transactions)
                    val bytes = csv.toByteArray(Charsets.UTF_8)
                    check(bytes.isNotEmpty()) { "CSV output is empty" }
                    activity.contentResolver.openOutputStream(uri)?.use {
                        it.write(bytes)
                        it.flush()
                    } ?: throw IllegalStateException("Cannot open output destination")
                }.onSuccess {
                    val msg = "Exported ${transactions.size} transactions to CSV"
                    viewModel.postStatus(msg)
                    onComplete(true, msg)
                }.onFailure {
                    val msg = "CSV export failed: ${it.localizedMessage ?: "Unknown error"}"
                    viewModel.postStatus(msg)
                    onComplete(false, msg)
                }
            }
        }
    }

    override fun exportTransactionsPdf(
        fileName: String,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        onComplete: (Boolean, String) -> Unit
    ) {
        val safeName = sanitizeExportFileName(fileName, "pdf")
        val curr = viewModel.settingsFlow.value.currencySymbol
        onLaunchCreateDoc("application/pdf", safeName) { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                runCatching {
                    val pdf = NativeStatementPdf.buildStatementPdfResult(accounts, transactions, curr)
                    check(pdf.bytes.isNotEmpty()) { "PDF output is empty" }
                    activity.contentResolver.openOutputStream(uri)?.use {
                        it.write(pdf.bytes)
                        it.flush()
                    } ?: throw IllegalStateException("Cannot open output destination")
                }.onSuccess {
                    val msg = "Saved PDF statement (${transactions.size} transactions)"
                    viewModel.postStatus(msg)
                    onComplete(true, msg)
                }.onFailure {
                    val msg = "PDF export failed: ${it.localizedMessage ?: "Unknown error"}"
                    viewModel.postStatus(msg)
                    onComplete(false, msg)
                }
            }
        }
    }

    override fun shareExportFile(fileName: String, mimeType: String, bytes: ByteArray): Result<String> {
        return runCatching {
            check(bytes.isNotEmpty()) { "Export file is empty" }
            val exportFile = writeCacheExportFile(fileName, bytes)
            val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", exportFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, exportFile.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share ${exportFile.name}")
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            activity.startActivity(chooser)
            val msg = "Prepared ${exportFile.name} for sharing"
            viewModel.postStatus(msg)
            msg
        }.onFailure {
            viewModel.postStatus("Share failed: ${it.localizedMessage ?: "Unable to share file"}")
        }
    }

    override fun openExportFile(fileName: String, mimeType: String, bytes: ByteArray): Result<String> {
        return runCatching {
            check(bytes.isNotEmpty()) { "Export file is empty" }
            val exportFile = writeCacheExportFile(fileName, bytes)
            val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", exportFile)
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(viewIntent)
            val msg = "Opened ${exportFile.name}"
            viewModel.postStatus(msg)
            msg
        }.onFailure {
            val friendly = if (it is android.content.ActivityNotFoundException) {
                "No app installed to open $mimeType files. Use Save or Share instead."
            } else {
                "Open failed: ${it.localizedMessage ?: "Unable to open file"}"
            }
            viewModel.postStatus(friendly)
        }
    }

    private fun writeCacheExportFile(fileName: String, bytes: ByteArray): File {
        val ext = fileName.substringAfterLast('.', "bin").ifBlank { "bin" }
        val safeName = sanitizeExportFileName(fileName, ext)
        val dir = File(activity.cacheDir, "exports").apply { mkdirs() }
        val out = File(dir, safeName)
        FileOutputStream(out).use {
            it.write(bytes)
            it.flush()
        }
        return out
    }

    private fun sanitizeExportFileName(raw: String, fallbackExt: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.', '_')
            .ifBlank { "tracmio_export.$fallbackExt" }
        return if (cleaned.contains('.')) cleaned else "$cleaned.$fallbackExt"
    }

    override fun importCsv() {
        onLaunchOpenDoc(arrayOf("text/csv", "text/comma-separated-values", "*/*")) { uri ->
            activity.lifecycleScope.launch(Dispatchers.IO) {
                val text = runCatching {
                    activity.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (!text.isNullOrBlank()) {
                    viewModel.importCsvText(text)
                } else {
                    viewModel.postStatus("Selected CSV file is empty")
                }
            }
        }
    }

    override fun printReceipt(tx: TransactionEntity, accountName: String) {
        val curr = viewModel.settingsFlow.value.currencySymbol
        val result = NativeStatementPdf.buildReceiptPdfResult(tx, accountName, curr)
        dispatchPdfPrint("Tracmio Receipt #${tx.id}", result)
    }

    override fun printStatement(accounts: List<AccountEntity>, transactions: List<TransactionEntity>) {
        val curr = viewModel.settingsFlow.value.currencySymbol
        val result = NativeStatementPdf.buildStatementPdfResult(accounts, transactions, curr)
        dispatchPdfPrint("Tracmio Ledger Statement", result)
    }

    override fun printCustomReport(jobName: String, title: String, lines: List<Pair<String, Boolean>>) {
        val result = NativeStatementPdf.buildCustomReportPdfResult(title, lines)
        dispatchPdfPrint(jobName, result)
    }

    private fun dispatchPdfPrint(jobName: String, pdfResult: NativeStatementPdf.PdfRenderResult) {
        val pm = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pdfResult.pageCount.coerceAtLeast(1))
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                runCatching {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        out.write(pdfResult.bytes)
                        out.flush()
                    }
                }.onSuccess {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure {
                    callback.onWriteFailed(it.localizedMessage)
                }
            }
        }
        pm.print(jobName, adapter, null)
    }

    override fun copyToClipboard(text: String) {
        val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("Tracmio", text))
        viewModel.postStatus("Copied to clipboard")
    }

    override fun readClipboardText(): String? {
        val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        return cm.primaryClip?.getItemAt(0)?.text?.toString()
    }

    override fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onRequestPermission(Manifest.permission.POST_NOTIFICATIONS) { granted ->
                viewModel.postStatus(if (granted) "Offline reminder alerts enabled" else "Notification permission denied")
            }
        }
    }

    override fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    override fun getDeviceSecurityCapability(): DeviceSecurityCapability {
        val bm = BiometricManager.from(activity)
        val res = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        return when (res) {
            BiometricManager.BIOMETRIC_SUCCESS -> DeviceSecurityCapability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> DeviceSecurityCapability.UNAVAILABLE
            else -> DeviceSecurityCapability.NONE
        }
    }

    override fun authenticateBiometric(onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onFailure(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    onFailure("Biometric verification failed")
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Tracmio Vault")
            .setSubtitle("Verify biometric or device credential")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
        prompt.authenticate(info)
    }

    override fun authenticateDeviceCredential(onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        authenticateBiometric(onSuccess, onFailure)
    }

    override fun scheduleDailyReminder(enabled: Boolean, hour: Int, minute: Int, userName: String) {
        if (enabled) {
            TracmioReminderScheduler.scheduleDailyReminder(activity, hour, minute, userName)
        } else {
            TracmioReminderScheduler.cancelDailyReminder(activity)
        }
    }

    override fun dispatchTestReminder() {
        val intent = Intent(activity, DailyReminderReceiver::class.java).apply {
            putExtra("user_name", viewModel.settingsFlow.value.userName)
        }
        DailyReminderReceiver().onReceive(activity, intent)
    }

    override fun scheduleCalendarEventReminder(title: String, message: String, triggerAtMillis: Long, eventId: String) {
        TracmioReminderScheduler.scheduleEventReminder(activity, title, message, triggerAtMillis, eventId)
    }

    override fun scheduleMonthlyBackupReminder(enabled: Boolean, dayOfMonth: Int, hour: Int, minute: Int) {
        TracmioReminderScheduler.scheduleMonthlyBackupReminder(activity, enabled, dayOfMonth, hour, minute)
    }

    companion object {
        private const val MAX_IMAGE_IMPORT_BYTES = 10L * 1024L * 1024L
    }
}
