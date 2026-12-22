package com.whitestore.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.whitestore.util.AppIconManager
import com.whitestore.util.AppIconOption
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.whitestore.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.whitestore.data.prefs.AutoCheckInterval
import com.whitestore.data.prefs.DownloadProgressFormat
import com.whitestore.data.prefs.RecentAppsFilter
import com.whitestore.data.prefs.RecentHistoryDepth
import com.whitestore.data.prefs.UpdateNetworkMode
import com.whitestore.data.updater.UpdateCheckReceiver
import com.whitestore.ui.components.ConnectedButtonGroup
import com.whitestore.ui.components.segmentedItemShape
import com.whitestore.util.AppHaptics
import com.whitestore.ui.theme.AccentColor
import com.whitestore.ui.theme.AppThemeMode
import com.whitestore.ui.theme.ThemePreferences
import com.whitestore.util.AppIcon
import com.whitestore.util.CachedApkItem
import com.whitestore.util.StorageManager
import com.whitestore.util.StorageUsage
import com.whitestore.util.TimeFormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToDesignSettings: () -> Unit = {},
    onNavigateToHomeScreenSettings: () -> Unit = {},
    onNavigateToStorageSettings: () -> Unit = {},
    onNavigateToInstallSettings: () -> Unit = {},
    onNavigateToRecentSettings: () -> Unit = {},
    onNavigateToPatcherSettings: () -> Unit = {},
    onNavigateToIgnoredApps: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // 1. Главный экран (Кастомизация)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(0, 6))
                        .clickable(onClick = onNavigateToHomeScreenSettings),
                    shape = segmentedItemShape(0, 6),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DashboardCustomize,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Главный экран",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Кастомизация разделов, карусели, поиска и рекомендаций",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // 2. Дизайн
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(1, 6))
                        .clickable(onClick = onNavigateToDesignSettings),
                    shape = segmentedItemShape(1, 6),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Дизайн",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Тема оформления, акцентный цвет, вид обновлений",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // 3. Недавнее
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(2, 6))
                        .clickable(onClick = onNavigateToRecentSettings),
                    shape = segmentedItemShape(2, 6),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Недавнее",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Фильтрация приложений, показ только из RuStore",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // 4. Память и данные
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(3, 6))
                        .clickable(onClick = onNavigateToStorageSettings),
                    shape = segmentedItemShape(3, 6),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Память и данные",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Кеш APK, лимиты хранилища, сеть для загрузки",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // 5. Установка и обновления
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(4, 6))
                        .clickable(onClick = onNavigateToInstallSettings),
                    shape = segmentedItemShape(4, 6),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DownloadDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Установка и обновления",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Параметры установки, автопроверка, исключения",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // 6. Патчер и телеметрия
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(5, 6))
                        .clickable(onClick = onNavigateToPatcherSettings),
                    shape = segmentedItemShape(5, 6),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Патчер и телеметрия",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Автопатчинг при установке и модули аналитики",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // Material 3 Wavy Divider separating app functionality from donation/support
            item {
                com.whitestore.ui.components.M3WavyDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    waveHeight = 3.5.dp,
                    waveLength = 14.dp,
                    strokeWidth = 2.dp
                )
            }

            // Поддержать проект донатом (CloudTips)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(0, 2))
                        
                        .clickable {
                            val donateIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://pay.cloudtips.ru/p/6aea26b5"))
                            context.startActivity(donateIntent)
                        },
                    shape = segmentedItemShape(0, 2),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Поддержать проект",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Донат автору на CloudTips • Спасибо!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Developer / GitHub Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(1, 2))
                        
                        .clickable {
                            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Rom4ik-12/WhiteStore"))
                            context.startActivity(browserIntent)
                        },
                    shape = segmentedItemShape(1, 2),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Разработчик",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Репозиторий на GitHub",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // App Version Info
            item {
                val versionName = remember {
                    try {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.6"
                    } catch (e: Exception) {
                        "1.0.6"
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "WhiteStore v$versionName",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

/**
 * Screen to choose which installed apps should be excluded/ignored from updates.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IgnoredAppsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ignoredSet by AppPreferences.ignoredPackages

    var rawAppsList by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }

    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val packages = pm.getInstalledApplications(0)
            packages.filter {
                val isSystem = (it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystem = (it.flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                (!isSystem || isUpdatedSystem || ignoredSet.contains(it.packageName)) &&
                    it.packageName != context.packageName
            }
                .map { appInfo ->
                    val label = pm.getApplicationLabel(appInfo).toString()
                    InstalledAppInfo(
                        name = label,
                        packageName = appInfo.packageName,
                        versionName = ""
                    )
                }
        }
        rawAppsList = result
    }

    // Sort apps so that already selected/ignored apps appear at the very top
    val appsList = remember(rawAppsList, ignoredSet) {
        rawAppsList.sortedWith(
            compareByDescending<InstalledAppInfo> { ignoredSet.contains(it.packageName) }
                .thenBy { it.name.lowercase() }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Исключения обновлений") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "Отмеченные приложения не будут проверяться на наличие обновлений и не появятся в списке доступных обновлений.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            items(appsList, key = { it.packageName }) { app ->
                val isIgnored = ignoredSet.contains(app.packageName)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            AppPreferences.toggleIgnorePackage(context, app.packageName)
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isIgnored) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon(
                            packageName = app.packageName,
                            size = 44.dp,
                            shapeRadius = 12.dp
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        Checkbox(
                            checked = isIgnored,
                            onCheckedChange = {
                                AppPreferences.toggleIgnorePackage(context, app.packageName)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sub-screen: "Дизайн" with sections "Общее" and "Обновления"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var currentMode by remember { mutableStateOf(ThemePreferences.currentThemeMode.value) }
    var dynamicColorEnabled by remember { mutableStateOf(ThemePreferences.dynamicColorEnabled.value) }
    var amoledModeEnabled by remember { mutableStateOf(ThemePreferences.amoledModeEnabled.value) }
    var currentAccentColor by remember { mutableStateOf(ThemePreferences.currentAccentColor.value) }
    var showInitialVersion by remember { mutableStateOf(AppPreferences.showInitialVersion.value) }
    var useIconUpdateButton by remember { mutableStateOf(AppPreferences.useIconUpdateButton.value) }
    var showWhiteStoreUpdateCard by remember { mutableStateOf(AppPreferences.showWhiteStoreUpdateCard.value) }
    var showUpdateCountBadge by remember { mutableStateOf(AppPreferences.showUpdateCountBadge.value) }
    var currentBadgeShape by remember { mutableStateOf(AppPreferences.updateBadgeShape.value) }
    var currentBadgeColor by remember { mutableStateOf(AppPreferences.updateBadgeColor.value) }
    var matchThemeColor by remember { mutableStateOf(AppPreferences.updateBadgeMatchTheme.value) }
    var selectedAppIcon by remember { mutableStateOf(AppIconManager.getCurrentAppIcon()) }
    var showAppIconSheet by remember { mutableStateOf(false) }
    var showBadgeStyleSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Дизайн") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Раздел 1: Общее
            item {
                Text(
                    text = "Общее",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
                )
            }

            // 1.1 Тема оформления
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(0, 3),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Тема оформления",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        ConnectedButtonGroup(
                            items = listOf(AppThemeMode.SYSTEM, AppThemeMode.LIGHT, AppThemeMode.DARK),
                            selectedItem = currentMode,
                            onItemSelected = { mode ->
                                currentMode = mode
                                ThemePreferences.setThemeMode(context, mode)
                            },
                            labelProvider = { mode ->
                                when (mode) {
                                    AppThemeMode.SYSTEM -> "Система"
                                    AppThemeMode.LIGHT -> "Светлая"
                                    AppThemeMode.DARK -> "Тёмная"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 1.2 AMOLED режим
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(1, 3),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val newVal = !amoledModeEnabled
                                amoledModeEnabled = newVal
                                ThemePreferences.setAmoledModeEnabled(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AMOLED режим",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Глубокий чёрный цвет (#000000) для OLED/AMOLED дисплеев",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = amoledModeEnabled,
                            onCheckedChange = {
                                amoledModeEnabled = it
                                ThemePreferences.setAmoledModeEnabled(context, it)
                            }
                        )
                    }
                }
            }

            // 1.3 Monet & Accent color
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(2, 3),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val newVal = !dynamicColorEnabled
                                        dynamicColorEnabled = newVal
                                        ThemePreferences.setDynamicColorEnabled(context, newVal)
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Динамические цвета (Monet)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Генерация палитры из обоев системы",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = dynamicColorEnabled,
                                    onCheckedChange = {
                                        dynamicColorEnabled = it
                                        ThemePreferences.setDynamicColorEnabled(context, it)
                                    }
                                )
                            }
                        }

                        if (!dynamicColorEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                            Text(
                                text = "Акцентный цвет",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AccentColor.entries.forEach { accent ->
                                    val isSelected = currentAccentColor == accent
                                    val color = Color(accent.primaryLight)
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .clickable {
                                                currentAccentColor = accent
                                                ThemePreferences.setAccentColor(context, accent)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = accent.title,
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Раздел 2: Иконка приложения
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Иконка приложения",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            AppHaptics.performClick(haptic)
                            showAppIconSheet = true
                        },
                    shape = segmentedItemShape(0, 1),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = selectedAppIcon.previewDrawableRes),
                                contentDescription = selectedAppIcon.title,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Оформление ярлыка",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = selectedAppIcon.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Раздел 3: Обновления
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Обновления",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp)
                )
            }

            val updateItemsCount = if (showUpdateCountBadge) 5 else 4

            // 3.1 Иконка вместо надписи
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedItemShape(0, updateItemsCount),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.performClick(haptic)
                                val newVal = !useIconUpdateButton
                                useIconUpdateButton = newVal
                                AppPreferences.setUseIconUpdateButton(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Иконка вместо надписи «Обновить»",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Компактная кнопка-иконка в карточках обновлений",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = useIconUpdateButton,
                            onCheckedChange = {
                                AppHaptics.performClick(haptic)
                                useIconUpdateButton = it
                                AppPreferences.setUseIconUpdateButton(context, it)
                            }
                        )
                    }
                }
            }

            // 3.2 Показывать установленную версию
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedItemShape(1, updateItemsCount),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.performClick(haptic)
                                val newVal = !showInitialVersion
                                showInitialVersion = newVal
                                AppPreferences.setShowInitialVersion(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Показывать установленную версию",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Отображать переход с текущей на новую версию («1.0 ➔ 2.0»)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showInitialVersion,
                            onCheckedChange = {
                                AppHaptics.performClick(haptic)
                                showInitialVersion = it
                                AppPreferences.setShowInitialVersion(context, it)
                            }
                        )
                    }
                }
            }

            // 3.3 Отдельная плашка WhiteStore
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedItemShape(2, updateItemsCount),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.performClick(haptic)
                                val newVal = !showWhiteStoreUpdateCard
                                showWhiteStoreUpdateCard = newVal
                                AppPreferences.setShowWhiteStoreUpdateCard(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Отдельная плашка WhiteStore",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Показывать отдельную карточку обновления WhiteStore",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showWhiteStoreUpdateCard,
                            onCheckedChange = {
                                AppHaptics.performClick(haptic)
                                showWhiteStoreUpdateCard = it
                                AppPreferences.setShowWhiteStoreUpdateCard(context, it)
                            }
                        )
                    }
                }
            }

            // 3.4 Бейдж с числом обновлений
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedItemShape(3, updateItemsCount),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.performClick(haptic)
                                val newVal = !showUpdateCountBadge
                                showUpdateCountBadge = newVal
                                AppPreferences.setShowUpdateCountBadge(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Количество обновлений в кружочке",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Отображать бейдж с числом доступных обновлений на плитке",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showUpdateCountBadge,
                            onCheckedChange = {
                                AppHaptics.performClick(haptic)
                                showUpdateCountBadge = it
                                AppPreferences.setShowUpdateCountBadge(context, it)
                            }
                        )
                    }
                }
            }

            // 3.5 Внешний вид бейджа (открывает BottomSheet)
            if (showUpdateCountBadge) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.performClick(haptic)
                                showBadgeStyleSheet = true
                            },
                        shape = segmentedItemShape(4, updateItemsCount),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val shapeObj = com.whitestore.ui.theme.M3Shapes.getBadgeShape(currentBadgeShape)
                            val badgeBgColor = if (matchThemeColor) MaterialTheme.colorScheme.primary else Color(currentBadgeColor.colorValue)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(shapeObj)
                                    .background(badgeBgColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "1",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Внешний вид бейджа",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${currentBadgeShape.title} • ${if (matchThemeColor) "В цвет темы" else currentBadgeColor.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // BottomSheet для выбора иконки приложения
        if (showAppIconSheet) {
            ModalBottomSheet(
                onDismissRequest = { showAppIconSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 36.dp)
                ) {
                    Text(
                        text = "Оформление ярлыка",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Выберите стиль иконки WhiteStore на рабочем столе",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    val iconList = AppIconOption.values().toList()
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        iconList.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { iconOption ->
                                    val isSelected = selectedAppIcon == iconOption
                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable {
                                                AppHaptics.performClick(haptic)
                                                selectedAppIcon = iconOption
                                                AppIconManager.setAppIcon(context, iconOption)
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainer
                                        ),
                                        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(60.dp)
                                                    .clip(RoundedCornerShape(16.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Image(
                                                    painter = painterResource(id = iconOption.previewDrawableRes),
                                                    contentDescription = iconOption.title,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = iconOption.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = iconOption.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // BottomSheet для внешнего вида бейджа
        if (showBadgeStyleSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBadgeStyleSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 36.dp)
                ) {
                    Text(
                        text = "Внешний вид бейджа",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Настройка формы и цвета индикатора количества обновлений",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    // Живой предпросмотр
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
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val previewShape = com.whitestore.ui.theme.M3Shapes.getBadgeShape(currentBadgeShape)
                            val previewColor = if (matchThemeColor) MaterialTheme.colorScheme.primary else Color(currentBadgeColor.colorValue)

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(previewShape)
                                    .background(previewColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "3",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Предпросмотр бейджа",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Форма: ${currentBadgeShape.title}, Цвет: ${if (matchThemeColor) "В цвет темы" else currentBadgeColor.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Форма бейджа (Material 3)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val shapes = com.whitestore.data.prefs.BadgeShape.entries.toList()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shapes.chunked(3).forEach { shapeRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                shapeRow.forEach { shapeOption ->
                                    val isSelected = currentBadgeShape == shapeOption
                                    val shapeObj = com.whitestore.ui.theme.M3Shapes.getBadgeShape(shapeOption)
                                    val badgeColor = if (matchThemeColor) MaterialTheme.colorScheme.primary else Color(currentBadgeColor.colorValue)

                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                AppHaptics.performClick(haptic)
                                                currentBadgeShape = shapeOption
                                                AppPreferences.setUpdateBadgeShape(context, shapeOption)
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                            else MaterialTheme.colorScheme.surfaceContainer
                                        ),
                                        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(shapeObj)
                                                    .background(if (isSelected) badgeColor else MaterialTheme.colorScheme.outline),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "1",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = shapeOption.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Цвет бейджа",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                AppHaptics.performClick(haptic)
                                val newVal = !matchThemeColor
                                matchThemeColor = newVal
                                AppPreferences.setUpdateBadgeMatchTheme(context, newVal)
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Подстроить под тему",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Использовать основной цвет темы приложения",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = matchThemeColor,
                            onCheckedChange = {
                                AppHaptics.performClick(haptic)
                                matchThemeColor = it
                                AppPreferences.setUpdateBadgeMatchTheme(context, it)
                            }
                        )
                    }

                    AnimatedVisibility(visible = !matchThemeColor) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                com.whitestore.data.prefs.BadgeColor.entries.forEach { colorOption ->
                                    val isColorSelected = !matchThemeColor && currentBadgeColor == colorOption
                                    val c = Color(colorOption.colorValue)
                                    val itemShape = RoundedCornerShape(12.dp)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(itemShape)
                                            .background(c)
                                            .then(
                                                if (isColorSelected) {
                                                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, itemShape)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable {
                                                AppHaptics.performClick(haptic)
                                                matchThemeColor = false
                                                AppPreferences.setUpdateBadgeMatchTheme(context, false)
                                                currentBadgeColor = colorOption
                                                AppPreferences.setUpdateBadgeColor(context, colorOption)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isColorSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showSubtitle by remember { mutableStateOf(AppPreferences.homeShowHeaderSubtitle.value) }
    var openMyAppsOnStart by remember { mutableStateOf(AppPreferences.openMyAppsOnStart.value) }
    var showSearchBar by remember { mutableStateOf(AppPreferences.homeShowSearchBar.value) }
    var showCategoryChips by remember { mutableStateOf(AppPreferences.homeShowCategoryChips.value) }
    var showFeaturedCarousel by remember { mutableStateOf(AppPreferences.homeShowFeaturedCarousel.value) }
    var showRecommendedSection by remember { mutableStateOf(AppPreferences.homeShowRecommendedSection.value) }
    var showNewAppsSection by remember { mutableStateOf(AppPreferences.homeShowNewAppsSection.value) }
    var showGamesSection by remember { mutableStateOf(AppPreferences.homeShowGamesSection.value) }
    var catalogStyle by remember { mutableStateOf(AppPreferences.homeCatalogStyle.value) }
    var showDeveloper by remember { mutableStateOf(AppPreferences.homeShowAppDeveloper.value) }
    var showRating by remember { mutableStateOf(AppPreferences.homeShowAppRating.value) }
    var showSize by remember { mutableStateOf(AppPreferences.homeShowAppSize.value) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Главный экран") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Раздел: Запуск приложения
            item {
                Text(
                    text = "Запуск приложения",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(0, 1))
                        
                        .clickable {
                            val newVal = !openMyAppsOnStart
                            openMyAppsOnStart = newVal
                            AppPreferences.setOpenMyAppsOnStart(context, newVal)
                        },
                    shape = segmentedItemShape(0, 1),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Открывать «Моё» по умолчанию",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "При запуске открывать сразу вкладку «Моё» вместо каталога",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = openMyAppsOnStart,
                            onCheckedChange = {
                                openMyAppsOnStart = it
                                AppPreferences.setOpenMyAppsOnStart(context, it)
                            }
                        )
                    }
                }
            }

            // Раздел: Верхняя панель и поиск
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Шапка и поиск",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(0, 3))
                        
                        .clickable {
                            val newVal = !showSubtitle
                            showSubtitle = newVal
                            AppPreferences.setHomeShowHeaderSubtitle(context, newVal)
                        },
                    shape = segmentedItemShape(0, 3),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Подзаголовок «Чистый каталог...»",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Показывать поясняющий текст под логотипом в шапке",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showSubtitle,
                            onCheckedChange = {
                                showSubtitle = it
                                AppPreferences.setHomeShowHeaderSubtitle(context, it)
                            }
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(1, 3))
                        
                        .clickable {
                            val newVal = !showSearchBar
                            showSearchBar = newVal
                            AppPreferences.setHomeShowSearchBar(context, newVal)
                        },
                    shape = segmentedItemShape(1, 3),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Строка быстрого поиска",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Поле ввода поиска прямо на главном экране",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showSearchBar,
                            onCheckedChange = {
                                showSearchBar = it
                                AppPreferences.setHomeShowSearchBar(context, it)
                            }
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(2, 3))
                        
                        .clickable {
                            val newVal = !showCategoryChips
                            showCategoryChips = newVal
                            AppPreferences.setHomeShowCategoryChips(context, newVal)
                        },
                    shape = segmentedItemShape(2, 3),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Лента тегов и категорий",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Горизонтальные чипсы фильтрации («Банки», «Игры» и др.)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showCategoryChips,
                            onCheckedChange = {
                                showCategoryChips = it
                                AppPreferences.setHomeShowCategoryChips(context, it)
                            }
                        )
                    }
                }
            }

            // Раздел: Блоки и витрина
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Блоки и подборки",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(0, 4))
                        
                        .clickable {
                            val newVal = !showFeaturedCarousel
                            showFeaturedCarousel = newVal
                            AppPreferences.setHomeShowFeaturedCarousel(context, newVal)
                        },
                    shape = segmentedItemShape(0, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Карусель «В центре внимания»",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Горизонтальные большие карточки топ-приложений",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showFeaturedCarousel,
                            onCheckedChange = {
                                showFeaturedCarousel = it
                                AppPreferences.setHomeShowFeaturedCarousel(context, it)
                            }
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(1, 4))
                        
                        .clickable {
                            val newVal = !showRecommendedSection
                            showRecommendedSection = newVal
                            AppPreferences.setHomeShowRecommendedSection(context, newVal)
                        },
                    shape = segmentedItemShape(1, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Раздел «Рекомендуемое»",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Горизонтальная лента персональных рекомендаций",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showRecommendedSection,
                            onCheckedChange = {
                                showRecommendedSection = it
                                AppPreferences.setHomeShowRecommendedSection(context, it)
                            }
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(2, 4))
                        
                        .clickable {
                            val newVal = !showNewAppsSection
                            showNewAppsSection = newVal
                            AppPreferences.setHomeShowNewAppsSection(context, newVal)
                        },
                    shape = segmentedItemShape(2, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Раздел «Новинки»",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Блок свежих релизов и недавно добавленных приложений",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showNewAppsSection,
                            onCheckedChange = {
                                showNewAppsSection = it
                                AppPreferences.setHomeShowNewAppsSection(context, it)
                            }
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(segmentedItemShape(3, 4))
                        
                        .clickable {
                            val newVal = !showGamesSection
                            showGamesSection = newVal
                            AppPreferences.setHomeShowGamesSection(context, newVal)
                        },
                    shape = segmentedItemShape(3, 4),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Раздел «Игры»",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Отдельный блок популярных мобильных игр",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showGamesSection,
                            onCheckedChange = {
                                showGamesSection = it
                                AppPreferences.setHomeShowGamesSection(context, it)
                            }
                        )
                    }
                }
            }

            // Раздел: Внешний вид карточек приложений
            // Раздел: Карточки каталога
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Карточки каталога",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp)
                )
            }

            // 1. Вид основного каталога (Список / Сетка)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(0, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Вид основного каталога",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        ConnectedButtonGroup(
                            items = listOf("LIST", "GRID"),
                            selectedItem = catalogStyle,
                            onItemSelected = { style ->
                                catalogStyle = style
                                AppPreferences.setHomeCatalogStyle(context, style)
                            },
                            labelProvider = { style ->
                                if (style == "LIST") "Список" else "Сетка"
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 2. Разработчик / краткое описание
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(1, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val newVal = !showDeveloper
                                showDeveloper = newVal
                                AppPreferences.setHomeShowAppDeveloper(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Разработчик / краткое описание",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Показывать вторую строку с автором или описанием",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = showDeveloper,
                            onCheckedChange = {
                                showDeveloper = it
                                AppPreferences.setHomeShowAppDeveloper(context, it)
                            }
                        )
                    }
                }
            }

            // 3. Оценка и рейтинг приложений
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(2, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val newVal = !showRating
                                showRating = newVal
                                AppPreferences.setHomeShowAppRating(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Оценка и рейтинг приложений",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Звезда и средняя оценка в строке приложения",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = showRating,
                            onCheckedChange = {
                                showRating = it
                                AppPreferences.setHomeShowAppRating(context, it)
                            }
                        )
                    }
                }
            }

            // 4. Количество загрузок
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(3, 4),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val newVal = !showSize
                                showSize = newVal
                                AppPreferences.setHomeShowAppSize(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Количество загрузок",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Текст количества скачиваний рядом с рейтингом",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = showSize,
                            onCheckedChange = {
                                showSize = it
                                AppPreferences.setHomeShowAppSize(context, it)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sub-screen: "Память и данные"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var currentNetworkMode by remember { mutableStateOf(AppPreferences.updateNetworkMode.value) }
    var currentProgressFormat by remember { mutableStateOf(AppPreferences.downloadProgressFormat.value) }
    var currentShowSpeed by remember { mutableStateOf(AppPreferences.showDownloadSpeed.value) }
    var currentLimitMb by remember { mutableStateOf(AppPreferences.maxCacheSizeMb.value) }
    var currentSpeedLimitKb by remember { mutableStateOf(AppPreferences.downloadSpeedLimitKb.value) }
    var storageUsage by remember { mutableStateOf<StorageUsage?>(null) }
    var isLoadingUsage by remember { mutableStateOf(true) }

    fun refreshUsage() {
        isLoadingUsage = true
        coroutineScope.launch {
            storageUsage = StorageManager.getStorageUsage(context)
            isLoadingUsage = false
        }
    }

    LaunchedEffect(Unit) {
        refreshUsage()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Память и данные") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Раздел 1: Сеть и передача данных
            item {
                Text(
                    text = "Сеть и передача данных",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
                )
            }

            // 1.1 Сеть для обновлений
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(0, 3),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Сеть для обновлений и загрузок",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Определяет, через какое интернет-соединение разрешено проверять и скачивать приложения",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        ConnectedButtonGroup(
                            items = listOf(UpdateNetworkMode.ANY, UpdateNetworkMode.WIFI_ONLY, UpdateNetworkMode.CELLULAR_ONLY),
                            selectedItem = currentNetworkMode,
                            onItemSelected = { mode ->
                                currentNetworkMode = mode
                                AppPreferences.setUpdateNetworkMode(context, mode)
                            },
                            labelProvider = { mode ->
                                when (mode) {
                                    UpdateNetworkMode.ANY -> "Любая"
                                    UpdateNetworkMode.WIFI_ONLY -> "Wi-Fi"
                                    UpdateNetworkMode.CELLULAR_ONLY -> "Мобильная"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 1.2 Формат прогресса и скорость
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(1, 3),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Формат информации на кнопке",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Что показывать во время скачивания: проценты (45%), размер (20 / 45 МБ) или оба значения",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        ConnectedButtonGroup(
                            items = listOf(DownloadProgressFormat.PERCENT, DownloadProgressFormat.BYTES, DownloadProgressFormat.BOTH),
                            selectedItem = currentProgressFormat,
                            onItemSelected = { format ->
                                currentProgressFormat = format
                                AppPreferences.setDownloadProgressFormat(context, format)
                            },
                            labelProvider = { it.title },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val newVal = !currentShowSpeed
                                    currentShowSpeed = newVal
                                    AppPreferences.setShowDownloadSpeed(context, newVal)
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Показывать скорость скачивания",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Отображать текущую скорость (например, 3.4 МБ/с) рядом с прогрессом",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = currentShowSpeed,
                                onCheckedChange = { checked ->
                                    currentShowSpeed = checked
                                    AppPreferences.setShowDownloadSpeed(context, checked)
                                }
                            )
                        }
                    }
                }
            }

            // 1.3 Ограничение скорости
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(2, 3),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Максимальная скорость",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ограничивает скорость скачивания APK файлов, чтобы не перегружать канал связи",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        val speedSliderValue = when (currentSpeedLimitKb) {
                            512 -> 1f
                            1024 -> 2f
                            2048 -> 3f
                            5120 -> 4f
                            10240 -> 5f
                            else -> 0f
                        }

                        val haptic = LocalHapticFeedback.current
                        var lastSnappedSpeedIndex by remember { mutableIntStateOf(speedSliderValue.toInt()) }

                        Slider(
                            value = speedSliderValue,
                            onValueChange = { pos ->
                                val roundedIndex = Math.round(pos).toInt().coerceIn(0, 5)
                                if (roundedIndex != lastSnappedSpeedIndex) {
                                    lastSnappedSpeedIndex = roundedIndex
                                    AppHaptics.sliderTick(context)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                val targetKb = when (roundedIndex) {
                                    1 -> 512
                                    2 -> 1024
                                    3 -> 2048
                                    4 -> 5120
                                    5 -> 10240
                                    else -> 0
                                }
                                currentSpeedLimitKb = targetKb
                                AppPreferences.setDownloadSpeedLimitKb(context, targetKb)
                            },
                            valueRange = 0f..5f,
                            steps = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val speedLabels = listOf("∞", "512 КБ", "1 МБ", "2 МБ", "5 МБ", "10 МБ/с")
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        ) {
                            val totalWidth = maxWidth
                            val thumbRadius = 10.dp
                            val usableWidth = totalWidth - (thumbRadius * 2)
                            val stepFraction = usableWidth / 5

                            speedLabels.forEachIndexed { index, label ->
                                val offsetCenterX = thumbRadius + (stepFraction * index)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .wrapContentSize(Alignment.TopStart)
                                        .offset(x = offsetCenterX)
                                ) {
                                    Box(
                                        modifier = Modifier.offset(x = (-50).dp).width(100.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                            fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Раздел 2: Хранилище и очистка
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Хранилище и очистка",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp)
                )
            }

            // 2.1 Использование хранилища
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(0, 2),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Всего занято кешем",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val usageText = if (storageUsage != null) {
                            val apks = StorageManager.formatBytes(storageUsage!!.apksSizeBytes)
                            val imgs = StorageManager.formatBytes(storageUsage!!.imagesCacheSizeBytes)
                            val total = StorageManager.formatBytes(storageUsage!!.totalSizeBytes)
                            "Всего: $total (APK: $apks • Изображения: $imgs)"
                        } else {
                            "Подсчёт..."
                        }
                        Text(
                            text = usageText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    coroutineScope.launch {
                                        StorageManager.clearAllApks(context)
                                        refreshUsage()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                enabled = (storageUsage?.apksSizeBytes ?: 0L) > 0
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Очистить APK", style = MaterialTheme.typography.labelMedium)
                            }

                            FilledTonalButton(
                                onClick = {
                                    coroutineScope.launch {
                                        StorageManager.clearImageCache(context)
                                        refreshUsage()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                enabled = (storageUsage?.imagesCacheSizeBytes ?: 0L) > 0
                            ) {
                                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Очистить фото", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // 2.2 Максимальный объем кеша
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(1, 2),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Максимальный объём кеша APK",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "При превышении лимита старые загруженные файлы APK будут автоматически удаляться",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        val sliderValue = when (currentLimitMb) {
                            256 -> 0f
                            512 -> 1f
                            1024 -> 2f
                            2048 -> 3f
                            4096 -> 4f
                            else -> 5f
                        }

                        val haptic = LocalHapticFeedback.current
                        var lastSnappedLimitIndex by remember { mutableIntStateOf(sliderValue.toInt()) }

                        Slider(
                            value = sliderValue,
                            onValueChange = { pos ->
                                val roundedIndex = Math.round(pos).toInt().coerceIn(0, 5)
                                if (roundedIndex != lastSnappedLimitIndex) {
                                    lastSnappedLimitIndex = roundedIndex
                                    AppHaptics.sliderTick(context)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                val targetMb = when (roundedIndex) {
                                    0 -> 256
                                    1 -> 512
                                    2 -> 1024
                                    3 -> 2048
                                    4 -> 4096
                                    else -> 0
                                }
                                currentLimitMb = targetMb
                                AppPreferences.setMaxCacheSizeMb(context, targetMb)
                            },
                            onValueChangeFinished = {
                                coroutineScope.launch {
                                    StorageManager.pruneApksIfNeeded(context)
                                    refreshUsage()
                                }
                            },
                            valueRange = 0f..5f,
                            steps = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val cacheLabels = listOf("256 МБ", "512 МБ", "1 ГБ", "2 ГБ", "4 ГБ", "∞")
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        ) {
                            val totalWidth = maxWidth
                            val thumbRadius = 10.dp
                            val usableWidth = totalWidth - (thumbRadius * 2)
                            val stepFraction = usableWidth / 5

                            cacheLabels.forEachIndexed { index, label ->
                                val offsetCenterX = thumbRadius + (stepFraction * index)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .wrapContentSize(Alignment.TopStart)
                                        .offset(x = offsetCenterX)
                                ) {
                                    Box(
                                        modifier = Modifier.offset(x = (-50).dp).width(100.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                            fontWeight = if (index == 5) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Раздел 3: Загруженные APK
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Загруженные APK (${storageUsage?.apkFiles?.size ?: 0})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            val apkList = storageUsage?.apkFiles ?: emptyList()
            if (apkList.isEmpty() && !isLoadingUsage) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = segmentedItemShape(0, 1),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Нет сохранённых APK файлов",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            } else {
                items(apkList.size) { index ->
                    val apkItem = apkList[index]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            ,
                        shape = segmentedItemShape(index, apkList.size),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Android,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = apkItem.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${StorageManager.formatBytes(apkItem.sizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        StorageManager.deleteApk(apkItem.file)
                                        refreshUsage()
                                    }
                                },
                                modifier = Modifier
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Удалить APK",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Submenu: Установка и обновления
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallSettingsScreen(
    installer: com.whitestore.data.installer.AppInstaller? = null,
    onNavigateToIgnoredApps: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var openAfterInstall by remember { mutableStateOf(AppPreferences.openAfterInstall.value) }
    var deleteApkAfterInstall by remember { mutableStateOf(AppPreferences.deleteApkAfterInstall.value) }
    var useShizuku by remember { mutableStateOf(AppPreferences.useShizukuInstaller.value) }
    var useRoot by remember { mutableStateOf(AppPreferences.useRootInstaller.value) }
    val rootManager = remember { com.whitestore.data.installer.RootInstaller.detectRootManager(context) }
    val rootInstalled = remember { com.whitestore.data.installer.RootInstaller.isRootManagerInstalled(context) }
    var rootGranted by remember { mutableStateOf(false) }
    var shizukuAvailable by remember { mutableStateOf(com.whitestore.data.installer.ShizukuInstaller.isShizukuAvailable()) }
    var shizukuGranted by remember { mutableStateOf(com.whitestore.data.installer.ShizukuInstaller.hasShizukuPermission()) }
    var currentInterval by remember { mutableStateOf(AppPreferences.autoCheckInterval.value) }
    var autoCheckNotify by remember { mutableStateOf(AppPreferences.autoCheckNotify.value) }
    val lastCheckTime by AppPreferences.lastUpdateCheckTime
    val ignoredPackages by AppPreferences.ignoredPackages
    val ignoredCount = ignoredPackages.size

    LaunchedEffect(Unit) {
        if (useRoot || rootInstalled) {
            rootGranted = com.whitestore.data.installer.RootInstaller.hasRootAccess()
        }
    }

    val hasInstallPermission = remember(installer) {
        installer?.canRequestPackageInstalls() ?: true
    }

    DisposableEffect(Unit) {
        val permListener = rikka.shizuku.Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == com.whitestore.data.installer.ShizukuInstaller.REQUEST_CODE_SHIZUKU) {
                val granted = grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED
                shizukuGranted = granted
                shizukuAvailable = com.whitestore.data.installer.ShizukuInstaller.isShizukuAvailable()
                if (granted) {
                    useShizuku = true
                    AppPreferences.setUseShizukuInstaller(context, true)
                }
            }
        }
        val binderReceivedListener = rikka.shizuku.Shizuku.OnBinderReceivedListener {
            shizukuAvailable = true
            shizukuGranted = com.whitestore.data.installer.ShizukuInstaller.hasShizukuPermission()
        }
        val binderDeadListener = rikka.shizuku.Shizuku.OnBinderDeadListener {
            shizukuAvailable = false
            shizukuGranted = false
        }
        try {
            rikka.shizuku.Shizuku.addRequestPermissionResultListener(permListener)
            rikka.shizuku.Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            rikka.shizuku.Shizuku.addBinderDeadListener(binderDeadListener)
        } catch (_: Throwable) {}
        onDispose {
            try {
                rikka.shizuku.Shizuku.removeRequestPermissionResultListener(permListener)
                rikka.shizuku.Shizuku.removeBinderReceivedListener(binderReceivedListener)
                rikka.shizuku.Shizuku.removeBinderDeadListener(binderDeadListener)
            } catch (_: Throwable) {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Установка и обновления") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Раздел 1: Параметры установки
            item {
                Text(
                    text = "Параметры установки",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
                )
            }

            // 1.1 Открыть после установки
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(0, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val newVal = !openAfterInstall
                                openAfterInstall = newVal
                                AppPreferences.setOpenAfterInstall(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Открыть после установки",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Автоматически запускать приложение сразу после завершения его установки",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = openAfterInstall,
                            onCheckedChange = {
                                openAfterInstall = it
                                AppPreferences.setOpenAfterInstall(context, it)
                            }
                        )
                    }
                }
            }

            // 1.2 Удалять APK после установки
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(1, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val newVal = !deleteApkAfterInstall
                                deleteApkAfterInstall = newVal
                                AppPreferences.setDeleteApkAfterInstall(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Удалять APK после установки",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Автоматически удалять загруженный установочный файл после успешной установки для экономии памяти",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = deleteApkAfterInstall,
                            onCheckedChange = {
                                deleteApkAfterInstall = it
                                AppPreferences.setDeleteApkAfterInstall(context, it)
                            }
                        )
                    }
                }
            }

            // 1.3 Разрешение на установку
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(2, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                installer?.openInstallPermissionSettings()
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (hasInstallPermission) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.errorContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (hasInstallPermission) Icons.Default.Security else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (hasInstallPermission) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Разрешение на установку",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (hasInstallPermission) "Разрешено в системе" else "Требуется разрешение в настройках системы",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasInstallPermission) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // 1.4 Тихая установка и удаление через Shizuku
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedItemShape(3, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.performClick(haptic)
                                shizukuAvailable = com.whitestore.data.installer.ShizukuInstaller.isShizukuAvailable()
                                shizukuGranted = com.whitestore.data.installer.ShizukuInstaller.hasShizukuPermission()
                                if (!useShizuku) {
                                    if (shizukuAvailable && !shizukuGranted) {
                                        com.whitestore.data.installer.ShizukuInstaller.requestPermission()
                                    } else if (shizukuGranted) {
                                        useShizuku = true
                                        AppPreferences.setUseShizukuInstaller(context, true)
                                    } else {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Запустите сервис Shizuku на устройстве",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    useShizuku = false
                                    AppPreferences.setUseShizukuInstaller(context, false)
                                }
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Тихая установка и удаление (Shizuku)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = when {
                                    !shizukuAvailable -> "Сервис Shizuku не запущен или не установлен"
                                    !shizukuGranted -> "Нажмите, чтобы выдать разрешение Shizuku"
                                    useShizuku -> "Активно: установка и удаление без системных диалогов"
                                    else -> "Доступно: включите для тихой установки"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = useShizuku && shizukuGranted,
                            onCheckedChange = { wantEnable ->
                                AppHaptics.performClick(haptic)
                                shizukuAvailable = com.whitestore.data.installer.ShizukuInstaller.isShizukuAvailable()
                                shizukuGranted = com.whitestore.data.installer.ShizukuInstaller.hasShizukuPermission()
                                if (wantEnable) {
                                    if (shizukuAvailable && !shizukuGranted) {
                                        com.whitestore.data.installer.ShizukuInstaller.requestPermission()
                                    } else if (shizukuGranted) {
                                        useShizuku = true
                                        AppPreferences.setUseShizukuInstaller(context, true)
                                    } else {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Запустите сервис Shizuku на устройстве",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } else {
                                    useShizuku = false
                                    AppPreferences.setUseShizukuInstaller(context, false)
                                }
                            }
                        )
                    }
                }
            }

            // 1.5 Тихая установка и удаление через Root (Magisk / KernelSU / KernelSU-Next)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedItemShape(4, 5),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.performClick(haptic)
                                if (!useRoot) {
                                    scope.launch {
                                        val ok = com.whitestore.data.installer.RootInstaller.hasRootAccess()
                                        rootGranted = ok
                                        if (ok) {
                                            useRoot = true
                                            AppPreferences.setUseRootInstaller(context, true)
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                "Root-доступ не предоставлен (${rootManager.displayName})",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                } else {
                                    useRoot = false
                                    AppPreferences.setUseRootInstaller(context, false)
                                }
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Тихая установка и удаление (Root)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = when {
                                    useRoot && rootGranted -> "Активно (${rootManager.displayName}): установка и удаление без диалогов"
                                    useRoot && !rootGranted -> "Нет Root-доступа (${rootManager.displayName}). Нажмите для проверки"
                                    rootInstalled -> "Обнаружен ${rootManager.displayName}: включите для тихой установки"
                                    else -> "Magisk / KernelSU / KernelSU-Next"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = useRoot && rootGranted,
                            onCheckedChange = { wantEnable ->
                                AppHaptics.performClick(haptic)
                                if (wantEnable) {
                                    scope.launch {
                                        val ok = com.whitestore.data.installer.RootInstaller.hasRootAccess()
                                        rootGranted = ok
                                        if (ok) {
                                            useRoot = true
                                            AppPreferences.setUseRootInstaller(context, true)
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                "Root-доступ не предоставлен (${rootManager.displayName})",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                } else {
                                    useRoot = false
                                    AppPreferences.setUseRootInstaller(context, false)
                                }
                            }
                        )
                    }
                }
            }

            // Раздел 2: Фоновые обновления
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Фоновые обновления",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp)
                )
            }

            // 2.1 Автопроверка
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(0, 1),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Автопроверка обновлений",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Периодическая проверка наличия новых версий в фоне",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (lastCheckTime > 0L) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val relativeTime = TimeFormatUtils.formatRelativeTime(lastCheckTime)
                            val exactTime = TimeFormatUtils.formatExactDateTime(lastCheckTime)
                            Text(
                                text = "Последняя проверка: $relativeTime ($exactTime)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        ConnectedButtonGroup(
                            items = listOf(AutoCheckInterval.OFF, AutoCheckInterval.HOURS_6, AutoCheckInterval.HOURS_12, AutoCheckInterval.HOURS_24),
                            selectedItem = currentInterval,
                            onItemSelected = { interval ->
                                currentInterval = interval
                                AppPreferences.setAutoCheckInterval(context, interval)
                                UpdateCheckReceiver.scheduleNextCheck(context, interval)
                            },
                            labelProvider = { interval ->
                                when (interval) {
                                    AutoCheckInterval.OFF -> "Выкл"
                                    AutoCheckInterval.HOURS_6 -> "6 ч"
                                    AutoCheckInterval.HOURS_12 -> "12 ч"
                                    AutoCheckInterval.HOURS_24 -> "24 ч"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (currentInterval != AutoCheckInterval.OFF) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val newVal = !autoCheckNotify
                                        autoCheckNotify = newVal
                                        AppPreferences.setAutoCheckNotify(context, newVal)
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Отправлять уведомления",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Показывать пуш при найденных обновлениях",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = autoCheckNotify,
                                    onCheckedChange = {
                                        autoCheckNotify = it
                                        AppPreferences.setAutoCheckNotify(context, it)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Раздел 3: Исключения
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Исключения",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(0, 1),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onNavigateToIgnoredApps)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Исключения обновлений",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (ignoredCount > 0) "Игнорируются: $ignoredCount прил." else "Игнорировать обновления выбранных приложений",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var ruStoreOnly by remember { mutableStateOf(AppPreferences.recentFilterRuStoreOnly.value) }
    var defaultFilter by remember { mutableStateOf(AppPreferences.recentDefaultFilter.value) }
    var historyDepth by remember { mutableStateOf(AppPreferences.recentHistoryDepth.value) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Недавнее") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Раздел 1: Глубина истории
            item {
                Text(
                    text = "Глубина истории",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(0, 1),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Период: ${historyDepth.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Показывать приложения, установленные или обновленные за выбранное время",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        val depthSliderValue = when (historyDepth) {
                            RecentHistoryDepth.DAY_1 -> 0f
                            RecentHistoryDepth.WEEK_1 -> 1f
                            RecentHistoryDepth.MONTH_1 -> 2f
                            RecentHistoryDepth.MONTH_3 -> 3f
                            RecentHistoryDepth.YEAR_1 -> 4f
                            RecentHistoryDepth.UNLIMITED -> 5f
                        }

                        val haptic = LocalHapticFeedback.current
                        var lastSnappedDepthIndex by remember { mutableIntStateOf(depthSliderValue.toInt()) }

                        Slider(
                            value = depthSliderValue,
                            onValueChange = { pos ->
                                val roundedIndex = Math.round(pos).toInt().coerceIn(0, 5)
                                if (roundedIndex != lastSnappedDepthIndex) {
                                    lastSnappedDepthIndex = roundedIndex
                                    AppHaptics.sliderTick(context)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                val targetDepth = when (roundedIndex) {
                                    0 -> RecentHistoryDepth.DAY_1
                                    1 -> RecentHistoryDepth.WEEK_1
                                    2 -> RecentHistoryDepth.MONTH_1
                                    3 -> RecentHistoryDepth.MONTH_3
                                    4 -> RecentHistoryDepth.YEAR_1
                                    else -> RecentHistoryDepth.UNLIMITED
                                }
                                historyDepth = targetDepth
                                AppPreferences.setRecentHistoryDepth(context, targetDepth)
                            },
                            valueRange = 0f..5f,
                            steps = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        val depthLabels = listOf("1 дн", "1 нед", "1 мес", "3 мес", "1 год", "Вся")
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        ) {
                            val totalWidth = maxWidth
                            val thumbRadius = 10.dp
                            val usableWidth = totalWidth - (thumbRadius * 2)
                            val stepFraction = usableWidth / 5

                            depthLabels.forEachIndexed { index, label ->
                                val offsetCenterX = thumbRadius + (stepFraction * index)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .wrapContentSize(Alignment.TopStart)
                                        .offset(x = offsetCenterX)
                                ) {
                                    Box(
                                        modifier = Modifier.offset(x = (-40).dp).width(80.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline,
                                            fontWeight = if (index == lastSnappedDepthIndex) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Раздел 2: Источник приложений
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Источник приложений",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(0, 1),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val newVal = !ruStoreOnly
                                ruStoreOnly = newVal
                                AppPreferences.setRecentFilterRuStoreOnly(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Только приложения из RuStore",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Скрывать приложения, которых нет в каталоге RuStore",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = ruStoreOnly,
                            onCheckedChange = {
                                ruStoreOnly = it
                                AppPreferences.setRecentFilterRuStoreOnly(context, it)
                            }
                        )
                    }
                }
            }

            // Раздел 3: Фильтр по умолчанию
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Фильтр по умолчанию",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = segmentedItemShape(0, 1),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Активная вкладка при входе в «Недавнее»",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        ConnectedButtonGroup(
                            items = RecentAppsFilter.entries,
                            selectedItem = defaultFilter,
                            onItemSelected = { filter ->
                                defaultFilter = filter
                                AppPreferences.setRecentDefaultFilter(context, filter)
                            },
                            labelProvider = { it.title },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatcherSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showPatcherTab by remember { mutableStateOf(AppPreferences.showPatcherTab.value) }
    var autoPatch by remember { mutableStateOf(AppPreferences.autoPatchOnInstall.value) }
    val enabledSdks by AppPreferences.enabledPatchSdks
    val allSdks = com.whitestore.data.patcher.TelemetrySdk.entries

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Патчер и телеметрия") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            item {
                Text(
                    text = "Автоматизация",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedItemShape(0, 2),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.performClick(haptic)
                                val newVal = !showPatcherTab
                                showPatcherTab = newVal
                                AppPreferences.setShowPatcherTab(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Показывать вкладку «Патчер»",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Отображать раздел патчера в нижней панели навигации",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = showPatcherTab,
                            onCheckedChange = {
                                AppHaptics.performClick(haptic)
                                showPatcherTab = it
                                AppPreferences.setShowPatcherTab(context, it)
                            }
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = segmentedItemShape(1, 2),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                AppHaptics.performClick(haptic)
                                val newVal = !autoPatch
                                autoPatch = newVal
                                AppPreferences.setAutoPatchOnInstall(context, newVal)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Автопатч при установке",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Автоматически вырезать выбранную телеметрию из APK при скачивании через WhiteStore",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = autoPatch,
                            onCheckedChange = {
                                AppHaptics.performClick(haptic)
                                autoPatch = it
                                AppPreferences.setAutoPatchOnInstall(context, it)
                            }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Модули по умолчанию (${enabledSdks.size}/${allSdks.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = {
                            AppHaptics.performClick(haptic)
                            AppPreferences.setEnabledPatchSdks(context, allSdks.map { it.id }.toSet())
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = "Выбрать все",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            AppHaptics.performClick(haptic)
                            AppPreferences.setEnabledPatchSdks(context, emptySet())
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.RemoveDone,
                            contentDescription = "Сбросить все",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            com.whitestore.data.patcher.TelemetryCategory.entries.forEach { category ->
                val catSdks = allSdks.filter { it.category == category }
                if (catSdks.isNotEmpty()) {
                    item {
                        Text(
                            text = category.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)
                        )
                    }
                    items(catSdks.size) { idx ->
                        val sdk = catSdks[idx]
                        val isEnabled = sdk.id in enabledSdks
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = segmentedItemShape(idx, catSdks.size),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        AppHaptics.performClick(haptic)
                                        AppPreferences.togglePatchSdk(context, sdk.id)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isEnabled,
                                    onCheckedChange = {
                                        AppHaptics.performClick(haptic)
                                        AppPreferences.togglePatchSdk(context, sdk.id)
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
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
                            }
                        }
                    }
                }
            }
        }
    }
}
