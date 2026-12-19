<p align="center">
  <img src="src/main/resources/assets/videoplayer/icon.png" width="112" alt="CloudVideo 标志">
</p>
<h1 align="center">CloudVideo</h1>
<p align="center">在 Minecraft 里建影院、和朋友一起看番、听歌。</p>
<p align="center">
  <a href="https://github.com/xWtree/CloudVideo/releases"><img src="https://img.shields.io/github/v/release/xWtree/CloudVideo?label=GitHub%20Release&amp;color=536B9C" alt="GitHub 最新发行版"></a>
  <img src="https://img.shields.io/badge/Minecraft-26.3-536B9C" alt="Minecraft 26.3">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-AGPL--3.0--only-536B9C" alt="AGPL-3.0-only"></a>
</p>
<p align="center">
  <a href="https://github.com/xWtree/CloudVideo/releases"><strong>下载发行版</strong></a> ·
  <a href="#快速安装">快速安装</a> ·
  <a href="#界面预览">界面预览</a> ·
  <a href="#服务端管理">服务端管理</a>
</p>
<p align="center">
  由 <a href="https://github.com/xWtree">xWtree</a> 维护，分叉自 squi2rel 的 <a href="https://github.com/squi2rel/VideoPlayer">VideoPlayer</a>。
</p>

![CloudVideo 播放队列，左侧显示可用观影区，右侧可切换循环和随机播放](docs/images/playback-queue.png)

## 快速安装

Minecraft **26.3** 使用 **Java 25**。多人服务器使用兼容的客户端和服务端版本，每位观看者均需安装模组。

| 安装位置 | 平台 | 放入目录 |
| --- | --- | --- |
| 客户端 | Fabric Loader **0.20.1** 或更新版本，另装适配 26.3 的 Fabric API（构建基线为 `0.166.2+26.3`） | 将 `CloudVideo-<版本>-26.3.jar` 放入 `mods/` |
| 多人服务端 | Paper / Folia 26.3 | 将 `CloudVideo-Paper-<版本>-26.3.jar` 放入 `plugins/`，随后启动服务器 |

1. 按 **`V`** 打开 CloudVideo。Fabric 26.3 首次打开时会检查并下载缺少的播放依赖，可在「设置 → 播放与依赖」查看进度或自动修复。
2. 从左侧「可用观影区」选择屏幕，再到「视频播放」或「音乐播放」开始点播。
3. 要建自己的影院，点右上角「编辑」，创建观影区并添加屏幕。选点时按 **`V`** 返回面板，按 **Esc** 取消选区。

> [!NOTE]
> 本页展示主分支的 Fabric 26.3 界面。已发行版本和附件以发行页为准。源码还包含 Fabric 26.2、Fabric 1.21.11 和 NeoForge 1.21.1 模块。[查看发行版](https://github.com/xWtree/CloudVideo/releases) · [从源码构建](#从源码构建)

## 界面预览

| 网易云与酷狗音乐面板 | 创建观影区与选区预览 |
| --- | --- |
| ![音乐面板，支持按歌名、歌手或链接搜索](docs/images/music-panel.png) | ![创建观影区表单与三维选区预览](docs/images/area-editor.png) |

<details>
<summary>查看播放依赖设置</summary>

![播放与依赖设置，可切换 MPV 和 VLC、下载安装或自动修复](docs/images/playback-settings.png)

</details>

## 主要功能

| 功能 | 在游戏里可以做什么 |
| --- | --- |
| **B 站点播** | 浏览直播、热门、推荐、动画和影视。支持关键词、作者、BV 号和链接搜索，可选分集、按集入队或跳到下一集。 |
| **网易云与酷狗** | 浏览网易云热歌榜和酷狗 TOP500，按歌名、歌手或链接搜索，点播或加入屏幕队列。 |
| **播放队列** | 支持顺序播放、单条循环、列表循环、随机播放和投票跳过。 |
| **观影区与屏幕** | 左栏按观影区分组，显示当前位置有点播权限的屏幕。支持同名区域、自由顶点、曲面、360° 球面、裁切和缩放。 |
| **播放与声音** | 支持 MPV / VLC、进度同步、弹幕、字幕和空闲播放。默认 2D 音效，切换到 3D 后以屏幕为声源，共 14 种音效。 |
| **自动保存设置** | 在菜单里管理播放后端、yt-dlp、下载代理及输出声道。 |

## 服务端管理

首次启动会从 Maven Central 下载 Java 依赖，并生成 `plugins/CloudVideo/config.yml`。配置内包含播放后端、代理和更新检查等选项。[中文配置模板](paper-plugin-26.3/src/main/resources/config.yml)

- **权限与 Residence** · 支持 Bukkit 权限节点。安装 Residence 后会注册「云视频点播」「云视频创建观影区」等中文旗帜。已有的英文旗帜值继续有效，设置了中文旗帜时以中文值为准。[服务端权限](paper-plugin-26.3/src/main/resources/plugin.yml)
- **更新提醒** · 启动后及约每 6 小时检查 GitHub 发行版，有更新时在控制台提示。设置 `updates.enabled: false` 可关闭。[发行页](https://github.com/xWtree/CloudVideo/releases)
- **服务端统计** · bStats 项目 ID 为 `36127`。在 `plugins/bStats/config.yml` 将 `enabled` 改为 `false` 后重启即可关闭。[bStats 统计页](https://bstats.org/plugin/bukkit/CloudVideo/36127)
- **常用指令** · 客户端用 `/cloudvideo help` 查看帮助，`/cloudvideo boot` 打开设置。服务端用 `/vlcversion` 查看客户端版本。

<details>
<summary>升级到 CloudVideo 并迁移观影区和屏幕</summary>

- **Fabric** · 会从 `config/videoplayer.json` 按维度读取早期区域和屏幕。
- **Paper / Folia** · 关服后移除旧插件 JAR，再安装 CloudVideo。启动时会迁移原来的 `plugins/VideoPlayer` 目录，旧配置中尚未迁移的区域会在对应世界加载时导入。
- **编辑旧区域** · 没有所有者的旧观影区会向有相应管理权限的玩家显示。

</details>

## 从源码构建

使用 **JDK 25**，通过仓库附带的 Gradle Wrapper 构建。

```bash
./gradlew :fabric-26.3:build :paper-plugin-26.3:build --configure-on-demand
```

Windows 上将 `./gradlew` 换成 `.\gradlew.bat`。构建产物位于 `fabric-26.3/build/libs/` 和 `paper-plugin-26.3/build/libs/`。

## 开源与致谢

感谢 **squi2rel** 创建 VideoPlayer，以及 **cloudfl4re** 等贡献者。CloudVideo 保留上游署名和提交历史。[上游项目](https://github.com/squi2rel/VideoPlayer)

CloudVideo 自 **2.0.27** 起采用 GNU AGPLv3（`AGPL-3.0-only`）。如果你修改了 CloudVideo，并允许用户通过网络与修改版交互，须按第 13 条向这些用户提供免费获取对应源码的入口。[许可证全文](LICENSE)

squi2rel 和 cloudfl4re 均同意按 AGPLv3 发布他们的上游代码。[squi2rel 的授权](https://github.com/squi2rel/VideoPlayer/issues/7#issuecomment-7838632481) · [cloudfl4re 的授权](https://github.com/squi2rel/VideoPlayer/issues/7#issuecomment-7838790877)

随客户端分发的 Noto Sans SC 字体采用 SIL Open Font License 1.1。[字体许可证](fabric-26.3/src/client/resources/cloudvideo-font-ofl.txt)
