package com.webnine.suryafishadda.v9.mail;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webnine.suryafishadda.v41.dispatch.HttpSpec;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.Map;

/**
 * V9.0 - Microsoft sign-in for an Outlook.com mailbox. Microsoft no longer lets a program send with the mailbox password or an app password,
 * so the owner signs in ONCE in his own browser (device code); the app keeps only a refresh token (encrypted), never the password.
 */
public final class OutlookAuth {
    static final String BASE = "https://login.microsoftonline.com/consumers/oauth2/v2.0/", SCOPE = "offline_access Mail.Send";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    static Map<String, String> deviceForm(String clientId) { return Map.of("client_id", clientId, "scope", SCOPE); }
    static Map<String, String> pollForm(String clientId, String deviceCode) { return Map.of("client_id", clientId, "grant_type", "urn:ietf:params:oauth:grant-type:device_code", "device_code", deviceCode); }
    static Map<String, String> refreshForm(String clientId, String refresh) { return Map.of("client_id", clientId, "grant_type", "refresh_token", "refresh_token", refresh, "scope", SCOPE); }

    public static JsonNode startSignIn(String clientId) throws Exception { return post("devicecode", deviceForm(clientId)); }
    public static JsonNode poll(String clientId, String deviceCode) throws Exception { return post("token", pollForm(clientId, deviceCode)); }
    public static JsonNode refresh(String clientId, String refreshToken) throws Exception { return post("token", refreshForm(clientId, refreshToken)); }

    private static JsonNode post(String path, Map<String, String> form) throws Exception {
        HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(BASE + path)).timeout(Duration.ofSeconds(20)).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(HttpSpec.form(form))).build(), HttpResponse.BodyHandlers.ofString());
        return JSON.readTree(r.body());
    }
    private OutlookAuth() { }
}
