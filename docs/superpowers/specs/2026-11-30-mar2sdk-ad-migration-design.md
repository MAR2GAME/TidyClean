# Mar2SDK 广告接入替换设计

## 目标

将 TidyClean 中旧广告 SDK 的实现和依赖替换为 Mar2SDK 2.0.15。保留现有广告位 key、业务调用入口和埋点事件。全屏广告统一通过 Mar2SDK impl 模块的 `AdActivity` 展示。Banner 和原生广告暂时停用，保留后续扩展所需的配置边界。

## 架构

- `SdkInitUtils` 负责调用 `Core.init`、安装通知路由并初始化 `AppOpenAdManager`，通过初始化状态为业务调用提供等待能力。
- `AdvertisePageMediator` 保留现有公开方法和广告位解析逻辑。开屏使用 `AdFormat.OPEN` 与 `ScreenAdTrigger.ENTER`，插屏使用 `AdFormat.INTER` 与 `ScreenAdTrigger.LEAVE`，构造 `ScreenAdContext` 后调用 `AdActivity.showAd`。
- 广告 Activity 的返回由宿主 Activity 的 `ON_PAUSE` 到 `ON_RESUME` 生命周期转换观察。广告页启动失败、宿主失效或 SDK 未初始化时直接执行原业务回调。
- 前台回流继续使用原有 open 广告位和机会控制，调用 Mar2SDK 的全屏 Activity。
- 基础 Activity 接入 Mar2SDK impl 的生命周期基类或等价的宿主状态转发，使前台回流判断与 SDK 状态一致。

## 依赖和配置

- `settings.gradle.kts` 增加 GitHub Packages 仓库 `https://maven.pkg.github.com/mar2game/mar2sdk`，从 Gradle 属性或环境变量读取凭证。
- `app` 使用 `com.mar2game.mar2sdk:core:2.0.15`、`impl:2.0.15`，调试构建使用 `debug:2.0.15`。
- 删除旧 `com.pdffox:advertise` 依赖、旧 AdMob 应用元数据、旧广告专用配置字段及 UMP 直接依赖。Firebase Analytics、Crashlytics 和远程配置继续保留。
- 清理旧广告 SDK import、Manifest 声明和无效的旧 proguard 规则。Mar2SDK impl 自带 `AdActivity` Manifest 合并项。

## 数据流和错误处理

1. 应用启动时初始化 Mar2SDK。
2. Splash 预加载阶段调用 `AdLoader.fillAd(LogAdParam.scene_open_app)`，失败时仅记录原有错误事件并继续启动。
3. 开屏或插屏请求先等待 SDK 初始化和宿主 `RESUMED` 状态。
4. `AdActivity.showAd` 返回 `true` 后等待宿主恢复，随后执行一次关闭回调。所有异常和不可用状态都释放等待并继续业务流程。
5. `showAd` 内部负责全局开关、点位频控、路由、概率判断和广告打点，宿主不重复调用旧 SDK 的策略或触发 API。

## 测试和验证

- 为全屏请求封装补充失败测试，覆盖 area key 为空、SDK 未初始化、宿主不可用和成功启动后的回调完成。
- 运行相关单元测试，运行 `:app:lint`，再运行 `:app:assembleDebug` 和 release 构建，确认旧 SDK 类名和依赖不再出现在编译输入中。
- 使用 `rg` 检查 Banner/native 展示调用已停用，现有广告位 key 和业务埋点字符串仍存在。
