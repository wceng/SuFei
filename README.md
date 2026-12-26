# 素扉 (SuFei) — 数字诗集

<p align="center">
  <a href="https://github.com/wceng/SuFei/releases"><img src="https://img.shields.io/badge/Version-1.7.0-blue?style=for-the-badge" /></a>
  <img src="https://img.shields.io/badge/Android-6.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
  <img src="https://img.shields.io/badge/Kotlin-2.3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-BOM_2025.09.01-4285F4?style=for-the-badge&logo=jetpack-compose&logoColor=white" />
  <a href="https://f-droid.org/packages/dev.wceng.sufei/"><img src="https://img.shields.io/badge/Get_it_on-F-Droid-blue?style=for-the-badge&logo=f-droid" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-green?style=for-the-badge" /></a>
</p>

素扉（SuFei）是一款遵循 **Material 3** 设计规范的极简古诗词阅读应用，内置 20 万余首诗词，完全离线可用，无广告、无社交干扰。它不追求功能堆砌，只想让人安静地读上几首。

---

## 界面预览

<p align="center">
  <img src="screenshots/home.png" width="20%" />
  <img src="screenshots/explore.png" width="20%" />
  <img src="screenshots/collection.png" width="20%" />
  <img src="screenshots/poem_detail.png" width="20%" />
</p>
<p align="center">
  <img src="screenshots/poet_detail.png" width="20%" />
  <img src="screenshots/search_result.png" width="20%" />
  <img src="screenshots/settings.png" width="20%" />
  <img src="screenshots/widget.png" width="20%" />
</p>

> [!TIP]
> 首页采用传统竖排布局，配合衬线字体与妃红印章，还原古籍的阅读氛围；应用内支持 **Material You** 动态取色与 Material 3 自适应导航。

---

## 功能

- **沉浸阅读**：宣纸质感背景与衬线字体，排版随诗词长短句自动适配；支持全局字号调节、自定义阅读字体（内置思源宋体，可导入 TTF/OTF 字体文件）。
- **朗读**：接入系统 TTS，支持全文朗读与逐句高亮。
- **偶遇**：首页是可滑动的卡片堆栈，按热度加权随机推荐，每次滑动都可能翻到一首没读过的诗。
- **万卷检索**：支持关键词搜索与朝代、词牌、标签筛选，并提供标签广场与词牌广场。
- **枕边**：收藏喜欢的诗词、创作与编辑自己的作品、回顾浏览足迹（阅读历史），三栏以日期分组展示。
- **分享**：一键生成诗词卡片图片，或回退为纯文本分享。
- **文体感知**：自动识别诗、词、曲，词作优先展示结尾的精华句。
- **桌面小组件**：「每日一言」展示今日推荐诗词，「枕边诗」把喜欢的诗词固定到桌面。
- **个性化**：支持暗色模式、动态取色、繁简转换（简体 / 繁體香港 / 繁體台灣）。
- **动效与适配**：页面切换采用淡入淡出，原生支持 Android 13+ 预测性返回手势；支持系统文本选择（`ACTION_PROCESS_TEXT`）与 `sufei://explore` 深链。

---

## 诗词库

数据全部内置，支持离线查阅：

- **200,390 首**诗词，涵盖诗、词、曲、文言文等体裁。
- 从先秦到当代，跨越各朝各代。
- **9,999 位**文学家的生平与代表作。
- **1,062 个**标签与 **1,667 个**词牌分类，检索时按需筛选。

> 数据来源：[Poetry_CN - OpenDataLab](https://opendatalab.org.cn/ABear/Poetry_CN)、[poems-db - GitHub](https://github.com/yxcs/poems-db)

---

## 技术栈

| 模块 | 选型 |
| :--- | :--- |
| **语言** | Kotlin 2.3、Java 17 |
| **UI** | Jetpack Compose（BOM 2025.09.01）、Material 3、Material Icons Extended |
| **Navigation** | Navigation 3 |
| **Splash** | Core SplashScreen API |
| **DI** | Hilt 2.57 |
| **Database** | Room 2.8（KSP）、Paging 3 |
| **Storage** | Proto DataStore |
| **Widget** | Jetpack Glance |
| **繁简转换** | OpenCC4J |
| **Concurrency** | Kotlin Coroutines & Flow |
| **Build** | Gradle 9.3（AGP 8.13）、版本目录 `gradle/libs.versions.toml` |
| **平台** | minSdk 23（Android 6.0）、targetSdk 35、compileSdk 36 |

项目按 `data`（Room / DataStore / Repository）、`domain`（UseCase）、`ui`（Compose 页面与组件）分层，依赖由 Hilt 注入。

---

## 下载

- **GitHub Releases**：[前往 Releases](https://github.com/wceng/SuFei/releases)（当前版本 1.7.0）
- **F-Droid**：[在 F-Droid 上获取](https://f-droid.org/packages/dev.wceng.sufei/)

---

## 从源码构建

### 环境要求

- 最新版 Android Studio（自带 JDK 即可）
- JDK 17 或更高版本（编译目标为 Java 17）
- Android SDK Platform 36（`compileSdk = 36`）
- 运行设备：Android 6.0（API 23）及以上

### 克隆并运行

```bash
git clone https://github.com/wceng/SuFei.git
cd SuFei

# 编译 Debug APK（输出：app/build/outputs/apk/debug/app-debug.apk）
./gradlew assembleDebug

# 或直接安装到已连接的设备 / 模拟器
./gradlew installDebug
```

也可以使用 Android Studio 打开项目，等待 Gradle Sync 完成后直接运行。依赖版本统一由 `gradle/libs.versions.toml` 管理。

### 运行测试

```bash
# 单元测试
./gradlew test

# 仪器测试（需要已连接的设备或模拟器）
./gradlew connectedAndroidTest
```

> 首次启动需要将内置诗词导入本地数据库，约 20 万首，耗时取决于设备性能；导入完成后即可完全离线使用。

---

## 已知限制

- 朗读依赖系统 TTS 引擎及中文语音数据，不同设备上的音色与可用性可能不同。
- 「枕边诗」桌面小组件需要先在诗词详情页手动固定内容。
- 仅支持 Android 6.0（API 23）及以上设备。

---

## 参与贡献与反馈

欢迎提交 [Issue](https://github.com/wceng/SuFei/issues) 或 Pull Request。应用内「设置 → 问题反馈」可直接打开预填的 GitHub Issue 页面。

提交 PR 前，建议运行 `./gradlew test`，并尽量保持现有的代码风格与分层结构。

---

## 许可证

本项目以 [MIT License](LICENSE) 开源。
