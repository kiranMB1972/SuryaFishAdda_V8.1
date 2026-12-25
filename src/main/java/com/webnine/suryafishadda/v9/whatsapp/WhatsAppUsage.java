package com.webnine.suryafishadda.v9.whatsapp;

import jakarta.persistence.*;

/** WhatsApp messages sent in one month (table whatsapp_usage). */
@Entity
@Table(name = "whatsapp_usage")
public class WhatsAppUsage {
    @Id @Column(name = "month_key", length = 7) private String monthKey;
    private int sentCount;
    protected WhatsAppUsage() { }
    public WhatsAppUsage(String monthKey) { this.monthKey = monthKey; }
    public int getSentCount() { return sentCount; }
    public void add() { sentCount++; }
}
