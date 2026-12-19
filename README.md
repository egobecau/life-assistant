# 生活助手 · Life Assistant

生活助手是一款用 Kotlin 和 Jetpack Compose 开发的 Android 日常工具。首个功能是多币种汇率换算，方便出行和购物时比较金额。

<img src="docs/screenshots/currency-home.png" width="320" alt="汇率换算首页，显示默认五种货币和计算键盘">

## 功能

- 同屏换算人民币、美元、日元、欧元和港币，可搜索添加、排序和删除币种。点击币种切换基准，长按复制金额。
- 用内置键盘输入金额或四则算式，计算结果即时换算。
- 可自动或手动刷新汇率，断网时使用缓存或内置快照。界面显示汇率日期，支持跟随系统、浅色和深色主题。

## 构建和运行

构建需要 Android SDK 37 和 JDK 25。用 Android Studio 打开项目根目录并同步 Gradle，然后在 Android 17（API 37）或更高版本的真机或模拟器上运行 `app`。Android Studio 会在本机生成 `local.properties`，配置 SDK 路径。

也可以在项目根目录构建调试 APK 并运行 JVM 单元测试。命令行可用 `ANDROID_HOME` 指定 SDK 目录。

**Windows PowerShell**

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

**macOS / Linux**

```bash
sh ./gradlew :app:assembleDebug :app:testDebugUnitTest
```

调试 APK 输出到 `app/build/outputs/apk/debug/app-debug.apk`。

## 汇率数据

- 在线主源使用 ExchangeRate-API 的免 Key 接口，换算页显示来源署名。 [接口文档](https://www.exchangerate-api.com/docs/free)
- 在线备用源和内置离线快照来自 fawazahmed0 currency-api。随包快照采用 CC0 1.0 许可。 [上游许可证](https://github.com/fawazahmed0/exchange-api/blob/main/LICENSE)

## 许可证

项目源码采用 MIT 许可证。 [LICENSE](LICENSE)

Gradle Wrapper 采用 Apache 2.0 许可证，构建依赖沿用各自的许可证。 [Gradle Wrapper 许可证](gradle/wrapper/LICENSE)
