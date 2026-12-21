# 2.0.62 补充包审查

基线为 xWtree/CloudVideo v2.0.62，提交 be3ec91。下列改动只涉及补充包。作者原版不重打包。

## 服务端修改前记录（Folia 26.3 基准及 26.4.1 目标）

- must_fix（规则 1、3、6、8）启动 → 兼容主类 → 命令注册和 PaperLanguage → PaperTexts。旧兼容主类未注册新主命令及补全，缺少语言资源和组件发送接口。启动线程加载默认配置，语言重载由命令上下文复制玩家 UUID 和生命周期编号，经异步任务读取文件，发布不可变消息表。结果返回实体或全局控制台，关闭时取消任务并关闭语言对象，禁止旧回调更新新实例。
- must_fix（规则 2、6、8）加入及网络包 → ClientVersionTracker / DataHolder → 玩家消息。兼容副本遗漏 2.0.62 前缀和翻译覆盖。消息以不可变组件跨线程传递，玩家状态归实体线程所有，退出或插件停用时清除会话和超时任务。
- suggested_fix（规则 2、6、7、8）客户端队列编辑 → ServerPacketHandler → VideoScreen → PlaybackQueue → ScreenBroadcaster。检查操作者权限、队列标识、锁和玩家归属，按实体调度发送快照，区域及实体延迟下限 1 tick。退出或停用时清理在线表。
- uncertain（规则 4、5、6、8）第三方 Residence 行为以及 Folia 实际跨区执行须结合目标核心实测。初检未找到同步传送、指定五类事件监听或物品事件 getOwner 调用。
- must_fix（规则 2、6、7、8）DisplayCleanupService.cleanup → cleanupGroup → BukkitCleanupExecutor.dispatch → 全局解析世界 → 所属区域检查区块 → 实体线程 removeMarked。传递 UUID、坐标、标记键快照，世界及实体句柄仅作调度定位。旧流程在提交后才登记句柄，提前完成、退休或停用时存在漏清理窗口。应统一管理完成、退休与停用，禁止已关闭的任务继续删除实体，Folia 全局阶段按键查世界，不遍历世界状态。

## 三轮复核

1. **功能和范围。** 以 xWtree 的 v2.0.62 为准。源码差异限定在 multiloader 和项目文档，原模块、插件名、主类、频道、命令名、权限节点和配置键保持不变。补充包同步语言文件、MiniMessage 前缀、分组帮助、Tab 补全、队列置顶与删除。队列修改仍由服务端检查 FORCE_SKIP、版本及索引，保留播放中的首项。公共依赖通过核心加载。作者两个 26.3 原件按 Release 元数据核验，不含本次兼容层修改。
2. **Folia 与性能。** 扫描本次服务端构建选择的 154 个源文件。FoliaScheduler 在启用时检测 RegionizedServer 并缓存，传统 BukkitScheduler 仅在非 Folia 分支，FoliaTasks 直接使用官方调度 API。区域和实体任务至少延后 1 tick。清理阶段先按世界键定位，区域内检查区块，实体移动时重新调度，在所属线程核对 UUID 和标记后才能删除。DataHolder 用 LOCK 保护复合修改，展示记录用锁保护并限制为 32 组、每组 4096 条，消息使用不可变快照。未找到同步传送或物品事件 getOwner 调用。
3. **生命周期。** 语言重载异步读文件，按生命周期编号回送结果。展示清理的领取、完成和停用由 CleanupTasks 同步，锁外取消句柄。两份补充插件都通过回调先完成、重复完成、关闭时仍有任务、关闭后返回句柄及重复关闭的回归测试。复核退出、权限刷新、保存队列和停用路径，包括注销监听与消息频道、关闭语言对象、提供器、运行库、统计、更新检查和调度器。实服语言文件重载与正常停服通过，尚未执行整插件热替换、跨区高并发或长期泄漏测试。

### Folia 事件与版本边界

在构建范围内没有监听 PlayerRespawnEvent、PlayerTeleportEvent、PlayerChangedWorldEvent、WorldLoadEvent 或 WorldUnloadEvent，故无受影响的类和监听器。Folia 26.3 build 31 的实际 folia-api JAR 可列出这五个事件类，与规则中“没有 API”这一笼统描述有差异。类存在不能证明所有路径都会触发事件，触发时机和其他版本的可用性均为 uncertain。未将这些事件引入兼容包。

Folia 1.21.11 build 14、26.1.2 build 8、26.3 build 31 有本机启停记录。26.3 实服运行的是补充通用包。Folia 26.4.1 官方构建查询返回 404，未用对应核心验证。跨区压力、Residence 联动以及独立 Bukkit 核心运行行为列为 uncertain。folia-supported 仅表示核心允许载入。

## 本地测试结论

- 25 个补充包静态检查 1,303 项通过。所有 27 个文件的 JUnit 共 6,183 项通过，0 失败，15 项因外部网络样本未提供而中止。每份服务端均有 5 项中止，涉及 B 站常规与签名请求、B23 短链、抖音视频和直播。
- 旧反馈在受测的 26.1.2 Fabric Loader 四个版本上未复现。13 组 MPV 纯音乐播放/暂停/停止均通过，验证到绘制指令。26.4 系列资源重载存在间歇性原生退出，移除 CloudVideo 后也能复现。测试条件、失败记录及暂时可用的组合见[兼容性记录](compatibility.md)。
- 汇总了 52 次客户端实验（含 4 次无 CloudVideo 的对照）、6 个核心和 5 组进服结果。服务端注入临时中文文本、重载及恢复由 UTF-8 日志复核。所有实服测试均在本机回环地址运行，结束后已关闭。
- Forge / NeoForge 没有做真实加载器启动，Bukkit 仅用 Spigot API 编译普通分支。原版 26.3 两个文件没有参与实机联调。自动化测试未覆盖真实互联网点播、联网首次依赖下载、VLC、最终画面或多人同步。发行页提供 25 个补充包及覆盖全部 27 个 JAR 的校验清单。

## 作者原包 SHA-256

```text
c58f88b06bc392c77875ef6a6a2283c58ef5abdcb73ee9eb766c26579412a3a2  CloudVideo-2.0.62-26.3.jar
4571a828618bc14c5ac8bb5d7751ac8e05a61a70f01749564e432cd7786521b9  CloudVideo-Paper-2.0.62-26.3.jar
```
