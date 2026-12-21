package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.provider.VideoInfo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class PlaybackQueue {
    public static final int MAX_ITEMS = 32;
    private static final java.util.concurrent.atomic.AtomicLong NEXT_REVISION = new java.util.concurrent.atomic.AtomicLong();
    private final VideoScreen screen;
    private long revision = NEXT_REVISION.incrementAndGet();
    private final ArrayDeque<VideoInfo> infos = new ArrayDeque<>();
    private final HashSet<UUID> skipped = new HashSet<>();

    public PlaybackQueue(VideoScreen screen) {
        this.screen = screen;
    }

    public boolean add(VideoInfo info) {
        if (info == null || infos.size() >= MAX_ITEMS) return false;
        boolean added = infos.offer(info);
        if (added) changed();
        return added;
    }

    public int addAll(List<VideoInfo> values) {
        if (values == null || values.isEmpty()) return 0;
        int added = 0;
        for (VideoInfo value : values) {
            if (value == null || infos.size() >= MAX_ITEMS) continue;
            if (infos.offer(value)) added++;
        }
        if (added > 0) changed();
        return added;
    }

    public long revision() {
        return revision;
    }

    boolean editUpcoming(long expectedRevision, int index, boolean moveToFront) {
        if (expectedRevision != revision || index < 1 || index >= infos.size()) return false;
        if (moveToFront && index == 1) return true;
        var updated = snapshot();
        VideoInfo item = updated.remove(index);
        if (moveToFront) updated.add(1, item);
        infos.clear();
        infos.addAll(updated);
        changed();
        return true;
    }

    private void changed() {
        revision = NEXT_REVISION.incrementAndGet();
        screen.queueChanged();
    }

    public VideoInfo peek() {
        return infos.peek();
    }

    public VideoInfo poll() {
        VideoInfo info = infos.poll();
        if (info != null) changed();
        return info;
    }

    void advance(PlaybackMode mode, boolean repeatCurrent) {
        if (infos.isEmpty() || repeatCurrent && mode == PlaybackMode.REPEAT_ONE) return;
        VideoInfo current = infos.removeFirst();
        if (mode == PlaybackMode.REPEAT_ALL && (repeatCurrent || !infos.isEmpty())) {
            infos.addLast(current);
        } else if (mode == PlaybackMode.SHUFFLE && infos.size() > 1) {
            int skip = ThreadLocalRandom.current().nextInt(infos.size());
            var iterator = infos.iterator();
            while (skip-- > 0) iterator.next();
            VideoInfo selected = iterator.next();
            iterator.remove();
            infos.addFirst(selected);
        }
        changed();
    }

    public void clear() {
        boolean changed = !infos.isEmpty();
        infos.clear();
        skipped.clear();
        if (changed) changed();
    }

    public int size() {
        return infos.size();
    }

    public Iterable<VideoInfo> infos() {
        return infos;
    }

    public ArrayDeque<VideoInfo> rawInfos() {
        return infos;
    }

    public List<VideoInfo> snapshot() {
        return new ArrayList<>(infos);
    }

    public void restore(List<VideoInfo> values) {
        infos.clear();
        skipped.clear();
        if (values == null) return;
        for (VideoInfo value : values) {
            if (value == null || infos.size() >= MAX_ITEMS) continue;
            infos.offer(value);
        }
    }

    public void clearVotes() {
        skipped.clear();
    }

    public void voteSkip(UUID uuid) {
        skipped.add(uuid);
    }

    public void removePlayer(UUID uuid) {
        skipped.remove(uuid);
    }

    public int skipped() {
        return skipped.size();
    }

    public boolean shouldSkip() {
        return skipped.size() > screen.area.players() * screen.skipPercent;
    }
}
