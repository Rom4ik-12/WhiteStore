package com.whitestore.data.patcher

import android.content.Context
import android.util.Log
import com.android.apksig.ApkSigner
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction10x
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11n
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21s
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21t
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction22t
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.DexFile
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.MethodImplementation
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction35c
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction3rc
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import com.android.tools.smali.dexlib2.rewriter.DexRewriter
import com.android.tools.smali.dexlib2.rewriter.Rewriter
import com.android.tools.smali.dexlib2.rewriter.RewriterModule
import com.android.tools.smali.dexlib2.rewriter.Rewriters
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore
import com.android.tools.smali.dexlib2.writer.pool.DexPool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

data class PatchProgress(
    val stage: String,
    val progress: Float
)

data class PatchResult(
    val success: Boolean,
    val outputApk: File? = null,
    val stubbedMethodsCount: Int = 0,
    val patchedDexCount: Int = 0,
    val patchedSdks: Set<TelemetrySdk> = emptySet(),
    val vpnSpoofed: Boolean = false,
    val vpnSpoofCallsCount: Int = 0,
    val errorMessage: String? = null
)

object ApkTelemetryPatcher {
    private const val TAG = "ApkTelemetryPatcher"
    private const val KEYSTORE_ASSET = "patcher_key.p12"
    private const val KEYSTORE_PASS = "whitestore_patch"
    private const val KEY_ALIAS = "whitestore"

    private const val VPN_SPOOF_CLASS = "Lwhitestore/patch/VpnSpoof;"

    private val SAFE_KEEP_METHOD_NAMES = setOf(
        "<init>",
        "<clinit>",
        "equals",
        "hashCode",
        "toString",
        "compareTo",
        "values",
        "valueOf",
        "name",
        "ordinal",
        "getInstance",
        "create",
        "build",
        "builder",
        "getClient",
        "getDefault"
    )

    suspend fun patchApk(
        context: Context,
        inputApk: File,
        outputApk: File,
        selectedSdks: Set<TelemetrySdk>,
        spoofVpn: Boolean = false,
        onProgress: (PatchProgress) -> Unit = {}
    ): PatchResult = patchApkWithKeystore(
        inputApk = inputApk,
        outputApk = outputApk,
        selectedSdks = selectedSdks,
        spoofVpn = spoofVpn,
        keystoreProvider = { context.assets.open(KEYSTORE_ASSET) },
        onProgress = onProgress
    )

    suspend fun patchApkWithKeystore(
        inputApk: File,
        outputApk: File,
        selectedSdks: Set<TelemetrySdk>,
        spoofVpn: Boolean = false,
        keystoreProvider: () -> java.io.InputStream,
        onProgress: (PatchProgress) -> Unit = {}
    ): PatchResult = withContext(Dispatchers.IO) {
        if (!inputApk.exists() || !inputApk.canRead()) {
            return@withContext PatchResult(false, errorMessage = "Входной APK недоступен для чтения")
        }
        if (selectedSdks.isEmpty() && !spoofVpn) {
            return@withContext PatchResult(false, errorMessage = "Не выбрано ни одного патча")
        }

        val tempUnsigned = File(outputApk.parentFile, "${outputApk.nameWithoutExtension}_unsigned.apk")
        try {
            if (tempUnsigned.exists()) tempUnsigned.delete()
            if (outputApk.exists()) outputApk.delete()

            val targetPrefixes = selectedSdks.flatMap { it.dexPrefixes }
            val scanPrefixes = if (targetPrefixes.isNotEmpty()) {
                targetPrefixes + listOf("Lcom/vk/core/native_loader/NativeLibLoader;")
            } else {
                emptyList()
            }
            var totalStubbedMethods = 0
            var totalVpnSpoofCalls = 0
            var patchedDexCount = 0

            onProgress(PatchProgress("Анализ структуры APK...", 0.04f))

            ZipFile(inputApk).use { zip ->
                val allEntries = zip.entries().toList().filter { !isSignatureOrMarkerEntry(it.name) }
                val dexEntries = allEntries.filter {
                    !it.isDirectory && it.name.startsWith("classes") && it.name.endsWith(".dex") && !it.name.contains("/")
                }.sortedBy { entry ->
                    if (entry.name == "classes.dex") 0
                    else entry.name.removePrefix("classes").removeSuffix(".dex").toIntOrNull() ?: 999
                }
                val primaryDexName = dexEntries.firstOrNull()?.name

                // Pre-scan to identify which DEX files need patching (do NOT retain raw byte arrays in RAM!)
                val targetDexNames = LinkedHashSet<String>()
                var totalTargetClasses = 0
                val opcodes = Opcodes.forApi(34)

                for ((idx, dexEntry) in dexEntries.withIndex()) {
                    val p = 0.05f + 0.08f * ((idx + 1).toFloat() / dexEntries.size.coerceAtLeast(1))
                    onProgress(PatchProgress("Проверка ${dexEntry.name}...", p))
                    val rawBytes = zip.getInputStream(dexEntry).use { it.readBytes() }
                    val needsTelemetry = scanPrefixes.isNotEmpty() && dexContainsAnyPrefix(rawBytes, scanPrefixes)
                    val needsVpnHelper = spoofVpn && dexEntry.name == primaryDexName
                    val needsVpnScan = spoofVpn && dexMayReferenceVpnApis(rawBytes)
                    val needsDgisGuard = rawBytes.size > 0 && dexContainsDgisInit(rawBytes)
                    if (needsTelemetry || needsVpnHelper || needsVpnScan || needsDgisGuard) {
                        targetDexNames.add(dexEntry.name)
                        val buf = java.nio.ByteBuffer.wrap(rawBytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                        if (rawBytes.size >= 112) {
                            totalTargetClasses += buf.getInt(0x60).coerceAtLeast(0)
                        }
                    }
                }

                val totalCopyBytes = allEntries
                    .filter { it.name !in targetDexNames }
                    .sumOf { it.size.coerceAtLeast(1L) }
                    .coerceAtLeast(1L)
                var copiedBytes = 0L
                var processedTargetClasses = 0
                var lastReportedProgress = 0.13f

                fun emitSmoothProgress(stage: String, progress: Float) {
                    val clamped = progress.coerceIn(0f, 0.99f)
                    if (clamped - lastReportedProgress >= 0.01f) {
                        lastReportedProgress = clamped
                        onProgress(PatchProgress(stage, clamped))
                    }
                }

                val countingOut = CountingOutputStream(BufferedOutputStream(FileOutputStream(tempUnsigned)))
                ZipOutputStream(countingOut).apply {
                    setLevel(java.util.zip.Deflater.BEST_SPEED)
                }.use { zos ->
                    for (entry in allEntries) {
                        val name = entry.name

                        if (name in targetDexNames) {
                            val rawDexBytes = zip.getInputStream(entry).use { it.readBytes() }
                            emitSmoothProgress("Патчинг $name...", lastReportedProgress.coerceAtLeast(0.14f))

                            val dexBacked = DexBackedDexFile.fromInputStream(
                                opcodes,
                                BufferedInputStream(rawDexBytes.inputStream())
                            )
                            val stubbedCounter = java.util.concurrent.atomic.AtomicInteger(0)
                            val vpnCounter = java.util.concurrent.atomic.AtomicInteger(0)
                            val isPrimaryDex = (name == primaryDexName)

                            var rewritten = rewriteDex(
                                dexFile = dexBacked,
                                targetPrefixes = targetPrefixes,
                                spoofVpn = spoofVpn,
                                stubbedCounter = stubbedCounter,
                                vpnSpoofCounter = vpnCounter
                            ) {
                                processedTargetClasses++
                                if (processedTargetClasses % 40 == 0 && totalTargetClasses > 0) {
                                    val frac = (processedTargetClasses.toFloat() / totalTargetClasses).coerceIn(0f, 1f)
                                    emitSmoothProgress(
                                        "Патчинг $name (${(frac * 100).toInt()}%)...",
                                        0.14f + 0.54f * frac
                                    )
                                }
                            }

                            val injectVpnClass = spoofVpn && isPrimaryDex &&
                                rewritten.classes.none { it.type == VPN_SPOOF_CLASS }
                            val baseDex = rewritten
                            if (injectVpnClass) {
                                val extraClass = buildVpnSpoofHelperClass()
                                rewritten = object : DexFile {
                                    override fun getClasses(): Set<ClassDef> =
                                        object : AbstractSet<ClassDef>() {
                                            private val origClasses = baseDex.classes
                                            override val size: Int get() = origClasses.size + 1
                                            override fun iterator(): Iterator<ClassDef> =
                                                sequence {
                                                    yieldAll(origClasses)
                                                    yield(extraClass)
                                                }.iterator()
                                        }
                                    override fun getOpcodes(): Opcodes = baseDex.opcodes
                                }
                            }

                            val memStore = MemoryDataStore()
                            DexPool.writeTo(memStore, rewritten)
                            val stubbedCount = stubbedCounter.get()
                            val vpnCount = vpnCounter.get()
                            val finalDexBytes = if (stubbedCount > 0 || vpnCount > 0 || injectVpnClass) {
                                totalStubbedMethods += stubbedCount
                                totalVpnSpoofCalls += vpnCount
                                patchedDexCount++
                                memStore.data
                            } else {
                                rawDexBytes
                            }

                            writeDeflatedEntry(zos, name, finalDexBytes)
                        } else if (entry.isDirectory) {
                            val dirEntry = ZipEntry(name)
                            zos.putNextEntry(dirEntry)
                            zos.closeEntry()
                        } else if (entry.method == ZipEntry.STORED) {
                            // Preserve STORED entries (resources.arsc, native .so) with proper alignment
                            // 16KB alignment for .so files supports Android 15/16 devices
                            val data = zip.getInputStream(entry).use { it.readBytes() }
                            val align = when {
                                name.endsWith(".so", ignoreCase = true) -> 16384
                                name == "resources.arsc" -> 4
                                else -> 4
                            }
                            writeAlignedStoredEntry(zos, countingOut, name, data, entry.crc, align)
                            copiedBytes += data.size.coerceAtLeast(1)
                            val frac = (copiedBytes.toFloat() / totalCopyBytes).coerceIn(0f, 1f)
                            emitSmoothProgress("Упаковка ресурсов...", 0.68f + 0.20f * frac)
                        } else {
                            val data = zip.getInputStream(entry).use { it.readBytes() }
                            writeDeflatedEntry(zos, name, data)
                            copiedBytes += entry.size.coerceAtLeast(data.size.toLong()).coerceAtLeast(1L)
                            val frac = (copiedBytes.toFloat() / totalCopyBytes).coerceIn(0f, 1f)
                            emitSmoothProgress("Упаковка ресурсов...", 0.68f + 0.20f * frac)
                        }
                    }

                    // Write WhiteStore patch marker
                    val markerContent = buildString {
                        append("patched_at=${System.currentTimeMillis()}\n")
                        append("sdks=${selectedSdks.joinToString(",") { it.id }}\n")
                        append("stubbed_methods=$totalStubbedMethods\n")
                        append("spoof_vpn=$spoofVpn\n")
                        append("vpn_spoof_calls=$totalVpnSpoofCalls\n")
                    }.toByteArray(StandardCharsets.UTF_8)
                    writeDeflatedEntry(zos, DexTelemetryScanner.PATCH_MARKER_ENTRY, markerContent)
                }
            }

            onProgress(PatchProgress("Подпись APK (v1/v2/v3)...", 0.90f))
            signApk(keystoreProvider, tempUnsigned, outputApk)

            onProgress(PatchProgress("Готово", 1.0f))
            PatchResult(
                success = true,
                outputApk = outputApk,
                stubbedMethodsCount = totalStubbedMethods,
                patchedDexCount = patchedDexCount,
                patchedSdks = selectedSdks,
                vpnSpoofed = spoofVpn,
                vpnSpoofCallsCount = totalVpnSpoofCalls
            )
        } catch (e: Exception) {
            Log.e(TAG, "Patching failed for ${inputApk.name}", e)
            PatchResult(
                success = false,
                errorMessage = e.localizedMessage ?: "Ошибка патчинга APK"
            )
        } finally {
            try {
                if (tempUnsigned.exists()) tempUnsigned.delete()
            } catch (_: Exception) {}
        }
    }

    private fun isSignatureOrMarkerEntry(name: String): Boolean {
        if (name == DexTelemetryScanner.PATCH_MARKER_ENTRY) return true
        if (!name.startsWith("META-INF/")) return false
        val upper = name.uppercase()
        return upper == "META-INF/MANIFEST.MF" ||
            upper.endsWith(".SF") ||
            upper.endsWith(".RSA") ||
            upper.endsWith(".DSA") ||
            upper.endsWith(".EC")
    }

    private fun dexContainsAnyPrefix(dexBytes: ByteArray, prefixes: List<String>): Boolean {
        if (dexBytes.size < 112) return false
        val buf = java.nio.ByteBuffer.wrap(dexBytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val stringIdsSize = buf.getInt(0x38)
        val stringIdsOff = buf.getInt(0x3C)
        val typeIdsSize = buf.getInt(0x40)
        val typeIdsOff = buf.getInt(0x44)
        val classDefsSize = buf.getInt(0x60)
        val classDefsOff = buf.getInt(0x64)
        if (stringIdsSize <= 0 || typeIdsSize <= 0 || classDefsSize <= 0) return false
        if (stringIdsOff + stringIdsSize * 4 > dexBytes.size) return false
        if (typeIdsOff + typeIdsSize * 4 > dexBytes.size) return false
        if (classDefsOff + classDefsSize * 32 > dexBytes.size) return false

        for (i in 0 until classDefsSize) {
            val typeIdx = buf.getInt(classDefsOff + i * 32)
            if (typeIdx < 0 || typeIdx >= typeIdsSize) continue
            val strIdx = buf.getInt(typeIdsOff + typeIdx * 4)
            if (strIdx < 0 || strIdx >= stringIdsSize) continue
            val strDataOff = buf.getInt(stringIdsOff + strIdx * 4)
            if (strDataOff < 0 || strDataOff >= dexBytes.size) continue
            var pos = strDataOff
            while (pos < dexBytes.size && (dexBytes[pos++].toInt() and 0x80) != 0) {}
            if (pos >= dexBytes.size || dexBytes[pos] != 'L'.code.toByte()) continue
            val maxLen = minOf(64, dexBytes.size - pos)
            val sb = StringBuilder(maxLen)
            for (k in 0 until maxLen) {
                val c = dexBytes[pos + k].toInt() and 0xFF
                if (c == 0 || c >= 0x80) break
                sb.append(c.toChar())
            }
            val desc = sb.toString()
            if (prefixes.any { desc.startsWith(it) }) return true
        }
        return false
    }

    private fun dexMayReferenceVpnApis(dexBytes: ByteArray): Boolean {
        val raw = String(dexBytes, StandardCharsets.ISO_8859_1)
        return raw.contains("hasTransport") ||
            (raw.contains("Landroid/net/NetworkInfo;") && raw.contains("getType")) ||
            (raw.contains("Landroid/net/ConnectivityManager;") && raw.contains("getNetworkInfo"))
    }

    private fun dexContainsDgisInit(dexBytes: ByteArray): Boolean {
        val raw = String(dexBytes, StandardCharsets.ISO_8859_1)
        return raw.contains("Lru/dgis/sdk/DGis;") && raw.contains("Lru/dgis/sdk/NativeException;")
    }

    /**
     * Wraps void methods outside Lru/dgis/sdk/ that call DGis.initialize* in a try/catch for
     * ru.dgis.sdk.NativeException so re-signed apps (e.g. AliExpress) don't crash on startup
     * when the 2GIS SDK rejects the new signing certificate ("File with key info is invalid").
     */
    private fun wrapDgisInitInTryCatch(method: Method): MethodImplementation? {
        if (method.returnType != "V") return null
        if (method.definingClass.startsWith("Lru/dgis/sdk/")) return null
        val origImpl = method.implementation ?: return null
        val hasDgisInitCall = origImpl.instructions.any { insn ->
            val ref = (insn as? ReferenceInstruction)?.reference as? MethodReference
            ref != null && ref.definingClass == "Lru/dgis/sdk/DGis;" && ref.name.startsWith("initialize")
        }
        if (!hasDgisInitCall) return null

        val mutable = MutableMethodImplementation(origImpl)
        val count = mutable.instructions.size
        if (count == 0) return null

        val startLabel = mutable.newLabelForIndex(0)
        // Append a safe catch landing pad: return-void
        mutable.addInstruction(BuilderInstruction10x(Opcode.RETURN_VOID))
        val handlerLabel = mutable.newLabelForIndex(count)
        mutable.addCatch(
            "Lru/dgis/sdk/NativeException;",
            startLabel,
            handlerLabel,
            handlerLabel
        )
        return mutable
    }

    private fun rewriteDex(
        dexFile: DexFile,
        targetPrefixes: List<String>,
        spoofVpn: Boolean,
        stubbedCounter: java.util.concurrent.atomic.AtomicInteger,
        vpnSpoofCounter: java.util.concurrent.atomic.AtomicInteger,
        onClassVisited: () -> Unit = {}
    ): DexFile {
        val rewriter = DexRewriter(object : RewriterModule() {
            override fun getClassDefRewriter(rewriters: Rewriters): Rewriter<ClassDef> {
                val defaultClassRewriter = super.getClassDefRewriter(rewriters)
                return Rewriter { classDef ->
                    onClassVisited()
                    defaultClassRewriter.rewrite(classDef)
                }
            }

            override fun getMethodRewriter(rewriters: Rewriters): Rewriter<Method> {
                val defaultMethodRewriter = super.getMethodRewriter(rewriters)
                return Rewriter { method ->
                    val rewritten = defaultMethodRewriter.rewrite(method)
                    if (targetPrefixes.isNotEmpty() &&
                        rewritten.definingClass == "Lcom/vk/core/native_loader/NativeLibLoader;" &&
                        rewritten.returnType == "Z" &&
                        rewritten.implementation != null &&
                        rewritten.parameters.any { it.type == "Lcom/vk/core/native_loader/NativeLib;" }
                    ) {
                        val bypassed = createVkCoreAntiTamperBypass(rewritten)
                        if (bypassed != null) {
                            stubbedCounter.incrementAndGet()
                            return@Rewriter ImmutableMethod(
                                rewritten.definingClass,
                                rewritten.name,
                                rewritten.parameters,
                                rewritten.returnType,
                                rewritten.accessFlags,
                                rewritten.annotations,
                                rewritten.hiddenApiRestrictions,
                                bypassed
                            )
                        }
                    }
                    if (targetPrefixes.isNotEmpty() && shouldStubMethod(rewritten, targetPrefixes)) {
                        val stubImpl = createStubImplementation(rewritten)
                        if (stubImpl != null) {
                            stubbedCounter.incrementAndGet()
                            return@Rewriter ImmutableMethod(
                                rewritten.definingClass,
                                rewritten.name,
                                rewritten.parameters,
                                rewritten.returnType,
                                rewritten.accessFlags,
                                rewritten.annotations,
                                rewritten.hiddenApiRestrictions,
                                stubImpl
                            )
                        }
                    }
                    if (rewritten.implementation != null && rewritten.returnType == "V" &&
                        !rewritten.definingClass.startsWith("Lru/dgis/sdk/")
                    ) {
                        val guarded = wrapDgisInitInTryCatch(rewritten)
                        if (guarded != null) {
                            stubbedCounter.incrementAndGet()
                            return@Rewriter ImmutableMethod(
                                rewritten.definingClass,
                                rewritten.name,
                                rewritten.parameters,
                                rewritten.returnType,
                                rewritten.accessFlags,
                                rewritten.annotations,
                                rewritten.hiddenApiRestrictions,
                                guarded
                            )
                        }
                    }
                    if (spoofVpn && rewritten.implementation != null && rewritten.definingClass != VPN_SPOOF_CLASS) {
                        val vpnPatchedImpl = rewriteVpnChecks(rewritten.implementation!!, vpnSpoofCounter)
                        if (vpnPatchedImpl != null) {
                            return@Rewriter ImmutableMethod(
                                rewritten.definingClass,
                                rewritten.name,
                                rewritten.parameters,
                                rewritten.returnType,
                                rewritten.accessFlags,
                                rewritten.annotations,
                                rewritten.hiddenApiRestrictions,
                                vpnPatchedImpl
                            )
                        }
                    }
                    rewritten
                }
            }
        })
        return rewriter.dexFileRewriter.rewrite(dexFile)
    }

    /**
     * Redirects common Android VPN detection calls to our injected VpnSpoof helper class:
     * - NetworkCapabilities.hasTransport(I)Z  (hides TRANSPORT_VPN = 4)
     * - NetworkInfo.getType()I                (maps TYPE_VPN = 17 -> TYPE_WIFI = 1)
     * - ConnectivityManager.getNetworkInfo(I) (returns null for TYPE_VPN = 17)
     */
    private fun rewriteVpnChecks(
        origImpl: MethodImplementation,
        vpnSpoofCounter: java.util.concurrent.atomic.AtomicInteger
    ): MethodImplementation? {
        var foundAny = false
        for (insn in origImpl.instructions) {
            if (isTargetVpnInvoke(insn) != null) {
                foundAny = true
                break
            }
        }
        if (!foundAny) return null

        val mutable = MutableMethodImplementation(origImpl)
        val instructions = mutable.instructions
        for (i in instructions.indices) {
            val insn = instructions[i]
            val targetRef = isTargetVpnInvoke(insn) ?: continue
            val isRange = insn.opcode == Opcode.INVOKE_VIRTUAL_RANGE
            val newInsn = if (isRange && insn is Instruction3rc) {
                BuilderInstruction3rc(
                    Opcode.INVOKE_STATIC_RANGE,
                    insn.startRegister,
                    insn.registerCount,
                    targetRef
                )
            } else if (!isRange && insn is Instruction35c) {
                BuilderInstruction35c(
                    Opcode.INVOKE_STATIC,
                    insn.registerCount,
                    insn.registerC,
                    insn.registerD,
                    insn.registerE,
                    insn.registerF,
                    insn.registerG,
                    targetRef
                )
            } else {
                continue
            }
            mutable.replaceInstruction(i, newInsn)
            vpnSpoofCounter.incrementAndGet()
        }
        return mutable
    }

    private fun isTargetVpnInvoke(insn: Instruction): ImmutableMethodReference? {
        if (insn.opcode != Opcode.INVOKE_VIRTUAL && insn.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return null
        val ref = (insn as? ReferenceInstruction)?.reference as? MethodReference ?: return null
        return when {
            ref.definingClass == "Landroid/net/NetworkCapabilities;" &&
                ref.name == "hasTransport" &&
                ref.parameterTypes == listOf("I") &&
                ref.returnType == "Z" ->
                ImmutableMethodReference(
                    VPN_SPOOF_CLASS,
                    "hasTransport",
                    listOf("Landroid/net/NetworkCapabilities;", "I"),
                    "Z"
                )
            ref.definingClass == "Landroid/net/NetworkInfo;" &&
                ref.name == "getType" &&
                ref.parameterTypes.isEmpty() &&
                ref.returnType == "I" ->
                ImmutableMethodReference(
                    VPN_SPOOF_CLASS,
                    "getNetworkType",
                    listOf("Landroid/net/NetworkInfo;"),
                    "I"
                )
            ref.definingClass == "Landroid/net/ConnectivityManager;" &&
                ref.name == "getNetworkInfo" &&
                ref.parameterTypes == listOf("I") &&
                ref.returnType == "Landroid/net/NetworkInfo;" ->
                ImmutableMethodReference(
                    VPN_SPOOF_CLASS,
                    "getNetworkInfo",
                    listOf("Landroid/net/ConnectivityManager;", "I"),
                    "Landroid/net/NetworkInfo;"
                )
            else -> null
        }
    }

    private fun buildVpnSpoofHelperClass(): ImmutableClassDef {
        // 1. public static boolean hasTransport(NetworkCapabilities caps, int transport)
        //    if (transport == 4 /* TRANSPORT_VPN */) return false;
        //    return caps.hasTransport(transport);
        val ht = MutableMethodImplementation(3)
        // regs: v0=local, p0=v1 (caps), p1=v2 (transport)
        ht.addInstruction(BuilderInstruction11n(Opcode.CONST_4, 0, 4)) // 0: v0 = 4 (TRANSPORT_VPN)
        ht.addInstruction(BuilderInstruction11n(Opcode.CONST_4, 0, 0)) // 1: v0 = false
        ht.addInstruction(BuilderInstruction11x(Opcode.RETURN, 0))    // 2: return false
        val origHasTransportRef = ImmutableMethodReference(
            "Landroid/net/NetworkCapabilities;",
            "hasTransport",
            listOf("I"),
            "Z"
        )
        ht.addInstruction(
            BuilderInstruction35c(Opcode.INVOKE_VIRTUAL, 2, 1, 2, 0, 0, 0, origHasTransportRef)
        )
        ht.addInstruction(BuilderInstruction11x(Opcode.MOVE_RESULT, 0))
        ht.addInstruction(BuilderInstruction11x(Opcode.RETURN, 0))
        // Insert branch before index 1 pointing to index 3 (INVOKE_VIRTUAL)
        val labelCall = ht.newLabelForIndex(3)
        ht.addInstruction(1, BuilderInstruction22t(Opcode.IF_NE, 2, 0, labelCall))

        val hasTransportMethod = ImmutableMethod(
            VPN_SPOOF_CLASS,
            "hasTransport",
            listOf(
                ImmutableMethodParameter("Landroid/net/NetworkCapabilities;", null, "caps"),
                ImmutableMethodParameter("I", null, "transport")
            ),
            "Z",
            AccessFlags.PUBLIC.value or AccessFlags.STATIC.value,
            null,
            null,
            ht
        )

        // 2. public static int getNetworkType(NetworkInfo info)
        //    int t = info.getType();
        //    if (t == 17 /* TYPE_VPN */) return 1 /* TYPE_WIFI */;
        //    return t;
        val gt = MutableMethodImplementation(3)
        // regs: v0=t, v1=17, p0=v2 (info)
        val origGetTypeRef = ImmutableMethodReference(
            "Landroid/net/NetworkInfo;",
            "getType",
            emptyList(),
            "I"
        )
        gt.addInstruction(BuilderInstruction35c(Opcode.INVOKE_VIRTUAL, 1, 2, 0, 0, 0, 0, origGetTypeRef))
        gt.addInstruction(BuilderInstruction11x(Opcode.MOVE_RESULT, 0))
        gt.addInstruction(BuilderInstruction21s(Opcode.CONST_16, 1, 17)) // TYPE_VPN
        gt.addInstruction(BuilderInstruction11n(Opcode.CONST_4, 0, 1))  // TYPE_WIFI
        gt.addInstruction(BuilderInstruction11x(Opcode.RETURN, 0))       // idx 4: return
        val gtReturnLabel = gt.newLabelForIndex(4)
        gt.addInstruction(3, BuilderInstruction22t(Opcode.IF_NE, 0, 1, gtReturnLabel))

        val getNetworkTypeMethod = ImmutableMethod(
            VPN_SPOOF_CLASS,
            "getNetworkType",
            listOf(ImmutableMethodParameter("Landroid/net/NetworkInfo;", null, "info")),
            "I",
            AccessFlags.PUBLIC.value or AccessFlags.STATIC.value,
            null,
            null,
            gt
        )

        // 3. public static NetworkInfo getNetworkInfo(ConnectivityManager cm, int type)
        //    if (type == 17 /* TYPE_VPN */) return null;
        //    return cm.getNetworkInfo(type);
        val gni = MutableMethodImplementation(3)
        // regs: v0=local, p0=v1 (cm), p1=v2 (type)
        gni.addInstruction(BuilderInstruction21s(Opcode.CONST_16, 0, 17)) // 0: v0 = 17 (TYPE_VPN)
        gni.addInstruction(BuilderInstruction11n(Opcode.CONST_4, 0, 0))   // 1: v0 = null
        gni.addInstruction(BuilderInstruction11x(Opcode.RETURN_OBJECT, 0)) // 2: return null
        val origGetNetworkInfoRef = ImmutableMethodReference(
            "Landroid/net/ConnectivityManager;",
            "getNetworkInfo",
            listOf("I"),
            "Landroid/net/NetworkInfo;"
        )
        gni.addInstruction(
            BuilderInstruction35c(Opcode.INVOKE_VIRTUAL, 2, 1, 2, 0, 0, 0, origGetNetworkInfoRef)
        )
        gni.addInstruction(BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, 0))
        gni.addInstruction(BuilderInstruction11x(Opcode.RETURN_OBJECT, 0))
        val gniCallLabel = gni.newLabelForIndex(3)
        gni.addInstruction(1, BuilderInstruction22t(Opcode.IF_NE, 2, 0, gniCallLabel))

        val getNetworkInfoMethod = ImmutableMethod(
            VPN_SPOOF_CLASS,
            "getNetworkInfo",
            listOf(
                ImmutableMethodParameter("Landroid/net/ConnectivityManager;", null, "cm"),
                ImmutableMethodParameter("I", null, "type")
            ),
            "Landroid/net/NetworkInfo;",
            AccessFlags.PUBLIC.value or AccessFlags.STATIC.value,
            null,
            null,
            gni
        )

        return ImmutableClassDef(
            VPN_SPOOF_CLASS,
            AccessFlags.PUBLIC.value or AccessFlags.FINAL.value,
            "Ljava/lang/Object;",
            emptyList(),
            null,
            null,
            emptyList(),
            listOf(hasTransportMethod, getNetworkTypeMethod, getNetworkInfoMethod)
        )
    }

    private fun shouldStubMethod(method: Method, targetPrefixes: List<String>): Boolean {
        if (method.implementation == null) return false
        if ((method.accessFlags and (AccessFlags.ABSTRACT.value or AccessFlags.NATIVE.value)) != 0) return false
        if (method.name in SAFE_KEEP_METHOD_NAMES) return false
        if (method.definingClass.endsWith("Provider;") && method.name == "onCreate") return false

        val cls = method.definingClass
        // Never break Config/Builder/Registrar/Validator internals that throw IllegalStateException/ValidationException on false
        if (cls.startsWith("Lcom/google/firebase/crashlytics/internal/") ||
            cls.contains("Registrar") ||
            cls.contains("Config") ||
            cls.contains("Builder") ||
            cls.startsWith("Lcom/yandex/metrica/impl/ob/")
        ) {
            return false
        }

        return targetPrefixes.any { cls.startsWith(it) }
    }

    /**
     * Bypasses VK's libvkcore.so native anti-tamper check by short-circuiting
     * NativeLibLoader methods when called with NativeLib.VK_CORE.
     */
    private fun createVkCoreAntiTamperBypass(method: Method): MethodImplementation? {
        val origImpl = method.implementation ?: return null
        val isStatic = (method.accessFlags and AccessFlags.STATIC.value) != 0
        var paramRegs = if (isStatic) 0 else 1
        var nativeLibRelReg = -1
        for (p in method.parameters) {
            if (p.type == "Lcom/vk/core/native_loader/NativeLib;") {
                nativeLibRelReg = paramRegs
            }
            paramRegs += if (p.type == "J" || p.type == "D") 2 else 1
        }
        if (nativeLibRelReg < 0) return null

        val totalRegs = origImpl.registerCount
        val localCount = totalRegs - paramRegs
        val nativeLibReg = localCount + nativeLibRelReg
        if (localCount < 1 || nativeLibReg > 15) return null

        val mutable = MutableMethodImplementation(origImpl)
        if (mutable.instructions.isEmpty()) return null

        val origStartLabel = mutable.newLabelForIndex(0)
        val vkCoreField = com.android.tools.smali.dexlib2.immutable.reference.ImmutableFieldReference(
            "Lcom/vk/core/native_loader/NativeLib;",
            "VK_CORE",
            "Lcom/vk/core/native_loader/NativeLib;"
        )
        mutable.addInstruction(0, BuilderInstruction21c(Opcode.SGET_OBJECT, 0, vkCoreField))
        mutable.addInstruction(
            1,
            com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction22t(
                Opcode.IF_NE,
                nativeLibReg,
                0,
                origStartLabel
            )
        )
        mutable.addInstruction(2, BuilderInstruction11n(Opcode.CONST_4, 0, 1))
        mutable.addInstruction(3, BuilderInstruction11x(Opcode.RETURN, 0))
        return mutable
    }

    private fun createStubImplementation(method: Method): MethodImplementation? {
        val ret = method.returnType
        val isStatic = (method.accessFlags and AccessFlags.STATIC.value) != 0
        var paramRegs = if (isStatic) 0 else 1
        var function0Reg: Int? = null

        val paramStartRegMap = mutableListOf<Pair<Int, String>>()
        for (p in method.parameters) {
            paramStartRegMap.add(paramRegs to p.type)
            paramRegs += if (p.type == "J" || p.type == "D") 2 else 1
        }

        val minRegs = if (ret == "J" || ret == "D") 2 else 1
        val totalRegs = maxOf(paramRegs, minRegs)

        // If void method takes a Kotlin Function0 callback, invoke it before returning so init chains don't stall
        if (ret == "V") {
            val regOffset = totalRegs - paramRegs
            for ((relReg, type) in paramStartRegMap) {
                if (type == "Lkotlin/jvm/functions/Function0;" && (regOffset + relReg) <= 15) {
                    function0Reg = regOffset + relReg
                    break
                }
            }
        }

        val impl = MutableMethodImplementation(totalRegs)
        when (ret) {
            "V" -> {
                if (function0Reg != null) {
                    // Instructions: [0] if-eqz -> idx 2, [1] invoke-interface, [2] return-void
                    impl.addInstruction(BuilderInstruction10x(Opcode.RETURN_VOID))
                    impl.addInstruction(
                        0,
                        BuilderInstruction21t(Opcode.IF_EQZ, function0Reg, impl.newLabelForIndex(0))
                    )
                    val invokeRef = ImmutableMethodReference(
                        "Lkotlin/jvm/functions/Function0;",
                        "invoke",
                        emptyList(),
                        "Ljava/lang/Object;"
                    )
                    impl.addInstruction(
                        1,
                        BuilderInstruction35c(
                            Opcode.INVOKE_INTERFACE,
                            1,
                            function0Reg,
                            0,
                            0,
                            0,
                            0,
                            invokeRef
                        )
                    )
                } else {
                    impl.addInstruction(BuilderInstruction10x(Opcode.RETURN_VOID))
                }
            }
            "Z" -> {
                val boolVal = if (method.name.contains("disabled", ignoreCase = true) ||
                    method.name == "onCreate"
                ) 1 else 0
                impl.addInstruction(BuilderInstruction11n(Opcode.CONST_4, 0, boolVal))
                impl.addInstruction(BuilderInstruction11x(Opcode.RETURN, 0))
            }
            "B", "S", "C", "I", "F" -> {
                val intVal = if (method.name == "onStartCommand") 2 else 0
                impl.addInstruction(BuilderInstruction11n(Opcode.CONST_4, 0, intVal))
                impl.addInstruction(BuilderInstruction11x(Opcode.RETURN, 0))
            }
            "J", "D" -> {
                impl.addInstruction(BuilderInstruction21s(Opcode.CONST_WIDE_16, 0, 0))
                impl.addInstruction(BuilderInstruction11x(Opcode.RETURN_WIDE, 0))
            }
            "Ljava/lang/String;" -> {
                impl.addInstruction(
                    BuilderInstruction21c(
                        Opcode.CONST_STRING,
                        0,
                        ImmutableStringReference("")
                    )
                )
                impl.addInstruction(BuilderInstruction11x(Opcode.RETURN_OBJECT, 0))
            }
            else -> {
                // Do not stub methods returning arbitrary objects (Task, Single, Builder, etc.) to avoid NPEs
                return null
            }
        }
        return impl
    }

    private fun writeDeflatedEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        val entry = ZipEntry(name).apply {
            method = ZipEntry.DEFLATED
        }
        zos.putNextEntry(entry)
        zos.write(data)
        zos.closeEntry()
    }

    private fun writeAlignedStoredEntry(
        zos: ZipOutputStream,
        countingOut: CountingOutputStream,
        name: String,
        data: ByteArray,
        knownCrc: Long,
        alignment: Int
    ) {
        zos.flush()
        val crc = if (knownCrc >= 0) knownCrc else CRC32().apply { update(data) }.value
        val nameBytesLen = name.toByteArray(StandardCharsets.UTF_8).size
        // Local file header size = 30 + filename length + extra length
        val headerBase = countingOut.bytesWritten + 30L + nameBytesLen
        val mod = (headerBase % alignment).toInt()
        val pad = if (mod == 0) 0 else (alignment - mod)

        val entry = ZipEntry(name).apply {
            method = ZipEntry.STORED
            size = data.size.toLong()
            compressedSize = data.size.toLong()
            this.crc = crc
            if (pad > 0) {
                extra = ByteArray(pad)
            }
        }
        zos.putNextEntry(entry)
        zos.write(data)
        zos.closeEntry()
    }

    private fun signApk(
        keystoreProvider: () -> java.io.InputStream,
        inputUnsignedApk: File,
        outputSignedApk: File
    ) {
        val ks = KeyStore.getInstance("PKCS12")
        keystoreProvider().use { stream ->
            ks.load(stream, KEYSTORE_PASS.toCharArray())
        }
        val privateKey = ks.getKey(KEY_ALIAS, KEYSTORE_PASS.toCharArray()) as PrivateKey
        val certChain = ks.getCertificateChain(KEY_ALIAS).map { it as X509Certificate }

        val signerConfig = ApkSigner.SignerConfig.Builder(
            "WhiteStore",
            privateKey,
            certChain
        ).build()

        ApkSigner.Builder(listOf(signerConfig))
            .setInputApk(inputUnsignedApk)
            .setOutputApk(outputSignedApk)
            .setV1SigningEnabled(true)
            .setV2SigningEnabled(true)
            .setV3SigningEnabled(true)
            .setMinSdkVersion(26)
            .build()
            .sign()
    }

    private class CountingOutputStream(out: java.io.OutputStream) : java.io.FilterOutputStream(out) {
        var bytesWritten: Long = 0L
            private set

        override fun write(b: ByteArray, off: Int, len: Int) {
            out.write(b, off, len)
            bytesWritten += len
        }

        override fun write(b: Int) {
            out.write(b)
            bytesWritten += 1
        }
    }
}
