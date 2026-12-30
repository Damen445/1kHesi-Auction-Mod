package com.onekhesi.auction.client;

import com.onekhesi.auction.core.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Small cards in the top right corner. */
public final class Toasts {
    private record Toast(String title, String text, long created) {}

    private static final List<Toast> active = new ArrayList<>();

    private Toasts() {}

    public static void add(String title, String text) {
        active.add(new Toast(title, text, System.currentTimeMillis()));
        while (active.size() > 4) active.remove(0);
    }

    public static void render(GuiGraphics g) {
        long now = System.currentTimeMillis();
        long life = Data.config.toastSeconds * 1000L;
        active.removeIf(t -> now - t.created > life);
        Font font = Minecraft.getInstance().font;
        Theme theme = Data.config.theme();
        int y = 8;
        for (Toast t : active) {
            int w = Math.min(260, Math.max(font.width(t.title), font.width(t.text)) + 16);
            double in = Data.config.animations ? Math.min(1, (now - t.created) / 200.0) : 1;
            int x = g.guiWidth() - (int) ((w + 8) * in);
            Ui.round(g, x, y, w, 30, Data.config.cornerRadius, 0xF0000000 | theme.panel);
            g.fill(x, y + 4, x + 2, y + 26, 0xFF000000 | theme.accent);
            g.drawString(font, font.plainSubstrByWidth(t.title, w - 16), x + 8, y + 5, 0xFF000000 | theme.accent, false);
            g.drawString(font, font.plainSubstrByWidth(t.text, w - 16), x + 8, y + 17, 0xFF000000 | theme.text, false);
            y += 34;
        }
    }
}
