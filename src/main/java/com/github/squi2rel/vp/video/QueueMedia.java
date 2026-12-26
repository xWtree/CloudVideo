package com.github.squi2rel.vp.video;

import com.github.squi2rel.vp.provider.CloudMusicProvider;
import com.github.squi2rel.vp.provider.KuGouMusicProvider;
import com.github.squi2rel.vp.provider.VideoInfo;
import com.github.squi2rel.vp.provider.VideoUrlNormalizer;

import java.util.regex.Pattern;

/** 同一屏幕按稳定的来源标识去重，保留视频分 P 和普通直链的有效查询参数。 */
final class QueueMedia {
    private static final Pattern BILI = Pattern.compile(
            "^(?:(?:https?://)?(?:(?:www|m)\\.)?bilibili\\.com/video/)?(BV[0-9A-Za-z]{10})(?:/)?([?#].*)?$");
    private static final Pattern ROOM = Pattern.compile(
            "^https?://live\\.bilibili\\.com/([1-9][0-9]{0,12})/?(?:[?#].*)?$");

    private QueueMedia() {}

    static String key(VideoInfo info) {
        return key(info.rawPath().isBlank() ? info.path() : info.rawPath());
    }

    static String key(String value) {
        String url = value.strip();
        if (url.isEmpty()) return "";
        var video = BILI.matcher(url);
        if (video.matches()) {
            String query = video.group(2) == null ? "" : video.group(2);
            return VideoUrlNormalizer.normalizeSubmittedUrl("https://www.bilibili.com/video/" + video.group(1) + query);
        }
        var room = ROOM.matcher(url);
        if (room.matches()) return "live:" + room.group(1);
        var music = CloudMusicProvider.REGEX.matcher(url);
        if (music.find()) return "netease:" + music.group(1).replaceFirst("^0+(?!$)", "");
        String hash = KuGouMusicProvider.songHash(url);
        if (!hash.isEmpty()) return "kugou:" + hash;
        return url;
    }
}
