package com.onekhesi.auction.client;

import com.onekhesi.auction.core.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.*;
import java.util.function.Consumer;

/** A tiny immediate-mode toolkit: draw a control and register its click area in one call. */
public class Ui {
    public static final int TITLE_GREEN = 0xFF90EE90;
    public static final String TITLE = "1kHesi Auction Mod";

    public record Hit(int x, int y, int w, int h, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && my >= y && mx < x + w && my < y + h;
        }
    }

    public static class Field {
        public final EditBox box;
        Consumer<String> onChange = s -> {};
        boolean syncing;

        Field(EditBox box) {
            this.box = box;
        }
    }

    public final Font font = Minecraft.getInstance().font;
    public final List<Hit> hits = new ArrayList<>();
    public final Map<String, Field> fields = new HashMap<>();
    public final List<Field> shownFields = new ArrayList<>();
    private final Map<String, Float> hover = new HashMap<>();
    public GuiGraphics g;
    public Theme theme;
    public int mouseX, mouseY;
    public float delta;
    public List<Component> tooltip;

    public void begin(GuiGraphics graphics, int mx, int my, float partial) {
        g = graphics;
        theme = Data.config.theme();
        mouseX = mx;
        mouseY = my;
        delta = partial;
        tooltip = null;
        hits.clear();
        shownFields.clear();
    }

    public static void round(GuiGraphics g, int x, int y, int w, int h, int radius, int argb) {
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - d * d));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, argb);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, argb);
        }
        g.fill(x, y + r, x + w, y + h - r, argb);
    }

    public int alpha(int rgb) {
        return (Data.config.opacity * 255 / 100) << 24 | rgb;
    }

    public boolean over(int x, int y, int w, int h) {
        return mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
    }

    public Component styled(String s) {
        Style style = Style.EMPTY;
        if (Data.config.font % 3 == 1) style = style.withFont(new FontDescription.Resource(Minecraft.UNIFORM_FONT));
        if (Data.config.font % 3 == 2) style = style.withFont(new FontDescription.Resource(Identifier.withDefaultNamespace("alt")));
        return Component.literal(s).withStyle(style);
    }

    public void text(String s, int x, int y, int rgb) {
        g.drawString(font, styled(s), x, y, 0xFF000000 | rgb, false);
    }

    public void text(String s, int x, int y) {
        text(s, x, y, theme.text);
    }

    public void sub(String s, int x, int y) {
        text(s, x, y, theme.subtext);
    }

    public String fit(String s, int width) {
        if (font.width(styled(s)) <= width) return s;
        while (!s.isEmpty() && font.width(styled(s + "..")) > width) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    public void button(int x, int y, int w, int h, String label, boolean active, Runnable action) {
        String id = x + ":" + y + ":" + label;
        float target = over(x, y, w, h) ? 1 : 0;
        float t = hover.getOrDefault(id, 0f);
        t = Data.config.animations ? t + (target - t) * 0.3f : target;
        hover.put(id, t);
        int fill = active ? Theme.mix(theme.button, theme.accent, 0.6) : Theme.mix(theme.button, theme.buttonHover, t);
        round(g, x, y, w, h, Data.config.cornerRadius, alpha(fill));
        if (active) g.fill(x + 4, y + h - 2, x + w - 4, y + h - 1, 0xFF000000 | theme.accent);
        String shown = fit(label, w - 4);
        text(shown, x + (w - font.width(styled(shown))) / 2, y + (h - 8) / 2);
        hits.add(new Hit(x, y, w, h, action));
    }

    public void field(String id, int x, int y, int w, String value, String hint, Consumer<String> onChange) {
        Field f = fields.computeIfAbsent(id, k -> {
            Field made = new Field(new EditBox(font, 0, 0, w, 14, Component.literal(hint)));
            made.box.setMaxLength(120);
            made.box.setHint(Component.literal(hint));
            made.box.setResponder(s -> {
                if (!made.syncing) made.onChange.accept(s);
            });
            return made;
        });
        f.onChange = onChange;
        f.box.setX(x);
        f.box.setY(y);
        f.box.setWidth(w);
        if (!f.box.isFocused() && !f.box.getValue().equals(value)) {
            f.syncing = true;
            f.box.setValue(value);
            f.syncing = false;
        }
        f.box.render(g, mouseX, mouseY, delta);
        shownFields.add(f);
    }

    /** "label  [-] value [+]" */
    public void stepper(int x, int y, String label, String value, Runnable down, Runnable up) {
        text(label, x, y + 3);
        button(x + 100, y, 14, 14, "-", false, down);
        text(value, x + 130 - font.width(styled(value)) / 2, y + 3);
        button(x + 146, y, 14, 14, "+", false, up);
    }

    public void toggle(int x, int y, int w, String label, boolean on, Runnable action) {
        button(x, y, w, 14, label + (on ? ": on" : ": off"), on, action);
    }
}
