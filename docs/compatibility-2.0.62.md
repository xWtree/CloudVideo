# CloudVideo 2.0.62 多加载器兼容性（历史记录）

适配基线为 [xWtree/CloudVideo v2.0.62](https://github.com/xWtree/CloudVideo/releases/tag/v2.0.62) 的 `be3ec91ac6f9227b4fca4ab86d4f382de82c70bb`。发行页保留两个原件，并提供 25 个补充包及 [SHA256SUMS.txt](https://github.com/xWtree/CloudVideo/releases/download/v2.0.62/SHA256SUMS.txt)。补充包源码位于主分支，原发行标签保持不变。[安装选包表](../README.md#选择下载包) · [本次审查](review-2.0.62.md)

## 包和加载器

| 类别 | 游戏版本 | 文件数 | 备注 |
| --- | --- | ---: | --- |
| 作者原件 | 26.3 | 2 | Fabric 客户端、Paper / Folia 插件各一份，未重编 |
| Fabric 补充 | 1.21.11、26.1、26.1.1、26.1.2、26.2、26.4、26.4.1 | 7 | Loader 最低声明 0.17.3，推荐 0.20.1 配套 Fabric API |
| Forge / NeoForge 补充 | 上述七版及 26.3 | 16 | 两种加载器各八份，按游戏版本单独打包 |
| Bukkit / Paper / Folia 补充 | 上述八版 | 2 | 通用版覆盖至 26.4，26.4.1 使用专用包。一次只安装一个 |

补充客户端沿用作者 26.3 的音乐界面、字体、唱片贴图、着色器和队列编辑协议。1.21.11 至 26.2 通过世界提交队列绘制屏幕和预览，按各版本调整名称牌遮挡和字形上传。26.4 系列调整世界绘制和颜色深度布局。旧版渲染时序、Iris 光影及最终像素一致性仍需验证。README 中的 2.0.56 光影和 2.0.44 带宽数据是历史记录。

## 之前反馈的回归结果

| 问题 | 自动化复测 | 结论 |
| --- | --- | --- |
| 26.1.2 只能在 Loader 0.18 及以下运行 | 0.17.3、0.18.4、0.19.4、0.20.1 分别不装 Fabric API 进游戏，检查指令、协议、配置、编辑器、设置、两轮资源重载、退出。另测 0.20.1 加 API 0.155.5 | 各轮 63 项通过。0.20.1 加 API 已进 Paper 和 Folia 26.1.2。未复现旧崩溃，未覆盖所有第三方整合包 |
| 纯音乐播放时只显示占位图 | 实例化屏幕和音乐覆盖层，用 MPV 加载本地 WAV，检查播放、暂停、停止和清理。七个补充 Fabric 客户端均测试 0.20.1 加 API。26.1.2 另测 0.18.4、0.19.4 加 API 和上述四个 Loader 无 API | 13 组通过。无视频帧时仍识别有效媒体，绘制指令由 2 组增至 7 组，暂停时保留，停止后恢复。测试以静音输出运行，没有核对真实扬声器、最终屏幕像素或在线歌曲 |
| 文件大小及版本混用 | 对照清单的 JAR 文件名、包内版本、入口、资源和原件哈希 | 成品均为 2.0.62。服务端不内嵌客户端美术资源和第三方库，下载后可按文件名核对 SHA-256 |
| 升级后重复下载 MPV | 运行 NativePackageManagerInstallTest 的旧版本安装记录复用和文件完整性用例 | 用例通过，未执行联网升级全流程 |

Fabric 补充包用兼容的 Mixin 注解签名编译两个字形注入点，避免旧版 MixinExtras 解析 Redirect 时失败。无资源加载模块才自行注册资源，避免字体和贴图重复。音乐界面使用 MPV 的媒体状态，纯音频无需等待视频帧。原版 Fabric 26.3 仍遵循作者的依赖要求。

## 26.4 和 26.4.1 的资源重载风险

Windows、JDK 25、NVIDIA 616.92 环境中出现过退出码 `0xC0000005`（3221225477）。异常发生在初始资源加载或再次加载期间。以下是本机重复测试，尚无法确定底层原因。

- `standard` 至 `standard3` 使用 Vulkan、4 GB 堆、Loader 0.20.1 和对应 API，两个版本各连续通过三轮，每轮两次重载。API 分别为 0.169.4 和 0.170.0。
- `deep` 和 `standalone` 限制 4 个处理器、分层编译级别 1 和 2200 MB 堆时两版均出现异常。4 GB 堆下，Vulkan 使用 0.17.3 无 API 或 OpenGL 使用 0.20.1 加 API 也发生过退出。
- `glNoMod` 和 `glNoMod2` 移除 CloudVideo，仅保留 API 和重载探针。OpenGL 下两个版本各出现一次相同退出码和一次正常结束。该异常在没有 CloudVideo 时也可出现，仍不能排除模组影响。
- `singleGL` 和 `singleGLsolo` 在 OpenGL 下加 `-Dmax.bg.threads=1`，两个版本的 0.20.1 加 API、0.17.3 无 API 均通过。Vulkan 限制后台线程并加 `-XX:ActiveProcessorCount=2` 的两种组合也通过。可将限线程参数用于临时排查，未在模组中强制更改游戏设置。

## 自动化覆盖

- 25 个补充包通过 1,303 项静态检查，两种服务端包另测清理任务交错顺序。24 个客户端逐包运行相同的 231 项 Java 测试，共 5,544 项通过。三份插件各 213 项通过、5 项因缺少 B 站、B23、抖音的外部样本中止，共 639 项通过、15 项中止、0 项失败。服务端 MPV 使用本地音视频样本。测试次数包含不同 JAR 重复运行的同一用例。
- Paper 1.21.11-132、26.1.2-74、26.4.1-74，Folia 1.21.11-14、26.1.2-8、26.3-31 在本机离线环境中验证插件启用、调度模式、帮助和版本指令、修改并恢复语言文件、保存和正常关闭。26.4.1 使用专用包，其余用通用包。除 Folia 26.3 外，其余五组同时验证 Fabric 0.20.1 登录握手和断开。
- 旧端协商时日志中的 `remote_version=2.0.21` 是 [VideoProtocol](../src/main/java/com/github/squi2rel/vp/network/VideoProtocol.java) 的能力标记，安装版本以模组和插件元数据为准。
- Forge 和 NeoForge 完成编译、静态检查及对 JAR 执行 Java 测试，未在实际加载器启动。NeoForge 仍有 Dist 枚举元数据编译警告。Bukkit 普通分支以 Spigot API 编译，未在独立核心运行。未取得 Folia 26.4.1 实服核心。两份作者原包只核对完整性并运行 Java 测试。没有验证 VLC、第三方光影、跨区多人播放或公网媒体服务。

## 构建与复核

Windows 环境使用 Node.js 24、PowerShell、JDK 25，1.21.11 和通用服务端目标为 Java 21。构建前准备本地 `work/env.json` 中的 common、versions 和 mappings 路径。需要本机游戏及编译缓存，迁移后需重新配置。另需 `work/` 下的 core.jar、dec.jar、bs.jar、fml.jar、forge2641.jar、neo13.jar、iris.jar、paper2641.jar、adventure5.jar 以及 `work/lib/sponge-mixin-0.17.0+mixin.0.8.7.jar`，最后一项由构建脚本校验 SHA-256。构建工具、游戏本体和运行库不会放入插件。

```powershell
$env:CLOUDVIDEO_OUTPUT = 'build/rebuild'
node multiloader/build.cjs
./multiloader/verify.ps1
```

在新目录复建可避免覆盖实测包，脚本仅生成 25 个补充文件。若需 27 个文件的清单，在校验前将两份作者原件复制到输出目录。构建时间戳会影响重建 JAR 的哈希。仅构建补充 Fabric 客户端时使用 `node multiloader/build.cjs --fabric-only` 和 `./multiloader/verify.ps1 -FabricOnly`。

校验脚本在输出目录生成 SHA256SUMS.txt。官方发行页的清单覆盖全部 27 个文件。各平台的单元测试及实机检查范围见[审查报告](review-2.0.62.md)。
