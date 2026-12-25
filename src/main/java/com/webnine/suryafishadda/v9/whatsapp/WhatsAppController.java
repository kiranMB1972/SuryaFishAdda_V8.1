package com.webnine.suryafishadda.v9.whatsapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.webnine.suryafishadda.config.FishAddaProperties;
import com.webnine.suryafishadda.domain.Booking;
import com.webnine.suryafishadda.repo.BookingRepository;
import com.webnine.suryafishadda.service.*;
import com.webnine.suryafishadda.v2.processlog.ProcessLog;
import com.webnine.suryafishadda.v41.dispatch.*;
import com.webnine.suryafishadda.v9.contact.ContactRules;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;

/**
 * V9.0 WhatsApp.
 *   Meta:   GET/POST /api/v9/whatsapp/webhook        the customer's messages (each call signed by Meta) -> answered with the order's text and token card picture
 *   Hotel:  GET  /api/staff/v9/whatsapp              state + one-tap chat links of today's orders (free without any Meta account: the hotel presses Send)
 *           POST /api/staff/v9/whatsapp/picture      a picture + caption to one customer (phone, caption, file)
 */
@RestController
public class WhatsAppController {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final WhatsAppGate gate;
    private final DispatchService dispatch;
    private final OutboxRepository outbox;
    private final BookingRepository bookings;
    private final BookingService bookingService;
    private final ProviderChannels.WhatsApp channel;
    private final FishAddaProperties props;
    private final Clock clock;
    private final String secret, verify, publicUrl;

    public WhatsAppController(WhatsAppGate gate, DispatchService dispatch, OutboxRepository outbox, BookingRepository bookings, BookingService bookingService, ProviderChannels.WhatsApp channel,
                              FishAddaProperties props, Clock clock, @Value("${fishadda.dispatch.whatsapp.app-secret:}") String secret,
                              @Value("${fishadda.dispatch.whatsapp.verify-token:}") String verify, @Value("${fishadda.public-url:}") String publicUrl) {
        this.gate = gate; this.dispatch = dispatch; this.outbox = outbox; this.bookings = bookings; this.bookingService = bookingService; this.channel = channel; this.props = props; this.clock = clock;
        this.secret = secret; this.verify = verify; this.publicUrl = publicUrl;
    }

    @GetMapping("/api/v9/whatsapp/webhook")
    public ResponseEntity<String> hello(@RequestParam(name = "hub.mode", defaultValue = "") String mode, @RequestParam(name = "hub.verify_token", defaultValue = "") String token,
                                        @RequestParam(name = "hub.challenge", defaultValue = "") String challenge) {
        boolean ok = !verify.isBlank() && "subscribe".equals(mode) && java.security.MessageDigest.isEqual(verify.getBytes(), token.getBytes()) && challenge.matches("[\\w-]{1,200}");
        return ok ? ResponseEntity.ok().header("Content-Type", "text/plain").body(challenge) : ResponseEntity.status(403).body("refused");
    }

    @PostMapping("/api/v9/whatsapp/webhook")
    public ResponseEntity<String> message(@RequestBody byte[] body, @RequestHeader(name = "X-Hub-Signature-256", required = false) String sign) {
        if (!WhatsAppRules.signedByMeta(secret, body, sign)) { ProcessLog.warn(ProcessLog.JAVA, "whatsapp.webhook", "refused: not signed by Meta (or WHATSAPP_APP_SECRET is not set)"); return ResponseEntity.status(403).body("refused"); }
        try {
            for (JsonNode e : JSON.readTree(body).path("entry")) for (JsonNode c : e.path("changes")) for (JsonNode m : c.path("value").path("messages"))
                answer(m.path("id").asText(""), m.path("from").asText("").replaceAll("\\D", ""), m.path("text").path("body").asText(""));
        } catch (java.io.IOException | RuntimeException e) { ProcessLog.warn(ProcessLog.JAVA, "whatsapp.webhook", "message not understood: " + e.getClass().getSimpleName()); }
        return ResponseEntity.ok("ok");
    }

    private void answer(String id, String from, String text) {
        if (from.length() < 10 || from.length() > 15 || id.isBlank()) return;
        String key = "wa:" + UUID.nameUUIDFromBytes(id.getBytes());                 // Meta repeats a call it is unsure about: answered once
        if (outbox.existsByDedupeKey(key + ":p")) return;
        gate.heardFrom(from, WhatsAppRules.stop(text));
        if (WhatsAppRules.stop(text)) { ProcessLog.info(ProcessLog.JAVA, "whatsapp.stop", "a customer wrote STOP - no more WhatsApp messages"); return; }
        Optional<Booking> b = WhatsAppRules.orderRef(text).flatMap(r -> bookings.findByBusinessDateAndTokenNo(today(), r.token()).filter(x -> x.getCustomerKey() != null && x.getCustomerKey().startsWith(r.keyStart())));
        String say = b.map(x -> ContactRules.orderText(props.name(), BookingService.view(x), publicUrl)).orElse("Welcome to " + props.name() + ", Kollegala. Open 6 AM to 10 PM."
                + (publicUrl.startsWith("https") ? " Order here: " + publicUrl : "") + " Write STOP for no more messages.");
        String picture = null;
        if (b.isPresent()) try { picture = gate.keepPicture(TokenCard.png(props.name(), b.get())); } catch (Exception | LinkageError e) { ProcessLog.warn(ProcessLog.JAVA, "whatsapp.card", "text only, no picture: " + e.getClass().getSimpleName()); }
        dispatch.enqueueWhatsApp("WA_REPLY", from, picture, say, key);
    }

    private LocalDate today() { return BusinessRules.nowIndia(clock).toLocalDate(); }

    @GetMapping("/api/staff/v9/whatsapp")
    public Map<String, Object> state() {
        List<Map<String, Object>> orders = bookingService.forDay(today()).stream().filter(b -> b.phone() != null && !b.phone().isBlank())
                .sorted(Comparator.comparingInt(Dto.BookingView::tokenNo).reversed()).limit(12)
                .map(b -> Map.<String, Object>of("token", b.tokenNo(), "phone", b.phone(), "link", WhatsAppRules.chatLink(b.phone(), ContactRules.orderText(props.name(), b, publicUrl)))).toList();
        return Map.of("cloud", channel.ready(), "webhook", !secret.isBlank() && !verify.isBlank(), "left", gate.left(), "limit", gate.limit(), "orders", orders);
    }

    @PostMapping("/api/staff/v9/whatsapp/picture")
    public Map<String, Object> picture(@RequestParam String phone, @RequestParam(defaultValue = "") String caption, @RequestParam MultipartFile file) throws Exception {
        if (!channel.ready()) throw ApiException.bad("WA_OFF", "WhatsApp is not set up yet - run Setup_Keys.bat");
        if (!channel.accepts(phone)) throw ApiException.bad("WA_WINDOW", "This customer has not written to the hotel's WhatsApp in the last 24 hours - use the green WhatsApp button instead");
        if (file.getSize() > 5_000_000) throw ApiException.bad("BAD_FILE", "The picture is larger than 5 MB");
        var img = ImageIO.read(file.getInputStream());
        if (img == null) throw ApiException.bad("BAD_FILE", "Choose a PNG or JPG picture");
        ByteArrayOutputStream o = new ByteArrayOutputStream(); ImageIO.write(img, "png", o);
        dispatch.enqueueWhatsApp("WA_PICTURE", phone, gate.keepPicture(o.toByteArray()), caption.length() > 900 ? caption.substring(0, 900) : caption, null);
        return Map.of("ok", true);
    }
}
