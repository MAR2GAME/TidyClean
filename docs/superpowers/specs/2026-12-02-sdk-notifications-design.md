 # SDK 通知接入设计

## 目标

让 TidyClean 的常驻通知栏和 APP 通知由 Mar2SDK 负责发送与生命周期管理，同时保留当前工程已有通知布局、颜色、图标、文案和点击路由。

## 方案

- 常驻通知继续通过 `com.mar2sdk.core.notify.NotificationUtil.startFGS()` 启动。
- APP 通知继续通过 `com.mar2sdk.core.notify.app.AppNotificationManager.addBatch(scene)` 触发。
- `SdkInitUtils` 在 `Core.init` 完成后安装 `CommercialNotificationRouter`，由 `AppObs.MediaChanged` 将媒体删除事件映射到 `delete_photos`、`delete_videos` 和 `delete_files` 场景。
- SDK 从宿主资源读取同名通知布局和配置。保留当前工程的 `notification_1..6`、`notification_*_mini`、`common_notification*`、颜色、图标和通知 JSON，避免样式回退到 SDK 默认资源。
- 统一 core、impl 和 debug SDK 版本，避免运行时 API 与资源版本混用。
- 保留 `CommercialNotificationRouter.normalizeIntent` 对 `Route`、`Scene` 和 `id` 的兼容处理，确保通知点击继续进入现有 Splash 路由。

## 数据流

1. `MyApp.onCreate` 调用 `SdkInitUtils.initSDK`。
2. `Core.init` 初始化 SDK 通知组件。
3. `CommercialNotificationRouter.install` 注册媒体变化观察者和 Activity 恢复时的基线刷新。
4. 主界面在通知权限允许后以及恢复到前台时调用 `NotificationUtil.startFGS`。
5. 媒体数量减少时，路由器调用 `AppNotificationManager.addBatch`，SDK 根据本地通知配置、内容和样式资源发送 APP 通知。
6. 点击通知后，SDK 启动应用入口并携带 `Route`、`Scene` 等参数，Splash 归一化后按现有页面路由处理。

## 错误处理

- SDK 初始化失败只记录日志并继续应用启动。
- 媒体查询遇到权限不足或其他异常时跳过本次基线更新。
- 通知调度异常记录警告，不影响媒体观察协程和主界面生命周期。
- 通知权限由现有权限弹窗和系统设置入口处理，未授权时不启动常驻通知。

## 验证

- 编译 debug 和 release 变体，确认资源覆盖、SDK API 和 Manifest 声明均可解析。
- 运行现有单元测试。
- 检查通知相关资源名称与 SDK 所需布局控件 ID 一致。
- 检查工作区 diff，确保改动集中在通知接入范围。
