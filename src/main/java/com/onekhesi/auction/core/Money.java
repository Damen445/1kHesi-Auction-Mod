package com.onekhesi.auction.core;

import java.util.Locale;

/** Parses and formats DonutSMP style amounts such as "1,250", "3.5M" or "$2B". */
public final class Money {
    private Money() {}

    /** Returns -1 when the text is not a valid amount. */
    public static double parse(String text) {
        if (text == null) return -1;
        String s = text.replace("$", "").replace(",", "").replace(" ", "").toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return -1;
        double mult = 1;
        switch (s.charAt(s.length() - 1)) {
            case 'k' -> mult = 1e3;
            case 'm' -> mult = 1e6;
            case 'b' -> mult = 1e9;
            case 't' -> mult = 1e12;
            default -> { }
        }
        if (mult != 1) s = s.substring(0, s.length() - 1);
        if (!s.matches("\\d+(\\.\\d+)?")) return -1;
        return Double.parseDouble(s) * mult;
    }

    public static String format(double v) {
        if (v < 0) return "?";
        String[] suffix = {"", "K", "M", "B", "T"};
        int i = 0;
        while (v >= 999.995 && i < suffix.length - 1) {
            v /= 1000;
            i++;
        }
        String n = String.format(Locale.ROOT, "%.2f", v).replaceAll("\\.?0+$", "");
        return "$" + n + suffix[i];
    }
}
