package com.github.squi2rel.vp.lib.dominion;

import cn.lunadeer.dominion.api.DominionAPI;
import cn.lunadeer.dominion.api.dtos.flag.PriFlag;
import com.github.squi2rel.vp.DataHolder;
import com.github.squi2rel.vp.FoliaScheduler;
import com.github.squi2rel.vp.permission.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/** 此类仅在 Dominion 已启用时加载。领地权限交给官方 API 判定。 */
public final class DominionAdapter implements AreaPermissionResolver, AutoCloseable {
    private static final AreaPermissionResolver DENY = (player, action, context) -> AreaPermissionDecision.DENY;
    private static final AreaPermissionResolver OUTSIDE = (player, action, context) -> AreaPermissionDecision.NOT_APPLICABLE;
    private final DominionAPI api;
    private final JavaPlugin owner;
    private final Runnable refresh;
    private final DominionEvents events;
    private final AtomicBoolean warned = new AtomicBoolean();
    private volatile Map<VideoPermissionAction, PriFlag> flags = Map.of();
    private volatile DominionIndex index;
    private volatile boolean closed;
    private volatile boolean ready;
    private boolean announced;
    private FoliaScheduler.TaskHandle pending;
    private FoliaScheduler.TaskHandle periodic;
    private CompletableFuture<Void> applying;

    public DominionAdapter(JavaPlugin owner, Runnable refresh) {
        this.owner = owner;
        this.refresh = refresh;
        this.api = Objects.requireNonNull(DominionAPI.getInstance(), "Dominion API 暂未就绪");
        this.events = new DominionEvents(owner, this::invalidate, this::refreshPermissions);
    }

    public synchronized void start() {
        flags = CloudVideoFlags.register(owner);
        owner.getServer().getPluginManager().registerEvents(events, owner);
        applying = api.applyFlagChanges().whenComplete((ignored, error) -> {
            if (closed) return;
            if (error != null) {
                warn(error);
                return;
            }
            synchronized (this) {
                if (closed) return;
                ready = true;
                invalidate();
            }
        });
        periodic = FoliaScheduler.runGlobalFixedRate(owner, this::refreshIndex, 100, 200);
    }

    private void refreshPermissions() {
        if (!closed) refresh.run();
    }

    private synchronized void invalidate() {
        if (closed) return;
        index = null;
        if (pending != null || !ready) return;
        pending = FoliaScheduler.runGlobalDelayed(owner, () -> {
            synchronized (this) {
                pending = null;
            }
            refreshIndex();
        }, 2L);
    }

    // 只读取 Dominion 缓存。玩家操作不遍历整个服务端的领地集合。
    private void refreshIndex() {
        if (closed || !ready) return;
        try {
            var previous = index;
            var next = DominionIndex.snapshot(api.getAllDominions());
            synchronized (this) {
                if (closed || pending != null) return;
                if (previous != null && previous.sameGeometry(next)) next = previous;
                index = next;
            }
            if (!announced) {
                announced = true;
                owner.getLogger().info("Dominion 领地适配已就绪，已接入 " + flags.size() + " 个云视频权限旗帜。");
            }
            if (previous != next) refreshPermissions();
            if (warned.getAndSet(false)) owner.getLogger().info("Dominion 领地权限已恢复");
        } catch (RuntimeException | LinkageError error) {
            index = null;
            warn(error);
        }
    }

    @Override
    public AreaPermissionResolver prepare(VideoPermissionPlayer subject, VideoPermissionContext context) {
        if (context == null || !context.hasArea()) return OUTSIDE;
        var current = index;
        if (closed || current == null || !ready) return DENY;
        var player = VideoPermissions.bukkitPlayer(subject);
        if (player == null) return DENY;
        if (FoliaScheduler.isFolia() ? !Bukkit.isOwnedByCurrentRegion(player) : !Bukkit.isPrimaryThread()) return DENY;
        if (!player.isOnline()) return DENY;
        try {
            var world = player.getWorld();
            if (!DataHolder.worldKey(world).equals(context.dimension())) return DENY;
            var box = ClaimBounds.from(context);
            if (box == null) return DENY;
            int id = current.select(world.getUID(), box);
            if (id == DominionIndex.CROSSING) return DENY;
            var location = new Location(world, box.x1(), box.y1(), box.z1());
            var actual = api.getDominion(location);
            if (id != (actual == null ? DominionIndex.WILDERNESS : actual.getId())) {
                invalidate();
                return DENY;
            }
            if (actual == null) return OUTSIDE;
            return (ignored, action, unused) -> {
                if (closed || index != current) return AreaPermissionDecision.DENY;
                try {
                    var flag = flags.get(action);
                    if (flag == null || !flag.getEnable()) return AreaPermissionDecision.NOT_APPLICABLE;
                    return api.checkPrivilegeFlagSilence(location, flag, player)
                            ? AreaPermissionDecision.ALLOW : AreaPermissionDecision.DENY;
                } catch (RuntimeException | LinkageError error) {
                    warn(error);
                    return AreaPermissionDecision.DENY;
                }
            };
        } catch (RuntimeException | LinkageError error) {
            warn(error);
            return DENY;
        }
    }

    @Override
    public AreaPermissionDecision resolve(VideoPermissionPlayer player, VideoPermissionAction action, VideoPermissionContext context) {
        return prepare(player, context).resolve(player, action, context);
    }

    private void warn(Throwable error) {
        if (!closed && warned.compareAndSet(false, true)) {
            owner.getLogger().warning("Dominion 暂时无法核实领地权限，请检查插件状态。原因 " + error.getMessage());
        }
    }

    @Override
    public synchronized void close() {
        if (closed) return;
        closed = true;
        ready = false;
        index = null;
        flags = Map.of();
        if (applying != null) applying.cancel(false);
        if (pending != null) pending.cancel();
        if (periodic != null) periodic.cancel();
        HandlerList.unregisterAll(events);
    }
}
