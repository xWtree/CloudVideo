package com.github.squi2rel.vp.provider.bilibili;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** 每个视频提供器最多一个访客会话；初始化只允许在其 Async 解析任务中调用。 */
final class BiliBiliApiSession implements AutoCloseable {
    private static final String API = "https://api.bilibili.com";
    private final Object initializationLock = new Object();
    private final AtomicReference<State> state = new AtomicReference<>(new State("", "", 0L, false));

    @FunctionalInterface
    interface Fetcher { String fetch(String url) throws Exception; }

    void prepare(Fetcher fetcher, long now) throws Exception {
        // 只有 Async 任务会争用此锁；close 不获取它，不等待网络或其它线程。
        synchronized (initializationLock) {
            State current = state.get();
            if (current.closed) throw new CancellationException("Bilibili session stopped");
            if (now < current.expiresAt) {
                if (!current.key.isEmpty()) return;
                throw new IllegalStateException("Bilibili session is cooling down");
            }
            try {
                try {
                    JsonObject root = JsonParser.parseString(fetcher.fetch(API + "/x/frontend/finger/spi")).getAsJsonObject();
                    JsonObject data = root.getAsJsonObject("data");
                    if (data != null) publish(new State(visitorCookie(data), "", 0L, false));
                } catch (CancellationException | InterruptedException cancelled) {
                    throw cancelled;
                } catch (Exception unavailable) {
                    // 访客标识接口失败不代表 nav 一定失败；仍只尝试一次获取公开签名键。
                }
                JsonObject nav = JsonParser.parseString(fetcher.fetch(API + "/x/web-interface/nav")).getAsJsonObject();
                // 未登录的 nav 可返回 code=-101，但仍提供有效 wbi_img。
                JsonObject images = nav.getAsJsonObject("data").getAsJsonObject("wbi_img");
                String key = BiliWbiSignature.mixinKey(images.get("img_url").getAsString(), images.get("sub_url").getAsString());
                publish(new State(state.get().cookies, key, now + TimeUnit.HOURS.toMillis(1), false));
            } catch (CancellationException | InterruptedException cancelled) {
                throw cancelled;
            } catch (Exception error) {
                publish(new State(state.get().cookies, "", now + TimeUnit.SECONDS.toMillis(60), false));
                throw error;
            }
        }
    }

    String signedUrl(String url, long now) {
        State current = state.get();
        if (current.closed) throw new CancellationException("Bilibili session stopped");
        if (current.key.isBlank() || now >= current.expiresAt) return url;
        URI uri = URI.create(url);
        String path = uri.getPath();
        if (path.equals("/x/web-interface/view")) path = "/x/web-interface/wbi/view";
        else if (path.equals("/x/player/playurl")) path = "/x/player/wbi/playurl";
        else return url;
        Map<String, String> parameters = new LinkedHashMap<>();
        for (String part : uri.getRawQuery().split("&")) {
            String[] pair = part.split("=", 2);
            parameters.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                    pair.length == 1 ? "" : URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
        }
        return BiliWbiSignature.signedUri(API + path, parameters, current.key, now / 1000L).toString();
    }

    String cookie(String authentication) {
        String configured = authentication == null ? "" : authentication.trim();
        String visitor = state.get().cookies;
        StringBuilder merged = new StringBuilder(configured);
        for (String part : visitor.split(";")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            String name = trimmed.substring(0, trimmed.indexOf('='));
            boolean present = false;
            for (String existing : configured.split(";")) {
                if (existing.trim().startsWith(name + "=")) { present = true; break; }
            }
            if (!present) {
                if (!merged.isEmpty()) merged.append("; ");
                merged.append(trimmed);
            }
        }
        return merged.toString();
    }

    private static String visitorCookie(JsonObject data) {
        StringBuilder cookie = new StringBuilder();
        for (String[] field : new String[][]{{"b_3", "buvid3"}, {"b_4", "buvid4"}}) {
            if (!data.has(field[0]) || data.get(field[0]).isJsonNull()) continue;
            String value = data.get(field[0]).getAsString();
            if (!value.matches("[A-Za-z0-9._-]{1,256}")) continue;
            if (!cookie.isEmpty()) cookie.append("; ");
            cookie.append(field[1]).append('=').append(value);
        }
        return cookie.toString();
    }

    private void publish(State next) {
        for (;;) {
            State current = state.get();
            if (current.closed) throw new CancellationException("Bilibili session stopped");
            if (state.compareAndSet(current, next)) return;
        }
    }

    @Override
    public void close() {
        state.set(new State("", "", 0L, true));
    }

    private record State(String cookies, String key, long expiresAt, boolean closed) {}
}
