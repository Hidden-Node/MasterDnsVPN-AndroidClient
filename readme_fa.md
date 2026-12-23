<div align="center">
  <img src="assets/logo.png" alt="لوگوی MasterDnsVPN MDV-HN" width="112" height="112" />

  <h1>کلاینت اندروید MasterDnsVPN</h1>
  <p><strong>نسخه MDV-HN</strong> — کلاینت مدرن اندرویدی ساخته‌شده با Kotlin و Jetpack Compose بر پایه هسته شبکه Go پروژه اصلی MasterDnsVPN و پل داخلی gVisor TUN.</p>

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
    <img src="https://img.shields.io/badge/Engine-v2026.11.18.210322--7198b45-0EA5E9" alt="نسخه هسته بالادستی" />
    <img src="https://img.shields.io/badge/Locales-EN%20%7C%20FA%20%7C%20ZH--CN%20%7C%20RU-6366F1" alt="زبان‌های پشتیبانی‌شده" />
  </p>

  <p>
    <a href="readme.md">English</a> | <strong>فارسی</strong> | <a href="readme_zh.md">简体中文</a> | <a href="readme_ru.md">Русский</a>
  </p>

  <p>
    <a href="#تصاویر-برنامه">تصاویر برنامه</a> •
    <a href="#قابلیت‌ها">قابلیت‌ها</a> •
    <a href="#معماری-پروژه">معماری</a> •
    <a href="#دانلود-و-نصب">دانلود</a> •
    <a href="#شروع-سریع">شروع سریع</a> •
    <a href="#مرجع-تنظیمات">تنظیمات</a> •
    <a href="#ساخت-از-سورس">ساخت از سورس</a> •
    <a href="#عیب‌یابی">عیب‌یابی</a>
  </p>
</div>

---

<div dir="rtl">

## معرفی پروژه

**کلاینت اندروید MasterDnsVPN (نسخه MDV-HN)** اکوسیستم تانلینگ DNS پروژه [MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN) را با یک رابط کاربری مدرن، واکنش‌گرا و دسترس‌پذیر (**Material 3 / Jetpack Compose**) به اندروید می‌آورد. این اپلیکیشن تله‌متری زنده را مستقیماً از هسته Go می‌خواند و امکاناتی مثل مدیریت چند پروفایل و اشتراک (Subscription)، ایمپورت/اکسپورت TOML و QR کد، اشتراک‌گذاری اینترنت در شبکه محلی (LAN) و پشتیبانی بومی از ۴ زبان (از جمله فارسی راست‌به‌چپ کامل) را ارائه می‌دهد.

### محدوده پروژه و ریپوی بالادستی

| بخش | توضیحات |
| :--- | :--- |
| **پروژه اصلی (Upstream)** | [`masterking32/MasterDnsVPN`](https://github.com/masterking32/MasterDnsVPN) (نسخه هسته همراه اپ: `v2026.11.18.210322-7198b45`) |
| **ریپوزیتوری کلاینت اندروید** | [`Hidden-Node/MasterDnsVPN-AndroidClient`](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient) |
| **کانال تلگرام پروژه اصلی** | [`t.me/masterdnsvpn`](https://t.me/masterdnsvpn) |
| **نحوه یکپارچه‌سازی هسته** | هسته Go + پشته `gVisor` با ابزار `gomobile` به فایل `android/app/libs/masterdnsvpn.aar` کامپایل می‌شوند |
| **شناسه بسته (Application ID)** | `com.masterdns.vpn` |

> **نکته:** تمرکز این ریپوزیتوری روی اپلیکیشن اندروید (`android/`) و پل ارتباطی `gomobile` (`mobile/`) است. فایل‌های هسته اصلی (`cmd/` و `internal/`) با نسخه بالادستی همگام‌سازی می‌شوند و اسکریپت‌های بیلد اندروید اجازه تغییر فایل‌های `go.mod` و `go.sum` را نمی‌دهند.

---

## تصاویر برنامه

### رابط فارسی بومی (RTL)

| صفحه اصلی (متصل) | پروفایل‌ها | ریزالورها (زنده) | تنظیمات سراسری |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/fa/fa_01_home_connected.png" width="210" alt="صفحه اصلی متصل فارسی" /> | <img src="screenshots/fa/fa_02_profiles_list.png" width="210" alt="لیست پروفایل‌ها فارسی" /> | <img src="screenshots/fa/fa_03_resolvers_active.png" width="210" alt="مانیتور زنده ریزالورها فارسی" /> | <img src="screenshots/fa/fa_04_global_settings.png" width="210" alt="تنظیمات سراسری فارسی" /> |

### چرخه اتصال در صفحه اصلی

| قطع اتصال | در حال اتصال (اسکن DNS) | متصل (تله‌متری زنده) | وضعیت خطا |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/en/01_home_disconnected.png" width="210" alt="صفحه اصلی قطع اتصال" /> | <img src="screenshots/en/02_home_connecting.png" width="210" alt="در حال اتصال و اسکن DNS" /> | <img src="screenshots/en/03_home_connected.png" width="210" alt="متصل با تله‌متری زنده" /> | <img src="screenshots/en/04_home_error.png" width="210" alt="وضعیت خطا" /> |

<details>
  <summary><strong>سایر صفحات (لاگ‌ها، تنظیمات پروفایل، درباره و حالت‌های خالی)</strong></summary>
  <br />

| لاگ‌ها | تنظیمات پروفایل | اطلاعات و نسخه‌ها | پروفایل‌ها (خالی) | ریزالورها (آماده) | لاگ‌ها (خالی) |
| :---: | :---: | :---: | :---: | :---: | :---: |
| <img src="screenshots/en/09_logs_populated.png" width="145" alt="صفحه لاگ‌ها" /> | <img src="screenshots/en/12_profile_settings.png" width="145" alt="تنظیمات پروفایل" /> | <img src="screenshots/en/13_info_screen.png" width="145" alt="صفحه اطلاعات" /> | <img src="screenshots/en/06_profiles_empty.png" width="145" alt="پروفایل خالی" /> | <img src="screenshots/en/08_resolvers_idle.png" width="145" alt="ریزالور آماده" /> | <img src="screenshots/en/10_logs_empty.png" width="145" alt="لاگ خالی" /> |

</details>

---

## قابلیت‌ها

### اتصال و مسیریابی شبکه
- **دو حالت اتصال:** حالت **VPN** سراسری (مبتنی بر `VpnService` و gVisor netstack) یا حالت **Proxy** (فقط SOCKS5 با محاسبه زنده پهنای باند از طریق `TrafficStats`).
- **موتور gVisor TUN:** پشته TCP/IP کاملاً Go در فضای کاربر (`mobile/tun/gvisor_bridge.go`)؛ موتور قدیمی `tun2socks` / FakeDNS به طور کامل حذف شده است. درخواست‌های DNS (UDP/53) **به‌صورت درون‌پروسه‌ای (In-Process)** پاسخ داده می‌شوند، ترافیک TCP از طریق SOCKS5 لوپ‌بک هدایت می‌شود و سایر بسته‌های UDP با ICMP Port Unreachable رد می‌شوند تا اپلیکیشن‌ها بدون وقفه روی TCP ادامه دهند.
- **Split Tunneling (تفکیک ترافیک برنامه‌ها):** امکان فعال‌سازی تانل **فقط برای برنامه‌های انتخاب‌شده** (`INCLUDE`) یا **همه برنامه‌ها به‌جز موارد انتخاب‌شده** (`EXCLUDE`).
- **اشتراک‌گذاری اینترنت در شبکه محلی (LAN Sharing):** سرورهای داخلی **SOCKS5** (پورت پیش‌فرض `8090`) و **HTTP** (پورت پیش‌فرض `8091`) با پشتیبانی اختیاری از نام کاربری و رمز عبور (RFC 1929 و HTTP Basic با مقایسه امن در زمان ثابت).
- **تایل تنظیمات سریع (Quick Settings Tile):** اتصال و قطع سریع از پنل بالای اندروید (`VpnTileService`).
- **اعلان دائمی با سرعت زنده:** گزینه نمایش سرعت دانلود و آپلود به‌صورت لحظه‌ای در نوار اعلان.

### پروفایل‌ها، اشتراک‌ها و ورود/خروج تنظیمات
- **مدیریت چند پروفایل:** ایجاد، انتخاب، ویرایش، اشتراک‌گذاری و حذف پروفایل‌ها با ذخیره‌سازی پایدار در **Room Database v3** و پشتیبانی از Migrationهای خودکار.
- **پشتیبانی از اشتراک (Subscription):** افزودن لینک‌های `http://` و `https://`، فیلتر کردن پروفایل‌ها بر اساس گروه اشتراک و به‌روزرسانی با یک لمس.
- **لینک‌های اشتراک‌گذاری پروفایل:** ایمپورت و اکسپورت با اسکیماهای `masterdns://`، `stormdns://` و `cottendns://` (محتوای JSON کدگذاری‌شده با Base64).
- **پشتیبانی کامل از QR کد:** تولید QR کد با ZXing و اسکن زنده داخل برنامه با CameraX (`ScannerActivity`).
- **ابزارهای TOML و لیست ریزالور:** ایمپورت و اکسپورت فایل `client_config.toml` (به‌همراه باز کردن مستقیم فایل‌های `.toml` با برنامه)، ایمپورت دسته‌ای `client_resolvers.txt` و انتخاب مسیر خروجی MTU.

### تله‌متری زنده و مدیریت هوشمند ریزالورها
- **پیشرفت لحظه‌ای اسکن DNS:** نمایش تعداد مسیرهای تست‌شده، ریزالورهای معتبر و ردشده و ریزالور در حال بررسی در صفحه اصلی.
- **آمار زنده بدون Parse کردن لاگ:** دریافت مستقیم وضعیت ریزالورها و MTU از هسته Go از طریق متد `mobile.GetRuntimeStatsJSON()`.
- **صفحه اختصاصی ریزالورها:** خلاصه تعداد ریزالورهای فعال و آماده، استریم‌های باز و درصد افت بسته (Loss)، به‌همراه کارت اختصاصی هر ریزالور شامل **سرعت**، **امتیاز ترکیبی (Score)**، **میانگین پینگ (RTT)**، **درصد افت**، **ارسال / تأیید (Sent / Ack)**، **تعداد استریم** و برچسب کیفیت (`Excellent`، `Good` و...) به همراه دکمه کپی و اشتراک‌گذاری.
- **قابلیت FastStart و تست Micro-Burst:** ذخیره خودکار برترین ریزالورها، بررسی مجدد سرورهای غیرفعال، حذف خودکار ریزالورهای با MTU پایین یا Timeout و انتخاب از بین ۹ الگوریتم توزیع بار.

### لاگ، چندزبانه‌بودن و دسترس‌پذیری
- **تایم‌لاین لاگ ساختاریافته:** جداسازی منبع لاگ (`All` / `Core` / `Android`) با شمارنده `Entries`، `Errors` و `Warnings`، برچسب سطح (`INFO`، `WARN`، `ERROR`)، کلید اسکرول خودکار، اشتراک‌گذاری و پاک‌سازی.
- **پشتیبانی از ۴ زبان:** انگلیسی (`en`)، فارسی (`fa` راست‌به‌چپ کامل)، چینی ساده (`zh-CN`) و روسی (`ru`) با قابلیت تغییر زبان داخل برنامه.
- **دسترس‌پذیری (TalkBack):** تعریف معانی و برچسب‌های دسترس‌پذیری محلی‌شده در تمامی صفحات Compose.
- **سیستم طراحی یکپارچه:** تم تیره اختصاصی بر پایه `MdvTokens` و Material 3 با پشتیبانی از نمایشگرهای عمودی و عریض.
- **سازگاری گسترده با نسخه‌های اندروید:** پشتیبانی از **Android 5.0 (API 21)** تا **compileSdk/targetSdk 36** روی معماری‌های `arm64-v8a`، `armeabi-v7a`، `x86_64` و `x86`.

---

## معماری پروژه

</div>

```mermaid
flowchart TB
    subgraph UI["اپلیکیشن اندروید (Kotlin · Jetpack Compose · Material 3 · Hilt)"]
        Screens["Home · Profiles · Resolvers · Logs · Settings · Info"]
        QR["ScannerActivity (CameraX + ZXing)"]
        Tile["Quick Settings Tile (VpnTileService)"]
        DB["Room DB v3 (پروفایل‌ها و اشتراک‌ها) + DataStore"]
    end

    subgraph SVC["سرویس‌های اندروید"]
        VpnSvc["MasterDnsVpnService (VpnService · Foreground SpecialUse)"]
        ShareSrv["SharingServer (LAN SOCKS5 :8090 / HTTP :8091)"]
    end

    subgraph BRIDGE["پل Go Mobile (masterdnsvpn.aar با gomobile)"]
        MobAPI["mobile/mobile.go (StartClient · StopClient · GetRuntimeStatsJSON)"]
        Tun["mobile/tun/gvisor_bridge.go (پشته TCP/IP کاربری gVisor)"]
    end

    subgraph CORE["هسته Go پروژه اصلی MasterDnsVPN (internal/)"]
        Client["Session · ARQ · Compression · Encryption · FastStart"]
        Balancer["استخر ریزالورها و ۹ استراتژی توزیع بار"]
    end

    Screens --> DB
    Screens --> VpnSvc
    QR --> DB
    Tile --> VpnSvc
    VpnSvc --> ShareSrv
    VpnSvc -->|"TUN FD + Config"| MobAPI
    MobAPI --> Tun
    Tun -->|"پاسخ DNS (UDP/53) درون‌پروسه‌ای"| Client
    Tun -->|"TCP از طریق SOCKS5 لوپ‌بک"| Client
    ShareSrv -->|"تانل SOCKS5"| Client
    MobAPI --> Client
    Client --> Balancer
    Balancer -->|"کوئری‌های رمزنگاری‌شده DNS"| Resolvers["ریزالورهای DNS ← سرور MasterDnsVPN"]
```

<div dir="rtl">

---

## صفحات و اجزای برنامه

| صفحه / جزء | مسیر / کلاس | کاربرد |
| :--- | :--- | :--- |
| **خانه (Home)** | `home` | دکمه اتصال/قطع، پیشرفت اسکن DNS، سرعت و حجم لحظه‌ای، تایمر نشست، تعداد ریزالورهای فعال، MTU همگام‌شده (آپلود/دانلود)، آدرس SOCKS5 و راهنمای سریع |
| **پروفایل‌ها (Profiles)** | `profiles` | ایجاد/ویرایش/حذف پروفایل‌ها، فیلتر و بروزرسانی اشتراک‌ها، اشتراک‌گذاری و QR کد، دسترسی سریع به تنظیمات پروفایل و وضعیت خالی |
| **ریزالورها (Resolvers)** | `resolvers` | مانیتورینگ زنده Active/Standby/All با امتیاز، RTT، سرعت، افت بسته، Sent/Ack، استریم‌های فعال و ابزار کپی/اشتراک |
| **لاگ‌ها (Logs)** | `logs` | تایم‌لاین فیلترپذیر بر اساس منبع (`All` / `Core` / `Android`) با شمارنده خطا/هشدار، اسکرول خودکار، Share و Clear |
| **تنظیمات سراسری (Settings)** | `settings` | انتخاب زبان، حالت اتصال (VPN / Proxy)، Split Tunneling، نمایش سرعت در اعلان و اشتراک‌گذاری اینترنت روی LAN |
| **تنظیمات پروفایل (Profile Settings)** | `profile_settings/{profileId}` | ایمپورت/اکسپورت TOML، ایمپورت فایل ریزالورها، انتخاب مسیر خروجی MTU و ۱۱ بخش تنظیمات قابل باز/بسته شدن |
| **اطلاعات (Info)** | `info` | معرفی پروژه، لینک‌های گیت‌هاب و تلگرام پروژه اصلی، نسخه اپ و نسخه هسته Go |
| **اسکنر QR** | `ScannerActivity` | اسکن زنده QR کد پروفایل با CameraX و ZXing |
| **تایل سریع** | `VpnTileService` | کلید اتصال و قطع VPN از منوی Quick Settings اندروید |

---

## دانلود و نصب

1. به صفحه [**Releases**](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/releases) همین ریپوزیتوری بروید.
2. فایل APK امضاشده متناسب با دستگاه خود (`masterdnsvpn-HN-<version>-<abi>-release.apk`) را دانلود کنید:

| نسخه APK | مناسب برای |
| :--- | :--- |
| **`universal`** | **پیشنهادی** برای اکثر کاربران (سازگار با تمام پردازنده‌های پشتیبانی‌شده) |
| `arm64-v8a` | گوشی‌ها و تبلت‌های جدید ۶۴ بیتی ARM (حجم کمتر) |
| `armeabi-v7a` | دستگاه‌های قدیمی‌تر ۳۲ بیتی ARM |
| `x86_64` | شبیه‌سازهای ۶۴ بیتی و دستگاه‌های x86_64 |
| `x86` | شبیه‌سازهای قدیمی ۳۲ بیتی |

3. فایل را نصب کنید. در صورت نمایش هشدار امنیتی اندروید، گزینه **Install unknown apps** را برای مرورگر یا فایل‌منیجر خود فعال کنید.

> در کنار فایل‌های APK هر انتشار، کتابخانه کامپایل‌شده `masterdnsvpn-HN-<version>-release.aar` نیز قرار داده می‌شود.

---

## شروع سریع

> پیش از اتصال در اپلیکیشن، باید یک **سرور فعال MasterDnsVPN** (مطابق مستندات [پروژه اصلی](https://github.com/masterking32/MasterDnsVPN)) راه‌اندازی کرده باشید.

### روش اول — ساخت دستی پروفایل
1. به تب **پروفایل‌ها** بروید و دکمه **`+`** را بزنید.
2. مقادیر **DOMAINS** (دامنه‌ها با کاما جدا شوند) و **ENCRYPTION_KEY** مشترک با سرور را وارد کنید.
3. لیست **DNS Resolvers** را خط‌به‌خط وارد کنید (`IP` یا `IP:PORT`) یا از داخل تنظیمات پروفایل فایل `client_resolvers.txt` را ایمپورت کنید.
4. پروفایل را ذخیره و انتخاب کنید.
5. به صفحه **خانه** برگردید و دکمه اتصال را بزنید.

### روش دوم — ایمپورت با لینک، QR کد، TOML یا اشتراک
- **لینک مستقیم یا اشتراک:** لینک‌های `masterdns://`، `stormdns://` یا `cottendns://` را وارد کنید یا آدرس اشتراک `http://` / `https://` را برای همگام‌سازی چندین پروفایل اضافه کنید.
- **QR کد:** از اسکنر داخلی CameraX برای اسکن QR کد پروفایل استفاده کنید.
- **فایل TOML:** فایل‌های `.toml` را مستقیماً با اپلیکیشن باز کنید یا از گزینه **Import TOML** در **تنظیمات پروفایل** استفاده نمایید.

---

## مرجع تنظیمات

### روش‌های رمزنگاری (`DATA_ENCRYPTION_METHOD`)

| مقدار | الگوریتم | مقدار | الگوریتم |
| :---: | :--- | :---: | :--- |
| `0` | None (بدون رمزنگاری) | `3` | AES-128-GCM |
| `1` | XOR | `4` | AES-192-GCM |
| `2` | ChaCha20 | `5` | AES-256-GCM |

### الگوریتم‌های فشرده‌سازی (`UPLOAD_COMPRESSION_TYPE` / `DOWNLOAD_COMPRESSION_TYPE`)

| مقدار | الگوریتم | مقدار | الگوریتم |
| :---: | :--- | :---: | :--- |
| `0` | Off (خاموش) | `3` | ZSTD |
| `1` | Snappy | `4` | Gzip |
| `2` | LZ4 | `5` | Zlib |

### استراتژی‌های توزیع بار ریزالور (`RESOLVER_BALANCING_STRATEGY`)

| مقدار | استراتژی | مقدار | استراتژی |
| :---: | :--- | :---: | :--- |
| `1` | Random | `6` | Loss Then Latency |
| `2` | Round Robin | `7` | Least Loss Top Random |
| `3` | Least Loss | `8` | Least Loss Top Round Robin |
| `4` | Lowest Latency | `9` | **Common Score Ranking (پیش‌فرض)** |
| `5` | Hybrid Score | | |

### بخش‌های تنظیمات پروفایل
صفحه تنظیمات پروفایل تمام بخش‌های کلیدی فایل `client_config.toml` را در **۱۱ بخش جمع‌شونده** ارائه می‌دهد:

`Identity` • `Security` • `Proxy` • `DNS` • `Resolver` • `Compression` • `MTU` • `Micro-Burst` • `Runtime` • `ARQ` • `Logging`

### مقادیر پیش‌فرض تنظیمات سراسری

| تنظیم | پیش‌فرض | توضیحات |
| :--- | :--- | :--- |
| **حالت اتصال** | `VPN` | انتخاب بین `VPN` (gVisor TUN) و `Proxy` (فقط SOCKS5) |
| **Split Tunneling** | خاموش | دو حالت `فقط این برنامه‌ها` (`INCLUDE`) و `همه به‌جز این‌ها` (`EXCLUDE`) |
| **سرعت در اعلان** | روشن | نمایش سرعت زنده آپلود/دانلود در نوار اعلان |
| **پورت SOCKS5 اشتراک‌گذاری** | `8090` | محدوده مجاز `1025–65535` (محدودیت غیرروت اندروید) |
| **پورت HTTP اشتراک‌گذاری** | `8091` | محدوده مجاز `1025–65535` (محدودیت غیرروت اندروید) |
| **احراز هویت اشتراک‌گذاری** | اختیاری | در صورت فعال‌سازی، وارد کردن هر دو فیلد نام کاربری و رمز الزامی است |

### فرمت‌ها و اسکیماهای پشتیبانی‌شده
- **لینک پروفایل:** `masterdns://`، `stormdns://` و `cottendns://` (محتوای JSON با Base64 استاندارد یا URL-safe)
- **لینک اشتراک:** آدرس‌های `http://` و `https://`
- **فایل‌های پیکربندی:** `client_config.toml` (با پشتیبانی از `ACTION_VIEW` در سیستم) و `client_resolvers.txt`

---

## ساخت از سورس

### پیش‌نیازها
- **JDK 17**
- **Android SDK** سازگار با `compileSdk 36` و **Android NDK** (متغیرهای `ANDROID_HOME` و `ANDROID_NDK_HOME`)
- **Go 1.25+**
- **`gomobile` و `gobind`** (نسخه پین‌شده از `android/gomobile.version` به‌صورت خودکار توسط اسکریپت‌ها نصب می‌شود)

### ۱. ساخت فایل AAR هسته Go

هر دو اسکریپت در یک پوشه موقت ایزوله اجرا می‌شوند، نسخه مشخص‌شده در `android/gomobile.version` را نصب می‌کنند و **در صورت تغییر `go.mod` یا `go.sum` متوقف می‌شوند**. جزئیات بیشتر در [android/BUILDING.md](android/BUILDING.md).

**لینوکس / macOS (Bash):**

</div>

```bash
bash ./android/build_go_mobile.sh
```

<div dir="rtl">

> **نکته مهم:** اسکریپت `android/build_go_mobile.sh` سورس را از طریق `git archive HEAD` بسته‌بندی می‌کند؛ بنابراین قبل از اجرای آن، تغییرات داخل `mobile/` را حتماً **commit** کنید تا در AAR لحاظ شوند.

**ویندوز (CMD / PowerShell):**

</div>

```bat
android\build_go_mobile.bat
```

<div dir="rtl">

> این اسکریپت سورس کاری را با `robocopy` به یک دایرکتوری موقت کپی می‌کند و خروجی را در `android/app/libs/masterdnsvpn.aar` می‌سازد.

> **بررسی خودکار AAR:** هر بیلد Gradle پیش از `preBuild` تسک `:app:verifyMobileAar` را اجرا می‌کند و در صورت نبود، خرابی یا قدیمی بودن فایل AAR (وجود نشانگرهای حذف‌شده `tun2socks`، `FakeDNS`، `startTunBridge`، `stopTunBridge`، `getTunBandwidth`) خطای صریح نمایش می‌دهد.

### ۲. ساخت APK دیباگ

</div>

```bash
cd android
./gradlew :app:assembleDebug
```

<div dir="rtl">

فایل‌های خروجی (Split ABI و Universal) در مسیر `android/app/build/outputs/apk/debug/` تولید می‌شوند.

### ۳. ساخت APK ریلیز امضاشده (محلی)

برای بیلد ریلیز تنظیم متغیر `ANDROID_SIGNING_ENABLED=true` و چهار متغیر امضا الزامی است:

| متغیر | الزامی | توضیحات |
| :--- | :---: | :--- |
| `ANDROID_SIGNING_ENABLED` | بله | برای تمام تسک‌های `*Release` باید برابر `true` باشد |
| `ANDROID_KEYSTORE_PATH` | بله | مسیر کامل فایل `.jks` یا Keystore |
| `ANDROID_KEYSTORE_PASSWORD` | بله | رمز Keystore |
| `ANDROID_KEY_ALIAS` | بله | نام Alias کلید امضا |
| `ANDROID_KEY_PASSWORD` | بله | رمز کلید امضا |
| `ANDROID_VERSION_NAME` | خیر | نام نسخه (پیش‌فرض: `1.0.0`) |
| `ANDROID_VERSION_CODE` | خیر | کد عددی نسخه (پیش‌فرض: `1`) |

</div>

```bash
cd android
./gradlew :app:assembleRelease
```

<div dir="rtl">

---

## تست و راستی‌آزمایی

اجرای دقیق همان تست‌هایی که در CI اجرا می‌شوند:

</div>

```bash
# تست‌های واحد JVM و Robolectric اندروید (۳۹ فایل تست)
cd android && ./gradlew :app:testDebugUnitTest

# تست‌های هسته Go (بدون پکیج ریشه و پکیج سطح بالای mobile)
go test $(go list ./... | grep -v -e '^masterdnsvpn-go$' -e '^masterdnsvpn-go/mobile$')

# تست‌های پل gVisor TUN (اجرای صریح در CI)
go test ./mobile/tun/... -v
```

<div dir="rtl">

پوشش تست‌ها شامل موارد زیر است:
- **اندروید / Kotlin:** مهاجرت دیتابیس Room (`v1 → v2 → v3`) و تراکنش انتخاب پروفایل (با Robolectric)، تولید و ایمپورت TOML، `ProfileUrlCodec` و `QrCodeUtil`، پروتکل `SharingServer` / HTTP Basic / SOCKS5، تحلیلگر ریزالور (`ResolverAnalyzer`)، پارسر آمار زنده (`RuntimeStatsParser`)، `ScanStateReducer`، `SubscriptionFetcher`، `GlobalSettingsStore`، `TrafficMonitor` و تست هم‌ترازی رشته‌های ترجمه در ۴ زبان (`en`، `fa`، `zh-CN`، `ru`).
- **Go:** پروتکل اصلی، ARQ، فشرده‌سازی، رمزنگاری، کش و پارسر DNS، مدیریت/امتیازدهی ریزالورها و تست‌های پل `mobile/tun`.

---

## جریان‌های کاری CI/CD

| فایل Workflow | زمان اجرا | عملکرد و خروجی‌ها |
| :--- | :--- | :--- |
| [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml) | Push / PR روی `main` و `master` | بیلد AAR، بیلد APK دیباگ، اجرای `:app:testDebugUnitTest` و آپلود آرتیفکت‌های `masterdns-android-debug-universal-apk` و `masterdnsvpn-aar` |
| [`.github/workflows/go-test.yml`](.github/workflows/go-test.yml) | Push / PR روی `main` و `master` | اجرای تست‌های Go هسته اصلی و `go test ./mobile/tun/... -v` |
| [`.github/workflows/release-manual.yml`](.github/workflows/release-manual.yml) | اجرای دستی `workflow_dispatch` | اعتبارسنجی تگ SemVer، دیکد کردن `ANDROID_KEYSTORE_BASE64`، ساخت AAR و APKهای امضاشده (`masterdnsvpn-HN-<ver>-<abi>-release.apk`) و ایجاد GitHub Release |

---

## ساختار پوشه‌های پروژه

</div>

```text
masterdns/
├── android/                     # اپلیکیشن اندروید (Kotlin, Compose, Hilt, Room v3, DataStore)
│   ├── app/src/main/java/       # صفحات، ناوبری، سرویس‌ها، Repositoryها و ابزارها
│   ├── app/src/main/res/        # منابع چندزبانه (en, fa, zh-CN, ru) و فایل‌های XML
│   ├── app/src/test/            # ۳۹ فایل تست واحد JVM و Robolectric
│   ├── build_go_mobile.sh       # اسکریپت ایزوله بیلد AAR در لینوکس/macOS
│   ├── build_go_mobile.bat      # اسکریپت ایزوله بیلد AAR در ویندوز
│   ├── gomobile.version         # نسخه پین‌شده gomobile/gobind
│   └── BUILDING.md              # راهنمای ساخت و بررسی AAR
├── mobile/                      # پل ارتباطی Go به اندروید (gomobile)
│   ├── mobile.go                # رابط Mobile.* (چرخه حیات، پهنای باند، آمار زنده JSON)
│   └── tun/                     # پل gVisor TUN و تست‌های Go مربوطه
├── cmd/ & internal/             # هسته Go پروژه اصلی MasterDnsVPN
├── docker/ & scripts/           # ابزارهای سمت سرور و استقرار پروژه اصلی
├── assets/                      # لوگوها و تصاویر برند (logo.png, masterdnsvpn.png)
├── screenshots/                 # تصاویر محیط برنامه (en/, fa/)
├── .github/workflows/           # فایل‌های CI/CD (android-ci, go-test, release-manual)
├── AGENTS.md                    # قراردادها و قوانین توسعه ریپوزیتوری
├── LICENSE                      # لایسنس MIT
├── readme.md                    # مستندات انگلیسی
├── readme_fa.md                 # مستندات فارسی (RTL)
├── readme_zh.md                 # مستندات چینی ساده
└── readme_ru.md                 # مستندات روسی
```

<div dir="rtl">

---

## دسترسی‌های اندروید (Permissions)

| دسترسی | علت استفاده |
| :--- | :--- |
| `INTERNET` | برقراری تانل رمزنگاری‌شده DNS با ریزالورها و دریافت اشتراک‌ها |
| `ACCESS_NETWORK_STATE` | بررسی وضعیت و تغییرات اتصال شبکه |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | حفظ پایداری اتصال VPN در پس‌زمینه (منطبق با الزامات اندروید ۱۴+) |
| `POST_NOTIFICATIONS` | نمایش وضعیت اتصال و سرعت لحظه‌ای در نوار اعلان |
| `WAKE_LOCK` | جلوگیری از توقف انتقال داده تانل هنگام خاموش شدن صفحه |
| `CAMERA` *(اختیاری)* | فقط برای اسکن QR کد داخل برنامه؛ روی دستگاه‌های بدون دوربین نیز قابل نصب است |

همچنین مقدار `android:allowBackup="false"` تنظیم شده است تا کلیدها و پروفایل‌های حساس در بک‌آپ‌های خودکار ابری ذخیره نشوند.

---

## نکات امنیتی و حریم خصوصی

- فایل APK را فقط از صفحه رسمی [GitHub Releases](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/releases) دریافت کنید یا خودتان از سورس بیلد بگیرید.
- هیچ‌گاه `ENCRYPTION_KEY`، اطلاعات احراز هویت یا محتوای کامل `client_config.toml` را به‌صورت عمومی منتشر نکنید.
- پیش از ارسال لاگ یا اسکرین‌شات در گزارش باگ، دامنه‌ها، کلیدها و IPهای حساس را مخفی کنید.
- هنگام فعال کردن **اشتراک‌گذاری اینترنت (LAN Sharing)** روی شبکه‌های Wi-Fi نامطمئن، حتماً نام کاربری و رمز عبور قوی تنظیم نمایید.
- توجه: فایل [SECURITY.md](SECURITY.md) در حال حاضر قالب پیش‌فرض است؛ تا زمان به‌روزرسانی آن، از درج کلیدهای واقعی یا جزئیات آسیب‌پذیری‌های فعال در Issueهای عمومی خودداری کنید.

---

## عیب‌یابی

| مشکل | راه‌حل |
| :--- | :--- |
| **خطای نصب / آپدیت انجام نمی‌شود** | اگر نسخه قبلی با امضای متفاوت (مثلاً دیباگ یا ریلیز دیگر) نصب است، ابتدا آن را حذف کرده و دوباره نصب کنید. |
| **متصل است ولی اینترنت ندارید** | یکسان بودن `DOMAINS`، `ENCRYPTION_KEY` و `DATA_ENCRYPTION_METHOD` با سرور را بررسی کنید و در تب **ریزالورها** و **لاگ‌ها** وضعیت Handshake را چک نمایید. |
| **VPN سریع قطع می‌شود** | مجوز VPN را بررسی کنید، بهینه‌سازی مصرف باتری (Battery Optimization) را برای MDV-HN غیرفعال کنید و لاگ‌های `Core` و `Android` را بررسی کنید. |
| **لاگ یا ریزالور نمایش داده نمی‌شود** | مطمئن شوید یک پروفایل انتخاب شده و حداقل یک بار اتصال را شروع کرده‌اید؛ آمار زنده ریزالورها پس از اجرای هسته Go نمایش داده می‌شود. |
| **خطای ایمپورت TOML / QR / لینک** | از معتبر بودن ساختار TOML یا شروع لینک با `masterdns://`، `stormdns://` یا `cottendns://` همراه با Base64 JSON صحیح اطمینان حاصل کنید. |
| **خطای پورت یا 407 در اشتراک‌گذاری اینترنت** | پورت‌ها باید در بازه `1025–65535` و متفاوت از هم باشند؛ در صورت فعال بودن احراز هویت، نام کاربری و رمز را دقیقاً مطابقت دهید. |
| **خطای بیلد `verifyMobileAar`** | اسکریپت `bash ./android/build_go_mobile.sh` (لینوکس/macOS) یا `android\build_go_mobile.bat` (ویندوز) را اجرا کنید تا AAR جدید ساخته شود. |

---

## مشارکت در توسعه

مشارکت شما باعث بهتر شدن این پروژه می‌شود! لطفاً پیش از ارسال Pull Request، قوانین فایل [AGENTS.md](AGENTS.md) را رعایت کنید:
- از استاندارد **Conventional Commits** استفاده کنید (`feat(ui):`، `fix(vpn):`، `chore:`، `docs:`).
- در تغییرات سمت اندروید، فایل‌های `go.mod` و `go.sum` را تغییر ندهید.
- پیش از ارسال PR، دستور `./gradlew :app:assembleDebug :app:testDebugUnitTest` و تست‌های Go مرتبط را اجرا کنید.
- در تغییرات رابط کاربری از توکن‌های `MdvTokens` و کامپوننت‌های آماده `ui/components/mdv/` استفاده کنید و ترجمه‌ها را هم‌زمان در زبان‌های پشتیبانی‌شده به‌روز نگه دارید.

---

## سلب مسئولیت

این نرم‌افزار برای استفاده‌های قانونی مرتبط با حریم خصوصی، پژوهش و مسیریابی شبکه ارائه شده است. مسئولیت کامل رعایت قوانین محلی، شرایط استفاده از سرویس‌ها و سیاست‌های سازمانی بر عهده کاربر است.

## لایسنس

این پروژه تحت **لایسنس MIT** منتشر شده است. متن کامل در فایل [LICENSE](LICENSE) موجود است.

## قدردانی

- **هسته اصلی:** پروژه [MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN) اثر [masterking32](https://github.com/masterking32) و تمام مشارکت‌کنندگان آن
- **کلاینت اندروید:** توسعه‌دهندگان و تسترهای جامعه [Hidden-Node/MasterDnsVPN-AndroidClient](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient)
- **کتابخانه‌های متن‌باز کلیدی:** gVisor، Jetpack Compose، Material 3، Hilt، Room، DataStore، CameraX، ZXing، Gson و `gomobile`

</div>
