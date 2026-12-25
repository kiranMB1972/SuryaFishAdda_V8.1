package com.webnine.suryafishadda.v9.db;

/** The database this run uses. kind = AIVEN | LOCAL_MYSQL | OFFLINE (built-in H2 file). reason = why, in plain words (never a password). */
public record DbTarget(String kind, String url, String user, String password, String reason) {
    public static final String AIVEN = "AIVEN", LOCAL_MYSQL = "LOCAL_MYSQL", OFFLINE = "OFFLINE";
    public boolean cloud() { return AIVEN.equals(kind); }
    @Override public String toString() { return kind + " (" + reason + ")"; }
}
