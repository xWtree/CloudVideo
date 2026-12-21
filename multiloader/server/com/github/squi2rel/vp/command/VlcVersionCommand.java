package com.github.squi2rel.vp.command;

import com.github.squi2rel.vp.ClientVersionTracker;
import com.github.squi2rel.vp.i18n.PaperTexts;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public final class VlcVersionCommand implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) showVersions(sender);
        else PaperTexts.send(sender, "help.usage", label, "");
        return true;
    }

    static void showVersions(CommandSender sender) {
        if (!sender.hasPermission(ClientVersionTracker.VERSION_PERMISSION)) {
            PaperTexts.send(sender, "error.videoplayer.permission_denied");
            return;
        }
        var versions = ClientVersionTracker.versionSnapshot();
        PaperTexts.send(sender, "message.videoplayer.client_versions_header");
        if (versions.isEmpty()) {
            PaperTexts.send(sender, PaperTexts.text("message.videoplayer.client_versions_empty"));
            return;
        }
        for (var version : versions) {
            PaperTexts.send(sender, PaperTexts.text(version.compatible() ? "help.version_row_compatible" : "help.version_row_incompatible",
                    version.playerName(), version.version()));
        }
    }
}
