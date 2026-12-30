package com.onekhesi.auction.core;

import java.util.ArrayList;
import java.util.List;

/** Everything saved to config/onekhesi/config.json. */
public class Config {
    public int themeIndex = 0;
    public Theme custom = new Theme();
    public boolean lightMode = false;
    public int opacity = 94;          // percent
    public double scale = 1.0;
    public int cornerRadius = 5;
    public int rowHeight = 26;
    public int rowGap = 3;
    public int offsetX = 0;
    public int offsetY = 0;
    public boolean animations = true;
    public int font = 0;              // 0 default, 1 uniform, 2 enchanting

    public boolean onlyOnDonut = true;
    public String serverMatch = "donutsmp";
    public String screenTitleMatch = "(?i)auction";
    public String screenTitleIgnore = "(?i)confirm";

    public boolean includeManualInStats = true;
    public int maxPointsPerItem = 500;
    public int listingExpiryMinutes = 30;
    public int toastSeconds = 5;
    public boolean hologram = true;
    public boolean hologramRight = true;

    public ListingParser.Patterns patterns = new ListingParser.Patterns();
    public Filters filters = new Filters();
    public List<String> watchlist = new ArrayList<>();
    public List<Filters.PriceRange> priceRanges = new ArrayList<>(List.of(
            new Filters.PriceRange("Any price", 0, 0),
            new Filters.PriceRange("Under $10K", 0, 10_000),
            new Filters.PriceRange("$10K - $1M", 10_000, 1_000_000),
            new Filters.PriceRange("$1M+", 1_000_000, 0)));

    public Theme theme() {
        Theme t = themeIndex == Theme.NAMES.length - 1 ? custom : Theme.preset(themeIndex);
        return lightMode ? t.light() : t;
    }

    /** Repairs values that a hand-edited file could break. */
    public Config sanitize() {
        if (custom == null) custom = new Theme();
        if (patterns == null) patterns = new ListingParser.Patterns();
        if (filters == null) filters = new Filters();
        if (filters.sort == null) filters.sort = Filters.Sort.CHEAPEST;
        if (filters.category == null) filters.category = Filters.Category.ALL;
        if (watchlist == null) watchlist = new ArrayList<>();
        if (priceRanges == null) priceRanges = new ArrayList<>();
        themeIndex = Math.floorMod(themeIndex, Theme.NAMES.length);
        opacity = clamp(opacity, 30, 100);
        scale = Math.max(0.6, Math.min(1.6, scale));
        cornerRadius = clamp(cornerRadius, 0, 10);
        rowHeight = clamp(rowHeight, 22, 40);
        rowGap = clamp(rowGap, 0, 10);
        toastSeconds = clamp(toastSeconds, 1, 30);
        return this;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
