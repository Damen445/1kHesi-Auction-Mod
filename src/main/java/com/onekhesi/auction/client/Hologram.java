package com.onekhesi.auction.client;

import com.onekhesi.auction.core.Listing;
import com.onekhesi.auction.core.Money;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** A purely visual HUD panel for one listing you picked. Not drawn in the world. */
public final class Hologram {
    private static Listing pinned;
    private static ItemStack icon = ItemStack.EMPTY;

    private Hologram() {}

    /** Picking the same listing again removes it. */
    public static void pick(Listing l, ItemStack stack) {
        if (isPinned(l)) {
            pinned = null;
        } else {
            pinned = l;
            icon = stack.copy();
            Data.config.hologram = true;
        }
    }

    public static boolean isPinned(Listing l) {
        return pinned != null && pinned.listingKey().equals(l.listingKey());
    }

    public static void render(GuiGraphics g) {
        if (!Data.config.hologram || pinned == null || !Data.onServer()) return;
        // use the newest observation if the listing has been seen again
        pinned = Data.listings.getOrDefault(pinned.listingKey(), pinned);
        long now = System.currentTimeMillis();
        long left = pinned.remaining(now);
        Font font = Minecraft.getInstance().font;
        int cx = Data.config.hologramRight ? g.guiWidth() - 66 : 66;
        int cy = g.guiHeight() / 2 - 10;

        boolean move = Data.config.animations;
        float spin = move ? (float) Math.abs(Math.cos(now / 900.0)) : 1;
        int bob = move ? (int) Math.round(Math.sin(now / 500.0) * 3) : 0;

        // light beam and base, widest at the bottom
        for (int i = 0; i < 40; i++) {
            int half = 30 - i / 3;
            int alpha = 70 - i;
            g.fill(cx - half, cy + 30 - i, cx + half, cy + 31 - i, alpha << 24 | 0x40E8FF);
        }
        g.fill(cx - 34, cy + 31, cx + 34, cy + 33, 0xD040E8FF);
        g.fill(cx - 24, cy + 33, cx + 24, cy + 35, 0x8040E8FF);

        g.pose().pushMatrix();
        g.pose().translate(cx, cy + bob);
        g.pose().scale(3f * Math.max(0.1f, spin), 3f);
        g.renderItem(icon, -8, -8);
        g.pose().popMatrix();

        // moving scan line
        if (move) {
            int scan = cy - 26 + (int) (now / 30 % 52);
            g.fill(cx - 28, scan, cx + 28, scan + 1, 0x5040E8FF);
        }

        String time = left < 0 ? "time unknown" : left == 0 ? "ended"
                : String.format("%02d:%02d:%02d left (est.)", left / 3600, left % 3600 / 60, left % 60);
        String name = font.plainSubstrByWidth(pinned.name + " x" + pinned.quantity, 126);
        g.drawCenteredString(font, name, cx, cy - 40, 0xFFB8F6FF);
        g.drawCenteredString(font, Money.format(pinned.price), cx, cy + 40, 0xFFFFFFFF);
        g.drawCenteredString(font, time, cx, cy + 51, left >= 0 && left < 60 ? 0xFFFF7777 : 0xFF90EE90);
    }
}
