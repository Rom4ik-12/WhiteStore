package com.whitestore.data.patcher

enum class TelemetryCategory(val title: String) {
    TELEMETRY("Телеметрия"),
    CRASH_REPORTING("Краш-репорты"),
    ADS("Рекламные SDK")
}

enum class TelemetrySdk(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val category: TelemetryCategory,
    val dexPrefixes: List<String>,
    val enabledByDefault: Boolean = true
) {
    RUSTORE_METRICS(
        id = "rustore_metrics",
        displayName = "RuStore Metrics",
        shortLabel = "RuStore",
        description = "Отправка телеметрии и аналитики в RuStore SDK",
        category = TelemetryCategory.TELEMETRY,
        dexPrefixes = listOf(
            "Lru/rustore/sdk/metrics/",
            "Lru/rustore/sdk/analytics/",
            "Lru/rustore/sdk/tracer/"
        )
    ),
    APPMETRICA(
        id = "appmetrica",
        displayName = "AppMetrica (Яндекс)",
        shortLabel = "AppMetrica",
        description = "Сбор событий, сессий, идентификаторов устройства и локации",
        category = TelemetryCategory.TELEMETRY,
        dexPrefixes = listOf(
            "Lio/appmetrica/analytics/",
            "Lcom/yandex/metrica/"
        )
    ),
    MYTRACKER(
        id = "mytracker",
        displayName = "MyTracker (VK)",
        shortLabel = "MyTracker",
        description = "Трекинг установок, событий, платежей и атрибуции",
        category = TelemetryCategory.TELEMETRY,
        dexPrefixes = listOf(
            "Lcom/my/tracker/"
        )
    ),
    TRACER(
        id = "tracer",
        displayName = "OK Tracer",
        shortLabel = "Tracer",
        description = "Профайлинг производительности и отправка дампов",
        category = TelemetryCategory.CRASH_REPORTING,
        dexPrefixes = listOf(
            "Lru/ok/tracer/"
        )
    ),
    FIREBASE_ANALYTICS(
        id = "firebase_analytics",
        displayName = "Firebase Analytics",
        shortLabel = "Firebase",
        description = "Аналитика экранов и событий (Auth и FCM не затрагиваются)",
        category = TelemetryCategory.TELEMETRY,
        dexPrefixes = listOf(
            "Lcom/google/firebase/analytics/"
        )
    ),
    FIREBASE_CRASHLYTICS(
        id = "firebase_crashlytics",
        displayName = "Firebase Crashlytics",
        shortLabel = "Crashlytics",
        description = "Отправка отчётов о сбоях и логов в Google",
        category = TelemetryCategory.CRASH_REPORTING,
        dexPrefixes = listOf(
            "Lcom/google/firebase/crashlytics/"
        )
    ),
    MYTARGET(
        id = "mytarget",
        displayName = "MyTarget Ads",
        shortLabel = "MyTarget",
        description = "Рекламный SDK и биддинг-токены VK / Mail.ru",
        category = TelemetryCategory.ADS,
        dexPrefixes = listOf(
            "Lcom/my/target/"
        )
    ),
    VK_TRACKERS(
        id = "vk_trackers",
        displayName = "VK Trackers",
        shortLabel = "VK Metrics",
        description = "Внутренние трекеры событий приложений VK",
        category = TelemetryCategory.TELEMETRY,
        dexPrefixes = listOf(
            "Lcom/vk/metrics/eventtracking/"
        )
    ),
    APPSFLYER(
        id = "appsflyer",
        displayName = "AppsFlyer",
        shortLabel = "AppsFlyer",
        description = "Атрибуция установок и поведенческая аналитика",
        category = TelemetryCategory.TELEMETRY,
        dexPrefixes = listOf(
            "Lcom/appsflyer/"
        )
    ),
    ADJUST(
        id = "adjust",
        displayName = "Adjust",
        shortLabel = "Adjust",
        description = "Мобильная атрибуция и трекинг событий",
        category = TelemetryCategory.TELEMETRY,
        dexPrefixes = listOf(
            "Lcom/adjust/sdk/"
        )
    ),
    SENTRY(
        id = "sentry",
        displayName = "Sentry",
        shortLabel = "Sentry",
        description = "Мониторинг ошибок и трассировка сессий",
        category = TelemetryCategory.CRASH_REPORTING,
        dexPrefixes = listOf(
            "Lio/sentry/"
        )
    ),
    AMPLITUDE(
        id = "amplitude",
        displayName = "Amplitude",
        shortLabel = "Amplitude",
        description = "Продуктовая аналитика действий пользователя",
        category = TelemetryCategory.TELEMETRY,
        dexPrefixes = listOf(
            "Lcom/amplitude/api/",
            "Lcom/amplitude/android/"
        )
    ),
    HUAWEI_ANALYTICS(
        id = "huawei_analytics",
        displayName = "HMS Analytics",
        shortLabel = "HMS",
        description = "Аналитика Huawei Mobile Services",
        category = TelemetryCategory.TELEMETRY,
        dexPrefixes = listOf(
            "Lcom/huawei/hms/analytics/"
        )
    ),
    FACEBOOK_EVENTS(
        id = "facebook_events",
        displayName = "Meta AppEvents",
        shortLabel = "Meta SDK",
        description = "Трекинг событий и покупок Facebook SDK",
        category = TelemetryCategory.TELEMETRY,
        dexPrefixes = listOf(
            "Lcom/facebook/appevents/"
        )
    )
}
