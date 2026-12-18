package com.github.squi2rel.vp.provider.bilibili;

import com.github.squi2rel.vp.provider.LimitedUtf8ResponseBody;
import java.net.http.HttpResponse;

final class BiliBiliResponseBody {
    private BiliBiliResponseBody() {}

    static HttpResponse.BodySubscriber<String> create() {
        return new LimitedUtf8ResponseBody(4 * 1024 * 1024);
    }
}
