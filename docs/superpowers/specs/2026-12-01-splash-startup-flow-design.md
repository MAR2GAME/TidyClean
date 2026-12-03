# Splash 启动流程设计

## 目标

调整 `SplashActivity` 的启动协调流程，使通知权限、Mar2SDK 初始化、UMP、开屏广告和业务跳转按参考项目的生命周期安全顺序执行，同时保留 TidyClean 现有的通知路由、快捷方式、首次扫描判断、广告位和埋点。

## 流程

1. Splash 进入后规范化 Intent，关闭启动页期间的返回前台开屏广告，并立即申请 Android 13 通知权限。权限已授予或系统版本低于 Android 13 时直接释放等待。权限回调继续记录现有 agree/disagree 事件和偏好值。
2. 权限等待结束后等待 Splash 恢复到 `RESUMED`，等待 Mar2SDK 初始化完成，再启动 UMP 信息初始化和进度动画。
3. 为本次启动创建一个 `ConsentFlow(scene = "startup")`，把同一个流程对象传给 UMP 信息初始化和 Splash 表单展示。等待初始化和表单完成，超时或异常时释放流程，并在最终实时读取 `Core.canRequestAds()`。
4. 允许请求广告时触发开屏广告预加载。预加载不阻塞业务流程。
5. 开屏展示前满足最短视觉时长，并等待 Activity 为 `RESUMED`、进程在前台且窗口获得焦点。通过现有 `AdvertisePageMediator` 调用 `AdActivity.showAd` 的 OPEN/ENTER 点位，等待广告页返回。
6. 广告页关闭、策略拒绝、初始化失败或启动异常时继续本项目现有最终跳转。后台中断会取消未提交的 UMP/开屏阶段、结束流程、跳过本次广告并继续原有路由。

## 保留边界

- `Route`、`AppOpenFrom=shortcut`、`IS_SCAN_PHONE` 和所有现有目标 Activity 不变。
- 现有 `traffic_source`、通知点击、Splash 展示时长和 UMP 事件保持记录。
- Banner 和 Native 不参与启动流程。

## 验证

- 编译 Splash 相关 Kotlin 源码。
- 运行单元测试、Lint、Debug 构建和 Release 构建。
- 检查启动流程没有旧 SDK 调用、没有重复结束 `ConsentFlow`，且开屏入口仍为 `AdActivity`。
