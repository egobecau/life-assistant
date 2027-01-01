# 生活助手 · Life Assistant

生活助手是一款用 Kotlin 和 Jetpack Compose 开发的 Android 日常工具。可以换算多种货币，估算税费和手续费，并把几种货币的花费合成一个总价。

<img src="docs/screenshots/currency-home.png" width="280" alt="汇率换算首页，显示默认五种货币和计算键盘"> <img src="docs/screenshots/settlement.png" width="280" alt="结算页，把日元和美元的两笔花费合成人民币总价">

## 功能

- 同屏换算人民币、美元、日元、欧元和港币，可搜索添加、排序和删除币种。点击币种切换基准，长按复制金额。
- 用内置键盘输入金额或四则算式，计算结果即时换算。
- 可自动或手动刷新汇率，断网时使用缓存或内置快照。界面显示汇率日期，支持跟随系统、浅色和深色主题。
- 「额外费用」分为邮寄、消费税和手续费。邮寄可选日本、中国、美国、英国、欧盟、韩国、加拿大、澳大利亚或其他国家。邮费自行输入，包邮填 0。已付进口税时可只加邮费。
- 进口税按单笔普通商品估算。酒、烟和礼物不适用。欧盟低值邮包按商品类别数计关税，德国、法国、荷兰提供标准增值税率。缺少适用税率时请手动填写，实际收费以海关为准。
- 工具箱可开启国旗。点主货币框展开键盘，加入结算前可填写备注、调整本笔费用，也可直接确认。结算明细按顺序编号。
- 在结算页记录多笔不同币种的花费，合成一个总价。可修改汇率、保存多张结算单和复制明细，数据只存在本机。

## 构建和运行

构建需要 Android SDK 37 和 JDK 25。用 Android Studio 打开项目根目录并同步 Gradle，然后在 Android 12（API 31）或更高版本的真机或模拟器上运行 `app`。Android Studio 会在本机生成 `local.properties`，配置 SDK 路径。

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

界面数字使用 Barlow 字体，采用 SIL Open Font License 1.1。 [Barlow 许可证](app/src/main/assets/licenses/Barlow-OFL.txt)

Gradle Wrapper 采用 Apache 2.0 许可证，构建依赖沿用各自的许可证。 [Gradle Wrapper 许可证](gradle/wrapper/LICENSE)
