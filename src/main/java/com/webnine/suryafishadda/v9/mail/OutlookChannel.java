package com.webnine.suryafishadda.v9.mail;

import com.fasterxml.jackson.databind.JsonNode;
import com.webnine.suryafishadda.v2.processlog.ProcessLog;
import com.webnine.suryafishadda.v41.dispatch.*;
import com.webnine.suryafishadda.v9.secret.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** V9.0 - e-mail from the owner's Outlook.com mailbox through Microsoft Graph (/me/sendMail). Ready after the one-time sign-in in Setup_Keys.bat. */
@Component
public class OutlookChannel implements DispatchChannel {
    @Value("${fishadda.dispatch.outlook.client-id:}") String clientId;
    @Value("${fishadda.dispatch.outlook.refresh-token:}") String refreshToken;
    private String access; private long until;

    public String name() { return "outlook"; }
    public String group() { return DispatchRules.EMAIL; }
    public boolean ready() { return !clientId.isBlank() && !refreshToken.isBlank(); }

    static HttpSpec mail(String accessToken, String to, String subject, String body) {
        return new HttpSpec("https://graph.microsoft.com/v1.0/me/sendMail", HttpSpec.headers("Authorization", "Bearer " + accessToken, "Content-Type", "application/json"),
                HttpSpec.json(Map.of("message", Map.of("subject", subject == null || subject.isBlank() ? "Surya Fish Adda" : subject,
                        "body", Map.of("contentType", "Text", "content", body), "toRecipients", List.of(Map.of("emailAddress", Map.of("address", to)))), "saveToSentItems", true)));
    }

    public void send(String to, String subject, String body) throws Exception { mail(token(), to, subject, body).post(); }

    private synchronized String token() throws Exception {
        if (access != null && System.currentTimeMillis() < until) return access;
        JsonNode t = OutlookAuth.refresh(clientId, refreshToken);
        String a = t.path("access_token").asText("");
        if (a.isBlank()) throw new IllegalStateException("Outlook sign-in has ended (" + t.path("error").asText("no answer") + ") - run Setup_Keys.bat, choice Outlook");
        access = a; until = System.currentTimeMillis() + Math.max(60, t.path("expires_in").asLong(3600) - 300) * 1000;
        String next = t.path("refresh_token").asText("");
        if (!next.isBlank() && !next.equals(refreshToken)) {                    // Microsoft hands out a newer one: keep it for the next start
            refreshToken = next;
            try { SecretBox b = SecretBox.ofThisPc(false); if (b != null) SecretsFile.ofThisPc().put(Map.of("OUTLOOK_REFRESH_TOKEN", b.encrypt(next))); }
            catch (RuntimeException e) { ProcessLog.warn(ProcessLog.JAVA, "outlook.token", "new sign-in token not saved: " + e.getMessage()); }
        }
        return access;
    }
}
