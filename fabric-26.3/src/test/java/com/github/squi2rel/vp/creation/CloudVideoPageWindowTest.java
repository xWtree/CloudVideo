package com.github.squi2rel.vp.creation;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CloudVideoPageWindowTest {
    private static List<Integer> items(int count) {
        return IntStream.range(0, count).boxed().toList();
    }

    @Test
    void incompleteRowDoesNotShiftAnAdjacentVideoPage() {
        var pages = new CloudVideoPageWindow<>(1, items(13), true, 4);
        assertEquals(4, pages.rows());
        assertEquals(0, pages.extend(2, items(16), true));
        assertEquals(4, pages.rowAt(13));
        assertEquals(0, pages.columnAt(13));
        assertEquals(1, pages.pageAt(3));
        assertEquals(2, pages.pageAt(4));
        pages.extend(3, items(15), true);
        assertEquals(-4, pages.extend(4, items(2), false));
        assertEquals(2, pages.first());
        assertEquals(4, pages.last());
        assertEquals(9, pages.rows());
        assertFalse(pages.hasNext());
        assertEquals(4, pages.extend(1, items(13), true));
        assertEquals(1, pages.first());
        assertEquals(3, pages.last());
        assertTrue(pages.hasNext());
        assertThrows(IllegalArgumentException.class, () -> pages.extend(5, items(10), true));
    }

    @Test
    void musicPagesRemainBoundedAndReversible() {
        var pages = new CloudVideoPageWindow<>(1, items(7), true, 1);
        for (int i = 2; i <= 30; i++) {
            pages.extend(i, items(7), true);
            assertTrue(pages.items().size() <= 21);
        }
        assertEquals(28, pages.first());
        assertEquals(7, pages.extend(27, items(7), true));
        assertEquals(27, pages.first());
        assertEquals(29, pages.last());
        assertEquals(29, pages.pageAt(20));
    }
}
