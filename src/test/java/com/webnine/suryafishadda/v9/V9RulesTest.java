package com.webnine.suryafishadda.v9;

import com.webnine.suryafishadda.v9.db.*;
import com.webnine.suryafishadda.v9.device.UiRules;
import com.webnine.suryafishadda.v9.secret.*;
import com.webnine.suryafishadda.v9.whatsapp.WhatsAppRules;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/** V9.0: database choice, encrypted logins, free WhatsApp rules, React / React Native choice. No network, no database. */
class V9RulesTest {
    private static final String AIVEN = "jdbc:mysql://x.aivencloud.com:12345/suryafishadda";
    private DbChooser.Settings s(String aiven, boolean force, String mode, String localPw, boolean hosted) {
        return new DbChooser.Settings(aiven, "avnadmin", "a", null, null, force, mode, null, null, localPw, "jdbc:h2:mem:x", hosted);
    }
    private final DbChooser.Probe allUp = (u, n, p) -> null, cloudDown = (u, n, p) -> u.contains("aiven") ? "down" : null, allDown = (u, n, p) -> "down";

    @Test void cloudFirstThenThisPcThenBuiltIn() {
        assertEquals("AIVEN", DbChooser.choose(s(AIVEN, false, "auto", "pw", false), allUp).kind());
        assertEquals("LOCAL_MYSQL", DbChooser.choose(s(AIVEN, false, "auto", "pw", false), cloudDown).kind());
        assertEquals("LOCAL_MYSQL", DbChooser.choose(s("", false, "auto", "pw", false), allUp).kind());
        assertEquals("OFFLINE", DbChooser.choose(s(AIVEN, false, "auto", "pw", false), allDown).kind());
        assertEquals("OFFLINE", DbChooser.choose(s("", false, "auto", "", false), allUp).kind(), "no local login saved = never tried");
        assertEquals("OFFLINE", DbChooser.choose(s("", false, "off", "pw", false), allUp).kind());
        assertEquals("LOCAL_MYSQL", DbChooser.choose(s(AIVEN, true, "auto", "pw", false), allUp).kind(), "offline chosen: the cloud is not touched");
    }
    @Test void onRenderItNeverFallsBackToADatabaseThatIsWiped() { assertEquals("AIVEN", DbChooser.choose(s(AIVEN, false, "auto", "pw", true), allDown).kind()); }
    @Test void thePasswordIsNeverInTheText() { assertFalse(new DbTarget("AIVEN", "u", "n", "geheim", "r").toString().contains("geheim")); }

    @Test void encryptedValuesOpenOnlyWithTheRightKeyAndUnchanged(@TempDir Path d) throws Exception {
        byte[] k = new byte[32]; Arrays.fill(k, (byte) 7);
        SecretBox b = new SecretBox(k);
        String e = b.encrypt("abcd efgh ಕನ್ನಡ");
        assertTrue(SecretBox.isEncrypted(e)); assertFalse(e.contains("abcd")); assertNotEquals(e, b.encrypt("abcd efgh ಕನ್ನಡ"));
        assertEquals("abcd efgh ಕನ್ನಡ", b.decrypt(e)); assertEquals("plain", b.decrypt("plain"));
        assertThrows(IllegalStateException.class, () -> new SecretBox(new byte[32]).decrypt(e));
        assertThrows(IllegalStateException.class, () -> b.decrypt(e.substring(0, e.length() - 4) + "AAA)"));
    }
    @Test void theSettingsFileKeepsItsOtherLines(@TempDir Path d) throws Exception {
        Path f = d.resolve("secrets.properties");
        Files.writeString(f, "# my notes\nTWILIO_SID=old\nMAIL_PASSWORD = one\nMAIL_PASSWORD_HINT=keep\n");
        new SecretsFile(f).put(Map.of("MAIL_PASSWORD", "ENC(x)"));
        List<String> l = Files.readAllLines(f);
        assertTrue(l.containsAll(List.of("# my notes", "TWILIO_SID=old", "MAIL_PASSWORD_HINT=keep", "MAIL_PASSWORD=ENC(x)"))); assertEquals(4, l.size());
        assertEquals("ENC(x)", new SecretsFile(f).all().get("MAIL_PASSWORD"));
    }

    @Test void whatsAppIsFreeForADayAfterTheCustomerWrote() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 24, 12, 0);
        assertTrue(WhatsAppRules.windowOpen(now.minusHours(23), now)); assertFalse(WhatsAppRules.windowOpen(now.minusHours(24), now)); assertFalse(WhatsAppRules.windowOpen(null, now));
    }
    @Test void theOrderCodeInTheChatIsFound() {
        String t = WhatsAppRules.orderText("Surya Fish Adda", 7, "3f2a9c1b-0000-0000-0000-000000000000");
        assertEquals(new WhatsAppRules.OrderRef(7, "3f2a9c1b"), WhatsAppRules.orderRef(t).orElseThrow());
        assertTrue(WhatsAppRules.orderRef("hello").isEmpty());
        assertEquals("https://wa.me/919986100110?text=a%20b", WhatsAppRules.chatLink("+91 99861 00110", "a b")); assertEquals("", WhatsAppRules.chatLink("", "x"));
    }
    @Test void onlyCallsSignedByMetaAreAccepted() throws Exception {
        byte[] body = "{}".getBytes();
        javax.crypto.Mac m = javax.crypto.Mac.getInstance("HmacSHA256"); m.init(new javax.crypto.spec.SecretKeySpec("s".getBytes(), "HmacSHA256"));
        String ok = "sha256=" + HexFormat.of().formatHex(m.doFinal(body));
        assertTrue(WhatsAppRules.signedByMeta("s", body, ok)); assertFalse(WhatsAppRules.signedByMeta("x", body, ok));
        assertFalse(WhatsAppRules.signedByMeta("", body, ok)); assertFalse(WhatsAppRules.signedByMeta("s", body, null));
    }
    @Test void picturesComeOnlyFromTheirOwnFolder() { assertNull(WhatsAppRules.pictureName("image:../../secrets.properties")); assertNotNull(WhatsAppRules.pictureName("image:" + UUID.randomUUID() + ".png")); }

    @Test void phonesAndTabletsGetReactNativePcsGetReact() {
        String pc = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/143.0 Safari/537.36 Edg/143.0", phone = "Mozilla/5.0 (Linux; Android 15; K) Chrome/143 Mobile Safari/537.36 EdgA/143", tablet = "Mozilla/5.0 (Linux; Android 14; SM-X200) Chrome/143 Safari/537.36 EdgA/143";
        assertFalse(UiRules.nativeUi(pc, null)); assertTrue(UiRules.nativeUi(phone, null)); assertTrue(UiRules.nativeUi(tablet, null));
        assertFalse(UiRules.nativeUi(phone, "react")); assertTrue(UiRules.nativeUi(pc, "native"));
    }

    @Test void theSqlFolderHasEveryTableAndColumnOfTheApp() throws Exception {
        String sql = Files.readString(Path.of("sql/01_tables.sql")), all = Files.readString(Path.of("sql/00_RUN_ALL.sql"));
        for (String f : List.of("01_tables", "02_indexes", "03_views", "04_menu_data")) assertTrue(all.contains(Files.readString(Path.of("sql/" + f + ".sql")).strip()), f + " is not the same in 00_RUN_ALL.sql");
        for (Class<?> c : List.of(com.webnine.suryafishadda.domain.Booking.class, com.webnine.suryafishadda.domain.BookingItem.class, com.webnine.suryafishadda.domain.MenuItem.class, com.webnine.suryafishadda.domain.AppUser.class,
                com.webnine.suryafishadda.domain.DailyCounter.class, com.webnine.suryafishadda.domain.PendingOrder.class, com.webnine.suryafishadda.domain.Expense.class, com.webnine.suryafishadda.domain.WelcomeLine.class,
                com.webnine.suryafishadda.domain.AppSetting.class, com.webnine.suryafishadda.v41.dispatch.OutboxMessage.class, com.webnine.suryafishadda.v4.retest.Retest.class,
                com.webnine.suryafishadda.v9.contact.BookingContact.class, com.webnine.suryafishadda.v9.whatsapp.WhatsAppContact.class, com.webnine.suryafishadda.v9.whatsapp.WhatsAppUsage.class)) {
            String t = c.getAnnotation(jakarta.persistence.Table.class).name();
            int a = sql.indexOf("CREATE TABLE IF NOT EXISTS " + t + " ("); assertTrue(a > 0, t);
            String part = sql.substring(a, sql.indexOf("ENGINE=InnoDB", a));
            for (var fd : c.getDeclaredFields()) {
                if (fd.isAnnotationPresent(jakarta.persistence.OneToMany.class) || fd.isAnnotationPresent(jakarta.persistence.ManyToOne.class) || java.lang.reflect.Modifier.isStatic(fd.getModifiers())) continue;
                var col = fd.getAnnotation(jakarta.persistence.Column.class);
                String n = col != null && !col.name().isEmpty() ? col.name() : fd.getName().replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
                assertTrue(java.util.regex.Pattern.compile("\\b" + n + "\\b").matcher(part).find(), t + "." + n + " is missing in sql/01_tables.sql");
            }
        }
    }
}
