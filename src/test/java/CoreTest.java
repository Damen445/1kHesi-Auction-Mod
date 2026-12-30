import com.onekhesi.auction.core.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Plain-Java checks for the logic that does not need Minecraft. */
public class CoreTest {
    static int passed;

    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        passed++;
    }

    static Listing listing(String id, String name, int qty, double price, String seller) {
        Listing l = new Listing();
        l.itemId = id;
        l.name = name;
        l.quantity = qty;
        l.price = price;
        l.seller = seller;
        return l;
    }

    public static void main(String[] args) throws Exception {
        check(Money.parse("$1,250") == 1250, "commas");
        check(Money.parse("3.5M") == 3_500_000, "millions");
        check(Money.parse("abc") == -1 && Money.parse("") == -1, "junk");
        check(Money.format(1250).equals("$1.25K"), "format K");
        check(Money.format(100).equals("$100"), "no stripping of integer zeros");
        check(Money.format(999_999).equals("$1M"), "rounding rolls over");

        ListingParser.Patterns p = new ListingParser.Patterns();
        Listing l = new Listing();
        check(ListingParser.parseLore(List.of("§7Price: §a$2.5K", "§7Seller: §f.Bedrock_Guy", "Time Left: 1d 2h 3m 4s"), p, l), "lore");
        check(l.price == 2500 && l.seller.equals(".Bedrock_Guy") && l.secondsLeft == 93784, "lore values");
        Listing caps = new Listing();
        check(ListingParser.parseLore(List.of("ᴘʀɪᴄᴇ: $40"), p, caps) && caps.price == 40, "small caps");
        check(!ListingParser.parseLore(List.of("Next page", "Click to view"), p, new Listing()), "buttons ignored");
        ListingParser.Patterns broken = new ListingParser.Patterns();
        broken.price = "(";
        check(!ListingParser.parseLore(List.of("Price: $1"), broken, new Listing()), "bad regex is safe");

        ListingParser.Sale sold = ListingParser.parseChat("Steve bought your 16x Ender Pearl for $1.6K", p);
        check(sold != null && sold.quantity() == 16 && sold.total() == 1600 && sold.item().equals("Ender Pearl"), "sold chat");
        ListingParser.Sale bought = ListingParser.parseChat("You bought Elytra from Alex for $300M", p);
        check(bought != null && bought.item().equals("Elytra") && bought.total() == 3e8, "bought chat");
        check(ListingParser.parseChat("<Bob> Steve bought your Elytra for $1", p) == null, "player chat cannot spoof");

        Listing a = listing("minecraft:diamond_sword", "Diamond Sword", 1, 500, "zed");
        a.enchants.put("sharpness", 5);
        Listing b = listing("minecraft:ender_pearl", "Ender Pearl", 16, 1600, "amy");
        Filters f = new Filters();
        check(f.apply(List.of(b, a), 0).get(0) == a, "cheapest");
        f.sort = Filters.Sort.UNIT_LOW;
        check(f.apply(List.of(a, b), 0).get(0) == b, "unit price");
        f.enchant = "sharpness 5";
        check(f.apply(List.of(a, b), 0).equals(List.of(a)), "enchant level");
        f.enchant = "sharpness 6";
        check(f.apply(List.of(a, b), 0).isEmpty(), "enchant too high");
        f.enchant = "";
        f.hiddenItems.add("pearl");
        check(f.apply(List.of(a, b), 0).equals(List.of(a)), "hide items");
        check(Filters.Category.of("minecraft:netherite_pickaxe") == Filters.Category.TOOLS, "pickaxe is a tool");

        f.hiddenItems.set(0, "=Ender");
        check(f.apply(List.of(b), 0).size() == 1, "exact hide ignores partial names");

        PriceBook book = new PriceBook();
        double[] prices = {100, 100, 120, 130, 140};
        for (int i = 0; i < prices.length; i++) {
            book.add(b.itemKey(), b.name, new PriceBook.Point(i, prices[i], PriceBook.Source.ASKING, "r" + i), 500);
        }
        check(!book.add(b.itemKey(), b.name, new PriceBook.Point(9, 1, PriceBook.Source.ASKING, "r0"), 500), "no double count");
        PriceBook.Stats s = book.stats(b.itemKey(), null, true);
        check(s.count() == 5 && s.median() == 120 && s.low() == 100 && s.high() == 140 && s.average() == 118, "stats");
        check(s.trendPercent() > 0, "trend up");
        Path dir = Files.createTempDirectory("kh");
        Config c = new Config();
        c.watchlist.add("elytra");
        c.scale = 99;
        Store.save(dir.resolve("config.json"), c);
        Config back = Store.load(dir.resolve("config.json"), Config.class, new Config()).sanitize();
        check(back.watchlist.contains("elytra") && back.scale == 1.6, "config round trip");
        Files.writeString(dir.resolve("bad.json"), "{nope");
        check(Store.load(dir.resolve("bad.json"), Config.class, c) == c && Files.exists(dir.resolve("bad.json.broken")), "broken file kept");

        System.out.println("All " + passed + " checks passed");
    }
}
