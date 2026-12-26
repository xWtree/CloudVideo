package com.github.squi2rel.vp.lib.dominion;

import com.github.squi2rel.vp.permission.VideoPermissionContext;
import com.github.squi2rel.vp.permission.VideoPermissionContext.Position;

/** 与 Dominion 的 CuboidDTO 一致，最小坐标包含，最大坐标不包含。 */
record ClaimBounds(int x1, int y1, int z1, int x2, int y2, int z2) {
    ClaimBounds {
        if (x1 >= x2 || y1 >= y2 || z1 >= z2) throw new IllegalArgumentException("领地范围无效");
    }

    static ClaimBounds from(VideoPermissionContext context) {
        if (context.hasScreenBounds()) return of(context.screenMin(), context.screenMax());
        if (context.anchor() != null) return of(context.anchor(), context.anchor());
        if (context.screenName() != null && !context.screenName().isBlank()) return null;
        return context.hasBounds() ? of(context.areaMin(), context.areaMax()) : null;
    }

    private static ClaimBounds of(Position a, Position b) {
        if (!valid(a) || !valid(b)) return null;
        int x = (int) Math.floor(Math.min(a.x(), b.x()));
        int y = (int) Math.floor(Math.min(a.y(), b.y()));
        int z = (int) Math.floor(Math.min(a.z(), b.z()));
        // 墙面屏可能有一个轴的厚度为零，仍需检查其所在方块。
        return new ClaimBounds(x, y, z, Math.max(x + 1, (int) Math.ceil(Math.max(a.x(), b.x()))),
                Math.max(y + 1, (int) Math.ceil(Math.max(a.y(), b.y()))),
                Math.max(z + 1, (int) Math.ceil(Math.max(a.z(), b.z()))));
    }

    private static boolean valid(Position point) {
        return point != null && Math.abs(point.x()) <= 30_000_000 && Math.abs(point.z()) <= 30_000_000
                && Math.abs(point.y()) <= 30_000_000;
    }

    boolean overlaps(ClaimBounds b) {
        return x1 < b.x2 && x2 > b.x1 && y1 < b.y2 && y2 > b.y1 && z1 < b.z2 && z2 > b.z1;
    }

    boolean contains(ClaimBounds b) {
        return x1 <= b.x1 && x2 >= b.x2 && y1 <= b.y1 && y2 >= b.y2 && z1 <= b.z1 && z2 >= b.z2;
    }
}
