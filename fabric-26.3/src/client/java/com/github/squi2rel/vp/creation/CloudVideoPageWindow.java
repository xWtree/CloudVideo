package com.github.squi2rel.vp.creation;

import java.util.ArrayList;
import java.util.List;

/** 只保留相邻三页。每一页单独计算行数，避免不足四项的尾行导致上一页位置错乱。 */
final class CloudVideoPageWindow<T> {
    private record Slice<T>(int number, List<T> values, boolean more) {}

    private final int columns;
    private final ArrayList<Slice<T>> pages = new ArrayList<>(3);
    private List<T> items;

    CloudVideoPageWindow(int page, List<T> items, boolean more, int columns) {
        this.columns = columns;
        this.items = items;
        pages.add(new Slice<>(page, items, more));
    }

    List<T> items() { return items; }
    int first() { return pages.getFirst().number(); }
    int last() { return pages.getLast().number(); }
    boolean hasNext() { return pages.getLast().more(); }

    int rows() {
        int count = 0;
        for (var part : pages) count += rows(part.values());
        return count;
    }

    int pageAt(int row) {
        for (var part : pages) {
            row -= rows(part.values());
            if (row < 0) return part.number();
        }
        return last();
    }

    int startRow(int number) {
        int row = 0;
        for (var part : pages) {
            if (part.number() == number) return row;
            row += rows(part.values());
        }
        return -1;
    }

    int rowAt(int index) {
        int row = 0;
        for (var part : pages) {
            if (index < part.values().size()) return row + index / columns;
            index -= part.values().size();
            row += rows(part.values());
        }
        throw new IndexOutOfBoundsException(index);
    }

    int columnAt(int index) {
        for (var part : pages) {
            if (index < part.values().size()) return index % columns;
            index -= part.values().size();
        }
        throw new IndexOutOfBoundsException(index);
    }

    // 返回原有内容移动的行数，滚动位置按同一距离平移。
    int extend(int number, List<T> values, boolean more) {
        if (number < 1 || values.isEmpty() || number != first() - 1 && number != last() + 1)
            throw new IllegalArgumentException("Expected a nonempty adjacent page");
        var part = new Slice<>(number, List.copyOf(values), more);
        int shift = 0;
        if (number < first()) {
            pages.addFirst(part);
            shift = rows(values);
            if (pages.size() > 3) pages.removeLast();
        } else {
            pages.addLast(part);
            if (pages.size() > 3) shift = -rows(pages.removeFirst().values());
        }
        var merged = new ArrayList<T>();
        for (var page : pages) merged.addAll(page.values());
        items = List.copyOf(merged);
        return shift;
    }

    private int rows(List<T> values) {
        return Math.ceilDiv(values.size(), columns);
    }
}
