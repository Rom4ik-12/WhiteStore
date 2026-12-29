<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/readme/hero-dark.svg">
  <img src="assets/readme/hero-light.svg" width="100%" alt="WhiteStore — клиент RuStore в Material 3 Expressive">
</picture>

<br/>
<br/>

<a href="https://github.com/Rom4ik-12/WhiteStore/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/btn-download-dark.svg"><img src="assets/readme/btn-download-light.svg" height="44" alt="Скачать APK"></picture></a>&#8202;<a href="https://t.me/whitestorefoss"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/btn-tg-dark.svg"><img src="assets/readme/btn-tg-light.svg" height="44" alt="Telegram"></picture></a>&#8202;<a href="https://github.com/Rom4ik-12/WhiteStore/issues"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/btn-issues-dark.svg"><img src="assets/readme/btn-issues-light.svg" height="44" alt="Issues"></picture></a>

<br/>
<br/>

<p align="center">
  <img src="assets/readme/screens/home.png" width="24%" alt="Каталог"/>&nbsp;<img src="assets/readme/screens/detail.png" width="24%" alt="Карточка приложения"/>&nbsp;<img src="assets/readme/screens/patcher.png" width="24%" alt="Патчер телеметрии"/>&nbsp;<img src="assets/readme/screens/updates.png" width="24%" alt="Обновления"/>
</p>

</div>

---

## Возможности

<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/readme/features-dark.svg">
  <img src="assets/readme/features-light.svg" width="100%" alt="Возможности WhiteStore">
</picture>

</div>

## Патчер телеметрии и рекламы

Встроенный патчер APK (на базе `smali-dexlib2` и `apksig`) находит и заглушает **14 трекинг- и рекламных SDK** прямо на устройстве, сохраняя `Google Sign-In`, `Firebase Auth`, `FCM`-уведомления и обходя защиту `libvkcore.so` в VK. В тесте на 20 приложениях из RuStore телеметрия нашлась в 18 — из них **15 (83%)** успешно запустились после патча, а стартовый трафик снизился на **1–100%**.

`RuStore Metrics` · `AppMetrica` · `MyTracker` · `OK Tracer` · `Firebase Analytics` · `Crashlytics` · `MyTarget` · `VK Trackers` · `AppsFlyer` · `Adjust` · `Sentry` · `Amplitude` · `HMS Analytics` · `Meta AppEvents`

> Не рекомендуется патчить «Госуслуги» (и производные государственные сервисы), а также банковские приложения — они часто используют строгую проверку подписи и целостности.

<details>
<summary><b>Результаты тестирования (20 приложений)</b></summary>
<br/>

| # | Приложение | Package | Обнаруженная телеметрия | Заглушено методов | Статус | Стартовый трафик (ориг. ➔ патч) |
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

</details>

<details>
<summary><b>Стек, API-эндпоинты и безопасность</b></summary>
<br/>

- **UI / Архитектура**: Kotlin 2.0.21 · Jetpack Compose (BOM `2025.04.01`) · Material 3 `1.5.0-alpha11` (Expressive) · `graphics-shapes` · MVVM + `StateFlow`
- **Сеть и данные**: OkHttp `4.12.0` · `kotlinx.serialization` `1.7.3` · Coil `3.1.0` · LRU-кеш `AppIconLoader` · `AlarmManager`
- **Патчер и установка**: `smali-dexlib2` `3.0.9` · `apksig` `8.7.3` · Shizuku `13.1.5` · `FileProvider`

| Метод | Эндпоинт | Назначение |
|---|---|---|
| `GET` | `https://backapi.rustore.ru/applicationData/v2/search` | Поиск приложений с пагинацией |
| `POST` | `https://backapi.rustore.ru/applicationData/autocomplete` | Поисковые подсказки |
| `GET` | `https://backapi.rustore.ru/applicationData/overallInfo/{packageName}` | Метаданные, скриншоты, версия, рейтинг |
| `GET` | `https://backapi.rustore.ru/applicationData/v2/download-link` | Прямая ссылка на APK или ZIP |
| `GET` | `https://api.github.com/repos/Rom4ik-12/WhiteStore/releases/latest` | Автопроверка обновлений WhiteStore |

- **Сертификаты**: НУЦ Минцифры РФ и HARICA встроены локально и применяются строго к `*.rustore.ru` через кастомный `SSLSocketFactory` и `network_security_config.xml`. Системное хранилище Android не изменяется.

</details>

## Сборка

Требования: **JDK 17+**, **Android SDK (API 35, Build-tools 35.0.0+)**.

```bash
git clone https://github.com/Rom4ik-12/WhiteStore.git
cd WhiteStore

./gradlew assembleDebug    # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease  # app/build/outputs/apk/release/app-release.apk
```

<br/>

<div align="center">
  <sub>Лицензия <a href="LICENSE">MIT</a> · только для образовательных и ознакомительных целей · не является официальным продуктом VK или RuStore</sub><br/>
  <sub><a href="https://t.me/whitestorefoss">Telegram-канал</a> · <a href="https://github.com/Rom4ik-12/WhiteStore/issues">Баг-трекер</a> · <a href="https://github.com/Rom4ik-12/WhiteStore/releases/latest">Релизы</a></sub>
</div>
