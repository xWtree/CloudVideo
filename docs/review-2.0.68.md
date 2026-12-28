# CloudVideo 2.0.68 多版本发行复核

适配目标为 Bukkit、Paper 与 Folia 26.3 基准，外加 1.21.11 至 26.4.1 多版本打包。以下为修改前检查。

- must_fix（规则 1、2、3、6、7、8）通用插件与 26.4.1 专用插件共用 multiloader/server 的 VideoPlayerPaperPlugin.onEnable，当前只将 Residence 传给 VideoPermissions。需在生命周期内完成一次 FoliaScheduler 初始化和可选 Dominion 的接入。启用事件 → 桥接初始化 → 官方 API 与不可变领地范围索引。权限变更 → 合并的全局任务 → UUID 快照 → PermissionRefreshQueue → FoliaScheduler.runAtEntity（延迟至少 1 tick）→ 玩家权限。只在所属线程访问玩家。玩家操作发起的检查与菜单同步共用 VideoPermissions。停用及重载应取消任务、清理监听和桥接，阻断过期回调，禁止同步等待。
- must_fix（规则 1、6、8）构建器选择 paper-plugin 中新增的 Dominion 实现。检查 API 引用、两种核心的所有权判断入口、软依赖和归档范围。未装 Dominion 的 Bukkit 环境不得加载缺失的 API 类，编译依赖不打包。声明兼容不代表实测。
- suggested_fix（规则 2、8）多端源生成 → 旧版渲染提交和新版纹理接口 → 客户端主线程绘制。保留分页请求有效性与资源回收，生命周期由已有客户端钩子管理。核对未漏打包的音乐和列表资源。
- defer（规则 4、5）本次不引入传送、高频物品事件或新的世界玩家监听。按实际编译清单检查指定五类事件。
- uncertain 各版本核心、Vulkan、其他模组或领地插件并装行为必须按实际验证标注。历史测试不能用作本版运行证据。

## 三轮复核

1. **功能与范围**　多版本构建采用 26.3 的列表、收藏、队列与音乐界面。旧版 MPV 同步单条循环，1.21.11 处理收藏页文字绘制，26.4 系列按公开方法读取控件可见性。两份补充插件统一注册 Dominion 与 Residence。保留原有插件主类、指令、权限和通信标识。Dominion 事件 Future 完成后显式切回 CloudVideo 全局调度器。
2. **Folia 与性能**　以 Folia 26.3 为基准扫描实际纳入构建的 162 个服务端源文件。传统 Bukkit 调度仅在 FoliaScheduler 的普通分支，FoliaTasks 调用官方调度 API。启动检测使用缓存，区域与实体任务至少延迟 1 tick。玩家表由共享锁保护，权限刷新按 UUID 快照合并，实体状态回到所属线程处理。Dominion 的异步回调只提交全局任务，不直接访问玩家或领地实时对象。未发现同步传送、高频物品 getOwner 调用或 PlayerRespawnEvent、PlayerTeleportEvent、PlayerChangedWorldEvent、WorldLoadEvent、WorldUnloadEvent 的监听。
3. **生命周期与资源**　Dominion 桥接在停用时关闭并清理引用。监听和初始化回调均检查生命周期，索引按世界存放不可变范围快照。关闭时取消定时任务与权限刷新，注销事件。两种补充包通过清理任务测试，通用包已在 Shiroha 26.3 正常停服。

实机范围、构建依赖和测试次数见[兼容性记录](compatibility.md)。本次 Shiroha 的实测仅对应 26.3-DEV-ver/26.3@2bf4a17。其他版本的核心行为须分别验证。
