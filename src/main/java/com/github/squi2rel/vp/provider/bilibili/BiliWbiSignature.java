package com.github.squi2rel.vp.provider.bilibili;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

/** 服务端视频与客户端弹幕共用的纯 WBI 签名计算；不执行网络请求。 */
public final class BiliWbiSignature {
    private static final int[] ORDER = {
            46,47,18,2,53,8,23,32,15,50,10,31,58,3,45,35,
            27,43,5,49,33,9,42,19,29,28,14,39,12,38,41,13,
            37,48,7,16,24,55,40,61,26,17,0,1,60,51,30,4,
            22,25,54,21,56,59,6,63,57,62,11,36,20,34,44,52
    };

    private BiliWbiSignature() {}

    public static String mixinKey(String imageUrl, String subUrl) {
        String raw = imageKey(imageUrl) + imageKey(subUrl);
        if (raw.length() != 64) throw new IllegalArgumentException("Invalid WBI image keys");
        StringBuilder mixed = new StringBuilder(32);
        for (int i = 0; i < 32; i++) mixed.append(raw.charAt(ORDER[i]));
        return mixed.toString();
    }

    public static URI signedUri(String baseUrl, Map<String, String> parameters, String mixinKey, long timestamp) {
        if (mixinKey == null || mixinKey.length() != 32) throw new IllegalArgumentException("Invalid WBI signing key");
        TreeMap<String, String> sorted = new TreeMap<>();
        if (parameters != null) parameters.forEach((key, value) -> {
            if (!key.equals("w_rid") && !key.equals("wts")) sorted.put(key, filter(value));
        });
        sorted.put("wts", Long.toString(timestamp));
        StringBuilder query = new StringBuilder();
        sorted.forEach((key, value) -> {
            if (!query.isEmpty()) query.append('&');
            query.append(encode(key)).append('=').append(encode(value));
        });
        try {
            String digest = HexFormat.of().formatHex(MessageDigest.getInstance("MD5")
                    .digest((query.toString() + mixinKey).getBytes(StandardCharsets.UTF_8)));
            return URI.create(baseUrl + "?" + query + "&w_rid=" + digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("MD5 is unavailable", impossible);
        }
    }

    private static String imageKey(String url) {
        String path = URI.create(url).getPath();
        int slash = path.lastIndexOf('/');
        int dot = path.lastIndexOf('.');
        if (dot <= slash) throw new IllegalArgumentException("Invalid WBI image URL");
        String key = path.substring(slash + 1, dot);
        if (!key.matches("[0-9a-fA-F]{32}")) throw new IllegalArgumentException("Invalid WBI image key");
        return key;
    }

    private static String filter(String value) {
        return value == null ? "" : value.replaceAll("[!'()*]", "");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
