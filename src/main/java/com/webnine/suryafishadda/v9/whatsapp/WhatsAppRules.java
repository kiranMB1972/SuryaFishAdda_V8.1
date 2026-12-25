package com.webnine.suryafishadda.v9.whatsapp;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** V9.0 pure rules of the free WhatsApp use (no Spring, no network). Meta: replies are free up to a monthly number, for 24 hours after the customer's own message. */
public interface WhatsAppRules {
    Pattern ORDER = Pattern.compile("SFA-(\\d{1,6})-([0-9a-f]{8})", Pattern.CASE_INSENSITIVE);
    String IMAGE = "image:";

    record OrderRef(int token, String keyStart) { }

    /** Open for 24 h after the customer wrote (5 minutes are kept back so a message never arrives a moment too late). */
    static boolean windowOpen(LocalDateTime lastIn, LocalDateTime now) {
        return lastIn != null && !lastIn.isAfter(now.plusMinutes(5)) && Duration.between(lastIn, now).compareTo(Duration.ofHours(24).minusMinutes(5)) < 0;
    }

    static String orderText(String hotel, int token, String key) { return hotel + " - my order SFA-" + token + "-" + key.substring(0, 8); }

    static Optional<OrderRef> orderRef(String text) {
        Matcher m = ORDER.matcher(text == null ? "" : text);
        return m.find() ? Optional.of(new OrderRef(Integer.parseInt(m.group(1)), m.group(2).toLowerCase())) : Optional.empty();
    }

    /** One-tap chat link: opens WhatsApp with the text typed; a person presses Send. Free, needs no account with Meta. */
    static String chatLink(String number, String text) {
        String n = number == null ? "" : number.replaceAll("\\D", "");
        return n.length() < 10 ? "" : "https://wa.me/" + (n.length() == 10 ? "91" + n : n) + "?text=" + java.net.URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** Meta signs every webhook call with the app secret; without a secret, or with a wrong signature, the call is refused. */
    static boolean signedByMeta(String secret, byte[] body, String header) {
        if (secret == null || secret.isBlank() || header == null || !header.startsWith("sha256=")) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return MessageDigest.isEqual(HexFormat.of().formatHex(mac.doFinal(body)).getBytes(StandardCharsets.US_ASCII), header.substring(7).toLowerCase().getBytes(StandardCharsets.US_ASCII));
        } catch (java.security.GeneralSecurityException e) { return false; }
    }

    static boolean stop(String text) { return text != null && text.trim().matches("(?i)stop|unsubscribe|ನಿಲ್ಲಿಸಿ"); }

    /** The picture file of an outbox row ("image:<uuid>.png" in its subject); null when there is none. */
    static String pictureName(String subject) {
        if (subject == null || !subject.startsWith(IMAGE)) return null;
        String n = subject.substring(IMAGE.length());
        return n.matches("[0-9a-f-]{36}\\.png") ? n : null;
    }
}
