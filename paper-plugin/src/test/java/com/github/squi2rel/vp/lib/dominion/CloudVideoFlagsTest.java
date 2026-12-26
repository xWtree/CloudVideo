package com.github.squi2rel.vp.lib.dominion;

import com.github.squi2rel.vp.permission.VideoPermissionAction;
import com.github.squi2rel.vp.permission.VideoPermissionNodes;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class CloudVideoFlagsTest {
    @Test
    void distinctStableKeysAndReadableNamesForAllActions() {
        var keys = new HashSet<String>();
        var names = new HashSet<String>();
        for (var action : VideoPermissionAction.values()) {
            var id = CloudVideoFlags.id(action);
            assertTrue(id.matches("cloudvideo_[a-z_]+"));
            assertTrue(keys.add(id));
            assertTrue(names.add(VideoPermissionNodes.displayName(action)));
        }
        assertTrue(CloudVideoFlags.visitorDefault(VideoPermissionAction.PLAY));
        assertFalse(CloudVideoFlags.visitorDefault(VideoPermissionAction.CREATE_SCREEN));
        assertFalse(CloudVideoFlags.visitorDefault(VideoPermissionAction.FORCE_SKIP));
        assertFalse(CloudVideoFlags.visitorDefault(VideoPermissionAction.REMOVE_AREA));
    }
}
