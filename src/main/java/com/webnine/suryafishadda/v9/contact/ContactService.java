package com.webnine.suryafishadda.v9.contact;

import com.webnine.suryafishadda.config.FishAddaProperties;
import com.webnine.suryafishadda.repo.BookingRepository;
import com.webnine.suryafishadda.service.*;
import com.webnine.suryafishadda.v2.processlog.ProcessLog;
import com.webnine.suryafishadda.v41.dispatch.*;
import com.webnine.suryafishadda.v9.whatsapp.WhatsAppRules;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** V9.0 - "send my bill": e-mail address of a booking, and the link that opens the hotel's WhatsApp with the order code typed. */
@Service
public class ContactService {
    private static final int MAX_CHANGES = 3;                           // per booking: nobody can use the hotel's mailbox to write to many people
    private final BookingContactRepository repo;
    private final BookingRepository bookings;
    private final DispatchService dispatch;
    private final List<DispatchChannel> channels;
    private final FishAddaProperties props;
    private final Clock clock;
    private final String waNumber, publicUrl;
    private final Map<String, Integer> changes = new ConcurrentHashMap<>();

    public ContactService(BookingContactRepository repo, BookingRepository bookings, DispatchService dispatch, List<DispatchChannel> channels, FishAddaProperties props, Clock clock,
                          @Value("${fishadda.dispatch.whatsapp.number:}") String waNumber, @Value("${fishadda.public-url:}") String publicUrl) {
        this.repo = repo; this.bookings = bookings; this.dispatch = dispatch; this.channels = channels; this.props = props; this.clock = clock; this.waNumber = waNumber; this.publicUrl = publicUrl;
    }

    private Dto.BookingView booking(String key) {
        return bookings.findByCustomerKey(key).map(BookingService::view).orElseThrow(() -> ApiException.notFound("NO_BOOKING", "Order not found"));
    }
    private boolean mailReady() { return channels.stream().anyMatch(c -> DispatchRules.EMAIL.equals(c.group()) && c.ready()); }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public Map<String, Object> view(String key) {
        Dto.BookingView b = booking(key);
        return Map.of("emailReady", mailReady(), "email", repo.findById(key).map(BookingContact::getEmail).orElse(""),
                "whatsapp", waNumber.isBlank() ? "" : WhatsAppRules.chatLink(waNumber, WhatsAppRules.orderText(props.name(), b.tokenNo(), key)));
    }

    @org.springframework.transaction.annotation.Transactional
    public Map<String, Object> email(String key, String email) {
        Dto.BookingView b = booking(key);
        String e = email == null ? "" : email.trim();
        if (e.length() > 120 || !DispatchRules.looksLikeEmail(e)) throw ApiException.bad("BAD_EMAIL", "Please check the e-mail address");
        if (!mailReady()) throw ApiException.bad("MAIL_OFF", "E-mail is not set up at the hotel yet");
        if (changes.size() > 5000) changes.clear();
        if (changes.merge(key, 1, Integer::sum) > MAX_CHANGES) throw ApiException.bad("MAIL_LIMIT", "The e-mail address was changed too often");
        BookingContact c = repo.findById(key).orElseGet(() -> new BookingContact(key));
        c.set(e, BusinessRules.stamp(clock)); repo.save(c);
        dispatch.enqueue("EMAIL_ORDER", null, e, "Surya Fish Adda - token " + b.tokenNo(), ContactRules.orderText(props.name(), b, publicUrl), "m:" + key + ":" + Integer.toHexString(e.toLowerCase().hashCode()));
        return Map.of("ok", true);
    }

    /** From the Camel notify route: paid / on the way / cancelled -> one e-mail each, when an address was given. Never throws. */
    public void onEvent(Dto.Event ev) {
        try {
            if (ev == null || !(ev.data() instanceof Dto.BookingView b) || b.customerKey() == null) return;
            String what = "booking-paid".equals(ev.type()) || "payment-confirmed".equals(ev.type()) ? "PAID"
                    : "booking-status".equals(ev.type()) && Set.of("OUT_FOR_DELIVERY", "CANCELLED").contains(b.status()) ? b.status() : null;
            if (what == null) return;
            repo.findById(b.customerKey()).map(BookingContact::getEmail).filter(DispatchRules::looksLikeEmail).ifPresent(to ->
                    dispatch.enqueue("EMAIL_" + what, null, to, "Surya Fish Adda - token " + b.tokenNo() + " " + what.toLowerCase().replace('_', ' '), ContactRules.orderText(props.name(), b, publicUrl), "m:" + b.customerKey() + ":" + what));
        } catch (RuntimeException e) { ProcessLog.warn(ProcessLog.JAVA, "contact.email", "not queued: " + e.getClass().getSimpleName()); }
    }
}
