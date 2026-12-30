package com.onekhesi.auction.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

/** One auction listing exactly as it was seen on screen. */
public class Listing {
    public String itemId = "";
    public String name = "";
    public int quantity = 1;
    public String seller = "unknown";
    public double price;
    /** Seconds left at the moment of lastSeen, or -1 if the tooltip did not show it. */
    public long secondsLeft = -1;
    public long firstSeen;
    public long lastSeen;
    public String rarity = "COMMON";
    public TreeMap<String, Integer> enchants = new TreeMap<>();
    public List<String> lore = new ArrayList<>();

    public double unitPrice() {
        return price / Math.max(1, quantity);
    }

    /** Estimated time left now, counted down from the last observation. -1 if unknown. */
    public long remaining(long now) {
        if (secondsLeft < 0) return -1;
        return Math.max(0, secondsLeft - (now - lastSeen) / 1000);
    }

    /** Items with different names or enchantments are priced separately. */
    public String itemKey() {
        return itemId + "|" + name.toLowerCase(Locale.ROOT) + "|" + enchants;
    }

    /** DonutSMP does not expose a listing id, so this is the best available identity. */
    public String listingKey() {
        return seller + "|" + itemKey() + "|" + quantity + "|" + price;
    }

    public String enchantText() {
        StringBuilder b = new StringBuilder();
        enchants.forEach((id, level) -> {
            if (b.length() > 0) b.append(", ");
            b.append(id.replace('_', ' ')).append(' ').append(level);
        });
        return b.toString();
    }
}
