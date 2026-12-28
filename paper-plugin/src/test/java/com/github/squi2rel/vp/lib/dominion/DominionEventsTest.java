package com.github.squi2rel.vp.lib.dominion;

import cn.lunadeer.dominion.api.dtos.DominionDTO;
import cn.lunadeer.dominion.events.dominion.modify.DominionReSizeEvent;
import cn.lunadeer.dominion.events.dominion.modify.DominionSetGuestFlagEvent;
import cn.lunadeer.dominion.events.dominion.modify.DominionSetMessageEvent;
import org.junit.jupiter.api.Test;
import org.bukkit.plugin.Plugin;
import com.github.squi2rel.vp.FoliaScheduler;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class DominionEventsTest {
    @Test
    void onlyCommittedGeometryChangesRebuildTheIndex() {
        var geometry = new AtomicInteger();
        var permissions = new AtomicInteger();
        var owner = mock(Plugin.class);
        try (var scheduler = mockStatic(FoliaScheduler.class)) {
            scheduler.when(() -> FoliaScheduler.runGlobal(eq(owner), any(Runnable.class)))
                    .thenAnswer(invocation -> {
                        invocation.<Runnable>getArgument(1).run();
                        return FoliaScheduler.TaskHandle.NONE;
                    });
        var listener = new DominionEvents(owner, geometry::incrementAndGet, permissions::incrementAndGet);
        var flag = mock(DominionSetGuestFlagEvent.class);
        var completion = new CompletableFuture<DominionDTO>();
        when(flag.getFutureToComplete()).thenReturn(completion);
        listener.changed(flag);
        assertEquals(0, permissions.get());
        completion.complete(mock(DominionDTO.class));
        assertEquals(1, permissions.get());
        assertEquals(0, geometry.get());
        var resize = mock(DominionReSizeEvent.class);
        when(resize.getFutureToComplete()).thenReturn(CompletableFuture.completedFuture(null));
        listener.changed(resize);
        assertEquals(0, geometry.get());
        when(resize.getFutureToComplete()).thenReturn(CompletableFuture.completedFuture(mock(DominionDTO.class)));
        listener.changed(resize);
        listener.changed(mock(DominionSetMessageEvent.class));
        assertEquals(1, geometry.get());
        assertEquals(1, permissions.get());
        }
    }
}
