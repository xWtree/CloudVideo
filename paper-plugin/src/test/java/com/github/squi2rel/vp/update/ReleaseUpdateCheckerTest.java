package com.github.squi2rel.vp.update;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReleaseUpdateCheckerTest {
    @Test
    void comparesReleaseNumbersByComponent() {
        assertTrue(ReleaseUpdateChecker.isNewer("v2.0.25", "2.0.24"));
        assertTrue(ReleaseUpdateChecker.isNewer("v2.10.0", "2.9.99"));
        assertFalse(ReleaseUpdateChecker.isNewer("v2.0.25", "2.0.25"));
        assertFalse(ReleaseUpdateChecker.isNewer("v2.0.9", "2.0.25"));
        assertFalse(ReleaseUpdateChecker.isNewer("v2.0.26-beta.1", "2.0.25"));
        assertFalse(ReleaseUpdateChecker.isNewer("unrecognized", "2.0.25"));
    }
}
