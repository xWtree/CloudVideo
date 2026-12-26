package com.github.squi2rel.vp.lib.dominion;

import cn.lunadeer.dominion.api.dtos.DominionDTO;
import java.util.*;

/** 按世界和 X 坐标索引只读领地快照。不持有世界、玩家或 Dominion DTO 引用。 */
final class DominionIndex {
    record Entry(int id, int parent, ClaimBounds bounds) {}
    private record Region(List<Entry> entries, int[] maxEnd) {
        Region(List<Entry> sorted) {
            this(List.copyOf(sorted), new int[sorted.size()]);
            int max = Integer.MIN_VALUE;
            for (int i = 0; i < entries.size(); i++) {
                max = Math.max(max, entries.get(i).bounds().x2());
                maxEnd[i] = max;
            }
        }

        // 与目标相交的所有领地必须完整覆盖它，并且只能是同一条父子链。
        int select(ClaimBounds target) {
            int low = 0, high = entries.size();
            while (low < high) {
                int mid = (low + high) >>> 1;
                if (entries.get(mid).bounds().x1() < target.x2()) low = mid + 1;
                else high = mid;
            }
            Entry candidate = null;
            Map<Integer, Entry> hits = null;
            for (int i = low - 1; i >= 0 && maxEnd[i] > target.x1(); i--) {
                Entry entry = entries.get(i);
                if (!entry.bounds().overlaps(target)) continue;
                if (!entry.bounds().contains(target)) return CROSSING;
                if (candidate == null) {
                    candidate = entry;
                    continue;
                }
                if (hits == null) {
                    hits = new HashMap<>();
                    hits.put(candidate.id(), candidate);
                }
                if (hits.put(entry.id(), entry) != null) return CROSSING;
                if (candidate.bounds().contains(entry.bounds()) && candidate.parent() != entry.id()) candidate = entry;
            }
            if (candidate == null) return WILDERNESS;
            if (hits == null) return candidate.id();
            int leaf = candidate.id();
            while (candidate != null) {
                hits.remove(candidate.id());
                candidate = hits.get(candidate.parent());
            }
            return hits.isEmpty() ? leaf : CROSSING;
        }
    }

    static final int CROSSING = -2;
    static final int WILDERNESS = -1;
    private final Map<UUID, Region> regions;

    private DominionIndex(Map<UUID, Region> regions) { this.regions = Map.copyOf(regions); }

    static DominionIndex snapshot(Collection<DominionDTO> claims) {
        Map<UUID, List<Entry>> worlds = new HashMap<>();
        for (var claim : claims) {
            int id = claim.getId();
            if (id < 0) continue;
            var b = claim.getCuboid();
            var box = new ClaimBounds(b.x1(), b.y1(), b.z1(), b.x2(), b.y2(), b.z2());
            worlds.computeIfAbsent(claim.getWorldUid(), ignored -> new ArrayList<>())
                    .add(new Entry(id, claim.getParentDomId(), box));
        }
        var result = new HashMap<UUID, Region>();
        for (var world : worlds.entrySet()) {
            world.getValue().sort(Comparator.comparingInt((Entry e) -> e.bounds().x1()).thenComparingInt(Entry::id));
            result.put(world.getKey(), new Region(world.getValue()));
        }
        return new DominionIndex(result);
    }

    boolean sameGeometry(DominionIndex other) {
        if (!regions.keySet().equals(other.regions.keySet())) return false;
        for (var entry : regions.entrySet()) {
            if (!entry.getValue().entries().equals(other.regions.get(entry.getKey()).entries())) return false;
        }
        return true;
    }

    int select(UUID world, ClaimBounds bounds) {
        var region = regions.get(world);
        return region == null ? WILDERNESS : region.select(bounds);
    }
}
