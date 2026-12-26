package com.github.squi2rel.vp;

import com.github.squi2rel.vp.command.CloudVideoCommand;
import com.github.squi2rel.vp.command.CloudVideoTabCompleter;
import com.github.squi2rel.vp.command.VlcCommand;
import com.github.squi2rel.vp.i18n.PaperLanguage;
import com.github.squi2rel.vp.command.VlcVersionCommand;
import com.github.squi2rel.vp.config.ReleaseUpdateConfig;
import com.github.squi2rel.vp.lib.bstats.CloudVideoMetrics;
import com.github.squi2rel.vp.network.ServerPacketHandler;
import com.github.squi2rel.vp.provider.VideoProviders;
import com.github.squi2rel.vp.provider.paper.PaperVideoProviders;
import com.github.squi2rel.vp.provider.paper.PaperBiliBiliConfig;
import com.github.squi2rel.vp.permission.ClaimPermissionResolver;
import com.github.squi2rel.vp.permission.DominionPermissionBridge;
import com.github.squi2rel.vp.permission.ResidencePermissionBridge;
import com.github.squi2rel.vp.permission.VideoPermissions;
import com.github.squi2rel.vp.update.ReleaseUpdateChecker;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicLong;

public final class VideoPlayerPaperPlugin extends JavaPlugin implements Listener, PluginMessageListener {
    public static final String CHANNEL = "videoplayer:video";
    private FoliaScheduler.TaskHandle ytDlpTask;
    private FoliaScheduler.TaskHandle commandRepairTask;
    private PaperNativeRuntime nativeRuntime;
    private PaperLanguage language;
    private CloudVideoMetrics metrics;
    private DominionPermissionBridge dominion;
    private ReleaseUpdateChecker updateChecker;
    private final AtomicLong lifecycleEpoch = new AtomicLong();
    private volatile boolean active;
    private IOException dataMigrationFailure;

    @Override
    public void onLoad() {
        try {
            migrateDataFolder(getDataFolder().toPath());
        } catch (IOException error) {
            dataMigrationFailure = error;
            getLogger().severe("CloudVideo 旧数据目录迁移失败，请在关服后检查 plugins/VideoPlayer 和 plugins/CloudVideo。");
        }
    }

    static void migrateDataFolder(Path currentFolder) throws IOException {
        Path previousFolder = currentFolder.resolveSibling("VideoPlayer");
        if (!Files.isDirectory(previousFolder)) return;
        // 加载阶段迁移目录，避免在 Folia 区域线程或插件任务中搬移运行数据。
        if (Files.exists(currentFolder, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.isDirectory(currentFolder, LinkOption.NOFOLLOW_LINKS)) return;
            try (var entries = Files.list(currentFolder)) {
                if (entries.findAny().isPresent()) {
                    recoverLegacyAreas(previousFolder, currentFolder);
                    return;
                }
            }
            Files.delete(currentFolder);
        }
        Files.move(previousFolder, currentFolder);
    }

    private static void recoverLegacyAreas(Path previousFolder, Path currentFolder) throws IOException {
        Path oldPath = previousFolder.resolve("config.yml");
        Path path = currentFolder.resolve("config.yml");
        if (!Files.isRegularFile(oldPath)) return;
        if (Files.notExists(path)) {
            Files.copy(oldPath, path);
            return;
        }
        var previous = new YamlConfiguration();
        var current = new YamlConfiguration();
        try {
            previous.load(oldPath.toFile());
            current.load(path.toFile());
        } catch (InvalidConfigurationException ignored) {
            // 保留用户现有的两个文件，由正常配置加载流程报告格式错误。
            return;
        }
        String oldAreas = previous.getString("areas");
        if (oldAreas == null || oldAreas.isBlank() || oldAreas.trim().equals("[]") || current.contains("areas")) return;
        current.set("areas", oldAreas);
        try {
            DataHolder.writeString(path, current.saveToString());
        } catch (RuntimeException error) {
            throw new IOException("无法恢复 VideoPlayer 观影区配置", error);
        }
    }

    @Override
    public void onEnable() {
        if (dataMigrationFailure != null) {
            throw new IllegalStateException("CloudVideo 无法读取旧数据目录", dataMigrationFailure);
        }
        active = true;
        FoliaScheduler.initialize(this);
        DisplayCleanupService.initialize(this);
        long epoch = lifecycleEpoch.incrementAndGet();
        VideoPlayerMain.version = getDescription().getVersion();
        System.setProperty("videoplayer.version", VideoPlayerMain.version);
        VideoPlayerMain.error = null;
        VideoPlayerMain.resetScheduler();
        VideoPlayerMain.LOGGER.info("Starting CloudVideo Paper/Folia plugin {}", VideoPlayerMain.version);
        System.setProperty("videoplayer.configDir", getDataFolder().toPath().toAbsolutePath().toString());
        saveDefaultConfig();
        reloadConfig();
        ClientVersionTracker.initialize(this);
        language = new PaperLanguage(this);
        var tabCompleter = new CloudVideoTabCompleter();
        PluginCommand mainCommand = Objects.requireNonNull(getCommand("cloudvideo"));
        mainCommand.setExecutor(new CloudVideoCommand(this, language));
        mainCommand.setTabCompleter(tabCompleter);
        PluginCommand vlcPluginCommand = Objects.requireNonNull(getCommand("vlc"));
        vlcPluginCommand.setExecutor(new VlcCommand());
        vlcPluginCommand.setTabCompleter(tabCompleter);
        PluginCommand versionPluginCommand = Objects.requireNonNull(getCommand("vlcversion"));
        versionPluginCommand.setExecutor(new VlcVersionCommand());
        versionPluginCommand.setTabCompleter(tabCompleter);
        PaperNativeConfig nativeConfig = PaperNativeConfig.load(this);
        nativeConfig.apply();
        VideoProviders.register();
        PaperVideoProviders.initialize(nativeConfig.downloadProxy(), PaperBiliBiliConfig.load(this).cookie());
        getServer().getMessenger().registerIncomingPluginChannel(this, CHANNEL, this);
        getServer().getMessenger().registerOutgoingPluginChannel(this, CHANNEL);
        getServer().getPluginManager().registerEvents(this, this);
        DataHolder.start(this);
        nativeRuntime = PaperNativeRuntime.start(this, nativeConfig);
        ytDlpTask = FoliaScheduler.runAsync(() -> {
            try {
                nativeConfig.downloadYtDlpIfMissing(() -> active && lifecycleEpoch.get() == epoch);
            } catch (CancellationException ignored) {
            }
        });
        ServerPacketHandler.initializePermissionRefresh();
        ResidencePermissionBridge.initialize(this);
        dominion = new DominionPermissionBridge(this);
        dominion.start();
        VideoPermissions.setAreaResolver(new ClaimPermissionResolver(ResidencePermissionBridge.resolver(), dominion));
        for (Player player : Bukkit.getOnlinePlayers()) {
            DataHolder.runStateForPlayer(player, () -> {
                ClientVersionTracker.playerJoined(player);
                DataHolder.playerJoin(player);
                DataHolder.scheduleReloadHandshake(player);
            });
        }
        commandRepairTask = FoliaScheduler.runGlobalDelayed(
                () -> repairCommandsAfterReload(epoch, vlcPluginCommand, versionPluginCommand),
                1L
        );
        metrics = CloudVideoMetrics.start(this);
        if (ReleaseUpdateConfig.enabled(this)) updateChecker = ReleaseUpdateChecker.start(VideoPlayerMain.version);
    }

    @Override
    public void onDisable() {
        active = false;
        if (updateChecker != null) {
            updateChecker.close();
            updateChecker = null;
        }
        if (metrics != null) {
            metrics.close();
            metrics = null;
        }
        PaperVideoProviders.shutdown();
        ClientVersionTracker.shutdown();
        ServerPacketHandler.shutdownPermissionRefresh();
        if (dominion != null) {
            dominion.close();
            dominion = null;
        }
        ResidencePermissionBridge.shutdown();
        if (ytDlpTask != null) {
            ytDlpTask.cancel();
            ytDlpTask = null;
        }
        if (commandRepairTask != null) {
            commandRepairTask.cancel();
            commandRepairTask = null;
        }
        DataHolder.stop();
        if (language != null) {
            language.close();
            language = null;
        }
        if (nativeRuntime != null) {
            nativeRuntime.stop();
            nativeRuntime = null;
        }
        HandlerList.unregisterAll((Listener) this);
        VideoPermissions.reset();
        getServer().getMessenger().unregisterIncomingPluginChannel(this, CHANNEL, this);
        getServer().getMessenger().unregisterOutgoingPluginChannel(this, CHANNEL);
        VideoPlayerMain.scheduler.shutdownNow();
        DisplayCleanupService.shutdown();
        FoliaScheduler.shutdown(this);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        ClientVersionTracker.playerJoined(player);
        DataHolder.runStateForPlayer(player, () -> DataHolder.playerJoin(player));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        ServerPacketHandler.cancelPermissionRefresh(uuid);
        ClientVersionTracker.playerLeft(uuid);
        DataHolder.playerLeave(uuid);
    }

    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, byte @NotNull [] message) {
        if (!CHANNEL.equals(channel)) return;
        if (message.length > com.github.squi2rel.vp.network.VideoPackets.MAX_PAYLOAD_BYTES) {
            DataHolder.disconnect(player, "CloudVideo payload is too large");
            return;
        }
        long receivedAt = System.currentTimeMillis();
        byte[] copy = message.clone();
        DataHolder.runStateForPlayer(player, () -> {
            ByteBuf buf = Unpooled.wrappedBuffer(copy);
            try {
                ServerPacketHandler.handle(player, buf, receivedAt);
            } catch (Exception e) {
                VideoPlayerMain.LOGGER.warn("Disconnecting {} after illegal CloudVideo packet", player.getName(), e);
                DataHolder.disconnect(player, e.toString());
            } finally {
                buf.release();
            }
        });
    }

    private void repairCommandsAfterReload(long epoch, Command vlcCommand, Command versionCommand) {
        if (!active || lifecycleEpoch.get() != epoch || !isEnabled()) return;
        if (!((Object) Bukkit.getServer() instanceof net.kyori.adventure.audience.Audience)) return;
        boolean restored = restoreCommandMappings(
                PaperCommands.mappings(),
                this,
                vlcCommand,
                versionCommand
        );
        if (restored) VideoPlayerMain.LOGGER.info("Restored CloudVideo command mappings after plugin reload");
        for (Player player : Bukkit.getOnlinePlayers()) {
            FoliaScheduler.runAtEntity(player, () -> {
                if (active && lifecycleEpoch.get() == epoch && isEnabled() && player.isOnline()) {
                    player.updateCommands();
                }
            }, null);
        }
    }

    static boolean restoreCommandMappings(
            Map<String, Command> commands,
            Plugin plugin,
            Command vlcCommand,
            Command versionCommand
    ) {
        boolean changed = commands.put("cloudvideo:vlc", vlcCommand) != vlcCommand;
        changed |= commands.put("videoplayer:vlc", vlcCommand) != vlcCommand;
        Command bareVlc = commands.get("vlc");
        if (bareVlc == vlcCommand || belongsToPlugin(bareVlc, plugin)) {
            changed |= commands.remove("vlc", bareVlc);
        }
        changed |= commands.put("cloudvideo:vlcversion", versionCommand) != versionCommand;
        changed |= commands.put("videoplayer:vlcversion", versionCommand) != versionCommand;
        Command bareVersion = commands.get("vlcversion");
        if (bareVersion == null || bareVersion == versionCommand || belongsToPlugin(bareVersion, plugin)) {
            changed |= commands.put("vlcversion", versionCommand) != versionCommand;
        }
        return changed;
    }

    private static boolean belongsToPlugin(Command command, Plugin plugin) {
        if (!(command instanceof PluginIdentifiableCommand identifiable) || plugin == null) return false;
        Plugin commandPlugin = identifiable.getPlugin();
        return commandPlugin == plugin || commandPlugin != null
                && (commandPlugin.getName().equalsIgnoreCase(plugin.getName())
                || commandPlugin.getName().equalsIgnoreCase("VideoPlayer"));
    }
}
