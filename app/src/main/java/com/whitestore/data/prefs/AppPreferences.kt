package com.whitestore.data.prefs

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.edit

enum class AutoCheckInterval(val title: String, val hours: Long) {
    OFF("Выключено", 0),
    HOURS_6("Каждые 6 часов", 6),
    HOURS_12("Каждые 12 часов", 12),
    HOURS_24("Раз в сутки", 24)
}

enum class UpdateNetworkMode(val title: String) {
    ANY("Любое подключение"),
    WIFI_ONLY("Только по Wi-Fi"),
    CELLULAR_ONLY("Только по мобильной сети")
}

enum class BadgeShape(val title: String) {
    CIRCLE("Круг"),
    COOKIE("Печенька"),
    SQUIRCLE("Мягкий квадрат"),
    SLANTED("Асимметричный"),
    DIAMOND("Ромб"),
    STAR("Звезда")
}

enum class BadgeColor(val title: String, val colorValue: Long) {
    RED("Красный", 0xFFE53935),
    PRIMARY("Синий", 0xFF0077FF),
    PURPLE("Фиолетовый", 0xFF7C4DFF),
    GREEN("Зеленый", 0xFF00C853),
    ORANGE("Оранжевый", 0xFFFF6D00),
    PINK("Розовый", 0xFFE91E63)
}

enum class RecentAppsFilter(val title: String) {
    ALL("Все"),
    UPDATED("Обновленные"),
    INSTALLED("Установленные")
}

enum class RecentHistoryDepth(val title: String, val shortLabel: String, val durationMs: Long) {
    DAY_1("1 день", "1 дн", 24L * 3600 * 1000L),
    WEEK_1("1 неделя", "1 нед", 7L * 24 * 3600 * 1000L),
    MONTH_1("1 месяц", "1 мес", 30L * 24 * 3600 * 1000L),
    MONTH_3("3 месяца", "3 мес", 90L * 24 * 3600 * 1000L),
    YEAR_1("1 год", "1 год", 365L * 24 * 3600 * 1000L),
    UNLIMITED("Без ограничений", "Вся", 0L)
}

enum class DownloadProgressFormat(val title: String) {
    PERCENT("Проценты"),
    BYTES("Размер"),
    BOTH("Оба")
}

object AppPreferences {
    private const val PREFS_NAME = "whitestore_app_prefs"
    private const val KEY_OPEN_AFTER_INSTALL = "open_after_install"
    private const val KEY_IGNORED_PACKAGES = "ignored_packages"
    private const val KEY_AUTO_CHECK_INTERVAL = "auto_check_interval"
    private const val KEY_AUTO_CHECK_NOTIFY = "auto_check_notify"
    private const val KEY_LAST_UPDATE_CHECK_TIME = "last_update_check_time"
    private const val KEY_SHOW_INITIAL_VERSION = "show_initial_version"
    private const val KEY_USE_ICON_UPDATE_BUTTON = "use_icon_update_button"
    private const val KEY_SHOW_WHITESTORE_UPDATE_CARD = "show_whitestore_update_card"
    private const val KEY_SHOW_UPDATE_COUNT_BADGE = "show_update_count_badge"
    private const val KEY_UPDATE_BADGE_SHAPE = "update_badge_shape"
    private const val KEY_UPDATE_BADGE_COLOR = "update_badge_color"
    private const val KEY_UPDATE_BADGE_MATCH_THEME = "update_badge_match_theme"
    private const val KEY_UPDATE_NETWORK_MODE = "update_network_mode"
    private const val KEY_MAX_CACHE_SIZE_MB = "max_cache_size_mb"
    private const val KEY_DELETE_APK_AFTER_INSTALL = "delete_apk_after_install"
    private const val KEY_DOWNLOAD_SPEED_LIMIT_KB = "download_speed_limit_kb"
    private const val KEY_SHOW_DOWNLOAD_SPEED = "show_download_speed"
    private const val KEY_DOWNLOAD_PROGRESS_FORMAT = "download_progress_format"
    private const val KEY_OPEN_MY_APPS_ON_START = "open_my_apps_on_start"
    private const val KEY_RECENT_FILTER_RUSTORE_ONLY = "recent_filter_rustore_only"
    private const val KEY_RECENT_DEFAULT_FILTER = "recent_default_filter"
    private const val KEY_RECENT_HISTORY_DEPTH = "recent_history_depth"
    private const val KEY_APP_ICON = "app_icon"

    // Home screen customisation keys
    private const val KEY_HOME_SHOW_HEADER_SUBTITLE = "home_show_header_subtitle"
    private const val KEY_HOME_SHOW_SEARCH_BAR = "home_show_search_bar"
    private const val KEY_HOME_SHOW_CATEGORY_CHIPS = "home_show_category_chips"
    private const val KEY_HOME_SHOW_FEATURED_CAROUSEL = "home_show_featured_carousel"
    private const val KEY_HOME_SHOW_RECOMMENDED_SECTION = "home_show_recommended_section"
    private const val KEY_HOME_SHOW_NEW_APPS_SECTION = "home_show_new_apps_section"
    private const val KEY_HOME_SHOW_GAMES_SECTION = "home_show_games_section"
    private const val KEY_HOME_CATALOG_STYLE = "home_catalog_style" // "LIST" or "GRID"
    private const val KEY_HOME_SHOW_APP_DEVELOPER = "home_show_app_developer"
    private const val KEY_HOME_SHOW_APP_RATING = "home_show_app_rating"
    private const val KEY_HOME_SHOW_APP_SIZE = "home_show_app_size"

    // Patcher keys
    private const val KEY_AUTO_PATCH_ON_INSTALL = "auto_patch_on_install"
    private const val KEY_ENABLED_PATCH_SDKS = "enabled_patch_sdks"
    private const val KEY_USE_SHIZUKU_INSTALLER = "use_shizuku_installer"
    private const val KEY_USE_ROOT_INSTALLER = "use_root_installer"
    private const val KEY_PATCHER_WARNING_SHOWN = "patcher_warning_shown"
    private const val KEY_SHOW_PATCHER_TAB = "show_patcher_tab"
    private const val KEY_SPOOF_VPN_BY_DEFAULT = "spoof_vpn_by_default"

    val openAfterInstall = mutableStateOf(false)
    val deleteApkAfterInstall = mutableStateOf(false)
    val ignoredPackages = mutableStateOf<Set<String>>(emptySet())
    val autoCheckInterval = mutableStateOf(AutoCheckInterval.OFF)
    val autoCheckNotify = mutableStateOf(true)
    val lastUpdateCheckTime = mutableStateOf(0L)
    val showInitialVersion = mutableStateOf(false)
    val useIconUpdateButton = mutableStateOf(true)
    val showWhiteStoreUpdateCard = mutableStateOf(true)
    val showUpdateCountBadge = mutableStateOf(true)
    val updateBadgeShape = mutableStateOf(BadgeShape.COOKIE)
    val updateBadgeColor = mutableStateOf(BadgeColor.RED)
    val updateBadgeMatchTheme = mutableStateOf(false)
    val updateNetworkMode = mutableStateOf(UpdateNetworkMode.ANY)
    val maxCacheSizeMb = mutableStateOf(1024) // 1024 MB (1 GB) default. 0 = Unlimited.
    val downloadSpeedLimitKb = mutableStateOf(0) // 0 = No speed limit, otherwise KB/s (e.g. 512, 1024, 2048, 5120)
    val showDownloadSpeed = mutableStateOf(true)
    val downloadProgressFormat = mutableStateOf(DownloadProgressFormat.BOTH)
    val openMyAppsOnStart = mutableStateOf(false)
    val recentFilterRuStoreOnly = mutableStateOf(false)
    val recentDefaultFilter = mutableStateOf(RecentAppsFilter.ALL)
    val recentHistoryDepth = mutableStateOf(RecentHistoryDepth.MONTH_3)
    val appIcon = mutableStateOf("CLASSIC")

    // Home screen customisation states
    val homeShowHeaderSubtitle = mutableStateOf(true)
    val homeShowSearchBar = mutableStateOf(true)
    val homeShowCategoryChips = mutableStateOf(true)
    val homeShowFeaturedCarousel = mutableStateOf(true)
    val homeShowRecommendedSection = mutableStateOf(true)
    val homeShowNewAppsSection = mutableStateOf(false)
    val homeShowGamesSection = mutableStateOf(false)
    val homeCatalogStyle = mutableStateOf("LIST") // "LIST" or "GRID"
    val homeShowAppDeveloper = mutableStateOf(true)
    val homeShowAppRating = mutableStateOf(true)
    val homeShowAppSize = mutableStateOf(true)

    // Patcher states
    val autoPatchOnInstall = mutableStateOf(false)
    val useShizukuInstaller = mutableStateOf(false)
    val useRootInstaller = mutableStateOf(false)
    val patcherWarningShown = mutableStateOf(false)
    val showPatcherTab = mutableStateOf(true)
    val spoofVpnByDefault = mutableStateOf(false)
    val enabledPatchSdks = mutableStateOf(
        com.whitestore.data.patcher.TelemetrySdk.entries
            .filter { it.enabledByDefault }
            .map { it.id }
            .toSet()
    )

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        openAfterInstall.value = prefs.getBoolean(KEY_OPEN_AFTER_INSTALL, false)
        deleteApkAfterInstall.value = prefs.getBoolean(KEY_DELETE_APK_AFTER_INSTALL, false)
        ignoredPackages.value = prefs.getStringSet(KEY_IGNORED_PACKAGES, emptySet())?.toSet() ?: emptySet()
        val savedInterval = prefs.getString(KEY_AUTO_CHECK_INTERVAL, AutoCheckInterval.OFF.name) ?: AutoCheckInterval.OFF.name
        autoCheckInterval.value = try {
            AutoCheckInterval.valueOf(savedInterval)
        } catch (e: Exception) {
            AutoCheckInterval.OFF
        }
        autoCheckNotify.value = prefs.getBoolean(KEY_AUTO_CHECK_NOTIFY, true)
        lastUpdateCheckTime.value = prefs.getLong(KEY_LAST_UPDATE_CHECK_TIME, 0L)
        showInitialVersion.value = prefs.getBoolean(KEY_SHOW_INITIAL_VERSION, false)
        useIconUpdateButton.value = prefs.getBoolean(KEY_USE_ICON_UPDATE_BUTTON, true)
        showWhiteStoreUpdateCard.value = prefs.getBoolean(KEY_SHOW_WHITESTORE_UPDATE_CARD, true)
        showUpdateCountBadge.value = prefs.getBoolean(KEY_SHOW_UPDATE_COUNT_BADGE, true)
        val savedBadgeShape = prefs.getString(KEY_UPDATE_BADGE_SHAPE, BadgeShape.COOKIE.name) ?: BadgeShape.COOKIE.name
        updateBadgeShape.value = try {
            BadgeShape.valueOf(savedBadgeShape)
        } catch (e: Exception) {
            BadgeShape.COOKIE
        }
        val savedBadgeColor = prefs.getString(KEY_UPDATE_BADGE_COLOR, BadgeColor.RED.name) ?: BadgeColor.RED.name
        updateBadgeColor.value = try {
            BadgeColor.valueOf(savedBadgeColor)
        } catch (e: Exception) {
            BadgeColor.RED
        }
        updateBadgeMatchTheme.value = prefs.getBoolean(KEY_UPDATE_BADGE_MATCH_THEME, false)
        val savedNetworkMode = prefs.getString(KEY_UPDATE_NETWORK_MODE, UpdateNetworkMode.ANY.name) ?: UpdateNetworkMode.ANY.name
        updateNetworkMode.value = try {
            UpdateNetworkMode.valueOf(savedNetworkMode)
        } catch (e: Exception) {
            UpdateNetworkMode.ANY
        }
        maxCacheSizeMb.value = prefs.getInt(KEY_MAX_CACHE_SIZE_MB, 1024)
        downloadSpeedLimitKb.value = prefs.getInt(KEY_DOWNLOAD_SPEED_LIMIT_KB, 0)
        showDownloadSpeed.value = prefs.getBoolean(KEY_SHOW_DOWNLOAD_SPEED, true)
        val savedProgressFormat = prefs.getString(KEY_DOWNLOAD_PROGRESS_FORMAT, DownloadProgressFormat.BOTH.name) ?: DownloadProgressFormat.BOTH.name
        downloadProgressFormat.value = try {
            DownloadProgressFormat.valueOf(savedProgressFormat)
        } catch (e: Exception) {
            DownloadProgressFormat.BOTH
        }
        openMyAppsOnStart.value = prefs.getBoolean(KEY_OPEN_MY_APPS_ON_START, false)
        recentFilterRuStoreOnly.value = prefs.getBoolean(KEY_RECENT_FILTER_RUSTORE_ONLY, false)
        val savedRecentFilter = prefs.getString(KEY_RECENT_DEFAULT_FILTER, RecentAppsFilter.ALL.name) ?: RecentAppsFilter.ALL.name
        recentDefaultFilter.value = try {
            RecentAppsFilter.valueOf(savedRecentFilter)
        } catch (e: Exception) {
            RecentAppsFilter.ALL
        }
        val savedHistoryDepth = prefs.getString(KEY_RECENT_HISTORY_DEPTH, RecentHistoryDepth.MONTH_3.name) ?: RecentHistoryDepth.MONTH_3.name
        recentHistoryDepth.value = try {
            RecentHistoryDepth.valueOf(savedHistoryDepth)
        } catch (e: Exception) {
            RecentHistoryDepth.MONTH_3
        }
        appIcon.value = prefs.getString(KEY_APP_ICON, "CLASSIC") ?: "CLASSIC"

        // Home customisation
        homeShowHeaderSubtitle.value = prefs.getBoolean(KEY_HOME_SHOW_HEADER_SUBTITLE, true)
        homeShowSearchBar.value = prefs.getBoolean(KEY_HOME_SHOW_SEARCH_BAR, true)
        homeShowCategoryChips.value = prefs.getBoolean(KEY_HOME_SHOW_CATEGORY_CHIPS, true)
        homeShowFeaturedCarousel.value = prefs.getBoolean(KEY_HOME_SHOW_FEATURED_CAROUSEL, true)
        homeShowRecommendedSection.value = prefs.getBoolean(KEY_HOME_SHOW_RECOMMENDED_SECTION, true)
        homeShowNewAppsSection.value = prefs.getBoolean(KEY_HOME_SHOW_NEW_APPS_SECTION, false)
        homeShowGamesSection.value = prefs.getBoolean(KEY_HOME_SHOW_GAMES_SECTION, false)
        homeCatalogStyle.value = prefs.getString(KEY_HOME_CATALOG_STYLE, "LIST") ?: "LIST"
        homeShowAppDeveloper.value = prefs.getBoolean(KEY_HOME_SHOW_APP_DEVELOPER, true)
        homeShowAppRating.value = prefs.getBoolean(KEY_HOME_SHOW_APP_RATING, true)
        homeShowAppSize.value = prefs.getBoolean(KEY_HOME_SHOW_APP_SIZE, true)

        // Patcher
        autoPatchOnInstall.value = prefs.getBoolean(KEY_AUTO_PATCH_ON_INSTALL, false)
        useShizukuInstaller.value = prefs.getBoolean(KEY_USE_SHIZUKU_INSTALLER, false)
        useRootInstaller.value = prefs.getBoolean(KEY_USE_ROOT_INSTALLER, false)
        patcherWarningShown.value = prefs.getBoolean(KEY_PATCHER_WARNING_SHOWN, false)
        showPatcherTab.value = prefs.getBoolean(KEY_SHOW_PATCHER_TAB, true)
        spoofVpnByDefault.value = prefs.getBoolean(KEY_SPOOF_VPN_BY_DEFAULT, false)
        val defaultSdks = com.whitestore.data.patcher.TelemetrySdk.entries
            .filter { it.enabledByDefault }
            .map { it.id }
            .toSet()
        enabledPatchSdks.value = prefs.getStringSet(KEY_ENABLED_PATCH_SDKS, defaultSdks)?.toSet() ?: defaultSdks
    }

    fun setAutoPatchOnInstall(context: Context, value: Boolean) {
        autoPatchOnInstall.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_AUTO_PATCH_ON_INSTALL, value) }
    }

    fun setUseShizukuInstaller(context: Context, value: Boolean) {
        useShizukuInstaller.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_USE_SHIZUKU_INSTALLER, value) }
    }

    fun setUseRootInstaller(context: Context, value: Boolean) {
        useRootInstaller.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_USE_ROOT_INSTALLER, value) }
    }

    fun setShowPatcherTab(context: Context, value: Boolean) {
        showPatcherTab.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_SHOW_PATCHER_TAB, value) }
    }

    fun setSpoofVpnByDefault(context: Context, value: Boolean) {
        spoofVpnByDefault.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_SPOOF_VPN_BY_DEFAULT, value) }
    }

    fun setPatcherWarningShown(context: Context, value: Boolean) {
        patcherWarningShown.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_PATCHER_WARNING_SHOWN, value) }
    }

    fun setEnabledPatchSdks(context: Context, sdks: Set<String>) {
        enabledPatchSdks.value = sdks
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putStringSet(KEY_ENABLED_PATCH_SDKS, sdks) }
    }

    fun togglePatchSdk(context: Context, sdkId: String) {
        val current = enabledPatchSdks.value.toMutableSet()
        if (current.contains(sdkId)) current.remove(sdkId) else current.add(sdkId)
        setEnabledPatchSdks(context, current)
    }

    fun getSelectedTelemetrySdks(): Set<com.whitestore.data.patcher.TelemetrySdk> {
        val ids = enabledPatchSdks.value
        return com.whitestore.data.patcher.TelemetrySdk.entries.filter { it.id in ids }.toSet()
    }

    fun setOpenAfterInstall(context: Context, value: Boolean) {
        openAfterInstall.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_OPEN_AFTER_INSTALL, value) }
    }

    fun setOpenMyAppsOnStart(context: Context, value: Boolean) {
        openMyAppsOnStart.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_OPEN_MY_APPS_ON_START, value) }
    }

    fun setRecentFilterRuStoreOnly(context: Context, value: Boolean) {
        recentFilterRuStoreOnly.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_RECENT_FILTER_RUSTORE_ONLY, value) }
    }

    fun setRecentDefaultFilter(context: Context, filter: RecentAppsFilter) {
        recentDefaultFilter.value = filter
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_RECENT_DEFAULT_FILTER, filter.name) }
    }

    fun setRecentHistoryDepth(context: Context, depth: RecentHistoryDepth) {
        recentHistoryDepth.value = depth
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_RECENT_HISTORY_DEPTH, depth.name) }
    }

    fun setDeleteApkAfterInstall(context: Context, value: Boolean) {
        deleteApkAfterInstall.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_DELETE_APK_AFTER_INSTALL, value) }
    }

    fun toggleIgnorePackage(context: Context, packageName: String) {
        val current = ignoredPackages.value.toMutableSet()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            current.add(packageName)
        }
        ignoredPackages.value = current
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putStringSet(KEY_IGNORED_PACKAGES, current) }
    }

    fun removeIgnoredPackage(context: Context, packageName: String) {
        val current = ignoredPackages.value.toMutableSet()
        if (current.remove(packageName)) {
            ignoredPackages.value = current
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit { putStringSet(KEY_IGNORED_PACKAGES, current) }
        }
    }

    fun setAutoCheckInterval(context: Context, interval: AutoCheckInterval) {
        autoCheckInterval.value = interval
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_AUTO_CHECK_INTERVAL, interval.name) }
    }

    fun setAutoCheckNotify(context: Context, notify: Boolean) {
        autoCheckNotify.value = notify
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_AUTO_CHECK_NOTIFY, notify) }
    }

    fun setLastUpdateCheckTime(context: Context, timeMillis: Long) {
        lastUpdateCheckTime.value = timeMillis
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putLong(KEY_LAST_UPDATE_CHECK_TIME, timeMillis) }
    }

    fun setShowInitialVersion(context: Context, value: Boolean) {
        showInitialVersion.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_SHOW_INITIAL_VERSION, value) }
    }

    fun setUseIconUpdateButton(context: Context, value: Boolean) {
        useIconUpdateButton.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_USE_ICON_UPDATE_BUTTON, value) }
    }

    fun setShowWhiteStoreUpdateCard(context: Context, value: Boolean) {
        showWhiteStoreUpdateCard.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_SHOW_WHITESTORE_UPDATE_CARD, value) }
    }

    fun setShowUpdateCountBadge(context: Context, value: Boolean) {
        showUpdateCountBadge.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_SHOW_UPDATE_COUNT_BADGE, value) }
    }

    fun setUpdateBadgeShape(context: Context, shape: BadgeShape) {
        updateBadgeShape.value = shape
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_UPDATE_BADGE_SHAPE, shape.name) }
    }

    fun setUpdateBadgeColor(context: Context, color: BadgeColor) {
        updateBadgeColor.value = color
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_UPDATE_BADGE_COLOR, color.name) }
    }

    fun setUpdateBadgeMatchTheme(context: Context, value: Boolean) {
        updateBadgeMatchTheme.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_UPDATE_BADGE_MATCH_THEME, value) }
    }

    fun setUpdateNetworkMode(context: Context, mode: UpdateNetworkMode) {
        updateNetworkMode.value = mode
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_UPDATE_NETWORK_MODE, mode.name) }
    }

    fun setMaxCacheSizeMb(context: Context, limitMb: Int) {
        maxCacheSizeMb.value = limitMb
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putInt(KEY_MAX_CACHE_SIZE_MB, limitMb) }
    }

    fun setDownloadSpeedLimitKb(context: Context, speedKb: Int) {
        downloadSpeedLimitKb.value = speedKb
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putInt(KEY_DOWNLOAD_SPEED_LIMIT_KB, speedKb) }
    }

    fun setHomeShowHeaderSubtitle(context: Context, value: Boolean) {
        homeShowHeaderSubtitle.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_HOME_SHOW_HEADER_SUBTITLE, value) }
    }

    fun setHomeShowSearchBar(context: Context, value: Boolean) {
        homeShowSearchBar.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_HOME_SHOW_SEARCH_BAR, value) }
    }

    fun setHomeShowCategoryChips(context: Context, value: Boolean) {
        homeShowCategoryChips.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_HOME_SHOW_CATEGORY_CHIPS, value) }
    }

    fun setHomeShowFeaturedCarousel(context: Context, value: Boolean) {
        homeShowFeaturedCarousel.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_HOME_SHOW_FEATURED_CAROUSEL, value) }
    }

    fun setHomeShowRecommendedSection(context: Context, value: Boolean) {
        homeShowRecommendedSection.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_HOME_SHOW_RECOMMENDED_SECTION, value) }
    }

    fun setHomeShowNewAppsSection(context: Context, value: Boolean) {
        homeShowNewAppsSection.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_HOME_SHOW_NEW_APPS_SECTION, value) }
    }

    fun setHomeShowGamesSection(context: Context, value: Boolean) {
        homeShowGamesSection.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_HOME_SHOW_GAMES_SECTION, value) }
    }

    fun setHomeCatalogStyle(context: Context, value: String) {
        homeCatalogStyle.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_HOME_CATALOG_STYLE, value) }
    }

    fun setHomeShowAppDeveloper(context: Context, value: Boolean) {
        homeShowAppDeveloper.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_HOME_SHOW_APP_DEVELOPER, value) }
    }

    fun setHomeShowAppRating(context: Context, value: Boolean) {
        homeShowAppRating.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_HOME_SHOW_APP_RATING, value) }
    }

    fun setHomeShowAppSize(context: Context, value: Boolean) {
        homeShowAppSize.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_HOME_SHOW_APP_SIZE, value) }
    }

    fun setShowDownloadSpeed(context: Context, value: Boolean) {
        showDownloadSpeed.value = value
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putBoolean(KEY_SHOW_DOWNLOAD_SPEED, value) }
    }

    fun setDownloadProgressFormat(context: Context, format: DownloadProgressFormat) {
        downloadProgressFormat.value = format
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_DOWNLOAD_PROGRESS_FORMAT, format.name) }
    }

    fun setAppIcon(context: Context, icon: String) {
        appIcon.value = icon
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_APP_ICON, icon) }
    }
}
