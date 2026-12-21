package com.github.squi2rel.vp.command;

import com.github.squi2rel.vp.ClientVersionTracker;
import com.github.squi2rel.vp.DataHolder;
import com.github.squi2rel.vp.FoliaScheduler;
import com.github.squi2rel.vp.VideoPlayerPaperPlugin;
import com.github.squi2rel.vp.i18n.PaperLanguage;
import com.github.squi2rel.vp.i18n.PaperTexts;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public final class CloudVideoCommand implements CommandExecutor {
    static final String ADMIN = "videoplayer.admin";
    private static final String ROOT = "cloudvideo:cloudvideo";
    private final VideoPlayerPaperPlugin plugin;
    private final PaperLanguage language;
    private final AtomicBoolean reloading = new AtomicBoolean();

    public CloudVideoCommand(VideoPlayerPaperPlugin plugin, PaperLanguage language) {
        this.plugin = plugin;
        this.language = language;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String topic = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        if (topic.equals("help") && args.length <= 2) {
            showHelp(sender, args.length == 2 ? args[1].toLowerCase(Locale.ROOT) : "");
        } else if (args.length == 1 && !permission(topic).isEmpty() && !sender.hasPermission(permission(topic))) {
            PaperTexts.send(sender, "error.videoplayer.permission_denied");
        } else if (args.length == 1) {
            switch (topic) {
                case "version" -> VlcVersionCommand.showVersions(sender);
                case "joinmessage" -> VlcCommand.toggleJoinMessage(sender);
                case "reload" -> reload(sender);
                default -> showHelp(sender, topic);
            }
        } else {
            showHelp(sender, topic);
        }
        return true;
    }

    static String permission(String topic) {
        return switch (topic) {
            case "version" -> ClientVersionTracker.VERSION_PERMISSION;
            case "joinmessage" -> ClientVersionTracker.JOIN_MESSAGE_PERMISSION;
            case "reload" -> ADMIN;
            default -> "";
        };
    }

    static boolean visible(CommandSender sender, String topic) {
        return (permission(topic).isEmpty() || sender.hasPermission(permission(topic)))
                && (!topic.equals("joinmessage") || sender instanceof Player)
                && (!topic.equals("reload") || sender instanceof Player || sender instanceof ConsoleCommandSender);
    }

    private static void showHelp(CommandSender sender, String topic) {
        if (topic.isEmpty()) {
            PaperTexts.send(sender, PaperTexts.text("help.title"));
            entry(sender, "help");
            if (visible(sender, "version") || visible(sender, "joinmessage")) {
                PaperTexts.send(sender, PaperTexts.text("help.client_group"));
                if (visible(sender, "version")) entry(sender, "version");
                if (visible(sender, "joinmessage")) entry(sender, "joinmessage");
            }
            if (visible(sender, "reload")) {
                PaperTexts.send(sender, PaperTexts.text("help.admin_group"));
                entry(sender, "reload");
            }
            if (sender instanceof Player) PaperTexts.send(sender, PaperTexts.text("help.client_menu"));
            return;
        }
        if (!CloudVideoTabCompleter.TOPICS.contains(topic)) {
            PaperTexts.send(sender, "help.unknown", topic);
            return;
        }
        String permission = permission(topic);
        if (!permission.isEmpty() && !sender.hasPermission(permission)) {
            PaperTexts.send(sender, "error.videoplayer.permission_denied");
            return;
        }
        PaperTexts.send(sender, PaperTexts.text("help.title"));
        PaperTexts.send(sender, PaperTexts.text("help." + topic));
        PaperTexts.send(sender, PaperTexts.text("help.usage", ROOT, topic.equals("help") ? "help [子命令]" : topic));
        if (!permission.isEmpty()) PaperTexts.send(sender, PaperTexts.text("help.permission", permission));
        PaperTexts.send(sender, PaperTexts.helpLink(PaperTexts.text("help.example", ROOT, topic), topic));
    }

    private static void entry(CommandSender sender, String topic) {
        PaperTexts.send(sender, PaperTexts.helpLink(PaperTexts.text("help.entry", ROOT, topic,
                PaperTexts.plain("help." + topic)), topic));
    }

    private void reload(CommandSender sender) {
        if (!(sender instanceof Player) && !(sender instanceof ConsoleCommandSender)) {
            PaperTexts.send(sender, "help.reload_sender");
            return;
        }
        if (!reloading.compareAndSet(false, true)) {
            PaperTexts.send(sender, "help.reload_busy");
            return;
        }
        var playerId = sender instanceof Player player ? player.getUniqueId() : null;
        long epoch = DataHolder.lifecycleEpoch();
        FoliaScheduler.runAsync(plugin, () -> {
            String key;
            try {
                if (!language.reload()) return;
                key = "help.reload_ok";
            } catch (Exception error) {
                plugin.getLogger().warning("无法重新加载 CloudVideo 语言文件。 " + error.getMessage());
                key = "help.reload_failed";
            } finally {
                reloading.set(false);
            }
            String result = key;
            if (!DataHolder.lifecycleActive(epoch)) return;
            if (playerId != null) {
                DataHolder.message(playerId, epoch, com.github.squi2rel.vp.i18n.VpTranslation.of(result, result));
            } else {
                FoliaScheduler.runGlobal(plugin, () -> {
                    if (DataHolder.lifecycleActive(epoch)) PaperTexts.send(plugin.getServer().getConsoleSender(), result);
                });
            }
        });
    }
}
