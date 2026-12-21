package com.github.squi2rel.vp;

import com.github.squi2rel.vp.FoliaScheduler.TaskHandle;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 回调可能先于调度器返回。在同一把锁下登记、完成和关闭，锁外调用调度器。 */
final class CleanupTasks implements AutoCloseable {
    private final Set<TaskHandle> pending = new HashSet<>();
    private volatile boolean closed;

    boolean closed() {
        return closed;
    }

    final class Ticket {
        private TaskHandle handle;
        private boolean finished;

        void register(TaskHandle task) {
            if (task == TaskHandle.NONE) return;
            synchronized (CleanupTasks.this) {
                if (finished) return;
                if (!closed) {
                    handle = task;
                    pending.add(task);
                    return;
                }
            }
            task.cancel();
        }

        boolean finish() {
            synchronized (CleanupTasks.this) {
                if (finished) return false;
                finished = true;
                if (handle != null) pending.remove(handle);
                handle = null;
                return !closed;
            }
        }
    }

    @Override
    public void close() {
        List<TaskHandle> snapshot;
        synchronized (this) {
            closed = true;
            snapshot = List.copyOf(pending);
            pending.clear();
        }
        snapshot.forEach(TaskHandle::cancel);
    }
}
