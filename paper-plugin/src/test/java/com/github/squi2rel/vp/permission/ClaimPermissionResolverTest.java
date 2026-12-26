package com.github.squi2rel.vp.permission;

import org.junit.jupiter.api.Test;
import java.util.concurrent.atomic.AtomicInteger;

import static com.github.squi2rel.vp.permission.AreaPermissionDecision.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ClaimPermissionResolverTest {
    @Test
    void bothLandSystemsMustAgreeAndWildernessUsesExistingPermissions() {
        for (var a : AreaPermissionDecision.values()) {
            for (var b : AreaPermissionDecision.values()) {
                var policy = new ClaimPermissionResolver((p, action, c) -> a, (p, action, c) -> b);
                var expected = a == DENY || b == DENY ? DENY : a == ALLOW || b == ALLOW ? ALLOW : NOT_APPLICABLE;
                assertEquals(expected, policy.resolve(null, VideoPermissionAction.PLAY, null));
            }
        }
    }

    @Test
    void prepareOncePerMaskNotPerFlag() {
        var calls = new AtomicInteger();
        AreaPermissionResolver zone = new AreaPermissionResolver() {
            @Override
            public AreaPermissionResolver prepare(VideoPermissionPlayer p, VideoPermissionContext c) {
                calls.incrementAndGet();
                return (subject, action, ignored) -> action == VideoPermissionAction.PLAY ? ALLOW : DENY;
            }
            @Override
            public AreaPermissionDecision resolve(VideoPermissionPlayer p, VideoPermissionAction action, VideoPermissionContext c) {
                throw new AssertionError("prepared resolver required");
            }
        };
        var policy = new ClaimPermissionResolver((p, action, c) -> NOT_APPLICABLE, zone);
        var snapshot = policy.prepare(null, null);
        for (var action : VideoPermissionAction.values()) {
            assertEquals(action == VideoPermissionAction.PLAY ? ALLOW : DENY, snapshot.resolve(null, action, null));
        }
        assertEquals(1, calls.get());
    }
}
