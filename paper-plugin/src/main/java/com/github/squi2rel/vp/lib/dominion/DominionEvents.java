package com.github.squi2rel.vp.lib.dominion;

import cn.lunadeer.dominion.events.ResultEvent;
import cn.lunadeer.dominion.events.dominion.DominionCreateEvent;
import cn.lunadeer.dominion.events.dominion.DominionDeleteEvent;
import cn.lunadeer.dominion.events.dominion.modify.DominionReSizeEvent;
import cn.lunadeer.dominion.events.dominion.modify.DominionSetGuestFlagEvent;
import cn.lunadeer.dominion.events.dominion.modify.DominionTransferEvent;
import cn.lunadeer.dominion.events.group.*;
import cn.lunadeer.dominion.events.member.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import com.github.squi2rel.vp.FoliaScheduler;
import java.util.concurrent.CompletableFuture;

/** 事件可能先于缓存提交。优先等 API 通知写入完成，再合并刷新玩家的权限。 */
final class DominionEvents implements Listener {
    private final Runnable geometry;
    private final Runnable permissions;
    private final Plugin owner;

    DominionEvents(Plugin owner, Runnable geometry, Runnable permissions) {
        this.owner = owner;
        this.geometry = geometry;
        this.permissions = permissions;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void changed(ResultEvent event) {
        if (event instanceof DominionDeleteEvent) {
            geometry.run();
            return;
        }
        if (event instanceof GroupDeleteEvent) {
            permissions.run();
            return;
        }
        CompletableFuture<?> committed = switch (event) {
            case DominionCreateEvent e -> e.getFutureToComplete();
            case DominionReSizeEvent e -> e.getFutureToComplete();
            case DominionSetGuestFlagEvent e -> e.getFutureToComplete();
            case DominionTransferEvent e -> e.getFutureToComplete();
            case GroupCreateEvent e -> e.getFutureToComplete();
            case MemberAddedEvent e -> e.getFutureToComplete();
            case MemberRemovedEvent e -> e.getFutureToComplete();
            case MemberSetFlagEvent e -> e.getFutureToComplete();
            case GroupAddMemberEvent e -> e.getFutureToComplete();
            case GroupRemoveMemberEvent e -> e.getFutureToComplete();
            case GroupSetFlagEvent e -> e.getFutureToComplete();
            default -> null;
        };
        if (committed == null) return;
        // 只有边界变化需要重建索引。旗帜或成员更新仅刷新权限，避免其他厅的权限短暂消失。
        Runnable next = event instanceof DominionCreateEvent || event instanceof DominionReSizeEvent ? geometry : permissions;
        committed.thenAccept(updated -> {
            if (updated != null) {
                // Dominion 的 Future 可能在线程池线程完成。所有后续状态变更统一回到全局调度器。
                FoliaScheduler.runGlobal(owner, next);
            }
        });
    }
}
