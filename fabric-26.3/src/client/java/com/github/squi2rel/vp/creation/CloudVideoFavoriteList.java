package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.creation.CloudVideoFavorites.Entry;
import com.github.squi2rel.vp.creation.CloudVideoFavorites.Filter;
import com.github.squi2rel.vp.provider.music.CloudMusicCatalog;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static com.github.squi2rel.vp.creation.CloudVideoScreen.tr;
import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

/** 收藏的筛选、滚动及可见封面单独维护，不改动原来的目录或播放队列。 */
final class CloudVideoFavoriteList {
    private static final int TOP = 165;
    private static final int ROW = 65;
    private static final int ROWS = 7;
    private final CloudVideoCovers covers = new CloudVideoCovers();
    private Filter filter = Filter.ALL;
    private String query = "";
    private List<Entry> matches = List.of();
    private int offset;
    private boolean dirty;
    private Entry removed;
    private CloudVideoButton enqueueAll;
    private final java.util.ArrayList<CloudVideoButton> actions = new java.util.ArrayList<>(ROWS);

    EditBox layout(CloudVideoScreen menu, CloudVideoFavorites store, int x, int w) {
        dirty = false;
        actions.clear();
        String term = query.strip().toLowerCase(Locale.ROOT);
        matches = store.entries().stream().filter(e -> e.matches(filter, term)).toList();
        offset = Math.clamp(offset, 0, Math.max(0, matches.size() - ROWS));
        int right = x + w;
        menu.button(x, 119, 72, 30, tr("favorites_all", "All"), false, filter == Filter.ALL, () -> choose(menu, Filter.ALL));
        menu.button(x + 80, 119, 72, 30, tr("favorites_video", "Videos"), false, filter == Filter.VIDEO, () -> choose(menu, Filter.VIDEO));
        menu.button(x + 160, 119, 72, 30, tr("favorites_music", "Music"), false, filter == Filter.MUSIC, () -> choose(menu, Filter.MUSIC));
        var search = menu.field(right - 356, 118, 318, query, tr("favorites_search", "Title, creator or link"), 192, value -> {
            if (query.equals(value)) return;
            query = value;
            offset = 0;
            dirty = true;
        });
        menu.button(right - 32, 118, 32, 32, tr("clear_search", "Clear"), false, false, () -> {
            query = "";
            offset = 0;
            menu.layout();
        }).iconOnly(Icon.CLOSE).active = !query.isEmpty();
        if (store.failed() && !store.ready()) {
            menu.button(x + w / 2 - 50, 330, 100, 32, tr("retry", "Retry"), false, false, () -> {
                store.load();
                menu.layout();
            });
        }
        enqueueAll = menu.button(right - 148, 72, 148, 30, tr("favorites_enqueue_all", "Queue all"),
                true, false, () -> menu.enqueueFavorites(matches));
        if (removed != null && !store.contains(removed.url())) {
            menu.button(right - 268, 72, 110, 30, tr("favorites_undo", "Undo removal"), false, false, () -> {
                if (!store.contains(removed.url())) menu.toggleFavorite(removed);
            }).active = store.ready();
        }
        var visible = matches.subList(offset, Math.min(matches.size(), offset + ROWS));
        covers.showImages(visible.stream().map(Entry::image).filter(Objects::nonNull).distinct().toList());
        for (int i = 0; i < visible.size(); i++) {
            Entry entry = visible.get(i);
            int y = TOP + ROW * i + 16;
            actions.add(menu.button(right - 217, y, 109, 32, tr("enqueue", "Add to queue"), false, false,
                    () -> menu.enqueueFavorites(List.of(entry))));
            menu.button(right - 99, y, 84, 32, tr("favorites_remove", "Remove"), false, false, () -> {
                if (store.contains(entry.url())) {
                    removed = entry;
                    menu.toggleFavorite(entry);
                }
            }).active = store.ready();
        }
        updateActions(menu);
        return search;
    }

    void updateActions(CloudVideoScreen menu) {
        boolean active = !dirty && !actions.isEmpty() && menu.canEnqueueFavorites();
        if (enqueueAll != null) enqueueAll.active = active;
        for (var action : actions) action.active = active;
    }

    boolean dirty() { return dirty; }

    private void choose(CloudVideoScreen menu, Filter next) {
        if (filter == next) return;
        filter = next;
        offset = 0;
        menu.layout();
    }

    boolean scroll(CloudVideoScreen menu, double y, double delta) {
        if (y < TOP || y >= TOP + ROW * ROWS) return false;
        int next = Math.clamp(offset - (int) Math.signum(delta), 0, Math.max(0, matches.size() - ROWS));
        if (offset == next) return false;
        offset = next;
        menu.layout();
        return true;
    }

    Component draw(GuiGraphicsExtractor g, Font font, CloudVideoFavorites store, int x, int w, int mx, int my) {
        int right = x + w;
        label(g, font, tr("favorites_count", "%s items", matches.size()), x + 127, 87, 176, MUTED);
        if (matches.isEmpty()) {
            Icon.BOOKMARK.draw(g, x + w / 2 - 16, 248, 32, ACCENT);
            var notice = !store.ready() && store.failed() ? tr("favorites_read_error", "Unable to open favorites")
                    : !store.ready() ? tr("favorites_loading", "Loading favorites…")
                    : store.entries().isEmpty() ? tr("favorites_empty", "Save a video or track to see it here")
                    : tr("favorites_no_results", "No results in this filter");
            var line = fit(font, notice, w - 30);
            g.text(font, line, x + (w - font.width(line)) / 2, 304, MUTED, false);
            return null;
        }
        int count = Math.min(matches.size() - offset, ROWS);
        card(g, x, TOP, w, count * ROW + 1, SIDEBAR);
        Component tooltip = null;
        for (int i = 0; i < count; i++) {
            var entry = matches.get(offset + i);
            int y = TOP + i * ROW;
            boolean hovered = mx >= x && mx < right && my >= y && my < y + ROW;
            if (i > 0) g.fill(x + 12, y, right - 12, y + 1, LINE);
            if (hovered) rounded(g, x + 4, y + 3, w - 11, ROW - 6, HOVER);
            boolean song = entry.music();
            var image = covers.texture(entry.image());
            if (image == null) {
                rounded(g, x + 12, y + 10, 80, 45, CARD);
                (song ? Icon.MUSIC : Icon.PLAY).draw(g, x + 42, y + 22, 20, ACCENT);
            } else if (song) poster(g, image, x + 29, y + 10, 45, 45);
            else videoThumbnail(g, image, x + 12, y + 10, 80, 45);
            int caption = w - 411;
            var title = Component.literal(entry.title());
            label(g, font, semibold(title), x + 107, y + 22, caption, TEXT);
            Component source = song ? CloudMusicCatalog.isKuGouLink(entry.url()) ? tr("kugou", "KuGou") : tr("netease", "NetEase")
                    : entry.url().contains("live.bilibili.com") ? tr("video_live", "Live") : tr("bilibili", "Bilibili");
            String meta = source.getString() + (entry.author().isBlank() ? "" : "   ·   " + entry.author());
            label(g, font, Component.literal(meta), x + 107, y + 44, caption, MUTED);
            label(g, font, Component.literal(entry.duration()), right - 286, y + 32, 62, MUTED);
            if (hovered && mx < right - 294) tooltip = clippedLabel(font, title, caption);
        }
        scrollbar(g, right - 7, TOP + 4, count * ROW - 8, matches.size(), count, offset);
        return tooltip;
    }

    void close() {
        enqueueAll = null;
        actions.clear();
        covers.close();
    }
}
