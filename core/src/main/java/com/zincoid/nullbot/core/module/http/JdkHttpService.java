package com.zincoid.nullbot.core.module.http;

import com.zincoid.nullbot.core.platform.exception.BotException;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * 基于 JDK HttpClient 的宿主 HTTP 服务。
 * <p>Host HTTP service backed by the JDK HttpClient.</p>
 */
@Component
public class JdkHttpService implements HttpService {

    private static final Duration RETRY_DELAY = Duration.ofMillis(250);
    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

    @Override
    public Response get(String url, Options options) {
        return send("GET", url, null, null, options);
    }

    @Override
    public Response post(String url, byte[] body, String contentType, Options options) {
        return send("POST", url, body, contentType, options);
    }

    @Override
    public Response upload(String url, String fieldName, String filename,
                           byte[] content, Options options) {
        if (fieldName == null || fieldName.isBlank())
            throw BotException.invalid("Blank multipart field name");
        Multipart multipart = multipart(fieldName, filename, content);
        return send("POST", url, multipart.body(), multipart.contentType(), options);
    }

    // ════ Request ═════════════════

    private Response send(String method, String url, byte[] body, String contentType,
                          Options options) {
        Options opts = options == null ? Options.defaults() : options;
        URI uri = HttpSupport.uri(url);
        HttpClient client = HttpSupport.client(opts.proxy(), opts.connectTimeout(), true);
        HttpRequest request = request(method, uri, body, contentType, opts);
        IOException last = null;
        for (int attempt = 1; attempt <= opts.retries() + 1; attempt++) {
            try {
                return execute(client, request, opts.maxBytes());
            } catch (IOException e) {
                last = e;
                if (attempt <= opts.retries()) sleep();
            }
        }
        throw BotException.external("HTTP request failed: " + method, last);
    }

    private static HttpRequest request(String method, URI uri, byte[] body,
                                       String contentType, Options options) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                    .timeout(options.requestTimeout());
            for (Map.Entry<String, String> header : options.headers().entrySet()) {
                try {
                    builder.header(header.getKey(), header.getValue());
                } catch (IllegalArgumentException e) {
                    throw BotException.invalid("Invalid header: " + header.getKey(), e);
                }
            }
            if ("GET".equals(method)) {
                builder.GET();
            } else {
                byte[] payload = body == null ? new byte[0] : body;
                String type = contentType == null || contentType.isBlank()
                        ? DEFAULT_CONTENT_TYPE : contentType;
                builder.setHeader("Content-Type", type);
                builder.POST(HttpRequest.BodyPublishers.ofByteArray(payload));
            }
            return builder.build();
        } catch (BotException e) {
            throw e;
        } catch (IllegalArgumentException e) {
            throw BotException.invalid("Invalid HTTP request", e);
        }
    }

    private static Response execute(HttpClient client, HttpRequest request, int maxBytes)
            throws IOException {
        HttpResponse<InputStream> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw BotException.external("HTTP request interrupted", e);
        }
        try (InputStream in = response.body()) {
            long length = response.headers().firstValueAsLong("Content-Length").orElse(-1);
            if (length > maxBytes)
                throw BotException.external("Response too large: " + length);
            byte[] body = in.readNBytes(maxBytes + 1);
            if (body.length > maxBytes)
                throw BotException.external("Response too large");
            String contentType = response.headers()
                    .firstValue("Content-Type")
                    .orElse("");
            return new Response(response.statusCode(), body, contentType);
        }
    }

    private static void sleep() {
        try {
            Thread.sleep(RETRY_DELAY.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw BotException.external("HTTP request interrupted", e);
        }
    }

    // ════ Multipart ═══════════════

    private static Multipart multipart(String fieldName, String filename, byte[] content) {
        String boundary = "----NullBot" + UUID.randomUUID().toString().replace("-", "");
        String name = safePart(fieldName, "file");
        String file = safePart(filename, "file");
        byte[] bytes = content == null ? new byte[0] : content;

        ByteArrayOutputStream body = new ByteArrayOutputStream();
        write(body, "--" + boundary + "\r\n");
        write(body, "Content-Disposition: form-data; name=\"" + name
                + "\"; filename=\"" + file + "\"\r\n");
        write(body, "Content-Type: " + DEFAULT_CONTENT_TYPE + "\r\n\r\n");
        body.writeBytes(bytes);
        write(body, "\r\n--" + boundary + "--\r\n");
        return new Multipart(body.toByteArray(),
                "multipart/form-data; boundary=" + boundary);
    }

    private static String safePart(String value, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        String safe = value.replace("\r", "").replace("\n", "").replace("\"", "");
        return safe.isBlank() ? fallback : safe;
    }

    private static void write(ByteArrayOutputStream body, String text) {
        body.writeBytes(text.getBytes(StandardCharsets.UTF_8));
    }

    private record Multipart(byte[] body, String contentType) {
    }
}
