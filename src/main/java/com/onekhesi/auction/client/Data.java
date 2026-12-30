package com.onekhesi.auction.client;

import com.onekhesi.auction.core.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.PatternSyntaxException;

/** Runtime state. Everything here comes from screens and chat the player already received. */
public final class Data {
    public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("onekhesi");
    public static Config config = new Config();
    public static PriceBook prices = new PriceBook();
    public static final Map<String, Listing> listings = new LinkedHashMap<>();
    private static final Map<String, ItemStack> icons = new HashMap<>();
    private static boolean dirty;

    private Data() {}

    public static void load() {
        config = Store.load(DIR.resolve("config.json"), Config.class, new Config()).sanitize();
        prices = Store.load(DIR.resolve("prices.json"), PriceBook.class, new PriceBook());
        if (prices.items == null) prices.items = new LinkedHashMap<>();
    }

    public static void markDirty() {
        dirty = true;
    }

    public static void saveIfDirty() {
        if (!dirty) return;
        Store.save(DIR.resolve("config.json"), config);
        Store.save(DIR.resolve("prices.json"), prices);
        dirty = false;
    }

    public static boolean onServer() {
        if (!config.onlyOnDonut) return true;
        ServerData server = Minecraft.getInstance().getCurrentServer();
        return server != null && server.ip.toLowerCase(Locale.ROOT).contains(config.serverMatch.toLowerCase(Locale.ROOT));
    }

    public static boolean isAuctionTitle(String title) {
        try {
            String t = ListingParser.normalize(title);
            boolean ignored = !config.screenTitleIgnore.isBlank() && t.matches(".*(?:" + config.screenTitleIgnore + ").*");
            return !ignored && java.util.regex.Pattern.compile(config.screenTitleMatch).matcher(t).find();
        } catch (PatternSyntaxException e) {
            return false;
        }
    }

    private static List<String> loreOf(ItemStack stack) {
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return List.of();
        return lore.lines().stream().map(Component::getString).toList();
    }

    private static Listing read(ItemStack stack) {
        Listing l = new Listing();
        l.lore = new ArrayList<>(loreOf(stack));
        if (!ListingParser.parseLore(l.lore, config.patterns, l)) return null;
        l.itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        l.name = stack.getHoverName().getString();
        l.quantity = stack.getCount();
        l.rarity = stack.getRarity().name();
        addEnchants(l, stack.get(DataComponents.ENCHANTMENTS));
        addEnchants(l, stack.get(DataComponents.STORED_ENCHANTMENTS));
        return l;
    }

    private static void addEnchants(Listing l, ItemEnchantments enchants) {
        if (enchants == null) return;
        for (var entry : enchants.entrySet()) {
            String id = entry.getKey().unwrapKey().map(ResourceKey::identifier).map(Identifier::getPath).orElse("unknown");
            l.enchants.put(id, entry.getIntValue());
        }
    }

    /** Reads the open auction screen. Purely passive: no clicks, no packets. */
    public static void scan(AbstractContainerMenu menu) {
        long now = System.currentTimeMillis();
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory || !slot.hasItem()) continue;
            Listing seen = read(slot.getItem());
            if (seen == null) continue;
            String key = seen.listingKey();
            Listing old = listings.get(key);
            seen.firstSeen = old == null ? now : old.firstSeen;
            seen.lastSeen = now;
            listings.put(key, seen);
            icons.put(key, slot.getItem().copy());
            if (old == null && prices.add(seen.itemKey(), seen.name,
                    new PriceBook.Point(now, seen.unitPrice(), PriceBook.Source.ASKING, key), config.maxPointsPerItem)) {
                markDirty();
            }
        }
    }

    public static ItemStack icon(Listing l) {
        return icons.getOrDefault(l.listingKey(), ItemStack.EMPTY);
    }

    public static void prune() {
        long now = System.currentTimeMillis();
        long maxAge = config.listingExpiryMinutes * 60_000L;
        listings.values().removeIf(l -> now - l.lastSeen > maxAge || l.remaining(now) == 0);
        icons.keySet().retainAll(listings.keySet());
    }

    public static boolean watched(Listing l) {
        String name = l.name.toLowerCase(Locale.ROOT);
        return config.watchlist.stream().anyMatch(w -> !w.isBlank() && name.contains(w.toLowerCase(Locale.ROOT)));
    }

    public static void play(String soundId) {
        Identifier id = Identifier.tryParse(soundId);
        if (id != null) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(id), 1.0f, 1.0f));
        }
    }

    public static void onChat(String message) {
        if (!onServer()) return;
        ListingParser.Sale sale = ListingParser.parseChat(message, config.patterns);
        if (sale == null) return;
        long now = System.currentTimeMillis();
        // Chat only gives a name, so reuse a tracked plain item with that name when there is one.
        String key = prices.items.keySet().stream()
                .filter(k -> k.split("\\|")[1].equalsIgnoreCase(sale.item()) && k.endsWith("|{}"))
                .findFirst().orElse("chat|" + sale.item().toLowerCase(Locale.ROOT) + "|{}");
        prices.add(key, sale.item(), new PriceBook.Point(now, sale.total() / sale.quantity(), PriceBook.Source.SALE, null),
                config.maxPointsPerItem);
        markDirty();
    }

    /** Writes the hovered tooltip to a file so wrong patterns can be fixed. */
    public static void dump(String screenTitle, ItemStack stack) {
        List<String> out = new ArrayList<>(List.of("screen: " + screenTitle, "name: " + stack.getHoverName().getString()));
        for (String line : loreOf(stack)) out.add("lore: " + line);
        try {
            Files.createDirectories(DIR);
            Files.write(DIR.resolve("tooltip-dump.txt"), out);
            Toasts.add("Tooltip saved", "config/onekhesi/tooltip-dump.txt");
        } catch (IOException e) {
            Toasts.add("Could not save tooltip", String.valueOf(e.getMessage()));
        }
    }
}
