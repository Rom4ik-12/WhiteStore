package com.whitestore.data.patcher

import android.util.Log
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

data class ApkScanResult(
    val detectedSdks: Set<TelemetrySdk>,
    val isPatchedByWhiteStore: Boolean,
    val dexCount: Int,
    val scanTimeMs: Long
)

/**
 * Fast pure-Kotlin DEX type descriptor scanner.
 * Reads only the DEX header + type_ids + referenced string_ids without parsing full bytecode.
 */
object DexTelemetryScanner {
    private const val TAG = "DexTelemetryScanner"
    const val PATCH_MARKER_ENTRY = "META-INF/WHITESTORE_PATCHED"
    private const val PREFS_SCAN_CACHE = "whitestore_patcher_scan_cache"

    fun getCachedOrScanApk(
        context: android.content.Context,
        packageName: String,
        lastUpdateTime: Long,
        apkFile: File,
        forceRescan: Boolean = false
    ): ApkScanResult {
        val prefs = context.getSharedPreferences(PREFS_SCAN_CACHE, android.content.Context.MODE_PRIVATE)
        val cacheKey = "${packageName}_$lastUpdateTime"
        if (!forceRescan) {
            val cached = prefs.getString(cacheKey, null)
            if (cached != null) {
                val parts = cached.split("|")
                if (parts.size == 3) {
                    val isPatched = parts[0] == "1"
                    val dexCount = parts[1].toIntOrNull() ?: 0
                    val sdkIds = if (parts[2].isEmpty()) emptySet() else parts[2].split(",").toSet()
                    val sdks = TelemetrySdk.entries.filter { it.id in sdkIds }.toSet()
                    return ApkScanResult(sdks, isPatched, dexCount, 0L)
                }
            }
        }
        val result = scanApk(apkFile)
        val encoded = "${if (result.isPatchedByWhiteStore) "1" else "0"}|${result.dexCount}|${result.detectedSdks.joinToString(",") { it.id }}"
        prefs.edit().putString(cacheKey, encoded).apply()
        return result
    }

    fun scanApk(apkFile: File): ApkScanResult {
        val start = System.currentTimeMillis()
        if (!apkFile.exists() || !apkFile.canRead()) {
            return ApkScanResult(emptySet(), false, 0, 0L)
        }

        val detected = LinkedHashSet<TelemetrySdk>()
        var isPatched = false
        var dexCount = 0

        try {
            ZipFile(apkFile).use { zip ->
                isPatched = zip.getEntry(PATCH_MARKER_ENTRY) != null

                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val name = entry.name
                    if (!entry.isDirectory && name.startsWith("classes") && name.endsWith(".dex") && !name.contains("/")) {
                        dexCount++
                        if (detected.size == TelemetrySdk.entries.size) continue
                        zip.getInputStream(entry).use { stream ->
                            val bytes = stream.readBytes()
                            scanDexBytes(bytes, detected)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to scan ${apkFile.name}: ${e.message}")
        }

        return ApkScanResult(
            detectedSdks = detected,
            isPatchedByWhiteStore = isPatched,
            dexCount = dexCount,
            scanTimeMs = System.currentTimeMillis() - start
        )
    }

    private fun scanDexBytes(bytes: ByteArray, out: MutableSet<TelemetrySdk>) {
        if (bytes.size < 112) return
        // Verify DEX magic "dex\n"
        if (bytes[0] != 0x64.toByte() || bytes[1] != 0x65.toByte() || bytes[2] != 0x78.toByte() || bytes[3] != 0x0A.toByte()) {
            return
        }

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val stringIdsSize = buf.getInt(0x38)
        val stringIdsOff = buf.getInt(0x3C)
        val typeIdsSize = buf.getInt(0x40)
        val typeIdsOff = buf.getInt(0x44)
        val classDefsSize = buf.getInt(0x60)
        val classDefsOff = buf.getInt(0x64)

        if (stringIdsSize <= 0 || typeIdsSize <= 0 || classDefsSize <= 0) return
        if (stringIdsOff < 0 || typeIdsOff < 0 || classDefsOff < 0) return
        if (stringIdsOff + stringIdsSize * 4 > bytes.size) return
        if (typeIdsOff + typeIdsSize * 4 > bytes.size) return
        if (classDefsOff + classDefsSize * 32 > bytes.size) return

        val remainingSdks = TelemetrySdk.entries.filter { it !in out }.toMutableList()
        if (remainingSdks.isEmpty()) return

        for (i in 0 until classDefsSize) {
            val typeIdx = buf.getInt(classDefsOff + i * 32)
            if (typeIdx < 0 || typeIdx >= typeIdsSize) continue
            val strIdx = buf.getInt(typeIdsOff + typeIdx * 4)
            if (strIdx < 0 || strIdx >= stringIdsSize) continue
            val strDataOff = buf.getInt(stringIdsOff + strIdx * 4)
            if (strDataOff < 0 || strDataOff >= bytes.size) continue

            val descriptor = readMutf8DescriptorPrefix(bytes, strDataOff) ?: continue
            if (!descriptor.startsWith("L")) continue

            val iter = remainingSdks.iterator()
            while (iter.hasNext()) {
                val sdk = iter.next()
                if (sdk.dexPrefixes.any { descriptor.startsWith(it) }) {
                    out.add(sdk)
                    iter.remove()
                }
            }
            if (remainingSdks.isEmpty()) break
        }
    }

    private fun readMutf8DescriptorPrefix(bytes: ByteArray, offset: Int): String? {
        var pos = offset
        // Skip ULEB128 utf16_size
        var shift = 0
        while (pos < bytes.size) {
            val b = bytes[pos++].toInt() and 0xFF
            if ((b and 0x80) == 0) break
            shift += 7
            if (shift > 28) return null
        }
        if (pos >= bytes.size || bytes[pos] != 'L'.code.toByte()) return null

        // Read up to 64 ASCII bytes (enough for package prefix matching)
        val maxLen = minOf(64, bytes.size - pos)
        val sb = StringBuilder(maxLen)
        for (k in 0 until maxLen) {
            val c = bytes[pos + k].toInt() and 0xFF
            if (c == 0) break
            if (c < 0x80) {
                sb.append(c.toChar())
            } else {
                break
            }
        }
        return sb.toString()
    }
}
