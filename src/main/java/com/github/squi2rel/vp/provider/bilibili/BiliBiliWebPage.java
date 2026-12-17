package com.github.squi2rel.vp.provider.bilibili;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;

import java.io.StringReader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 仅解析固定 B站视频页中的 JSON 状态，不执行页面脚本。 */
final class BiliBiliWebPage {
    private BiliBiliWebPage() {
    }

    static JsonObject videoData(String html, String bvid) {
        JsonObject state = assignedObject(html, "__INITIAL_STATE__");
        if (state == null || !state.has("videoData") || !state.get("videoData").isJsonObject()) {
            throw new IllegalStateException("Bilibili page has no video metadata");
        }
        JsonObject video = state.getAsJsonObject("videoData");
        if (!video.has("bvid") || !bvid.equals(video.get("bvid").getAsString())) {
            throw new IllegalStateException("Bilibili page video identity mismatch");
        }
        return video;
    }

    static JsonObject playData(String html) {
        JsonObject play = assignedObject(html, "__playinfo__");
        if (play == null || !play.has("data") || !play.get("data").isJsonObject()) return null;
        if (play.has("code") && play.get("code").getAsInt() != 0) return null;
        return play.getAsJsonObject("data");
    }

    private static JsonObject assignedObject(String html, String name) {
        // 严格从脚本赋值起点读取一个 JSON 对象，支持嵌套结构及字符串内的括号。
        Matcher marker = Pattern.compile("(?:window\\s*\\.\\s*)?" + Pattern.quote(name) + "\\s*=\\s*(?=\\{)").matcher(html);
        while (marker.find()) {
            try {
                var value = JsonParser.parseReader(new JsonReader(new StringReader(html.substring(marker.end()))));
                if (value.isJsonObject()) return value.getAsJsonObject();
            } catch (RuntimeException ignored) {
                // 页面脚本或校验页不是可用视频数据，交回客户端解析。
            }
        }
        return null;
    }
}
