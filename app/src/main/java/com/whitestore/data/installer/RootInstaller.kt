package com.whitestore.data.installer

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

data class RootOpResult(
    val success: Boolean,
    val message: String
)

enum class RootManager(val displayName: String, val packageName: String?) {
    KERNELSU_NEXT("KernelSU-Next", "com.rifsxd.ksunext"),
    KERNELSU("KernelSU", "me.weishu.kernelsu"),
    MAGISK("Magisk", "com.topjohnwu.magisk"),
    APATCH("APatch", "me.bmax.apatch"),
    GENERIC("Root (su)", null)
}

object RootInstaller {
    private const val TAG = "RootInstaller"

    private val SU_CANDIDATES = listOf(
        "su",
        "/system/bin/su",
        "/system/xbin/su",
        "/system_ext/bin/su",
        "/sbin/su",
        "/debug_ramdisk/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/ap/bin/su"
    )

    private fun findSuBinary(): String? {
        for (path in SU_CANDIDATES) {
            if (path == "su") continue
            try {
                if (File(path).exists()) return path
            } catch (_: Throwable) {}
        }
        return try {
            val proc = ProcessBuilder("which", "su").redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText().trim()
            if (proc.waitFor() == 0 && out.isNotBlank()) out.lines().first().trim() else "su"
        } catch (_: Throwable) {
            "su"
        }
    }

    fun isRootManagerInstalled(context: Context): Boolean {
        val pm = context.packageManager
        for (manager in RootManager.entries) {
            val pkg = manager.packageName ?: continue
            try {
                pm.getPackageInfo(pkg, 0)
                return true
            } catch (_: Throwable) {}
        }
        return SU_CANDIDATES.any { it != "su" && runCatching { File(it).exists() }.getOrDefault(false) }
    }

    fun detectRootManager(context: Context): RootManager {
        val pm = context.packageManager
        for (manager in RootManager.entries) {
            val pkg = manager.packageName ?: continue
            try {
                pm.getPackageInfo(pkg, 0)
                return manager
            } catch (_: Throwable) {}
        }
        return RootManager.GENERIC
    }

    suspend fun hasRootAccess(): Boolean = withContext(Dispatchers.IO) {
        try {
            val su = findSuBinary() ?: "su"
            val proc = ProcessBuilder(su, "-c", "id")
                .redirectErrorStream(true)
                .start()
            val output = proc.inputStream.bufferedReader().readText().trim()
            val exitCode = proc.waitFor()
            Log.d(TAG, "Root check exit=$exitCode out=$output")
            exitCode == 0 && output.contains("uid=0")
        } catch (e: Throwable) {
            Log.w(TAG, "Root check failed: ${e.message}")
            false
        }
    }

    suspend fun installApkSilently(apkFile: File): RootOpResult = withContext(Dispatchers.IO) {
        if (!apkFile.exists() || !apkFile.canRead()) {
            return@withContext RootOpResult(false, "APK файл недоступен")
        }

        try {
            val su = findSuBinary() ?: "su"
            val size = apkFile.length()
            val process = ProcessBuilder(su, "-c", "pm install -r -d -S $size").start()

            FileInputStream(apkFile).use { fis ->
                process.outputStream.use { os ->
                    val buf = ByteArray(16384)
                    var len: Int
                    while (fis.read(buf).also { len = it } != -1) {
                        os.write(buf, 0, len)
                    }
                    os.flush()
                }
            }

            val stdout = process.inputStream.bufferedReader().readText().trim()
            val stderr = process.errorStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()

            Log.d(TAG, "root pm install exit=$exitCode out=$stdout err=$stderr")
            if (exitCode == 0 && stdout.contains("Success", ignoreCase = true)) {
                RootOpResult(true, "Установлено через Root")
            } else {
                val err = (stderr.ifBlank { stdout }).ifBlank { "Код ошибки $exitCode" }
                RootOpResult(false, err)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "installApkSilently failed", e)
            RootOpResult(false, e.localizedMessage ?: "Ошибка установки через Root")
        }
    }

    suspend fun uninstallPackageSilently(packageName: String, keepData: Boolean = false): RootOpResult =
        withContext(Dispatchers.IO) {
            try {
                val su = findSuBinary() ?: "su"
                val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._]"), "")
                val cmd = if (keepData) "pm uninstall -k $safePkg" else "pm uninstall $safePkg"
                val process = ProcessBuilder(su, "-c", cmd).start()

                val stdout = process.inputStream.bufferedReader().readText().trim()
                val stderr = process.errorStream.bufferedReader().readText().trim()
                val exitCode = process.waitFor()

                Log.d(TAG, "root pm uninstall $safePkg exit=$exitCode out=$stdout err=$stderr")
                if (exitCode == 0 && stdout.contains("Success", ignoreCase = true)) {
                    RootOpResult(true, "Удалено через Root")
                } else {
                    val err = (stderr.ifBlank { stdout }).ifBlank { "Код ошибки $exitCode" }
                    RootOpResult(false, err)
                }
            } catch (e: Throwable) {
                Log.e(TAG, "uninstallPackageSilently failed", e)
                RootOpResult(false, e.localizedMessage ?: "Ошибка удаления через Root")
            }
        }
}
