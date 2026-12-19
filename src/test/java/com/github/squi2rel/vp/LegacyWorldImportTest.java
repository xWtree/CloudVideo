package com.github.squi2rel.vp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LegacyWorldImportTest {
    @Test
    void readsOldScreensAndKeepsSameNamedAreasInSeparateDimensions(@TempDir Path dir) throws IOException {
        Path path = dir.resolve("videoplayer.json");
        String area = """
                {
                  "name":"旧影院", "dim":"%s",
                  "min":{"x":0,"y":0,"z":0}, "max":{"x":8,"y":8,"z":8},
                  "screens":[{
                    "name":"旧屏幕",
                    "p1":{"x":0,"y":4,"z":1}, "p2":{"x":8,"y":4,"z":1},
                    "p3":{"x":8,"y":0,"z":1}, "p4":{"x":0,"y":0,"z":1}
                  }]
                }
                """;
        String original = "{\"areas\":[" + area.formatted("minecraft:overworld") + ","
                + area.formatted("minecraft:the_nether") + "]}";
        Files.writeString(path, original);

        var worlds = DataHolder.readLegacyAreas(path);

        assertEquals(2, worlds.size());
        var overworld = worlds.get("minecraft:overworld").getFirst();
        assertEquals("旧影院", overworld.name);
        assertNull(overworld.ownerId());
        assertEquals("旧屏幕", overworld.screens.getFirst().name);
        assertEquals(4, overworld.screens.getFirst().vertices.size());
        assertEquals("旧影院", worlds.get("minecraft:the_nether").getFirst().name);
        assertEquals(original, Files.readString(path));
    }
}
