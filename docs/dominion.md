# CloudVideo × Dominion 领地权限

适用于 CloudVideo **2.0.68** 的三份服务端插件，选包见 [Minecraft 版本表](../README.md#选择下载包)。联机验证使用 Shiroha 26.3 和 Dominion 4.9.11。构建时引用 DominionAPI 4.9.7，插件包不内置 Dominion 或其 API。

## 开启与配置

1. 在服务端的 `plugins/` 中安装 CloudVideo 和适配该服务端的 Dominion。已有 Dominion 的服务器只需替换 CloudVideo 插件，保留一份 JAR。完整重启服务端。
2. 查看日志中的「Dominion 领地适配已就绪，已接入 17 个云视频权限旗帜」。在 Dominion 的领地权限菜单里，分别设置访客、成员或权限组。领主和各类成员的最终权限由 Dominion 判定。
3. 使用普通玩家按 **V**，在目标观影区选屏幕测试。管理员会绕过领地限制。建议实际提交一次操作，同时检查菜单状态和操作结果。

**公共影院示例**　访客可以打开菜单、点播、同步和投票跳过。只让管理组调整画面时，在该组打开「云视频缩放画面」，保留访客的关闭状态。若要禁止访客点播，在对应领地里关闭「云视频点播」。切换权限后会自动刷新，操作提交时服务端还会重新检查。

## 17 个旗帜

下表是首次注册时的访客默认值。已有配置以 Dominion 当前设置为准。可在 `plugins/Dominion/flags.yml` 中核对标识。将一项的 `enable` 关闭会让 Dominion 不参与该项判断。限制访客时请修改领地内的访客权限。

| 菜单名称 | 旗帜标识 | 访客默认值 |
| --- | --- | --- |
| 云视频点播 | `cloudvideo_play` | 允许 |
| 云视频调整进度 | `cloudvideo_seek` | 关闭 |
| 云视频同步进度 | `cloudvideo_sync` | 允许 |
| 云视频投票跳过 | `cloudvideo_vote_skip` | 允许 |
| 云视频强制跳过 | `cloudvideo_force_skip` | 关闭 |
| 云视频设置跳过比例 | `cloudvideo_set_skip_percent` | 关闭 |
| 云视频创建观影区 | `cloudvideo_create_area` | 关闭 |
| 云视频删除观影区 | `cloudvideo_remove_area` | 关闭 |
| 云视频创建屏幕 | `cloudvideo_create_screen` | 关闭 |
| 云视频删除屏幕 | `cloudvideo_remove_screen` | 关闭 |
| 云视频调整屏幕 | `cloudvideo_update_screen` | 关闭 |
| 云视频裁切画面 | `cloudvideo_set_uv` | 关闭 |
| 云视频缩放画面 | `cloudvideo_set_scale` | 关闭 |
| 云视频修改屏幕设置 | `cloudvideo_set_metadata` | 关闭 |
| 云视频设置待机播放 | `cloudvideo_set_idle_play` | 关闭 |
| 云视频自动同步 | `cloudvideo_auto_sync` | 允许 |
| 云视频打开菜单 | `cloudvideo_open_menu` | 允许 |

## 领地边界与权限优先级

- 有屏幕范围时优先检查整块屏幕。只提供锚点时检查锚点所在方块。观影区操作按该区域的完整范围判断。贴着领地外沿且没有进入隔壁时按本领地判断。
- 屏幕完全落入子领地时，使用覆盖它的最深层子领地。横跨父子领地边界、两个独立领地，或同时覆盖领地和野外时，普通玩家无法执行该操作。可把屏幕或观影区缩到同一块领地内。
- 同时安装 Residence 和 Dominion 时，任意一方明确拒绝就拒绝。没有拒绝且至少一方允许时，采用允许。两者均不参与时，沿用 Bukkit 权限和原有的所有者删除规则。
- OP 与拥有 `videoplayer.admin` 的玩家沿用管理权限。普通玩家调整进度还需 `videoplayer.action.seek`。这些是兼容既有权限配置的节点名称。

## 启动与排查

| 情况 | 处理方式 |
| --- | --- |
| 未安装 Dominion | 可以正常启动。已装 Residence 时继续使用 Residence，其他情况按原有权限处理。 |
| 已检测到 Dominion，尚在初始化、被停用或接入失败 | 暂时拒绝普通玩家涉及观影区的操作，避免把未确认的范围当作野外。检查 Dominion 启动日志、版本和 API，再完整重启。 |
| 某块屏幕无法编辑 | 先核实该屏幕实际范围、子领地和成员权限。如同时安装 Residence，也要核对其旗帜。 |
| 修改旗帜后界面短暂保留旧状态 | 等待权限同步。服务端按提交时的权限处理。测试环境一次授予和一次收回均在 5 个客户端 tick 后显示，实际时间随网络和负载变化。 |

本版在 Shiroha 26.3 分别验证了安装与未安装 Dominion 的启动流程。双领地的优先级已做单元测试，尚未在同时安装两个插件的服务器上实测。
