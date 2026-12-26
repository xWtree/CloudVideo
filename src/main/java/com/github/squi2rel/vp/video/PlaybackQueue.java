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
    // 原客户端把整个 long 当作版本号回传。高 32 位逐行标记已播状态，低 32 位用于检测过期编辑。
    private static final long SEQUENCE_MASK = 0xffff_ffffL;
    private long revision = nextSequence();
    private final java.util.Set<VideoInfo> played = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private final ArrayDeque<VideoInfo> infos = new ArrayDeque<>();
    private final HashSet<UUID> skipped = new HashSet<>();

    public PlaybackQueue(VideoScreen screen) {
        this.screen = screen;
    }

    public boolean add(VideoInfo info) {
        boolean added = append(info);
        if (added) changed();
        return added;
    }

    private boolean append(VideoInfo info) {
        if (info == null || infos.size() >= MAX_ITEMS || hasMedia(QueueMedia.key(info))) return false;
        return infos.offer(info);
    }

    public int addAll(List<VideoInfo> values) {
        if (values == null || values.isEmpty()) return 0;
        int added = 0;
        for (VideoInfo value : values) {
            if (infos.size() >= MAX_ITEMS) break;
            if (append(value)) added++;
        }
        if (added > 0) changed();
        return added;
    }

    boolean hasMedia(String key) {
        if (key.isEmpty()) return false;
        for (var item : infos) {
            if (key.equals(QueueMedia.key(item))) return true;
        }
        return false;
    }

    private static long nextSequence() {
        return NEXT_REVISION.updateAndGet(value -> value == SEQUENCE_MASK ? 1 : value + 1);
    }

    public static boolean wasPlayed(long revision, int index) {
        return index > 0 && index < MAX_ITEMS && (revision & (1L << (32 + index))) != 0;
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
        else played.remove(item);
        infos.clear();
        infos.addAll(updated);
        changed();
        return true;
    }

    private void changed() {
        int index = 0;
        long mask = 0;
        for (VideoInfo item : infos) {
            if (index > 0 && played.contains(item)) mask |= 1L << (32 + index);
            index++;
        }
        revision = nextSequence() | mask;
        screen.queueChanged();
    }

    public VideoInfo peek() {
        return infos.peek();
    }

    public VideoInfo poll() {
        VideoInfo info = infos.poll();
        if (info != null) {
            played.remove(info);
            changed();
        }
        return info;
    }

    void advance(PlaybackMode mode, boolean repeatCurrent) {
        if (infos.isEmpty() || repeatCurrent && mode == PlaybackMode.REPEAT_ONE) return;
        VideoInfo current = infos.removeFirst();
        played.remove(current);
        if (mode == PlaybackMode.REPEAT_ALL && (repeatCurrent || !infos.isEmpty())) {
            infos.addLast(current);
            if (repeatCurrent) played.add(current);
            // 所有待播项都已播完时开始新一轮。主动跳过不会新增已播放标记。
            if (played.size() == infos.size()) played.clear();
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
        played.clear();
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
        played.clear();
        skipped.clear();
        revision = nextSequence();
        if (values == null) return;
        for (VideoInfo value : values) {
            if (infos.size() >= MAX_ITEMS) break;
            append(value);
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
