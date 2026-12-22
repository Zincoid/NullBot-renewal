package com.zincoid.nullbot.plugin.symmetry.service;

import com.zincoid.nullbot.core.module.http.HttpService;
import com.zincoid.nullbot.core.platform.exception.BotException;
import com.zincoid.nullbot.plugin.symmetry.SymmetryException;
import lombok.RequiredArgsConstructor;

import java.time.Duration;

/**
 * 对称插件 HTTP 适配器：绑定图片下载的超时、UA 与大小限制。
 * <p>Symmetry HTTP adapter binding image download timeouts, user agent, and size limits.</p>
 */
@RequiredArgsConstructor
public final class SymmetryHttp {

    private static final HttpService.Options OPTIONS = HttpService.Options.defaults()
            .withConnectTimeout(Duration.ofSeconds(10))
            .withRequestTimeout(Duration.ofSeconds(20))
            .withMaxBytes(32 * 1024 * 1024)
            .withHeader("User-Agent", "NullBot-Symmetry/1.0");

    private final HttpService http;

    /**
     * 下载图片字节。
     * <p>Downloads image bytes.</p>
     *
     * @param url the image URL
     * @return the response
     */
    public HttpService.Response get(String url) {
        try {
            return http.get(url, OPTIONS);
        } catch (BotException e) {
            throw new SymmetryException("Image download failed", e);
        }
    }
}
