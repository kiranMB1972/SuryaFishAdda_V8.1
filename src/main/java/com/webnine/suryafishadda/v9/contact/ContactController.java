package com.webnine.suryafishadda.v9.contact;

import org.springframework.web.bind.annotation.*;
import java.util.Map;

/** V9.0: GET /api/v9/contact/{key} -> {emailReady, email, whatsapp link}; POST {"email":"..."} -> the order is mailed now and again when paid. */
@RestController
public class ContactController {
    private final ContactService svc;
    public ContactController(ContactService svc) { this.svc = svc; }
    public record Email(String email) { }
    @GetMapping("/api/v9/contact/{key}") public Map<String, Object> view(@PathVariable String key) { return svc.view(key); }
    @PostMapping("/api/v9/contact/{key}") public Map<String, Object> email(@PathVariable String key, @RequestBody Email e) { return svc.email(key, e == null ? null : e.email()); }
}
