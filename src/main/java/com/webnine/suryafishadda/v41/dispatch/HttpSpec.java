package com.webnine.suryafishadda.v41.dispatch;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** A provider request described as plain data (so tests can check it without a network), plus the one place that sends it. */
public record HttpSpec(String url, Map<String, String> headers, String body) {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    public static String json(Map<String, ?> m) {
        try { return JSON.writeValueAsString(m); } catch (Exception e) { throw new IllegalStateException(e); }
    }
    public static String form(Map<String, String> m) {
        return m.entrySet().stream().map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8)).collect(Collectors.joining("&"));
    }
    public static Map<String, String> headers(String... kv) {
        Map<String, String> h = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) h.put(kv[i], kv[i + 1]);
        return h;
    }

    /** POST; any 2xx is "accepted". The error text never contains the request headers (keys). */
    public void post() throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).POST(HttpRequest.BodyPublishers.ofString(body));
        headers.forEach(b::header);
        HttpResponse<String> r = CLIENT.send(b.build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() / 100 != 2) throw new IllegalStateException("HTTP " + r.statusCode() + " " + (r.body() == null ? "" : r.body().substring(0, Math.min(120, r.body().length()))));
    }

    /** V9.0: uploads a PNG to WhatsApp (multipart form) and returns its media id. */
    public static String uploadPng(String url, String token, java.nio.file.Path file) throws Exception {
        String b = "----SFA" + java.util.UUID.randomUUID();
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        o.writeBytes(("--" + b + "\r\nContent-Disposition: form-data; name=\"messaging_product\"\r\n\r\nwhatsapp\r\n--" + b
                + "\r\nContent-Disposition: form-data; name=\"type\"\r\n\r\nimage/png\r\n--" + b
                + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"card.png\"\r\nContent-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        o.writeBytes(java.nio.file.Files.readAllBytes(file));
        o.writeBytes(("\r\n--" + b + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> r = CLIENT.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).header("Authorization", "Bearer " + token)
                .header("Content-Type", "multipart/form-data; boundary=" + b).POST(HttpRequest.BodyPublishers.ofByteArray(o.toByteArray())).build(), HttpResponse.BodyHandlers.ofString());
        String id = r.statusCode() / 100 == 2 ? JSON.readTree(r.body()).path("id").asText("") : "";
        if (id.isBlank()) throw new IllegalStateException("picture upload HTTP " + r.statusCode());
        return id;
    }
}
