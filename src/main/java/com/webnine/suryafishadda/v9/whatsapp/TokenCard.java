package com.webnine.suryafishadda.v9.whatsapp;

import com.webnine.suryafishadda.domain.Booking;
import com.webnine.suryafishadda.service.BusinessRules;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** V9.0 - the token card as a small PNG for WhatsApp (purple and gold like the app; English text). Java only, no library. */
public final class TokenCard {
    public static byte[] png(String hotel, Booking b) throws IOException {
        int w = 720, rows = Math.min(b.getItems().size(), 12), h = 420 + rows * 36;
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, new Color(0x4a1677), 0, h, new Color(0x1b0a3d))); g.fillRect(0, 0, w, h);
            Color gold = new Color(0xffd76a);
            g.setColor(gold); g.setStroke(new BasicStroke(4)); g.drawRoundRect(14, 14, w - 28, h - 28, 28, 28);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34)); g.drawString(hotel, 44, 72);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 22)); g.setColor(Color.WHITE); g.drawString(BusinessRules.format(b.getBookedAt()), 44, 108);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 24)); g.drawString("Your token", 44, 162);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 96)); g.setColor(gold); g.drawString(String.valueOf(b.getTokenNo()), 44, 250);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24)); right(g, b.getStatus().name().replace('_', ' '), w - 44, 162);
            right(g, b.isPaid() ? "PAID" : "TO PAY", w - 44, 198);
            int y = 300; g.setColor(Color.WHITE); g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 24));
            for (int i = 0; i < rows; i++) { var it = b.getItems().get(i); g.drawString(it.getQty() + " x " + it.getNameEn(), 44, y); right(g, "Rs " + it.getLineTotal(), w - 44, y); y += 36; }
            y += 14; g.setColor(gold); g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30)); g.drawString("Total", 44, y); right(g, "Rs " + b.getGrandTotal(), w - 44, y);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16)); g.setColor(new Color(0xd9c8f0)); g.drawString("Powered by: WebNine Technology, Kollegal", 44, h - 36);
        } finally { g.dispose(); }
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        ImageIO.write(im, "png", o);
        return o.toByteArray();
    }
    private static void right(Graphics2D g, String s, int x, int y) { g.drawString(s, x - g.getFontMetrics().stringWidth(s), y); }
    private TokenCard() { }
}
