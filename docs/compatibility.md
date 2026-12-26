# CloudVideo 2.0.68 多版本兼容性

[选包表](../README.md#选择下载包) · [发行页](https://github.com/xWtree/CloudVideo/releases/tag/v2.0.68) · [校验清单](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/SHA256SUMS.txt) · [本版审查](review-2.0.68.md)

适配 Minecraft 1.21.11、26.1、26.1.1、26.1.2、26.2、26.3、26.4 和 26.4.1。每个版本提供 Fabric、Forge、NeoForge 各一个客户端，服务端按下表选一份。1.21.11 使用 Java 21，26.x 使用 Java 25。

| 包 | 数量 | 适用范围 |
| --- | ---: | --- |
| Fabric | 8 | 26.3 需要 Loader 0.20.1 或更新版本和 Fabric API ≥ 0.166.2+26.3。其他版本的包声明 Loader ≥ 0.17.3 |
| Forge、NeoForge | 16 | 按游戏版本和加载器分别编译 |
| CloudVideo-Paper-2.0.68-26.3.jar | 1 | 推荐用于 Paper / Folia 26.3 |
| CloudVideo-Server-2.0.68.jar | 1 | 列出的 1.21.11 至 26.4 版本，Bukkit 兼容核心需要支持插件库加载 |
| CloudVideo-Server-26.4.1-2.0.68.jar | 1 | 26.4.1 专用 |

## 本次验证

- 27 个 JAR 均校验版本与 SHA-256。对 25 个补充包执行 1,506 项静态检查，覆盖入口、Mixin 目标、字节码版本、音乐资源、循环播放和插件声明等。两份补充插件的清理任务测试通过。
- 客户端 24 × 246 项 Java 测试通过。服务端每包通过 224 项，含独立运行的本地 MPV 采样。每包各 5 项外网测试因缺少 B 站、B23 和抖音样本跳过。合计 6,576 项通过、15 项跳过、0 失败。相同用例按安装包重复运行。Java 测试使用共享测试环境，1.21.11 Fabric 测试同步转换至 intermediary 映射。
- Fabric 26.3 在受控目录数据下验证跨页、反向滚动、详情返回和选歌。使用 Iris、Sodium 与 Complementary Unbound + Euphoria Patches 验证音乐屏和控制区域。
- Shiroha 26.3 与 Dominion 4.9.11 实测 26.3 插件。非管理员客户端在 5 块领地的 8 块屏幕上检查菜单权限并实际提交缩放请求。访客授权与撤权均正确生效。另已验证通用插件启停、17 个旗帜注册和语言重载。

## 仍需实机验证

本次未逐版启动其他 Fabric 组合、Forge、NeoForge、独立 Bukkit 核心、26.4.1 专用插件或原版 Folia。NeoForge 编译入口注解时出现 Dist 枚举依赖警告，入口校验通过。双领地共存仅做权限单测。多玩家压力及外网播放不在本轮测试范围。

26.4 与 26.4.1 在旧版部分资源重载场景中出现过原生退出，移除 CloudVideo 后也有复现。2.0.68 尚未在相同环境复核，详见[历史记录](compatibility-2.0.62.md#264-和-2641-的资源重载风险)。

## 构建与复核

使用 Node.js、PowerShell 和 JDK 25。将 `JAVA_HOME` 指向 JDK 25。使用本机游戏和编译库准备 `work/env.json`。其中 `versions` 的键为游戏版本，值为该版本的类路径数组，首项为游戏 JAR。`common` 为公共编译类路径，`mappings` 指向 1.21.11 的 Tiny 映射文件。1.21.11 需要同时准备 named 和 intermediary 游戏 JAR。

在 `work/` 下准备 core.jar、dec.jar、bs.jar、fml.jar、forge2641.jar、iris.jar、paper2641.jar 和 adventure5.jar。另需 `work/lib/DominionAPI-4.9.7.jar` 与 `work/lib/sponge-mixin-0.17.0+mixin.0.8.7.jar`。NeoForge 入口注解优先使用 `work/neo13.jar`，本次使用本地 FML 11.0.15 的 `work/lib/neo-loader.jar`。这些工具和游戏文件不随源码提交。

```powershell
$env:CLOUDVIDEO_OUTPUT = 'build/rebuild'
./gradlew.bat :fabric-26.3:build :paper-plugin-26.3:build
node multiloader/build.cjs
Copy-Item -LiteralPath 'fabric-26.3/build/libs/CloudVideo-2.0.68-26.3.jar' -Destination $env:CLOUDVIDEO_OUTPUT
Copy-Item -LiteralPath 'paper-plugin-26.3/build/libs/CloudVideo-Paper-2.0.68-26.3.jar' -Destination $env:CLOUDVIDEO_OUTPUT
./multiloader/verify.ps1
```

`verify.ps1` 校验补充包并为输出目录下的 JAR 生成 SHA256SUMS.txt。重建包的时间戳可能变化。官方附件请以发行页提供的哈希为准。
