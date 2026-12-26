package com.github.squi2rel.vp.permission;

import com.github.squi2rel.vp.lib.dominion.DominionAdapter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/** 仅加载 Dominion 时解析其 API，未安装时保留已有权限逻辑。 */
public final class DominionPermissionBridge implements AreaPermissionResolver, AutoCloseable, Listener {
    private static final AreaPermissionResolver ABSENT = (player, action, context) -> AreaPermissionDecision.NOT_APPLICABLE;
    private static final AreaPermissionResolver UNAVAILABLE = (player, action, context) ->
            context != null && context.hasArea() ? AreaPermissionDecision.DENY : AreaPermissionDecision.NOT_APPLICABLE;
    private final JavaPlugin owner;
    private volatile AreaPermissionResolver current = ABSENT;
    private AutoCloseable active;
    private boolean closed;

    public DominionPermissionBridge(JavaPlugin owner) {
        this.owner = owner;
    }

    public void start() {
        var manager = owner.getServer().getPluginManager();
        manager.registerEvents(this, owner);
        var plugin = manager.getPlugin("Dominion");
        if (plugin != null) connect(plugin);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void enable(PluginEnableEvent event) {
        if (!closed && "Dominion".equals(event.getPlugin().getName())) connect(event.getPlugin());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void disable(PluginDisableEvent event) {
        if (!closed && "Dominion".equals(event.getPlugin().getName())) {
            disconnect();
            ResidencePermissionBridge.schedulePermissionCacheRefresh();
        }
    }

    private void connect(Plugin plugin) {
        disconnect();
        if (!plugin.isEnabled()) {
            owner.getLogger().warning("检测到 Dominion 未启用，暂时停用普通玩家的领地操作。请检查 Dominion 启动日志。");
            return;
        }
        try {
            var adapter = new DominionAdapter(owner, ResidencePermissionBridge::schedulePermissionCacheRefresh);
            active = adapter;
            adapter.start();
            current = adapter;
        } catch (LinkageError | RuntimeException failure) {
            disconnect();
            owner.getLogger().warning("无法启用 Dominion 适配，请检查 Dominion 版本和 API。原因 " + failure.getMessage());
        }
        ResidencePermissionBridge.schedulePermissionCacheRefresh();
    }

    private void disconnect() {
        current = UNAVAILABLE;
        var old = active;
        active = null;
        if (old == null) return;
        try {
            old.close();
        } catch (Exception | LinkageError failure) {
            owner.getLogger().warning("关闭 Dominion 适配时发生错误。原因 " + failure.getMessage());
        }
    }

    @Override
    public AreaPermissionDecision resolve(VideoPermissionPlayer player, VideoPermissionAction action, VideoPermissionContext context) {
        return current.resolve(player, action, context);
    }

    @Override
    public AreaPermissionResolver prepare(VideoPermissionPlayer player, VideoPermissionContext context) {
        return current.prepare(player, context);
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        HandlerList.unregisterAll(this);
        disconnect();
        current = ABSENT;
    }
}
