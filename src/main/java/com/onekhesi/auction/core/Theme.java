package com.onekhesi.auction.core;

/** Colours are 0xRRGGBB. Opacity is applied when drawing. */
public class Theme {
    public static final String[] SLOTS = {"background", "panel", "text", "subtext", "button", "buttonHover", "accent", "border"};

    public int background, panel, text, subtext, button, buttonHover, accent, border;

    public Theme(int... c) {
        background = c[0];
        panel = c[1];
        text = c[2];
        subtext = c[3];
        button = c[4];
        buttonHover = c[5];
        accent = c[6];
        border = c[7];
    }

    public Theme() {
        this(0x14101F, 0x201933, 0xF2EEFF, 0xA99FC6, 0x33294F, 0x4A3A75, 0x9D6BFF, 0x5B4691);
    }

    public int get(int slot) {
        return new int[]{background, panel, text, subtext, button, buttonHover, accent, border}[slot];
    }

    public void set(int slot, int rgb) {
        switch (slot) {
            case 0 -> background = rgb;
            case 1 -> panel = rgb;
            case 2 -> text = rgb;
            case 3 -> subtext = rgb;
            case 4 -> button = rgb;
            case 5 -> buttonHover = rgb;
            case 6 -> accent = rgb;
            default -> border = rgb;
        }
    }

    public static final String[] NAMES = {"Midnight Purple", "Ocean Blue", "Emerald Green", "Blood Red", "Rose Pink",
            "Sunset Orange", "Cyberpunk", "Black and White", "Donut SMP", "Custom"};

    public static Theme preset(int index) {
        return switch (index) {
            case 1 -> new Theme(0x0B1724, 0x12263A, 0xEAF6FF, 0x8FB3CF, 0x1B3A57, 0x27547C, 0x3BA9F5, 0x2C5E85);
            case 2 -> new Theme(0x0C1A13, 0x132A1F, 0xEBFFF3, 0x8FC2A5, 0x1D3F2E, 0x2A5B42, 0x2ECC71, 0x2F6B4C);
            case 3 -> new Theme(0x1A0A0B, 0x2B1113, 0xFFEDED, 0xC99A9C, 0x45191D, 0x66252A, 0xE5383B, 0x7A2C31);
            case 4 -> new Theme(0x1F0F18, 0x321927, 0xFFEEF6, 0xD3A3BC, 0x4E263C, 0x713757, 0xFF6FAE, 0x8A4469);
            case 5 -> new Theme(0x1F1109, 0x321C0E, 0xFFF3E8, 0xD6AE8E, 0x4E2C16, 0x713F1F, 0xFF8C32, 0x8A5028);
            case 6 -> new Theme(0x0A0A12, 0x14142A, 0xF5F749, 0x35E0E6, 0x231C45, 0x3B2A70, 0xFF2BD6, 0x35E0E6);
            case 7 -> new Theme(0x0A0A0A, 0x161616, 0xFFFFFF, 0xA0A0A0, 0x262626, 0x3D3D3D, 0xFFFFFF, 0x555555);
            case 8 -> new Theme(0x101820, 0x182633, 0xFFFFFF, 0x9FC4D6, 0x1F3A4D, 0x2B5570, 0x3FD0FF, 0x2F6680);
            default -> new Theme();
        };
    }

    /** Light mode keeps the accent and swaps to pale surfaces and dark text. */
    public Theme light() {
        return new Theme(0xF4F4F7, 0xFFFFFF, 0x17171C, 0x5C5C6B, mix(accent, 0xFFFFFF, 0.78), mix(accent, 0xFFFFFF, 0.6),
                mix(accent, 0x000000, 0.25), mix(accent, 0xFFFFFF, 0.45));
    }

    public static int mix(int a, int b, double t) {
        int r = (int) (((a >> 16) & 255) + ((((b >> 16) & 255) - ((a >> 16) & 255)) * t));
        int g = (int) (((a >> 8) & 255) + ((((b >> 8) & 255) - ((a >> 8) & 255)) * t));
        int bl = (int) ((a & 255) + (((b & 255) - (a & 255)) * t));
        return r << 16 | g << 8 | bl;
    }
}
