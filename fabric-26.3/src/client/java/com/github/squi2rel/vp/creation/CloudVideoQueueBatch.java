package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.ClientPacketHandler;
import com.github.squi2rel.vp.i18n.VpTexts;
import com.github.squi2rel.vp.video.ClientVideoScreen;
import com.github.squi2rel.vp.video.OrderedPlayAdmissions;
import com.github.squi2rel.vp.video.PlaybackQueue;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import static com.github.squi2rel.vp.creation.CloudVideoScreen.tr;

/** 分集与收藏共用一个串行点播批次。每次只提交一项，已经发出的请求由服务端确认。 */
final class CloudVideoQueueBatch {
    private final ClientVideoScreen target;
    private final List<String> urls;
    private final BooleanSupplier current;
    private final Consumer<Component> feedback;
    private final Runnable finished;
    private final int capacity;
    private int added;
    private int duplicates;
    private boolean closed;

    CloudVideoQueueBatch(ClientVideoScreen target, List<String> urls, BooleanSupplier current,
                         Consumer<Component> feedback, Runnable finished) {
        this.target = target;
        this.urls = List.copyOf(urls);
        this.current = current;
        this.feedback = feedback;
        this.finished = finished;
        capacity = PlaybackQueue.MAX_ITEMS - target.infos.size();
    }

    // 页面切换时永久结束批次。旧回包即使在用户切回原屏幕后到达，也不能继续提交。
    void close() {
        if (closed) return;
        closed = true;
        finished.run();
    }

    boolean checkCurrent() {
        if (!closed && !current.getAsBoolean()) close();
        return !closed;
    }

    void submitNext() {
        if (!checkCurrent()) return;
        int index = added + duplicates;
        if (index == urls.size() || added >= capacity || target.infos.size() >= PlaybackQueue.MAX_ITEMS) {
            int remaining = urls.size() - index;
            feedback.accept(remaining > 0 ? tr("favorites_full", "Queue full · %s added, %s remaining", added, remaining)
                    : duplicates > 0 ? tr("favorites_duplicates", "%s added · %s already queued", added, duplicates)
                    : tr("favorites_queued", "%s added to queue", added));
            close();
            return;
        }
        feedback.accept(tr("favorites_adding", "Adding to queue · %s / %s", index + 1, urls.size()));
        ClientPacketHandler.request(target, urls.get(index), result -> {
            if (!checkCurrent()) return;
            if (!ClientPacketHandler.failed(result)) {
                added++;
            } else if (result != null && result.message() != null && OrderedPlayAdmissions.DUPLICATE.key().equals(result.message().key())) {
                duplicates++;
            } else {
                Component error = result != null && result.message() != null && !result.message().isEmpty()
                        ? VpTexts.text(result.message()) : tr("favorites_request_error", "Request failed");
                feedback.accept(tr("favorites_interrupted", "%s added · %s", added, error.getString()));
                close();
                return;
            }
            submitNext();
        });
    }
}
