# Lumen Browser

一款基于 **Mozilla GeckoView** 引擎打造的极简北欧风 / Arc Search 灵感 Android 浏览器，采用 **Kotlin + Jetpack Compose + Material 3** 构建。

> 克制、安静、专注浏览本身。没有信息流，没有冗余边框，只有柔和的留白、清晰的圆角与强大的 Gecko 渲染引擎。

## 界面预览

| 新标签页 | 浏览页面 & 悬浮地址栏 | 标签页切换器 | 扩展管理 |
| :---: | :---: | :---: | :---: |
| ![New Tab Placeholder](docs/screenshots/new-tab.png) | ![Browser Placeholder](docs/screenshots/browser.png) | ![Tabs Placeholder](docs/screenshots/tabs.png) | ![Extensions Placeholder](docs/screenshots/extensions.png) |

*(推送到 GitHub 后可将实际真机截图放入 `docs/screenshots/` 目录)*

## 核心特性

- **Mozilla GeckoView 内核**：通过 Mozilla 官方 Maven 仓库接入稳定版 `org.mozilla.geckoview:geckoview`，完整支持现代 Web 标准、跟踪保护（ContentBlocking / ETP）与 WebExtensions 扩展。
- **极简北欧视觉系统**：
  - 浅色模式采用暖中性画布（`#F6F4EF`）与克制的雾霾蓝灰（`#3E566E`），深色模式采用低眩光深灰蓝（`#121519`）。
  - 18–20dp 大圆角卡片、胶囊式底部地址栏与充足留白。
- **新标签页**：柔和抽象径向渐变背景 + 2×4 圆角常用网站快捷方式（长按可删除，空位可添加），无新闻流打扰。
- **悬浮底部地址栏**：
  - 滚动网页时自动隐藏/显示，获得无边沉浸浏览体验。
  - 左右滑动地址栏快速切换标签页。
  - 集成跟踪保护盾牌开关、域名胶囊（点击编辑/搜索）、扩展快捷入口、标签页计数角标与菜单按钮。
- **标签页切换器**：双列圆角标签卡片网格 + 底部 `Tabs / Private / Extensions` 分段切换胶囊，右上角提供跟踪保护与主题切换快捷按钮。
- **完整浏览器功能**：
  - 常规 / 无痕（Private）独立 `GeckoSession` 标签池
  - Firefox 扩展支持：通过 AMO 或 `.xpi` 直链安装、启用/停用、卸载
  - 页内查找（Find in Page）
  - 桌面版网站 UA 切换
  - 书签、历史记录、快捷方式（Room 持久化）
  - 搜索引擎、主题模式（跟随系统/浅色/深色）、网页深色偏好、跟踪保护级别（DataStore 持久化）
  - 系统 `DownloadManager` 下载接入与分享菜单
  - 支持接收外部 `http`/`https` 链接、系统分享文本与搜索 Intent

## 项目架构

```text
app/src/main/java/app/geckoflow/browser/
├── LumenApplication.kt              # Application 单例入口
├── MainActivity.kt                  # Compose 宿主、Intent 处理与返回栈管理
├── engine/                          # 浏览器引擎层
│   ├── GeckoRuntimeManager.kt       # 进程级唯一 GeckoRuntime 单例与隐私/主题配置
│   ├── BrowserTabController.kt      # GeckoSession 标签池、Delegates、查找与下载
│   ├── WebExtensionManager.kt       # WebExtensionController 封装
│   └── TabModels.kt                 # 标签页、查找、扩展与下载状态模型
├── data/                            # 数据与持久化层
│   ├── db/
│   │   ├── Entities.kt              # Room 实体：Bookmark / History / Shortcut
│   │   ├── Daos.kt                  # Room DAO 接口
│   │   └── AppDatabase.kt           # Room 数据库单例
│   ├── repository/
│   │   └── BrowserRepository.kt     # 业务数据仓库
│   └── settings/
│       └── SettingsRepository.kt    # Jetpack DataStore 设置仓库
└── ui/                              # 界面与设计系统
    ├── BrowserViewModel.kt          # 统一状态管理
    ├── theme/                       # 北欧风色彩、字体与 Material 3 主题
    ├── components/                  # 悬浮地址栏、页内查找条、标签切换器、菜单面板
    └── screens/                     # 新标签页、浏览页、书签、历史、下载、扩展、设置
```

## 技术栈

| 模块 | 技术选型 |
| --- | --- |
| 语言 | Kotlin 2.0.21 |
| UI 框架 | Jetpack Compose + Material 3 (BOM 2024.12.01) |
| 浏览器内核 | Mozilla GeckoView (`156.0.20260921121718`) |
| 本地数据库 | Room 2.6.1 (KSP) |
| 偏好设置 | Jetpack DataStore Preferences 1.1.1 |
| SDK 版本 | `minSdk = 26` / `targetSdk = 35` / `compileSdk = 35` |
| JDK | Java 17 |

## 本地构建（Android Studio）

1. 使用 **Android Studio Ladybug / Meerkat** 或更新版本打开项目根目录。
2. 确认 Gradle JDK 设置为 **JDK 17**（`Settings -> Build, Execution, Deployment -> Build Tools -> Gradle`）。
3. 等待 Gradle 同步并从 `maven.mozilla.org` 拉取 GeckoView 依赖（首次下载 AAR 体积较大，请耐心等待）。
4. 连接 Android 设备或模拟器（API 26+），点击 **Run** 即可构建运行；或通过 `Build -> Build Bundle(s) / APK(s) -> Build APK(s)` 生成安装包。

## 推送到 GitHub 并通过 Actions 自动编译 APK

本项目已自带 `.git` 仓库与 `.github/workflows/android-build.yml` 工作流。

1. 在 GitHub 上创建一个新的空仓库（例如 `lumen-browser`）。
2. 在解压后的项目根目录执行：

```bash
git remote add origin https://github.com/<你的用户名>/lumen-browser.git
git branch -M main
git push -u origin main
```

3. 打开仓库页面的 **Actions** 标签，等待 **Android Debug Build** 运行完成。
4. 点击对应运行记录，在底部的 **Artifacts** 区域下载 `lumen-browser-debug-apk`，解压后即可得到可安装的 Debug APK。

## 开源协议

本项目采用 [MIT License](LICENSE) 开源。Mozilla GeckoView 遵循其自身的 MPL 2.0 协议。
