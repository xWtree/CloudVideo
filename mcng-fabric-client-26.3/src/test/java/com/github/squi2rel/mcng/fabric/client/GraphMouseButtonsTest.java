package com.github.squi2rel.mcng.fabric.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class GraphMouseButtonsTest {
    @Test
    void sdlButtonsKeepExistingEditorActions() {
        // SDL 左/中/右为 1/2/3；图编辑器约定左/右/中为 0/1/2。
        assertEquals(0, GraphMouseButtons.fromPlatform(1));
        assertEquals(1, GraphMouseButtons.fromPlatform(3));
        assertEquals(2, GraphMouseButtons.fromPlatform(2));
        assertEquals(4, GraphMouseButtons.fromPlatform(4));
    }
}
