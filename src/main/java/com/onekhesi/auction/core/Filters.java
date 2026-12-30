package com.onekhesi.auction.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Search, filtering and sorting. */
public class Filters {
    public enum Sort {
        CHEAPEST("Cheapest"), EXPENSIVE("Most expensive"), UNIT_LOW("Lowest each"), UNIT_HIGH("Highest each"),
        NEWEST("Newest seen"), ENDING("Ending soon"), QTY_HIGH("Most quantity"), QTY_LOW("Least quantity"), SELLER("Seller A-Z");

        public final String label;

        Sort(String label) {
            this.label = label;
        }
    }

    public enum Category {
        ALL, WEAPONS, TOOLS, ARMOR, BLOCKS_AND_OTHER, FOOD, POTIONS, BOOKS, SPAWNERS;

        public static Category of(String itemId) {
            String id = itemId.substring(itemId.indexOf(':') + 1);
            if (id.contains("spawner")) return SPAWNERS;
            if (id.endsWith("_sword") || id.endsWith("bow") || id.equals("mace") || id.equals("trident") || id.endsWith("_spear")) return WEAPONS;
            if (id.endsWith("_pickaxe") || id.endsWith("_axe") || id.endsWith("_shovel") || id.endsWith("_hoe")
                    || id.equals("shears") || id.equals("fishing_rod")) return TOOLS;
            if (id.endsWith("_helmet") || id.endsWith("_chestplate") || id.endsWith("_leggings") || id.endsWith("_boots")
                    || id.equals("elytra") || id.equals("shield")) return ARMOR;
            if (id.contains("potion")) return POTIONS;
            if (id.endsWith("book")) return BOOKS;
            if (id.contains("apple") || id.contains("carrot") || id.startsWith("cooked_") || id.equals("bread")) return FOOD;
            return BLOCKS_AND_OTHER;
        }
    }

    public static class PriceRange {
        public String name;
        public double min;
        public double max;

        public PriceRange(String name, double min, double max) {
            this.name = name;
            this.min = min;
            this.max = max;
        }
    }

    public String search = "";
    public String seller = "";
    public String enchant = "";
    public double minPrice = 0;
    public double maxPrice = 0; // 0 = no limit
    public Category category = Category.ALL;
    public Sort sort = Sort.CHEAPEST;
    public double hideAbove = 0; // 0 = off
    public List<String> hiddenItems = new ArrayList<>();
    public List<String> onlyItems = new ArrayList<>();

    private static boolean has(String haystack, String needle) {
        return haystack.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT).trim());
    }

    private static boolean matchesAny(Listing l, List<String> terms) {
        for (String t : terms) {
            // "=Name" (added by the x button) hides that exact name only
            if (t.startsWith("=")) {
                if (l.name.equalsIgnoreCase(t.substring(1))) return true;
            } else if (!t.isBlank() && (has(l.name, t) || has(l.itemId, t))) {
                return true;
            }
        }
        return false;
    }

    public boolean matches(Listing l) {
        if (!search.isBlank() && !has(l.name, search) && !has(l.itemId.replace('_', ' '), search)) return false;
        if (!seller.isBlank() && !has(l.seller, seller)) return false;
        if (!enchant.isBlank()) {
            // "sharpness" matches any level, "sharpness 5" requires at least level 5
            String[] parts = enchant.trim().toLowerCase(Locale.ROOT).split("\\s+");
            int level = 0;
            int words = parts.length;
            if (words > 1 && parts[words - 1].matches("\\d{1,3}")) level = Integer.parseInt(parts[--words]);
            String want = String.join("_", java.util.Arrays.copyOf(parts, words));
            int min = level;
            if (l.enchants.entrySet().stream().noneMatch(e -> e.getKey().contains(want) && e.getValue() >= min)) return false;
        }
        if (l.price < minPrice || (maxPrice > 0 && l.price > maxPrice)) return false;
        if (hideAbove > 0 && l.price > hideAbove) return false;
        if (category != Category.ALL && Category.of(l.itemId) != category) return false;
        if (matchesAny(l, hiddenItems)) return false;
        return onlyItems.stream().allMatch(String::isBlank) || matchesAny(l, onlyItems);
    }

    public Comparator<Listing> comparator(long now) {
        Comparator<Listing> c = switch (sort) {
            case CHEAPEST -> Comparator.comparingDouble(l -> l.price);
            case EXPENSIVE -> Comparator.<Listing>comparingDouble(l -> l.price).reversed();
            case UNIT_LOW -> Comparator.comparingDouble(Listing::unitPrice);
            case UNIT_HIGH -> Comparator.comparingDouble(Listing::unitPrice).reversed();
            case NEWEST -> Comparator.<Listing>comparingLong(l -> l.firstSeen).reversed();
            case ENDING -> Comparator.comparingLong(l -> l.secondsLeft < 0 ? Long.MAX_VALUE : l.remaining(now));
            case QTY_HIGH -> Comparator.<Listing>comparingInt(l -> l.quantity).reversed();
            case QTY_LOW -> Comparator.comparingInt(l -> l.quantity);
            case SELLER -> Comparator.comparing(l -> l.seller, String.CASE_INSENSITIVE_ORDER);
        };
        return c.thenComparing(Listing::listingKey);
    }

    public List<Listing> apply(Iterable<Listing> all, long now) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : all) if (matches(l)) out.add(l);
        out.sort(comparator(now));
        return out;
    }
}
