# WhiteStore

[![GitHub Release](https://img.shields.io/github/v/release/Rom4ik-12/WhiteStore?style=flat-square&color=007AFF)](https://github.com/Rom4ik-12/WhiteStore/releases/latest)
[![GitHub Downloads (all assets, all releases)](https://img.shields.io/github/downloads/Rom4ik-12/WhiteStore/total?style=flat-square&color=34C759)](https://github.com/Rom4ik-12/WhiteStore/releases)
[![Telegram Channel](https://img.shields.io/badge/Telegram-Канал%20проекта-24A1DE?style=flat-square&logo=telegram&logoColor=white)](https://t.me/whitestorefoss)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](LICENSE)
[![Language](https://img.shields.io/badge/Language-Kotlin%202.0-7F52FF?style=flat-square)](https://kotlinlang.org/)
[![UI Framework](https://img.shields.io/badge/UI-Jetpack%20Compose%20(M3%20Expressive)-4285F4?style=flat-square)](https://developer.android.com/jetpack/compose)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26%20(Android%208.0)-grey?style=flat-square)](https://developer.android.com)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-35%20(Android%2015)-grey?style=flat-square)](https://developer.android.com)

Автономный, легковесный и открытый клиент каталога приложений RuStore для Android. Построен на современных технологиях Jetpack Compose и Material 3 Expressive без навязчивых сервисов, рекламы, трекеров и обязательной авторизации.

**Официальный Telegram-канал проекта**: [t.me/whitestorefoss](https://t.me/whitestorefoss) — новости, анонсы релизов и обсуждение.

---

## Архитектура и стек технологий

- **Язык разработки**: Kotlin 2.0.21
- **UI Toolkit**: Jetpack Compose + Material 3 Expressive (Compose BOM 2025.04.01)
- **Архитектурный паттерн**: MVVM (Model-View-ViewModel) + Single Activity + StateFlow
- **Сетевой клиент**: OkHttp 4.12.0 c поддержкой изолированных SSL-сертификатов (Минцифры / HARICA)
- **Сериализация**: kotlinx.serialization 1.7.3 (JSON)
- **Асинхронность**: Kotlin Coroutines + Flow
- **Кеширование и оптимизация**: 
  - `AppIconLoader` с собственным LRU-кешем битмапов в памяти для мгновенной отрисовки сотен установленных пакетов без пауз сборщика мусора (GC)
  - Coil 3.1.0 с OkHttp-движком для сетевой графики и скриншотов
- **Фоновые задачи**: AlarmManager + BroadcastReceiver с проверкой типа сетевого подключения

---

## Используемые API-эндпоинты

Приложение взаимодействует с публичными API-шлюзами RuStore без необходимости ввода приватных ключей или учетных записей:

| Метод | Эндпоинт | Назначение |
|---|---|---|
| `GET` | `https://backapi.rustore.ru/applicationData/v2/search` | Поиск приложений по названию и ключевым словам с пагинацией |
| `POST` | `https://backapi.rustore.ru/applicationData/autocomplete` | Получение поисковых подсказок при вводе запроса |
| `GET` | `https://backapi.rustore.ru/applicationData/overallInfo/{packageName}` | Детальная информация: метаданные, скриншоты, версия, рейтинг и число отзывов |
| `GET` | `https://backapi.rustore.ru/applicationData/v2/download-link` | Получение прямой ссылки на загрузку универсального APK или ZIP-пакета |
| `GET` | `https://api.github.com/repos/Rom4ik-12/WhiteStore/releases/latest` | Автопроверка и доставка обновлений клиента WhiteStore |

---

## Функциональные возможности

### Каталог и поиск
- Поиск с автоматической задержкой ввода (debounce) и корректным URL-кодированием.
- Быстрые подсказки с миниатюрами и иконками прямо под поисковой строкой.
- Просмотр детальных сведений: скриншоты в полноэкранном режиме, описание, список изменений («Что нового»), рейтинг, распределение оценок и категория.

### Установка и менеджмент обновлений
- Автоматическая распаковка универсальных `.apk` из архивов `.zip` для крупных приложений.
- Прямая передача пакетов системному установщику через защищенный `FileProvider`.
- Выбор сетевого профиля для обновлений: «Любая сеть» или «Только Wi-Fi» для экономии мобильного трафика.
- Ручная и настраиваемая автоматическая проверка обновлений в фоне (выкл, 6 ч, 12 ч, 24 ч) с опциональными пуш-уведомлениями.
- Список исключений («Игнорируемые приложения») для блокировки обновлений выбранных пакетов.
- Моментальная реакция на системные события установки: статус и счетчик обновлений сбрасываются сразу после завершения инсталляции.

### Персонализация и дизайн (Material 3 Expressive)
- Отдельное подменю «Дизайн»:
  - Тема оформления: Системная, Светлая или Тёмная.
  - Динамическая палитра Material You (Android 12+) из обоев рабочего стола.
  - Ручной выбор из 6 акцентных цветов при отключенном Monet.
  - Настройка формата кнопок в списке обновлений: полноразмерная кнопка либо компактная кнопка-иконка.
  - Настройка формата версий: только целевая (`v2.0 • 45 МБ`) либо наглядный переход (`1.0 ➔ 2.0`).
  - Переключатель отображения красного бейджа со счетчиком обновлений на главной плитке.

### Оптимизация производительности
- Раздельное чтение метаданных приложений и отложенное асинхронное декодирование иконок на базе LRU-кеша `AppIconLoader`.
- Устойчивый 60/120 FPS-скролл списков установленных приложений на устройствах с более чем 100+ установленными программами.

---

## Патчер телеметрии и рекламы

В WhiteStore встроен он-девайс патчер APK, который находит и вырезает SDK телеметрии и рекламы прямо на устройстве:

- **Отдельная вкладка «Патчер»**: сканирование установленных приложений с кэшированием, фильтрами («Все», «С телеметрией», «Пропатченные», «Из RuStore») и бейджами найденных модулей в карточках.
- **Поддерживаемые SDK (14 модулей)**: `RuStore Metrics`, `AppMetrica (Яндекс)`, `MyTracker (VK)`, `OK Tracer`, `Firebase Analytics`, `Firebase Crashlytics`, `MyTarget Ads`, `VK Trackers`, `AppsFlyer`, `Adjust`, `Sentry`, `Amplitude`, `HMS Analytics`, `Meta AppEvents`.
- **Совместимость**: сохраняется работа `Google Sign-In`, `Firebase Auth`, `FCM`-уведомлений и внутренних классов конфигурации/валидации, а также встроен обход защиты `libvkcore.so` в VK.

### Результаты тестирования (20 приложений из RuStore)

Из 20 проверенных приложений в 18 найдена телеметрия (2 без телеметрии). Из 18 пропатченных приложений **15 (83%)** успешно установились и запустились без сбоев:

| # | Приложение | Package | Обнаруженная телеметрия | Заглушено методов | Статус после патча | Стартовый трафик (ориг. ➔ патч) |
|---|---|---|---|---:|---|---|
| 1 | **Духи.рф** | `com.duhishop.duhirf` | AppMetrica, Firebase | 2932 | Работает | `90.8 KB ➔ 62.4 KB` (**-31%**) |
| 2 | **Инфографика для маркетплейсов** | `com.infographics.marketplace` | AppMetrica, Tracer, RuStore | 2870 | Работает | `62.1 KB ➔ 15.3 KB` (**-75%**) |
| 3 | **Маркетплейс ММК** | `com.mmk.marketplace` | AppMetrica | 2675 | Работает | `31.8 KB ➔ 10.5 KB` (**-67%**) |
| 4 | **Prodly Маркетплейс** | `com.prodly` | Firebase, Crashlytics, AppMetrica | 162 | Работает | `88.0 KB ➔ 0 B` (**-100%**) |
| 5 | **Чики-Пики: Маркетплейс** | `com.sfera.chikipiki` | AppMetrica | 226 | Работает | `34.3 KB ➔ 11.3 KB` (**-67%**) |
| 6 | **Свой Банк** | `com.svoi.bank` | Firebase, Crashlytics, AppMetrica | 3264 | Работает | `120.1 KB ➔ 81.9 KB` (**-32%**) |
| 7 | **Wikkeo** | `com.wikkeo.wikkeo` | Sentry, AppMetrica | 5698 | Работает | `502.3 KB ➔ 466.8 KB` (**-7%**) |
| 8 | **Ренессанс Банк** | `cz.bsc.rc` | Firebase, Crashlytics, AppMetrica, RuStore | 2313 | Работает | `114.1 KB ➔ 70.8 KB` (**-38%**) |
| 9 | **ПСБ** | `logo.com.mbanking` | Firebase, RuStore | 33 | Работает | `454.7 KB ➔ 0 B` (**-100%**) |
| 10 | **AliExpress** | `ru.aliexpress.buyer` | Adjust, Firebase, Crashlytics, MyTracker, AppMetrica, Sentry, Tracer | 4534 | Работает | `171.8 KB ➔ 0 B` (**-100%**) |
| 11 | **Банк Авангард** | `ru.avangard` | Crashlytics, Tracer, RuStore | 42 | Работает | `126.9 KB ➔ 126.1 KB` (**-1%**) |
| 12 | **Банки.ру** | `ru.banki.banki` | AppsFlyer, Firebase, Crashlytics, AppMetrica, Sentry, Tracer, RuStore | 5952 | Работает | `481.6 KB ➔ 165.9 KB` (**-66%**) |
| 13 | **М.Видео** | `ru.filit.mvideo.b2c` | AppsFlyer, AppMetrica, Firebase, Crashlytics | 3435 | Работает | `77.7 KB ➔ 0 B` (**-100%**) |
| 14 | **Натали Маркетплейс** | `ru.natali37.app` | Firebase, Crashlytics | 109 | Работает | `440.0 KB ➔ 432.7 KB` (**-2%**) |
| 15 | **Джум (Joom)** | `tech.jm` | AppsFlyer, Firebase, Crashlytics, AppMetrica | 3596 | Работает | `214.0 KB ➔ 160.4 KB` (**-25%**) |
| 16 | **Mazzon** | `com.mazzon` | Firebase, AppMetrica, Sentry | 6168 | Краш (`IllegalStateException`) | — |
| 17 | **ОТП Банк Онлайн** | `ru.otpbank.mobile` | Firebase, Crashlytics, AppMetrica, RuStore | 2775 | Краш (`RuntimeException`) | — |
| 18 | **Райффайзен Банк** | `ru.raiffeisennews` | Amplitude, Sentry, Firebase, Crashlytics, MyTracker | 3016 | Краш (`SecurityException` — защита банка) | — |
| 19 | **Whola** | `com.rus.whola` | — | 0 | Телеметрия не найдена | — |
| 20 | **ПСБ Маркет** | `psb.market.app` | — | 0 | Телеметрия не найдена | — |

> **Важно:** не рекомендуется патчить «Госуслуги» (и производные государственные сервисы), а также банковские приложения — они часто используют строгую проверку подписи и целостности.

---

## Безопасность и сертификаты

Для корректной работы с российскими сервисами без риска для операционной системы:
- Сертификаты Национального удостоверяющего центра Минцифры РФ и HARICA встроены локально в ресурсы приложения.
- Сертификаты активируются строго для сетевых запросов к доменам `*.rustore.ru` через кастомный `SSLSocketFactory` и `network_security_config.xml`.
- Системное хранилище корневых сертификатов Android не модифицируется, посторонний сетевой трафик устройства не перехватывается.

---

## Сборка из исходников

### Требования
- JDK 17 (OpenJDK 17 или выше)
- Android SDK (API 35, Build-tools 35.0.0+)

### Инструкция по сборке

```bash
# Клонирование репозитория
git clone https://github.com/Rom4ik-12/WhiteStore.git
cd WhiteStore

# Сборка Debug APK
./gradlew assembleDebug

# Сборка оптимизированного Release APK
./gradlew assembleRelease
```

Собранные APK-пакеты формируются в директории:
- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

---

## Лицензия и отказ от ответственности

Проект распространяется под открытой лицензией [MIT](LICENSE).

Проект разработан исключительно в образовательных и ознакомительных целях как альтернативный интерфейс взаимодействия с открытым каталогом. WhiteStore не является официальным продуктом VK или RuStore и не использует товарные знаки третьих лиц в коммерческих целях.

---

## Сообщество

- **Telegram-канал**: [https://t.me/whitestorefoss](https://t.me/whitestorefoss)
- **Баг-трекер и предложения**: [GitHub Issues](https://github.com/Rom4ik-12/WhiteStore/issues)
