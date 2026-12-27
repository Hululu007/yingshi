# 影音视界手机版

<p align="center">
  <img src="screenshots/yingshi-logo.webp" width="136" alt="影音视界图标" />
</p>

<p align="center"><b>小说 / 短剧 / 漫剧 / 漫画 / 听书 —— 五位一体的聚合阅读与视听客户端</b><br><sub>Flutter 3 + Rust 原生内核 · 液态玻璃 UI · 本地 API 服务</sub></p>

<p align="center">
  <img alt="AppVersion" src="https://img.shields.io/badge/FqApp-1.0.2%2B2-7C3AED?style=flat-square" />
  <img alt="Package" src="https://img.shields.io/badge/Package-yysj.ooook.cn-0EA5E9?style=flat-square" />
  <img alt="Stack" src="https://img.shields.io/badge/Stack-Flutter%20%2B%20Rust%20%2B%20C-22C55E?style=flat-square" />
  <img alt="Bridge" src="https://img.shields.io/badge/FFI-flutter__rust__bridge%202.13-6366F1?style=flat-square" />
  <img alt="License" src="https://img.shields.io/badge/License-GPL--3.0-555555?style=flat-square" />
</p>

> 本仓库是**影音视界**主源码工程（Flutter 包名 `fqapp`、根组件 `FqApp`，Android 包名 `yysj.ooook.cn`），定位为「小说 / 短剧 / 漫剧 / 漫画 / 听书聚合客户端」。它以 **Flutter + Riverpod** 构建跨平台触控与桌面界面，以 **Rust（`fqapi_core`）** 承担接口调度、签名加密与网络上游解析，并内嵌 **C 原生加解密与音频时伸缩核心**，同时收纳了 `android-mobile`、`android-tv`、`lite`、`macos`、`ios`、`tvos` 等独立演进的原生端工程。


## 界面预览

<p align="center"><img src="screenshots/yingshi-tray.png" alt="影音视界托盘" width="92%" /></p>

<p align="center"><img src="screenshots/yingshijie-mobile-1.webp" alt="影音视界 · 手机版界面预览（一）" width="92%" /></p>

<p align="center"><img src="screenshots/yingshijie-mobile-2.webp" alt="影音视界 · 手机版界面预览（二）" width="92%" /></p>


---

## 五大内容形态与核心体验

### 1. 小说阅读：沉浸式排版 + 多源聚合
- **多内容源体系**：内置聚合源、番茄小说导入生态与**书旗源**（`shuqi_reader_source.dart`、`search_shuqi.dart`、`shuqi_detail_page.dart`），支持排行榜（`rank_page`）、分类筛选（`category_page`）与搜索过滤（`search_filters`）。
- **专业阅读器**：章节排版与内容块构建（`chapter_content_blocks`、`chapter_text_formatter`），支持目录正序/倒序、全局章节内全文搜索（`reader_full_search`）、书签（`reader_bookmark_store`）与划线标记（`reader_underline_store`）。
- **自定义文本替换净化**：`text_replacement_engine` + 替换规则管理页，用户可自行编写规则去除广告词或修正错字。
- **社区化阅读元素**：章评/想法（`chapter_ideas`）、评论与楼中楼回复（`comment_reply`）以及官方风格表情包（53 个内置表情令牌）。
- **墨水屏与护眼适配**：专门的墨水屏刷新模式（`eink_refresh.dart`）与外观预热机制（首帧按本地偏好绘制骨架，避免深浅色/墨水屏启动闪屏）。
- **AI 阅读助手**：独立 `ai_reading` 模块（页面与控制器），为阅读过程提供智能辅助。

### 2. 听书与 TTS：原生级高倍速听感
- **双路听书方案**：系统 TTS（`flutter_tts` + `system_tts.dart` 与独立 TTS 设置页）与在线音频播放（`audio_playback_controller.dart`）并行，支持阅读页一键转听书（`reader_audio_bridge.dart`）。
- **WSOLA 变速不变调（原生 C 实现）**：`native/audio_tempo/` 移植自 FFmpeg `af_atempo.c` 的 WSOLA 时伸缩算法并集成 `kissfft`，高倍速听书保持人声不变调。
- **听书细节体验**：句子级旁白（`narration_sentence`）、字幕合成（`audio_subtitle_synth`）、手势分级操作（`playback_gesture_levels`）、悬浮播放窗路由（`audio_floating_routes`）与定时/会话管理（`listening_session`）。
- **离线下载与续传**：音频下载器与断点续传存储（`audio_downloader.dart`、`download_resume_store.dart`），章节缓存支持字节级存储管理（`chapter_cache_store`）。

### 3. 短剧 / 漫剧：竖屏沉浸流
- **竖屏连播物理手感**：`series_pager_physics` 定制滑动手感与「上滑查看更多」Lottie 引导动画，播放器池（`player_pool.dart`）与预加载策略（`player_page_preload.dart`）减少切集黑屏。
- **MP4 原生流解密核心**：内置 C 语言加密静态库 `sp_crypto_core`（`native/crypto_core/`，含 `mp4_cenc.c` CENC 解密流与 AES ECB 实现），支持加密流媒体本地解封装播放。
- **离线追剧与偏好记忆**：短剧下载器（`drama_downloader.dart`）与已缓存短剧页（`cached_dramas_page.dart`），支持画质记忆、静音偏好、短剧字号缩放、评论与分享；内置清洁室无碰撞轨道弹幕调度。

### 4. 漫画与书架管理
- **漫画阅读**：独立 `pages/comic/` 模块与漫画阅读器 `comic_reader_page.dart`，配合 `comic_page_layout` 页面布局优化。
- **双风格书架与分组**：现代书架（`library_shelf_*`）与经典书架（`library_classic_*`）两套视图可切换，支持自定义分组（`shelf_group_store.dart`）与多种排序投影。
- **番茄书架/历史迁移**：支持从番茄导入历史记录与书架数据（`fanqie_history_import`、`fanqie_library_import`、`fanqie_library_capture`），轻松迁移个人书库。
- **UGC 故事**：内置 UGC 故事接口与数据源支持（`ugc_story_api.dart`）。

### 5. 设计质感、隐私与跨设备同步
- **液态玻璃与双设计体系**：本地定制 `third_party/liquid_glass_easy` 液态玻璃组件 + `material_ui` / `cupertino_ui` 双风格组件包，桌面端提供自定义窗口框架与自动隐藏 Dock。
- **加密本地存储与密钥保护**：所有 Hive 盒子经 `EncryptedHive` 加密打开（`hive_ce`），密钥交由平台原生安全存储保管——Android/iOS Keystore/Keychain、Windows **DPAPI**（`windows_dpapi_key_store.dart`）、Linux **libsecret**（`linux_libsecret_key_store.dart`）。
- **老板键（隐私保护）**：内置 `boss_key_service.dart` 与老板键设置页，一键隐藏/恢复隐私内容界面。
- **多端同步与备份**：支持 **WebDAV**（坚果云 / NAS / Alist 等）自动同步与**多设备局域网同步**（`multi_device_sync_service`），另有完整书库备份与还原服务。
- **网络自由度**：支持自定义网络代理（含 SOCKS 代理与系统代理配置）与应用内日志查看器（`log_viewer_page.dart`）。

---

## Rust 原生内核 `fqapi_core`

Rust 工作区位于 `rust/`（crate `fqapi_core`，edition 2021），通过 `flutter_rust_bridge` 2.13 与 Dart 无缝互调，同时也可独立编译为本地 HTTP API 服务：

| 子模块 | 职责 |
| --- | --- |
| `api/` · `endpoints/` · `dispatch.rs` | 接口路由、请求分发与响应统一封装（含 `api_response_decoder` 对应解码） |
| `sign/` · `crypto.rs` | AES-CBC/ECB、MD5、SHA-256、大数 RSA（`num-bigint`）、Base64 与参数签名算法 |
| `device/` | 设备参数与设备池管理（配套 `assets/config/device_pool.example.json`） |
| `upstream/` · `network.rs` | 上游接口请求（`reqwest` HTTP/2 + `rustls` 纯 Rust TLS + SOCKS 代理 + 流式响应） |
| `server.rs` · `service.rs` · `static_files.rs` | 基于 **Axum 0.8** 的 HTTP 服务与静态资源托管（对应 App 内「API 服务」页 `api_service_page.dart`） |
| 内存安全 | 使用 `zeroize` 在敏感数据使用后主动清零内存；`[profile.release]` 开启 LTO 与体积优化 |

同时工程保留多平台独立原生模块（各端按 `AGENTS.md` 规范独立演进）：

```text
lib/ + rust/ + native/   FqApp 核心（Flutter UI + Rust 接口内核 + C 加解密/音频时伸缩）
android/                 FqApp 的 Flutter Android 宿主工程（包名 yysj.ooook.cn，CMake 编译 native）
android-mobile/          原生 Android 手机/平板模块（含 NovelFlutterActivity 嵌入 Flutter 阅读页的混合栈桥接）
android-tv/              独立原生 Android TV 模块（TV 焦点交互与独立更新通道）
lite/                    Android 4.0+（API 14）轻量版模块
macos/ · flutter/        macOS 桌面工程与跨平台（Windows / HarmonyOS 等）工程
ios/ · tvos/             原生 iOS/iPadOS（Swift）与 Apple TV（SwiftUI）客户端工程
shared/                  跨端脚本宿主与公共底层逻辑
test/ · integration_test/  Dart 单元测试与集成测试（含弹幕时序假时钟测试等）
```

---

## 构建指南

### 环境与依赖
| 工具链 | 版本 / 说明 |
| --- | --- |
| Flutter / Dart | Dart `^3.12.2`（项目验证基于 Flutter 3.50 stable 通道） |
| Rust | Rust stable（edition 2021），绑定生成版本 `flutter_rust_bridge` **2.13.0** |
| Android NDK / CMake | NDK `28.2.13676358`（支持 **16 KiB 页大小**对齐）、CMake `3.22.1` |
| JDK | JDK 17（`android/app/build.gradle.kts` 配置） |

### 常用构建命令

```bash
# 1. 拉取 Flutter 依赖
flutter pub get

# 2. Rust 后端库构建（项目自带跨平台构建脚本）
powershell -File scripts/build_rust_backend.ps1   # Windows
bash scripts/build_rust_backend.sh                # Linux / macOS

# 3. 构建 Flutter Android APK（release 签名从 android/keystore.properties 读取）
flutter build apk --release

# 共存测试包（自动改用包名 yysj.ooook.cn.mod、名称「影音视界·改」，与正式版共存）
# Windows PowerShell: $env:FQAPP_COEXIST="true"; flutter build apk --release

# 独立编译本地 HTTP API 服务二进制（rust/ 目录下）
cd rust && cargo build --release --features service --bin fqapi_server

# 原生 Android 手机 / TV 独立模块构建（按 AGENTS.md 各自独立）
python -X utf8 scripts/build_android_mobile.py
python -X utf8 scripts/build_android_tv.py
```

**签名安全设计**：`android/app/build.gradle.kts` 刻意不在缺少 `keystore.properties` / 环境变量时使用公开 debug key 签名 release 包——未配置签名时生成的是未签名 APK；CI 通过 `RELEASE_SIGNER_SHA256` 固定正式证书指纹。

> 本仓库已剔除本地 SDK 安装压缩包（`.tools/`）、开发备份快照（`_backup_*`）、依赖缓存（`tools/`）及所有编译中间产物；同时**不包含**任何 `keystore.properties`、`*.jks`、`*.keystore` 或本地密钥文件。

---

## 开源许可与免责声明

- 本仓库遵循 **GNU GPL v3（详见根目录 `LICENSE`）** 开源。部分底层模块参考/移植自上游开源生态（如 Marco Movie 多端工程、FFmpeg WSOLA 时伸缩 LGPL-2.1+、QuickJS、Media3 等），相应版权声明与第三方许可证文本保留于 `NOTICE`、`THIRD_PARTY_NOTICES.md` 与 `assets/licenses/` 中。
- 本软件仅为阅读与播放聚合工具，**不预置、不托管、不分发任何受版权保护的小说、漫画、音频或影视内容**。所有内容由用户自行合法导入配置并访问，请遵守内容提供方条款与当地法律法规。

---

## 联系我们

<table>
  <tr>
    <td align="center" width="34%"><b>影视界频道</b><br><sub>资源发布 · 接口源更新 · 用户交流</sub></td>
    <td align="center" width="33%"><b>影视界官网（主力站点）</b><br><sub>最新版本下载与发布公告</sub></td>
    <td align="center" width="33%"><b>备用站点</b><br><sub>主站访问异常时使用</sub></td>
  </tr>
  <tr>
    <td align="center"><a href="https://pd.qq.com/s/1sgooqme8"><b>点击加入频道 ↗</b></a><br><code>https://pd.qq.com/s/1sgooqme8</code></td>
    <td align="center"><a href="https://ooook.cn/"><b>https://ooook.cn/</b></a><br><sub>主力站点 · 点击直达</sub></td>
    <td align="center"><a href="https://okfm.cn/"><b>https://okfm.cn/</b></a><br><sub>备用站点 · 点击跳转</sub></td>
  </tr>
</table>

<p align="center">
  <sub>如果本项目对你有帮助，欢迎点亮右上角 ⭐ Star 支持影视界持续迭代。</sub>
</p>
