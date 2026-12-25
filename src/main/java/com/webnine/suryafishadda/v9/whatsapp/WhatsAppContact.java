package com.webnine.suryafishadda.v9.whatsapp;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Who wrote to the hotel's WhatsApp number, and when (table whatsapp_contact). */
@Entity
@Table(name = "whatsapp_contact")
public class WhatsAppContact {
    @Id @Column(length = 16) private String phone;
    @Column(name = "last_in_at", nullable = false) private LocalDateTime lastInAt;
    private boolean optedOut;
    protected WhatsAppContact() { }
    public WhatsAppContact(String phone, LocalDateTime at) { this.phone = phone; this.lastInAt = at; }
    public String getPhone() { return phone; }
    public LocalDateTime getLastInAt() { return lastInAt; }
    public void setLastInAt(LocalDateTime t) { this.lastInAt = t; }
    public boolean isOptedOut() { return optedOut; }
    public void setOptedOut(boolean b) { this.optedOut = b; }
}
