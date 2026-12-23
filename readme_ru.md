<div align="center">
  <img src="assets/logo.png" alt="Логотип MasterDnsVPN MDV-HN" width="112" height="112" />

  <h1>Android-клиент MasterDnsVPN</h1>
  <p><strong>Редакция MDV-HN</strong> — современный Android-клиент на Kotlin и Jetpack Compose поверх сетевого Go-ядра MasterDnsVPN со встроенным мостом gVisor TUN.</p>

  <p>
    <a href="https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/actions/workflows/android-ci.yml">
      <img src="https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/actions/workflows/android-ci.yml/badge.svg" alt="Android CI" />
    </a>
    <a href="https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/actions/workflows/go-test.yml">
      <img src="https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/actions/workflows/go-test.yml/badge.svg" alt="Go Tests" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT" />
    </a>
    <img src="https://img.shields.io/badge/Android-5.0%2B%20(API%2021%E2%80%9336)-3DDC84?logo=android&logoColor=white" alt="Android 5.0+" />
    <img src="https://img.shields.io/badge/Go-1.25%2B-00ADD8?logo=go&logoColor=white" alt="Go 1.25+" />
    <img src="https://img.shields.io/badge/Engine-v2026.11.18.210322--7198b45-0EA5E9" alt="Версия ядра" />
    <img src="https://img.shields.io/badge/Locales-EN%20%7C%20FA%20%7C%20ZH--CN%20%7C%20RU-6366F1" alt="Поддерживаемые языки" />
  </p>

  <p>
    <a href="readme.md">English</a> | <a href="readme_fa.md">فارسی</a> | <a href="readme_zh.md">简体中文</a> | <strong>Русский</strong>
  </p>

  <p>
    <a href="#скриншоты">Скриншоты</a> •
    <a href="#возможности">Возможности</a> •
    <a href="#архитектура">Архитектура</a> •
    <a href="#скачивание-и-установка">Скачать</a> •
    <a href="#быстрый-старт">Быстрый старт</a> •
    <a href="#справочник-конфигурации">Конфигурация</a> •
    <a href="#сборка-из-исходного-кода">Сборка</a> •
    <a href="#устранение-неполадок">Устранение неполадок</a>
  </p>
</div>

---

## Обзор

**Android-клиент MasterDnsVPN (редакция MDV-HN)** переносит экосистему DNS-туннелирования [MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN) на Android с адаптивным и доступным интерфейсом **Material 3 / Jetpack Compose**. Приложение получает телеметрию в реальном времени напрямую из Go-ядра, поддерживает управление профилями и подписками, работу с QR-кодами и TOML, раздачу интернета в локальной сети (LAN) и локализацию на четыре языка (включая нативный RTL для персидского).

### Апстрим и область ответственности репозитория

| Компонент | Подробности |
| :--- | :--- |
| **Апстрим-ядро** | [`masterking32/MasterDnsVPN`](https://github.com/masterking32/MasterDnsVPN) (встроенный движок `v2026.11.18.210322-7198b45`) |
| **Репозиторий Android-клиента** | [`Hidden-Node/MasterDnsVPN-AndroidClient`](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient) |
| **Канал в Telegram** | [`t.me/masterdnsvpn`](https://t.me/masterdnsvpn) |
| **Интеграция ядра** | Go-ядро + стек `gVisor` компилируются через `gomobile` в `android/app/libs/masterdnsvpn.aar` |
| **Идентификатор приложения** | `com.masterdns.vpn` |

> **Примечание:** Этот репозиторий сфокусирован на Android-приложении (`android/`) и мосте `gomobile` (`mobile/`). Апстрим-ядро Go (`cmd/`, `internal/`) синхронизируется с основным проектом, а сборочные скрипты Android блокируют любые изменения файлов `go.mod` и `go.sum`.

---

## Скриншоты

### Главный экран — жизненный цикл подключения

| Отключено | Подключение (сканирование DNS) | Подключено (телеметрия) | Ошибка |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/en/01_home_disconnected.png" width="210" alt="Главный экран — отключено" /> | <img src="screenshots/en/02_home_connecting.png" width="210" alt="Главный экран — подключение и сканирование DNS" /> | <img src="screenshots/en/03_home_connected.png" width="210" alt="Главный экран — подключено" /> | <img src="screenshots/en/04_home_error.png" width="210" alt="Главный экран — ошибка" /> |

### Основные разделы

| Профили | Резолверы (в реальном времени) | Структурированные логи | Общие настройки |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/en/05_profiles_list.png" width="210" alt="Список профилей" /> | <img src="screenshots/en/07_resolvers_active.png" width="210" alt="Монитор резолверов" /> | <img src="screenshots/en/09_logs_populated.png" width="210" alt="Логи" /> | <img src="screenshots/en/11_global_settings.png" width="210" alt="Общие настройки" /> |

<details>
  <summary><strong>Другие экраны (настройки профиля, информация и пустые состояния)</strong></summary>
  <br />

| Настройки профиля | Информация | Профили (пусто) | Резолверы (ожидание) | Логи (пусто) |
| :---: | :---: | :---: | :---: | :---: |
| <img src="screenshots/en/12_profile_settings.png" width="170" alt="Настройки профиля" /> | <img src="screenshots/en/13_info_screen.png" width="170" alt="Экран информации" /> | <img src="screenshots/en/06_profiles_empty.png" width="170" alt="Нет профилей" /> | <img src="screenshots/en/08_resolvers_idle.png" width="170" alt="Нет активных резолверов" /> | <img src="screenshots/en/10_logs_empty.png" width="170" alt="Нет логов" /> |

</details>

<details>
  <summary><strong>Превью нативного RTL (персидский / فارسی)</strong></summary>
  <br />

| Главный экран (подключено) | Профили | Резолверы (в реальном времени) | Общие настройки |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/fa/fa_01_home_connected.png" width="200" alt="Персидский — главный экран" /> | <img src="screenshots/fa/fa_02_profiles_list.png" width="200" alt="Персидский — профили" /> | <img src="screenshots/fa/fa_03_resolvers_active.png" width="200" alt="Персидский — резолверы" /> | <img src="screenshots/fa/fa_04_global_settings.png" width="200" alt="Персидский — настройки" /> |

</details>

---

## Возможности

### Подключение и маршрутизация
- **Два режима работы:** системный **VPN-режим** (через `VpnService` и стек gVisor) либо **Proxy-режим** (только SOCKS5 с учётом трафика в реальном времени через `TrafficStats`).
- **Движок gVisor TUN:** пользовательский стек TCP/IP на чистом Go (`mobile/tun/gvisor_bridge.go`) — устаревший стек `tun2socks` / FakeDNS полностью удалён. Запросы DNS (UDP/53) обрабатываются **внутри процесса**, TCP-потоки направляются через локальный SOCKS5, а остальной UDP получает ICMP Port Unreachable, чтобы приложения корректно переключались на TCP.
- **Раздельное туннелирование (Split Tunneling):** маршрутизация **только выбранных приложений** (`INCLUDE`) или **всех, кроме выбранных** (`EXCLUDE`).
- **Раздача интернета в LAN:** встроенные локальные прокси-серверы **SOCKS5** (порт по умолчанию `8090`) и **HTTP** (порт по умолчанию `8091`) с опциональной авторизацией по логину и паролю (RFC 1929 / HTTP Basic с проверкой за константное время).
- **Плитка быстрых настроек (Quick Settings Tile):** подключение и отключение прямо из шторки уведомлений (`VpnTileService`).
- **Постоянное уведомление:** опциональное отображение текущей скорости загрузки и выгрузки в шторке уведомлений.

### Профили, подписки и импорт/экспорт
- **Мультипрофильность:** создание, выбор, редактирование, экспорт и удаление профилей с хранением в **Room Database v3** и автоматическими миграциями.
- **Подписки:** импорт URL-подписок `http://` / `https://`, фильтрация профилей по чипам групп и обновление в одно нажатие.
- **Ссылки на профили:** импорт и экспорт через `masterdns://`, `stormdns://` и `cottendns://` (Base64 JSON).
- **QR-коды:** генерация QR-кодов (ZXing) и сканирование в реальном времени через встроенную камеру CameraX (`ScannerActivity`).
- **TOML и списки резолверов:** полноценный импорт/экспорт `client_config.toml` (включая открытие `.toml`-файлов из системы через `ACTION_VIEW`), массовый импорт `client_resolvers.txt` и выбор пути экспорта MTU.

### Телеметрия в реальном времени и аналитика резолверов
- **Прогресс сканирования DNS:** во время установления соединения на главном экране отображаются число проверенных путей, количество валидных/отклонённых резолверов и текущий тестируемый узел.
- **Статистика напрямую из Go-ядра:** данные запрашиваются без парсинга логов через `mobile.GetRuntimeStatsJSON()`.
- **Отдельный экран резолверов:** сводка по Active / Standby, активным потокам и общим потерям пакетов, а также карточки каждого резолвера с полями **Скорость**, **Оценка (Score)**, **Средний RTT**, **Потери (%)**, **Sent / Ack**, **Потоки** и бейдж качества (`Excellent`, `Good` и др.), плюс копирование и отправка в один тап.
- **FastStart и Micro-Burst:** автосохранение лучших резолверов, повторная проверка неактивных серверов, отбраковка узлов с низким MTU / таймаутами и 9 стратегий балансировки.

### Диагностика, локализация и доступность
- **Структурированные логи:** объединённый поток событий `Core` (Go-ядро и мост gVisor) и `Android` со счётчиками `Entries`, `Errors`, `Warnings`, уровнями (`INFO`, `WARN`, `ERROR`), автопрокруткой, отправкой и очисткой.
- **4 языка интерфейса:** английский (`en`), персидский (`fa`, полный RTL), упрощённый китайский (`zh-CN`) и русский (`ru`) с переключением языка внутри приложения (`AppLocalesMetadataHolderService` + `locales_config.xml`).
- **Поддержка TalkBack:** семантические заголовки, роли, подписи и локализованные описания доступности на экранах Compose.
- **Адаптивная дизайн-система:** тёмная тема на базе `MdvTokens` и Material 3 для компактных и широких экранов.
- **Широкая совместимость:** **Android 5.0+ (API 21)** — **compileSdk/targetSdk 36**, архитектуры `arm64-v8a`, `armeabi-v7a`, `x86_64` и `x86`.

---

## Архитектура

```mermaid
flowchart TB
    subgraph UI["Android-приложение (Kotlin · Jetpack Compose · Material 3 · Hilt)"]
        Screens["Home · Profiles · Resolvers · Logs · Settings · Info"]
        QR["ScannerActivity (CameraX + ZXing)"]
        Tile["Плитка быстрых настроек (VpnTileService)"]
        DB["Room DB v3 (профили и подписки) + DataStore"]
    end

    subgraph SVC["Сервисы Android"]
        VpnSvc["MasterDnsVpnService (VpnService · Foreground SpecialUse)"]
        ShareSrv["SharingServer (LAN SOCKS5 :8090 / HTTP :8091)"]
    end

    subgraph BRIDGE["Мост Go Mobile (masterdnsvpn.aar через gomobile)"]
        MobAPI["mobile/mobile.go (StartClient · StopClient · GetRuntimeStatsJSON)"]
        Tun["mobile/tun/gvisor_bridge.go (пользовательский стек TCP/IP gVisor)"]
    end

    subgraph CORE["Апстрим-ядро MasterDnsVPN на Go (internal/)"]
        Client["Сессия · ARQ · Сжатие · Шифрование · FastStart"]
        Balancer["Пул резолверов и 9 стратегий балансировки"]
    end

    Screens --> DB
    Screens --> VpnSvc
    QR --> DB
    Tile --> VpnSvc
    VpnSvc --> ShareSrv
    VpnSvc -->|"TUN FD + конфиг"| MobAPI
    MobAPI --> Tun
    Tun -->|"DNS (UDP/53) внутри процесса"| Client
    Tun -->|"TCP через локальный SOCKS5"| Client
    ShareSrv -->|"SOCKS5-туннель"| Client
    MobAPI --> Client
    Client --> Balancer
    Balancer -->|"Зашифрованные DNS-запросы"| Resolvers["DNS-резолверы → Сервер MasterDnsVPN"]
```

---

## Экраны и компоненты

| Экран / компонент | Маршрут / класс | Назначение |
| :--- | :--- | :--- |
| **Главная (Home)** | `home` | Кнопка подключения, прогресс сканирования DNS, скорость/объём трафика, таймер сессии, активные резолверы, синхронизированный MTU (Up/Down), адрес SOCKS5 и краткая справка |
| **Профили (Profiles)** | `profiles` | Список и CRUD профилей, чипы подписок и обновление, экспорт/QR, быстрое редактирование и пустое состояние |
| **Резолверы (Resolvers)** | `resolvers` | Мониторинг Active / Standby / All с оценкой, RTT, скоростью, потерями, Sent/Ack, потоками, копированием и отправкой |
| **Логи (Logs)** | `logs` | Лента событий с фильтром по источнику (`All` / `Core` / `Android`), счётчиками, автопрокруткой, экспортом и очисткой |
| **Общие настройки (Settings)** | `settings` | Язык, режим подключения (VPN / Proxy), Split Tunneling, скорость в уведомлении и раздача интернета в LAN |
| **Настройки профиля (Profile Settings)** | `profile_settings/{profileId}` | Импорт/экспорт TOML, импорт списка резолверов, путь экспорта MTU и 11 сворачиваемых разделов конфигурации |
| **Информация (Info)** | `info` | Описание проекта, ссылки на GitHub и Telegram, версия приложения и встроенного Go-движка |
| **Сканер QR** | `ScannerActivity` | Сканирование QR-кодов профилей в реальном времени (CameraX + ZXing) |
| **Плитка QS** | `VpnTileService` | Переключатель VPN в панели быстрых настроек Android |

---

## Скачивание и установка

1. Перейдите на страницу [**Releases**](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/releases).
2. Скачайте подходящий подписанный APK (`masterdnsvpn-HN-<version>-<abi>-release.apk`):

| Вариант APK | Для кого подходит |
| :--- | :--- |
| **`universal`** | **Рекомендуется** большинству пользователей — подходит для всех поддерживаемых устройств |
| `arm64-v8a` | Современные 64-битные ARM-смартфоны и планшеты (меньший размер файла) |
| `armeabi-v7a` | Более старые 32-битные ARM-устройства |
| `x86_64` | 64-битные эмуляторы и устройства x86_64 |
| `x86` | Устаревшие 32-битные эмуляторы |

3. Установите APK. Если Android заблокирует установку, разрешите **Установку неизвестных приложений** для браузера или файлового менеджера.

> Вместе с APK к каждому релизу прикладывается собранная библиотека `masterdnsvpn-HN-<version>-release.aar`.

---

## Быстрый старт

> Перед подключением необходимо поднять рабочий **сервер MasterDnsVPN** по инструкциям [основного проекта](https://github.com/masterking32/MasterDnsVPN).

### Вариант A — создание профиля вручную
1. Откройте вкладку **Профили** и нажмите **`+`**.
2. Укажите **DOMAINS** (через запятую) и общий ключ **ENCRYPTION_KEY**.
3. Добавьте **DNS-резолверы** (по одному на строку, `IP` или `IP:PORT`) или импортируйте `client_resolvers.txt` в настройках профиля.
4. Сохраните и выберите профиль.
5. Вернитесь на **Главную** и нажмите кнопку **Подключить**.

### Вариант B — импорт по ссылке, QR-коду, TOML или подписке
- **Ссылка / подписка:** вставьте ссылку `masterdns://`, `stormdns://` или `cottendns://`, либо добавьте URL подписки `http://` / `https://`.
- **QR-код:** отсканируйте QR-код профиля встроенным сканером CameraX.
- **Файл TOML:** откройте `.toml`-файл напрямую через MDV-HN или нажмите **Import TOML** в **Настройках профиля**.

---

## Справочник конфигурации

### Методы шифрования (`DATA_ENCRYPTION_METHOD`)

| Значение | Алгоритм | Значение | Алгоритм |
| :---: | :--- | :---: | :--- |
| `0` | None (без шифрования) | `3` | AES-128-GCM |
| `1` | XOR | `4` | AES-192-GCM |
| `2` | ChaCha20 | `5` | AES-256-GCM |

### Типы сжатия (`UPLOAD_COMPRESSION_TYPE` / `DOWNLOAD_COMPRESSION_TYPE`)

| Значение | Алгоритм | Значение | Алгоритм |
| :---: | :--- | :---: | :--- |
| `0` | Off (отключено) | `3` | ZSTD |
| `1` | Snappy | `4` | Gzip |
| `2` | LZ4 | `5` | Zlib |

### Стратегии балансировки резолверов (`RESOLVER_BALANCING_STRATEGY`)

| Значение | Стратегия | Значение | Стратегия |
| :---: | :--- | :---: | :--- |
| `1` | Random | `6` | Loss Then Latency |
| `2` | Round Robin | `7` | Least Loss Top Random |
| `3` | Least Loss | `8` | Least Loss Top Round Robin |
| `4` | Lowest Latency | `9` | **Common Score Ranking (по умолчанию)** |
| `5` | Hybrid Score | | |

### Разделы настроек профиля
Настройки профиля повторяют структуру `client_config.toml` и разбиты на **11 сворачиваемых секций**:

`Identity` • `Security` • `Proxy` • `DNS` • `Resolver` • `Compression` • `MTU` • `Micro-Burst` • `Runtime` • `ARQ` • `Logging`

### Значения общих настроек по умолчанию

| Параметр | По умолчанию | Примечание |
| :--- | :--- | :--- |
| **Режим подключения** | `VPN` | `VPN` (gVisor TUN) или `Proxy` (только SOCKS5) |
| **Split Tunneling** | Выкл. | Режимы: `Только эти приложения` (`INCLUDE`) / `Все, кроме этих` (`EXCLUDE`) |
| **Скорость в уведомлении** | Вкл. | Отображает текущую скорость в постоянном уведомлении |
| **Порт SOCKS5 для LAN** | `8090` | Диапазон `1025–65535` (ограничение Android без root) |
| **Порт HTTP для LAN** | `8091` | Диапазон `1025–65535` (ограничение Android без root) |
| **Авторизация LAN** | Опционально | При включении требуются и логин, и пароль |

### Поддерживаемые форматы и схемы импорта
- **URI-схемы профилей:** `masterdns://`, `stormdns://`, `cottendns://` (URL-safe или стандартный Base64 JSON)
- **Подписки:** ссылки `http://` и `https://`
- **Файлы:** `client_config.toml` (системный `ACTION_VIEW`) и `client_resolvers.txt`

---

## Сборка из исходного кода

### Требования
- **JDK 17**
- **Android SDK**, совместимый с `compileSdk 36`, и **Android NDK** (`ANDROID_HOME`, `ANDROID_NDK_HOME`)
- **Go 1.25+**
- **`gomobile` и `gobind`** (устанавливаются скриптами автоматически по закреплённой версии из `android/gomobile.version`)

### 1. Сборка Go Mobile AAR

Оба скрипта работают в изолированной временной директории, ставят закреплённую версию `gomobile`/`gobind` и **аварийно завершаются, если были затронуты `go.mod` или `go.sum`**. Подробнее см. в [android/BUILDING.md](android/BUILDING.md).

**Linux / macOS (Bash):**
```bash
bash ./android/build_go_mobile.sh
```
> **Важно:** `android/build_go_mobile.sh` упаковывает исходники через `git archive HEAD`. Обязательно **закоммитьте** изменения в `mobile/` перед запуском, иначе они не попадут в AAR.

**Windows (CMD / PowerShell):**
```bat
android\build_go_mobile.bat
```
> Копирует рабочее дерево во временную папку через `robocopy` и сохраняет результат в `android/app/libs/masterdnsvpn.aar`.

> **Автоматическая проверка AAR:** перед каждым `preBuild` запускается задача `:app:verifyMobileAar`, которая прерывает сборку, если `android/app/libs/masterdnsvpn.aar` отсутствует, повреждён или содержит удалённые легаси-маркеры (`tun2socks`, `FakeDNS`, `startTunBridge`, `stopTunBridge`, `getTunBandwidth`).

### 2. Сборка Debug APK

```bash
cd android
./gradlew :app:assembleDebug
```

Готовые APK (по ABI и universal) создаются в `android/app/build/outputs/apk/debug/`.

### 3. Локальная сборка подписанного Release APK

Для любой задачи `*Release` необходимы `ANDROID_SIGNING_ENABLED=true` и все четыре переменные подписи:

| Переменная | Обязательно | Описание |
| :--- | :---: | :--- |
| `ANDROID_SIGNING_ENABLED` | Да | Должно быть `true` для релизных сборок |
| `ANDROID_KEYSTORE_PATH` | Да | Абсолютный путь к файлу `.jks` / keystore |
| `ANDROID_KEYSTORE_PASSWORD` | Да | Пароль keystore |
| `ANDROID_KEY_ALIAS` | Да | Алиас ключа подписи |
| `ANDROID_KEY_PASSWORD` | Да | Пароль ключа |
| `ANDROID_VERSION_NAME` | Нет | Имя версии (по умолчанию `1.0.0`) |
| `ANDROID_VERSION_CODE` | Нет | Числовой код версии (по умолчанию `1`) |

```bash
cd android
./gradlew :app:assembleRelease
```

---

## Тестирование и проверка

Запустите те же наборы тестов, которые выполняются в CI:

```bash
# Модульные JVM- и Robolectric-тесты Android (39 тестовых файлов)
cd android && ./gradlew :app:testDebugUnitTest

# Тесты Go-ядра (без корневого пакета и верхнеуровневого пакета mobile)
go test $(go list ./... | grep -v -e '^masterdnsvpn-go$' -e '^masterdnsvpn-go/mobile$')

# Тесты моста gVisor TUN (выполняются в CI явно)
go test ./mobile/tun/... -v
```

Покрытие тестами включает:
- **Android / Kotlin:** миграции Room (`v1 → v2 → v3`) и транзакции выбора профиля (Robolectric), генерацию и импорт TOML, `ProfileUrlCodec` и `QrCodeUtil`, протокол `SharingServer` / HTTP Basic / SOCKS5, `ResolverAnalyzer`, `RuntimeStatsParser`, `ScanStateReducer`, `SubscriptionFetcher`, `GlobalSettingsStore`, `TrafficMonitor` и проверку полноты локализации для `en`, `fa`, `zh-CN` и `ru`.
- **Go:** основной протокол, ARQ, сжатие, шифрование, кодеки, кэш/парсер DNS, пул и скоринг резолверов, а также тесты `mobile/tun`.

---

## Процессы CI/CD

| Workflow | Триггер | Действия и артефакты |
| :--- | :--- | :--- |
| [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml) | Push / PR в `main`, `master` | Сборка AAR, сборка Debug APK, запуск `:app:testDebugUnitTest`, загрузка `masterdns-android-debug-universal-apk` и `masterdnsvpn-aar` |
| [`.github/workflows/go-test.yml`](.github/workflows/go-test.yml) | Push / PR в `main`, `master` | Запуск Go-тестов апстрима и `go test ./mobile/tun/... -v` |
| [`.github/workflows/release-manual.yml`](.github/workflows/release-manual.yml) | Ручной `workflow_dispatch` | Проверка SemVer-тега, декодирование `ANDROID_KEYSTORE_BASE64`, сборка AAR и подписанных APK (`masterdnsvpn-HN-<ver>-<abi>-release.apk`), публикация GitHub Release |

---

## Структура репозитория

```text
masterdns/
├── android/                     # Gradle Android-приложение (Kotlin, Compose, Hilt, Room v3, DataStore)
│   ├── app/src/main/java/       # Экраны, навигация, сервисы, репозитории и утилиты
│   ├── app/src/main/res/        # Локализации (en, fa, zh-CN, ru) и XML-конфиги
│   ├── app/src/test/            # 39 файлов JVM- и Robolectric-тестов
│   ├── build_go_mobile.sh       # Изолированная сборка gomobile AAR (Linux/macOS)
│   ├── build_go_mobile.bat      # Изолированная сборка gomobile AAR (Windows)
│   ├── gomobile.version         # Закреплённая версия gomobile/gobind
│   └── BUILDING.md              # Инструкции по сборке и проверке AAR
├── mobile/                      # Мост Go gomobile
│   ├── mobile.go                # Экспортируемое API Mobile.* (жизненный цикл, трафик, JSON-статистика)
│   └── tun/                     # Пользовательский мост gVisor TUN и Go-тесты
├── cmd/ & internal/             # Апстрим-ядро MasterDnsVPN на Go
├── docker/ & scripts/           # Серверные инструменты и деплой апстрима
├── assets/                      # Логотипы и графика (logo.png, masterdnsvpn.png)
├── screenshots/                 # Скриншоты приложения (en/, fa/)
├── .github/workflows/           # CI/CD workflows (android-ci, go-test, release-manual)
├── AGENTS.md                    # Соглашения и правила репозитория
├── LICENSE                      # Лицензия MIT
├── readme.md                    # Документация на английском
├── readme_fa.md                 # Документация на персидском (RTL)
├── readme_zh.md                 # Документация на китайском (упрощённом)
└── readme_ru.md                 # Документация на русском
```

---

## Разрешения Android

| Разрешение | Зачем требуется |
| :--- | :--- |
| `INTERNET` | Установление зашифрованного DNS-туннеля и загрузка подписок |
| `ACCESS_NETWORK_STATE` | Отслеживание доступности и смены сети |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Стабильная работа VPN-туннеля в фоне (совместимо с Android 14+) |
| `POST_NOTIFICATIONS` | Показ статуса подключения и опциональной скорости в уведомлении |
| `WAKE_LOCK` | Предотвращение остановки передачи данных во время сна устройства |
| `CAMERA` *(опционально)* | Только для сканирования QR-кодов; устройства без камеры поддерживаются |

Установлен флаг `android:allowBackup="false"`, чтобы ключи и чувствительные настройки профилей не попадали в автоматическое облачное резервное копирование.

---

## Безопасность и конфиденциальность

- Скачивайте APK только из официальных [GitHub Releases](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/releases) или собирайте их из исходного кода самостоятельно.
- Никогда не публикуйте `ENCRYPTION_KEY`, пароли прокси или полный файл `client_config.toml`.
- Перед отправкой логов и скриншотов в баг-репортах скрывайте домены, ключи и чувствительные IP-адреса.
- При включении **раздачи интернета в LAN** в недоверенных Wi-Fi-сетях обязательно задавайте надёжные **логин** и **пароль**.
- Примечание: [SECURITY.md](SECURITY.md) пока содержит стандартный шаблон; до его обновления не публикуйте реальные учётные данные или детали активных уязвимостей в публичных Issue.

---

## Устранение неполадок

| Проблема | Решение |
| :--- | :--- |
| **Приложение не устанавливается / ошибка обновления** | Удалите старую сборку, подписанную другим ключом (например, при переходе с Debug на Release), и установите заново. |
| **Подключено, но интернета нет** | Проверьте совпадение `DOMAINS`, `ENCRYPTION_KEY` и `DATA_ENCRYPTION_METHOD` с сервером. Посмотрите активные узлы во вкладке **Резолверы** и ошибки рукопожатия в **Логах**. |
| **VPN сразу отключается** | Убедитесь, что выдано разрешение на VPN, отключите агрессивную оптимизацию батареи для MDV-HN и изучите логи `Core` и `Android`. |
| **Нет логов или резолверов** | Выберите профиль и запустите подключение; статистика резолверов появляется после запуска Go-клиента. |
| **Ошибка импорта TOML / QR / ссылки** | Проверьте корректность синтаксиса TOML либо убедитесь, что ссылка начинается с `masterdns://`, `stormdns://` или `cottendns://` и содержит валидный Base64 JSON. |
| **Ошибка порта или 407 при раздаче в LAN** | Используйте разные порты в диапазоне `1025–65535` (порты ниже `1025` недоступны без root) и проверьте совпадение логина/пароля при включённой авторизации. |
| **Ошибка сборки: `verifyMobileAar`** | Выполните `bash ./android/build_go_mobile.sh` (Linux/macOS) или `android\build_go_mobile.bat` (Windows), чтобы пересобрать `android/app/libs/masterdnsvpn.aar`. |

---

## Участие в разработке

Будем рады вашему вкладу! Пожалуйста, придерживайтесь правил из [AGENTS.md](AGENTS.md):
- Используйте **Conventional Commits** (`feat(ui):`, `fix(vpn):`, `chore:`, `docs:`).
- Не изменяйте `go.mod` и `go.sum` в правках, относящихся к Android-части.
- Перед открытием PR запускайте `./gradlew :app:assembleDebug :app:testDebugUnitTest` и соответствующие Go-тесты.
- Для UI переиспользуйте токены `MdvTokens` и примитивы из `ui/components/mdv/`, поддерживая актуальность строк во всех локализациях.

---

## Отказ от ответственности

Программа предназначена исключительно для законного использования в целях защиты конфиденциальности, исследований и маршрутизации трафика. Ответственность за соблюдение местного законодательства, условий сервисов и корпоративных политик несёт пользователь.

## Лицензия

Проект распространяется под лицензией **MIT License**. Полный текст см. в [LICENSE](LICENSE).

## Благодарности

- **Апстрим-ядро:** [MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN) от [masterking32](https://github.com/masterking32) и контрибьюторов
- **Android-клиент:** мейнтейнеры и тестировщики сообщества [Hidden-Node/MasterDnsVPN-AndroidClient](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient)
- **Ключевые open-source библиотеки:** gVisor, Jetpack Compose, Material 3, Hilt, Room, DataStore, CameraX, ZXing, Gson и `gomobile`
