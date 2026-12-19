# 2.0.56 补充适配记录

基线为 xWtree/CloudVideo 的 ecc5793。保留作者已有的 Fabric 1.21.11、26.2、26.3，NeoForge 1.21.1 和所有原有服务端模块。补充构建单独生成多加载器客户端和 Bukkit 兼容插件，原模块源码保持不变。


## 26.3 音乐屏幕移植测试

本次音乐屏幕更新基于 CloudVideo 2.0.56，覆盖 Minecraft 1.21.11、26.1、26.1.1、26.1.2 和 26.2 的 Fabric、Forge 与 NeoForge。每个游戏版本各有三个包。原有 Fabric 和服务端模块仍使用原有构建方式。

- 使用 26.3 的界面和音乐屏幕代码，包含封面取色、唱片动画、标题、歌手、滚动歌词、进度和时长。旧版使用各自的窗口、相机及播放后端。着色器使用游戏内置的动态变换参数布局，1.21.11 和 26.1 系列适配旧字形图集及上传签名。
- 在 Fabric 1.21.11、26.1、26.1.1、26.1.2、26.2 的隔离客户端中加载匹配的 Fabric API，使用独立测试模组向音乐屏幕提供本地中文标题、歌手和带时间戳的歌词。在 1000 ms 和 3100 ms 分别选中第 1 行和第 2 行，两次均生成 4 组绘制指令。打开设置界面后复查日志，未再发现动态变换参数布局导致的链接错误。日志位于 `work/music-check/<游戏版本>/run.log`。
- 离线实例无法连接账号、Realms 和外部播放依赖服务。26.1 系列测试实例缺少原版资源索引 30，启动时报告游戏图标加载错误。测试确认模组字体、唱片贴图和着色器可以读取，未验证真实曲目播放、最终画面与 26.3 逐帧一致、Iris 光影或多人同步。检测到 Iris 时使用普通文字路径。Forge、NeoForge 仅完成构建和静态检查。NeoForge 编译仍有 Dist 枚举元数据警告。

本地构建使用 JDK 25 和现有依赖缓存。设置 `CLOUDVIDEO_OUTPUT` 可以将产物与原发行包隔离。以下命令构建整套补充包，并校验全部组合。

```powershell
$env:CLOUDVIDEO_OUTPUT = 'build/music-review'
node multiloader/build.cjs
./multiloader/verify.ps1
```

整套构建通过 1,047 项静态检查。15 个更新包的两套字体和两张唱片贴图均与 26.3 源文件逐一核对 SHA-256。发行版校验清单包含 23 个补充客户端、2 个补充插件和 2 个 26.3 原版文件。构建时使用的测试模组和样例歌词不随 JAR 分发。下文的原版构建、包数量和验证记录均指先前发布的版本。

## 同步前检查

|分类|入口及路径|上下文和所有者|跨界数据及释放|规则|
|---|---|---|---|---|
|must_fix|新组合构建 → sources.cjs → ScreenRenderer、MusicGlyphPipeline → 渲染提交|构建进程及游戏渲染线程|源文件副本与帧快照，按帧替换，退出释放|适配新管线，仅处理新增组合|
|must_fix|Bukkit 包 → onEnable → FoliaScheduler → FoliaTasks → shutdown|启动及对应全局、区域、实体、异步任务|复用旧适配的句柄与退出清理，保留最少一刻延迟|1、3、7、8|
|defer|命令和插件消息 → ServerPacketHandler → VideoPermissions → 权限检查|玩家实体 → 实体所有者|本次沿用作者最新权限判断及生命周期，无新增共享表|2、6、8|
|defer|展示清理 → 区域检查 → 实体任务 → 移除|全局、区域、实体交接|键与 UUID，停用取消任务，复用已有 Bukkit 适配|6、7、8|
|uncertain|加载器补丁、不同 Folia 核心及 Residence → 运行时回调|实际核心与第三方实现|需对应实服确认|4、5、6、8|

## 初次发布时的验证结果

本次基线为 [xWtree/CloudVideo 的 ecc5793](https://github.com/xWtree/CloudVideo/commit/ecc5793bb224912fd30c33e2b4c2527137d8082a)。CloudXmc 仓库本次读取到的主分支为 c05f070（2.0.44）。所有补充包的版本均取自作者的 `gradle.properties`。具体选包见 [README](../README.md#下载与安装)。

| 环境 | 已确认的结果 | 证据与限制 |
|---|---|---|
| Minecraft 26.4.1、Fabric Loader 0.20.1、Paper 26.4.1 build 74、Java 25 | 本机回环连接成功，玩家 VideoTest 进服，首次握手 180 ms，控制台执行 vlcversion 得到响应 | `work/live/26.4.1-join/run.log`、`work/live/paper2641/run.log`。首次缺少游戏资源，补齐并校验后复测通过 |
| Paper 1.21.11 build 132、Java 21 | 通用包加载、启用、控制台命令及停服 | `work/live/paper/run.log` |
| 服务端 Java 21 单元测试 | 218 项中 212 通过、0 失败、5 中止、1 跳过 | `work/tests21.log`。最初用 Java 25 运行时旧版 Byte Buddy 不支持该字节码，改用通用包对应的 Java 21 复测 |
| 全部 21 个客户端补充包和 2 个插件包 | 715 项静态检查通过 | `work/verified.log`。检查加载器元数据、游戏版本、部分 Mixin 目标、字节码和插件包内容，无法覆盖全部运行时注入 |
| Bukkit | 普通分支以 Spigot API 编译，Paper 与 Folia 专有类单独编译 | `work/spigot.log`。未在独立 Bukkit 核心运行 |
| Forge 和 NeoForge | 两类入口和客户端代码已编译 | 26.4.1 Forge 使用 68.0.1，NeoForge 使用 FML 13.0.2，编译器提示缺少 Dist 枚举元数据。尚未用这两个加载器启动 |
| Folia 26.4.1 | 专用包以 Paper 26.4.1 API 编译，保留 Folia 调度路径 | 本次 Folia 官方构建查询返回 HTTP 404，API 版本列表未找到目标版本。核心行为为 uncertain，需在目标核心复核 |

两个端的启动日志均为 **2.0.56**。[VideoProtocol](../src/main/java/com/github/squi2rel/vp/network/VideoProtocol.java) 会向旧端声明支持观影区显示名的 2.0.21 协议能力，因此连接日志的 `remote_version` 和 `/vlcversion` 可以显示 `2.0.21`。安装版本以加载器及插件启动日志为准。

测试实例采用离线模式并限制外网，本次没有验证账号服务、MPV / VLC 原生播放依赖下载、视频播放、歌词画面或多人同步。26.4 和 26.4.1 适配了文字管线和 NativeImage 字形上传。检测到 Iris 时使用普通文字路径，未沿用 26.3 的 Iris 管线注册接口。原版 Fabric 26.3 的光影实测结论仅适用于原版。

## Folia 三轮复核

以下为 Folia 26.3 基准及 26.4.1 目标的静态检查，实服线程行为仍需对应核心验证。

1. **功能范围** 补充插件通过 `multiloader/server-sources.cjs` 选取兼容类，复用作者的权限实现、配置和插件描述。保留 CloudVideo 主类、命令、权限、频道和配置键。插件只包含自身类，公共库由核心按 Maven 坐标加载。
2. **调度和并发** 启用时由 FoliaScheduler 一次检测并缓存结果，FoliaTasks 直接调用官方 API。普通 Bukkit 调度仅在封装的非 Folia 分支使用。区域和实体任务的延迟至少 1 tick。展示清理按世界键、坐标、UUID 转交区域，检查实体归属后处理。DataHolder 的复合状态使用 LOCK，展示清理任务集合使用并发集合。未发现同步传送、高频物品 getOwner() 或对 PlayerRespawnEvent、PlayerTeleportEvent、PlayerChangedWorldEvent、WorldLoadEvent、WorldUnloadEvent 的监听。
3. **生命周期** 检查玩家退出、任务取消、世界保存队列和停用路径。停用时关闭更新检查、统计、提供器和原生运行时，清理跟踪与权限刷新，注销监听及插件消息频道，关闭执行器和调度封装。跨区域并发、重复重载及 Residence 第三方线程约定尚未在 Folia 26.4.1 验证。`folia-supported: true` 仅表示允许加载。

## 构建与复核

在仓库根目录执行 [README 中的构建命令](../README.md#多加载器补充包)。`work/env.json` 的 common 存放公共依赖路径，versions 为各游戏 JAR 和编译库。26.4.1 使用 Mojang 版本清单核对过的游戏 JAR。部分依赖指向上层工作区和本机缓存，迁移机器时需重新配置。保留这些缓存才能离线复现。

`work/` 中另需 ZXing、Brotli、bStats、Forge、NeoForge FML 和 Iris 编译库，对应 core.jar、dec.jar、bs.jar、fml.jar、forge2641.jar、neo13.jar、iris.jar。26.4.1 专用插件另外使用 paper2641.jar 和 adventure5.jar（5.2.0）。服务端测试使用本机的 `node work/server.cjs paper`、`node work/server.cjs spigot`、`node work/server.cjs test`，测试运行时需将 Java 21 放在 PATH 首位。构建目录和测试日志均保留在本地。
