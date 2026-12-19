<p align="center">
  <img src="src/main/resources/assets/videoplayer/icon.png" width="160" alt="CloudVideo Logo">
</p>

<h1 align="center">CloudVideo</h1>
<p align="center">在 Minecraft 里建影院、看视频、听音乐</p>
<p align="center">
  <a href="https://github.com/xWtree/CloudVideo/releases"><strong>发行</strong></a> ·
  <a href="https://github.com/squi2rel/VideoPlayer">上游 VideoPlayer</a> ·
  <a href="https://bstats.org/plugin/bukkit/CloudVideo/36127">bStats</a>
</p>
<p align="center">
  <a href="https://github.com/xWtree/CloudVideo/releases"><img src="https://img.shields.io/github/v/release/xWtree/CloudVideo?label=CloudVideo" alt="CloudVideo 最新发行"></a>
  <img src="https://img.shields.io/badge/Minecraft-26.3-62B47A" alt="Minecraft 26.3">
  <img src="https://img.shields.io/badge/Java-25-ED8B00" alt="Java 25">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-AGPL--3.0--only-blue" alt="AGPL-3.0-only"></a>
</p>

> CloudVideo 是 VideoPlayer 的分叉，由 xWtree 维护。感谢上游作者和贡献者。[上游项目](https://github.com/squi2rel/VideoPlayer) · [维护者](https://github.com/xWtree)

## 界面预览

| 视频点播 | 音乐播放 |
| --- | --- |
| ![B 站推荐和观影区](docs/images/video-panel.png) | ![网易云热歌榜与歌曲选择](docs/images/music-panel.png) |
| ![播放与依赖设置](docs/images/playback-settings.png) | ![输出声道与音效设置](docs/images/audio-settings.png) |

## 主要功能

- **视频点播** · B 站直播、热门、推荐、动画和影视。支持关键词、作者、BV 号及链接搜索，可选分集、顺序入队和跳到下一集。播放队列支持顺序播放、单条循环、列表循环和随机播放。
- **音乐播放** · 切换网易云热歌榜与酷狗 TOP500，按歌名、歌手或链接点播，支持加入屏幕队列。
- **观影区与屏幕** · 左栏列出当前位置有点播权限的屏幕，按观影区分组，支持同名观影区。顶部「编辑」可新建区域和屏幕，支持自由顶点、曲面、360° 球面、裁切和缩放。
- **播放与音效** · 支持 MPV 和 VLC、进度同步、弹幕、字幕、投票跳过及空闲播放。默认使用 2D 音效，切换到 3D 时以屏幕为声源。音效列表共 14 种，可在设置页上下滚动。
- **设置** · 「播放与依赖」集中管理 MPV、VLC、yt-dlp、HTTP 下载代理和自动修复，可查看下载进度。「声音」包含输出声道和 14 种音效。设置自动保存。Fabric 26.3 首次按 `V` 时会检查并下载缺失的播放依赖。
- **服务端权限** · 支持 Paper/Folia、Bukkit 权限节点和可选 Residence 领地适配。

## 安装与使用

1. 从 [GitHub Releases](https://github.com/xWtree/CloudVideo/releases) 下载适合游戏版本的 JAR。
2. Minecraft **26.3** 客户端安装 **Java 25**、**Fabric Loader 0.20.1** 或更新版本和与游戏版本匹配的 **Fabric API**（构建基线为 `0.166.2+26.3`），将 `CloudVideo-<版本>-26.3.jar` 放入 `mods/`。
3. 多人服务器将 `CloudVideo-Paper-<版本>-26.3.jar` 放入 Paper/Folia 26.3 服务端的 `plugins/` 后重启。每位观看者都需要安装兼容的客户端模组。首次启动时服务端会从 Maven Central 下载 Java 依赖。
4. 进游戏按 **`V`**，从左栏选屏幕，再在视频或音乐页点播。需要新建观影区时，点击右上角「编辑」。

新版界面以 **Fabric 26.3** 为目标。仓库另有 26.2、1.21.11 Fabric，以及 1.21.1 NeoForge 模块；可用下载以发行页为准。

### 服务端配置

- 默认配置在 `plugins/CloudVideo/config.yml`。升级前请关服并移除旧插件 JAR，启动时会迁移原来的 `plugins/VideoPlayer` 目录。可配置播放后端、下载代理和 GitHub 版本检查。[中文配置模板](paper-plugin-26.3/src/main/resources/config.yml)
- 插件在启动后和约每 6 小时检查 [CloudVideo Releases](https://github.com/xWtree/CloudVideo/releases)。有更新时在控制台提示。在插件配置中设置 `updates.enabled: false` 可关闭检查。
- bStats 项目 ID 为 `36127`。统计开关位于 `plugins/bStats/config.yml`，设置 `enabled: false` 后重启生效。[统计页](https://bstats.org/plugin/bukkit/CloudVideo/36127)
- `/cloudvideo help` 查看客户端命令，`/cloudvideo boot` 打开 CloudVideo 设置。旧指令 `/videoplayer` 和 `/vlc` 继续兼容。服务端用 `/vlcversion` 查看已连接客户端的版本。[服务端权限](paper-plugin-26.3/src/main/resources/plugin.yml)
- Residence 中 CloudVideo 的旗帜使用中文，例如「云视频点播」「云视频创建观影区」。已有的英文旗帜值继续有效，设置了中文旗帜时以中文值为准。
- Fabric 会从早期的 `config/videoplayer.json` 按维度读取旧观影区和屏幕。旧 Paper 插件的 `plugins/VideoPlayer/config.yml` 里如有尚未迁移的区域，CloudVideo 会在加载对应世界时导入。无所有者的旧区域对有相应权限的玩家可见。

## 从源码构建

使用 JDK 25 和仓库自带的 Gradle Wrapper。

```bash
./gradlew :fabric-26.3:build :paper-plugin-26.3:build --configure-on-demand
```

Windows 使用 `gradlew.bat`。产物位于 `fabric-26.3/build/libs/` 和 `paper-plugin-26.3/build/libs/`。

## 开源与致谢

- 上游项目由 **squi2rel** 创建，保留 **cloudfl4re** 等贡献者的署名及原有历史。[VideoPlayer 源码](https://github.com/squi2rel/VideoPlayer)
- CloudVideo 自 2.0.27 起采用 GNU AGPLv3（`AGPL-3.0-only`）。如果你修改了 CloudVideo，并允许用户通过网络与该修改版交互，须按第 13 条向这些用户提供免费获取对应源码的入口。[许可证全文](LICENSE)
- 上游贡献者 squi2rel 和 cloudfl4re 均已同意按 AGPLv3 发布他们的代码。[squi2rel 的授权](https://github.com/squi2rel/VideoPlayer/issues/7#issuecomment-7838632481) · [cloudfl4re 的授权](https://github.com/squi2rel/VideoPlayer/issues/7#issuecomment-7838790877)
- 随客户端提供的 Noto Sans SC 字体采用 [SIL Open Font License 1.1](fabric-26.3/src/client/resources/cloudvideo-font-ofl.txt)。
