package com.webnine.suryafishadda.v9.contact;

import com.webnine.suryafishadda.service.Dto;
import com.webnine.suryafishadda.v4.bill.BillRules;

import java.util.stream.Collectors;

/** V9.0 pure: the order as plain text for e-mail and WhatsApp. */
public interface ContactRules {
    static String orderText(String hotel, Dto.BookingView b, String publicUrl) {
        String items = b.items().stream().map(i -> i.qty() + " x " + i.nameEn() + "  Rs " + i.lineTotal()).collect(Collectors.joining("\n"));
        String base = BillRules.cleanBase(publicUrl);
        String t = hotel + "\nToken " + b.tokenNo() + " - " + b.status().replace('_', ' ') + "\n" + (items.length() > 600 ? items.substring(0, 600) + " ..." : items)
                + "\nTotal Rs " + b.grandTotal() + (b.paid() ? " - PAID" : " - to pay")
                + (b.paid() && base.startsWith("https") ? "\nBill: " + BillRules.billUrl(base, b.customerKey()) : "") + "\nThank you.";
        return t.length() > 990 ? t.substring(0, 990) : t;
    }
}
