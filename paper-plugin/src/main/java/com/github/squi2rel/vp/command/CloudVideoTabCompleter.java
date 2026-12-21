package com.github.squi2rel.vp.command;

import com.github.squi2rel.vp.ClientVersionTracker;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public final class CloudVideoTabCompleter implements TabCompleter {
    static final List<String> TOPICS = List.of("help", "version", "joinmessage", "reload");

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (command.getName().equals("vlc")) {
            return args.length == 1 && sender instanceof Player
                    && sender.hasPermission(ClientVersionTracker.JOIN_MESSAGE_PERMISSION)
                    && "joinmessage".startsWith(args[0].toLowerCase(Locale.ROOT)) ? List.of("joinmessage") : List.of();
        }
        if (!command.getName().equals("cloudvideo")) return List.of();
        if (args.length != 1 && (args.length != 2 || !args[0].equalsIgnoreCase("help"))) return List.of();
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return TOPICS.stream().filter(topic -> topic.startsWith(prefix) && CloudVideoCommand.visible(sender, topic)).toList();
    }
}
