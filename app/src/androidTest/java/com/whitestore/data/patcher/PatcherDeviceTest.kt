package com.whitestore.data.patcher

import android.content.pm.ApplicationInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PatcherDeviceTest {

    @Test
    fun scanAllInstalledUserAppsAndPatchOne() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager
        val packages = pm.getInstalledApplications(0)

        var scannedCount = 0
        var withTelemetryCount = 0
        var candidateToPatch: Pair<String, File>? = null
        var candidateSdks: Set<TelemetrySdk> = emptySet()

        for (appInfo in packages) {
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem || appInfo.packageName == context.packageName) continue
            val src = appInfo.publicSourceDir ?: appInfo.sourceDir ?: continue
            val apk = File(src)
            if (!apk.exists() || !apk.canRead()) continue

            scannedCount++
            val scan = DexTelemetryScanner.scanApk(apk)
            println("WHITESTORE_SCAN: ${appInfo.packageName} -> sdks=${scan.detectedSdks.map { it.id }} dex=${scan.dexCount} timeMs=${scan.scanTimeMs}")
            if (scan.detectedSdks.isNotEmpty()) {
                withTelemetryCount++
                // Prefer a real app with rich telemetry (e.g. ozon/pinterest/vk) under 150 MB
                val isPreferred = appInfo.packageName == "ru.ozon.fintech.finance" ||
                    appInfo.packageName == "com.pinterest"
                if ((isPreferred || candidateToPatch == null) && apk.length() < 150L * 1024 * 1024) {
                    if (isPreferred || candidateSdks.size < scan.detectedSdks.size) {
                        candidateToPatch = appInfo.packageName to apk
                        candidateSdks = scan.detectedSdks
                    }
                }
            }
        }

        println("WHITESTORE_SCAN_SUMMARY: total=$scannedCount withTelemetry=$withTelemetryCount")
        assertTrue("Expected at least 1 installed user app", scannedCount > 0)

        if (candidateToPatch != null) {
            val (pkg, inputApk) = candidateToPatch
            val outApk = File(context.cacheDir, "${pkg}_test_patched.apk")
            val seenPcts = mutableListOf<Int>()
            val result = ApkTelemetryPatcher.patchApk(
                context = context,
                inputApk = inputApk,
                outputApk = outApk,
                selectedSdks = candidateSdks,
                onProgress = { p ->
                    val pct = (p.progress * 100).toInt()
                    if (seenPcts.isEmpty() || pct - seenPcts.last() >= 10 || pct == 100) {
                        seenPcts.add(pct)
                        println("WHITESTORE_PROGRESS: $pct% (${p.stage})")
                    }
                }
            )
            println("WHITESTORE_PATCH_RESULT: pkg=$pkg success=${result.success} stubbed=${result.stubbedMethodsCount} dex=${result.patchedDexCount} pctSteps=${seenPcts.size} err=${result.errorMessage}")
            assertTrue("Patching failed: ${result.errorMessage}", result.success)
            assertTrue("Expected stubbed methods > 0", result.stubbedMethodsCount > 0)
            assertTrue("Expected smooth progress updates (>3 steps)", seenPcts.size >= 4)
            assertTrue("Output APK missing", outApk.exists() && outApk.length() > 0)

            val rescan = DexTelemetryScanner.scanApk(outApk)
            assertTrue("Patched APK should have WhiteStore marker", rescan.isPatchedByWhiteStore)
            outApk.delete()
        }
    }
}
