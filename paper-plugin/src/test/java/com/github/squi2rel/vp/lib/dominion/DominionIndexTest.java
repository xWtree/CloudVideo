package com.github.squi2rel.vp.lib.dominion;

import cn.lunadeer.dominion.api.dtos.CuboidDTO;
import cn.lunadeer.dominion.api.dtos.DominionDTO;
import com.github.squi2rel.vp.permission.VideoPermissionContext;
import org.junit.jupiter.api.Test;
import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DominionIndexTest {
    private final UUID world = UUID.randomUUID();

    private DominionDTO territory(int id, int parent, int min, int max) {
        var dom = mock(DominionDTO.class);
        when(dom.getId()).thenReturn(id);
        when(dom.getWorldUid()).thenReturn(world);
        when(dom.getParentDomId()).thenReturn(parent);
        when(dom.getCuboid()).thenReturn(new CuboidDTO(min, -12, -12, max, 12, 12));
        return dom;
    }

    private static ClaimBounds region(float from, float to) {
        return ClaimBounds.from(VideoPermissionContext.bounds("minecraft:overworld", "影院",
                new Vector3f(from, -1, -4), new Vector3f(to, 2, -4)));
    }

    @Test
    void handlesNegativeCoordinatesAndZeroThicknessAtSharedBorder() {
        var left = territory(1, -1, -16, 0);
        var right = territory(2, -1, 0, 16);
        var idx = DominionIndex.snapshot(List.of(left, right));
        assertEquals(1, idx.select(world, region(-.75f, 0)));
        assertEquals(2, idx.select(world, region(0, 0)));
        assertEquals(1, idx.select(world, region(0, -16)));
        assertEquals(DominionIndex.CROSSING, idx.select(world, region(-1, 1)));
        assertEquals(DominionIndex.CROSSING, idx.select(world, region(15, 17)));
        assertEquals(DominionIndex.WILDERNESS, idx.select(world, region(16, 17)));
        assertEquals(DominionIndex.WILDERNESS, idx.select(UUID.randomUUID(), region(-10, -5)));
        assertNull(region(Float.NaN, 3));
    }

    @Test
    void nestedClaimsUseChildOnlyIfEntireSelectionIsInsideIt() {
        var parent = territory(10, -1, 0, 100);
        var child = territory(11, 10, 10, 80);
        var grandchild = territory(12, 11, 12, 22);
        var idx = DominionIndex.snapshot(List.of(grandchild, parent, child));
        assertEquals(10, idx.select(world, region(0, 8)));
        assertEquals(11, idx.select(world, region(22, 78)));
        assertEquals(12, idx.select(world, region(16, 18)));
        assertEquals(DominionIndex.CROSSING, idx.select(world, region(8, 82)));
        assertEquals(DominionIndex.CROSSING, idx.select(world, region(11, 16)));
    }

    @Test
    void malformedSiblingsAndUnrelatedOverlapsCannotGrantControl() {
        var idx = DominionIndex.snapshot(List.of(territory(1, -1, 0, 12), territory(2, -1, 4, 10)));
        assertEquals(DominionIndex.CROSSING, idx.select(world, region(5, 8)));
    }

    @Test
    void stableGeometryIgnoresEnumerationOrderAndNoticesResizes() {
        var root = territory(1, -1, -8, 8);
        var child = territory(2, 1, -8, 2);
        var first = DominionIndex.snapshot(List.of(root, child));
        assertTrue(first.sameGeometry(DominionIndex.snapshot(List.of(child, root))));
        assertFalse(first.sameGeometry(DominionIndex.snapshot(List.of(root, territory(2, 1, -7, 2)))));
        assertFalse(first.sameGeometry(DominionIndex.snapshot(List.of(root))));
        assertFalse(first.sameGeometry(DominionIndex.snapshot(List.of(root, territory(2, -1, -8, 2)))));
    }

    @Test
    void screenUsesItsOwnBoundsEvenWhenTheViewingAreaIsMuchLarger() {
        var first = new VideoPermissionContext.Position(-4, -1, -1);
        var second = new VideoPermissionContext.Position(4, 3, 3);
        var context = new VideoPermissionContext("minecraft:overworld", "厅", "屏",
                new VideoPermissionContext.Position(-100, -100, -100),
                new VideoPermissionContext.Position(100, 100, 100),
                first, first, second);
        var idx = DominionIndex.snapshot(List.of(territory(1, -1, -6, 6)));
        assertEquals(1, idx.select(world, ClaimBounds.from(context)));
    }
}
