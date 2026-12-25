package com.webnine.suryafishadda.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.webnine.suryafishadda.v9.db.DbChooser;
import com.webnine.suryafishadda.v9.mail.OutlookAuth;
import com.webnine.suryafishadda.v9.secret.*;

import java.io.Console;
import java.util.*;

/**
 * V9.0 - Setup_Keys.bat: asks for the logins (hidden typing) and stores them ENCRYPTED in %USERPROFILE%\SuryaFishAdda\secrets.properties.
 * Nothing goes into the project folder. Enter = keep what is there. "local" as argument = only the MySQL on this PC.
 */
public final class KeySetup {
    private final Console con;
    private final SecretBox box = SecretBox.ofThisPc(true);
    private final SecretsFile file = SecretsFile.ofThisPc();
    private KeySetup(Console c) { con = c; }

    public static void main(String[] a) {
        Console c = System.console();
        if (c == null) { System.out.println(" Open Setup_Keys.bat by double-click (it needs a normal command window)."); System.exit(1); }
        KeySetup k = new KeySetup(c);
        try { if (a.length > 0 && a[0].equals("local")) k.local(); else k.menu(); }
        catch (RuntimeException e) { c.printf(" Not saved: %s%n", e.getMessage()); System.exit(1); }
        catch (Exception e) { c.printf(" Not finished: %s%n", e.getClass().getSimpleName()); System.exit(1); }
    }

    private void menu() throws Exception {
        while (true) {
            Set<String> have = file.all().keySet();
            con.printf("%n Surya Fish Adda - logins, stored encrypted outside the project   [x] = already saved%n");
            con.printf("  1 %s MySQL on this PC%n", mark(have, "MYSQL_LOCAL_PASSWORD"));
            con.printf("  2 %s Aiven cloud MySQL%n", mark(have, "AIVEN_PASSWORD"));
            con.printf("  3 %s Gmail (App Password)%n", mark(have, "MAIL_PASSWORD"));
            con.printf("  4 %s Outlook.com (sign in once)%n", mark(have, "OUTLOOK_REFRESH_TOKEN"));
            con.printf("  5 %s WhatsApp (Meta Cloud API)%n", mark(have, "WHATSAPP_TOKEN"));
            con.printf("  6 %s SMS through the hotel's Android phone%n", mark(have, "ANDROID_SMS_URL"));
            con.printf("  7     Encrypt passwords already in the file as plain text%n  0     Finish%n");
            String c = line(" Number: ");
            switch (c == null ? "0" : c) {
                case "1" -> local();
                case "2" -> ask(new String[][]{{"AIVEN_JDBC_URL", "Host:port of the service (console.aiven.io > Overview)"}, {"AIVEN_USER", "User (usually avnadmin)"}}, new String[][]{{"AIVEN_PASSWORD", "Password"}});
                case "3" -> { con.printf(" Google Account > Security > 2-Step Verification > App passwords gives 16 letters. The normal Gmail password does not work.%n");
                    ask(new String[][]{{"MAIL_USER", "Gmail address"}}, new String[][]{{"MAIL_PASSWORD", "App Password (16 letters)"}}); }
                case "4" -> outlook();
                case "5" -> ask(new String[][]{{"WHATSAPP_PHONE_ID", "Phone number ID (Meta app > WhatsApp > API Setup)"}, {"WHATSAPP_NUMBER", "The WhatsApp number itself, like 91XXXXXXXXXX"}},
                        new String[][]{{"WHATSAPP_TOKEN", "Access token"}, {"WHATSAPP_APP_SECRET", "App secret (App settings > Basic)"}, {"WHATSAPP_VERIFY_TOKEN", "Any word you choose for the webhook"}});
                case "6" -> ask(new String[][]{{"ANDROID_SMS_URL", "Address shown by the SMS gateway app, like http://192.168.1.5:8080"}}, new String[][]{{"ANDROID_SMS_AUTH", "Authorization value, like  Basic xxxx"}});
                case "7" -> con.printf(" %d value(s) encrypted.%n", encryptOld(file, box));
                default -> { con.printf(" Restart the app with Run_All.bat to use the new logins.%n"); return; }
            }
        }
    }

    private void local() {
        con.printf(" MySQL on this PC (schema suryafishadda). Enter alone = root / skip.%n");
        String user = line(" User [root]: ");
        char[] p = con.readPassword(" Password (hidden): ");
        if (p == null || p.length == 0) { con.printf(" Skipped.%n"); return; }
        String u = user == null || user.isEmpty() ? "root" : user, pw = new String(p);
        String problem = DbChooser.login(DbChooser.LOCAL_URL, u, pw);
        if (problem != null) { con.printf(" MySQL said: %s. Nothing saved.%n", problem); return; }
        file.put(Map.of("MYSQL_LOCAL_USER", u, "MYSQL_LOCAL_PASSWORD", box.encrypt(pw)));
        con.printf(" MySQL login works - saved encrypted.%n");
    }

    private void ask(String[][] plain, String[][] secret) {
        Map<String, String> m = new LinkedHashMap<>();
        for (String[] f : plain) { String v = line(" " + f[1] + ": "); if (v != null && !v.isEmpty()) m.put(f[0], v); }
        for (String[] f : secret) { char[] v = con.readPassword(" %s (hidden, Enter = keep): ", f[1]); if (v != null && v.length > 0) m.put(f[0], box.encrypt(clean(f[0], new String(v)))); }
        if (m.isEmpty()) { con.printf(" Nothing changed.%n"); return; }
        file.put(m); con.printf(" Saved.%n");
    }
    /** Google shows the App Password in four groups; the spaces are not part of it. */
    static String clean(String name, String v) { return "MAIL_PASSWORD".equals(name) ? v.replaceAll("\\s", "") : v.trim(); }

    private void outlook() throws Exception {
        con.printf(" Needs a free app registration: entra.microsoft.com > App registrations > New > personal Microsoft accounts; then Authentication > Allow public client flows = Yes.%n");
        String id = line(" Application (client) ID: ");
        if (id == null || id.isEmpty()) return;
        JsonNode d = OutlookAuth.startSignIn(id);
        if (!d.hasNonNull("device_code")) { con.printf(" Microsoft said: %s%n", d.path("error").asText("no answer")); return; }
        con.printf("%n Open %s in the browser and type the code  %s%n Waiting for you to sign in ...%n", d.path("verification_uri").asText(), d.path("user_code").asText());
        long end = System.currentTimeMillis() + d.path("expires_in").asLong(900) * 1000, wait = Math.max(5, d.path("interval").asLong(5));
        while (System.currentTimeMillis() < end) {
            Thread.sleep(wait * 1000);
            JsonNode t = OutlookAuth.poll(id, d.path("device_code").asText());
            if (t.hasNonNull("refresh_token")) {
                file.put(Map.of("OUTLOOK_CLIENT_ID", id, "OUTLOOK_REFRESH_TOKEN", box.encrypt(t.path("refresh_token").asText())));
                con.printf(" Signed in - saved encrypted.%n"); return;
            }
            String e = t.path("error").asText("");
            if (e.equals("slow_down")) wait += 5; else if (!e.equals("authorization_pending")) { con.printf(" Microsoft said: %s%n", e); return; }
        }
        con.printf(" Time is over - try again.%n");
    }

    /** Old plain passwords in secrets.properties become ENC(...). */
    static int encryptOld(SecretsFile f, SecretBox b) {
        Map<String, String> m = new LinkedHashMap<>();
        f.all().forEach((k, v) -> { if (k.matches(".*(PASSWORD|TOKEN|SECRET|_KEY|_AUTH)$") && !v.isBlank() && !SecretBox.isEncrypted(v)) m.put(k, b.encrypt(v)); });
        if (!m.isEmpty()) f.put(m);
        return m.size();
    }

    private String line(String q) { String s = con.readLine("%s", q); return s == null ? null : s.trim(); }
    private static String mark(Set<String> have, String k) { return have.contains(k) ? "[x]" : "[ ]"; }
}
