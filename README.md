<p align="center">
  <img src="src/main/resources/assets/videoplayer/icon.png" width="112" alt="CloudVideo 标志">
</p>
<h1 align="center">CloudVideo</h1>
<p align="center">在 Minecraft 里搭建自己的放映厅，和朋友一起看视频、追番、听歌。</p>
<p align="center">
  <a href="https://github.com/xWtree/CloudVideo/releases/tag/v2.0.68"><img src="https://img.shields.io/badge/最新版-2.0.68-2563EB?style=flat-square" alt="最新版 2.0.68"></a>
  <img src="https://img.shields.io/badge/Minecraft-1.21.11%20~%2026.4.1-047857?style=flat-square" alt="Minecraft 1.21.11 至 26.4.1">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-AGPL--3.0--only-475569?style=flat-square" alt="AGPL-3.0-only"></a>
</p>
<p align="center">
  <a href="#下载与安装"><strong>按版本下载</strong></a> ·
  <a href="#界面预览">界面预览</a> ·
  <a href="#音乐屏幕与光影">音乐屏幕与光影</a> ·
  <a href="#服务端管理">服务端管理</a> ·
  <a href="#服务端带宽实测">带宽实测</a>
</p>

> [!IMPORTANT]
> 推荐客户端与服务端一起升级到 **[CloudVideo 2.0.68](https://github.com/xWtree/CloudVideo/releases/tag/v2.0.68)**。按 **V** 打开四列视频列表，收藏喜欢的视频或歌曲，选好屏幕后再加入队列。服主可通过 [Dominion 的 17 个中文旗帜](docs/dominion.md) 控制访客和成员权限。

![CloudVideo 2.0.68 的四列视频点播界面，左侧选择观影区与屏幕](docs/images/v268-video-grid.jpg)

| 一起看视频 | 一起听音乐 | 搭建观影区 |
| --- | --- | --- |
| 浏览 B 站、选分集、排队播放 | 搜索网易云和酷狗，在世界屏幕看滚动歌词 | 自定义屏幕形状、画面比例和点播权限 |

## 下载与安装

### 选择下载包

按游戏版本和加载器选择 **一个** 客户端放入 `mods/`。1.21.11 使用 Java 21，26.x 使用 Java 25。下表所有下载均为 **CloudVideo 2.0.68**，点击对应加载器或插件即可下载。

| Minecraft | Fabric | Forge | NeoForge | Paper / Folia | Bukkit 兼容核心 |
|---|---|---|---|---|---|
| 1.21.11 | [Fabric](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Fabric-1.21.11-2.0.68.jar) | [Forge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Forge-1.21.11-2.0.68.jar) | [NeoForge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-NeoForge-1.21.11-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) |
| 26.1 | [Fabric](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Fabric-26.1-2.0.68.jar) | [Forge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Forge-26.1-2.0.68.jar) | [NeoForge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-NeoForge-26.1-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) |
| 26.1.1 | [Fabric](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Fabric-26.1.1-2.0.68.jar) | [Forge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Forge-26.1.1-2.0.68.jar) | [NeoForge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-NeoForge-26.1.1-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) |
| 26.1.2 | [Fabric](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Fabric-26.1.2-2.0.68.jar) | [Forge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Forge-26.1.2-2.0.68.jar) | [NeoForge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-NeoForge-26.1.2-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) |
| 26.2 | [Fabric](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Fabric-26.2-2.0.68.jar) | [Forge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Forge-26.2-2.0.68.jar) | [NeoForge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-NeoForge-26.2-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) |
| 26.3 | [Fabric](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-2.0.68-26.3.jar) | [Forge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Forge-26.3-2.0.68.jar) | [NeoForge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-NeoForge-26.3-2.0.68.jar) | [26.3 专用](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Paper-2.0.68-26.3.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) |
| 26.4 | [Fabric](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Fabric-26.4-2.0.68.jar) | [Forge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Forge-26.4-2.0.68.jar) | [NeoForge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-NeoForge-26.4-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) | [通用包](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-2.0.68.jar) |
| 26.4.1 | [Fabric](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Fabric-26.4.1-2.0.68.jar) | [Forge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Forge-26.4.1-2.0.68.jar) | [NeoForge](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-NeoForge-26.4.1-2.0.68.jar) | [26.4.1 专用](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-26.4.1-2.0.68.jar) | [26.4.1 专用](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/CloudVideo-Server-26.4.1-2.0.68.jar) |

### 放入对应目录

- **客户端**　每位观看者选择一个与自己的游戏版本和加载器对应的 JAR，放进 `mods/`。更新时移走旧版。Fabric 26.3 需要 Loader ≥ 0.20.1 及适配 26.3 的 Fabric API。其余 Fabric 包声明 Loader ≥ 0.17.3，建议使用 0.20.1。
- **服务端**　在 `plugins/` 只装一份插件。Paper / Folia 26.3 推荐 26.3 专用包。26.4.1 使用 26.4.1 专用包。其他表内版本使用通用包。首次启动需要联网下载运行库，Bukkit 兼容核心需支持插件库加载。
- **文件校验**　在 PowerShell 中运行 `Get-FileHash .\CloudVideo-Fabric-26.1.2-2.0.68.jar -Algorithm SHA256`，与 [SHA256SUMS.txt](https://github.com/xWtree/CloudVideo/releases/download/v2.0.68/SHA256SUMS.txt) 中同名文件的哈希比较。

> [!NOTE]
> 选包表列出构建目标。2.0.68 在 Fabric 26.3 与 Shiroha 26.3 上完成实机验证。其他组合、26.4 系列历史资源重载问题及验证范围见[兼容性记录](docs/compatibility.md)。

## 快速安装

以下步骤适用于 **CloudVideo 2.0.68 · Minecraft 26.3**。其他版本请查看[下载与安装](#下载与安装)。

| 安装位置 | 平台 | 放入目录 |
| --- | --- | --- |
| 客户端 | Fabric Loader **0.20.1** 或更新版本，另装适配 26.3 的 Fabric API（构建基线为 `0.166.2+26.3`） | 将 `CloudVideo-2.0.68-26.3.jar` 放入 `mods/` |
| 多人服务端 | Paper / Folia 26.3 | 将 `CloudVideo-Paper-2.0.68-26.3.jar` 放入 `plugins/`，随后启动服务器 |

1. 按 **`V`** 打开 CloudVideo。Fabric 26.3 首次打开时会检查并下载缺少的播放依赖，可在「设置 → 播放与依赖」查看进度或自动修复。
2. 从左侧「可用观影区」选择屏幕，再到「视频播放」或「音乐播放」开始点播。
3. 要建自己的影院，点右上角「编辑」，创建观影区并添加屏幕。选点时按 **`V`** 返回面板，按 **Esc** 取消选区。

> [!NOTE]
> 以下点播与音乐屏截图来自 Fabric 26.3，列表使用演示数据。[发行说明](https://github.com/xWtree/CloudVideo/releases/tag/v2.0.68) · [从源码构建](#从源码构建)

## 界面预览

| 屏幕播放队列 | 网易云和酷狗音乐 |
| --- | --- |
| ![播放队列，支持置顶与删除待播项](docs/images/playback-queue.png) | ![音乐面板，支持按歌名、歌手或链接搜索](docs/images/v268-music-list.jpg) |
| **创建观影区** | **声音与音效** |
| ![创建观影区表单与三维选区预览](docs/images/area-editor.png) | ![声音设置中的 2D、3D 和环境音效](docs/images/audio-settings.png) |

<details>
<summary>查看播放依赖设置</summary>

![播放与依赖设置，可切换 MPV 和 VLC、自动修复依赖并隐藏视频 Boss 条](docs/images/playback-settings.png)

</details>

## 音乐屏幕与光影

世界屏幕左侧展示专辑封面和旋转黑胶，右侧滚动歌词。背景从封面取色，切歌时逐渐过渡。底部保留重播、暂停与下一项。按 **V → 播放队列** 管理待播项目。

| 平面屏幕 | 曲面屏幕 |
| --- | --- |
| ![平面音乐屏与歌词](docs/images/v268-music-screen.jpg) | ![开启光影后的曲面音乐屏](docs/images/v268-music-curve.jpg) |

| 屏幕设置 | 实际效果 |
| --- | --- |
| **自动比例** | 面板按原比例居中缩放。正方形、超宽屏和竖屏都能显示完整的封面、歌词和进度条。 |
| **拉伸** | 画面铺满屏幕。比例差异越大，唱片和文字的形变越明显。 |

> [!TIP]
> Fabric 26.3 的 2.0.68 已在 Iris、Sodium 与 Complementary Unbound + Euphoria Patches 环境中检查平面、宽屏、曲面、镜像和自定义 UV。下方另保留早期版本的比例对照。

<details>
<summary>查看不同屏幕比例的游戏实拍</summary>

![音乐屏幕比例对照。依次展示自动比例的 1:1、21:9、9:16，以及拉伸模式的 9:16](docs/images/music-screen-ratios.jpg)

</details>

## 主要功能

**点播时直接向下滚动即可加载下一页。** B 站视频每行 4 张、每页 16 条，从详情返回时恢复浏览位置。网易云和酷狗支持平滑滚动，翻页时保留当前选曲。

| 功能 | 在游戏里可以做什么 |
| --- | --- |
| **B 站点播** | 浏览直播、热门、推荐、动画和影视。支持关键词、作者、BV 号和链接搜索，可选分集、按集入队或跳到下一集。 |
| **网易云与酷狗** | 浏览网易云热歌榜和酷狗 TOP500，按歌名、歌手或链接搜索，点播或加入屏幕队列。 |
| **我的收藏** | 收藏视频和歌曲，切换目标屏幕后可从收藏列表加入队列。同一屏幕会拦截重复入队。 |
| **播放队列** | 支持顺序播放、单条循环、列表循环、随机播放和投票跳过。持有 `videoplayer.action.force_skip` 权限的玩家可以置顶或删除待播项。 |
| **观影区与屏幕** | 左栏按观影区分组，显示当前位置有点播权限的屏幕。支持同名区域、自由顶点、曲面、360° 球面、裁切和缩放。 |
| **播放与声音** | 支持 MPV / VLC、进度同步、弹幕和字幕。默认 2D 音效，切换到 3D 后以屏幕为声源，共 14 种音效。 |
| **待机播放** | 在「编辑 → 屏幕设置」为选中的屏幕配置待机媒体，可设优先级，并在顺序与随机之间切换。 |
| **自动保存设置** | 在菜单里管理播放后端、yt-dlp、下载代理、输出声道和视频 Boss 条显示。 |

## 服务端管理

> [!TIP]
> Paper / Folia 26.3 请使用 **CloudVideo 2.0.68**。其他服务端按 Minecraft 版本选包。每台服务器只保留一个 CloudVideo 插件 JAR。[查看服务端下载](#选择下载包)

### 配置与权限

| 管理项目 | 设置方法 |
| --- | --- |
| **首次启动** | 从 Maven Central 下载 Java 依赖并生成 `plugins/CloudVideo/config.yml`，可配置播放后端、代理和更新检查。[中文配置模板](paper-plugin-26.3/src/main/resources/config.yml) |
| **中文消息** | 编辑 `plugins/CloudVideo/lang/zh_CN.yml` 后执行 `/cloudvideo:cloudvideo reload`，该命令仅重载语言文件。 |
| **权限与 Residence** | 支持 Bukkit 权限节点。安装 Residence 后会注册「云视频点播」「云视频创建观影区」等旗帜。已有的英文旗帜值继续有效，设置了中文旗帜时以中文值为准。[服务端权限](paper-plugin-26.3/src/main/resources/plugin.yml) |
| **Dominion 领地** | 提供 17 个中文旗帜，支持子领地、成员、权限组与访客权限。和 Residence 一起安装时，任意一方明确拒绝都会阻止操作。[查看配置与默认值](docs/dominion.md) |
| **更新提醒** | 启动后及约每 6 小时检查 GitHub 发行版，有更新时在控制台提示。设置 `updates.enabled: false` 可关闭。[发行页](https://github.com/xWtree/CloudVideo/releases) |
| **服务端统计** | bStats 项目 ID 为 `36127`。在 `plugins/bStats/config.yml` 将 `enabled` 改为 `false` 后重启即可关闭。[bStats 统计页](https://bstats.org/plugin/bukkit/CloudVideo/36127) |

### 常用指令

| 指令 | 使用位置 | 用途 |
| --- | --- | --- |
| `/cloudvideo:cloudvideo help` | 服务端 | 查看插件帮助 |
| `/cloudvideo:cloudvideo reload` | 服务端 | 重载 `plugins/CloudVideo/lang/zh_CN.yml` |
| `/vlcversion` | 服务端 | 查看客户端版本 |
| `/cloudvideo help` | 客户端 | 查看帮助 |
| `/cloudvideo boot` | 客户端 | 打开设置 |

<details>
<summary>升级到 CloudVideo 并迁移观影区和屏幕</summary>

- **Fabric** · 会从 `config/videoplayer.json` 按维度读取早期区域和屏幕。
- **Paper / Folia** · 关服后移除旧插件 JAR，再安装 CloudVideo。启动时会迁移原来的 `plugins/VideoPlayer` 目录，旧配置中尚未迁移的区域会在对应世界加载时导入。
- **编辑旧区域** · 没有所有者的旧观影区会向有相应管理权限的玩家显示。

</details>

## 服务端带宽实测

测试环境为 **Shiroha 26.3 + CloudVideo 2.0.44 + 1 位 Fabric 客户端**。玩家停在同一个观影区，点播一段 480p MP4 样片。下表以服务端为视角，统计本地 Minecraft TCP 连接的应用数据，包含区块、实体更新等游戏流量。1 KB = 1,000 字节。

| 场景 | 采样时长 | 服务端发出 | 服务端收到 | 平均发送 | 平均接收 |
| --- | ---: | ---: | ---: | ---: | ---: |
| 待机 | 15.03 秒 | 29.37 KB | 1.48 KB | **1.95 KB/s** | **0.10 KB/s** |
| 点播到客户端开始播放 | 59.87 秒 | 48.43 KB | 6.03 KB | **0.81 KB/s** | **0.10 KB/s** |

服务端向媒体源请求的数据未单独采集，本轮也没有得到完整的持续播放样本。这两组数据可用于参考单玩家的 Minecraft 连接流量。

## 从源码构建

### 多加载器补充包

[v2.0.68 源码](https://github.com/xWtree/CloudVideo/tree/v2.0.68) 包含完整的 [多加载器适配](multiloader/)。脚本生成 23 个客户端和两个服务端包。Fabric 26.3 客户端和 Paper / Folia 26.3 插件使用下方 Gradle 命令构建。

在仓库根目录使用 Node.js 24、PowerShell 和 JDK 25，先将 `JAVA_HOME` 指向 JDK 25。构建依赖使用本机缓存，路径和版本见[构建说明](docs/compatibility.md#构建与复核)。

```powershell
$env:CLOUDVIDEO_OUTPUT = 'build/review'
node multiloader/build.cjs
./multiloader/verify.ps1
```

仅构建 26.4.1 客户端和两个插件包时运行 `node multiloader/build.cjs 26.4.1 server`。校验脚本会检查整套补充包。

### Fabric 与 Paper / Folia 26.3

使用 **JDK 25**，通过仓库附带的 Gradle Wrapper 构建。

```bash
./gradlew :fabric-26.3:build :paper-plugin-26.3:build --configure-on-demand
```

Windows 上将 `./gradlew` 换成 `.\gradlew.bat`。构建产物位于 `fabric-26.3/build/libs/` 和 `paper-plugin-26.3/build/libs/`。

## 开源与致谢

CloudVideo 由 [xWtree](https://github.com/xWtree) 维护，分叉自 [squi2rel/VideoPlayer](https://github.com/squi2rel/VideoPlayer)。感谢 **squi2rel** 和 **cloudfl4re** 对上游项目的开发和授权，感谢 [xiaota888](https://github.com/xiaota888) 为多加载器适配、兼容性测试和安装文档所做的工作。也感谢[所有贡献者](https://github.com/xWtree/CloudVideo/graphs/contributors)和反馈使用问题的玩家。

CloudVideo 自 **2.0.27** 起采用 GNU AGPLv3（`AGPL-3.0-only`）。如果你修改了 CloudVideo，并允许用户通过网络与修改版交互，须按第 13 条向这些用户提供免费获取对应源码的入口。[许可证全文](LICENSE)

squi2rel 和 cloudfl4re 均同意按 AGPLv3 发布他们的上游代码。[squi2rel 的授权](https://github.com/squi2rel/VideoPlayer/issues/7#issuecomment-7838632481) · [cloudfl4re 的授权](https://github.com/squi2rel/VideoPlayer/issues/7#issuecomment-7838790877)

随客户端分发的 Noto Sans SC 字体采用 SIL Open Font License 1.1。[字体许可证](fabric-26.3/src/client/resources/cloudvideo-font-ofl.txt)


## 权限与观影区说明

普通玩家可以发现拥有点播权限的观影区和屏幕。创建观影区和创建屏幕默认仅限 OP。管理组可以通过 LuckPerms 授予 `videoplayer.action.create_area` 和 `videoplayer.action.create_screen`。编辑、删除、缩放和待机设置继续按对应权限节点以及 Residence 或 Dominion 领地旗帜判断。

### Residence（RES）

安装 Residence 后，CloudVideo 会按屏幕和观影区的完整边界检查 Residence 领地旗帜。子领地使用最深层领地。普通玩家需要该区域的点播与打开菜单权限，创建和编辑操作需要对应的 CloudVideo 权限和 Residence 旗帜。

### Dominion（DOM）

安装 Dominion 后，CloudVideo 会注册 17 个 `cloudvideo_*` 中文旗帜。普通玩家按 Dominion 的访客、成员和权限组设置发现及点播屏幕，创建观影区和创建屏幕默认由 OP 执行。详细旗帜名称、默认值和边界规则见 [Dominion 配置说明](docs/dominion.md)。

RES 与 DOM 同时安装时，任意一方明确拒绝都会阻止操作。

### Contributors 说明

GitHub Contributors 统计只认能匹配 GitHub 账号的提交邮箱。仓库历史中包含 **squi2rel**、**xiaota888**、**cloudfl4re** 和 **xWtree** 的提交。部分旧提交使用未绑定 GitHub 的邮箱，因此网页统计可能暂时显示不全。贡献者列表可查看[提交历史](https://github.com/xWtree/CloudVideo/graphs/contributors)和[完整日志](https://github.com/xWtree/CloudVideo/commits/main)。
