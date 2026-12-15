package com.whitestore.data.installer

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.File
import java.io.FileInputStream

data class ShizukuOpResult(
    val success: Boolean,
    val message: String
)

object ShizukuInstaller {
    private const val TAG = "ShizukuInstaller"
    const val REQUEST_CODE_SHIZUKU = 9001

    fun isShizukuInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isShizukuAvailable(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
    }

    fun hasShizukuPermission(): Boolean {
        return try {
            if (!isShizukuAvailable()) return false
            if (Shizuku.isPreV11()) false
            else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    fun requestPermission() {
        try {
            if (isShizukuAvailable() && !Shizuku.isPreV11()) {
                Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "requestPermission failed: ${e.message}")
        }
    }

    suspend fun installApkSilently(apkFile: File): ShizukuOpResult = withContext(Dispatchers.IO) {
        if (!hasShizukuPermission()) {
            return@withContext ShizukuOpResult(false, "Нет доступа к Shizuku")
        }
        if (!apkFile.exists() || !apkFile.canRead()) {
            return@withContext ShizukuOpResult(false, "APK файл недоступен")
        }

        try {
            val size = apkFile.length()
            val process = newShizukuProcess(arrayOf("pm", "install", "-r", "-d", "-S", size.toString()))
                ?: return@withContext ShizukuOpResult(false, "Не удалось запустить процесс Shizuku")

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

            Log.d(TAG, "pm install exit=$exitCode out=$stdout err=$stderr")
            if (exitCode == 0 && stdout.contains("Success", ignoreCase = true)) {
                ShizukuOpResult(true, "Установлено через Shizuku")
            } else {
                val err = (stderr.ifBlank { stdout }).ifBlank { "Код ошибки $exitCode" }
                ShizukuOpResult(false, err)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "installApkSilently failed", e)
            ShizukuOpResult(false, e.localizedMessage ?: "Ошибка установки через Shizuku")
        }
    }

    suspend fun uninstallPackageSilently(packageName: String, keepData: Boolean = false): ShizukuOpResult =
        withContext(Dispatchers.IO) {
            if (!hasShizukuPermission()) {
                return@withContext ShizukuOpResult(false, "Нет доступа к Shizuku")
            }

            try {
                val cmd = if (keepData) {
                    arrayOf("pm", "uninstall", "-k", packageName)
                } else {
                    arrayOf("pm", "uninstall", packageName)
                }
                val process = newShizukuProcess(cmd)
                    ?: return@withContext ShizukuOpResult(false, "Не удалось запустить процесс Shizuku")

                val stdout = process.inputStream.bufferedReader().readText().trim()
                val stderr = process.errorStream.bufferedReader().readText().trim()
                val exitCode = process.waitFor()

                Log.d(TAG, "pm uninstall $packageName exit=$exitCode out=$stdout err=$stderr")
                if (exitCode == 0 && stdout.contains("Success", ignoreCase = true)) {
                    ShizukuOpResult(true, "Удалено через Shizuku")
                } else {
                    val err = (stderr.ifBlank { stdout }).ifBlank { "Код ошибки $exitCode" }
                    ShizukuOpResult(false, err)
                }
            } catch (e: Throwable) {
                Log.e(TAG, "uninstallPackageSilently failed", e)
                ShizukuOpResult(false, e.localizedMessage ?: "Ошибка удаления через Shizuku")
            }
        }

    private fun newShizukuProcess(cmd: Array<String>): Process? {
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            method.invoke(null, cmd, null, null) as? Process
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to invoke Shizuku.newProcess", e)
            null
        }
    }
}
