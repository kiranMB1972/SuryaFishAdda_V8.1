package com.webnine.suryafishadda.v9.contact;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Optional e-mail address of one booking (table booking_contact; the booking table is not touched). */
@Entity
@Table(name = "booking_contact")
public class BookingContact {
    @Id @Column(name = "customer_key", length = 36) private String customerKey;
    @Column(length = 120) private String email;
    private LocalDateTime updatedAt;
    protected BookingContact() { }
    public BookingContact(String key) { this.customerKey = key; }
    public String getEmail() { return email; }
    public void set(String email, LocalDateTime at) { this.email = email; this.updatedAt = at; }
}
