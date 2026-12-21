package com.github.squi2rel.vp.command;

import com.github.squi2rel.vp.ClientVersionTracker;
import com.github.squi2rel.vp.i18n.PaperTexts;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class VlcCommand implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1 || !args[0].equalsIgnoreCase("joinmessage")) {
            PaperTexts.send(sender, "message.videoplayer.joinmessage_usage");
        } else {
            toggleJoinMessage(sender);
        }
        return true;
    }

    static void toggleJoinMessage(CommandSender sender) {
        if (!sender.hasPermission(ClientVersionTracker.JOIN_MESSAGE_PERMISSION)) {
            PaperTexts.send(sender, "error.videoplayer.permission_denied");
            return;
        }
        if (!(sender instanceof Player player)) {
            PaperTexts.send(sender, "error.videoplayer.player_only");
            return;
        }
        boolean enabled = ClientVersionTracker.toggleSubscription(player);
        PaperTexts.send(sender, enabled ? "message.videoplayer.joinmessage_enabled" : "message.videoplayer.joinmessage_disabled");
    }
}
