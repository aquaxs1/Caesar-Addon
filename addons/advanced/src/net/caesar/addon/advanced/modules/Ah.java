package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.class_1661;
import net.minecraft.class_1713;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_746;
import net.minecraft.class_7923;
import net.minecraft.class_9334;

/**
 * DonutSMP auction house steps shared by AH Watchlist and Auction Flipper: open a search, sort it by lowest price,
 * read the listings and list held items with /ah sell. Buying is left to the client's own AH buyer (AhPurchase).
 */
final class Ah {
    /** One listing on the open AH page; unit = price for one item. */
    record Listing(int index, class_1799 stack, int count, double total, double unit) {
    }

    enum Sold { LISTED, FULL, FAILED }

    /** Last times the server said these things (set from chat by the modules). */
    static volatile long listedAt, tooManyAt, errorAt;

    private Ah() {
    }

    /** Feed every chat line here (any thread). Returns a "bought your" note or null. */
    static String onChat(String raw) {
        String line = AhText.normalize(raw);
        long now = System.currentTimeMillis();
        if (line.contains("too many listed") || line.contains("too many items listed") || line.contains("maximum amount of listings")) {
            tooManyAt = now;
        }
        if (line.startsWith("you listed") || line.contains("you have listed") || line.contains("successfully listed")) {
            listedAt = now;
        }
        if (line.contains("you cannot do this") || line.contains("you need to wait another") || line.contains("don't have enough") || line.contains("do not have enough")) {
            errorAt = now;
        }
        int at = line.indexOf(" bought your ");
        return at > 0 ? line : null;
    }

    static class_1792 item(String id) {
        String s = id == null ? "" : id.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
        if (s.isEmpty()) {
            return null;
        }
        class_2960 key = class_2960.method_12829(s.contains(":") ? s : "minecraft:" + s);
        if (key == null || !class_7923.field_41178.method_10250(key)) {
            return null;
        }
        return class_7923.field_41178.method_63535(key);
    }

    /** What /ah is searched with: the item id with spaces, like the client's AH Sniper does. */
    static String search(class_1792 item) {
        return class_7923.field_41178.method_10221(item).method_12832().replace('_', ' ');
    }

    static String label(class_1792 item) {
        return new class_1799(item).method_7964().getString();
    }

    /** A plain copy of the item: no custom name, enchantments or stored items. */
    static boolean plain(class_1799 stack, class_1792 item) {
        return !stack.method_7960() && stack.method_31574(item) && !renamed(stack, item) && !stack.method_7942()
            && !stack.method_57826(class_9334.field_49611) && !stack.method_57826(class_9334.field_49622) && !extraGlint(stack, item);
    }

    /**
     * Has a custom name other than the item's own. Servers like DonutSMP give AH items their normal name as a custom
     * name (often coloured), so only a name that reads differently counts as renamed.
     */
    /** The last name {@link #renamed} turned down, for the Flipper's report. */
    static volatile String lastRenamed;

    static boolean renamed(class_1799 stack, class_1792 item) {
        net.minecraft.class_2561 name = stack.method_58694(class_9334.field_49631);
        if (name == null) {
            return false;
        }
        String own = AhText.key(new class_1799(item).method_7964().getString());
        String shown = AhText.key(name.getString());
        // the English name from the item id (totem_of_undying -> totemofundying), for games in another language
        String english = AhText.key(net.minecraft.class_7923.field_41178.method_10221(item).method_12832().replace('_', ' '));
        boolean other = !shown.equals(own) && !shown.equals(english);
        if (other) {
            lastRenamed = name.getString();
        }
        return other;
    }

    /** Glints although the plain item does not (enchanted golden apples and nether stars always glint). */
    static boolean extraGlint(class_1799 stack, class_1792 item) {
        return stack.method_7986() && !new class_1799(item).method_7986();
    }

    /** Thrown when you opened a menu of your own during a background look-up. */
    static final class Paused extends RuntimeException {
        Paused() {
            super("paused", null, false, false);
        }
    }

    /** An auction house page is open. */
    static boolean open() {
        if (!Menus.containerOpen()) {
            return false;
        }
        String title = Menus.title();
        if (title.contains("order") || title.contains("confirm") || title.contains("your ")) {
            return false;
        }
        if (title.contains("auction") || AhText.isAuctionTitle(class_2561.method_43470(title))) {
            return true;
        }
        List<class_1799> stacks = Menus.stacks();
        return stacks.size() >= 54 && Menus.button(stacks, 45, "refresh", null) >= 0;
    }

    static List<Listing> listings(Predicate<class_1799> match) {
        List<Listing> out = new ArrayList<>();
        List<class_1799> stacks = Menus.stacks();
        for (int i = 0; i < 45 && i < stacks.size(); i++) {
            class_1799 s = stacks.get(i);
            if (s.method_7960() || Menus.isPane(s) || (match != null && !match.test(s))) {
                continue;
            }
            double total = AhText.listingPrice(s);
            if (total <= 0.0) {
                continue;
            }
            int count = Math.max(1, s.method_7947());
            out.add(new Listing(i, s, count, total, total / count));
        }
        return out;
    }

    /** 0 = unknown, 1 = lowest price, 2 = highest price, 3 = recently listed. */
    static int sortShown(class_1799 filter) {
        List<int[]> options = new ArrayList<>();
        List<String> raw = new ArrayList<>();
        for (class_2561 line : Menus.loreLines(filter)) {
            String t = AhText.normalize(line.getString());
            int kind = t.contains("lowest") ? 1 : t.contains("highest") ? 2 : t.contains("recent") || t.contains("newest") || t.contains("last listed") ? 3 : 0;
            if (kind != 0) {
                options.add(new int[]{kind, Menus.color(line)});
                raw.add(line.getString());
            }
        }
        if (options.size() < 2) {
            return 0;
        }
        // a pointer in front of one option
        for (int i = 0; i < raw.size(); i++) {
            String r = raw.get(i).replaceAll("§.", "").trim();
            if (!r.isEmpty() && "»>➜→▶►●✔✓•".indexOf(r.charAt(0)) >= 0) {
                boolean others = false;
                for (int j = 0; j < raw.size(); j++) {
                    String o = raw.get(j).replaceAll("§.", "").trim();
                    if (j != i && !o.isEmpty() && "»>➜→▶►●✔✓•".indexOf(o.charAt(0)) >= 0) {
                        others = true;
                    }
                }
                if (!others) {
                    return options.get(i)[0];
                }
            }
        }
        // one option in a colour of its own while the others share one
        for (int i = 0; i < options.size(); i++) {
            int mine = options.get(i)[1];
            int other = Integer.MIN_VALUE;
            boolean ok = true;
            for (int j = 0; j < options.size() && ok; j++) {
                if (j == i) {
                    continue;
                }
                int c = options.get(j)[1];
                if (c == mine || other != Integer.MIN_VALUE && c != other) {
                    ok = false;
                }
                other = c;
            }
            if (ok) {
                return options.get(i)[0];
            }
        }
        return 0;
    }

    /** Opens /ah with the search and waits for the listings. */
    static void openSearch(Macro m, String search) {
        if (m.call(Menus::containerOpen) || m.call(Menus::dialogOpen)) {
            m.run(Menus::closeScreen);
            m.sleep(250L);
        }
        m.run(() -> Menus.command("ah " + search));
        if (!m.waitFor(() -> Ah.open() || HiddenMenus.interrupted(), 8000L)) {
            throw new Macro.Problem("The AH did not open");
        }
        // let the page fill in and stop changing
        String last = "";
        long settled = System.currentTimeMillis() + 3000L;
        while (System.currentTimeMillis() < settled) {
            m.sleep(200L);
            String now = m.call(Menus::fingerprint);
            if (now.equals(last)) {
                break;
            }
            last = now;
        }
    }

    /** Switches the open AH page to lowest price first; false if the sort button could not be read. */
    static boolean sortLowest(Macro m) {
        for (int attempt = 0; attempt < 4; attempt++) {
            int[] state = m.call(() -> {
                List<class_1799> stacks = Menus.stacks();
                int slot = Menus.button(stacks, 45, "filter", "hopper");
                if (slot < 0) {
                    slot = Menus.button(stacks, 45, "sort", null);
                }
                return new int[]{slot, slot < 0 ? 0 : sortShown(stacks.get(slot))};
            });
            if (state[0] < 0) {
                return false;
            }
            if (state[1] == 1) {
                return true;
            }
            if (state[1] == 0 && attempt > 0) {
                return false;
            }
            String before = m.call(Menus::fingerprint);
            m.run(() -> Menus.click(state[0], 0, class_1713.field_7790));
            m.waitFor(() -> !Menus.fingerprint().equals(before), 2500L);
            m.sleep(300L);
        }
        return false;
    }

    /** Opens the search, sorts it by lowest price when possible and reads the first page. Leaves the AH open. */
    static List<Listing> scan(Macro m, String search, Predicate<class_1799> match) {
        return scan(m, search, match, 1, false);
    }

    /**
     * Opens the search, sorts it by lowest price and reads up to "pages" pages. With hidden=true the AH is never shown
     * (you keep playing) and is closed again afterwards; opening a menu of your own throws {@link Paused}.
     */
    static List<Listing> scan(Macro m, String search, Predicate<class_1799> match, int pages, boolean hidden) {
        if (hidden) {
            if (m.call(Ah::playerMenuOpen) || m.call(Menus::dialogOpen)) {
                throw new Paused();
            }
            HiddenMenus.begin();
        }
        try {
            openSearch(m, search);
            checkPaused(hidden);
            sortLowest(m);
            m.sleep(150L);
            checkPaused(hidden);
            List<Listing> out = new ArrayList<>(m.call(() -> listings(match)));
            for (int page = 1; page < pages; page++) {
                String before = m.call(Menus::fingerprint);
                int next = m.call(() -> Menus.button(Menus.stacks(), 45, "next", null));
                if (next < 0) {
                    break;
                }
                m.run(() -> Menus.click(next, 0, class_1713.field_7790));
                if (!m.waitFor(() -> !Menus.fingerprint().equals(before), 2500L)) {
                    break;
                }
                m.sleep(250L);
                checkPaused(hidden);
                out.addAll(m.call(() -> listings(match)));
            }
            out.sort((a, b) -> Double.compare(a.unit(), b.unit()));
            return out;
        } finally {
            if (hidden) {
                class_310.method_1551().execute(HiddenMenus::end);
            }
        }
    }

    private static void checkPaused(boolean hidden) {
        if (hidden && HiddenMenus.interrupted()) {
            throw new Paused();
        }
    }

    /** A menu of your own (inventory, chest) is open. */
    static boolean playerMenuOpen() {
        return Menus.mc().field_1755 instanceof net.minecraft.class_465<?>;
    }

    /** Whole stacks of the item in the inventory (slot numbers 0-35). */
    static List<Integer> stacksOf(Predicate<class_1799> match) {
        List<Integer> out = new ArrayList<>();
        class_746 p = Menus.player();
        if (p == null) {
            return out;
        }
        for (int i = 0; i < 36; i++) {
            if (match.test(p.method_31548().method_5438(i))) {
                out.add(i);
            }
        }
        return out;
    }

    static int countOf(Predicate<class_1799> match) {
        int n = 0;
        class_746 p = Menus.player();
        if (p == null) {
            return 0;
        }
        for (int i = 0; i < 36; i++) {
            class_1799 s = p.method_31548().method_5438(i);
            if (match.test(s)) {
                n += s.method_7947();
            }
        }
        return n;
    }

    /** Puts the stack from inventory slot "from" into the selected hotbar slot. Returns the count now held. */
    static int hold(int from) {
        class_746 p = Menus.player();
        class_1661 inv = p.method_31548();
        if (from < 9) {
            inv.method_61496(from);
        } else {
            int hotbar = inv.method_67532();
            Menus.mc().field_1761.method_2906(p.field_7498.field_7763, from, hotbar, class_1713.field_7791, p);
        }
        return inv.method_5438(inv.method_67532()).method_7947();
    }

    /**
     * Lists the held stack with /ah sell for the total price and answers the confirm step (a dialog or a green
     * button in slot 15).
     */
    static Sold sellHeld(Macro m, long total, Predicate<class_1799> match) {
        int before = m.call(() -> {
            class_746 p = Menus.player();
            return p.method_31548().method_5438(p.method_31548().method_67532()).method_7947();
        });
        m.sleep(120L);
        long mark = System.currentTimeMillis();
        m.run(() -> Menus.command("ah sell " + exactMoney(total)));
        Object[] pressed = new Object[]{null};
        int[] pressedSync = new int[]{-1};
        boolean[] confirmed = new boolean[]{false};
        while (System.currentTimeMillis() < mark + 12000L) {
            if (tooManyAt >= mark) {
                m.run(Menus::closeScreen);
                return Sold.FULL;
            }
            if (listedAt >= mark) {
                m.sleep(150L);
                m.run(Menus::closeScreen);
                return Sold.LISTED;
            }
            if (errorAt >= mark) {
                m.run(Menus::closeScreen);
                return Sold.FAILED;
            }
            long elapsed = System.currentTimeMillis() - mark;
            int state = m.call(() -> {
                class_437 screen = Menus.mc().field_1755;
                if (Menus.dialogOpen()) {
                    String t = Menus.title();
                    if (screen != pressed[0] && (t.contains("sure") || t.contains("confirm") || t.contains("sell") || t.contains("list"))
                        && Menus.pressButton("confirm", "yes", "list", "sell")) {
                        pressed[0] = screen;
                        confirmed[0] = true;
                        return 1;
                    }
                    return 0;
                }
                if (Menus.containerOpen()) {
                    int sync = Menus.syncId();
                    List<class_1799> stacks = Menus.stacks();
                    if (sync != pressedSync[0] && stacks.size() > 15 && !stacks.get(15).method_7960() && Menus.id(stacks.get(15)).contains("lime")) {
                        Menus.click(15, 0, class_1713.field_7790);
                        pressedSync[0] = sync;
                        confirmed[0] = true;
                        return 1;
                    }
                    return 0;
                }
                class_746 p = Menus.player();
                class_1799 held = p.method_31548().method_5438(p.method_31548().method_67532());
                boolean gone = !match.test(held) || held.method_7947() < before;
                return gone && (confirmed[0] || elapsed > 2000L) ? 2 : 0;
            });
            if (state == 2) {
                m.run(Menus::closeScreen);
                return Sold.LISTED;
            }
            m.sleep(state == 1 ? 250L : 60L);
        }
        m.run(Menus::closeScreen);
        return Sold.FAILED;
    }

    /** Money as the server takes it: 1500 -> 1.5k only when exact, else the plain number. */
    static String exactMoney(long value) {
        if (value >= 1_000_000_000L && value % 1_000_000_000L == 0) {
            return value / 1_000_000_000L + "b";
        }
        if (value >= 1_000_000L && value % 1_000_000L == 0) {
            return value / 1_000_000L + "m";
        }
        if (value >= 1_000_000L && value % 100_000L == 0) {
            return value / 1_000_000L + "." + value % 1_000_000L / 100_000L + "m";
        }
        if (value >= 1000L && value % 1000L == 0) {
            return value / 1000L + "k";
        }
        return Long.toString(value);
    }

    /** "50k", "1.5m", "$2,000" -> number; NaN when empty or unreadable. */
    static double money(String text) {
        if (text == null || text.isBlank()) {
            return Double.NaN;
        }
        return FakeStatsCommands.parse(text);
    }

    static double median(List<Listing> sorted) {
        if (sorted.isEmpty()) {
            return 0.0;
        }
        int n = sorted.size();
        return n % 2 == 1 ? sorted.get(n / 2).unit() : (sorted.get(n / 2 - 1).unit() + sorted.get(n / 2).unit()) / 2.0;
    }
}
