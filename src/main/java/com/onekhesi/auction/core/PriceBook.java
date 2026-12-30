package com.onekhesi.auction.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Price history built only from what you saw, your own chat sales, and what you typed. */
public class PriceBook {
    public enum Source { ASKING, SALE, MANUAL }

    public record Point(long time, double unitPrice, Source source, String ref) {}

    public record Stats(int count, double average, double median, double low, double high, double trendPercent) {}

    public static class Item {
        public String label = "";
        public List<Point> points = new ArrayList<>();
    }

    public Map<String, Item> items = new LinkedHashMap<>();

    /** Records a point. The same listing (ref) is only ever counted once. */
    public boolean add(String key, String label, Point point, int maxPoints) {
        Item item = items.computeIfAbsent(key, k -> new Item());
        item.label = label;
        if (point.ref() != null && item.points.stream().anyMatch(p -> point.ref().equals(p.ref()))) return false;
        item.points.add(point);
        while (item.points.size() > Math.max(10, maxPoints)) item.points.remove(0);
        return true;
    }

    /** excludeRef keeps a listing from being compared against itself. */
    public Stats stats(String key, String excludeRef, boolean includeManual) {
        Item item = items.get(key);
        if (item == null) return null;
        List<Point> used = new ArrayList<>();
        for (Point p : item.points) {
            if (!includeManual && p.source() == Source.MANUAL) continue;
            if (excludeRef != null && excludeRef.equals(p.ref())) continue;
            used.add(p);
        }
        if (used.isEmpty()) return null;
        used.sort(Comparator.comparingLong(Point::time));
        double sum = 0;
        for (Point p : used) sum += p.unitPrice();
        double[] sorted = used.stream().mapToDouble(Point::unitPrice).sorted().toArray();
        double trend = 0;
        if (used.size() >= 4) {
            int half = used.size() / 2;
            double before = median(used.subList(0, half).stream().mapToDouble(Point::unitPrice).sorted().toArray());
            double after = median(used.subList(half, used.size()).stream().mapToDouble(Point::unitPrice).sorted().toArray());
            if (before > 0) trend = (after - before) / before * 100;
        }
        return new Stats(used.size(), sum / used.size(), median(sorted), sorted[0], sorted[sorted.length - 1], trend);
    }

    private static double median(double[] sorted) {
        int n = sorted.length;
        return n % 2 == 1 ? sorted[n / 2] : (sorted[n / 2 - 1] + sorted[n / 2]) / 2;
    }
}
