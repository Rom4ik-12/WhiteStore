package com.whitestore.data.patcher

import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.io.File
import java.io.FileInputStream

class BatchPatchTest {

    @Test
    fun patchAllDownloadedTestApks() = runBlocking {
        val rawDir = File("/tmp/whitestore_test_apks/raw")
        val outDir = File("/tmp/whitestore_test_apks/patched")
        if (!rawDir.exists()) return@runBlocking
        outDir.mkdirs()

        val ksFile = File("src/main/assets/patcher_key.p12")
        val reportFile = File("/tmp/whitestore_test_apks/patch_report.tsv")
        val lines = mutableListOf<String>()

        val apks = rawDir.listFiles { f -> f.extension.equals("apk", ignoreCase = true) }?.sortedBy { it.name } ?: emptyList()
        for (apk in apks) {
            val pkg = apk.nameWithoutExtension
            val scan = DexTelemetryScanner.scanApk(apk)
            if (scan.detectedSdks.isEmpty()) {
                lines.add("$pkg\tNO_TELEMETRY\t0\t0\t0\t-")
                continue
            }
            val outApk = File(outDir, "${pkg}_patched.apk")
            val t0 = System.currentTimeMillis()
            val res = ApkTelemetryPatcher.patchApkWithKeystore(
                inputApk = apk,
                outputApk = outApk,
                selectedSdks = scan.detectedSdks,
                keystoreProvider = { FileInputStream(ksFile) }
            )
            val elapsedMs = System.currentTimeMillis() - t0
            val sdksStr = scan.detectedSdks.joinToString(",") { it.shortLabel }
            val status = if (res.success) "PATCHED" else "PATCH_ERR"
            lines.add("$pkg\t$status\t${res.stubbedMethodsCount}\t${res.patchedDexCount}\t$elapsedMs\t$sdksStr\t${res.errorMessage ?: ""}")
            println("BATCH_PATCH: $pkg -> $status stubbed=${res.stubbedMethodsCount} dex=${res.patchedDexCount} ms=$elapsedMs sdks=$sdksStr err=${res.errorMessage}")
        }
        reportFile.writeText(lines.joinToString("\n"))
    }
}
