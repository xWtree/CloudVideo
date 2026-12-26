package com.github.squi2rel.vp.creation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CloudVideoScrollTest {
    @Test
    void advancesLinearlyIndependentOfFrameRate() {
        var scroll = new CloudVideoScroll();
        scroll.bounds(700, 400);
        assertTrue(scroll.move(72, 72, 0));
        for (int i = 1; i <= 5; i++) {
            scroll.advance(i * 25_000_000L);
            assertEquals(72 * i / 5.0, scroll.position(), .001);
        }
        assertTrue(scroll.move(36, 72, 150_000_000L));
        scroll.advance(300_000_000L);
        assertEquals(108, scroll.position());
        assertTrue(scroll.move(.25, 72, 400_000_000L));
        scroll.advance(500_000_000L);
        assertEquals(108.25, scroll.position());
    }

    @Test
    void fastFlickCanReverseWithoutOvershootOrResumingAfterClosing() {
        var scroll = new CloudVideoScroll();
        scroll.bounds(700, 400);
        scroll.move(900, 72, 0);
        scroll.advance(75_000_000L);
        assertEquals(100, scroll.position(), .0001);
        scroll.move(-72, 72, 75_000_000L);
        scroll.advance(200_000_000L);
        assertEquals(28, scroll.position(), .0001);
        scroll.move(70, 72, 250_000_000L);
        scroll.stop();
        scroll.advance(500_000_000L);
        assertEquals(28, scroll.position(), .0001);
        scroll.bounds(45, 100);
        assertEquals(0, scroll.position());
        assertFalse(scroll.move(10, 72, 500_000_000L));
    }

    @Test
    void replacingFirstPagePreservesTheContentOnScreen() {
        var scroll = new CloudVideoScroll();
        scroll.bounds(798, 228);
        scroll.jump(535);
        scroll.rebase(798, 228, -266);
        assertEquals(269, scroll.position());
        scroll.rebase(798, 228, 266);
        assertEquals(535, scroll.target());
    }
}
