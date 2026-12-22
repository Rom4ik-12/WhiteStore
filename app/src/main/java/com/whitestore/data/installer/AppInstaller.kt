package com.whitestore.data.installer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.whitestore.data.prefs.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

sealed class InstallState {
    object Idle : InstallState()
    object Resolving : InstallState() // Fetching direct download URL
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long = 0L
    ) : InstallState()
    data class Paused(val progress: Float, val downloadedBytes: Long, val totalBytes: Long) : InstallState()
    object Extracting : InstallState() // Unpacking APK from ZIP
    data class Patching(val stage: String, val progress: Float) : InstallState()
    object ReadyToInstall : InstallState()
    data class Error(val message: String) : InstallState()
}

class AppInstaller(
    private val context: Context,
    private val client: OkHttpClient
) {
    private val TAG = "AppInstaller"

    private val apkFileMap = java.util.concurrent.ConcurrentHashMap<String, File>()
    private val pendingInstallAfterUninstall = java.util.concurrent.ConcurrentHashMap<String, File>()
    private val activeCalls = java.util.concurrent.ConcurrentHashMap<String, okhttp3.Call>()
    private val cancelledPackages = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val pausedPackages = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private val _installState = MutableStateFlow<Map<String, InstallState>>(emptyMap())
    val installState: StateFlow<Map<String, InstallState>> = _installState.asStateFlow()

    // State flow notifying UI whenever any package changes (install/uninstall)
    private val _packageUpdateTrigger = MutableStateFlow<Long>(0)
    val packageUpdateTrigger: StateFlow<Long> = _packageUpdateTrigger.asStateFlow()

    @Volatile
    private var installedPackagesCache: Set<String> = emptySet()

    init {
        refreshInstalledPackages()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                refreshInstalledPackages()
                val installedPkg = intent?.data?.schemeSpecificPart
                if (installedPkg != null) {
                    // Reset install state back to Idle when app was added or replaced (updated)
                    updateState(installedPkg, InstallState.Idle)

                    // Optional automatic cleanup of the installed APK file
                    if (AppPreferences.deleteApkAfterInstall.value) {
                        apkFileMap.remove(installedPkg)?.let { file ->
                            if (file.exists()) file.delete()
                        }
                    }

                    if (intent.action == Intent.ACTION_PACKAGE_ADDED && AppPreferences.openAfterInstall.value) {
                        openApp(installedPkg)
                    }

                    if (intent.action == Intent.ACTION_PACKAGE_REMOVED &&
                        !intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
                    ) {
                        pendingInstallAfterUninstall.remove(installedPkg)?.let { pendingApk ->
                            if (pendingApk.exists()) {
                                promptInstall(pendingApk)
                            }
                        }
                    }
                }
                _packageUpdateTrigger.value = System.currentTimeMillis()
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
    }

    private fun refreshInstalledPackages() {
        try {
            val packages = context.packageManager.getInstalledApplications(0)
            installedPackagesCache = packages.map { it.packageName }.toSet()
        } catch (e: Exception) {
            Log.e(TAG, "Error refreshing installed packages cache", e)
        }
    }

    fun isAppInstalled(packageName: String): Boolean {
        if (installedPackagesCache.contains(packageName)) return true
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        } catch (e: Exception) {
            false
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    fun setResolving(packageName: String) {
        updateState(packageName, InstallState.Resolving)
    }

    fun pauseDownload(packageName: String) {
        Log.d(TAG, "Pausing download for $packageName")
        pausedPackages.add(packageName)
        val call = activeCalls.remove(packageName)
        call?.cancel()

        val currentState = _installState.value[packageName]
        if (currentState is InstallState.Downloading) {
            updateState(packageName, InstallState.Paused(currentState.progress, currentState.downloadedBytes, currentState.totalBytes))
        }
    }

    fun cancelDownload(packageName: String) {
        Log.d(TAG, "Cancelling download for $packageName")
        pausedPackages.remove(packageName)
        cancelledPackages.add(packageName)
        val call = activeCalls.remove(packageName)
        call?.cancel()

        apkFileMap.remove(packageName)
        updateState(packageName, InstallState.Idle)

        try {
            val apkDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "apks")
            val apkFile = File(apkDir, "$packageName.apk")
            val zipFile = File(apkDir, "$packageName.zip")
            if (apkFile.exists()) apkFile.delete()
            if (zipFile.exists()) zipFile.delete()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to clean up cancelled files", e)
        }
    }

    fun openAppDetailsSettings(packageName: String) {
        try {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            showToast("Не удалось открыть настройки приложения")
        }
    }

    suspend fun downloadAndInstall(
        packageName: String,
        downloadUrl: String,
        appName: String,
        saveOnly: Boolean = false,
        versionName: String? = null
    ) = withContext(Dispatchers.IO) {
        val apkDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "apks")
        if (!apkDir.exists()) apkDir.mkdirs()

        val isZip = downloadUrl.contains(".zip", ignoreCase = true)
        val downloadedFile = File(apkDir, if (isZip) "$packageName.zip" else "$packageName.apk")
        val currentFile = downloadedFile

        val existingBytes = if (downloadedFile.exists()) downloadedFile.length() else 0L

        updateState(packageName, InstallState.Downloading(0f, existingBytes, 0L))

        var currentCall: okhttp3.Call? = null

        try {
            Log.d(TAG, "Starting download for $appName ($packageName): $downloadUrl (existingBytes=$existingBytes, saveOnly=$saveOnly)")

            var request = if (existingBytes > 0L) {
                Request.Builder()
                    .url(downloadUrl)
                    .addHeader("Range", "bytes=$existingBytes-")
                    .build()
            } else {
                Request.Builder().url(downloadUrl).build()
            }

            var call = client.newCall(request)
            currentCall = call
            activeCalls[packageName] = call

            var response = call.execute()

            // If 416 Range Not Satisfiable, clear partial file and retry full download
            if (response.code == 416 && existingBytes > 0L) {
                response.close()
                if (downloadedFile.exists()) downloadedFile.delete()
                request = Request.Builder().url(downloadUrl).build()
                call = client.newCall(request)
                currentCall = call
                activeCalls[packageName] = call
                response = call.execute()
            }

            val isPartial = response.code == 206
            val body = response.body
            if (!response.isSuccessful || body == null) {
                if (call.isCanceled()) {
                    if (pausedPackages.remove(packageName)) {
                        val curState = _installState.value[packageName]
                        if (curState is InstallState.Downloading) {
                            updateState(packageName, InstallState.Paused(curState.progress, curState.downloadedBytes, curState.totalBytes))
                        }
                    } else {
                        updateState(packageName, InstallState.Idle)
                    }
                    return@withContext
                }
                val errorMsg = "Ошибка скачивания: HTTP ${response.code}"
                Log.e(TAG, errorMsg)
                updateState(packageName, InstallState.Error(errorMsg))
                showToast("Не удалось скачать: HTTP ${response.code}")
                return@withContext
            }

            val serverLength = body.contentLength()
            val totalBytes = if (isPartial) {
                if (serverLength > 0) existingBytes + serverLength else 0L
            } else {
                serverLength
            }

            var totalRead: Long = if (isPartial) existingBytes else 0L

            val outputStream = if (isPartial) {
                FileOutputStream(downloadedFile, true)
            } else {
                if (downloadedFile.exists()) downloadedFile.delete()
                FileOutputStream(downloadedFile, false)
            }

            val inputStream: InputStream = body.byteStream()
            val buffer = ByteArray(8192)
            var bytesRead: Int
            var lastUpdateMs = 0L

            var speedLimitBytesPerSec = AppPreferences.downloadSpeedLimitKb.value * 1024L
            var windowStartMs = System.currentTimeMillis()
            var windowBytesRead = 0L

            var speedBytesPerSec = 0L
            var speedWindowStartMs = System.currentTimeMillis()
            var speedWindowBytes = 0L

            val initialProgress = if (totalBytes > 0) (totalRead.toFloat() / totalBytes) else 0f
            updateState(packageName, InstallState.Downloading(initialProgress, totalRead, totalBytes, 0L))

            try {
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    if (pausedPackages.contains(packageName) || cancelledPackages.contains(packageName) || call.isCanceled()) {
                        break
                    }
                    outputStream.write(buffer, 0, bytesRead)
                    totalRead += bytesRead
                    windowBytesRead += bytesRead
                    speedWindowBytes += bytesRead

                    val now = System.currentTimeMillis()

                    // Compute live download speed every 500ms
                    val speedElapsed = now - speedWindowStartMs
                    if (speedElapsed >= 500) {
                        val currentSpeed = (speedWindowBytes * 1000L) / speedElapsed
                        speedBytesPerSec = if (speedBytesPerSec == 0L) currentSpeed else (speedBytesPerSec * 7 + currentSpeed * 3) / 10
                        speedWindowStartMs = now
                        speedWindowBytes = 0L
                    }

                    // Rate limiting throttler
                    if (speedLimitBytesPerSec > 0) {
                        val elapsedMs = now - windowStartMs
                        val expectedMs = (windowBytesRead * 1000L) / speedLimitBytesPerSec
                        if (expectedMs > elapsedMs) {
                            val sleepMs = expectedMs - elapsedMs
                            if (sleepMs > 0) {
                                try {
                                    Thread.sleep(sleepMs.coerceAtMost(500L))
                                } catch (e: InterruptedException) {
                                    // proceed
                                }
                            }
                        }
                        if (elapsedMs >= 1000L) {
                            windowStartMs = System.currentTimeMillis()
                            windowBytesRead = 0L
                            // Dynamic recheck in case preference changed mid-download
                            speedLimitBytesPerSec = AppPreferences.downloadSpeedLimitKb.value * 1024L
                        }
                    }

                    if (now - lastUpdateMs > 100 || (totalBytes > 0 && totalRead == totalBytes)) {
                        val progress = if (totalBytes > 0) (totalRead.toFloat() / totalBytes) else 0f
                        updateState(packageName, InstallState.Downloading(progress, totalRead, totalBytes, speedBytesPerSec))
                        lastUpdateMs = now
                    }
                }
            } finally {
                try { outputStream.flush() } catch (ignored: Exception) {}
                try { outputStream.close() } catch (ignored: Exception) {}
                try { inputStream.close() } catch (ignored: Exception) {}
                try { response.close() } catch (ignored: Exception) {}
            }

            if (pausedPackages.remove(packageName)) {
                Log.d(TAG, "Download paused for $packageName, saved ${downloadedFile.length()} bytes")
                val progress = if (totalBytes > 0) (totalRead.toFloat() / totalBytes) else 0f
                updateState(packageName, InstallState.Paused(progress, totalRead, totalBytes))
                return@withContext
            }

            if (cancelledPackages.remove(packageName) || call.isCanceled()) {
                Log.d(TAG, "Download cancelled before extraction/install for $packageName")
                try {
                    if (downloadedFile.exists()) downloadedFile.delete()
                } catch (ignored: Exception) {}
                updateState(packageName, InstallState.Idle)
                return@withContext
            }

            var targetApkFile = if (isZip) {
                updateState(packageName, InstallState.Extracting)
                val extracted = extractApkFromZip(downloadedFile, apkDir, packageName)
                // Remove the zip archive immediately to free up device cache space
                try {
                    if (downloadedFile.exists()) {
                        downloadedFile.delete()
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to delete zip after extraction", e)
                }
                extracted ?: downloadedFile
            } else {
                downloadedFile
            }

            if (AppPreferences.autoPatchOnInstall.value) {
                val scan = com.whitestore.data.patcher.DexTelemetryScanner.scanApk(targetApkFile)
                val selectedSdks = AppPreferences.getSelectedTelemetrySdks()
                val sdksToPatch = scan.detectedSdks.intersect(selectedSdks)
                val wantSpoofVpn = AppPreferences.spoofVpnByDefault.value
                if (!scan.isPatchedByWhiteStore && (sdksToPatch.isNotEmpty() || wantSpoofVpn)) {
                    val patchedFile = File(apkDir, "${packageName}_patched.apk")
                    updateState(packageName, InstallState.Patching("Патчинг APK...", 0.05f))
                    val result = com.whitestore.data.patcher.ApkTelemetryPatcher.patchApk(
                        context = context,
                        inputApk = targetApkFile,
                        outputApk = patchedFile,
                        selectedSdks = sdksToPatch,
                        spoofVpn = wantSpoofVpn,
                        onProgress = { p ->
                            updateState(packageName, InstallState.Patching(p.stage, p.progress))
                        }
                    )
                    if (result.success && result.outputApk != null) {
                        if (targetApkFile.exists() && targetApkFile != result.outputApk) {
                            targetApkFile.delete()
                        }
                        targetApkFile = result.outputApk
                    } else {
                        Log.w(TAG, "Auto-patch failed, falling back to original APK: ${result.errorMessage}")
                    }
                }
            }

            apkFileMap[packageName] = targetApkFile

            if (saveOnly) {
                // Save directly to user device's Downloads directory
                val verSuffix = if (!versionName.isNullOrBlank()) "_$versionName" else ""
                val savedFile = com.whitestore.util.StorageManager.saveApkToDownloads(
                    context,
                    targetApkFile,
                    "${appName}${verSuffix}.apk"
                )
                updateState(packageName, InstallState.Idle)
                if (savedFile != null) {
                    showToast("APK сохранён в Загрузки:\n${savedFile.name}")
                } else {
                    showToast("APK сохранён в хранилище приложения")
                }
            } else {
                updateState(packageName, InstallState.ReadyToInstall)
                promptInstall(targetApkFile)
            }

            // Check if storage cache limit is exceeded and prune oldest if necessary, protecting targetApkFile
            com.whitestore.util.StorageManager.pruneApksIfNeeded(context, excludeFile = targetApkFile)
        } catch (e: Exception) {
            if (pausedPackages.remove(packageName)) {
                Log.d(TAG, "Caught exception on pause for $packageName: ${e.message}")
                val curState = _installState.value[packageName]
                if (curState is InstallState.Downloading) {
                    updateState(packageName, InstallState.Paused(curState.progress, curState.downloadedBytes, curState.totalBytes))
                } else if (curState !is InstallState.Paused) {
                    val curLength = currentFile?.length() ?: 0L
                    updateState(packageName, InstallState.Paused(0f, curLength, 0L))
                }
                return@withContext
            }

            val isCancelled = currentCall?.isCanceled() == true ||
                cancelledPackages.remove(packageName) ||
                e is java.util.concurrent.CancellationException ||
                e is kotlinx.coroutines.CancellationException ||
                (e is java.io.IOException && (e.message?.contains("cancel", ignoreCase = true) == true || e.message?.contains("closed", ignoreCase = true) == true))

            if (isCancelled) {
                Log.d(TAG, "Download cleanly cancelled for $packageName")
                try {
                    if (currentFile?.exists() == true) currentFile?.delete()
                } catch (ignored: Exception) {}
                updateState(packageName, InstallState.Idle)
                return@withContext
            }
            Log.e(TAG, "Download error", e)
            val msg = e.localizedMessage ?: "Ошибка скачивания"
            updateState(packageName, InstallState.Error(msg))
            showToast("Ошибка: $msg")
        } finally {
            activeCalls.remove(packageName)
            cancelledPackages.remove(packageName)
            pausedPackages.remove(packageName)
        }
    }

    private fun extractApkFromZip(zipFile: File, outputDir: File, packageName: String): File? {
        try {
            val extractedApk = File(outputDir, "$packageName.apk")
            if (extractedApk.exists()) extractedApk.delete()

            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                        FileOutputStream(extractedApk).use { fos ->
                            val buf = ByteArray(8192)
                            var len: Int
                            while (zis.read(buf).also { len = it } > 0) {
                                fos.write(buf, 0, len)
                            }
                            fos.flush()
                        }
                        return extractedApk
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract APK from zip", e)
        }
        return null
    }

    fun getApkFile(packageName: String): File? {
        val file = apkFileMap[packageName]
        if (file != null && file.exists()) return file
        val apkDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "apks")
        val fallback = File(apkDir, "$packageName.apk")
        return if (fallback.exists()) fallback else null
    }

    fun installDownloadedApk(packageName: String) {
        val apkFile = apkFileMap[packageName]
        if (apkFile != null && apkFile.exists()) {
            promptInstall(apkFile)
        }
    }

    suspend fun patchLocalApkAndInstall(
        packageName: String,
        sourceApk: File,
        selectedSdks: Set<com.whitestore.data.patcher.TelemetrySdk>,
        spoofVpn: Boolean = false,
        isAlreadyPatchedByWhiteStore: Boolean = false,
        onProgress: (com.whitestore.data.patcher.PatchProgress) -> Unit = {}
    ): com.whitestore.data.patcher.PatchResult {
        val apkDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "apks")
        if (!apkDir.exists()) apkDir.mkdirs()
        val outApk = File(apkDir, "${packageName}_patched.apk")

        // If the original APK was already uninstalled and we have a freshly patched output APK, install it directly
        if ((!sourceApk.exists() || !sourceApk.canRead()) && outApk.exists() && outApk.canRead()) {
            apkFileMap[packageName] = outApk
            updateState(packageName, InstallState.ReadyToInstall)
            promptInstall(outApk)
            return com.whitestore.data.patcher.PatchResult(
                success = true,
                outputApk = outApk,
                patchedSdks = selectedSdks,
                vpnSpoofed = spoofVpn
            )
        }

        updateState(packageName, InstallState.Patching("Подготовка...", 0.02f))
        val result = com.whitestore.data.patcher.ApkTelemetryPatcher.patchApk(
            context = context,
            inputApk = sourceApk,
            outputApk = outApk,
            selectedSdks = selectedSdks,
            spoofVpn = spoofVpn,
            onProgress = { p ->
                val scaled = p.progress * 0.88f
                val scaledProgress = com.whitestore.data.patcher.PatchProgress(p.stage, scaled)
                updateState(packageName, InstallState.Patching(scaledProgress.stage, scaledProgress.progress))
                onProgress(scaledProgress)
            }
        )
        if (result.success && result.outputApk != null) {
            apkFileMap[packageName] = result.outputApk
            val needUninstallFirst = isAppInstalled(packageName) && !isAlreadyPatchedByWhiteStore

            if (AppPreferences.useRootInstaller.value && RootInstaller.hasRootAccess()) {
                if (needUninstallFirst) {
                    val pUninst = com.whitestore.data.patcher.PatchProgress("Удаление оригинала через Root...", 0.90f)
                    updateState(packageName, InstallState.Patching(pUninst.stage, pUninst.progress))
                    onProgress(pUninst)
                    val uninstRes = RootInstaller.uninstallPackageSilently(packageName, keepData = false)
                    if (!uninstRes.success) {
                        updateState(packageName, InstallState.Idle)
                        return result.copy(success = false, errorMessage = "Не удалось удалить оригинал через Root: ${uninstRes.message}")
                    }
                }
                val pInst = com.whitestore.data.patcher.PatchProgress("Тихая установка через Root...", 0.95f)
                updateState(packageName, InstallState.Patching(pInst.stage, pInst.progress))
                onProgress(pInst)
                val instRes = RootInstaller.installApkSilently(result.outputApk)
                updateState(packageName, InstallState.Idle)
                if (!instRes.success) {
                    return result.copy(success = false, errorMessage = "Ошибка установки через Root: ${instRes.message}")
                }
                onProgress(com.whitestore.data.patcher.PatchProgress("Установлено через Root!", 1.0f))
                showToast("Установлено через Root")
            } else if (AppPreferences.useShizukuInstaller.value && ShizukuInstaller.hasShizukuPermission()) {
                if (needUninstallFirst) {
                    val pUninst = com.whitestore.data.patcher.PatchProgress("Удаление оригинала через Shizuku...", 0.90f)
                    updateState(packageName, InstallState.Patching(pUninst.stage, pUninst.progress))
                    onProgress(pUninst)
                    val uninstRes = ShizukuInstaller.uninstallPackageSilently(packageName, keepData = false)
                    if (!uninstRes.success) {
                        updateState(packageName, InstallState.Idle)
                        return result.copy(success = false, errorMessage = "Не удалось удалить оригинал через Shizuku: ${uninstRes.message}")
                    }
                }
                val pInst = com.whitestore.data.patcher.PatchProgress("Тихая установка через Shizuku...", 0.95f)
                updateState(packageName, InstallState.Patching(pInst.stage, pInst.progress))
                onProgress(pInst)
                val instRes = ShizukuInstaller.installApkSilently(result.outputApk)
                updateState(packageName, InstallState.Idle)
                if (!instRes.success) {
                    return result.copy(success = false, errorMessage = "Ошибка установки через Shizuku: ${instRes.message}")
                }
                onProgress(com.whitestore.data.patcher.PatchProgress("Установлено через Shizuku!", 1.0f))
                showToast("Установлено через Shizuku")
            } else if (needUninstallFirst) {
                onProgress(com.whitestore.data.patcher.PatchProgress("Удаление оригинала перед установкой...", 0.95f))
                pendingInstallAfterUninstall[packageName] = result.outputApk
                updateState(packageName, InstallState.ReadyToInstall)
                uninstallApp(packageName)
            } else {
                onProgress(com.whitestore.data.patcher.PatchProgress("Готово к установке", 1.0f))
                updateState(packageName, InstallState.ReadyToInstall)
                promptInstall(result.outputApk)
            }
        } else {
            updateState(packageName, InstallState.Idle)
        }
        return result
    }

    fun promptInstall(apkFile: File) {
        if (AppPreferences.useRootInstaller.value) {
            CoroutineScope(Dispatchers.IO).launch {
                if (RootInstaller.hasRootAccess()) {
                    val res = RootInstaller.installApkSilently(apkFile)
                    if (res.success) {
                        showToast("Установлено через Root")
                        return@launch
                    } else {
                        Log.w(TAG, "Root silent install failed (${res.message}), falling back")
                    }
                }
                if (AppPreferences.useShizukuInstaller.value && ShizukuInstaller.hasShizukuPermission()) {
                    val res = ShizukuInstaller.installApkSilently(apkFile)
                    if (res.success) {
                        showToast("Установлено через Shizuku")
                        return@launch
                    } else {
                        Log.w(TAG, "Shizuku silent install failed (${res.message}), falling back to system installer")
                    }
                }
                launchSystemInstaller(apkFile)
            }
            return
        }
        if (AppPreferences.useShizukuInstaller.value && ShizukuInstaller.hasShizukuPermission()) {
            CoroutineScope(Dispatchers.IO).launch {
                val res = ShizukuInstaller.installApkSilently(apkFile)
                if (res.success) {
                    showToast("Установлено через Shizuku")
                } else {
                    Log.w(TAG, "Shizuku silent install failed (${res.message}), falling back to system installer")
                    launchSystemInstaller(apkFile)
                }
            }
            return
        }
        launchSystemInstaller(apkFile)
    }

    private fun launchSystemInstaller(apkFile: File) {
        try {
            if (!canRequestPackageInstalls()) {
                showToast("Разрешите установку неизвестных приложений для WhiteStore")
                openInstallPermissionSettings()
                return
            }

            val contentUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "promptInstall error", e)
            showToast("Ошибка запуска установщика: ${e.message}")
        }
    }

    fun openApp(packageName: String) {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } else {
                showToast("Не удалось открыть приложение")
            }
        } catch (e: Exception) {
            Log.e(TAG, "openApp error", e)
        }
    }

    fun uninstallApp(packageName: String) {
        if (AppPreferences.useRootInstaller.value) {
            CoroutineScope(Dispatchers.IO).launch {
                if (RootInstaller.hasRootAccess()) {
                    val res = RootInstaller.uninstallPackageSilently(packageName, keepData = false)
                    if (res.success) {
                        showToast("Удалено через Root")
                        return@launch
                    } else {
                        Log.w(TAG, "Root silent uninstall failed (${res.message}), falling back")
                    }
                }
                if (AppPreferences.useShizukuInstaller.value && ShizukuInstaller.hasShizukuPermission()) {
                    val res = ShizukuInstaller.uninstallPackageSilently(packageName, keepData = false)
                    if (res.success) {
                        showToast("Удалено через Shizuku")
                        return@launch
                    } else {
                        Log.w(TAG, "Shizuku silent uninstall failed (${res.message}), falling back to system uninstaller")
                    }
                }
                launchSystemUninstaller(packageName)
            }
            return
        }
        if (AppPreferences.useShizukuInstaller.value && ShizukuInstaller.hasShizukuPermission()) {
            CoroutineScope(Dispatchers.IO).launch {
                val res = ShizukuInstaller.uninstallPackageSilently(packageName, keepData = false)
                if (res.success) {
                    showToast("Удалено через Shizuku")
                } else {
                    Log.w(TAG, "Shizuku silent uninstall failed (${res.message}), falling back to system uninstaller")
                    launchSystemUninstaller(packageName)
                }
            }
            return
        }
        launchSystemUninstaller(packageName)
    }

    private fun launchSystemUninstaller(packageName: String) {
        try {
            Log.d(TAG, "Initiating uninstallation for $packageName")
            // Try ACTION_UNINSTALL_PACKAGE first (standard uninstaller prompt)
            val uninstallIntent = Intent(Intent.ACTION_UNINSTALL_PACKAGE).apply {
                data = Uri.fromParts("package", packageName, null)
                putExtra(Intent.EXTRA_RETURN_RESULT, false)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (uninstallIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(uninstallIntent)
                return
            }

            // Fallback to ACTION_DELETE
            val deleteIntent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(deleteIntent)
        } catch (e: Exception) {
            Log.e(TAG, "uninstallApp error, fallback to application settings", e)
            try {
                // Secondary fallback: open App Info in Settings where user can click Uninstall
                val settingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(settingsIntent)
            } catch (e2: Exception) {
                showToast("Не удалось запустить удаление: ${e.message}")
            }
        }
    }

    fun updateState(packageName: String, state: InstallState) {
        val current = _installState.value.toMutableMap()
        current[packageName] = state
        _installState.value = current
    }

    private fun showToast(text: String) {
        kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }
}
