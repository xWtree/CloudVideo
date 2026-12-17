package com.github.squi2rel.vp.danmaku;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.github.squi2rel.vp.provider.bilibili.BiliWbiSignature;

import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

final class BiliWbiSigner {
    private static final String NAV_URL = "https://api.bilibili.com/x/web-interface/nav";
    private static final ZoneId BILI_ZONE = ZoneId.of("Asia/Shanghai");
    private static volatile WbiKey cachedKey;

    private BiliWbiSigner() {
    }

    static void invalidate() {
        cachedKey = null;
    }

    static URI signedUri(String baseUrl, Map<String, String> params, String referer) throws Exception {
        return BiliWbiSignature.signedUri(baseUrl, params, key(referer).mixinKey(), System.currentTimeMillis() / 1000L);
    }

    private static WbiKey key(String referer) throws Exception {
        WbiKey existing = cachedKey;
        LocalDate today = LocalDate.now(BILI_ZONE);
        if (existing != null && today.equals(existing.date())) return existing;

        BiliCookie.ensureBuvids();
        String body = BiliHttp.getString(NAV_URL, referer);
        JsonObject data = JsonParser.parseString(body).getAsJsonObject().getAsJsonObject("data");
        JsonObject image = data.getAsJsonObject("wbi_img");
        WbiKey key = new WbiKey(today, BiliWbiSignature.mixinKey(
                image.get("img_url").getAsString(), image.get("sub_url").getAsString()));
        cachedKey = key;
        return key;
    }

    private record WbiKey(LocalDate date, String mixinKey) {
    }
}
