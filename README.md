# Capricornus Timer（摩羯计时）

一个原生 Android 多任务计时应用：任务按天循环，每个任务独立统计时长；大任务下可拆分多个子任务并行计时。

使用 Kotlin + Jetpack Compose 构建，数据全部保存在本机 SQLite，无账号、无联网。

## 功能特性

### 每日循环任务
- 每个任务可设置重复周期：**每天**、**工作日**、**周末**、**仅一次**。
- 每天零点自动清零「今日时长」并开始新的一天，历史累计永久保留。
- 跨零点的计时会在零点自动结束，并按自然日拆分：昨天的计入昨天，今天从零开始。
- 隔天再打开应用（或应用在后台跨天）会自动补做上述收口，无需手动停止。
- 首次启动预置 3 个示例任务（`深度学习` 含 3 个子任务、`阅读`、`运动打卡`），可直接编辑或删除。

### 多任务同时计时
- 多个普通任务或子任务可以同时开始、各自独立停止，互不影响。
- 顶部汇总今日总时长、计时中数量与任务数。
- 应用退出或重启后，仍在进行的计时按实际时间继续累计，不会丢失。

### 大任务与子任务
- 新建时选择「大任务」，卡片会显示「添加第一个子任务」引导；大任务本身不计时，时长由子任务自动汇总。
- 每个子任务独立计时，卡片上分别显示今日时长和累计时长，支持折叠、编辑与删除。
- 已有计时的普通任务也可以通过「添加子任务」升级为大任务，原有记录保留为「直接记录」。
- 删除大任务会连同其子任务及计时记录一并移除，操作前有确认提示。

### 独立的时长统计
- 每张任务卡片显示「今日」与「累计」时长。
- 「统计」页提供近 7 天柱状图、日均时长、专注天数，以及按近 7 天时长排序的任务榜单。
- 点击任务进入详情：今日 / 近 7 天 / 累计时长、7 天趋势图，以及各子任务的时长占比。

### 界面
- 暖纸色 + 深海绿主题，适配浅色与深色模式。
- 自绘四芒星启动图标。

## 安装体验

仓库根目录附带已构建好的调试版安装包：

```text
CapricornusTimer.apk
```

- 版本：1.0（versionCode 1）
- 系统要求：Android 12 及以上（minSdk 31）
- 使用默认调试签名，仅用于安装体验；正式发布请自行构建并签名 release 包。

## 技术栈

| 项目 | 说明 |
| --- | --- |
| 语言 | Kotlin 2.2.10 |
| UI | Jetpack Compose（BOM 2026.02.01）+ Material 3 |
| 存储 | 本地 SQLite（`SQLiteOpenHelper`），表 `tasks` / `sessions` |
| 构建 | Android Gradle Plugin 9.5.3，Gradle Wrapper |
| SDK | compileSdk / targetSdk 37，minSdk 31 |
| 测试 | JUnit 4 |

统计基于原始计时区间（session）实时聚合，不在任务表里冗余存储累计值；每日重置与跨天拆分由自然日边界计算得出。

## 构建与测试

在 Android Studio 中直接打开工程并运行即可，或使用命令行：

```bash
# 运行单元测试
./gradlew :app:testDebugUnitTest

# 构建调试版 APK
./gradlew :app:assembleDebug
```

构建产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

单元测试（`TimeCalculatorTest`）覆盖每日重置、循环规则、并行计时、父子时长汇总、跨零点拆分、夏令时边界与 7 天统计排序等核心逻辑。

## 项目结构

```text
app/src/main/java/com/benben/capricornustimer/
├── MainActivity.kt              # 应用入口
├── TimerViewModel.kt            # 状态管理与计时刷新
├── data/
│   ├── Models.kt                # Task / Session 等数据模型
│   ├── TimerDatabase.kt         # SQLite 建表、迁移、预置示例任务
│   └── TaskRepository.kt        # 任务与计时的增删改查
├── domain/
│   ├── TimeMath.kt              # 自然日边界、跨天拆分等时间计算
│   └── TimeCalculator.kt        # 今日 / 近 7 天 / 累计汇总与排行
└── ui/
    ├── App.kt                   # 主题、底部导航与全局弹层调度
    ├── TodayScreen.kt           # 今日任务页
    ├── StatsScreen.kt           # 统计页
    ├── Sheets.kt                # 新建 / 编辑 / 详情 / 菜单弹层
    ├── Components.kt            # 卡片、柱状图等通用组件
    ├── AppIcons.kt              # 自绘图标
    └── theme/                   # 颜色、字体、主题
```

## 许可证

[MIT](LICENSE) © 2026 Naix
