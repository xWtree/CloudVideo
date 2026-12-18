package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.network.ByteBufUtils;
import io.netty.buffer.ByteBuf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Objects;

import static com.github.squi2rel.vp.video.VideoScreen.MAX_NAME_BYTES;

public class ClientVideoArea extends VideoArea {
    public ArrayList<Runnable> clones = new ArrayList<>();

    public boolean loaded = false, removed = false;

    public ClientVideoArea(Vector3f v1, Vector3f v2, String name, String dim) {
        this(v1, v2, name, dim, null);
    }

    private ClientVideoArea(Vector3f v1, Vector3f v2, String name, String dim, String displayName) {
        super(v1, v2, name, dim, null, displayName);
    }

    @Override
    public ClientVideoScreen getScreen(String name) {
        return (ClientVideoScreen) super.getScreen(name);
    }

    public String menuLabel() {
        String title = displayName();
        int suffix = name.lastIndexOf(" #");
        return title.equals(name) || suffix < 0 ? title : title + " · " + name.substring(suffix + 1);
    }

    @Override
    public synchronized void addScreen(VideoScreen screen) {
        super.addScreen(screen);
        if (loaded) {
            ((ClientVideoScreen) screen).load();
        }
        run();
    }

    public synchronized void load() {
        if (removed) throw new IllegalStateException();
        if (loaded) return;
        for (VideoScreen screen : screens) {
            ((ClientVideoScreen) screen).load();
        }
        run();
        loaded = true;
    }

    private synchronized void run() {
        clones.forEach(Runnable::run);
        clones.clear();
    }

    public synchronized void unload() {
        if (!loaded) return;
        for (VideoScreen screen : screens) {
            ((ClientVideoScreen) screen).unload();
        }
        loaded = false;
    }

    @Override
    public synchronized void remove() {
        unload();
        removed = true;
    }

    public synchronized void remove(String name) {
        screens.removeIf(s -> {
            if (Objects.equals(s.name, name)) {
                if (loaded) ((ClientVideoScreen) s).unload();
                return true;
            }
            return false;
        });
    }

    public void afterLoad(Runnable r) {
        clones.add(r);
    }

    public static ClientVideoArea read(ByteBuf buf) {
        Vector3f min = ByteBufUtils.readVec3(buf);
        Vector3f max = ByteBufUtils.readVec3(buf);
        String id = ByteBufUtils.readString(buf, MAX_NAME_BYTES);
        String dim = ByteBufUtils.readString(buf, 256);
        String title = buf.isReadable() ? ByteBufUtils.readString(buf, MAX_NAME_BYTES) : null;
        return new ClientVideoArea(min, max, id, dim, title);
    }
}
