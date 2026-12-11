package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.PacketReceiveNettyEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.HudPanel;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.impl.donutmacros.AhPurchase;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringListSetting;
import net.anubis.client.module.setting.StringSetting;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_7439;
import net.minecraft.class_7923;

/**
 * Auction Flipper: looks your items up on the AH (lowest price first). Flip mode buys the cheapest listings when
 * listing them again just under the next price leaves a profit after the AH tax, and lists them right away with
 * /ah sell. Hold mode buys (Fast: the cheapest it can afford; Safe: only clearly below the usual price), keeps the
 * items (config/caesar/flipper-holdings.txt) and lists them once the AH pays Min Profit % more. Your own listings and
 * named or enchanted copies are left out. Background Look Up reads the AH without showing it, so you can keep
 * playing; only buying and listing show it.
 */
public final class AuctionFlipperModule extends ClientModule implements HudOverlayProvider {
    private final ModeSetting mode = this.addSetting("mode-v2", new ModeSetting("Mode", "Flip", "Flip", "Hold"));
    private final StringListSetting items = this.addSetting("items", new StringListSetting("Items", "minecraft:elytra", "minecraft:totem_of_undying",
        "minecraft:netherite_ingot", "minecraft:enchanted_golden_apple").itemPicker());
    private final NumberSetting minPct = this.addSetting("min-profit-pct", new NumberSetting("Min Profit %", 15.0f, 1.0f, 200.0f).step(1.0f));
    private final StringSetting minProfit = this.addSetting("min-profit", new StringSetting("Min Profit Per Flip", "20k").hint("e.g. 20k"));
    private final StringSetting maxEach = this.addSetting("max-each", new StringSetting("Max Price Each", "").hint("e.g. 500k, empty = no limit"));
    private final StringSetting budget = this.addSetting("budget", new StringSetting("Budget Per Round", "1m").hint("e.g. 1m"));
    private final NumberSetting tax = this.addSetting("tax", new NumberSetting("AH Tax %", 5.0f, 0.0f, 30.0f).step(0.5f));
    private final NumberSetting undercut = this.addSetting("undercut", new NumberSetting("Undercut %", 1.0f, 0.0f, 20.0f).step(0.5f));
    private final NumberSetting maxBuys = this.addSetting("max-buys", new NumberSetting("Max Listings Per Item", 2.0f, 1.0f, 10.0f).step(1.0f));
    private final BooleanSetting capUsual = this.addSetting("cap-usual", new BooleanSetting("Cap At Usual Price", true));
    private final NumberSetting buyTime = this.addSetting("buy-time", new NumberSetting("Buy Time (s)", 20.0f, 5.0f, 60.0f).step(1.0f));
    private final NumberSetting repeat = this.addSetting("repeat-sec", new NumberSetting("Repeat Every (s, 0 = once)", 0.0f, 0.0f, 600.0f).step(5.0f));
    private final BooleanSetting nonstop = this.addSetting("nonstop", new BooleanSetting("Nonstop", false));
    private final NumberSetting pages = this.addSetting("pages", new NumberSetting("Pages Per Item", 2.0f, 1.0f, 5.0f).step(1.0f));
    private final BooleanSetting background = this.addSetting("background", new BooleanSetting("Background Look Up", true));
    private final BooleanSetting allItems = this.addSetting("all-items", new BooleanSetting("All Items", false));
    private final ModeSetting holdBuy = this.addSetting("hold-buy-v2", new ModeSetting("Hold Buys", "Fast", "Fast", "Safe"));
    private final NumberSetting maxHold = this.addSetting("max-hold", new NumberSetting("Sell At Cost After (h, 0 = never)", 0.0f, 0.0f, 168.0f).step(1.0f));
    private final BooleanSetting hud = this.addSetting("hud", new BooleanSetting("HUD", true));
    private final NumberSetting boxScale = this.addSetting("box-scale", new NumberSetting("Box Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final NumberSetting boxOpacity = this.addSetting("box-opacity", HudPanel.opacitySetting());
    private final HudPanel panel = new HudPanel(this.addSetting("box-x", HudPanel.coordinate("Box X")), this.addSetting("box-y", HudPanel.coordinate("Box Y")), this.boxScale, this.boxOpacity);

    /** What the HUD shows (written by the flipper thread). */
    private volatile String hudNow = "Starting", hudItem = "", hudLast = "";
    private volatile int hudIndex, hudTotal, hudFound;

    private final Macro macro = new Macro("Caesar Auction Flipper");
    private long nextRunAt;
    private volatile long sold, soldCount;
    private long spent, listedValue;
    private int listed;
    private int rounds;
    private static final int MIN_LISTINGS = 3;
    private static final long MIN_REPEAT_MS = 5000L;
    /** How soon a purchase looks at the AH again when its listing was bought by someone else. */
    static final long REFRESH_MS = 700L;
    private static final double FAST_SLACK = 1.05;

    /** Buy the first "buy" listings (items in total) and list them at sellUnit each. */
    record Plan(int buy, int items, double cost, double maxUnit, double sellUnit, double profit, double pct, double next) {
    }

    public AuctionFlipperModule() {
        super("auction-flipper", "Auction Flipper", "Finds AH listings you can buy and list again for a profit, and can flip them for you.", ModuleCategory.DONUT_MACROS);
        this.maxHold.visibleWhen(() -> this.mode.is("Hold"));
        this.holdBuy.visibleWhen(() -> this.mode.is("Hold"));
        this.repeat.visibleWhen(() -> !this.nonstop.get());
        this.capUsual.visibleWhen(() -> !this.mode.is("Hold"));
        this.items.visibleWhen(() -> !this.allItems.get());
        this.boxScale.visibleWhen(this.hud::get);
        this.boxOpacity.visibleWhen(this.hud::get);
        this.addSetting("clear-items", new ActionSetting("Clear Items", () -> {
            this.items.clear();
            ModuleChat.send(this, ModuleChat.body().text("Items list cleared."));
        })).visibleWhen(() -> !this.allItems.get());
    }

    /** Every item that can be on the AH (no creative-only blocks or spawn eggs). */
    static List<class_1792> everyItem() {
        List<class_1792> out = new ArrayList<>();
        for (class_1792 item : class_7923.field_41178) {
            String id = class_7923.field_41178.method_10221(item).method_12832();
            if (id.equals("air") || id.endsWith("spawn_egg") || id.contains("command_block") || id.startsWith("structure_") || id.equals("jigsaw")
                || id.equals("barrier") || id.equals("light") || id.equals("debug_stick") || id.equals("bedrock") || id.equals("end_portal_frame")
                || id.equals("reinforced_deepslate") || id.equals("knowledge_book") || id.startsWith("petrified") || id.startsWith("test_")
                || id.startsWith("infested_") || id.equals("budding_amethyst") || id.equals("farmland") || id.equals("dirt_path")) {
                continue;
            }
            out.add(item);
        }
        return out;
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    @Override
    protected void onEnable() {
        this.nextRunAt = 0L;
        this.sold = 0L;
        this.soldCount = 0L;
        this.spent = 0L;
        this.listedValue = 0L;
        this.listed = 0;
        this.rounds = 0;
        this.hudNow = "Starting";
        this.hudItem = "";
        this.hudLast = "";
        this.hudIndex = 0;
        this.hudTotal = 0;
        this.hudFound = 0;
    }

    @Override
    public boolean isHudOverlayEnabled() {
        class_310 mc = class_310.method_1551();
        return this.isEnabled() && this.hud.get() && mc.field_1724 != null && !mc.field_1690.field_1842;
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        List<HudPanel.Line> lines = new ArrayList<>();
        boolean running = this.macro.running();
        String now = running ? this.hudNow : this.nextRunAt == Long.MAX_VALUE || this.nextRunAt == 0L ? "Starting" : "Waiting";
        lines.add(new HudPanel.Line(0, now, HudPanel.LABEL, running ? this.hudItem : "", HudPanel.VALUE));
        if (this.hudTotal > 0) {
            lines.add(new HudPanel.Line(0, "Item", HudPanel.LABEL, Math.min(this.hudIndex, this.hudTotal) + " / " + this.hudTotal, HudPanel.VALUE));
        }
        lines.add(new HudPanel.Line(0, "Flips found", HudPanel.LABEL, Integer.toString(this.hudFound), this.hudFound > 0 ? HudPanel.GOOD : HudPanel.LABEL));
        if (!this.hudLast.isEmpty()) {
            lines.add(new HudPanel.Line(0, "Last", HudPanel.LABEL, this.hudLast, HudPanel.GOOD));
        }
        if (!running && this.nextRunAt > 0L && this.nextRunAt != Long.MAX_VALUE) {
            long left = Math.max(0L, (this.nextRunAt - System.currentTimeMillis() + 999L) / 1000L);
            lines.add(new HudPanel.Line(0, "Next round", HudPanel.LABEL, "in " + left + " s", HudPanel.VALUE));
        }
        if (this.mode.is("Hold")) {
            int held = 0;
            synchronized (this) {
                for (Holding h : this.holdings.values()) {
                    held += h.count;
                }
            }
            lines.add(new HudPanel.Line(0, "Holding", HudPanel.LABEL, held + (held == 1 ? " item" : " items"), HudPanel.VALUE));
        }
        {
            lines.add(new HudPanel.Line(0, "Spent", HudPanel.LABEL, AhText.money(this.spent), HudPanel.LABEL));
            lines.add(new HudPanel.Line(0, "Sold", HudPanel.LABEL, AhText.money(this.sold), HudPanel.GOOD));
        }
        this.panel.card(dl, "FLIPPER", this.mode.get(), 0xFFE0B040, lines, "staff_list", screenW, screenH, 0.02f, screenH * 0.30f);
    }

    @Override
    protected void onDisable() {
        this.macro.stop();
        if (this.listed > 0 || this.sold > 0L) {
            ModuleChat.send(this, ModuleChat.body().text("Flipper session: spent ").value(AhText.money(this.spent)).text(", listed " + this.listed + " for ")
                .value(AhText.money(this.listedValue)).text(", sold ").value(AhText.money(this.sold)).text("."));
        }
    }

    @EventHandler
    public void onChat(PacketReceiveNettyEvent event) {
        if (event.packet instanceof class_7439 chat && !chat.comp_906() && chat.comp_763() != null) {
            String sale = Ah.onChat(chat.comp_763().getString());
            if (sale != null) {
                int at = sale.lastIndexOf(" for ");
                double money = at < 0 ? Double.NaN : Ah.money(sale.substring(at + 5));
                if (!Double.isNaN(money) && money > 0.0) {
                    this.sold += Math.round(money);
                    this.soldCount++;
                }
            }
        }
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || mc.method_1562() == null || this.macro.running() || System.currentTimeMillis() < this.nextRunAt) {
            return;
        }
        if (this.background.get() ? Ah.playerMenuOpen() : mc.field_1755 != null) {
            this.nextRunAt = System.currentTimeMillis() + 1000L;
            return;
        }
        List<class_1792> list = new ArrayList<>();
        if (this.allItems.get()) {
            list.addAll(everyItem());
        } else {
            for (String raw : this.items.get()) {
                class_1792 item = Ah.item(raw);
                if (item != null && !list.contains(item)) {
                    list.add(item);
                }
            }
        }
        if (list.isEmpty()) {
            ModuleChat.send(this, ModuleChat.body().warn("Add items").text(" to the Items list first."));
            this.setEnabled(false);
            return;
        }
        boolean hold = this.mode.is("Hold");
        boolean flip = this.mode.is("Flip") || hold;
        double money = Ah.money(this.budget.get());
        if (flip && (Double.isNaN(money) || money <= 0.0)) {
            ModuleChat.send(this, ModuleChat.body().warn("Set a Budget Per Round").text(" for " + this.mode.get() + " mode, like 1m."));
            this.setEnabled(false);
            return;
        }
        Settings s = new Settings(flip, this.tax.get(), this.undercut.get(), this.minPct.get(), orZero(Ah.money(this.minProfit.get())), orZero(Ah.money(this.maxEach.get())),
            flip ? money : 0.0, this.maxBuys.getInt(), this.capUsual.get(), (long) (this.buyTime.get() * 1000.0f), mc.field_1724.method_7334() == null ? "" : mc.field_1724.method_7334().name(),
            this.pages.getInt(), this.background.get(), list.size() > 20 || this.nonstop.get() && this.rounds > 0, hold, (long) (this.maxHold.get() * 3600000.0f), this.holdBuy.is("Safe"));
        if (hold) {
            this.loadHoldings();
            for (String id : this.holdings.keySet()) {
                class_1792 held = Ah.item(id);
                if (held != null && !list.contains(held)) {
                    list.add(0, held);
                }
            }
        }
        this.rounds++;
        this.nextRunAt = Long.MAX_VALUE;
        this.macro.start(m -> this.round(m, list, s), error -> ModuleChat.send(this, error instanceof Macro.Problem
            ? ModuleChat.body().warn(error.getMessage()).text(".") : ModuleChat.body().danger("Stopped").text(": " + error)), () -> {
                if (!this.isEnabled()) {
                    return;
                }
                if (this.nonstop.get()) {
                    // straight into the next round, no wait
                    this.nextRunAt = System.currentTimeMillis() + 300L;
                } else if (this.repeat.getInt() <= 0) {
                    this.setEnabled(false);
                } else {
                    this.nextRunAt = System.currentTimeMillis() + Math.max(MIN_REPEAT_MS, this.repeat.getInt() * 1000L);
                }
            });
    }

    private static double orZero(double v) {
        return Double.isNaN(v) || v < 0.0 ? 0.0 : v;
    }

    private record Settings(boolean flip, double tax, double undercut, double minPct, double minProfit, double maxEach, double budget, int maxBuys,
                            boolean capUsual, long buyMs, String ign, int pages, boolean hidden, boolean quiet, boolean hold, long maxHoldMs, boolean onlyBelowUsual) {
    }

    private void round(Macro m, List<class_1792> list, Settings s) {
        double budgetLeft = s.budget();
        int flips = 0, found = 0, checked = 0;
        this.hudTotal = list.size();
        this.hudIndex = 0;
        for (class_1792 item : list) {
            String label = m.call(() -> Ah.label(item));
            this.hudIndex++;
            this.hudItem = label;
            this.hudNow = "Scanning";
            Predicate<class_1799> mine = st -> Ah.plain(st, item);
            if (s.flip() && !s.hold() && m.call(() -> Ah.countOf(st -> !st.method_7960() && st.method_31574(item))) > 0) {
                if (!s.quiet()) {
                    m.run(() -> ModuleChat.send(this, ModuleChat.body().name(label).text(": skipped, you carry some already (only bought items get listed).")));
                }
                continue;
            }
            String ignKey = AhText.key(s.ign());
            List<Ah.Listing> all = null;
            for (int attempt = 0; attempt < 2 && all == null; attempt++) {
                try {
                    all = Ah.scan(m, Ah.search(item), st -> !st.method_7960() && st.method_31574(item), s.pages(), s.hidden());
                } catch (Ah.Paused paused) {
                    // you opened a menu of your own: wait until it is closed, then look again
                    m.waitFor(() -> !Ah.playerMenuOpen(), 600000L);
                    m.sleep(500L);
                }
            }
            if (all == null) {
                if (!s.quiet()) {
                    m.run(() -> ModuleChat.send(this, ModuleChat.body().name(label).text(": could not read the AH (a menu of yours was open), skipped.")));
                }
                continue;
            }
            checked++;
            List<Ah.Listing> listings = new ArrayList<>();
            int named = 0, enchanted = 0, own = 0;
            for (Ah.Listing l : all) {
                class_1799 st = l.stack();
                if (ownListing(st, ignKey)) {
                    own++;
                } else if (!Ah.plain(st, item)) {
                    if (st.method_7942() || Ah.extraGlint(st, item)) {
                        enchanted++;
                    } else {
                        named++;
                    }
                } else {
                    listings.add(l);
                }
            }
            double usual = (s.capUsual() || s.hold()) && !listings.isEmpty() ? m.call(() -> AhPriceHistoryModule.usualPrice(listings.get(0).stack(), 5)) : Double.NaN;
            if (!s.hidden()) {
                m.run(Menus::closeScreen);
            }
            if (s.hold()) {
                if (listings.isEmpty() && !s.quiet()) {
                    // nothing Hold could buy or price against: say why
                    this.report(m, label, all.size(), listings, null, usual, enchanted, named, own);
                }
                double paid = this.hold(m, item, label, listings, usual, s, budgetLeft, mine);
                budgetLeft -= paid;
                if (paid > 0.0) {
                    found++;
                    flips++;
                }
                m.sleep(s.quiet() ? 600L : 1200L);
                continue;
            }
            Plan plan = plan(listings, s, s.flip() ? budgetLeft : 0.0, usual);
            if (plan != null) {
                found++;
                this.hudFound++;
                this.hudLast = label + " +" + AhText.money(plan.profit());
            }
            if (plan != null || !s.quiet()) {
                this.report(m, label, all.size(), listings, plan, usual, enchanted, named, own);
            }
            if (!s.flip() || plan == null) {
                m.sleep(s.quiet() ? 600L : 1200L);
                continue;
            }
            if (s.hidden() && m.call(Ah::playerMenuOpen)) {
                // buying shows the AH, so wait until your own menu is closed
                m.waitFor(() -> !Ah.playerMenuOpen(), 60000L);
            }
            this.hudNow = "Buying";
            long[] result = this.flip(m, item, label, plan, s, mine);
            budgetLeft -= result[0];
            flips += result[1] > 0 ? 1 : 0;
            if (result[2] < 0L) {
                break;
            }
            if (budgetLeft <= 0.0) {
                m.run(() -> ModuleChat.send(this, ModuleChat.body().text("Budget for this round used up.")));
                break;
            }
            m.sleep(1500L);
        }
        if (!s.hidden()) {
            m.run(Menus::closeScreen);
        }
        if (list.size() > 5) {
            int n = checked, f = found;
            m.run(() -> ModuleChat.send(this, ModuleChat.body().text("Checked ").value(n).text(n == 1 ? " item" : " items").text(", ")
                .value(f).text(f == 1 ? " flip" : " flips").text(" worth it." + (this.nonstop.get() ? "" : this.repeat.getInt() > 0 ? " Looking again in " + Math.max(5, this.repeat.getInt()) + " s." : ""))));
        }
        if (s.flip() && (flips > 0 || !this.nonstop.get())) {
            int done = flips;
            m.run(() -> ModuleChat.send(this, ModuleChat.body().text("Round done: ").value(done).text(done == 1 ? " flip" : " flips").text(", spent ")
                .value(AhText.money(this.spent)).text(", listed ").value(AhText.money(this.listedValue)).text(", sold ").value(AhText.money(this.sold)).text(" so far.")));
        }
    }

    /** True when a lore line names you (your own listing). */
    private static boolean ownListing(class_1799 stack, String ignKey) {
        if (ignKey.length() < 3) {
            return false;
        }
        for (String line : AhText.lore(stack)) {
            if (AhText.key(line).contains(ignKey)) {
                return true;
            }
        }
        return false;
    }

    /** The most profitable way to buy the cheapest listings and list them just under the next one, or null. */
    static Plan plan(List<Ah.Listing> sorted, Settings s, double budget, double usual) {
        int n = sorted.size();
        if (n < MIN_LISTINGS) {
            return null;
        }
        Plan best = null;
        int most = Math.min(s.maxBuys(), n - 1);
        for (int j = 1; j <= most; j++) {
            double next = sorted.get(j).unit();
            double sell = next * (1.0 - s.undercut() / 100.0);
            if (!Double.isNaN(usual) && usual > 0.0) {
                sell = Math.min(sell, usual);
            }
            sell = roundDown(sell);
            double net = sell * (1.0 - s.tax() / 100.0);
            double cost = 0.0, profit = 0.0, maxUnit = 0.0;
            int count = 0;
            boolean ok = true;
            for (int i = 0; i < j && ok; i++) {
                Ah.Listing l = sorted.get(i);
                if (s.maxEach() > 0.0 && l.unit() > s.maxEach() || net <= l.unit()) {
                    ok = false;
                    continue;
                }
                cost += l.total();
                profit += (net - l.unit()) * l.count();
                count += l.count();
                maxUnit = Math.max(maxUnit, l.unit());
            }
            if (!ok || cost <= 0.0) {
                continue;
            }
            if (budget > 0.0 && cost > budget) {
                break;
            }
            double pct = profit / cost * 100.0;
            if (pct < s.minPct() || profit < s.minProfit()) {
                continue;
            }
            if (best == null || profit > best.profit()) {
                best = new Plan(j, count, cost, maxUnit, sell, profit, pct, next);
            }
        }
        return best;
    }

    /** Three significant digits, rounded down: 1,584,200 -> 1,580,000. */
    static double roundDown(double v) {
        if (v < 1000.0) {
            return Math.floor(v);
        }
        double scale = Math.pow(10, Math.floor(Math.log10(v)) - 2);
        return Math.floor(v / scale) * scale;
    }

    private void report(Macro m, String label, int shown, List<Ah.Listing> listings, Plan plan, double usual, int enchanted, int named, int own) {
        StringBuilder prices = new StringBuilder();
        for (int i = 0; i < Math.min(4, listings.size()); i++) {
            prices.append(i == 0 ? "" : ", ").append(AhText.money(listings.get(i).unit()));
        }
        String usualText = Double.isNaN(usual) ? "" : ", usual " + AhText.money(usual);
        m.run(() -> {
            ModuleChat.Body body = ModuleChat.body().name(label).text(": " + listings.size() + " listed" + (listings.isEmpty() ? "" : " (" + prices + ")") + usualText + ". ");
            if (plan == null) {
                if (listings.size() < MIN_LISTINGS) {
                    StringBuilder why = new StringBuilder("Too few plain listings to compare (need " + MIN_LISTINGS + ")");
                    List<String> left = new ArrayList<>();
                    if (enchanted > 0) {
                        left.add(enchanted + " enchanted");
                    }
                    if (named > 0) {
                        String example = Ah.lastRenamed;
                        left.add(named + " renamed or with contents" + (example == null ? "" : " (e.g. \"" + example + "\")"));
                    }
                    if (own > 0) {
                        left.add(own + " your own");
                    }
                    if (!left.isEmpty()) {
                        why.append("; left out: ").append(String.join(", ", left));
                    } else if (shown == 0) {
                        why.append("; the search showed none of this item");
                    }
                    body.text(why + ".");
                } else {
                    body.text("No flip worth it right now.");
                }
            } else {
                body.good("Buy " + plan.items() + " for " + AhText.money(plan.cost())).text(", list at ").value(AhText.money(plan.sellUnit()))
                    .text(" each, profit ").good("+" + AhText.money(plan.profit())).text(String.format(Locale.ROOT, " (%.0f%%) after tax.", plan.pct()));
            }
            ModuleChat.send(this, body);
        });
    }

    /** Items Hold mode bought and still keeps: count and what they cost in total. */
    private static final class Holding {
        int count;
        double cost;
        long since;
    }

    private final java.util.Map<String, Holding> holdings = new java.util.LinkedHashMap<>();
    private boolean holdingsLoaded;

    private static java.nio.file.Path holdingsFile() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("flipper-holdings.txt");
    }

    private synchronized void loadHoldings() {
        if (this.holdingsLoaded) {
            return;
        }
        this.holdingsLoaded = true;
        try {
            java.nio.file.Path file = holdingsFile();
            if (!java.nio.file.Files.exists(file)) {
                return;
            }
            for (String line : java.nio.file.Files.readAllLines(file)) {
                String[] p = line.split(";");
                if (p.length < 4) {
                    continue;
                }
                Holding h = new Holding();
                h.count = Integer.parseInt(p[1].trim());
                h.cost = Double.parseDouble(p[2].trim());
                h.since = Long.parseLong(p[3].trim());
                if (h.count > 0) {
                    this.holdings.put(p[0].trim(), h);
                }
            }
        } catch (Exception ignored) {
            // a broken file only loses the list, never the items
        }
    }

    private synchronized void saveHoldings() {
        StringBuilder out = new StringBuilder();
        for (java.util.Map.Entry<String, Holding> e : this.holdings.entrySet()) {
            Holding h = e.getValue();
            out.append(e.getKey()).append(';').append(h.count).append(';').append(Math.round(h.cost)).append(';').append(h.since).append('\n');
        }
        try {
            java.nio.file.Files.createDirectories(holdingsFile().getParent());
            java.nio.file.Files.writeString(holdingsFile(), out.toString());
        } catch (Exception ignored) {
            // kept in memory for this session
        }
    }

    /**
     * Hold mode: buys copies that cost clearly less than the usual price, keeps them, and lists them only once the AH
     * pays enough again (the profit after tax reaches Min Profit %). Returns the money spent.
     */
    private double hold(Macro m, class_1792 item, String label, List<Ah.Listing> listings, double usual, Settings s, double budgetLeft, Predicate<class_1799> mine) {
        String id = class_7923.field_41178.method_10221(item).toString();
        double market = !Double.isNaN(usual) && usual > 0.0 ? usual : listings.size() >= MIN_LISTINGS ? Ah.median(listings) : Double.NaN;
        double keep = 1.0 - s.tax() / 100.0;
        Holding h;
        synchronized (this) {
            h = this.holdings.get(id);
        }
        if (h != null) {
            int have = m.call(() -> Ah.countOf(mine));
            if (have < h.count) {
                // some were moved away or used: only what is still there counts
                h.cost = h.count <= 0 ? 0.0 : h.cost * have / h.count;
                h.count = have;
            }
            if (h.count <= 0) {
                synchronized (this) {
                    this.holdings.remove(id);
                }
                this.saveHoldings();
                return 0.0;
            }
            double each = h.cost / h.count;
            double lowest = listings.isEmpty() ? market : listings.get(0).unit();
            if (Double.isNaN(lowest) || lowest <= 0.0) {
                return 0.0;
            }
            double sell = roundDown(lowest * (1.0 - s.undercut() / 100.0));
            double gain = (sell * keep - each) * h.count;
            boolean worth = sell * keep >= each * (1.0 + s.minPct() / 100.0) && gain >= s.minProfit();
            boolean late = s.maxHoldMs() > 0L && System.currentTimeMillis() - h.since > s.maxHoldMs() && sell * keep >= each;
            if (!worth && !late) {
                if (!s.quiet()) {
                    double target = roundDown(each * (1.0 + s.minPct() / 100.0) / keep);
                    int count = h.count;
                    m.run(() -> ModuleChat.send(this, ModuleChat.body().name(label).text(": holding " + count + ", bought at " + AhText.money(each) + " each. AH now ")
                        .value(AhText.money(lowest)).text(", selling from ").value(AhText.money(target)).text(".")));
                }
                return 0.0;
            }
            if (s.hidden() && m.call(Ah::playerMenuOpen)) {
                m.waitFor(() -> !Ah.playerMenuOpen(), 60000L);
            }
            Holding held = h;
            long[] put = this.listInventory(m, label, sell, held.count, mine);
            int done = (int) put[0];
            if (done > 0) {
                held.cost -= each * done;
                held.count -= done;
                synchronized (this) {
                    if (held.count <= 0) {
                        this.holdings.remove(id);
                    }
                }
                this.saveHoldings();
                long doneFor = put[1];
                double profit = (sell * keep - each) * done;
                this.hudLast = label + " +" + AhText.money(profit);
                m.run(() -> {
                    this.listed += done;
                    this.listedValue += doneFor;
                    ModuleChat.send(this, ModuleChat.body().good("Listed " + done + "x " + label).text(" at ").value(AhText.money(sell)).text(" each (bought at " + AhText.money(each)
                        + "), profit ").good("+" + AhText.money(profit)).text(" after tax" + (late && !worth ? ", held too long so sold at cost" : "") + "."));
                });
            }
            return 0.0;
        }
        if (!s.onlyBelowUsual()) {
            // "Fast": buy the cheapest listings you can afford and wait until the AH pays Min Profit % more
            if (budgetLeft <= 0.0 || listings.isEmpty()) {
                return 0.0;
            }
            int items = 0, taken = 0;
            double cost = 0.0, maxUnit = 0.0;
            for (Ah.Listing l : listings) {
                if (taken >= s.maxBuys() || cost + l.total() > budgetLeft || s.maxEach() > 0.0 && l.unit() > s.maxEach()) {
                    break;
                }
                taken++;
                items += l.count();
                cost += l.total();
                maxUnit = Math.max(maxUnit, l.unit());
            }
            if (taken == 0) {
                if (!s.quiet()) {
                    String cheapest = AhText.money(listings.get(0).unit());
                    m.run(() -> ModuleChat.send(this, ModuleChat.body().name(label).text(": cheapest " + cheapest + ", over your budget or Max Price Each.")));
                }
                return 0.0;
            }
            return this.holdBuy(m, item, label, id, items, cost, maxUnit, market, s);
        }
        if (Double.isNaN(market) || budgetLeft <= 0.0) {
            if (!s.quiet() && Double.isNaN(market)) {
                m.run(() -> ModuleChat.send(this, ModuleChat.body().name(label).text(": no usual price yet (too few listings and no AH Price History), skipped.")));
            }
            return 0.0;
        }
        double limit = market * keep / (1.0 + s.minPct() / 100.0);
        if (s.maxEach() > 0.0) {
            limit = Math.min(limit, s.maxEach());
        }
        int items = 0, taken = 0;
        double cost = 0.0, maxUnit = 0.0, gain = 0.0;
        for (Ah.Listing l : listings) {
            if (l.unit() > limit || taken >= s.maxBuys() || cost + l.total() > budgetLeft) {
                break;
            }
            taken++;
            items += l.count();
            cost += l.total();
            maxUnit = Math.max(maxUnit, l.unit());
            gain += (market * keep - l.unit()) * l.count();
        }
        if (taken == 0 || gain < s.minProfit()) {
            if (!s.quiet()) {
                double buyBelow = limit;
                String cheapest = listings.isEmpty() ? "none listed" : "cheapest " + AhText.money(listings.get(0).unit());
                m.run(() -> ModuleChat.send(this, ModuleChat.body().name(label).text(": usual " + AhText.money(market) + ", " + cheapest + ", buys below ")
                    .value(AhText.money(buyBelow)).text(".")));
            }
            return 0.0;
        }
        return this.holdBuy(m, item, label, id, items, cost, maxUnit, market, s);
    }

    /** Buys up to "items" items at most maxUnit each for Hold mode and remembers them. Returns the money spent. */
    private double holdBuy(Macro m, class_1792 item, String label, String id, int items, double cost, double maxUnit, double market, Settings s) {
        double keep = 1.0 - s.tax() / 100.0;
        if (s.hidden() && m.call(Ah::playerMenuOpen)) {
            m.waitFor(() -> !Ah.playerMenuOpen(), 60000L);
        }
        this.hudNow = "Buying";
        // Fast: busy items (totems) are often gone before the click lands, so the next ones up to 5 % dearer are fine too
        double slack = s.onlyBelowUsual() ? 1.0 : FAST_SLACK;
        double top = s.maxEach() > 0.0 ? Math.min(maxUnit * slack, Math.max(maxUnit, s.maxEach())) : maxUnit * slack;
        String ignKey = AhText.key(s.ign());
        Predicate<class_1799> filter = st -> Ah.plain(st, item) && !ownListing(st, ignKey) && AhPurchase.unitPrice(st) <= top + 0.5;
        long perListing = (long) Math.ceil(top * 64.0);
        long cap = (long) Math.ceil(cost * slack * 1.01) + 1L;
        int want = items;
        AhPurchase purchase = m.call(() -> AhPurchase.startAny(this, item, label, Ah.search(item), filter, want, perListing, REFRESH_MS, cap));
        long until = System.currentTimeMillis() + s.buyMs();
        try {
            while (purchase.status() == AhPurchase.Status.RUNNING && System.currentTimeMillis() < until) {
                m.sleep(250L);
            }
        } finally {
            if (purchase.status() == AhPurchase.Status.RUNNING) {
                purchase.cancel();
            }
        }
        long paid = purchase.spent();
        int got = purchase.boughtItems();
        m.sleep(600L);
        m.run(Menus::closeScreen);
        m.run(() -> this.spent += paid);
        if (got <= 0) {
            m.run(() -> ModuleChat.send(this, ModuleChat.body().name(label).text(": someone was faster, nothing bought.")));
            return paid;
        }
        synchronized (this) {
            Holding nh = this.holdings.computeIfAbsent(id, k -> new Holding());
            if (nh.count == 0) {
                nh.since = System.currentTimeMillis();
            }
            nh.count += got;
            nh.cost += paid;
        }
        this.saveHoldings();
        double each = (double) paid / got;
        double target = roundDown(each * (1.0 + s.minPct() / 100.0) / keep);
        this.hudLast = "Bought " + got + "x " + label;
        String usualText = Double.isNaN(market) ? "" : " (usual " + AhText.money(market) + ")";
        m.run(() -> ModuleChat.send(this, ModuleChat.body().good("Bought " + got + "x " + label).text(" for ").value(AhText.money(paid)).text(usualText
            + ". Holding until the AH pays ").value(AhText.money(target)).text(" or more.")));
        return paid;
    }

    /**
     * Lists stacks from the inventory at sellUnit each, at most maxItems items (whole stacks only).
     * Returns {items listed, money listed for, -1 when the AH listings are full}.
     */
    private long[] listInventory(Macro m, String label, double sellUnit, int maxItems, Predicate<class_1799> mine) {
        int listedItems = 0;
        long listedFor = 0L;
        boolean stop = false;
        java.util.Set<Integer> skipped = new java.util.HashSet<>();
        for (int pass = 0; pass < 40 && listedItems < maxItems; pass++) {
            List<Integer> slots = m.call(() -> Ah.stacksOf(mine));
            slots.removeAll(skipped);
            if (slots.isEmpty()) {
                break;
            }
            int slot = slots.get(0);
            int size = m.call(() -> Menus.player().method_31548().method_5438(slot).method_7947());
            if (size > maxItems - listedItems) {
                // a stack bigger than what is left to list stays (it holds items that are not the flipper's)
                skipped.add(slot);
                continue;
            }
            int held = m.call(() -> Ah.hold(slot));
            if (held <= 0) {
                break;
            }
            m.sleep(250L);
            long total = Math.max(1L, Math.round(sellUnit * held));
            this.hudNow = "Listing";
            Ah.Sold result = Ah.sellHeld(m, total, mine);
            if (result == Ah.Sold.LISTED) {
                listedItems += held;
                listedFor += total;
                m.sleep(900L);
                continue;
            }
            String why = result == Ah.Sold.FULL ? "your AH listings are full" : "the server did not list it";
            m.run(() -> ModuleChat.send(this, ModuleChat.body().warn("Could not list " + label).text(": " + why + ". The rest stays in your inventory.")));
            stop = result == Ah.Sold.FULL;
            break;
        }
        return new long[]{listedItems, listedFor, stop ? -1L : 0L};
    }

    /** Buys the planned listings and lists them. Returns {spent, items listed, -1 to stop the round}. */
    private long[] flip(Macro m, class_1792 item, String label, Plan plan, Settings s, Predicate<class_1799> mine) {
        double maxUnit = plan.maxUnit();
        String ignKey = AhText.key(s.ign());
        Predicate<class_1799> filter = st -> Ah.plain(st, item) && !ownListing(st, ignKey) && AhPurchase.unitPrice(st) <= maxUnit + 0.5;
        long perListing = (long) Math.ceil(maxUnit * 64.0);
        long cap = (long) Math.ceil(plan.cost() * 1.01) + 1L;
        AhPurchase purchase = m.call(() -> AhPurchase.startAny(this, item, label, Ah.search(item), filter, plan.items(), perListing, REFRESH_MS, cap));
        long until = System.currentTimeMillis() + s.buyMs();
        try {
            while (purchase.status() == AhPurchase.Status.RUNNING && System.currentTimeMillis() < until) {
                m.sleep(250L);
            }
        } finally {
            if (purchase.status() == AhPurchase.Status.RUNNING) {
                purchase.cancel();
            }
        }
        long paid = purchase.spent();
        int got = purchase.boughtItems();
        m.run(() -> this.spent += paid);
        m.sleep(800L);
        m.run(Menus::closeScreen);
        if (got <= 0) {
            m.run(() -> ModuleChat.send(this, ModuleChat.body().name(label).text(": someone was faster, nothing bought.")));
            return new long[]{paid, 0L, 0L};
        }
        m.sleep(400L);
        long[] put = this.listInventory(m, label, plan.sellUnit(), Integer.MAX_VALUE, mine);
        int listedItems = (int) put[0];
        long listedFor = put[1];
        boolean stop = put[2] < 0L;
        int doneItems = listedItems;
        long doneFor = listedFor;
        m.run(() -> {
            this.listed += doneItems;
            this.listedValue += doneFor;
            ModuleChat.send(this, ModuleChat.body().good("Flipped " + label).text(": bought " + got + " for ").value(AhText.money(paid)).text(", listed " + doneItems + " for ")
                .value(AhText.money(doneFor)).text("."));
        });
        return new long[]{paid, doneItems, stop ? -1L : 0L};
    }
}
