package com.onekhesi.auction.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Turns tooltip and chat lines into data. The default patterns are best guesses and are
 * editable in config.json because DonutSMP can change its wording at any time.
 */
public final class ListingParser {
    public static class Patterns {
        public String price = "(?i)\\bprice\\s*:?\\s*\\$?\\s*([0-9][0-9,]*(?:\\.[0-9]+)?\\s*[kmbt]?)\\b";
        public String seller = "(?i)\\bseller\\s*:?\\s*(\\.?[A-Za-z0-9_]{1,16})";
        public String timeLeft = "(?i)\\b(?:time\\s*left|expires(?:\\s*in)?|ends\\s*in)\\s*:?\\s*(.+)$";
        /** Groups: 1 buyer, 2 quantity (optional), 3 item, 4 total. */
        public String soldChat = "(?i)^(\\.?\\w{1,16}) bought your (?:(\\d+)x? )?(.+?) for \\$([0-9.,]+[kmbt]?)";
        /** Groups: 1 quantity (optional), 2 item, 3 total. */
        public String boughtChat = "(?i)^you bought (?:(\\d+)x? )?(.+?)(?: from \\.?\\w+)? for \\$([0-9.,]+[kmbt]?)";
    }

    public record Sale(String item, int quantity, double total) {}

    private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ";
    private static final String PLAIN = "abcdefghijklmnopqrstuvwyz";
    private static final Pattern DURATION = Pattern.compile("(\\d+)\\s*([dhms])");

    private ListingParser() {}

    /** Removes colour codes and converts the small-caps letters many servers use. */
    public static String normalize(String line) {
        String s = line.replaceAll("§.", "");
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int at = SMALL_CAPS.indexOf(c);
            b.append(at >= 0 ? PLAIN.charAt(at) : c);
        }
        return b.toString().trim();
    }

    public static long parseDuration(String text) {
        Matcher m = DURATION.matcher(text.toLowerCase());
        long total = 0;
        boolean found = false;
        while (m.find()) {
            found = true;
            long n = Long.parseLong(m.group(1));
            total += switch (m.group(2)) {
                case "d" -> n * 86400;
                case "h" -> n * 3600;
                case "m" -> n * 60;
                default -> n;
            };
        }
        return found ? total : -1;
    }

    private static Matcher find(String regex, String line) {
        try {
            Matcher m = Pattern.compile(regex).matcher(line);
            return m.find() ? m : null;
        } catch (PatternSyntaxException e) {
            return null; // a broken custom pattern must never crash the game
        }
    }

    /** Fills price, seller and time. Returns false if the lines are not a listing. */
    public static boolean parseLore(List<String> lore, Patterns p, Listing out) {
        boolean priced = false;
        for (String raw : lore) {
            String line = normalize(raw);
            Matcher m;
            if (!priced && (m = find(p.price, line)) != null && m.groupCount() >= 1) {
                double v = Money.parse(m.group(1));
                if (v >= 0) {
                    out.price = v;
                    priced = true;
                }
            }
            if ((m = find(p.seller, line)) != null && m.groupCount() >= 1) out.seller = m.group(1);
            if ((m = find(p.timeLeft, line)) != null && m.groupCount() >= 1) out.secondsLeft = parseDuration(m.group(1));
        }
        return priced;
    }

    /** Returns null unless the chat line reports one of your own sales or purchases. */
    public static Sale parseChat(String message, Patterns p) {
        String line = normalize(message);
        Matcher m = find(p.soldChat, line);
        if (m != null && m.groupCount() >= 4) return sale(m.group(3), m.group(2), m.group(4));
        m = find(p.boughtChat, line);
        if (m != null && m.groupCount() >= 3) return sale(m.group(2), m.group(1), m.group(3));
        return null;
    }

    private static Sale sale(String item, String qty, String total) {
        double v = Money.parse(total);
        int q = 1;
        if (qty != null) {
            try {
                q = Math.max(1, Integer.parseInt(qty));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return v < 0 ? null : new Sale(item.trim(), q, v);
    }
}
