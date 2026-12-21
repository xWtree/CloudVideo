package com.github.squi2rel.vp;

import java.util.concurrent.atomic.AtomicInteger;

/** 不依赖服务器时钟，按确定的交错顺序验证调度器返回句柄前后的完成和关闭。 */
public final class CleanupTasksTest {
    public static void main(String[] args) {
        AtomicInteger cancelled = new AtomicInteger();
        CleanupTasks tasks = new CleanupTasks();
        var early = tasks.new Ticket();
        check(early.finish());
        early.register(cancelled::incrementAndGet);

        var completed = tasks.new Ticket();
        completed.register(cancelled::incrementAndGet);
        check(completed.finish());
        check(!completed.finish());

        var pending = tasks.new Ticket();
        pending.register(cancelled::incrementAndGet);
        var late = tasks.new Ticket();
        tasks.close();
        check(cancelled.get() == 1 && !pending.finish());
        late.register(cancelled::incrementAndGet);
        tasks.close();
        check(cancelled.get() == 2 && !late.finish());
        System.out.println("CleanupTasks OK");
    }

    private static void check(boolean passed) {
        if (!passed) throw new AssertionError();
    }
}
