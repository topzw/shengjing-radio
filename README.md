# 声境典藏 (ShengJing Radio) — 安卓定制版源码工程

基于 **Kotlin + Jetpack Compose + AndroidX Media3 (ExoPlayer)** 构建的黑金音响厅风格华语谈话电台 App。

## 内置特性
- **30 个精选华语谈话/新闻电台**：新加坡（4）、台湾（10）、中国大陆（16），包含备用线路一键切换（CNR-1、第一财经、96.3 好FM）。
- **原生全协议解码 + 后台播放**：通过 Media3 ExoPlayer 支持 `HLS (.m3u8)`、`AAC`、`M4A`、`MP3`，启用 `usesCleartextTraffic` 完整兼容 `http://` 与 `https://` 电台流；内置 `MediaSessionService` 支持息屏/后台播放与通知栏控制。
- **实时码率显示**：播放时自动从音轨 `Format.bitrate` 读取实际码率（单位 `kbps`），加载前显示源标注码率/协议。
- **收藏、搜索、定时休眠与导出 M3U**：收藏记录本地持久化，支持 15/30/60 分钟定时暂停与一键分享 M3U。

## 打包生成 APK（二选一）

### 方式 1：Android Studio 本地编译
1. 解压后用 Android Studio (Ladybug / 2024.2+) 打开本目录。
2. 等待 Gradle Sync 完成。
3. 菜单选择 `Build` → `Build Bundle(s) / APK(s)` → `Build APK(s)`，即可获得可安装的 `app-debug.apk`。

### 方式 2：GitHub Actions 自动云端打包（无需安装 Android Studio）
1. 将本目录代码推送到你自己的 GitHub 仓库（已内置 `.github/workflows/build-apk.yml`）。
2. 在仓库 `Actions` 页面点击 `Build Android APK` 运行。
3. 构建完成后直接下载 `shengjing-radio-debug-apk` 即可安装到手机。
