package com.webnine.suryafishadda.v9.whatsapp;

import com.webnine.suryafishadda.v41.dispatch.DispatchRules;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

/**
 * V9.0 - keeps WhatsApp FREE: a message leaves only when the customer wrote within 24 hours and the month's own limit is not reached.
 * Anything else (an approved template, which Meta bills) needs WHATSAPP_ALLOW_PAID=true - the client's own decision, off by default.
 */
@Component
public class WhatsAppGate {
    private final WhatsAppContactRepository contacts;
    private final WhatsAppUsageRepository usage;
    private final Clock clock;
    private final int limit;
    private final boolean allowPaid;
    private final Path pictures;

    public WhatsAppGate(WhatsAppContactRepository contacts, WhatsAppUsageRepository usage, Clock clock,
                        @Value("${fishadda.dispatch.whatsapp.free-per-month:900}") int limit, @Value("${fishadda.dispatch.whatsapp.allow-paid:false}") boolean allowPaid,
                        @Value("${fishadda.dispatch.whatsapp.picture-folder:./data/whatsapp}") String folder) {
        this.contacts = contacts; this.usage = usage; this.clock = clock; this.limit = limit; this.allowPaid = allowPaid; this.pictures = Paths.get(folder);
    }

    /** Meta counts its months in its own time zone; UTC with a margin under the real quota is safe. */
    private String month() { return LocalDate.now(clock.withZone(ZoneOffset.UTC)).format(DateTimeFormatter.ofPattern("yyyy-MM")); }

    public boolean free(String to) {
        String n = DispatchRules.international(to);
        return contacts.findById(n).filter(c -> !c.isOptedOut() && WhatsAppRules.windowOpen(c.getLastInAt(), LocalDateTime.now(clock))).isPresent() && left() > 0;
    }
    public boolean templateAllowed(String to, String template) {
        return allowPaid && template != null && !template.isBlank() && contacts.findById(DispatchRules.international(to)).filter(WhatsAppContact::isOptedOut).isEmpty();
    }
    public int left() { return Math.max(0, limit - usage.findById(month()).map(WhatsAppUsage::getSentCount).orElse(0)); }
    public int limit() { return limit; }
    public synchronized void countFree() { WhatsAppUsage u = usage.findById(month()).orElseGet(() -> new WhatsAppUsage(month())); u.add(); usage.save(u); }

    public void heardFrom(String phone, boolean stop) {
        WhatsAppContact c = contacts.findById(phone).orElseGet(() -> new WhatsAppContact(phone, LocalDateTime.now(clock)));
        c.setLastInAt(LocalDateTime.now(clock)); c.setOptedOut(stop); contacts.save(c);
    }

    public Path picture(String name) { Path p = pictures.resolve(name); return Files.isRegularFile(p) ? p : null; }
    /** Stores a PNG for the outbox; returns the subject text that points to it. Pictures older than 7 days are cleared on the way. */
    public String keepPicture(byte[] png) throws java.io.IOException {
        Files.createDirectories(pictures);
        try (var s = Files.list(pictures)) {
            long old = System.currentTimeMillis() - Duration.ofDays(7).toMillis();
            s.filter(p -> p.toString().endsWith(".png") && p.toFile().lastModified() < old).forEach(p -> p.toFile().delete());
        }
        String n = java.util.UUID.randomUUID() + ".png";
        Files.write(pictures.resolve(n), png);
        return WhatsAppRules.IMAGE + n;
    }
}
