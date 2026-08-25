# 灵犀起名 (Lingxi Qiming) 🎋

一款专为中国宝宝设计的 Android 婴儿起名应用。它结合了传统姓名学（笔画、读音）与现代交互设计，旨在帮助父母在茫茫汉字中寻找那个最有“灵犀”的名字。

## ✨ 项目亮点

- **智能起名算法**：基于汉字数据库，根据用户指定的笔画数，自动生成音律和谐、寓意美好的名字组合。
- **深度定制姓氏**：
  - 支持**自由输入**姓氏（单姓、复姓均可）。
  - 内置**百家姓专项优化**：针对《百家姓》前 504 个姓氏进行了拼音校准（如“乐”读作 Yuè，“万俟”读作 Mòqí）和笔画精准匹配。
- **精细笔画筛选**：可以指定名字第二字和第三字的笔画数范围，满足特定的取名需求。
- **优雅的收藏功能**：
  - 分类管理男宝宝和女宝宝的备选名单。
  - 支持**一键复制**收藏列表，方便与家人分享讨论。
- **纯粹的体验**：完全离线运行，不依赖后台 API，极速响应。

## 🛠 技术栈

- **UI 框架**：[Jetpack Compose](https://developer.android.com/jetpack/compose) - 全声明式 UI 开发。
- **组件库**：Material Design 3 - 现代、清新的设计语言。
- **编程语言**：Kotlin - 100% 现代化开发体验。
- **数据存储**：SharedPreferences - 用于收藏夹数据的轻量级持久化。
- **架构设计**：采用简洁的响应式编程模型，易于阅读和扩展。

## 📸 界面预览

| 智能起名 | 生成结果 | 我的收藏 |
| :---: | :---: | :---: |
| ![首页](docs/screenshots/main.png) | ![结果页](docs/screenshots/results.png) | ![收藏页](docs/screenshots/favorites.png) |


## 🚀 快速开始

1. **克隆项目**：
   ```bash
   git clone https://github.com/blovelan/baby-name.git
   ```
2. **环境要求**：
   - Android Studio Ladybug | 2024.2.1 或更高版本。
   - Android SDK 34+。
3. **编译运行**：
   在 Android Studio 中打开项目，点击 `Run 'app'` 即可。

## 📄 许可证

本项目采用 [MIT License](LICENSE) 开源。您可以自由地使用、修改和分发。

---

如果这个项目对您有帮助，欢迎点个 **Star** ⭐！
如有建议或 Bug 反馈，欢迎提交 Issue。
