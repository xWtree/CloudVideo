package com.github.squi2rel.vp.creation;

import com.github.squi2rel.vp.ClientPacketHandler;
import com.github.squi2rel.vp.ClientPermissionCache;
import com.github.squi2rel.vp.VideoPlayerClient;
import com.github.squi2rel.vp.i18n.VpTexts;
import com.github.squi2rel.vp.permission.VideoPermissionAction;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Author;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Feed;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Episode;
import com.github.squi2rel.vp.provider.bilibili.BiliCatalogClient.Video;
import com.github.squi2rel.vp.provider.music.CloudMusicCatalog;
import com.github.squi2rel.vp.video.ClientVideoArea;
import com.github.squi2rel.vp.video.ClientVideoScreen;
import com.github.squi2rel.vp.video.MetaValue;
import com.github.squi2rel.vp.video.PlaybackMode;
import com.github.squi2rel.vp.video.PlaybackQueue;
import com.github.squi2rel.vp.video.ScreenMetadata;
import com.github.squi2rel.vp.ScreenRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.ArrayList;
import org.joml.Vector3f;

import static com.github.squi2rel.vp.creation.CloudVideoSkin.*;

public final class CloudVideoScreen extends Screen {
    private static final int DESIGN_WIDTH = 1024;
    private static final int DESIGN_HEIGHT = 684;
    private static final int GAP = 10;
    private static final int CONTROL = CloudVideoPanelGrid.CONTROL_HEIGHT;
    private static final int SIDEBAR_QUEUE_Y = 142;
    private static final int QUEUE_HEADER_Y = 112;
    private static final int QUEUE_MODE_WIDTH = 171;
    private static final int QUEUE_SKIP_WIDTH = 150;
    private static final int QUEUE_MENU_GAP = 8;
    private static final int QUEUE_MENU_ROW = 32;
    private static final int QUEUE_MENU_PADDING = 6;
    private static final PlaybackMode[] PLAYBACK_MODES = PlaybackMode.values();
    private static final int WATCH_GROUP_Y = 255;
    private static final int WATCH_ROW_HEIGHT = 33;
    private static final int WATCH_SCREENS_Y = WATCH_GROUP_Y + WATCH_ROW_HEIGHT;
    private static final int WATCH_GROUP_INSET = 30;
    private static final int WATCH_SCREEN_X = 20;
    private static final int WATCH_SCREEN_INSET = 30;
    private static final int EDIT_SCREENS_Y = 301;
    private static final int EDIT_SCREEN_ROWS = 7;
    private static final int DELETE_SCREEN_Y = 595;
    private static final int DELETE_AREA_Y = 634;
    private static final int HEADER_TOOL_WIDTH = 106;
    private static final int HEADER_CLOSE_INSET = 42;
    private static final int COVER_WIDTH = 438;
    private static final int FEATURE_TEXT_X = CloudVideoPanelGrid.CONTENT_X + COVER_WIDTH + 20;
    private static final int VIDEO_GRID_Y = 169;
    private static final int VIDEO_GRID_COLUMNS = 4;
    private static final int VIDEO_GRID_GAP = 10;
    private static final int VIDEO_GRID_STEP = CloudVideoGridTile.HEIGHT + VIDEO_GRID_GAP;
    private static final int LIST_INSET = 10;
    private static final int AUTHOR_STEP = 70;
    private static final int EPISODES_PER_PAGE = 12;
    private static final int CATALOG_TABS_X = 501;
    private static final int CATALOG_TAB_WIDTH = 82;
    private static final Feed[] FEEDS = Feed.values();
    private static final int HEADING_CENTER_Y = 137;
    private static final int EPISODE_ROW_Y = 448;
    private static final int EPISODE_ROW_HEIGHT = 43;
    private static final int EPISODE_GAP = 6;
    private static final int EPISODES_COLUMNS = 6;
    private static final int SEARCH_Y = 607;
    private static final int SEARCH_HEIGHT = 43;
    private static final int SEARCH_BUTTON_WIDTH = 74;
    private static final int MUSIC_SEARCH_Y = 169;
    private static final int MUSIC_FEATURE_Y = 226;
    private static final int MUSIC_LIST_Y = 382;
    private static final int MUSIC_NAV_Y = 327;
    private final VideoCreationEditor editor;
    private final Screen parent;
    private final CloudVideoPlaybackSettings playbackSettings = new CloudVideoPlaybackSettings();
    private final CloudVideoCovers covers = new CloudVideoCovers();
    private final CloudVideoFavoriteList favoriteList = new CloudVideoFavoriteList();
    private CloudVideoFavorites favorites;
    private Component favoriteChange;
    private String currentFavoriteUrl = "";
    private final CloudVideoMusicRecord musicRecord = new CloudVideoMusicRecord();
    private Tab tab;
    private Tab advancedReturnTab = Tab.BUILD;
    private ClientVideoScreen destination;
    private ClientVideoScreen displayedDestination;
    private ClientVideoScreen editing;
    private ClientVideoArea area;
    private DeletionTarget confirmingDeletion;
    private boolean deleting;
    private BiliCatalogClient.Call<BiliCatalogClient.Page> request;
    private BiliCatalogClient.Call<List<Episode>> episodeRequest;
    private List<Episode> episodes = List.of();
    private int episodeIndex;
    private int episodeOffset;
    private boolean bangumi;
    private boolean authorSearch;
    private Feed feed = Feed.RECOMMENDED;
    private BiliCatalogClient.PageSource pageSource = BiliCatalogClient.PageSource.STANDARD;
    private boolean music;
    private boolean kugou;
    private List<Author> authors = List.of();
    private Author openedAuthor;
    private AuthorReturnState authorReturnState;
    private List<Video> videos = List.of();
    private Video selected;
    private List<Component> featureTitle = List.of();
    private String query = "";
    private String searchText = "";
    private String draftName = "";
    private Component feedback = Component.empty();
    private Component catalogStatus = Component.empty();
    private Component episodeStatus = Component.empty();
    private boolean catalogFailed;
    private boolean episodesFailed;
    private boolean loadAttempted;
    private boolean hasNext;
    private boolean sending;
    private CloudVideoQueueBatch queueBatch;
    private boolean skipping;
    private boolean editingQueue;
    private int page = 1;
    private int requestedPage = 1;
    private final CloudVideoCatalogView catalog = new CloudVideoCatalogView();
    private CloudVideoPageWindow<Video> mediaPages;
    private CloudVideoPageWindow<Author> authorPages;
    private BiliCatalogClient.Call<BiliCatalogClient.Page> adjacent;
    private int adjacentPage;
    private double restoreScroll = -1;
    private int firstCover = -1;
    private int lastCover = -1;
    private CloudVideoButton previousPage;
    private CloudVideoButton nextPageButton;
    private int queueOffset;
    private int footerY;
    private int left, top, right, bottom, bodyX, bodyW, sidebarW;
    private static final int ADVANCED_TOP = 60;
    private static final int AREA_HEADING_Y = 97;
    private static final int AREA_FORM_Y = 124;
    private static final int AREA_FORM_HEIGHT = 492;
    private static final int AREA_FORM_WIDTH = 293;
    private static final int AREA_FORM_PADDING = 20;
    private static final int AREA_PREVIEW_GAP = 16;
    private CloudVideoAdvancedPanel advanced;
    private Screen editorTool;
    private float panelScale, panelX, panelY;
    private EditBox textField;
    private CloudVideoButton playButton;
    private CloudVideoButton queueButton;
    private CloudVideoButton skipButton;
    private CloudVideoButton modeMenuButton;
    private boolean modeMenuOpen;
    private final java.util.EnumMap<PlaybackMode, CloudVideoButton> modeButtons = new java.util.EnumMap<>(PlaybackMode.class);
    private ClientVideoScreen pendingModeScreen;
    private CloudVideoButton followingButton;
    private CloudVideoGeometryPreview geometry;
    private int editScreenOffset;
    private int watchOffset;
    private long watchRosterRevision = -1;
    private long editRosterRevision = -1;
    private List<WatchRow> watchRows = List.of();
    private boolean areaMode;
    private VideoCreationEditor.ScreenMode screenMode = VideoCreationEditor.ScreenMode.RECTANGLE;

    CloudVideoScreen(VideoCreationEditor editor, ClientVideoScreen current) {
        this(editor, current, null, false);
    }

    private CloudVideoScreen(VideoCreationEditor editor, ClientVideoScreen current, Screen parent, boolean settings) {
        super(Component.literal("CloudVideo"));
        this.editor = editor;
        this.parent = parent;
        tab = settings ? Tab.SETTINGS : editor.selecting() ? Tab.BUILD : Tab.VIDEO;
        displayedDestination = current;
        destination = current == null ? null : current.getScreen();
        if (editor.selecting()) {
            area = VideoPlayerClient.areas.get(editor.draft().areaName);
            editing = area == null ? null : area.getScreen(editor.draft().name);
            draftName = editor.draft().name;
            areaMode = editor.draft().operation == VideoCreationEditor.Operation.CREATE_AREA;
            screenMode = editor.draft().screenMode;
        } else if (destination != null && isEditableArea((ClientVideoArea) destination.area)) {
            area = (ClientVideoArea) destination.area;
            editing = destination;
            draftName = editing.name;
        }
    }

    @Override
    protected void init() {
        panelScale = Math.min((width - 12f) / DESIGN_WIDTH, (height - 12f) / DESIGN_HEIGHT);
        panelScale = Math.max(0.01f, panelScale);
        panelX = (width - DESIGN_WIDTH * panelScale) / 2f;
        panelY = (height - DESIGN_HEIGHT * panelScale) / 2f;
        var configDir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
        favorites = CloudVideoFavorites.forAccount(configDir.resolve("cloudvideo/favorites")
                .resolve(minecraft.getUser().getProfileId() + ".json"));
        CloudVideoDependencies.checkOnFirstOpen();
        layout();
        if (tab == Tab.VIDEO && !loadAttempted && (!authorSearch || !query.isBlank())) fetch(requestedPage);
    }

    void layout() {
        if (tab != Tab.VIDEO || !music && selected != null) pauseCatalog();
        catalog.clear();
        previousPage = null;
        nextPageButton = null;
        firstCover = lastCover = -1;
        if (queueBatch != null) queueBatch.checkCurrent();
        if (tab != Tab.FAVORITES) favoriteList.close();
        if (tab != Tab.VIDEO) covers.close();
        if (tab != Tab.BUILD) confirmingDeletion = null;
        if (tab != Tab.VIDEO || !music) musicRecord.close();
        if (tab != Tab.SETTINGS) playbackSettings.flush();
        if (tab != Tab.ADVANCED && editorTool != null) editorTool.onClose();
        clearWidgets();
        textField = null;
        playButton = null;
        queueButton = null;
        skipButton = null;
        modeMenuButton = null;
        modeButtons.clear();
        if (tab != Tab.QUEUE) modeMenuOpen = false;
        followingButton = null;
        left = 1;
        right = DESIGN_WIDTH - 1;
        top = 1;
        bottom = DESIGN_HEIGHT - 1;
        sidebarW = CloudVideoPanelGrid.SIDEBAR_WIDTH;
        bodyX = CloudVideoPanelGrid.CONTENT_X;
        bodyW = DESIGN_WIDTH - bodyX - CloudVideoPanelGrid.RIGHT_INSET;

        int closeX = right - HEADER_CLOSE_INSET;
        int settingsX = closeX - 10 - HEADER_TOOL_WIDTH;
        nav(Tab.BUILD, tr("build", "Edit"), settingsX - 5 - HEADER_TOOL_WIDTH, 15, HEADER_TOOL_WIDTH,
                tab == Tab.BUILD || tab == Tab.ADVANCED && advancedReturnTab == Tab.BUILD).leadingIcon(Icon.EDIT);
        nav(Tab.SETTINGS, tr("settings", "Settings"), settingsX, 15, HEADER_TOOL_WIDTH,
                tab == Tab.SETTINGS).leadingIcon(Icon.SETTINGS);
        button(closeX, 15, 28, 28, VpTexts.tr("button.videoplayer.close", "Close"), false, false, () -> {
            if (editor.selecting() && !sending) editor.clearSelection();
            onClose();
        })
                .iconOnly(Icon.CLOSE);
        if (tab == Tab.ADVANCED) {
            footerY = bottom;
            advancedContent().init(DESIGN_WIDTH, DESIGN_HEIGHT - ADVANCED_TOP);
            return;
        }
        if (usesWatchSelection()) refreshWatchSelection();
        layoutPlaybackNav();
        if (watchTab()) layoutWatchSidebar();
        switch (tab) {
            case VIDEO -> {
                if (music) layoutMusic();
                else layoutVideo();
            }
            case FAVORITES -> {
                footerY = 636;
                textField = favoriteList.layout(this, favorites, bodyX, bodyW);
            }
            case QUEUE -> layoutQueue();
            case BUILD -> layoutBuild();
            case ADVANCED -> {}
            case SETTINGS -> {
                footerY = bottom - 23;
                playbackSettings.layoutNavigation(this, left + GAP, sidebarW - 2 * GAP);
                playbackSettings.layout(this, bodyX, bodyW);
            }
        }
    }

    private boolean watchTab() {
        return tab == Tab.VIDEO || tab == Tab.QUEUE || tab == Tab.FAVORITES;
    }

    private boolean usesWatchSelection() {
        return watchTab()
                || tab == Tab.SETTINGS && playbackSettings.adjustmentsOpen();
    }

    private CloudVideoButton nav(Tab target, Component title, int x, int y, int width, boolean selected) {
        return button(x, y, width, CONTROL - 2, title, false, selected, () -> {
            if (target == Tab.BUILD && tab != Tab.BUILD) editScreenOffset = 0;
            tab = target;
            feedback = Component.empty();
            layout();
            if (target == Tab.VIDEO && !loadAttempted && (!authorSearch || !query.isBlank())) fetch(1);
        });
    }

    private void layoutPlaybackNav() {
        int x = left + GAP;
        int width = sidebarW - 2 * GAP;
        button(x, 72, width, 30, tr("video_playback", "Video playback"), false, tab == Tab.VIDEO && !music,
                () -> showSource(false)).leadingIcon(Icon.PLAY);
        button(x, 107, width, 30, tr("music_playback", "Music playback"), false, tab == Tab.VIDEO && music,
                () -> showSource(true)).leadingIcon(Icon.MUSIC);
        nav(Tab.QUEUE, tr("queue", "Queue"), x, SIDEBAR_QUEUE_Y, width, tab == Tab.QUEUE).leadingIcon(Icon.QUEUE);
        if (watchTab()) nav(Tab.FAVORITES, tr("favorites", "My favorites"), x, SIDEBAR_QUEUE_Y + 35, width,
                tab == Tab.FAVORITES).leadingIcon(Icon.BOOKMARK);
    }

    private void refreshWatchSelection() {
        long currentRevision = ClientPacketHandler.watchRosterRevision();
        boolean firstRoster = watchRosterRevision == -1;
        if (watchRosterRevision != currentRevision) {
            watchRows = screenRoster();
            watchRosterRevision = currentRevision;
        }
        ClientVideoScreen previous = displayedDestination;
        if (displayedDestination == null || !isWatchScreen(displayedDestination)) {
            displayedDestination = watchRows.stream().filter(WatchRow::playable).map(WatchRow::screen).findFirst().orElse(null);
        }
        ClientVideoScreen target = displayedDestination == null ? null : displayedDestination.getScreen();
        if (destination != target) {
            modeMenuOpen = false;
            queueOffset = 0;
            feedback = Component.empty();
        }
        destination = target;
        if (queueBatch != null) queueBatch.checkCurrent();
        if ((firstRoster || previous != displayedDestination) && displayedDestination != null) {
            for (int i = 0; i < watchRows.size(); i++) {
                if (watchRows.get(i).screen() == displayedDestination) {
                    watchOffset = Math.max(1, i - sidebarRows() + 1);
                    break;
                }
            }
        }
    }

    private void layoutWatchSidebar() {
        if (watchRows.isEmpty()) {
            watchOffset = 0;
            return;
        }
        int rows = sidebarRows();
        // 第一行固定显示当前观影区，其余行随列表滚动。
        watchOffset = Math.clamp(watchOffset, 1, Math.max(1, watchRows.size() - rows));
        int screenWidth = sidebarW - WATCH_SCREEN_X - GAP;
        for (int i = watchOffset; i < Math.min(watchRows.size(), watchOffset + rows); i++) {
            WatchRow row = watchRows.get(i);
            int rowY = WATCH_SCREENS_Y + (i - watchOffset) * WATCH_ROW_HEIGHT;
            ClientVideoScreen screen = row.screen();
            if (row.heading()) {
                addRenderableOnly((graphics, mouseX, mouseY, delta) ->
                        drawWatchGroup(graphics, row.areaTitle(), rowY, false));
                continue;
            }
            boolean selected = screen == displayedDestination;
            var screenButton = button(WATCH_SCREEN_X, rowY, screenWidth, WATCH_ROW_HEIGHT - 3, row.title(), false, selected, () -> {
                if (displayedDestination == screen) return;
                displayedDestination = screen;
                layout();
            });
            screenButton.leftAlign(WATCH_SCREEN_INSET);
            screenButton.active = row.playable();
            addRenderableOnly((graphics, mouseX, mouseY, delta) -> {
                if (selected) rounded(graphics, WATCH_SCREEN_X, rowY + 8, 3, 14, ACCENT);
                Icon.SCREEN.draw(graphics, WATCH_SCREEN_X + 9, rowY + 6, 18, selected ? ACCENT : row.playable() ? MUTED : DISABLED);
            });
        }
    }

    private int sidebarRows() {
        return Math.max(1, (bottom - WATCH_SCREENS_Y - 10) / WATCH_ROW_HEIGHT);
    }

    private void layoutVideo() {
        footerY = 594;
        layoutSearchBar(SEARCH_Y);
        if (selected != null) {
            layoutVideoDetail();
            return;
        }
        if (openedAuthor != null || authorReturnState != null) {
            button(bodyX, HEADING_CENTER_Y - 15, 78, 30, tr("back_short", "Back"), false, false, this::closeAuthor)
                    .leadingIcon(Icon.PREVIOUS);
            if (openedAuthor != null) {
                button(bodyX + bodyW - 330, HEADING_CENTER_Y - 15, 115, 30,
                        tr("author_site", "Open Bilibili"), false, false, () ->
                                net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(this,
                                        java.net.URI.create("https://space.bilibili.com/" + openedAuthor.id())));
                button(bodyX + bodyW - 207, HEADING_CENTER_Y - 15, 127, 30,
                        tr("creator_copy", "Copy profile link"), false, false, () -> {
                            minecraft.keyboardHandler.setClipboard("https://space.bilibili.com/" + openedAuthor.id());
                            feedback = tr("link_copied", "Link copied");
                        });
            }
        } else {
            layoutCatalogTabs();
        }
        boolean creators = authorSearch && openedAuthor == null;
        if (catalogFailed && (!videos.isEmpty() || !authors.isEmpty())) {
            button(bodyX + bodyW - 92, 64, 92, 27, tr("retry", "Retry"), false, false,
                    () -> fetch(requestedPage));
        }
        if (creators && !authors.isEmpty()) {
            layoutAuthors();
            return;
        }
        if (videos.isEmpty()) {
            covers.showImages(List.of());
            if (catalogFailed) {
                button(bodyX + bodyW - 114, VIDEO_GRID_Y + 19, 98, CONTROL, tr("retry", "Retry"),
                        false, false, () -> fetch(requestedPage));
            }
            if (page > 1 || hasNext) catalogArrows();
            return;
        }

        ensureMediaPages();
        catalog.configure(bodyX, bodyW, VIDEO_GRID_Y, footerY - LIST_INSET,
                mediaPages.rows(), VIDEO_GRID_STEP, VIDEO_GRID_GAP, 72);
        int available = bodyW - LIST_INSET;
        for (int i = 0; i < videos.size(); i++) {
            Video video = videos.get(i);
            int column = mediaPages.columnAt(i);
            int x = CloudVideoPanelGrid.columnX(bodyX, available, VIDEO_GRID_COLUMNS, column);
            int width = CloudVideoPanelGrid.columnWidth(available, VIDEO_GRID_COLUMNS, column);
            addCatalogItem(new CloudVideoGridTile(x, mediaPages.rowAt(i) * VIDEO_GRID_STEP, width, video, covers,
                    () -> openVideoDetails(video)));
        }
        catalogArrows();
        updateVisibleCovers();
    }

    private void addCatalogItem(CloudVideoListItem item) {
        item.active = request == null;
        catalog.add(item);
        addWidget(item);
    }

    private void ensureMediaPages() {
        if (mediaPages == null || mediaPages.items() != videos) {
            mediaPages = new CloudVideoPageWindow<>(page, videos, hasNext, music ? 1 : VIDEO_GRID_COLUMNS);
            catalog.reset();
        }
    }

    // 预取上下各一行，仅在可见范围发生变化时更新纹理。
    private void updateVisibleCovers() {
        if (music || selected != null) return;
        boolean creators = authorSearch && openedAuthor == null;
        if (creators ? authors.isEmpty() || authorPages == null : videos.isEmpty() || mediaPages == null) return;
        int first = Math.max(0, catalog.firstRow() - 1);
        int last = catalog.lastRow() + 1;
        if (first == firstCover && last == lastCover) return;
        firstCover = first;
        lastCover = last;
        if (creators) {
            int end = Math.min(authors.size(), last + 1);
            covers.showImages(authors.subList(Math.min(first, end), end).stream()
                    .map(Author::avatar).filter(java.util.Objects::nonNull).toList());
        } else {
            int start = 0;
            while (start < videos.size() && mediaPages.rowAt(start) < first) start++;
            int end = start;
            while (end < videos.size() && mediaPages.rowAt(end) <= last) end++;
            covers.show(videos.subList(start, end), null, 0);
        }
    }

    private void closeVideoDetail() {
        selectVideo(null);
        feedback = Component.empty();
        layout();
    }

    private void layoutVideoDetail() {
        button(bodyX, HEADING_CENTER_Y - 15, 114, 30, tr("back_to_results", "Back to list"),
                false, false, this::closeVideoDetail).leadingIcon(Icon.PREVIOUS);
        int detailX = FEATURE_TEXT_X;
        int actionY = 360;
        playButton = button(detailX, actionY, 102, CONTROL, tr("play_now", "Play"), true, false,
                () -> submitPlayback(false));
        queueButton = button(detailX + 112, actionY, 142, CONTROL, tr("enqueue", "Add to queue"),
                false, false, () -> submitPlayback(true));
        if (openedAuthor == null && (!selected.authorId().isBlank() || !selected.author().isBlank())) {
            Component authorAction = selected.authorId().isBlank() ? tr("creator_search", "Find creator")
                    : tr("creator_home", "Creator");
            button(detailX, 289, 112, 30, authorAction, false, false, this::openSelectedAuthor);
        }
        if (selected.season().isEmpty() || !episodes.isEmpty()) {
            favoriteButton(bodyX + bodyW - 234, HEADING_CENTER_Y - 15, 116, selectedFavorite(), episodeRequest == null);
            button(bodyX + bodyW - 108, HEADING_CENTER_Y - 15, 108, 30, tr("share_link", "Copy link"), false, false, () -> {
                minecraft.keyboardHandler.setClipboard(selectedUrl());
                feedback = tr("link_copied", "Link copied");
            });
        }
        if (selected.supportsEpisodeLookup()) {
            if (episodeRequest == null && episodes.isEmpty() && !episodesFailed && episodeStatus.getString().isBlank()) {
                loadEpisodes();
            }
            if (episodesFailed || episodes.size() > 1) layoutEpisodePicker();
        }
        updatePlayButton();
        float pixelsPerUnit = panelScale * minecraft.getWindow().getWidth() / width;
        int index = Math.max(0, videos.indexOf(selected));
        covers.show(videos.subList(Math.max(0, index - VIDEO_GRID_COLUMNS),
                Math.min(videos.size(), index + VIDEO_GRID_COLUMNS + 1)), selected, Math.round(COVER_WIDTH * pixelsPerUnit));
    }

    private CloudVideoFavorites.Entry selectedFavorite() {
        String title = selected.title();
        if (episodes.size() > 1) {
            var part = episodes.get(episodeIndex);
            title += "  ·  P" + part.number();
            if (!part.title().isBlank() && !part.title().equals(selected.title())) title += "  " + part.title();
        }
        String cover = selected.cover() == null ? "" : selected.cover().toString();
        return new CloudVideoFavorites.Entry(selectedUrl(), title, selected.author(), cover, selected.duration());
    }

    private CloudVideoFavorites.Entry currentFavorite() {
        if (destination == null || destination.infos.isEmpty() || destination.isIdlePlaying()) return null;
        var info = destination.currentPlaybackInfo();
        if (info == null || !info.name().equals(destination.infos.peek().name())) return null;
        String url = CloudVideoFavorites.canonical(info.rawPath());
        if (url.isBlank()) url = CloudVideoFavorites.canonical(info.path());
        return url.isBlank() ? null : new CloudVideoFavorites.Entry(url, info.name(), "", "", "");
    }

    private void favoriteButton(int x, int y, int width, CloudVideoFavorites.Entry item, boolean enabled) {
        boolean saved = favorites.contains(item.url());
        var caption = saved ? tr("favorite_saved", "Saved") : tr("favorite_save", "Save");
        var control = button(x, y, width, 30, caption, false, saved, () -> toggleFavorite(item));
        control.leadingIcon(Icon.BOOKMARK);
        control.active = favorites.ready() && enabled && !item.url().isEmpty();
    }

    void toggleFavorite(CloudVideoFavorites.Entry entry) {
        if (!favorites.ready()) return;
        boolean remove = favorites.contains(entry.url());
        if (!favorites.toggle(entry)) {
            feedback = tr("favorites_limit", "Favorites limit reached (%s)", CloudVideoFavorites.LIMIT);
            return;
        }
        favoriteChange = remove ? tr("favorites_removed", "Removed from favorites") : tr("favorites_added", "Added to favorites");
        layout();
    }

    boolean canEnqueueFavorites() {
        return !sending && favorites.ready() && hasPlaybackTarget() && destination.infos.size() < PlaybackQueue.MAX_ITEMS;
    }

    void enqueueFavorites(List<CloudVideoFavorites.Entry> items) {
        if (tab != Tab.FAVORITES || items.isEmpty() || !canEnqueueFavorites() || favoriteList.dirty()) return;
        enqueueBatch(items.stream().map(CloudVideoFavorites.Entry::url).toList());
    }

    private void enqueueBatch(List<String> urls) {
        if (sending || urls.isEmpty() || !hasPlaybackTarget()) return;
        var target = destination;
        var display = displayedDestination;
        var origin = tab;
        var video = selected;
        int firstEpisode = episodeIndex;
        sending = true;
        queueBatch = new CloudVideoQueueBatch(target, urls,
                () -> minecraft.gui.screen() == this && tab == origin
                        && displayedDestination == display && destination == target && display.getScreen() == target
                        && (origin != Tab.VIDEO || !music && selected == video && firstEpisode == episodeIndex)
                        && hasPlaybackTarget(),
                message -> feedback = message,
                () -> {
                    sending = false;
                    queueBatch = null;
                    if (minecraft.gui.screen() != this) return;
                    if (tab == Tab.FAVORITES) favoriteList.updateActions(this);
                    if (tab == Tab.VIDEO && playButton != null && queueButton != null) updatePlayButton();
                });
        if (origin == Tab.FAVORITES) favoriteList.updateActions(this);
        if (origin == Tab.VIDEO) updatePlayButton();
        queueBatch.submitNext();
    }

    private String selectedUrl() {
        return episodes.isEmpty() ? selected.url() : episodes.get(episodeIndex).url();
    }

    private void layoutCatalogTabs() {
        int y = HEADING_CENTER_Y - 15;
        for (int index = 0; index < FEEDS.length; index++) {
            Feed choice = FEEDS[index];
            button(CATALOG_TABS_X + 4 + 86 * index, y, CATALOG_TAB_WIDTH, 30, feedLabel(choice), false,
                    !authorSearch && choice == feed, () -> {
                        if (choice == feed && !authorSearch && query.isBlank() && !catalogFailed
                                && pageSource == BiliCatalogClient.PageSource.STANDARD) return;
                        feed = choice;
                        openCatalog(choice == Feed.ANIMATION);
                    });
        }
    }

    private void layoutMusic() {
        musicRecord.update(destination, selected);
        footerY = 620;
        int sourceY = HEADING_CENTER_Y - 15;
        int sourceX = bodyX + bodyW - 254;
        button(sourceX + 4, sourceY, 120, 30, tr("netease", "NetEase Music"), false, !kugou, () -> selectMusic(false));
        button(sourceX + 129, sourceY, 120, 30, tr("kugou", "KuGou Music"), false, kugou, () -> selectMusic(true));
        layoutSearchBar(MUSIC_SEARCH_Y);
        if (!query.isBlank()) {
            button(bodyX + bodyW - 183, MUSIC_NAV_Y, 111, 28, tr("music_back_to_chart", "Back to chart"),
                    false, false, () -> openCatalog(false));
        }
        if (page > 1 || hasNext || mediaPages != null && mediaPages.last() > 1) {
            layoutPageButtons(bodyX + bodyW - 59, MUSIC_NAV_Y);
        }
        if (catalogFailed) {
            button(bodyX + bodyW - 114, MUSIC_FEATURE_Y + 31, 98, CONTROL, tr("retry", "Retry"), false, false, () -> fetch(requestedPage));
        }
        if (request != null || catalogFailed) return;
        if (selected != null && !selected.author().isBlank()) {
            button(bodyX + bodyW - 306, MUSIC_NAV_Y, 110, 28, tr("artist_tracks", "Search artist"),
                    false, false, () -> openCatalog(false, false, selected.author()));
        }
        ensureMediaPages();
        catalog.configure(bodyX, bodyW, MUSIC_LIST_Y, footerY - LIST_INSET, mediaPages.rows(),
                CloudVideoTrackRow.HEIGHT, 2, CloudVideoTrackRow.HEIGHT);
        for (int i = 0; i < videos.size(); i++) {
            Video track = videos.get(i);
            int rowY = i * CloudVideoTrackRow.HEIGHT;
            addCatalogItem(new CloudVideoTrackRow(bodyX, rowY, bodyW - LIST_INSET, track, track.equals(selected), () -> {
                catalog.stop();
                selectVideo(track);
                feedback = Component.empty();
                layout();
            }));
        }
        if (selected == null) return;
        int right = bodyX + bodyW;
        favoriteButton(right - 346, MUSIC_FEATURE_Y + 31, 110, selectedFavorite(), true);
        playButton = button(right - 226, MUSIC_FEATURE_Y + 31, 83, CONTROL, tr("play_now", "Play"), true, false, () -> submitPlayback(false));
        queueButton = button(right - 133, MUSIC_FEATURE_Y + 31, 114, CONTROL, tr("enqueue", "Add to queue"), false, false, () -> submitPlayback(true));
        updatePlayButton();
    }

    private Component feedLabel(Feed choice) {
        return switch (choice) {
            case LIVE -> tr("feed_live", "Live");
            case POPULAR -> tr("feed_popular", "Popular");
            case RECOMMENDED -> tr("feed_recommended", "For you");
            case ANIMATION -> tr("feed_animation", "Animation");
            case FILM -> tr("feed_film", "Film & TV");
        };
    }

    private void showSource(boolean songs) {
        if (music == songs) {
            tab = Tab.VIDEO;
            layout();
            if (!loadAttempted && (!authorSearch || !query.isBlank())) fetch(1);
            return;
        }
        music = songs;
        if (music) covers.show(List.of(), null, 0);
        openCatalog(!music && feed == Feed.ANIMATION);
    }

    private void selectMusic(boolean kuGou) {
        if (kugou == kuGou) return;
        kugou = kuGou;
        String previousSearch = searchText.strip();
        openCatalog(false, false, CloudMusicCatalog.isMusicLink(previousSearch) ? "" : previousSearch);
    }

    private void catalogArrows() {
        layoutPageButtons(940, HEADING_CENTER_Y - 15);
    }

    private void layoutPageButtons(int x, int y) {
        previousPage = pageButton(x, y, 26, -1, () -> fetch(page - 1));
        nextPageButton = pageButton(x + 33, y, 26, 1, () -> fetch(page + 1));
        updateArrows();
    }

    private void updateArrows() {
        if (previousPage == null) return;
        previousPage.active = page > 1 && request == null;
        nextPageButton.active = hasNext && request == null;
    }

    private void layoutAuthors() {
        if (authorPages == null || authorPages.items() != authors) {
            authorPages = new CloudVideoPageWindow<>(page, authors, hasNext, 1);
            catalog.reset();
        }
        catalog.configure(bodyX, bodyW, VIDEO_GRID_Y, footerY - LIST_INSET,
                authorPages.rows(), AUTHOR_STEP, 9, AUTHOR_STEP);
        for (int i = 0; i < authors.size(); i++) {
            Author author = authors.get(i);
            addCatalogItem(new CloudVideoAuthorButton(bodyX, i * AUTHOR_STEP, bodyW - LIST_INSET, author, covers,
                    () -> openAuthor(author)));
        }
        catalogArrows();
        updateVisibleCovers();
    }

    private void openAuthors() {
        String previousSearch = searchText.strip();
        openCatalog(false, true);
        if (!previousSearch.isBlank() && !BiliCatalogClient.isVideoLookup(previousSearch)) {
            searchText = previousSearch;
            search();
        }
    }

    private void openAuthor(Author author) {
        if (request != null) return;
        // 保存进入作者页前的列表和选集，返回时避免重新请求或丢失滚动位置。
        if (authorReturnState == null) {
            authorReturnState = new AuthorReturnState(authorSearch, authors, videos, selected, episodes,
                    episodeIndex, episodeOffset, query, searchText, page, catalog.position(), hasNext, pageSource, mediaPages, authorPages);
        }
        selectVideo(null);
        authorSearch = author.id().isBlank();
        openedAuthor = authorSearch ? null : author;
        query = authorSearch ? author.name() : "";
        searchText = query;
        authors = List.of();
        videos = authorSearch ? List.of() : author.posts();
        resetCatalog();
        page = 1;
        hasNext = false;
        fetch(1);
    }

    private void openSelectedAuthor() {
        if (selected == null) return;
        var name = selected.author().isBlank() ? "UID " + selected.authorId() : selected.author();
        var matching = videos.stream()
                .filter(video -> !selected.authorId().isBlank() && selected.authorId().equals(video.authorId()))
                .toList();
        openAuthor(new Author(selected.authorId(), name, null, matching));
    }

    private void closeAuthor() {
        cancelCatalogRequest();
        var state = authorReturnState;
        authorReturnState = null;
        openedAuthor = null;
        if (state == null) {
            openCatalog(feed == Feed.ANIMATION);
            return;
        }
        authorSearch = state.authorSearch();
        authors = state.authors();
        videos = state.videos();
        selectVideo(state.selected());
        episodes = state.episodes();
        episodeIndex = state.episodeIndex();
        episodeOffset = state.episodeOffset();
        query = state.query();
        searchText = state.searchText();
        page = requestedPage = state.page();
        mediaPages = state.mediaPages();
        authorPages = state.authorPages();
        restoreScroll = state.position();
        hasNext = state.hasNext();
        pageSource = state.pageSource();
        catalogFailed = false;
        feedback = Component.empty();
        catalogStatus = sourceNotice();
        layout();
    }

    private CloudVideoPageWindow<?> currentPages() {
        return authorSearch && openedAuthor == null ? authorPages : mediaPages;
    }

    private void resetCatalog() {
        pauseCatalog();
        mediaPages = null;
        authorPages = null;
        restoreScroll = -1;
        catalog.reset();
    }

    private void pauseCatalog() {
        catalog.stop();
        cancelAdjacent();
    }

    private void cancelAdjacent() {
        var old = adjacent;
        adjacent = null;
        if (old != null) old.cancel();
    }

    private boolean scrollCatalog(double amount) {
        var pages = currentPages();
        if (request != null || pages == null) return false;
        int direction = amount < 0 ? 1 : -1;
        boolean canExtend = direction > 0 ? pages.hasNext() : pages.first() > 1;
        boolean changed = catalog.wheel(amount, canExtend);
        if (adjacent != null && (adjacentPage > pages.last()) != (direction > 0)) cancelAdjacent();
        if (canExtend && catalog.nearEdge(direction)) requestAdjacent(direction);
        return changed;
    }

    private void requestAdjacent(int direction) {
        var pages = currentPages();
        if (pages == null || request != null || adjacent != null) return;
        int number = direction > 0 ? pages.last() + 1 : pages.first() - 1;
        if (number < 1 || direction > 0 && !pages.hasNext()) return;
        adjacentPage = number;
        var call = catalogRequest(number);
        adjacent = call;
        call.result().whenComplete((result, error) -> minecraft.execute(() -> {
            if (adjacent != call) return;
            adjacent = null;
            if (minecraft.gui.screen() != this || tab != Tab.VIDEO || currentPages() != pages) return;
            boolean creators = authorSearch && openedAuthor == null;
            if (error != null || result == null || (creators ? result.authors().isEmpty() : result.videos().isEmpty())) {
                catalog.clearPending();
                feedback = error == null ? tr("catalog_end", "No more results") : tr("catalog_retry", "Scroll again to retry");
                return;
            }
            int shift;
            if (creators) {
                shift = authorPages.extend(number, result.authors(), result.hasNext());
                authors = authorPages.items();
            } else {
                shift = mediaPages.extend(number, result.videos(), result.hasNext());
                videos = mediaPages.items();
            }
            if (result.source() != BiliCatalogClient.PageSource.STANDARD) pageSource = result.source();
            catalog.extend(pages.rows(), music ? 2 : creators ? 9 : VIDEO_GRID_GAP, shift);
            feedback = Component.empty();
            catalogStatus = sourceNotice();
            int cursor = textField != null && textField.isFocused() ? textField.getCursorPosition() : -1;
            layout();
            if (cursor >= 0 && textField != null) {
                setInitialFocus(textField);
                textField.setCursorPosition(cursor);
                textField.setHighlightPos(cursor);
            }
        }));
    }

    private void advanceCatalog() {
        var pages = currentPages();
        if (pages == null || request != null || !music && selected != null) return;
        if (restoreScroll >= 0) {
            catalog.jump(restoreScroll);
            restoreScroll = -1;
        }
        catalog.advance();
        int visiblePage = catalog.atEnd() ? pages.last() : pages.pageAt(catalog.centerRow());
        boolean more = visiblePage < pages.last() || pages.hasNext();
        if (page != visiblePage || more != hasNext) {
            page = visiblePage;
            hasNext = more;
            updateArrows();
        }
        updateVisibleCovers();
    }

    private void cancelCatalogRequest() {
        var old = request;
        request = null;
        if (old != null) old.cancel();
    }

    private void openCatalog(boolean seasons) {
        openCatalog(seasons, false);
    }

    private void openCatalog(boolean seasons, boolean creators) {
        openCatalog(seasons, creators, "");
    }

    private void openCatalog(boolean seasons, boolean creators, String initialQuery) {
        cancelEpisodes();
        authorReturnState = null;
        tab = Tab.VIDEO;
        pageSource = BiliCatalogClient.PageSource.STANDARD;
        bangumi = seasons;
        authorSearch = creators;
        openedAuthor = null;
        authors = List.of();
        query = initialQuery;
        searchText = initialQuery;
        selectVideo(null);
        videos = List.of();
        resetCatalog();
        page = 1;
        hasNext = false;
        cancelCatalogRequest();
        loadAttempted = creators;
        feedback = Component.empty();
        catalogFailed = false;
        catalogStatus = creators ? searchHint() : Component.empty();
        if (creators) {
            layout();
            setInitialFocus(textField);
        } else fetch(1);
    }

    private void selectVideo(Video video) {
        cancelEpisodes();
        selected = video;
        featureTitle = video == null || music ? List.of() : wrap(font, semibold(Component.literal(video.title())), 252, 2);
        episodesFailed = false;
        episodeStatus = Component.empty();
        episodes = List.of();
        episodeIndex = 0;
        episodeOffset = 0;
    }

    private void openVideoDetails(Video video) {
        if (request != null) return;
        feedback = Component.empty();
        selectVideo(video);
        layout();
    }

    private void cancelEpisodes() {
        if (episodeRequest != null) {
            var previous = episodeRequest;
            episodeRequest = null;
            previous.cancel();
            episodeStatus = Component.empty();
        }
    }

    private void loadEpisodes() {
        var call = BiliCatalogClient.episodes(selected);
        episodeRequest = call;
        episodesFailed = false;
        episodeStatus = tr("episode_loading", "Loading episodes…");
        call.result().whenComplete((result, error) -> minecraft.execute(() -> {
            if (episodeRequest != call || minecraft.gui.screen() != this) return;
            episodeRequest = null;
            if (error == null) {
                episodes = result;
                String target = selected.episodeId().isBlank() ? Integer.toString(selected.part()) : selected.episodeId();
                for (int i = 0; i < episodes.size(); i++) {
                    if (episodes.get(i).id().equals(target)) {
                        episodeIndex = i;
                        episodeOffset = i / EPISODES_PER_PAGE * EPISODES_PER_PAGE;
                        break;
                    }
                }
            }
            episodesFailed = error != null;
            episodeStatus = episodesFailed ? tr("episode_error", "Could not load the episodes. Try again.")
                    : episodes.isEmpty() ? tr("episode_empty", "No playable episodes found") : Component.empty();
            layout();
        }));
    }

    private void layoutEpisodePicker() {
        if (episodesFailed) {
            button(bodyX, EPISODE_ROW_Y, 98, CONTROL, tr("retry", "Retry"), false, false, () -> {
                loadEpisodes();
                layout();
            });
            return;
        }
        int columnWidth = (bodyW - (EPISODES_COLUMNS - 1) * EPISODE_GAP) / EPISODES_COLUMNS;
        for (int i = episodeOffset; i < Math.min(episodes.size(), episodeOffset + EPISODES_PER_PAGE); i++) {
            int index = i;
            int slot = i - episodeOffset;
            Episode episode = episodes.get(i);
            int x = bodyX + (slot % EPISODES_COLUMNS) * (columnWidth + EPISODE_GAP);
            int y = EPISODE_ROW_Y + (slot / EPISODES_COLUMNS) * (EPISODE_ROW_HEIGHT + EPISODE_GAP);
            addRenderableWidget(new CloudVideoEpisodeButton(x, y, columnWidth, EPISODE_ROW_HEIGHT,
                    episode, i == episodeIndex, () -> {
                        episodeIndex = index;
                        layout();
                    }));
        }
        if (episodes.isEmpty()) return;
        pageButton(bodyX, 552, 30, -1, () -> moveEpisodes(-1)).active = episodeOffset > 0;
        pageButton(bodyX + 35, 552, 30, 1, () -> moveEpisodes(1)).active =
                episodeOffset + EPISODES_PER_PAGE < episodes.size();
        followingButton = button(bodyX + bodyW - 258, 551, 258, 32, tr("enqueue_following", "Queue from selected episode"),
                true, false, this::submitFollowing);
        updatePlayButton();
    }

    private CloudVideoButton pageButton(int x, int y, int width, int direction, Runnable action) {
        boolean previous = direction < 0;
        return button(x, y, width, 30, previous ? tr("previous_page", "Previous page") : tr("next_page", "Next page"),
                false, false, action).iconOnly(previous ? Icon.PREVIOUS : Icon.NEXT);
    }

    private boolean moveEpisodes(int direction) {
        int lastPage = Math.max(0, episodes.size() - 1) / EPISODES_PER_PAGE;
        int next = Math.clamp(episodeOffset / EPISODES_PER_PAGE + direction, 0, lastPage) * EPISODES_PER_PAGE;
        if (next == episodeOffset) return false;
        episodeOffset = next;
        layout();
        return true;
    }

    private void submitFollowing() {
        if (tab != Tab.VIDEO || music || sending || !canSubmit() || episodes.isEmpty()) return;
        // 分集页只控制可见按钮数量。跨页连续入队直到末集或屏幕队列满。
        enqueueBatch(episodes.subList(episodeIndex, episodes.size()).stream().map(Episode::url).toList());
    }

    private void layoutQueue() {
        footerY = bottom - 34;
        var playing = currentFavorite();
        currentFavoriteUrl = playing == null ? "" : playing.url();
        if (playing != null) favoriteButton(bodyX + bodyW - 134, 161, 112, playing, true);
        if (destination == null) {
            modeMenuOpen = false;
            return;
        }
        int y = QUEUE_HEADER_Y - CONTROL / 2;
        int x = queueModeX();
        int actionW = 112;
        button(x - actionW - 8, y, actionW, CONTROL, tr("advanced_playback", "Playback controls"), false, false,
                () -> openAdvanced(displayedDestination, CloudVideoAdvancedPanel.Tab.PLAYBACK)).leadingIcon(Icon.PLAY);
        modeMenuButton = button(x, y, QUEUE_MODE_WIDTH, CONTROL, Component.empty(), false, false,
                () -> setModeMenuOpen(!modeMenuOpen));
        modeMenuButton.leftAlign(12);
        skipButton = button(bodyX + bodyW - QUEUE_SKIP_WIDTH, y, QUEUE_SKIP_WIDTH, CONTROL,
                nextEpisodeLabel(), false, false, this::skipEpisode);
        skipButton.leadingIcon(Icon.SKIP);
        for (int i = 0; i < PLAYBACK_MODES.length; i++) {
            var mode = PLAYBACK_MODES[i];
            int row = queueMenuTop() + QUEUE_MENU_PADDING + i * QUEUE_MENU_ROW;
            var entry = button(x + QUEUE_MENU_PADDING, row, QUEUE_MODE_WIDTH - 2 * QUEUE_MENU_PADDING,
                    QUEUE_MENU_ROW - 2, VpTexts.text(mode.translation()), false, false, () -> setPlaybackMode(mode));
            entry.leftAlign(10);
            modeButtons.put(mode, entry);
        }
        updateQueueControls();
    }

    private int queueModeX() {
        return bodyX + bodyW - QUEUE_SKIP_WIDTH - QUEUE_MENU_GAP - QUEUE_MODE_WIDTH;
    }

    private static int queueMenuTop() {
        return QUEUE_HEADER_Y + CONTROL / 2 + 6;
    }

    private static int queueMenuHeight() {
        return PLAYBACK_MODES.length * QUEUE_MENU_ROW + QUEUE_MENU_PADDING * 2;
    }

    private void setModeMenuOpen(boolean open) {
        if (modeMenuOpen == open) return;
        modeMenuOpen = open;
        updateQueueControls();
        if (open) {
            setInitialFocus(modeButtons.get(PlaybackMode.read(destination.metadata)));
        } else {
            setInitialFocus(modeMenuButton);
        }
    }

    private Component nextEpisodeLabel() {
        return ClientPermissionCache.allowedForScreen(VideoPermissionAction.FORCE_SKIP, destination)
                ? tr("next_episode", "Next item") : tr("vote_next_episode", "Vote to skip");
    }

    private void updateQueueControls() {
        var mode = PlaybackMode.read(destination.metadata);
        boolean canChange = pendingModeScreen == null
                && ClientPermissionCache.allowedOrUnknown(VideoPermissionAction.SET_METADATA, destination);
        if (!canChange) modeMenuOpen = false;
        modeMenuButton.active = canChange;
        modeMenuButton.setSelected(modeMenuOpen);
        modeMenuButton.setMessage(tr("queue_mode_current", "Mode: %s",
                VpTexts.text(mode.translation()).getString()));
        modeButtons.forEach((option, control) -> {
            control.visible = modeMenuOpen;
            control.active = modeMenuOpen && canChange;
            control.setSelected(option == mode);
        });
        updateSkipButton();
    }

    private void setPlaybackMode(PlaybackMode mode) {
        setModeMenuOpen(false);
        var screen = destination;
        if (screen == null || pendingModeScreen != null || PlaybackMode.read(screen.metadata) == mode) return;
        if (!ClientPermissionCache.allowedOrUnknown(VideoPermissionAction.SET_METADATA, screen)) return;
        pendingModeScreen = screen;
        updateQueueControls();
        ClientPacketHandler.setMetadata(screen, ScreenMetadata.KEY_PLAYBACK_MODE, MetaValue.ofString(mode.name()), result -> {
            pendingModeScreen = null;
            if (destination != screen || tab != Tab.QUEUE) return;
            feedback = ClientPacketHandler.failed(result) ? VpTexts.text(result.message()) : Component.empty();
            updateQueueControls();
        });
    }

    private void updateSkipButton() {
        skipButton.active = !skipping && CloudVideoQueueView.upcomingCount(destination) > 0
                && (ClientPermissionCache.allowedForScreen(VideoPermissionAction.FORCE_SKIP, destination)
                || ClientPermissionCache.allowedOrUnknown(VideoPermissionAction.VOTE_SKIP, destination));
        skipButton.setMessage(nextEpisodeLabel());
    }

    private boolean canEditQueue() {
        return destination != null && destination.visibleQueueRevision != 0
                && ClientPermissionCache.allowedOrUnknown(VideoPermissionAction.FORCE_SKIP, destination);
    }

    private void editQueue(CloudVideoQueueView.Action action) {
        var screen = destination;
        editingQueue = true;
        ClientPacketHandler.editQueue(screen, action.index(), action.pin(), result -> {
            editingQueue = false;
            if (destination != screen || tab != Tab.QUEUE) return;
            feedback = ClientPacketHandler.failed(result) ? VpTexts.text(result.message())
                    : action.pin() ? tr("queue_pinned", "Moved to the top") : tr("queue_removed", "Removed from queue");
        });
    }

    private void skipEpisode() {
        if (!skipButton.active) return;
        skipping = true;
        updateSkipButton();
        var screen = destination;
        boolean force = ClientPermissionCache.allowedForScreen(VideoPermissionAction.FORCE_SKIP, screen);
        ClientPacketHandler.skip(screen, force, result -> {
            skipping = false;
            if (destination != screen || tab != Tab.QUEUE) return;
            feedback = ClientPacketHandler.failed(result) || !result.message().isEmpty() ? VpTexts.text(result.message())
                    : force ? tr("skip_sent", "Next episode requested") : tr("skip_vote_sent", "Skip vote submitted");
        });
    }

    private void layoutBuild() {
        editRosterRevision = ClientPacketHandler.watchRosterRevision();
        var areas = editableAreas();
        if (!editor.selecting() && (area == null || !areas.contains(area))) {
            area = areas.stream().findFirst().orElse(null);
            if (editing != null) draftName = "";
            editing = null;
            if (area == null) areaMode = true;
        }
        if (editing != null && (editing.area != area || area.getScreen(editing.name) != editing)) {
            editing = null;
            draftName = "";
        }
        if (confirmingDeletion != null && !currentDeletionTarget(confirmingDeletion)) confirmingDeletion = null;
        layoutBuildSidebar(areas);
        if (areaMode) {
            layoutAreaForm();
            return;
        }
        footerY = 570;
        int fieldY = 514;
        int fieldW = 318;
        textField = field(bodyX, fieldY, fieldW, draftName, tr("name", "Area or screen name"), value -> draftName = value);
        textField.setEditable(!editor.selecting() && editing == null);
        if (!areaMode) {
            button(bodyX + 329, fieldY, 254, CONTROL, screenMode.labelText(), false, false, () -> {
                screenMode = screenMode.next();
                layout();
            }).active = !editor.selecting();
        }
        int actionW = 152;
        int actionX = bodyX + bodyW - 2 * actionW - 5;
        int actionY = footerY + 20;
        geometry = new CloudVideoGeometryPreview(bodyX, 169, bodyW, 312,
                buildVertices(), areaMode);
        if (editor.selecting()) {
            button(actionX - actionW - 5, actionY, actionW, CONTROL, tr("cancel_selection", "Cancel selection"), false, false,
                    this::cancelSelection).active = !sending;
            button(actionX, actionY, actionW, CONTROL, tr("reselect", "Reselect points"), false, false, () -> {
                var previous = editor.draft().copy();
                editor.clearSelection();
                editor.beginSelection(previous);
            }).active = !sending;
            button(actionX + actionW + 5, actionY, actionW, CONTROL, tr("save", "Save selection"), true, false,
                    this::saveSelection).active = editor.ready() && !sending;
        } else {
            button(actionX - actionW - 5, actionY, actionW, CONTROL, VpTexts.tr("tab.videoplayer.screen_settings", "Screen settings"),
                    false, false, () -> openAdvanced(editing, CloudVideoAdvancedPanel.Tab.SCREEN_SETTINGS)).active = editing != null;
            button(actionX, actionY, actionW, CONTROL, tr("advanced_build", "Screen geometry"),
                    false, false,
                    () -> openAdvanced(editing));
            button(actionX + actionW + 5, actionY, actionW, CONTROL, tr("place", "Place / move screen"),
                    true, false, () -> startSelection(false)).active = area != null;
        }
    }

    private void layoutAreaForm() {
        footerY = AREA_FORM_Y + AREA_FORM_HEIGHT + 14;
        int formX = bodyX + AREA_FORM_PADDING;
        int formWidth = AREA_FORM_WIDTH - AREA_FORM_PADDING * 2;
        int previewX = bodyX + AREA_FORM_WIDTH + AREA_PREVIEW_GAP + AREA_FORM_PADDING;
        int previewW = bodyX + bodyW - AREA_FORM_PADDING - previewX;
        boolean selecting = editor.selecting();
        if (!selecting && draftName.isBlank()) draftName = editor.suggestedAreaName();
        textField = field(formX, AREA_FORM_Y + 91, formWidth, draftName, tr("area_name", "Viewing area name"),
                96, value -> draftName = value);
        textField.setEditable(!selecting);
        boolean ready = selecting && editor.ready();
        int actionY = AREA_FORM_Y + AREA_FORM_HEIGHT - 108;
        button(formX, actionY, formWidth, 39,
                ready ? tr("create_viewing_area", "Create viewing area")
                        : selecting ? tr("resume_area_selection", "Continue selecting")
                        : tr("start_area_selection", "Select corners"),
                true, false, ready ? this::saveSelection : selecting ? this::onClose : () -> startSelection(true)).active = !sending;
        if (selecting) {
            int secondaryWidth = (formWidth - GAP) / 2;
            button(formX, actionY + 47, secondaryWidth, CONTROL, tr("reselect", "Reselect points"),
                    false, false, () -> {
                        editor.clearSelection();
                        startSelection(true);
                    }).active = !sending;
            button(formX + secondaryWidth + GAP, actionY + 47, formWidth - secondaryWidth - GAP, CONTROL,
                    tr("cancel_selection", "Cancel selection"), false, false, this::cancelSelection).active = !sending;
        }
        geometry = new CloudVideoGeometryPreview(previewX, AREA_FORM_Y + 65, previewW, AREA_FORM_HEIGHT - 109,
                selecting ? buildVertices() : List.of(), true);
    }

    void openAreaForm() {
        tab = Tab.BUILD;
        areaMode = true;
        draftName = editor.selecting() ? editor.draft().name : editor.suggestedAreaName();
        feedback = Component.empty();
        layout();
    }

    private void layoutBuildSidebar(List<ClientVideoArea> areas) {
        int navW = sidebarW - 2 * GAP;
        int x = left + GAP;
        addRenderableOnly((graphics, mouseX, mouseY, delta) -> {
            Component title = isEditableArea(area) ? Component.literal(area.menuLabel()) : tr("no_watch_areas", "No viewing areas available");
            label(graphics, font, semibold(title), 20, 204, navW - (areas.size() > 1 ? 46 : 18), TEXT);
        });
        if (areas.size() > 1) {
            button(x + navW - 27, 190, 26, 28, tr("next_area", "Next viewing area"), false, false, this::cycleArea)
                    .iconOnly(Icon.NEXT).active = !editor.selecting();
        }
        button(x, 226, navW, 32, tr("create_viewing_area", "Create viewing area"), false, areaMode, () -> switchBuildMode(true, null));
        var screens = sortedBuildScreens();
        int newY = EDIT_SCREENS_Y + Math.min(EDIT_SCREEN_ROWS, screens.size()) * 35 + 10;
        button(x, newY, navW, 32, tr("new_screen", "New screen"), false, !areaMode && editing == null,
                () -> switchBuildMode(false, null)).active = area != null && !editor.selecting();
        if (area == null) return;
        addDeletionButton(x, DELETE_SCREEN_Y, navW, new DeletionTarget(area, areaMode ? null : editing), true);
        addDeletionButton(x, DELETE_AREA_Y, navW, new DeletionTarget(area, null), false);
        int rows = EDIT_SCREEN_ROWS;
        editScreenOffset = Math.clamp(editScreenOffset, 0, Math.max(0, screens.size() - rows));
        for (int i = editScreenOffset; i < Math.min(screens.size(), editScreenOffset + rows); i++) {
            var screen = screens.get(i);
            button(x, EDIT_SCREENS_Y + (i - editScreenOffset) * 35, navW, 34, Component.literal(screen.name),
                    false, !areaMode && editing == screen, () -> switchBuildMode(false, screen)).active = !editor.selecting();
        }
    }

    private List<ClientVideoScreen> sortedBuildScreens() {
        if (!isEditableArea(area)) return List.of();
        return area.screens.stream().map(ClientVideoScreen.class::cast).sorted(Comparator.comparing(screen -> screen.name)).toList();
    }

    private void switchBuildMode(boolean bounds, ClientVideoScreen screen) {
        if (editor.selecting()) return;
        confirmingDeletion = null;
        areaMode = bounds;
        editing = screen;
        draftName = screen == null ? "" : screen.name;
        screenMode = screen != null && screen.vertices.size() != 4 ? VideoCreationEditor.ScreenMode.FREE
                : VideoCreationEditor.ScreenMode.RECTANGLE;
        feedback = Component.empty();
        layout();
    }

    private void addDeletionButton(int x, int y, int width, DeletionTarget target, boolean screenButton) {
        boolean available = !screenButton || target.screen() != null;
        boolean confirm = available && target.equals(confirmingDeletion);
        Component caption = screenButton
                ? confirm ? VpTexts.tr("button.videoplayer.confirm_delete_screen", "Confirm Delete Screen")
                          : VpTexts.tr("button.videoplayer.delete_screen", "Delete Screen")
                : confirm ? VpTexts.tr("button.videoplayer.confirm_delete_area", "Confirm Delete Area")
                          : VpTexts.tr("button.videoplayer.delete_area", "Delete Area");
        button(x, y, width, CONTROL, caption, false, confirm, () -> delete(target)).active =
                available && !deleting && !editor.selecting() && target.allowed();
    }

    private boolean currentDeletionTarget(DeletionTarget target) {
        return target.area() == area && isEditableArea(area)
                && (target.screen() == null || !areaMode && target.screen() == editing && area.getScreen(editing.name) == editing);
    }

    private void delete(DeletionTarget target) {
        if (deleting || editor.selecting() || !currentDeletionTarget(target) || !target.allowed()) return;
        if (!target.equals(confirmingDeletion)) {
            confirmingDeletion = target;
            feedback = target.screen() == null
                    ? tr("delete_area_warning", "This also removes every screen in %s. Click again to confirm.", area.displayName())
                    : tr("delete_screen_warning", "Click again to remove %s.", target.screen().name);
            layout();
            return;
        }
        confirmingDeletion = null;
        deleting = true;
        feedback = tr("deleting", "Deleting…");
        layout();
        java.util.function.Consumer<ClientPacketHandler.RequestResult> complete = result -> {
            deleting = false;
            if (minecraft.gui.screen() != this || tab != Tab.BUILD) return;
            feedback = VpTexts.text(result.message());
            layout();
        };
        if (target.screen() == null) ClientPacketHandler.removeArea(target.area().name, complete);
        else ClientPacketHandler.removeScreen(target.screen(), complete);
    }

    private List<Vector3f> buildVertices() {
        if (areaMode) {
            var bounds = editor.selecting() ? editor.areaPreview() : null;
            if (bounds != null) return box(new Vector3f((float) bounds.minX, (float) bounds.minY, (float) bounds.minZ),
                    new Vector3f((float) bounds.maxX, (float) bounds.maxY, (float) bounds.maxZ));
            if (!editor.selecting() && area != null) return box(area.min, area.max);
        } else if (editor.selecting()) {
            var vertices = editor.completeVertices();
            if (vertices != null) return vertices;
        } else if (editing != null) {
            return editing.vertices;
        }
        return editor.selecting() ? editor.points().stream().map(point -> point.point).toList() : List.of();
    }

    private static List<Vector3f> box(Vector3f min, Vector3f max) {
        var corners = new ArrayList<Vector3f>(8);
        for (int index = 0; index < 8; index++) {
            corners.add(new Vector3f((index & 1) == 0 ? min.x : max.x, (index & 2) == 0 ? min.y : max.y,
                    (index & 4) == 0 ? min.z : max.z));
        }
        return corners;
    }

    public static Screen settings(Screen current) {
        if (current instanceof CloudVideoScreen panel) {
            panel.openSettings();
            return panel;
        }
        return new CloudVideoScreen(VideoCreationEditor.instance(), null, current, true);
    }

    void openAdvanced(ClientVideoScreen selected) {
        openAdvanced(selected, CloudVideoAdvancedPanel.Tab.CREATE_EDIT);
    }

    private void openAdvanced(ClientVideoScreen selected, CloudVideoAdvancedPanel.Tab page) {
        editor.ensureDefaults();
        advancedReturnTab = tab;
        replaceAdvanced(new CloudVideoAdvancedPanel(editor, selected, page));
    }

    void replaceAdvanced(CloudVideoAdvancedPanel screen) {
        advanced = screen;
        editorTool = null;
        screen.attach(this);
        tab = Tab.ADVANCED;
        layout();
    }

    void openEditorTool(Screen screen) {
        editorTool = screen;
        screen.init(DESIGN_WIDTH, DESIGN_HEIGHT - ADVANCED_TOP);
    }

    void closeEditorTool() {
        if (editorTool != null) editorTool.removed();
        editorTool = null;
    }

    private Screen advancedContent() {
        return editorTool == null ? advanced : editorTool;
    }

    public boolean editingAdvanced() {
        return tab == Tab.ADVANCED;
    }

    void closeAdvanced() {
        if (editorTool != null) {
            closeEditorTool();
            return;
        }
        tab = advancedReturnTab;
        layout();
    }

    void addPanelWidget(net.minecraft.client.gui.components.AbstractWidget widget) {
        addRenderableWidget(widget);
    }

    ClientVideoScreen playbackDestination() {
        return destination;
    }

    void openPlaybackSettings() {
        tab = Tab.SETTINGS;
        feedback = Component.empty();
        playbackSettings.openPlayback(this);
    }

    private void openSettings() {
        tab = Tab.SETTINGS;
        feedback = Component.empty();
        layout();
    }

    @Override
    public void onClose() {
        if (queueBatch != null) queueBatch.close();
        if (confirmingDeletion != null) {
            confirmingDeletion = null;
            feedback = Component.empty();
        }
        if (editorTool != null) editorTool.onClose();
        if (parent == null && minecraft.level != null && !editor.selecting()) editor.rememberMenu(this);
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void tick() {
        if (queueBatch != null) queueBatch.checkCurrent();
        long revision = ClientPacketHandler.watchRosterRevision();
        boolean watchChanged = usesWatchSelection() && watchRosterRevision != revision;
        boolean editChanged = tab == Tab.BUILD && editRosterRevision != revision;
        boolean favoritesChanged = favorites.poll();
        if (favoritesChanged) {
            if (favorites.failed() && favoriteChange != null) feedback = tr("favorites_write_error", "Unable to save favorites");
            else if (favoriteChange != null) feedback = favoriteChange;
            favoriteChange = null;
        }
        boolean refreshFavorites = tab == Tab.FAVORITES && favoriteList.dirty()
                || favoritesChanged && (tab == Tab.FAVORITES || tab == Tab.QUEUE || tab == Tab.VIDEO && selected != null);
        if (tab == Tab.QUEUE) {
            var playing = currentFavorite();
            refreshFavorites |= !currentFavoriteUrl.equals(playing == null ? "" : playing.url());
        }
        if (watchChanged || editChanged || refreshFavorites) {
            int cursor = textField != null && textField.isFocused() ? textField.getCursorPosition() : -1;
            layout();
            if (cursor >= 0 && textField != null) {
                setInitialFocus(textField);
                textField.setCursorPosition(cursor);
                textField.setHighlightPos(cursor);
            }
        }
        if (tab == Tab.FAVORITES) favoriteList.updateActions(this);
        if (tab == Tab.SETTINGS) playbackSettings.tick();
        if (tab == Tab.ADVANCED) advancedContent().tick();
        if (tab == Tab.VIDEO && music) musicRecord.update(destination, selected);
        if (playButton != null) updatePlayButton();
        if (skipButton != null) {
            queueOffset = Math.clamp(queueOffset, 0, CloudVideoQueueView.maxOffset(destination, footerY));
            updateQueueControls();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        extractBackground(graphics, mouseX, mouseY, delta);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(panelX, panelY).scale(panelScale);
        shell(graphics, DESIGN_WIDTH, DESIGN_HEIGHT, 59, sidebarW);
        graphics.fill(left, 59, right, 60, LINE);
        graphics.fill(sidebarW, 60, sidebarW + 1, bottom, LINE);
        int headerSeparatorX = right - HEADER_CLOSE_INSET - 6;
        graphics.fill(headerSeparatorX, 19, headerSeparatorX + 1, 40, LINE);
        rounded(graphics, 16, 16, 28, 28, ACCENT);
        triangle(graphics, 23, 23, 14, ON_ACCENT);
        pose.pushMatrix();
        pose.translate(54, 30).scale(1.16f);
        label(graphics, font, semibold(getTitle()), 0, 0, 98, TEXT);
        pose.popMatrix();
        if (tab == Tab.ADVANCED) {
            pose.pushMatrix();
            pose.translate(0, ADVANCED_TOP);
            int x = (int) localX(mouseX);
            int y = (int) localY(mouseY) - ADVANCED_TOP;
            if (editorTool == null) advanced.drawInMenu(graphics, x, y, delta);
            else editorTool.extractRenderState(graphics, x, y, delta);
            pose.popMatrix();
            super.extractRenderState(graphics, (int) localX(mouseX), (int) localY(mouseY), delta);
            pose.popMatrix();
            return;
        }
        if (tab == Tab.VIDEO || tab == Tab.BUILD && !areaMode) {
            label(graphics, font, breadcrumb(), bodyX, 76, bodyW, MUTED);
        }
        if (tab == Tab.VIDEO) graphics.fill(177, 102, right, 103, LINE);
        if (tab != Tab.SETTINGS) graphics.fill(177, footerY, right, footerY + 1, LINE);
        drawSidebar(graphics);
        int localMouseX = (int) localX(mouseX);
        int localMouseY = (int) localY(mouseY);
        boolean watch = watchTab();
        Component hoveredLabel = watch && !modeMenuOpen ? watchTooltip(localMouseX, localMouseY) : null;
        switch (tab) {
            case VIDEO -> {
                advanceCatalog();
                if (music) drawMusic(graphics);
                else drawVideo(graphics);
                Component itemTitle = catalog.draw(graphics, localMouseX, localMouseY, delta);
                if (itemTitle != null) hoveredLabel = itemTitle;
            }
            case FAVORITES -> {
                headingAt(graphics, tr("favorites", "My favorites"), 126, 87);
                Component tip = favoriteList.draw(graphics, font, favorites, bodyX, bodyW, localMouseX, localMouseY);
                if (tip != null) hoveredLabel = tip;
            }
            case QUEUE -> {
                Component queueTooltip = drawQueue(graphics, localMouseX, localMouseY);
                if (queueTooltip != null) hoveredLabel = queueTooltip;
            }
            case BUILD -> drawBuild(graphics);
            case ADVANCED -> {}
            case SETTINGS -> {
                headingAt(graphics, playbackSettings.title(), bodyW - 185, CloudVideoPlaybackSettings.HEADER_Y);
                playbackSettings.draw(graphics, font, bodyX, bodyW);
            }
        }
        var dependencyStatus = CloudVideoDependencies.state().message();
        Component panelStatus = tab == Tab.VIDEO && !music && (!videos.isEmpty() || !authors.isEmpty()) && !catalogStatus.getString().isBlank() ? catalogStatus
                : tab == Tab.VIDEO && !dependencyStatus.key().equals("cloudvideo.dependencies.ready")
                        ? VpTexts.text(dependencyStatus) : Component.empty();
        if ((tab == Tab.FAVORITES || tab == Tab.VIDEO && followingButton != null)
                && destination != null && destination.infos.size() >= PlaybackQueue.MAX_ITEMS) {
            panelStatus = tr("favorites_no_space", "The selected screen’s queue is full");
        }
        Component status = feedback.getString().isBlank() ? panelStatus : feedback;
        if (tab == Tab.QUEUE && destination != null) {
            label(graphics, font, status.getString().isBlank() ? screenLabel() : status,
                    bodyX, footerY + 17, bodyW, MUTED);
        } else if (watchTab()) {
            int targetW = bodyW * 47 / 100;
            int statusY = tab == Tab.VIDEO && music ? 649 : 659;
            label(graphics, font, screenLabel(), bodyX, statusY, targetW, MUTED);
            int statusWidth = bodyW - targetW - 8;
            var clipped = fit(font, status, statusWidth);
            graphics.text(font, clipped, bodyX + bodyW - font.width(clipped), statusY, MUTED, false);
        } else {
            if (tab == Tab.BUILD) {
                label(graphics, font, tr("build_hint", "In the world: left click to select, right click to undo, %s to return.", editor.openKeyText().getString()),
                        bodyX, footerY + 29, bodyW - 220, MUTED);
                label(graphics, font, feedback, bodyX, footerY + 48, bodyW - 220, MUTED);
            }
        }
        super.extractRenderState(graphics, localMouseX, localMouseY, delta);
        if (modeMenuButton != null) {
            int x = queueModeX() + QUEUE_MODE_WIDTH - 23;
            dropdownIcon(graphics, x, QUEUE_HEADER_Y - 7, modeMenuOpen, MUTED);
        }
        int queued = tab == Tab.VIDEO ? CloudVideoQueueView.upcomingCount(destination) : 0;
        if (queued > 0) {
            Component count = text(Component.literal(Integer.toString(queued)));
            graphics.text(font, count, sidebarW - 22 - font.width(count), SIDEBAR_QUEUE_Y + 15, MUTED, false);
        }
        if (hoveredLabel != null) listTooltip(graphics, font, hoveredLabel, localMouseX, localMouseY, right, bottom);
        pose.popMatrix();
    }

    private Component breadcrumb() {
        return switch (tab) {
            case VIDEO -> music ? tr("music_breadcrumb", "Music / Browse") : authorSearch ? tr("author_breadcrumb", "Bilibili / Creators")
                    : tr("bilibili", "Bilibili");
            case FAVORITES -> tr("favorites", "My favorites");
            case QUEUE -> tr("queue", "Queue");
            case ADVANCED, BUILD -> area == null ? tr("build", "Edit")
                    : Component.literal(area.menuLabel() + " / ").append(buildTitle());
            case SETTINGS -> tr("settings", "Settings");
        };
    }

    private void drawSidebar(GuiGraphicsExtractor graphics) {
        int divider = watchTab() ? 218 : 183;
        graphics.fill(20, divider, sidebarW - 20, divider + 1, LINE);
        if (watchTab()) {
            label(graphics, font, tr("available_watch_areas", "Viewing areas"), 20, WATCH_GROUP_Y - 20, sidebarW - 40, MUTED);
            if (watchRows.isEmpty()) {
                label(graphics, font, tr("no_watch_areas", "No viewing areas available"), 20, WATCH_GROUP_Y + 15, sidebarW - 40, MUTED);
            } else {
                drawWatchGroup(graphics, watchRows.get(watchOffset - 1).areaTitle(), WATCH_GROUP_Y, true);
                int visibleRows = sidebarRows();
                scrollbar(graphics, sidebarW - 7, WATCH_SCREENS_Y, visibleRows * WATCH_ROW_HEIGHT - 3,
                        watchRows.size() - 1, visibleRows, watchOffset - 1);
            }
        } else if (tab == Tab.BUILD) {
            label(graphics, font, tr("screens", "Screens"), 20, 280, sidebarW - 40, MUTED);
        }
    }

    private void drawWatchGroup(GuiGraphicsExtractor graphics, Component title, int y, boolean pinned) {
        int x = left + GAP;
        int width = sidebarW - 2 * GAP;
        if (pinned) rounded(graphics, x, y, width, WATCH_ROW_HEIGHT - 5, CARD);
        Icon.FOLDER.draw(graphics, x + 8, y + 5, 18, pinned ? ACCENT : MUTED);
        label(graphics, font, semibold(title), x + WATCH_GROUP_INSET, y + 14, width - WATCH_GROUP_INSET - 9,
                pinned ? TEXT : MUTED);
    }

    private Component watchTooltip(int mouseX, int mouseY) {
        if (watchRows.isEmpty() || mouseX < left + GAP || mouseX >= sidebarW - GAP || mouseY < WATCH_GROUP_Y) return null;
        int groupWidth = sidebarW - 2 * GAP - WATCH_GROUP_INSET - 9;
        if (mouseY < WATCH_SCREENS_Y) {
            return clippedLabel(font, semibold(watchRows.get(watchOffset - 1).areaTitle()), groupWidth);
        }
        int visibleRow = (mouseY - WATCH_SCREENS_Y) / WATCH_ROW_HEIGHT;
        int index = watchOffset + visibleRow;
        if (visibleRow >= sidebarRows() || index >= watchRows.size()) return null;
        WatchRow row = watchRows.get(index);
        if (row.heading()) {
            return clippedLabel(font, semibold(row.title()), groupWidth);
        }
        if (!row.playable()) return tr("watch_screen_unavailable", "%s · Unavailable for playback", row.title().getString());
        var title = row.screen() == displayedDestination ? semibold(row.title()) : row.title();
        return clippedLabel(font, title, sidebarW - WATCH_SCREEN_X - GAP - WATCH_SCREEN_INSET - 9);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, OVERLAY);
    }

    private void drawVideo(GuiGraphicsExtractor graphics) {
        if (selected != null) {
            drawVideoDetail(graphics);
            return;
        }
        boolean creators = authorSearch && openedAuthor == null;
        Component title = openedAuthor != null ? tr("author_posts", "Videos by %s", openedAuthor.name())
                : creators ? tr("author_results", "Creator search")
                : query.isBlank() ? feedLabel(feed) : tr("results", "Search results");
        if (authorReturnState != null) {
            label(graphics, font, semibold(title), bodyX + 92, HEADING_CENTER_Y, bodyW - 436, TEXT);
        } else {
            heading(graphics, title, CATALOG_TABS_X - bodyX - 14);
            CloudVideoSkin.field(graphics, CATALOG_TABS_X, HEADING_CENTER_Y - 19, 933 - CATALOG_TABS_X, 38, BASE, LINE);
        }
        if (videos.isEmpty() && authors.isEmpty()) {
            card(graphics, bodyX, VIDEO_GRID_Y, bodyW, 72, SIDEBAR);
            label(graphics, font, catalogStatus, bodyX + 18, VIDEO_GRID_Y + 36,
                    bodyW - (catalogFailed ? 140 : 36), MUTED);
            return;
        }
        var pageLabel = text(tr("catalog_page", "Page %s", page));
        graphics.text(font, pageLabel, bodyX + bodyW - font.width(pageLabel) - (catalogFailed ? 106 : 0), 76, MUTED, false);
    }

    private void drawVideoDetail(GuiGraphicsExtractor graphics) {
        label(graphics, font, semibold(tr("video_details", "Video details")), bodyX + 130, HEADING_CENTER_Y, bodyW - 374, TEXT);
        card(graphics, bodyX, VIDEO_GRID_Y, bodyW, 248, SIDEBAR);
        featuredPoster(graphics, covers.texture(selected, true), bodyX + 1, VIDEO_GRID_Y + 1, COVER_WIDTH, 246);
        durationBadge(graphics, font, selected.duration(), bodyX + COVER_WIDTH - 8, VIDEO_GRID_Y + 238);
        int textWidth = bodyX + bodyW - FEATURE_TEXT_X - 15;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(FEATURE_TEXT_X, 202).scale(1.24f);
        for (int i = 0; i < featureTitle.size(); i++) {
            graphics.text(font, featureTitle.get(i), 0, i * 21, TEXT, false);
        }
        pose.popMatrix();
        label(graphics, font, Component.literal(selected.author()), FEATURE_TEXT_X, 261, textWidth, MUTED);
        Component status = !selected.supportsEpisodeLookup() ? tr("video_live", "Live")
                : episodes.size() == 1 ? tr("video_single_episode", "Single video")
                : episodes.isEmpty() ? episodeStatus : tr("episode_total", "Episodes · %s", episodes.size());
        label(graphics, font, status, bodyX, 433, bodyW, MUTED);
        if (episodes.size() > 1) {
            int last = Math.min(episodeOffset + EPISODES_PER_PAGE, episodes.size());
            label(graphics, font, tr("episode_range", "%s–%s of %s", episodeOffset + 1, last, episodes.size()),
                    bodyX + 78, 567, 280, MUTED);
            Episode episode = episodes.get(episodeIndex);
            label(graphics, font, tr("episode_current", "Episode %s · %s", episode.number(), episode.title()),
                    FEATURE_TEXT_X, 340, textWidth, ACCENT);
        }
    }

    private void drawMusic(GuiGraphicsExtractor graphics) {
        heading(graphics, tr("music_playback", "Music playback"), bodyW - 270);
        CloudVideoSkin.field(graphics, bodyX + bodyW - 254, HEADING_CENTER_Y - 19, 254, 38, BASE, LINE);
        Component listTitle = query.isBlank()
                ? kugou ? tr("kugou_chart", "KuGou TOP500") : tr("netease_chart", "NetEase Top Songs")
                : tr("results", "Search results");
        label(graphics, font, semibold(listTitle), bodyX, MUSIC_NAV_Y + 14, bodyW - 418, TEXT);
        if (page > 1 || hasNext || mediaPages != null && mediaPages.last() > 1) {
            var pageCaption = text(tr("catalog_page", "Page %s", page));
            int edge = bodyX + bodyW - 323;
            graphics.text(font, pageCaption, edge - font.width(pageCaption), MUSIC_NAV_Y + 14, MUTED, false);
        }
        card(graphics, bodyX, MUSIC_FEATURE_Y, bodyW, 94, SIDEBAR);
        Component playing = musicRecord.playingLabel();
        if (request != null || catalogFailed || videos.isEmpty()) {
            boolean playbackVisible = !playing.getString().isBlank();
            int inset = playbackVisible ? 99 : 17;
            if (playbackVisible) {
                musicRecord.draw(graphics, bodyX + 14, MUSIC_FEATURE_Y + 11, 72);
                label(graphics, font, playing, bodyX + inset, MUSIC_FEATURE_Y + 35, bodyW - inset - 145, ACCENT);
            }
            label(graphics, font, catalogStatus, bodyX + inset, MUSIC_FEATURE_Y + (playbackVisible ? 60 : 47),
                    bodyW - inset - (catalogFailed ? 128 : 17), MUTED);
            return;
        }

        label(graphics, font, tr("track_title", "Track"), bodyX + CloudVideoTrackRow.TITLE_X, MUSIC_LIST_Y - 17, 150, MUTED);
        label(graphics, font, tr("track_artist", "Artist"), bodyX + CloudVideoTrackRow.ARTIST_X, MUSIC_LIST_Y - 17, 162, MUTED);
        Component duration = text(tr("track_duration", "Duration"));
        graphics.text(font, duration, bodyX + bodyW - LIST_INSET - CloudVideoTrackRow.DURATION_MARGIN - font.width(duration), MUSIC_LIST_Y - 17, MUTED, false);
        graphics.fill(bodyX, MUSIC_LIST_Y - 6, bodyX + bodyW, MUSIC_LIST_Y - 5, LINE);

        if (selected != null) {
            musicRecord.draw(graphics, bodyX + 14, MUSIC_FEATURE_Y + 11, 72);
            boolean playbackVisible = !playing.getString().isBlank();
            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(bodyX + 99, MUSIC_FEATURE_Y + (playbackVisible ? 25 : 35)).scale(1.18f);
            label(graphics, font, semibold(Component.literal(selected.title())), 0, 0, (int) ((bodyW - 460) / 1.18f), TEXT);
            pose.popMatrix();
            label(graphics, font, Component.literal(selected.author()), bodyX + 99,
                    MUSIC_FEATURE_Y + (playbackVisible ? 48 : 61), bodyW - 460, MUTED);
            if (playbackVisible) label(graphics, font, playing, bodyX + 99, MUSIC_FEATURE_Y + 72, bodyW - 460, ACCENT);
        }
    }

    private void heading(GuiGraphicsExtractor graphics, Component title) {
        heading(graphics, title, bodyW - 70);
    }

    private void heading(GuiGraphicsExtractor graphics, Component title, int width) {
        headingAt(graphics, title, width, HEADING_CENTER_Y);
    }

    private void headingAt(GuiGraphicsExtractor graphics, Component title, int width, int y) {
        CloudVideoPanelGrid.title(graphics, font, title, bodyX, y, width);
    }

    private Component drawQueue(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(0, QUEUE_HEADER_Y - HEADING_CENTER_Y);
        heading(graphics, tr("queue", "Queue"), destination == null ? bodyW : queueModeX() - bodyX - 132);
        pose.popMatrix();
        Component unavailable = destination == null || canEditQueue() ? null
                : destination.visibleQueueRevision == 0 ? tr("queue_edit_unsupported", "This server does not support queue editing")
                : VpTexts.tr("error.videoplayer.permission_denied", "Permission denied");
        var hoveredLabel = CloudVideoQueueView.draw(graphics, font, destination, bodyX, bodyW, footerY, queueOffset,
                mouseX, modeMenuOpen ? -1 : mouseY, unavailable, unavailable == null && !editingQueue);
        if (modeMenuButton != null) {
            CloudVideoSkin.field(graphics, modeMenuButton.getX(), modeMenuButton.getY(), modeMenuButton.getWidth(), CONTROL, CARD, LINE);
            CloudVideoSkin.field(graphics, skipButton.getX(), skipButton.getY(), skipButton.getWidth(), CONTROL, SIDEBAR, LINE);
        }
        if (modeMenuOpen) {
            int x = queueModeX();
            card(graphics, x, queueMenuTop(), QUEUE_MODE_WIDTH, queueMenuHeight(), CARD);
        }
        return hoveredLabel;
    }

    private void drawBuild(GuiGraphicsExtractor graphics) {
        if (areaMode) {
            headingAt(graphics, buildTitle(), bodyW - 70, AREA_HEADING_Y);
            drawAreaForm(graphics);
            return;
        }
        heading(graphics, buildTitle());
        var texture = !areaMode && editing != null ? ScreenRenderer.textureIdentifier(editing.displayTextureId()) : null;
        geometry.draw(graphics, texture, font);
        int fieldY = 514;
        label(graphics, font, tr("name_short", "Name"), bodyX, fieldY - 21, 318, MUTED);
        if (!areaMode) label(graphics, font, tr("shape", "Screen shape"), bodyX + 329, fieldY - 21, 254, MUTED);
        int panelX = bodyX + 594;
        int panelW = bodyX + bodyW - panelX;
        int points = editor.selecting() ? editor.points().size() : editing == null ? 0 : editing.vertices.size();
        label(graphics, font, areaMode ? tr("area_bounds", "Area bounds") : tr("geometry", "Screen geometry"),
                panelX, fieldY - 21, panelW, MUTED);
        rounded(graphics, panelX, fieldY, panelW, CONTROL, CARD);
        label(graphics, font, tr("points", "Selected points · %s", points), panelX + 11, fieldY + CONTROL / 2, panelW - 22, TEXT);
    }

    private void drawAreaForm(GuiGraphicsExtractor graphics) {
        int formX = bodyX + AREA_FORM_PADDING;
        int formWidth = AREA_FORM_WIDTH - AREA_FORM_PADDING * 2;
        int previewCardX = bodyX + AREA_FORM_WIDTH + AREA_PREVIEW_GAP;
        int previewCardWidth = bodyX + bodyW - previewCardX;
        int previewX = previewCardX + AREA_FORM_PADDING;
        int previewWidth = previewCardWidth - AREA_FORM_PADDING * 2;
        int selectedPoints = editor.selecting() ? Math.min(2, editor.points().size()) : 0;
        card(graphics, bodyX, AREA_FORM_Y, AREA_FORM_WIDTH, AREA_FORM_HEIGHT, SIDEBAR);
        card(graphics, previewCardX, AREA_FORM_Y, previewCardWidth, AREA_FORM_HEIGHT, SIDEBAR);
        label(graphics, font, semibold(tr("area_form", "Viewing area")), formX, AREA_FORM_Y + 27, formWidth, TEXT);
        label(graphics, font, tr("area_name", "Viewing area name"), formX, AREA_FORM_Y + 69, formWidth, MUTED);
        graphics.fill(formX, AREA_FORM_Y + 150, formX + formWidth, AREA_FORM_Y + 151, LINE);
        label(graphics, font, semibold(tr("area_corners", "Select two corners")), formX, AREA_FORM_Y + 177, formWidth, TEXT);
        drawAreaCorner(graphics, formX, AREA_FORM_Y + 201, formWidth, tr("area_first_corner", "First corner"), selectedPoints >= 1);
        drawAreaCorner(graphics, formX, AREA_FORM_Y + 251, formWidth, tr("area_second_corner", "Opposite corner"), selectedPoints >= 2);
        label(graphics, font, semibold(tr("area_preview", "Area preview")), previewX, AREA_FORM_Y + 27, previewWidth - 92, TEXT);
        var count = text(tr("area_selected_count", "%s / 2 selected", selectedPoints));
        graphics.text(font, count, previewX + previewWidth - font.width(count), AREA_FORM_Y + 23, MUTED, false);
        geometry.draw(graphics, null, font);
        if (selectedPoints == 0) {
            Component empty = text(tr("area_preview_empty", "Select corners in the world to preview the area"));
            int captionW = Math.min(previewWidth - 30, font.width(empty) + 26);
            int captionX = previewX + (previewWidth - captionW) / 2;
            rounded(graphics, captionX, AREA_FORM_Y + 224, captionW, 34, BASE);
            label(graphics, font, empty, captionX + 13, AREA_FORM_Y + 238, captionW - 26, MUTED);
        }
    }

    private void drawAreaCorner(GuiGraphicsExtractor graphics, int x, int y, int width, Component name, boolean selected) {
        CloudVideoSkin.field(graphics, x, y, width, 36, CARD, selected ? ACCENT : LINE);
        rounded(graphics, x + 12, y + 13, 10, 10, selected ? ACCENT : LINE);
        label(graphics, font, name, x + 31, y + 16, width - 45, selected ? TEXT : MUTED);
    }

    private Component buildTitle() {
        if (areaMode) return tr("create_viewing_area", "Create viewing area");
        if (editing != null) return Component.literal(editing.name);
        if (editor.selecting()) return Component.literal(draftName);
        return tr("new_screen", "New screen");
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (modeMenuOpen && event.isEscape()) {
            setModeMenuOpen(false);
            return true;
        }
        if (event.isEscape() && editor.selecting()) {
            cancelSelection();
            return true;
        }
        if (tab == Tab.ADVANCED) {
            if (advancedContent().keyPressed(event)) return true;
            if (event.isEscape()) {
                closeAdvanced();
                return true;
            }
            return super.keyPressed(event);
        }
        if (tab == Tab.VIDEO && !music && event.isEscape() && (selected != null || authorReturnState != null)) {
            if (selected != null) closeVideoDetail();
            else closeAuthor();
            return true;
        }
        if (tab == Tab.BUILD && event.isEscape() && confirmingDeletion != null) {
            confirmingDeletion = null;
            feedback = Component.empty();
            layout();
            return true;
        }
        if ((tab == Tab.VIDEO || tab == Tab.FAVORITES) && textField != null && event.key() == InputConstants.KEY_F && event.hasControlDown()) {
            setInitialFocus(textField);
            textField.setCursorPosition(textField.getValue().length());
            textField.setHighlightPos(0);
            return true;
        }
        if (tab == Tab.VIDEO && textField != null && textField.isFocused()
                && (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER)) {
            search();
            return true;
        }
        if (editor.matchesOpenKey(event) && (textField == null || !textField.isFocused())
                && (tab != Tab.SETTINGS || !playbackSettings.editing())) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        x = localX(x);
        y = localY(y);
        if (vertical == 0 || x < left || x > right || y < 60 || y > bottom) return false;
        if (tab == Tab.QUEUE && modeMenuOpen) return true;
        if (tab == Tab.SETTINGS) return playbackSettings.scroll(x, y, vertical, bodyX, bodyW);
        if (tab == Tab.ADVANCED) return advancedContent().mouseScrolled(x, y - ADVANCED_TOP, horizontal, vertical);
        if (x < bodyX - 12) {
            boolean editing = tab == Tab.BUILD;
            if (x >= sidebarW || y < (editing ? EDIT_SCREENS_Y : WATCH_GROUP_Y)) return false;
            if (!editing && watchRows.isEmpty()) return false;
            int offset = editing ? editScreenOffset : watchOffset;
            int size = editing ? sortedBuildScreens().size() : watchRows.size();
            int rows = editing ? EDIT_SCREEN_ROWS : sidebarRows();
            int min = editing ? 0 : 1;
            int next = Math.clamp(offset - (int) Math.signum(vertical), min, Math.max(min, size - rows));
            if (next == offset) return false;
            if (editing) editScreenOffset = next;
            else watchOffset = next;
            layout();
            return true;
        }
        if (tab == Tab.FAVORITES) return favoriteList.scroll(this, y, vertical);
        if (tab == Tab.VIDEO) {
            if (!music && selected != null) return y >= 429 && y < footerY && moveEpisodes(vertical < 0 ? 1 : -1);
            return catalog.contains(x, y) && scrollCatalog(vertical);
        }
        if (tab != Tab.QUEUE || x < bodyX || x >= bodyX + bodyW || y < CloudVideoQueueView.UPCOMING_Y || y >= footerY) return false;
        int max = CloudVideoQueueView.maxOffset(destination, footerY);
        int start = Math.clamp(queueOffset, 0, max);
        int next = Math.clamp(start - (int) Math.signum(vertical), 0, max);
        if (next == start) return false;
        queueOffset = next;
        return true;
    }

    private double localX(double x) {
        return (x - panelX) / panelScale;
    }

    private double localY(double y) {
        return (y - panelY) / panelScale;
    }

    private MouseButtonEvent localEvent(MouseButtonEvent event) {
        return new MouseButtonEvent(localX(event.x()), localY(event.y()), event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        var local = localEvent(event);
        if (tab == Tab.VIDEO && local.buttonInfo().button() == InputConstants.MOUSE_BUTTON_LEFT
                && catalog.press(local.x(), local.y())) return true;
        if (modeMenuOpen && !modeMenuButton.isMouseOver(local.x(), local.y())
                && (local.x() < queueModeX() || local.x() >= queueModeX() + QUEUE_MODE_WIDTH
                || local.y() < queueMenuTop() || local.y() >= queueMenuTop() + queueMenuHeight())) {
            setModeMenuOpen(false);
        }
        if (tab == Tab.QUEUE && !modeMenuOpen && canEditQueue()
                && local.buttonInfo().button() == InputConstants.MOUSE_BUTTON_LEFT) {
            var action = CloudVideoQueueView.actionAt(destination, bodyX, bodyW, footerY, queueOffset,
                    (int) local.x(), (int) local.y());
            if (action != null) {
                if (!editingQueue) editQueue(action);
                return true;
            }
        }
        if (tab == Tab.ADVANCED && local.y() >= ADVANCED_TOP) {
            return advancedContent().mouseClicked(advancedEvent(local), doubleClick);
        }
        if (tab == Tab.FAVORITES && textField != null && local.y() >= 118 && local.y() < 150
                && local.x() >= textField.getX() - 11 && local.x() < textField.getRight() + 11) {
            double x = Math.clamp(local.x(), textField.getX(), textField.getRight() - 1);
            local = new MouseButtonEvent(x, textField.getY() + 1, local.buttonInfo());
        }
        int searchY = music ? MUSIC_SEARCH_Y : SEARCH_Y;
        if (tab == Tab.VIDEO && textField != null && local.buttonInfo().button() == InputConstants.MOUSE_BUTTON_LEFT
                && local.y() >= searchY && local.y() < searchY + SEARCH_HEIGHT
                && local.x() >= bodyX && local.x() < textField.getRight() + 5) {
            double x = Math.max(textField.getX(), Math.min(local.x(), textField.getRight() - 1));
            local = new MouseButtonEvent(x, textField.getY() + 1, local.buttonInfo());
        }
        return super.mouseClicked(local, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        var local = localEvent(event);
        if (catalog.release()) return true;
        return tab == Tab.ADVANCED && advancedContent().mouseReleased(advancedEvent(local)) || super.mouseReleased(local);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        var local = localEvent(event);
        if (tab == Tab.VIDEO && catalog.drag(local.y())) return true;
        if (tab == Tab.ADVANCED && advancedContent().mouseDragged(advancedEvent(local), deltaX / panelScale, deltaY / panelScale)) return true;
        return super.mouseDragged(local, deltaX / panelScale, deltaY / panelScale);
    }

    private static MouseButtonEvent advancedEvent(MouseButtonEvent local) {
        return new MouseButtonEvent(local.x(), local.y() - ADVANCED_TOP, local.buttonInfo());
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return tab == Tab.ADVANCED && advancedContent().charTyped(event) || super.charTyped(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        return tab == Tab.ADVANCED && advancedContent().keyReleased(event) || super.keyReleased(event);
    }

    @Override
    public void removed() {
        pauseCatalog();
        if (queueBatch != null) queueBatch.close();
        if (editorTool != null) editorTool.removed();
        playbackSettings.flush();
        if (request != null) {
            cancelCatalogRequest();
            loadAttempted = false;
        }
        cancelEpisodes();
        covers.close();
        favoriteList.close();
        musicRecord.close();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void search() {
        String nextQuery = searchText.trim();
        if ((music || authorSearch) && nextQuery.isBlank()) {
            openCatalog(bangumi, authorSearch);
            return;
        }
        boolean videoLink = BiliCatalogClient.isVideoLookup(nextQuery);
        boolean kuGouLink = CloudMusicCatalog.isKuGouLink(nextQuery);
        boolean musicLink = kuGouLink || CloudMusicCatalog.isNetEaseLink(nextQuery);
        boolean changedSource = videoLink && (music || authorSearch) || musicLink && (!music || kugou != kuGouLink);
        if (changedSource) {
            music = musicLink;
            if (music) {
                kugou = kuGouLink;
                covers.show(List.of(), null, 0);
            }
            authorSearch = false;
        }
        if (!nextQuery.equals(query) || openedAuthor != null || authorReturnState != null || changedSource || !music && selected != null) {
            query = nextQuery;
            pageSource = BiliCatalogClient.PageSource.STANDARD;
            openedAuthor = null;
            authorReturnState = null;
            authors = List.of();
            selectVideo(null);
            videos = List.of();
            resetCatalog();
            page = 1;
            hasNext = false;
        }
        fetch(1);
    }

    private void fetch(int nextPage) {
        if (nextPage < 1) return;
        pauseCatalog();
        cancelCatalogRequest();
        requestedPage = nextPage;
        loadAttempted = true;
        feedback = Component.empty();
        catalogFailed = false;
        catalogStatus = tr("search_loading", "Loading results…");
        BiliCatalogClient.Call<BiliCatalogClient.Page> call = catalogRequest(nextPage);
        request = call;
        layout();
        call.result().whenComplete((result, error) -> minecraft.execute(() -> {
            if (request != call || minecraft.gui.screen() != this) return;
            request = null;
            if (error == null) {
                page = nextPage;
                resetCatalog();
                videos = result.videos();
                authors = result.authors();
                hasNext = result.hasNext();
                pageSource = result.source();
                Video first = videos.stream().findFirst().orElse(null);
                if (music || openedAuthor == null && !authorSearch && BiliCatalogClient.isVideoLookup(query)) selectVideo(first);
                else selectVideo(null);
                if (pageSource == BiliCatalogClient.PageSource.AUTHOR_PREVIEW && videos.isEmpty()) {
                    catalogFailed = true;
                    catalogStatus = tr("author_unavailable", "No verified posts available. Open the creator's profile or retry.");
                } else {
                    catalogStatus = videos.isEmpty() && authors.isEmpty()
                            ? music ? tr("music_empty", "No matching tracks") : tr("empty", "No matching results")
                            : sourceNotice();
                }
            } else {
                catalogFailed = true;
                catalogStatus = openedAuthor != null && !videos.isEmpty()
                        ? tr("author_partial", "Showing available posts. Full uploads unavailable.")
                        : tr("search_error", "Could not load results. Try again.");
            }
            layout();
        }));
    }

    private Component sourceNotice() {
        return switch (pageSource) {
            case RELATED -> tr("feed_related", "Ranking unavailable. Showing related videos.");
            case AUTHOR_PREVIEW -> tr("author_partial", "Showing available posts. Full uploads unavailable.");
            case STANDARD -> Component.empty();
        };
    }

    private BiliCatalogClient.Call<BiliCatalogClient.Page> catalogRequest(int nextPage) {
        if (music) return CloudMusicCatalog.fetch(query, nextPage, kugou);
        if (openedAuthor != null) return BiliCatalogClient.authorVideos(openedAuthor, nextPage);
        if (authorSearch) return BiliCatalogClient.fetchAuthors(query, nextPage);
        if (query.isBlank() && pageSource == BiliCatalogClient.PageSource.RELATED
                && (feed == Feed.ANIMATION || feed == Feed.FILM)) return BiliCatalogClient.relatedFeed(feed, nextPage);
        if (query.isBlank()) return BiliCatalogClient.feed(feed, nextPage);
        if (feed == Feed.LIVE && !BiliCatalogClient.isVideoLookup(query)) return BiliCatalogClient.live(query, nextPage);
        return BiliCatalogClient.fetch(query, nextPage, bangumi);
    }

    private boolean isWatchScreen(ClientVideoScreen screen) {
        return screen.interactable && screen.area instanceof ClientVideoArea watchArea && watchArea.loaded
                && VideoPlayerClient.areas.get(watchArea.name) == watchArea && VideoPlayerClient.screens.contains(screen)
                && ClientPermissionCache.allowedForScreen(VideoPermissionAction.PLAY, screen);
    }

    private List<WatchRow> screenRoster() {
        var rows = new ArrayList<WatchRow>();
        var loadedScreens = new java.util.HashSet<>(VideoPlayerClient.screens);
        var availableAreas = VideoPlayerClient.areas.values().stream().filter(area -> area.loaded)
                .sorted(Comparator.comparing(ClientVideoArea::displayName).thenComparing(item -> item.name)).toList();
        for (var item : availableAreas) {
            Component areaTitle = Component.literal(item.menuLabel());
            var screens = item.screens.stream().map(ClientVideoScreen.class::cast)
                    .sorted(Comparator.comparing(screen -> screen.name))
                    .map(screen -> new WatchRow(areaTitle, Component.literal(screen.name), screen, false,
                            screen.interactable && loadedScreens.contains(screen)
                                    && ClientPermissionCache.allowedForScreen(VideoPermissionAction.PLAY, screen)))
                    .toList();
            // 发现列表不受创建/编辑权限影响。普通玩家只要拥有 PLAY，
            // 就能看到并点播对应屏幕。编辑权限只用于“编辑”页面。
            if (screens.isEmpty()) continue;
            rows.add(new WatchRow(areaTitle, areaTitle, null, true, false));
            rows.addAll(screens);
        }
        return rows;
    }


    private Component screenLabel() {
        if (destination == null) return tr("no_watch_areas", "No viewing areas available");
        return tr("destination", "Play to · %s / %s", ((ClientVideoArea) displayedDestination.area).menuLabel(), displayedDestination.name);
    }

    private void updatePlayButton() {
        boolean available = !sending && canSubmit();
        playButton.active = available && destination.infos.isEmpty();
        queueButton.active = available;
        if (followingButton != null) followingButton.active = available && destination.infos.size() < PlaybackQueue.MAX_ITEMS;
    }

    private boolean canSubmit() {
        return request == null && episodeRequest == null && selected != null && (selected.season().isEmpty() || !episodes.isEmpty())
                && hasPlaybackTarget();
    }

    private boolean hasPlaybackTarget() {
        return displayedDestination != null && isWatchScreen(displayedDestination)
                && destination != null && VideoPlayerClient.screens.contains(destination)
                && ((ClientVideoArea) destination.area).loaded && ClientPermissionCache.allowedOrUnknown(VideoPermissionAction.PLAY, destination);
    }

    private void submitPlayback(boolean enqueue) {
        if (sending || !canSubmit() || (!enqueue && !destination.infos.isEmpty())) return;
        sendPlayback(selectedUrl(), enqueue);
    }

    private void sendPlayback(String url, boolean enqueue) {
        sending = true;
        feedback = tr("sending", "Sending playback request…");
        var target = destination;
        ClientPacketHandler.request(target, url, result -> {
            sending = false;
            if (destination != target) return;
            feedback = ClientPacketHandler.failed(result) ? VpTexts.text(result.message())
                    : enqueue ? tr("queued", "Sent to playback queue") : tr("play_requested", "Playback requested");
        });
    }

    private boolean isEditableArea(ClientVideoArea area) {
        return area != null && area.loaded && VideoPlayerClient.areas.get(area.name) == area && ClientPermissionCache.appearsInEditor(area.name);
    }

    private List<ClientVideoArea> editableAreas() {
        return VideoPlayerClient.areas.values().stream().filter(this::isEditableArea)
                .sorted(Comparator.comparing(ClientVideoArea::displayName).thenComparing(item -> item.name)).toList();
    }

    private void cycleArea() {
        List<ClientVideoArea> areas = editableAreas();
        if (areas.isEmpty()) return;
        area = areas.get((areas.indexOf(area) + 1) % areas.size());
        confirmingDeletion = null;
        feedback = Component.empty();
        editing = null;
        draftName = "";
        editScreenOffset = 0;
        layout();
    }

    private void layoutSearchBar(int y) {
        int searchButtonX = bodyX + bodyW - SEARCH_BUTTON_WIDTH - 6;
        int modeX = searchButtonX - 92;
        int clearX = (music ? searchButtonX : modeX) - 34;
        int inputX = bodyX + 36;
        EditBox input = input(inputX, y + SEARCH_HEIGHT / 2, clearX - inputX - 5, searchText, searchHint(), 512);
        textField = input;
        addRenderableOnly((graphics, mouseX, mouseY, delta) -> {
            CloudVideoSkin.field(graphics, bodyX, y, bodyW, SEARCH_HEIGHT, CARD, input.isFocused() ? ACCENT : LINE);
            searchIcon(graphics, bodyX + 13, y + (SEARCH_HEIGHT - 15) / 2);
        });
        addRenderableWidget(input);
        var clear = button(clearX, y + 7, 28, 29, tr("clear_search", "Clear search"), false, false, () -> {
            input.setValue("");
            search();
            setInitialFocus(textField);
        }).iconOnly(Icon.CLOSE);
        clear.visible = !searchText.isEmpty();
        input.setResponder(value -> {
            searchText = value;
            clear.visible = !value.isEmpty();
        });
        if (!music) button(modeX, y + 6, 86, 31, authorSearch ? tr("videos_short", "Videos") : tr("authors", "Creators"),
                false, authorSearch, () -> {
                    if (authorSearch) openCatalog(feed == Feed.ANIMATION);
                    else openAuthors();
                });
        button(searchButtonX, y + 6, SEARCH_BUTTON_WIDTH, 31, tr("search", "Search"), true, false, this::search);
    }

    private Component searchHint() {
        if (music) return tr("music_search_hint", "Enter a song, artist, or song link");
        if (authorSearch) return tr("author_hint", "Search by Bilibili creator name");
        if (bangumi) return tr("bangumi_hint", "Enter a title or a Bilibili season link");
        return tr("search_hint", "Search Bilibili by keyword or link");
    }

    private void startSelection(boolean bounds) {
        if (draftName.isBlank()) {
            feedback = tr("needs_name", "Enter a name first");
            setInitialFocus(textField);
            return;
        }
        var draft = new VideoCreationEditor.Draft();
        draft.operation = bounds ? VideoCreationEditor.Operation.CREATE_AREA
                : editing == null ? VideoCreationEditor.Operation.CREATE_SCREEN : VideoCreationEditor.Operation.EDIT_SCREEN_GEOMETRY;
        draft.target = draft.operation.target();
        draft.screenMode = screenMode;
        draft.name = draftName;
        draft.areaName = area == null ? "" : area.name;
        if (!bounds && editing != null) {
            draft.source = editing.source == null ? "" : editing.source;
            draft.surface = editing.surface;
            draft.stereo3d = editing.stereo3d;
            if (editing.surface != com.github.squi2rel.vp.video.ScreenSurface.FLAT) {
                openAdvanced(editing);
                return;
            }
        }
        editor.beginSelection(draft);
        if (minecraft.gui.screen() == this) feedback = editor.status();
    }

    private void saveSelection() {
        if (sending) return;
        sending = true;
        feedback = tr("saving", "Saving selection…");
        if (!editor.confirm(result -> {
            sending = false;
            feedback = ClientPacketHandler.failed(result) ? VpTexts.text(result.message()) : tr("saved", "Selection saved");
            if (minecraft.gui.screen() == this) layout();
        })) {
            sending = false;
            feedback = editor.status();
        }
    }

    private void cancelSelection() {
        if (sending || !editor.selecting()) return;
        editor.clearSelection();
        feedback = editor.status();
        if (tab == Tab.ADVANCED) closeAdvanced();
        else layout();
    }

    private EditBox field(int x, int y, int w, String value, Component hint, java.util.function.Consumer<String> onChange) {
        return field(x, y, w, value, hint, 96, onChange);
    }

    EditBox field(int x, int y, int w, String value, Component hint, int maxLength,
                  java.util.function.Consumer<String> onChange) {
        EditBox field = input(x + 11, y + CONTROL / 2 - 1, Math.max(1, w - 22), value, hint, maxLength);
        field.setResponder(onChange);
        addRenderableOnly((graphics, mouseX, mouseY, delta) ->
                CloudVideoSkin.field(graphics, x, y, w, CONTROL, CARD, field.isFocused() ? ACCENT : LINE));
        return addRenderableWidget(field);
    }

    private EditBox input(int x, int y, int width, String value, Component hint, int maxLength) {
        var input = new EditBox(font, x, y, width, 18, text(hint));
        input.setBordered(false);
        input.setMaxLength(maxLength);
        input.setTextColor(TEXT);
        input.addFormatter((content, index) -> text(Component.literal(content)).getVisualOrderText());
        input.setHint(text(hint).withColor(MUTED));
        input.setValue(value);
        return input;
    }

    CloudVideoButton button(int x, int y, int w, int h, Component caption, boolean prominent, boolean selected, Runnable action) {
        var button = new CloudVideoButton(x, y, Math.max(1, w), h, caption, prominent, selected, action);
        if (x == left + GAP && w == sidebarW - 2 * GAP) button.leftAlign(24);
        return addRenderableWidget(button);
    }

    static Component tr(String key, String fallback, Object... args) {
        return VpTexts.tr("cloudvideo." + key, fallback, args);
    }

    private enum Tab { VIDEO, QUEUE, FAVORITES, BUILD, ADVANCED, SETTINGS }
    private record WatchRow(Component areaTitle, Component title, ClientVideoScreen screen, boolean heading, boolean playable) {}

    private record DeletionTarget(ClientVideoArea area, ClientVideoScreen screen) {
        boolean allowed() {
            return screen == null ? ClientPermissionCache.allowedOrUnknown(VideoPermissionAction.REMOVE_AREA, area.name, "")
                    : ClientPermissionCache.allowedOrUnknown(VideoPermissionAction.REMOVE_SCREEN, screen);
        }
    }

    private record AuthorReturnState(boolean authorSearch, List<Author> authors, List<Video> videos,
                                     Video selected, List<Episode> episodes, int episodeIndex, int episodeOffset,
                                     String query, String searchText, int page, double position, boolean hasNext,
                                     BiliCatalogClient.PageSource pageSource, CloudVideoPageWindow<Video> mediaPages,
                                     CloudVideoPageWindow<Author> authorPages) {}
}
