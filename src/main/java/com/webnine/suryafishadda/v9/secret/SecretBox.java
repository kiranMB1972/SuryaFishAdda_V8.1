package com.webnine.suryafishadda.v9.secret;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * V9.0 - passwords and keys are stored as ENC(...) : AES-256-GCM, a fresh random IV each time, tampering is detected.
 * The unlocking key: the variable FISHADDA_MASTER_KEY (for Render) or the file %USERPROFILE%\SuryaFishAdda\master.key (made once, random).
 * Protects a copied / mailed / photographed settings file. It does not protect against somebody logged in to Windows as the same user.
 */
public final class SecretBox {
    private static final SecureRandom RND = new SecureRandom();
    private final SecretKeySpec key;

    public SecretBox(byte[] key32) { if (key32.length != 32) throw new IllegalArgumentException("the key must have 32 bytes"); this.key = new SecretKeySpec(key32, "AES"); }

    public static boolean isEncrypted(String v) { return v != null && v.trim().startsWith("ENC(") && v.trim().endsWith(")"); }

    public String encrypt(String plain) {
        try {
            byte[] iv = new byte[12]; RND.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
            byte[] body = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] all = new byte[12 + body.length];
            System.arraycopy(iv, 0, all, 0, 12); System.arraycopy(body, 0, all, 12, body.length);
            return "ENC(" + Base64.getUrlEncoder().withoutPadding().encodeToString(all) + ")";
        } catch (java.security.GeneralSecurityException e) { throw new IllegalStateException(e); }
    }

    /** Plain values come back unchanged. A value that cannot be unlocked throws (never returns rubbish). */
    public String decrypt(String v) {
        if (!isEncrypted(v)) return v;
        try {
            String t = v.trim();
            byte[] all = Base64.getUrlDecoder().decode(t.substring(4, t.length() - 1));
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, all, 0, 12));
            return new String(c.doFinal(all, 12, all.length - 12), StandardCharsets.UTF_8);
        } catch (java.security.GeneralSecurityException | RuntimeException e) {
            throw new IllegalStateException("an encrypted setting cannot be unlocked (wrong or missing master.key) - run Setup_Keys.bat again");
        }
    }

    public static Path folder() { return Paths.get(System.getProperty("user.home"), "SuryaFishAdda"); }

    /** The box of this PC; create = true makes the key file when there is none. Null when there is no key. */
    public static SecretBox ofThisPc(boolean create) { return of(System.getenv("FISHADDA_MASTER_KEY"), folder().resolve("master.key"), create); }

    static SecretBox of(String env, Path file, boolean create) {
        try {
            if (env != null && !env.isBlank()) return new SecretBox(MessageDigest.getInstance("SHA-256").digest(env.trim().getBytes(StandardCharsets.UTF_8)));
            if (Files.exists(file)) return new SecretBox(Base64.getDecoder().decode(Files.readString(file).trim()));
            if (!create) return null;
            byte[] k = new byte[32]; RND.nextBytes(k);
            Files.createDirectories(file.getParent());
            Files.writeString(file, Base64.getEncoder().encodeToString(k), StandardOpenOption.CREATE_NEW);
            onlyOwner(file);
            return new SecretBox(k);
        } catch (IOException | java.security.NoSuchAlgorithmException e) { throw new IllegalStateException("master.key cannot be read or made: " + e.getMessage(), e); }
    }

    /** Only the Windows user who made the file may open it (best effort, both Windows and Linux). */
    public static void onlyOwner(Path f) {
        try {
            java.nio.file.attribute.AclFileAttributeView acl = Files.getFileAttributeView(f, java.nio.file.attribute.AclFileAttributeView.class);
            if (acl != null) {
                acl.setAcl(java.util.List.of(java.nio.file.attribute.AclEntry.newBuilder().setType(java.nio.file.attribute.AclEntryType.ALLOW)
                        .setPrincipal(Files.getOwner(f)).setPermissions(java.util.EnumSet.allOf(java.nio.file.attribute.AclEntryPermission.class)).build()));
            } else Files.setPosixFilePermissions(f, java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
        } catch (IOException | UnsupportedOperationException e) { /* the file still works */ }
    }
}
