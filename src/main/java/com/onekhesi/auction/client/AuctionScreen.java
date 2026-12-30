package com.onekhesi.auction.client;

import com.onekhesi.auction.core.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public class AuctionScreen extends Screen {
    private static final int W = 460, H = 280;
    private static final String[] TABS = {"Listings", "Watchlist", "Prices", "Settings"};
    private static final String[] FONTS = {"Default", "Uniform", "Enchanting"};
    private static int tab = 0;

    private final Ui ui = new Ui();
    private final long opened = System.currentTimeMillis();
    private float scale = 1;
    private int originX, originY;
    private int scroll, colorSlot = 6;
    private String selectedItem;
    private String watchInput = "";
    private String trackInput = "";

    public AuctionScreen() {
        super(Component.literal(Ui.TITLE));
    }

    private Config config() {
        return Data.config;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        Data.markDirty();
        Data.saveIfDirty();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        scale = (float) Math.min(config().scale, Math.min((width - 8.0) / W, (height - 8.0) / H));
        double in = config().animations ? Math.min(1, (System.currentTimeMillis() - opened) / 160.0) : 1;
        originX = (int) ((width - W * scale) / 2) + config().offsetX;
        originY = (int) ((height - H * scale) / 2 + (1 - in) * 12) + config().offsetY;

        ui.begin(g, (int) ((mouseX - originX) / scale), (int) ((mouseY - originY) / scale), partialTick);
        g.pose().pushMatrix();
        g.pose().translate(originX, originY);
        g.pose().scale(scale);

        int r = config().cornerRadius;
        Ui.round(g, -1, -1, W + 2, H + 2, r + 1, ui.alpha(ui.theme.border));
        Ui.round(g, 0, 0, W, H, r, ui.alpha(ui.theme.background));
        // title stays light green on every theme
        Component title = ui.styled(Ui.TITLE).copy().withStyle(s -> s.withBold(true));
        if (config().lightMode) Ui.round(g, (W - font.width(title)) / 2 - 6, 4, font.width(title) + 12, 15, r, 0xFF17171C);
        g.drawString(font, title, (W - font.width(title)) / 2, 8, Ui.TITLE_GREEN, true);
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            ui.button(8 + i * 112, 22, 108, 16, TABS[i], tab == i, () -> {
                tab = index;
                scroll = 0;
                setFocused(null);
            });
        }
        switch (tab) {
            case 0 -> listings();
            case 1 -> watchlist();
            case 2 -> priceTab();
            default -> settings();
        }
        if (ui.tooltip != null) drawTooltip();
        g.pose().popMatrix();
        Toasts.render(g);
    }

    private void drawTooltip() {
        int w = 0;
        for (Component c : ui.tooltip) w = Math.max(w, font.width(c));
        int h = ui.tooltip.size() * 10 + 6;
        int x = Math.min(ui.mouseX + 10, W - w - 10);
        int y = Math.min(ui.mouseY + 10, H - h - 2);
        Ui.round(ui.g, x - 1, y - 1, w + 10, h + 2, config().cornerRadius, 0xFF000000 | ui.theme.accent);
        Ui.round(ui.g, x, y, w + 8, h, config().cornerRadius, 0xFF000000 | ui.theme.panel);
        for (int i = 0; i < ui.tooltip.size(); i++) {
            ui.g.drawString(font, ui.tooltip.get(i), x + 4, y + 4 + i * 10, 0xFF000000 | ui.theme.text, false);
        }
    }

    private static <E extends Enum<E>> E next(E value) {
        E[] all = value.getDeclaringClass().getEnumConstants();
        return all[(value.ordinal() + 1) % all.length];
    }

    private static String amount(double v) {
        return v <= 0 ? "" : Money.format(v);
    }

    private static double parseAmount(String s) {
        return Math.max(0, Money.parse(s));
    }

    private static String age(long millis) {
        long s = millis / 1000;
        return s < 60 ? s + "s" : s < 3600 ? (s / 60) + "m" : (s / 3600) + "h";
    }

    private static String left(long s) {
        if (s < 0) return "?";
        return s >= 86400 ? (s / 86400) + "d " + (s % 86400 / 3600) + "h" : s >= 3600 ? (s / 3600) + "h " + (s % 3600 / 60) + "m" : (s / 60) + "m " + (s % 60) + "s";
    }

    private static ItemStack iconFor(Listing l) {
        ItemStack stack = Data.icon(l);
        if (!stack.isEmpty()) return stack;
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(l.itemId)), l.quantity);
    }

    private void listings() {
        Filters f = config().filters;
        ui.field("search", 8, 43, 110, f.search, "Item name", s -> f.search = s);
        ui.field("seller", 122, 43, 80, f.seller, "Seller", s -> f.seller = s);
        ui.field("enchant", 206, 43, 90, f.enchant, "Enchant [lvl]", s -> f.enchant = s);
        ui.field("min", 300, 43, 50, amount(f.minPrice), "Min", s -> f.minPrice = parseAmount(s));
        ui.field("max", 354, 43, 50, amount(f.maxPrice), "Max", s -> f.maxPrice = parseAmount(s));

        ui.button(8, 60, 112, 14, "Sort: " + f.sort.label, false, () -> f.sort = next(f.sort));
        ui.button(124, 60, 130, 14, "Type: " + f.category.name().toLowerCase(Locale.ROOT).replace('_', ' '), false, () -> f.category = next(f.category));
        List<Filters.PriceRange> ranges = config().priceRanges;
        String rangeName = ranges.stream().filter(p -> p.min == f.minPrice && p.max == f.maxPrice).map(p -> p.name).findFirst().orElse("Custom");
        ui.button(258, 60, 110, 14, "Range: " + rangeName, false, () -> {
            if (ranges.isEmpty()) return;
            int i = 0;
            for (int k = 0; k < ranges.size(); k++) if (ranges.get(k).name.equals(rangeName)) i = (k + 1) % ranges.size();
            f.minPrice = ranges.get(i).min;
            f.maxPrice = ranges.get(i).max;
        });
        ui.button(372, 60, 80, 14, "Unhide all", false, () -> f.hiddenItems.clear());

        long now = System.currentTimeMillis();
        List<Listing> list = f.apply(Data.listings.values(), now);
        int rh = config().rowHeight, step = rh + config().rowGap, top = 78, rows = (H - 16 - top) / step;
        scroll = Math.max(0, Math.min(scroll, list.size() - rows));
        if (list.isEmpty()) ui.sub("Nothing to show. Open /ah and browse, or loosen your filters.", 12, top + 8);

        for (int i = 0; i < rows && i + scroll < list.size(); i++) {
            Listing l = list.get(i + scroll);
            int y = top + i * step, mid = y + (rh - 8) / 2;
            boolean hovered = ui.over(8, y, 444, rh);
            Ui.round(ui.g, 8, y, 444, rh, config().cornerRadius, ui.alpha(hovered ? ui.theme.button : ui.theme.panel));
            if (Data.watched(l)) ui.g.fill(8, y + 4, 10, y + rh - 4, 0xFFFFC83D);
            ItemStack stack = iconFor(l);
            ui.g.renderItem(stack, 14, y + (rh - 16) / 2);
            ui.g.renderItemDecorations(font, stack, 14, y + (rh - 16) / 2);
            int rarity = switch (l.rarity) {
                case "UNCOMMON" -> 0xE8D44D;
                case "RARE" -> 0x4FD8E8;
                case "EPIC" -> 0xE27BFF;
                default -> ui.theme.text;
            };
            ui.text(ui.fit(l.name + (l.enchants.isEmpty() ? "" : " *"), 110), 34, mid, rarity);
            ui.sub(ui.fit(l.seller, 68), 148, mid);
            ui.text(Money.format(l.price), 220, mid);
            ui.sub(Money.format(l.unitPrice()) + " ea", 268, mid);
            ui.sub(left(l.remaining(now)), 332, mid);
            ui.button(394, y + (rh - 14) / 2, 14, 14, "H", Hologram.isPinned(l), () -> Hologram.pick(l, stack));
            ui.button(408, y + (rh - 14) / 2, 14, 14, "★", Data.watched(l), () -> toggleWatch(l.name));
            ui.button(422, y + (rh - 14) / 2, 14, 14, "~", false, () -> {
                selectedItem = l.itemKey();
                tab = 2;
                scroll = 0;
            });
            ui.button(436, y + (rh - 14) / 2, 14, 14, "x", false, () -> f.hiddenItems.add("=" + l.name));
            if (hovered && ui.mouseX < 394) ui.tooltip = describe(l, now);
        }
        ui.sub(list.size() + " shown. Only listings that appeared on your screen; some may be sold.", 8, H - 12);
    }

    private List<Component> describe(Listing l, long now) {
        List<Component> out = new ArrayList<>();
        out.add(Component.literal(l.name + " x" + l.quantity));
        out.add(Component.literal("Seller: " + l.seller));
        out.add(Component.literal("Total " + Money.format(l.price) + ", " + Money.format(l.unitPrice()) + " each"));
        if (!l.enchants.isEmpty()) out.add(Component.literal(l.enchantText()));
        out.add(Component.literal("Time left (estimate): " + left(l.remaining(now))));
        out.add(Component.literal("Last seen " + age(now - l.lastSeen) + " ago"));
        return out;
    }

    private void toggleWatch(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        boolean removed = config().watchlist.removeIf(w -> !w.isBlank() && lower.contains(w.toLowerCase(Locale.ROOT)));
        if (!removed) config().watchlist.add(name);
    }

    private void watchlist() {
        ui.field("watch", 8, 43, 200, watchInput, "Item name to watch", s -> watchInput = s);
        ui.button(212, 43, 40, 14, "Add", false, () -> {
            if (!watchInput.isBlank()) config().watchlist.add(watchInput.trim());
            watchInput = "";
            setFocused(null);
        });
        List<String> items = config().watchlist;
        scroll = Math.max(0, Math.min(scroll, items.size() - 10));
        for (int i = 0; i < 10 && i + scroll < items.size(); i++) {
            String name = items.get(i + scroll);
            int y = 62 + i * 20;
            Ui.round(ui.g, 8, y, 444, 18, config().cornerRadius, ui.alpha(ui.theme.panel));
            ui.text(ui.fit(name, 160), 14, y + 5);
            Listing best = Data.listings.values().stream()
                    .filter(l -> l.name.toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT)))
                    .min(Comparator.comparingDouble(Listing::unitPrice)).orElse(null);
            ui.sub(best == null ? "not seen recently" : "lowest seen " + Money.format(best.unitPrice()) + " ea", 182, y + 5);
            ui.button(408, y + 2, 40, 14, "Remove", false, () -> items.remove(name));
        }
    }

    private void priceTab() {
        List<String> keys = new ArrayList<>(Data.prices.items.keySet());
        keys.sort(Comparator.comparing((String k) -> Data.prices.items.get(k).label, String.CASE_INSENSITIVE_ORDER));
        if (selectedItem == null && !keys.isEmpty()) selectedItem = keys.get(0);
        ui.field("track", 8, 43, 110, trackInput, "New item name", s -> trackInput = s);
        ui.button(122, 43, 30, 14, "Add", false, () -> {
            if (trackInput.isBlank()) return;
            String label = trackInput.trim();
            selectedItem = "chat|" + label.toLowerCase(Locale.ROOT) + "|{}";
            Data.prices.items.computeIfAbsent(selectedItem, k -> new PriceBook.Item()).label = label;
            trackInput = "";
            setFocused(null);
        });
        scroll = Math.max(0, Math.min(scroll, keys.size() - 13));
        for (int i = 0; i < 13 && i + scroll < keys.size(); i++) {
            String key = keys.get(i + scroll);
            String label = Data.prices.items.get(key).label + (key.endsWith("|{}") ? "" : " *");
            ui.button(8, 61 + i * 16, 144, 14, label, key.equals(selectedItem), () -> selectedItem = key);
        }
        PriceBook.Item item = selectedItem == null ? null : Data.prices.items.get(selectedItem);
        if (item == null) {
            ui.sub("Browse /ah or add an item to start tracking.", 162, 64);
            return;
        }
        ui.text(ui.fit(item.label, 220), 162, 46, ui.theme.accent);
        ui.button(398, 43, 54, 14, "Delete", false, () -> {
            Data.prices.items.remove(selectedItem);
            selectedItem = null;
        });
        PriceBook.Stats s = Data.prices.stats(selectedItem, null, config().includeManualInStats);
        if (s != null) {
            ui.text("Average " + Money.format(s.average()), 162, 62);
            ui.text("Median " + Money.format(s.median()), 262, 62);
            ui.text("Lowest " + Money.format(s.low()), 162, 74);
            ui.text("Highest " + Money.format(s.high()), 262, 74);
            ui.text("Trend " + String.format(Locale.ROOT, "%+.1f%%", s.trendPercent()), 362, 62);
            ui.sub(s.count() + " data points", 362, 74);
            graph(item, s, 162, 90, 290, 136);
        } else {
            ui.sub("No prices recorded yet.", 162, 64);
        }
        ui.field("manual", 162, 248, 100, "", "Price each, e.g. 2.5k", v -> { });
        ui.button(266, 248, 90, 14, "Add manual price", false, () -> {
            Ui.Field field = ui.fields.get("manual");
            double v = Money.parse(field.box.getValue());
            if (v <= 0) return;
            Data.prices.add(selectedItem, item.label, new PriceBook.Point(System.currentTimeMillis(), v, PriceBook.Source.MANUAL, null), config().maxPointsPerItem);
            setFocused(null);
        });
        ui.toggle(360, 248, 92, "Use manual", config().includeManualInStats, () -> config().includeManualInStats = !config().includeManualInStats);
    }

    private void graph(PriceBook.Item item, PriceBook.Stats s, int x, int y, int w, int h) {
        Ui.round(ui.g, x, y, w, h, config().cornerRadius, ui.alpha(ui.theme.panel));
        List<PriceBook.Point> points = item.points.stream()
                .filter(p -> config().includeManualInStats || p.source() != PriceBook.Source.MANUAL)
                .sorted(Comparator.comparingLong(PriceBook.Point::time)).toList();
        double lo = s.low(), span = Math.max(s.high() - s.low(), 1);
        int left = x + 8, gw = w - 16, bottom = y + h - 12, gh = h - 36;
        int medianY = bottom - (int) ((s.median() - lo) / span * gh);
        for (int dx = 0; dx < gw; dx += 6) ui.g.fill(left + dx, medianY, left + dx + 3, medianY + 1, 0xFF000000 | ui.theme.subtext);
        int lastX = 0, lastY = 0;
        for (int i = 0; i < points.size(); i++) {
            PriceBook.Point p = points.get(i);
            int px = left + (points.size() == 1 ? gw / 2 : i * gw / (points.size() - 1));
            int py = bottom - (int) ((p.unitPrice() - lo) / span * gh);
            if (i > 0) {
                int steps = Math.max(1, Math.max(Math.abs(px - lastX), Math.abs(py - lastY)));
                for (int k = 0; k <= steps; k++) {
                    int cx = lastX + (px - lastX) * k / steps, cy = lastY + (py - lastY) * k / steps;
                    ui.g.fill(cx, cy, cx + 1, cy + 1, 0xFF000000 | ui.theme.accent);
                }
            }
            int color = p.source() == PriceBook.Source.SALE ? 0xFF3DDC84 : p.source() == PriceBook.Source.MANUAL ? 0xFFFFC83D : 0xFF000000 | ui.theme.text;
            ui.g.fill(px - 1, py - 1, px + 2, py + 2, color);
            if (ui.over(px - 3, py - 3, 7, 7)) {
                ui.tooltip = List.of(Component.literal(Money.format(p.unitPrice()) + " each"),
                        Component.literal(p.source() == PriceBook.Source.ASKING ? "Asking price (seen listed)" : p.source() == PriceBook.Source.SALE ? "Your own trade" : "Entered by you"),
                        Component.literal(age(System.currentTimeMillis() - p.time()) + " ago"));
            }
            lastX = px;
            lastY = py;
        }
        ui.sub(Money.format(s.high()), x + 6, y + 5);
        ui.sub(Money.format(s.low()), x + 6, y + h - 10);
        ui.sub("white: asking  green: your trades  yellow: manual", x, y + h + 6);
    }

    private void settings() {
        Config c = config();
        ui.button(8, 43, 160, 14, "Theme: " + Theme.NAMES[c.themeIndex], false, () -> c.themeIndex = (c.themeIndex + 1) % Theme.NAMES.length);
        ui.toggle(8, 61, 160, "Light mode", c.lightMode, () -> c.lightMode = !c.lightMode);
        ui.stepper(8, 79, "Opacity", c.opacity + "%", () -> c.opacity = Math.max(30, c.opacity - 5), () -> c.opacity = Math.min(100, c.opacity + 5));
        ui.stepper(8, 97, "Scale", String.format(Locale.ROOT, "%.1f", c.scale), () -> c.scale = Math.max(0.6, c.scale - 0.1), () -> c.scale = Math.min(1.6, c.scale + 0.1));
        ui.stepper(8, 115, "Corners", "" + c.cornerRadius, () -> c.cornerRadius = Math.max(0, c.cornerRadius - 1), () -> c.cornerRadius = Math.min(10, c.cornerRadius + 1));
        ui.stepper(8, 133, "Row height", "" + c.rowHeight, () -> c.rowHeight = Math.max(22, c.rowHeight - 2), () -> c.rowHeight = Math.min(40, c.rowHeight + 2));
        ui.stepper(8, 151, "Row spacing", "" + c.rowGap, () -> c.rowGap = Math.max(0, c.rowGap - 1), () -> c.rowGap = Math.min(10, c.rowGap + 1));
        ui.stepper(8, 169, "Move left/right", "" + c.offsetX, () -> c.offsetX -= 10, () -> c.offsetX += 10);
        ui.stepper(8, 187, "Move up/down", "" + c.offsetY, () -> c.offsetY -= 10, () -> c.offsetY += 10);
        ui.button(8, 205, 160, 14, "Font: " + FONTS[c.font % 3], false, () -> c.font = (c.font + 1) % 3);
        ui.toggle(8, 223, 160, "Animations", c.animations, () -> c.animations = !c.animations);

        ui.sub("Custom colours (click, then type hex)", 190, 46);
        for (int i = 0; i < Theme.SLOTS.length; i++) {
            int slot = i, x = 190 + i % 4 * 66, y = 58 + i / 4 * 30;
            Ui.round(ui.g, x, y, 62, 16, c.cornerRadius, 0xFF000000 | (slot == colorSlot ? ui.theme.accent : ui.theme.border));
            Ui.round(ui.g, x + 2, y + 2, 58, 12, c.cornerRadius, 0xFF000000 | c.theme().get(slot));
            ui.sub(ui.fit(Theme.SLOTS[slot], 62), x, y + 19);
            ui.hits.add(new Ui.Hit(x, y, 62, 16, () -> {
                colorSlot = slot;
                setFocused(null);
            }));
        }
        ui.field("hex" + colorSlot, 190, 120, 80, String.format("%06X", c.custom.get(colorSlot)), "RRGGBB", s -> {
            if (!s.matches("#?[0-9a-fA-F]{6}")) return;
            if (c.themeIndex != Theme.NAMES.length - 1) {
                // start the custom theme from whatever preset is showing
                Theme base = Theme.preset(c.themeIndex);
                for (int i = 0; i < Theme.SLOTS.length; i++) c.custom.set(i, base.get(i));
                c.themeIndex = Theme.NAMES.length - 1;
                c.lightMode = false;
            }
            c.custom.set(colorSlot, Integer.parseInt(s.replace("#", ""), 16));
        });

        ui.toggle(190, 142, 262, "Only on DonutSMP", c.onlyOnDonut, () -> c.onlyOnDonut = !c.onlyOnDonut);
        ui.field("hideAbove", 190, 216, 100, amount(c.filters.hideAbove), "Hide above price", s -> c.filters.hideAbove = parseAmount(s));
        ui.field("only", 190, 234, 262, String.join(",", c.filters.onlyItems), "Show only these items (comma list)",
                s -> c.filters.onlyItems = new ArrayList<>(s.isBlank() ? List.of() : Arrays.asList(s.split(",", -1))));
        ui.toggle(190, 252, 128, "Hologram", c.hologram, () -> c.hologram = !c.hologram);
        ui.button(322, 252, 130, 14, "Hologram side: " + (c.hologramRight ? "right" : "left"), false, () -> c.hologramRight = !c.hologramRight);
        ui.button(8, 252, 160, 14, "Reset look to default", false, () -> {
            Config d = new Config();
            c.themeIndex = d.themeIndex;
            c.custom = d.custom;
            c.lightMode = false;
            c.opacity = d.opacity;
            c.scale = d.scale;
            c.cornerRadius = d.cornerRadius;
            c.rowHeight = d.rowHeight;
            c.rowGap = d.rowGap;
            c.offsetX = c.offsetY = 0;
            c.font = 0;
        });
    }

    // ---- input: convert window coordinates into the scaled panel ----

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = (event.x() - originX) / scale, y = (event.y() - originY) / scale;
        for (Ui.Field f : ui.shownFields) {
            if (f.box.isMouseOver(x, y)) {
                setFocused(f.box);
                f.box.mouseClicked(new MouseButtonEvent(x, y, event.buttonInfo()), doubleClick);
                return true;
            }
        }
        if (event.button() != 0) return false;
        for (Ui.Hit hit : List.copyOf(ui.hits)) {
            if (hit.contains(x, y)) {
                Data.play("minecraft:ui.button.click");
                hit.action().run();
                Data.markDirty();
                return true;
            }
        }
        setFocused(null);
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        scroll = Math.max(0, scroll - (int) Math.signum(deltaY));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean handled = super.keyPressed(event);
        if (handled) Data.markDirty();
        return handled;
    }
}
