# 素扉 (SuFei) — 数字诗集

<p align="center">
  <img src="https://img.shields.io/badge/Android-Ladybug+-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-1.7-4285F4?style=for-the-badge&logo=jetpack-compose&logoColor=white" />
  <img src="https://img.shields.io/badge/Get_it_on-F--Droid-blue?style=for-the-badge&logo=f-droid" />
  <img src="https://img.shields.io/badge/License-MIT-green?style=for-the-badge" />
</p>

素扉（SuFei）是一款遵循 **Material 3** 设计规范的极简古诗词阅读应用，内置二十余万首诗词，离线可用。它不追求功能堆砌，只想让人安静地读上几首。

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
> 首页采用传统竖排布局，配合衬线字体与妃红印章，还原古籍的阅读氛围；应用内支持 **Material You** 动态取色。

---

## 功能

- **架构**：遵循 Clean Architecture，代码分层清晰，方便维护与扩展。
- **阅读**：宣纸质感背景与衬线字体，排版随诗词长短句自动适配，读起来自然舒适。
- **朗读**：接入系统 TTS，支持全文朗读与逐句高亮。
- **随机偶遇**：首页是无限卡片堆栈，每次滑动都可能翻到一首没读过的诗。
- **检索**：按朝代、词牌、标签三级过滤，快速定位。
- **文体感知**：自动识别诗、词、曲，词作优先展示结尾的精华句。
- **动效**：页面切换采用淡入淡出，原生支持 Android 13+ 预测性返回手势。
- **桌面小组件**：「每日一言」与「枕边诗」，把诗放在桌面上，随时看一眼。

---

## 诗词库

数据全部内置，支持离线查阅：

- 诗、词、曲、文言文等体裁都有收录。
- 从先秦到近现代，跨越各朝各代。
- 收录 10,000 余位文学家的生平与代表作。
- 上千个意境标签与词牌分类，检索时按需筛选。

> 数据来源：[Poetry_CN - OpenDataLab](https://opendatalab.org.cn/ABear/Poetry_CN)、[poems-db - GitHub](https://github.com/yxcs/poems-db)

---

## 技术栈

| 模块 | 选型 |
| :--- | :--- |
| **UI** | Jetpack Compose (1.7+) |
| **Navigation** | Navigation 3 |
| **Splash** | Core SplashScreen API |
| **DI** | Hilt |
| **Database** | Room |
| **Storage** | Proto DataStore |
| **Concurrency** | Kotlin Coroutines & Flow |

---

## 下载

- **GitHub Releases**：[前往 Releases](https://github.com/wceng/SuFei/releases)
- **F-Droid**：[在 F-Droid 上获取](https://f-droid.org/zh_Hans/packages/dev.wceng.sufei/)

---

## 从源码构建

1. 使用最新版 Android Studio。
2. 克隆仓库：`git clone https://github.com/wceng/SuFei.git`
3. 依赖由 `libs.versions.toml` 管理，Sync Gradle 后即可运行。

---

## 许可证

本项目以 [MIT License](LICENSE) 开源。欢迎提交 Issue 或 PR。

---
