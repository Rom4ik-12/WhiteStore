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

    @Test
    fun testSpoofVpnPatchAndRootDetection(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val pm = context.packageManager

        // 1. Verify RootInstaller detects Magisk cleanly without hanging
        val rootInstalled = com.whitestore.data.installer.RootInstaller.isRootManagerInstalled(context)
        val rootManager = com.whitestore.data.installer.RootInstaller.detectRootManager(context)
        val rootAccess = com.whitestore.data.installer.RootInstaller.hasRootAccess()
        println("WHITESTORE_ROOT: installed=$rootInstalled manager=${rootManager.displayName} access=$rootAccess")
        assertTrue("Expected root manager detected on this device", rootInstalled)

        // 2. Patch a real installed APK with spoofVpn = true (and telemetry)
        val targetPkg = listOf("com.pinterest", "ru.ozon.fintech.finance", "com.yandex.iot")
            .firstOrNull { pkg -> runCatching { pm.getApplicationInfo(pkg, 0) }.isSuccess }
        assertTrue("Expected a test target app installed on device", targetPkg != null)

        val appInfo = pm.getApplicationInfo(targetPkg!!, 0)
        val inputApk = File(appInfo.publicSourceDir ?: appInfo.sourceDir)
        val scan = DexTelemetryScanner.scanApk(inputApk)
        val outApk = File(context.cacheDir, "${targetPkg}_vpn_spoof_test.apk")

        val t0 = System.currentTimeMillis()
        val result = ApkTelemetryPatcher.patchApk(
            context = context,
            inputApk = inputApk,
            outputApk = outApk,
            selectedSdks = scan.detectedSdks,
            spoofVpn = true
        )
        val elapsedMs = System.currentTimeMillis() - t0
        println("WHITESTORE_VPN_PATCH: pkg=$targetPkg success=${result.success} stubbed=${result.stubbedMethodsCount} vpnCalls=${result.vpnSpoofCallsCount} dex=${result.patchedDexCount} ms=$elapsedMs err=${result.errorMessage}")
        assertTrue("VPN spoof patch failed: ${result.errorMessage}", result.success)
        assertTrue("Expected vpnSpoofed == true", result.vpnSpoofed)
        assertTrue("Expected patched APK exists", outApk.exists() && outApk.length() > 0)

        // 3. Verify Android PackageManager can parse the patched APK & signature
        val pkgInfo = pm.getPackageArchiveInfo(outApk.absolutePath, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
        assertTrue("Patched APK must be parseable by PackageManager", pkgInfo != null)
        assertTrue("Patched APK packageName must match", pkgInfo!!.packageName == targetPkg)
        assertTrue("Patched APK must have valid signing info", pkgInfo.signingInfo != null)

        // 4. Verify VpnSpoof class is present in classes.dex and marker contains spoof_vpn=true
        java.util.zip.ZipFile(outApk).use { zip ->
            val marker = zip.getInputStream(zip.getEntry(DexTelemetryScanner.PATCH_MARKER_ENTRY))
                .bufferedReader().readText()
            println("WHITESTORE_MARKER: ${marker.replace("\n", " | ")}")
            assertTrue("Marker should contain spoof_vpn=true", marker.contains("spoof_vpn=true"))

            val classesDex = zip.getInputStream(zip.getEntry("classes.dex")).use { it.readBytes() }
            val hasVpnSpoofClass = String(classesDex, Charsets.ISO_8859_1).contains("Lwhitestore/patch/VpnSpoof;")
            println("WHITESTORE_VPN_CLASS_IN_DEX: $hasVpnSpoofClass")
            assertTrue("classes.dex must contain Lwhitestore/patch/VpnSpoof;", hasVpnSpoofClass)
        }

        // 5. Verify Dalvik bytecode of classes.dex loads cleanly with dexlib2 (no corruption)
        java.util.zip.ZipFile(outApk).use { zip ->
            val classesDex = zip.getInputStream(zip.getEntry("classes.dex")).use { it.readBytes() }
            val dex = com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile.fromInputStream(
                com.android.tools.smali.dexlib2.Opcodes.forApi(34),
                classesDex.inputStream().buffered()
            )
            val spoofClass = dex.classes.firstOrNull { it.type == "Lwhitestore/patch/VpnSpoof;" }
            assertTrue("VpnSpoof class must be valid in DexBackedDexFile", spoofClass != null)
            val methodNames = spoofClass!!.methods.map { it.name }.toSet()
            println("WHITESTORE_VPN_METHODS: $methodNames")
            assertTrue("Missing hasTransport", "hasTransport" in methodNames)
            assertTrue("Missing getNetworkType", "getNetworkType" in methodNames)
            assertTrue("Missing getNetworkInfo", "getNetworkInfo" in methodNames)
        }

        outApk.delete()
    }
}
