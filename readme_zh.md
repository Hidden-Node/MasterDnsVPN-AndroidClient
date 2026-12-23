<div align="center">
  <img src="assets/logo.png" alt="MasterDnsVPN MDV-HN 标志" width="112" height="112" />

  <h1>MasterDnsVPN Android 客户端</h1>
  <p><strong>MDV-HN 版</strong> — 基于 Kotlin 与 Jetpack Compose 构建的现代 Android 客户端，底层搭载上游 MasterDnsVPN Go 网络核心与进程内 gVisor TUN 桥接。</p>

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
    <img src="https://img.shields.io/badge/Engine-v2026.11.18.210322--7198b45-0EA5E9" alt="上游引擎版本" />
    <img src="https://img.shields.io/badge/Locales-EN%20%7C%20FA%20%7C%20ZH--CN%20%7C%20RU-6366F1" alt="支持语言" />
  </p>

  <p>
    <a href="readme.md">English</a> | <a href="readme_fa.md">فارسی</a> | <strong>简体中文</strong> | <a href="readme_ru.md">Русский</a>
  </p>

  <p>
    <a href="#屏幕截图">屏幕截图</a> •
    <a href="#功能特性">功能特性</a> •
    <a href="#架构">架构</a> •
    <a href="#下载与安装">下载</a> •
    <a href="#快速开始">快速开始</a> •
    <a href="#配置参考">配置参考</a> •
    <a href="#从源码构建">构建</a> •
    <a href="#故障排查">故障排查</a>
  </p>
</div>

---

## 项目简介

**MasterDnsVPN Android 客户端（MDV-HN 版）** 将 [MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN) DNS 隧道生态带到 Android 平台，采用响应式、无障碍的 **Material 3 / Jetpack Compose** 界面，直接从 Go 引擎获取实时运行遥测数据，支持多配置与订阅管理、二维码/TOML 工作流、局域网网络共享以及包括波斯语 RTL 在内的四种语言本地化。

### 上游关系与仓库范围

| 组件 | 说明 |
| :--- | :--- |
| **上游核心项目** | [`masterking32/MasterDnsVPN`](https://github.com/masterking32/MasterDnsVPN)（内置引擎版本 `v2026.11.18.210322-7198b45`） |
| **Android 客户端仓库** | [`Hidden-Node/MasterDnsVPN-AndroidClient`](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient) |
| **官方 Telegram 频道** | [`t.me/masterdnsvpn`](https://t.me/masterdnsvpn) |
| **桥接方式** | Go 核心与 `gVisor` 用户态协议栈通过 `gomobile` 编译为 `android/app/libs/masterdnsvpn.aar` |
| **应用包名 (Application ID)** | `com.masterdns.vpn` |

> **说明：** 本仓库专注于 Android 客户端（`android/`）与 `gomobile` 桥接层（`mobile/`）。上游 Go 核心（`cmd/`、`internal/`）与上游版本保持同步，Android 构建脚本会阻止修改根目录的 `go.mod` / `go.sum`。

---

## 屏幕截图

### 首页 — 连接生命周期

| 未连接 | 连接中（DNS 扫描） | 已连接（实时遥测） | 错误状态 |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/en/01_home_disconnected.png" width="210" alt="首页 未连接" /> | <img src="screenshots/en/02_home_connecting.png" width="210" alt="首页 连接中并扫描 DNS" /> | <img src="screenshots/en/03_home_connected.png" width="210" alt="首页 已连接与实时遥测" /> | <img src="screenshots/en/04_home_error.png" width="210" alt="首页 错误状态" /> |

### 核心界面

| 配置列表 | 解析器（实时监控） | 结构化日志 | 全局设置 |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/en/05_profiles_list.png" width="210" alt="配置列表" /> | <img src="screenshots/en/07_resolvers_active.png" width="210" alt="实时解析器监控" /> | <img src="screenshots/en/09_logs_populated.png" width="210" alt="日志时间线" /> | <img src="screenshots/en/11_global_settings.png" width="210" alt="全局设置" /> |

<details>
  <summary><strong>更多界面（配置详情设置、关于信息与空状态）</strong></summary>
  <br />

| 配置设置 | 关于信息 | 配置列表（空） | 解析器（空闲） | 日志（空） |
| :---: | :---: | :---: | :---: | :---: |
| <img src="screenshots/en/12_profile_settings.png" width="170" alt="配置设置" /> | <img src="screenshots/en/13_info_screen.png" width="170" alt="关于信息" /> | <img src="screenshots/en/06_profiles_empty.png" width="170" alt="配置列表空状态" /> | <img src="screenshots/en/08_resolvers_idle.png" width="170" alt="解析器空闲状态" /> | <img src="screenshots/en/10_logs_empty.png" width="170" alt="日志空状态" /> |

</details>

<details>
  <summary><strong>原生 RTL 界面预览（波斯语 / فارسی）</strong></summary>
  <br />

| 首页（已连接） | 配置列表 | 解析器（实时） | 全局设置 |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/fa/fa_01_home_connected.png" width="200" alt="波斯语 首页已连接" /> | <img src="screenshots/fa/fa_02_profiles_list.png" width="200" alt="波斯语 配置列表" /> | <img src="screenshots/fa/fa_03_resolvers_active.png" width="200" alt="波斯语 解析器监控" /> | <img src="screenshots/fa/fa_04_global_settings.png" width="200" alt="波斯语 全局设置" /> |

</details>

---

## 功能特性

### 连接与流量路由
- **双连接模式：** 全设备 **VPN 模式**（基于 Android `VpnService` + gVisor netstack）或 **Proxy 模式**（仅 SOCKS5 代理，并通过 `TrafficStats` 实时统计带宽）。
- **gVisor TUN 引擎：** 纯 Go 用户态 TCP/IP 协议栈（`mobile/tun/gvisor_bridge.go`），已完全移除旧版 `tun2socks` / FakeDNS 栈。DNS（UDP/53）在**进程内直接响应**，TCP 流量通过本地回环 SOCKS5 转发，其余 UDP 流量返回 ICMP Port Unreachable，使应用平滑回退至 TCP。
- **分应用代理（Split Tunneling）：** 支持**仅代理所选应用**（`INCLUDE`）或**排除所选应用**（`EXCLUDE`）。
- **局域网网络共享（LAN Sharing）：** 内置局域网 **SOCKS5**（默认端口 `8090`）和 **HTTP**（默认端口 `8091`）代理服务，支持可选的用户名/密码认证（RFC 1929 / HTTP Basic，采用恒定时间比较校验凭据）。
- **快捷设置磁贴（Quick Settings Tile）：** 可直接从 Android 通知栏下拉面板一键连接或断开（`VpnTileService`）。
- **常驻前台通知：** 可选在通知栏实时显示上传/下载速率。

### 配置、订阅与导入导出
- **多配置管理：** 支持创建、选择、编辑、分享与删除配置，使用 **Room Database v3** 持久化存储并配备完整数据库迁移。
- **订阅分组：** 支持导入 HTTP/HTTPS 订阅链接、通过筛选标签按订阅分组查看，并可一键刷新。
- **可分享深度链接：** 支持通过 `masterdns://`、`stormdns://` 和 `cottendns://`（Base64 编码 JSON）链接导入和导出配置。
- **二维码工作流：** 使用 ZXing 生成配置二维码，并通过内置 CameraX 扫码器（`ScannerActivity`）实时扫描导入。
- **TOML 与解析器文件工具：** 支持完整的 `client_config.toml` 导入/导出（支持系统 `ACTION_VIEW` 直接打开 `.toml` 文件）、批量导入 `client_resolvers.txt`，以及自定义 MTU 导出位置。

### 实时遥测与智能解析器调度
- **实时 DNS 扫描进度：** 握手期间在首页展示已测试路径数、有效/拒绝数量以及当前正在测试的解析器。
- **无日志抓取的运行时统计桥接：** 直接通过 `mobile.GetRuntimeStatsJSON()` 从运行中的 Go 客户端获取结构化统计快照。
- **专属解析器监控页：** 展示 Active / Standby 数量、活跃流总数、整体丢包率，以及每个解析器的**吞吐速度**、**综合评分**、**平均 RTT**、**丢包率**、**发送/确认计数（Sent / Ack）**、**活跃流数**和**质量等级**（`Excellent`、`Good` 等），支持一键复制与分享。
- **FastStart 与微突发测试（Micro-Burst）：** 自动保存高分解析器、定期复测失活节点、自动剔除低 MTU / 超时节点，并支持 9 种负载均衡策略。

### 日志诊断、多语言与无障碍
- **结构化日志查看器：** 统一展示 `Core`（Go 引擎与 gVisor 桥接）和 `Android` 来源的日志，提供 `Entries`、`Errors`、`Warnings` 实时计数、等级徽章（`INFO`、`WARN`、`ERROR`）、自动滚动开关、分享与清空功能。
- **4 种语言本地化：** 英语（`en`）、波斯语（`fa`，完整 RTL）、简体中文（`zh-CN`）和俄语（`ru`），支持应用内独立语言切换（`AppLocalesMetadataHolderService` + `locales_config.xml`）。
- **TalkBack 无障碍支持：** 为 Compose 界面提供完整的语义标题、角色、标签及本地化无障碍描述。
- **响应式设计系统：** 基于 `MdvTokens` 与 Material 3 的深色优先设计系统，同时适配竖屏手机与宽屏设备。
- **广泛系统兼容：** 支持 **Android 5.0+（API 21）** 至 **compileSdk/targetSdk 36**，覆盖 `arm64-v8a`、`armeabi-v7a`、`x86_64` 与 `x86`。

---

## 架构

```mermaid
flowchart TB
    subgraph UI["Android 应用 (Kotlin · Jetpack Compose · Material 3 · Hilt)"]
        Screens["Home · Profiles · Resolvers · Logs · Settings · Info"]
        QR["ScannerActivity (CameraX + ZXing)"]
        Tile["快捷设置磁贴 (VpnTileService)"]
        DB["Room DB v3 (配置与订阅) + DataStore"]
    end

    subgraph SVC["Android 服务"]
        VpnSvc["MasterDnsVpnService (VpnService · Foreground SpecialUse)"]
        ShareSrv["SharingServer (LAN SOCKS5 :8090 / HTTP :8091)"]
    end

    subgraph BRIDGE["Go Mobile 桥接层 (gomobile 生成 masterdnsvpn.aar)"]
        MobAPI["mobile/mobile.go (StartClient · StopClient · GetRuntimeStatsJSON)"]
        Tun["mobile/tun/gvisor_bridge.go (gVisor 用户态 TCP/IP 协议栈)"]
    end

    subgraph CORE["上游 MasterDnsVPN Go 核心 (internal/)"]
        Client["会话管理 · ARQ · 压缩 · 加密 · FastStart"]
        Balancer["解析器池与 9 种均衡策略"]
    end

    Screens --> DB
    Screens --> VpnSvc
    QR --> DB
    Tile --> VpnSvc
    VpnSvc --> ShareSrv
    VpnSvc -->|"TUN FD + 配置文件"| MobAPI
    MobAPI --> Tun
    Tun -->|"DNS (UDP/53) 进程内直答"| Client
    Tun -->|"TCP 经回环 SOCKS5 转发"| Client
    ShareSrv -->|"SOCKS5 隧道"| Client
    MobAPI --> Client
    Client --> Balancer
    Balancer -->|"加密 DNS 查询"| Resolvers["DNS 解析器 → MasterDnsVPN 服务端"]
```

---

## 界面与组件

| 界面 / 组件 | 路由 / 类名 | 功能 |
| :--- | :--- | :--- |
| **首页（Home）** | `home` | 连接开关、DNS 扫描进度、实时速率/流量统计、会话计时、活跃解析器数、同步 MTU（上传/下载）、SOCKS5 地址与快速指南 |
| **配置（Profiles）** | `profiles` | 配置增删改查、订阅筛选标签与刷新、链接分享/二维码导出、快速编辑与空状态提示 |
| **解析器（Resolvers）** | `resolvers` | Active / Standby / All 实时监控，展示评分、RTT、吞吐量、丢包率、Sent/Ack、活跃流及复制/分享操作 |
| **日志（Logs）** | `logs` | 按来源（`All` / `Core` / `Android`）筛选的结构化日志时间线，含统计卡片、自动滚动开关、分享与清空 |
| **全局设置（Settings）** | `settings` | 语言选择、连接模式（VPN / Proxy）、分应用代理、通知栏网速显示与局域网共享配置 |
| **配置设置（Profile Settings）** | `profile_settings/{profileId}` | TOML 导入/导出、解析器列表导入、MTU 导出路径选择，以及 11 个可折叠的核心参数分组 |
| **信息（Info）** | `info` | 项目简介、上游 GitHub / Telegram 链接、应用版本与内置 Go 引擎版本 |
| **二维码扫描器** | `ScannerActivity` | 基于 CameraX + ZXing 的实时竖屏二维码扫描器 |
| **快捷磁贴** | `VpnTileService` | 通知栏下拉快捷开关，一键切换 VPN 连接状态 |

---

## 下载与安装

1. 前往仓库的 [**Releases**](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/releases) 页面。
2. 下载对应的签名发布 APK（`masterdnsvpn-HN-<version>-<abi>-release.apk`）：

| APK 变体 | 适用设备 |
| :--- | :--- |
| **`universal`** | **推荐**大多数用户使用 — 兼容所有受支持的 Android 设备 |
| `arm64-v8a` | 现代 64 位 ARM 手机和平板（体积更小） |
| `armeabi-v7a` | 较旧的 32 位 ARM 设备 |
| `x86_64` | 64 位模拟器与 x86_64 平板/Chromebook |
| `x86` | 旧版 32 位模拟器 |

3. 在设备上安装。若系统阻止安装，请为浏览器或文件管理器开启**允许安装未知应用**。

> 每个正式版本同时附带已编译的 `masterdnsvpn-HN-<version>-release.aar` 供集成使用。

---

## 快速开始

> 使用前请先根据[上游项目](https://github.com/masterking32/MasterDnsVPN)部署并运行可用的 **MasterDnsVPN 服务端**。

### 方式一 — 手动创建配置
1. 打开 **配置（Profiles）** 标签页，点击 **`+`** 新建配置。
2. 填写服务端 **DOMAINS**（多个域名用逗号分隔）以及与服务端一致的 **ENCRYPTION_KEY**。
3. 逐行填写 **DNS 解析器**（格式为 `IP` 或 `IP:PORT`），或在配置设置中导入 `client_resolvers.txt`。
4. 保存并选中该配置。
5. 返回 **首页（Home）**，点击电源按钮即可 **连接**。

### 方式二 — 通过链接、二维码、TOML 或订阅导入
- **深度链接 / 订阅：** 点击或粘贴 `masterdns://`、`stormdns://`、`cottendns://` 链接，或添加 `http://` / `https://` 订阅地址同步多个配置。
- **二维码：** 使用内置 CameraX 扫码器直接扫描分享的配置二维码。
- **TOML 文件：** 使用 MDV-HN 直接打开 `.toml` 文件，或在 **配置设置** 中点击 **Import TOML**。

---

## 配置参考

### 加密方式（`DATA_ENCRYPTION_METHOD`）

| 数值 | 算法 | 数值 | 算法 |
| :---: | :--- | :---: | :--- |
| `0` | None（不加密） | `3` | AES-128-GCM |
| `1` | XOR | `4` | AES-192-GCM |
| `2` | ChaCha20 | `5` | AES-256-GCM |

### 压缩算法（`UPLOAD_COMPRESSION_TYPE` / `DOWNLOAD_COMPRESSION_TYPE`）

| 数值 | 算法 | 数值 | 算法 |
| :---: | :--- | :---: | :--- |
| `0` | Off（关闭） | `3` | ZSTD |
| `1` | Snappy | `4` | Gzip |
| `2` | LZ4 | `5` | Zlib |

### 解析器均衡策略（`RESOLVER_BALANCING_STRATEGY`）

| 数值 | 策略 | 数值 | 策略 |
| :---: | :--- | :---: | :--- |
| `1` | Random | `6` | Loss Then Latency |
| `2` | Round Robin | `7` | Least Loss Top Random |
| `3` | Least Loss | `8` | Least Loss Top Round Robin |
| `4` | Lowest Latency | `9` | **Common Score Ranking（默认）** |
| `5` | Hybrid Score | | |

### 配置设置分组
配置设置与上游 `client_config.toml` 对应，共划分为 **11 个可折叠分组**：

`Identity` • `Security` • `Proxy` • `DNS` • `Resolver` • `Compression` • `MTU` • `Micro-Burst` • `Runtime` • `ARQ` • `Logging`

### 全局设置默认值

| 设置项 | 默认值 | 说明 |
| :--- | :--- | :--- |
| **连接模式** | `VPN` | 可选 `VPN`（gVisor TUN）或 `Proxy`（仅 SOCKS5） |
| **分应用代理** | 关闭 | 模式：`仅这些应用`（`INCLUDE`） / `排除这些应用`（`EXCLUDE`） |
| **通知栏速率** | 开启 | 在前台通知中显示实时上传/下载速率 |
| **局域网共享 SOCKS5 端口** | `8090` | 限制范围 `1025–65535`（非 Root Android 端口限制） |
| **局域网共享 HTTP 端口** | `8091` | 限制范围 `1025–65535`（非 Root Android 端口限制） |
| **局域网共享认证** | 可选 | 启用时须同时填写用户名与密码 |

### 支持的导入格式与协议
- **配置链接协议：** `masterdns://`、`stormdns://`、`cottendns://`（URL-safe 或标准 Base64 JSON）
- **订阅地址：** `http://` 和 `https://`
- **配置文件：** `client_config.toml`（支持系统 `ACTION_VIEW`）与 `client_resolvers.txt`

---

## 从源码构建

### 环境要求
- **JDK 17**
- 与 `compileSdk 36` 兼容的 **Android SDK** 与 **Android NDK**（`ANDROID_HOME`、`ANDROID_NDK_HOME`）
- **Go 1.25+**
- **`gomobile` 与 `gobind`**（构建脚本会自动按 `android/gomobile.version` 中固定的版本安装）

### 1. 构建 Go Mobile AAR

两个平台的构建脚本都会在隔离的临时目录中运行，自动安装固定版本的 `gomobile`/`gobind`，并**在 `go.mod` 或 `go.sum` 被修改时立即中止**。详见 [android/BUILDING.md](android/BUILDING.md)。

**Linux / macOS（Bash）：**
```bash
bash ./android/build_go_mobile.sh
```
> **重要提示：** `android/build_go_mobile.sh` 通过 `git archive HEAD` 打包源码。运行前请先**提交** `mobile/` 目录下的 Go 改动，否则变更不会进入生成的 AAR。

**Windows（CMD / PowerShell）：**
```bat
android\build_go_mobile.bat
```
> 通过 `robocopy` 复制工作目录到临时文件夹执行构建，并将产物输出至 `android/app/libs/masterdnsvpn.aar`。

> **AAR 自动校验：** 每次 Gradle 构建都会在 `preBuild` 之前执行 `:app:verifyMobileAar`；若 AAR 缺失、损坏或仍包含已移除的旧引擎标记（`tun2socks`、`FakeDNS`、`startTunBridge`、`stopTunBridge`、`getTunBandwidth`），构建将直接失败并提示重新构建。

### 2. 构建 Debug APK

```bash
cd android
./gradlew :app:assembleDebug
```

产物（各 ABI 分包与 universal 包）位于 `android/app/build/outputs/apk/debug/`。

### 3. 本地构建签名 Release APK

所有 Release 任务均要求设置 `ANDROID_SIGNING_ENABLED=true` 以及全部四个签名环境变量：

| 环境变量 | 必填 | 说明 |
| :--- | :---: | :--- |
| `ANDROID_SIGNING_ENABLED` | 是 | 执行任何 `*Release` 任务时必须为 `true` |
| `ANDROID_KEYSTORE_PATH` | 是 | `.jks` / keystore 文件的绝对路径 |
| `ANDROID_KEYSTORE_PASSWORD` | 是 | Keystore 密码 |
| `ANDROID_KEY_ALIAS` | 是 | 签名密钥别名 |
| `ANDROID_KEY_PASSWORD` | 是 | 签名密钥密码 |
| `ANDROID_VERSION_NAME` | 否 | 版本名称（默认 `1.0.0`） |
| `ANDROID_VERSION_CODE` | 否 | 整数版本号（默认 `1`） |

```bash
cd android
./gradlew :app:assembleRelease
```

---

## 测试与验证

运行与 CI 完全一致的测试套件：

```bash
# Android JVM 与 Robolectric 单元测试（39 个测试文件）
cd android && ./gradlew :app:testDebugUnitTest

# Go 核心测试（排除根包和顶层 gomobile 桥接包）
go test $(go list ./... | grep -v -e '^masterdnsvpn-go$' -e '^masterdnsvpn-go/mobile$')

# gVisor TUN 桥接测试（CI 显式执行）
go test ./mobile/tun/... -v
```

测试覆盖范围：
- **Android / Kotlin：** Room 数据库迁移（`v1 → v2 → v3`）与选择事务（Robolectric）、TOML 生成与导入、`ProfileUrlCodec` 与 `QrCodeUtil`、`SharingServer` / HTTP Basic / SOCKS5 协议、`ResolverAnalyzer`、`RuntimeStatsParser`、`ScanStateReducer`、`SubscriptionFetcher`、`GlobalSettingsStore`、`TrafficMonitor` 以及 `en`/`fa`/`zh-CN`/`ru` 四语言资源一致性校验。
- **Go：** 核心协议、ARQ、压缩、加密、编解码、DNS 缓存/解析、解析器池/发现/评分以及 `mobile/tun` 桥接与目标平台守卫测试。

---

## CI/CD 工作流

| 工作流文件 | 触发条件 | 执行内容与产物 |
| :--- | :--- | :--- |
| [`.github/workflows/android-ci.yml`](.github/workflows/android-ci.yml) | 推送或 PR 至 `main` / `master` | 构建 Go AAR、构建 Debug APK、运行 `:app:testDebugUnitTest`，上传 `masterdns-android-debug-universal-apk` 与 `masterdnsvpn-aar` |
| [`.github/workflows/go-test.yml`](.github/workflows/go-test.yml) | 推送或 PR 至 `main` / `master` | 运行上游 Go 测试与 `go test ./mobile/tun/... -v` |
| [`.github/workflows/release-manual.yml`](.github/workflows/release-manual.yml) | 手动 `workflow_dispatch` | 校验 SemVer 标签、解码 `ANDROID_KEYSTORE_BASE64`、构建 AAR 与签名分包/通用 APK（`masterdnsvpn-HN-<ver>-<abi>-release.apk`）并发布 GitHub Release |

---

## 仓库结构

```text
masterdns/
├── android/                     # Gradle Android 应用（Kotlin, Compose, Hilt, Room v3, DataStore）
│   ├── app/src/main/java/       # 界面、导航、服务、Repository 与工具类
│   ├── app/src/main/res/        # 多语言资源（en, fa, zh-CN, ru）与 XML 配置
│   ├── app/src/test/            # 39 个 JVM 与 Robolectric 单元测试文件
│   ├── build_go_mobile.sh       # Linux/macOS 隔离构建 gomobile AAR 脚本
│   ├── build_go_mobile.bat      # Windows 隔离构建 gomobile AAR 脚本
│   ├── gomobile.version         # 固定的 gomobile/gobind 版本
│   └── BUILDING.md              # AAR 构建说明与校验守卫文档
├── mobile/                      # Go gomobile 桥接包
│   ├── mobile.go                # 导出的 Mobile.* 接口（生命周期、带宽、运行时 JSON 统计）
│   └── tun/                     # gVisor 用户态 TUN 桥接与 Go 测试
├── cmd/ & internal/             # 上游 MasterDnsVPN Go 核心
├── docker/ & scripts/           # 上游服务端/部署工具
├── assets/                      # 项目品牌图标（logo.png, masterdnsvpn.png）
├── screenshots/                 # 应用截图（en/, fa/）
├── .github/workflows/           # CI/CD 工作流（android-ci, go-test, release-manual）
├── AGENTS.md                    # 仓库开发规范与关键约束
├── LICENSE                      # MIT 许可证
├── readme.md                    # 英文文档
├── readme_fa.md                 # 波斯语（RTL）文档
├── readme_zh.md                 # 简体中文文档
└── readme_ru.md                 # 俄语文档
```

---

## Android 权限说明

| 权限 | 用途 |
| :--- | :--- |
| `INTERNET` | 与 DNS 解析器建立加密隧道连接并拉取订阅 |
| `ACCESS_NETWORK_STATE` | 监听网络连接状态与可用性变化 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | 保证 VPN 隧道在后台稳定运行（符合 Android 14+ 要求） |
| `POST_NOTIFICATIONS` | 在通知栏显示连接状态及可选实时速率 |
| `WAKE_LOCK` | 防止设备休眠时活跃隧道传输中断 |
| `CAMERA` *（可选）* | 仅用于应用内二维码扫描，无摄像头设备仍可正常安装 |

应用已设置 `android:allowBackup="false"`，确保敏感密钥与配置不会被自动上传至云端备份。

---

## 安全与隐私提示

- 请仅从官方 [GitHub Releases](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient/releases) 下载 APK，或自行从源码构建。
- 切勿公开分享你的 `ENCRYPTION_KEY`、代理凭据或完整的 `client_config.toml`。
- 在提交问题反馈附带日志或截图前，请务必对域名、密钥和敏感 IP 进行脱敏。
- 在不可信的 Wi-Fi 网络中开启**局域网网络共享**时，请务必设置强**用户名**和**密码**。
- 说明：[SECURITY.md](SECURITY.md) 目前仍为默认模板；在更新之前，请避免在公开 Issue 中发布真实凭据或可利用的漏洞细节。

---

## 故障排查

| 问题 | 解决方法 |
| :--- | :--- |
| **无法安装 / 更新失败** | 卸载使用不同签名密钥安装的旧版本（如 Debug 与 Release 混用）后重新安装。 |
| **已连接但无法上网** | 检查 `DOMAINS`、`ENCRYPTION_KEY` 和 `DATA_ENCRYPTION_METHOD` 是否与服务端一致；查看**解析器**页面是否有健康节点及**日志**中的握手错误。 |
| **VPN 立即断开** | 确认已授予 VPN 权限，关闭系统对 MDV-HN 的激进省电/电池优化，并查看 `Core` 与 `Android` 日志。 |
| **没有日志或解析器数据** | 请先选中一个配置并尝试连接；运行时解析器统计会在 Go 客户端启动后填充。 |
| **TOML / 二维码 / 链接导入失败** | 确认文件为有效 TOML 语法，或链接以 `masterdns://`、`stormdns://`、`cottendns://` 开头并包含合法的 Base64 JSON。 |
| **局域网共享端口错误或 407** | 端口须位于 `1025–65535` 范围内且 SOCKS5 与 HTTP 端口不能相同；启用认证时请核对用户名与密码。 |
| **构建报错：`verifyMobileAar`** | 运行 `bash ./android/build_go_mobile.sh`（Linux/macOS）或 `android\build_go_mobile.bat`（Windows）重新生成 `android/app/libs/masterdnsvpn.aar`。 |

---

## 参与贡献

欢迎提交贡献！提交 PR 前请遵守 [AGENTS.md](AGENTS.md) 中的约定：
- 使用 **Conventional Commits** 提交信息规范（如 `feat(ui):`、`fix(vpn):`、`chore:`、`docs:`）。
- Android 侧改动不要修改 `go.mod` 与 `go.sum`。
- 提交前运行 `./gradlew :app:assembleDebug :app:testDebugUnitTest` 以及相关 Go 测试。
- 界面改动请复用 `MdvTokens` 与 `ui/components/mdv/` 基础组件，并同步更新多语言资源字符串。

---

## 免责声明

本项目仅供合法的隐私保护、技术研究与网络路由用途。使用者须自行确保遵守所在地的法律法规、网络服务条款及组织政策。

## 许可证

基于 **MIT License** 开源，详见 [LICENSE](LICENSE)。

## 致谢

- **上游核心：** [masterking32](https://github.com/masterking32) 与贡献者维护的 [MasterDnsVPN](https://github.com/masterking32/MasterDnsVPN)
- **Android 客户端：** [Hidden-Node/MasterDnsVPN-AndroidClient](https://github.com/Hidden-Node/MasterDnsVPN-AndroidClient) 维护者与社区测试者
- **核心开源库：** gVisor、Jetpack Compose、Material 3、Hilt、Room、DataStore、CameraX、ZXing、Gson 与 `gomobile`
