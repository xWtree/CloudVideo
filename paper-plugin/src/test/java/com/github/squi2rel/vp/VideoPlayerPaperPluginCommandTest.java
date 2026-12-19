package com.github.squi2rel.vp;

import org.bukkit.command.Command;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

class VideoPlayerPaperPluginCommandTest {
    @Test
    void restoresMappingsRemovedByAPluginReload() {
        Plugin plugin = plugin("CloudVideo");
        Command vlc = mock(Command.class);
        Command version = mock(Command.class);
        Command staleVlc = pluginCommand("VideoPlayer");
        Command staleVersion = pluginCommand("VideoPlayer");
        Command other = mock(Command.class);
        Map<String, Command> commands = new HashMap<>();
        commands.put("vlc", staleVlc);
        commands.put("videoplayer:vlc", staleVlc);
        commands.put("vlcversion", staleVersion);
        commands.put("videoplayer:vlcversion", staleVersion);
        commands.put("other:vlc", other);

        assertTrue(VideoPlayerPaperPlugin.restoreCommandMappings(commands, plugin, vlc, version));

        assertFalse(commands.containsKey("vlc"));
        assertSame(vlc, commands.get("videoplayer:vlc"));
        assertSame(vlc, commands.get("cloudvideo:vlc"));
        assertSame(version, commands.get("vlcversion"));
        assertSame(version, commands.get("videoplayer:vlcversion"));
        assertSame(version, commands.get("cloudvideo:vlcversion"));
        assertSame(other, commands.get("other:vlc"));
    }

    @Test
    void preservesAnotherPluginsBareVersionCommand() {
        Plugin plugin = plugin("CloudVideo");
        Command vlc = mock(Command.class);
        Command version = mock(Command.class);
        Command otherVersion = pluginCommand("OtherPlugin");
        Map<String, Command> commands = new HashMap<>();
        commands.put("vlcversion", otherVersion);

        assertTrue(VideoPlayerPaperPlugin.restoreCommandMappings(commands, plugin, vlc, version));

        assertSame(otherVersion, commands.get("vlcversion"));
        assertSame(version, commands.get("videoplayer:vlcversion"));
        assertSame(version, commands.get("cloudvideo:vlcversion"));
    }

    @Test
    void migratesExistingVideoPlayerDataBeforeCreatingDefaults(@TempDir Path plugins) throws IOException {
        Path previous = Files.createDirectory(plugins.resolve("VideoPlayer"));
        Path current = Files.createDirectory(plugins.resolve("CloudVideo"));
        Files.writeString(previous.resolve("config.yml"), "updates:\n  enabled: false\n");
        Path cache = Files.createDirectory(previous.resolve("native"));
        Files.writeString(cache.resolve("state.txt"), "existing dependency");

        VideoPlayerPaperPlugin.migrateDataFolder(current);
        VideoPlayerPaperPlugin.migrateDataFolder(current);

        assertFalse(Files.exists(previous));
        assertEquals("updates:\n  enabled: false\n", Files.readString(current.resolve("config.yml")));
        assertEquals("existing dependency", Files.readString(current.resolve("native/state.txt")));
    }

    @Test
    void preservesBothFoldersIfCloudVideoAlreadyHasData(@TempDir Path plugins) throws IOException {
        Path previous = Files.createDirectory(plugins.resolve("VideoPlayer"));
        Path current = Files.createDirectory(plugins.resolve("CloudVideo"));
        Files.writeString(previous.resolve("config.yml"), "old");
        Files.writeString(current.resolve("config.yml"), "current");

        VideoPlayerPaperPlugin.migrateDataFolder(current);

        assertEquals("old", Files.readString(previous.resolve("config.yml")));
        assertEquals("current", Files.readString(current.resolve("config.yml")));
    }

    @Test
    void importsLegacyAreasIntoAnExistingCloudVideoConfiguration(@TempDir Path plugins) throws IOException {
        Path previous = Files.createDirectory(plugins.resolve("VideoPlayer")).resolve("config.yml");
        Path current = Files.createDirectory(plugins.resolve("CloudVideo")).resolve("config.yml");
        String areas = "[{\"name\":\"旧影院\",\"dim\":\"minecraft:overworld\"}]";
        Files.writeString(previous, "areas: '" + areas + "'\n");
        Files.writeString(current, "updates:\n  enabled: false\n");

        VideoPlayerPaperPlugin.migrateDataFolder(current.getParent());
        VideoPlayerPaperPlugin.migrateDataFolder(current.getParent());

        var configuration = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(current.toFile());
        assertEquals(areas, configuration.getString("areas"));
        assertFalse(configuration.getBoolean("updates.enabled"));
        assertEquals("areas: '" + areas + "'\n", Files.readString(previous));
    }

    private static Plugin plugin(String name) {
        Plugin plugin = mock(Plugin.class);
        when(plugin.getName()).thenReturn(name);
        return plugin;
    }

    private static Command pluginCommand(String pluginName) {
        Command command = mock(Command.class, withSettings().extraInterfaces(PluginIdentifiableCommand.class));
        Plugin plugin = plugin(pluginName);
        when(((PluginIdentifiableCommand) command).getPlugin()).thenReturn(plugin);
        return command;
    }
}
