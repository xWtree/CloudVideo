package com.github.squi2rel.vp.provider.bilibili;

/** 只保留状态码，不将响应正文、Cookie 或媒体直链放进日志。 */
final class BiliBiliApiException extends IllegalStateException {
    private final int code;

    BiliBiliApiException(int code) {
        this(code, "request");
    }

    BiliBiliApiException(int code, String stage) {
        super("Bilibili " + stage + " rejected: " + code);
        this.code = code;
    }

    boolean rateLimited() {
        return code == 403 || code == 412 || code == 429
                || code == -352 || code == -412 || code == -509 || code == -799;
    }
}
