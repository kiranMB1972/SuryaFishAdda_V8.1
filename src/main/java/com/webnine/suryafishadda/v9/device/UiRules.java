package com.webnine.suryafishadda.v9.device;

/** V9.0 pure: which screens a device gets at the address "/". PC and laptop = React, phone and tablet = React Native. */
public interface UiRules {
    static boolean handheld(String ua) {
        String u = ua == null ? "" : ua;
        return u.matches("(?i).*(Android|iPhone|iPad|iPod|Windows Phone|Mobile).*") && !u.matches("(?i).*(bot|crawler|spider)\\b.*");
    }
    /** ?ui=react / ?ui=native = asked for on purpose (the staff screens on a phone use ui=react). */
    static boolean nativeUi(String ua, String asked) {
        if ("react".equalsIgnoreCase(asked)) return false;
        return "native".equalsIgnoreCase(asked) || handheld(ua);
    }
}
