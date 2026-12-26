package com.github.squi2rel.vp.creation;

/** 以设计像素为单位，按真实时间匀速移动。滚轮小数增量一直保留到绘制时。 */
final class CloudVideoScroll {
    private static final long STEP_NS = 125_000_000L;
    private static final long MAX_NS = 225_000_000L;
    private double from;
    private double position;
    private double target;
    private double limit;
    private long started;
    private long duration;

    double position() { return position; }
    double target() { return target; }
    double limit() { return limit; }

    void bounds(int content, int viewport) {
        limit = Math.max(0, content - viewport);
        from = clamp(from);
        position = clamp(position);
        target = clamp(target);
    }

    void jump(double value) {
        from = position = target = clamp(value);
        duration = 0L;
    }

    void stop() {
        jump(position);
    }

    void rebase(int content, int viewport, double pixels) {
        limit = Math.max(0, content - viewport);
        from = clamp(from + pixels);
        position = clamp(position + pixels);
        target = clamp(target + pixels);
    }

    boolean move(double pixels, double step, long now) {
        if (!Double.isFinite(pixels) || pixels == 0 || step <= 0) return false;
        advance(now);
        // 反向滚动立即掉头，连续滚动则合并目标距离。
        double origin = (target - position) * pixels < 0 ? position : target;
        double next = clamp(origin + pixels);
        if (next == target) return false;
        from = position;
        target = next;
        started = now;
        duration = Math.clamp(Math.round(Math.abs(target - from) * STEP_NS / step), 1L, MAX_NS);
        return true;
    }

    void advance(long now) {
        if (duration == 0L) return;
        long elapsed = Math.max(0L, now - started);
        if (elapsed >= duration) jump(target);
        else position = from + (target - from) * (elapsed / (double) duration);
    }

    private double clamp(double value) {
        return Math.clamp(value, 0.0, limit);
    }
}
