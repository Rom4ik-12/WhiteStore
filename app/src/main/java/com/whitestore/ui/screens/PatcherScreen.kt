package com.whitestore.ui.screens

import android.content.pm.ApplicationInfo
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.whitestore.data.installer.AppInstaller
import com.whitestore.data.patcher.ApkScanResult
import com.whitestore.data.patcher.DexTelemetryScanner
import com.whitestore.data.patcher.PatchProgress
import com.whitestore.data.patcher.PatchResult
import com.whitestore.data.patcher.TelemetryCategory
import com.whitestore.data.patcher.TelemetrySdk
import com.whitestore.data.prefs.AppPreferences
import com.whitestore.ui.components.segmentedItemShape
import com.whitestore.util.AppHaptics
import com.whitestore.viewmodel.StoreViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File

private enum class PatcherFilter(val label: String) {
    ALL("Все"),
    WITH_TELEMETRY("С телеметрией"),
    PATCHED("Пропатченные"),
    RUSTORE("Из RuStore")
}

private data class ScannedAppItem(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val sourceApkPath: String,
    val isFromRuStore: Boolean,
    val isSplitApk: Boolean,
    val iconBitmap: ImageBitmap?,
    val scanResult: ApkScanResult
)

private object PatcherMemoryCache {
    var cachedItems: List<ScannedAppItem> = emptyList()
    var lastPackageTrigger: Long = -1L
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PatcherScreen(
    viewModel: StoreViewModel,
    installer: AppInstaller,
    onNavigateToPatcherSettings: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val packageTrigger by installer.packageUpdateTrigger.collectAsState()
    val recentApps by viewModel.recentApps.collectAsState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(PatcherFilter.WITH_TELEMETRY) }
    var isScanning by remember { mutableStateOf(PatcherMemoryCache.cachedItems.isEmpty()) }
    var scannedApps by remember { mutableStateOf(PatcherMemoryCache.cachedItems) }
    var rescanNonce by remember { mutableStateOf(0) }
    var showFirstPatcherWarning by remember { mutableStateOf(!AppPreferences.patcherWarningShown.value) }

    var selectedAppForPatch by remember { mutableStateOf<ScannedAppItem?>(null) }

    LaunchedEffect(packageTrigger, rescanNonce) {
        val forceRescan = rescanNonce > 0
        if (!forceRescan && PatcherMemoryCache.cachedItems.isNotEmpty() && PatcherMemoryCache.lastPackageTrigger == packageTrigger) {
            scannedApps = PatcherMemoryCache.cachedItems
            isScanning = false
            return@LaunchedEffect
        }
        isScanning = true
        val recentRuStoreMap = recentApps.associate { it.packageName to it.isInRuStore }
        val ruStorePrefs = context.getSharedPreferences("whitestore_patcher_rustore_cache", android.content.Context.MODE_PRIVATE)

        val results = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val packages = pm.getInstalledApplications(0)
            val list = mutableListOf<ScannedAppItem>()
            for (appInfo in packages) {
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                if (isSystem || appInfo.packageName == context.packageName) continue
                val sourceDir = appInfo.publicSourceDir ?: appInfo.sourceDir ?: continue
                val apkFile = File(sourceDir)
                if (!apkFile.exists() || !apkFile.canRead()) continue

                val appName = try {
                    pm.getApplicationLabel(appInfo).toString()
                } catch (_: Exception) {
                    appInfo.packageName
                }
                val pkgInfo = try {
                    pm.getPackageInfo(appInfo.packageName, 0)
                } catch (_: Exception) {
                    null
                }
                val versionName = pkgInfo?.versionName ?: ""
                val lastUpdateTime = pkgInfo?.lastUpdateTime ?: apkFile.lastModified()
                var isRuStore = recentRuStoreMap[appInfo.packageName] == true ||
                    viewModel.appSummaryCache.containsKey(appInfo.packageName)
                if (!isRuStore) {
                    isRuStore = try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            val info = pm.getInstallSourceInfo(appInfo.packageName)
                            info.installingPackageName == "ru.vk.store" ||
                                info.installingPackageName == context.packageName ||
                                info.initiatingPackageName == "ru.vk.store" ||
                                info.initiatingPackageName == context.packageName
                        } else {
                            @Suppress("DEPRECATION")
                            val inst = pm.getInstallerPackageName(appInfo.packageName)
                            inst == "ru.vk.store" || inst == context.packageName
                        }
                    } catch (_: Exception) {
                        false
                    }
                }
                if (!isRuStore && ruStorePrefs.contains(appInfo.packageName)) {
                    isRuStore = ruStorePrefs.getBoolean(appInfo.packageName, false)
                }
                val iconBitmap = try {
                    pm.getApplicationIcon(appInfo).toBitmap(96, 96).asImageBitmap()
                } catch (_: Exception) {
                    null
                }
                val scan = DexTelemetryScanner.getCachedOrScanApk(
                    context = context,
                    packageName = appInfo.packageName,
                    lastUpdateTime = lastUpdateTime,
                    apkFile = apkFile,
                    forceRescan = forceRescan
                )

                list.add(
                    ScannedAppItem(
                        packageName = appInfo.packageName,
                        appName = appName,
                        versionName = versionName,
                        sourceApkPath = sourceDir,
                        isFromRuStore = isRuStore,
                        isSplitApk = !appInfo.splitPublicSourceDirs.isNullOrEmpty() || !appInfo.splitSourceDirs.isNullOrEmpty(),
                        iconBitmap = iconBitmap,
                        scanResult = scan
                    )
                )
            }
            list.sortedWith(
                compareByDescending<ScannedAppItem> { it.scanResult.detectedSdks.size }
                    .thenBy { it.appName.lowercase() }
            )
        }
        PatcherMemoryCache.cachedItems = results
        PatcherMemoryCache.lastPackageTrigger = packageTrigger
        scannedApps = results
        isScanning = false

        // Background check against RuStore API for apps not yet cached in RuStore prefs
        val unchecked = results.filter { !it.isFromRuStore && !ruStorePrefs.contains(it.packageName) }
        if (unchecked.isNotEmpty()) {
            val semaphore = Semaphore(6)
            val updatedMap = withContext(Dispatchers.IO) {
                unchecked.map { item ->
                    async {
                        val inStore = semaphore.withPermit {
                            viewModel.isPackageInRuStore(item.packageName)
                        }
                        ruStorePrefs.edit().putBoolean(item.packageName, inStore).apply()
                        item.packageName to inStore
                    }
                }.awaitAll().toMap()
            }
            val merged = results.map { item ->
                if (updatedMap[item.packageName] == true) item.copy(isFromRuStore = true) else item
            }
            PatcherMemoryCache.cachedItems = merged
            scannedApps = merged
        }
    }

    val filteredApps = remember(scannedApps, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        scannedApps.filter { item ->
            val matchesQuery = q.isEmpty() ||
                item.appName.lowercase().contains(q) ||
                item.packageName.lowercase().contains(q) ||
                item.scanResult.detectedSdks.any { it.displayName.lowercase().contains(q) }
            val matchesFilter = when (activeFilter) {
                PatcherFilter.ALL -> true
                PatcherFilter.WITH_TELEMETRY -> item.scanResult.detectedSdks.isNotEmpty()
                PatcherFilter.PATCHED -> item.scanResult.isPatchedByWhiteStore
                PatcherFilter.RUSTORE -> item.isFromRuStore
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Патчер",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val telemetryCount = scannedApps.count { it.scanResult.detectedSdks.isNotEmpty() }
                        Text(
                            text = if (isScanning) "Сканирование приложений..."
                            else "Найдено с телеметрией: $telemetryCount из ${scannedApps.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            AppHaptics.performClick(haptic)
                            rescanNonce++
                        },
                        enabled = !isScanning
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Пересканировать")
                    }
                    IconButton(
                        onClick = {
                            AppHaptics.performClick(haptic)
                            onNavigateToPatcherSettings()
                        }
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "Настройки патчера")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск по приложению или трекеру...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Поиск") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(PatcherFilter.entries.size) { idx ->
                    val filter = PatcherFilter.entries[idx]
                    val selected = activeFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = {
                            AppHaptics.performClick(haptic)
                            activeFilter = filter
                        },
                        label = { Text(filter.label) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null
                    )
                }
            }

            if (isScanning && scannedApps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LoadingIndicator(modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Анализ DEX установленных приложений...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Нет приложений по выбранному фильтру",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(
                        items = filteredApps,
                        key = { _, item -> item.packageName }
                    ) { index, item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(segmentedItemShape(index, filteredApps.size))
                                .clickable {
                                    AppHaptics.performClick(haptic)
                                    selectedAppForPatch = item
                                },
                            shape = segmentedItemShape(index, filteredApps.size),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(contentAlignment = Alignment.BottomEnd) {
                                        if (item.iconBitmap != null) {
                                            Image(
                                                bitmap = item.iconBitmap,
                                                contentDescription = item.appName,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Android, contentDescription = null)
                                            }
                                        }

                                        if (item.scanResult.isPatchedByWhiteStore) {
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = 3.dp, y = 3.dp)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Пропатчено",
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                if (item.versionName.isNotEmpty()) append("v${item.versionName} • ")
                                                append(item.packageName)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    if (item.scanResult.detectedSdks.isNotEmpty()) {
                                        FilledTonalButton(
                                            onClick = {
                                                AppHaptics.performClick(haptic)
                                                selectedAppForPatch = item
                                            },
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = if (item.scanResult.isPatchedByWhiteStore) "Повтор" else "Патчить",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }

                                // Detected telemetry badges right inside the card
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (item.scanResult.isPatchedByWhiteStore) {
                                        TelemetryPill(
                                            label = "Пропатчено",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    if (item.isFromRuStore) {
                                        TelemetryPill(
                                            label = "RuStore",
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (item.scanResult.detectedSdks.isEmpty()) {
                                        TelemetryPill(
                                            label = "Телеметрия не найдена",
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        item.scanResult.detectedSdks.forEach { sdk ->
                                            val (bg, fg) = when (sdk.category) {
                                                TelemetryCategory.ADS ->
                                                    MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                                                TelemetryCategory.CRASH_REPORTING ->
                                                    MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                                                TelemetryCategory.TELEMETRY ->
                                                    MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                                            }
                                            TelemetryPill(
                                                label = sdk.shortLabel,
                                                containerColor = bg,
                                                contentColor = fg
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
            }
        }
    }

    selectedAppForPatch?.let { appItem ->
        PatchAppBottomSheet(
            appItem = appItem,
            installer = installer,
            onDismiss = { selectedAppForPatch = null },
            onOpenInStore = {
                selectedAppForPatch = null
                onNavigateToDetail(appItem.packageName)
            },
            onPatched = {
                rescanNonce++
            }
        )
    }

    if (showFirstPatcherWarning) {
        var secondsLeft by remember { mutableStateOf(3) }
        LaunchedEffect(Unit) {
            while (secondsLeft > 0) {
                delay(1000)
                secondsLeft--
            }
        }
        ModalBottomSheet(
            onDismissRequest = {
                if (secondsLeft == 0) {
                    AppPreferences.setPatcherWarningShown(context, true)
                    showFirstPatcherWarning = false
                }
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Важно о патчере",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Не все патчи протестированы и гарантированно работают на каждом приложении.\n\nНе рекомендуется патчить «Госуслуги» (и их производные), а также банковские приложения — из-за строгой проверки подписи и целостности они могут не запускаться.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        AppPreferences.setPatcherWarningShown(context, true)
                        showFirstPatcherWarning = false
                    },
                    enabled = secondsLeft == 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (secondsLeft > 0) "Понятно ($secondsLeft)" else "Понятно"
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        contentColor = contentColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PatchAppBottomSheet(
    appItem: ScannedAppItem,
    installer: AppInstaller,
    onDismiss: () -> Unit,
    onOpenInStore: () -> Unit,
    onPatched: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val detectedList = remember(appItem.packageName) {
        appItem.scanResult.detectedSdks.toList()
    }
    val defaultEnabledIds = AppPreferences.enabledPatchSdks.value
    val selectedIds = remember(appItem.packageName) {
        mutableStateMapOf<String, Boolean>().apply {
            detectedList.forEach { sdk ->
                put(sdk.id, sdk.id in defaultEnabledIds)
            }
        }
    }

    var isPatching by remember { mutableStateOf(false) }
    var patchProgress by remember { mutableStateOf(PatchProgress("", 0f)) }
    var patchResult by remember { mutableStateOf<PatchResult?>(null) }

    ModalBottomSheet(
        onDismissRequest = { if (!isPatching) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (appItem.iconBitmap != null) {
                    Image(
                        bitmap = appItem.iconBitmap,
                        contentDescription = appItem.appName,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appItem.appName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = appItem.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenInStore, enabled = !isPatching) {
                    Icon(Icons.Default.Storefront, contentDescription = "Открыть в каталоге")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (appItem.isSplitApk) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Внимание: это Split APK (App Bundle). На устройстве установлены дополнительные сплит-пакеты (библиотеки/ресурсы). Патчинг только base.apk может привести к вылету после запуска (как у AliExpress и других крупных приложений).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Авторизация Google, Firebase Auth и пуш-уведомления сохраняются. При переподписи APK меняется сертификат — если система не даст обновить поверх оригинала, удалите оригинал перед установкой патча.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Standalone universal patch: Spoof VPN status (no checkbox — direct action button)
            Text(
                text = "Отдельные патчи",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Spoof VPN status",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Скрывает глобальный статус VPN (NetworkCapabilities, NetworkInfo, ConnectivityManager)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    FilledTonalButton(
                        onClick = {
                            AppHaptics.performClick(haptic)
                            isPatching = true
                            patchResult = null
                            scope.launch {
                                val res = installer.patchLocalApkAndInstall(
                                    packageName = appItem.packageName,
                                    sourceApk = File(appItem.sourceApkPath),
                                    selectedSdks = emptySet(),
                                    spoofVpn = true,
                                    isAlreadyPatchedByWhiteStore = appItem.scanResult.isPatchedByWhiteStore,
                                    onProgress = { patchProgress = it }
                                )
                                patchResult = res
                                isPatching = false
                                if (res.success) {
                                    onPatched()
                                } else {
                                    Toast.makeText(
                                        context,
                                        res.errorMessage ?: "Ошибка патчинга",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        enabled = !isPatching,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Патчить",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (detectedList.isEmpty()) {
                Text(
                    text = "Известные модули телеметрии в этом приложении не обнаружены.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Обнаруженная телеметрия (${detectedList.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    detectedList.forEachIndexed { idx, sdk ->
                        val checked = selectedIds[sdk.id] ?: false
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(segmentedItemShape(idx, detectedList.size))
                                .clickable(enabled = !isPatching) {
                                    AppHaptics.performClick(haptic)
                                    selectedIds[sdk.id] = !checked
                                },
                            shape = segmentedItemShape(idx, detectedList.size),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sdk.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = sdk.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Checkbox(
                                    checked = checked,
                                    enabled = !isPatching,
                                    onCheckedChange = {
                                        AppHaptics.performClick(haptic)
                                        selectedIds[sdk.id] = it
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (isPatching) {
                Spacer(modifier = Modifier.height(16.dp))
                val pct = (patchProgress.progress * 100).toInt().coerceIn(0, 100)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = patchProgress.stage.ifBlank { "Выполняется патчинг..." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { patchProgress.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            patchResult?.let { res ->
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (res.success) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = if (res.success) {
                            buildString {
                                append("Готово! Заглушено методов: ${res.stubbedMethodsCount} (DEX: ${res.patchedDexCount})")
                                if (res.vpnSpoofed) {
                                    append(", Spoof VPN: ${res.vpnSpoofCallsCount} вызовов")
                                }
                                append(".")
                            }
                        } else {
                            "Ошибка: ${res.errorMessage}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (res.success) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val chosenSdks = detectedList.filter { selectedIds[it.id] == true }.toSet()
            val readyPatchedApk = patchResult?.takeIf { it.success }?.outputApk?.takeIf { it.exists() && it.canRead() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isPatching,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Закрыть")
                }

                if (detectedList.isNotEmpty() || readyPatchedApk != null) {
                    Button(
                        onClick = {
                            AppHaptics.performClick(haptic)
                            if (readyPatchedApk != null) {
                                // Install the already-patched APK directly without trying to re-read the uninstalled source APK
                                installer.promptInstall(readyPatchedApk)
                                return@Button
                            }
                            isPatching = true
                            patchResult = null
                            scope.launch {
                                val res = installer.patchLocalApkAndInstall(
                                    packageName = appItem.packageName,
                                    sourceApk = File(appItem.sourceApkPath),
                                    selectedSdks = chosenSdks,
                                    spoofVpn = false,
                                    isAlreadyPatchedByWhiteStore = appItem.scanResult.isPatchedByWhiteStore,
                                    onProgress = { patchProgress = it }
                                )
                                patchResult = res
                                isPatching = false
                                if (res.success) {
                                    onPatched()
                                } else {
                                    Toast.makeText(
                                        context,
                                        res.errorMessage ?: "Ошибка патчинга",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        enabled = !isPatching && (readyPatchedApk != null || chosenSdks.isNotEmpty()),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Text(if (readyPatchedApk != null) "Установить патч" else "Патчить и установить")
                    }
                }
            }
        }
    }
}
