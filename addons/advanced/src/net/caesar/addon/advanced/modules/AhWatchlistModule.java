package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.KeyInputEvent;
import net.anubis.client.event.impl.MouseInputEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.ChallengeToast;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.impl.donutmacros.AhPurchase;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringSetting;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1935;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_746;

/**
 * AH Watchlist: up to five items, each with the most you would pay for one. Whenever an auction house page is open the
 * listings are checked, and every few seconds the items are looked up with /ah, in the background while you play (or
 * only while you are AFK, if you like).
 * A listing at or below your price gives a chat line, a toast, a sound and optionally a Discord message. Auto Buy then
 * buys it with the client's own AH buyer (only after a lookup of its own, never while you browse).
 */
public final class AhWatchlistModule extends ClientModule {
    private static final int SLOTS = 5;
    private static final long AFK_MS = 30000L;
    private static final long SEEN_MS = 15L * 60L * 1000L;

    private final StringSetting[] items = new StringSetting[SLOTS];
    private final StringSetting[] prices = new StringSetting[SLOTS];
    private final NumberSetting every;
    private final BooleanSetting onlyAfk;
    private final BooleanSetting background;
    private final BooleanSetting autoBuy;
    private final NumberSetting buyAmount;
    private final StringSetting budget;
    private final BooleanSetting sound;
    private final StringSetting url;
    private final BooleanSetting ping;

    private final Macro macro = new Macro("Caesar AH Watchlist");
    private final Map<String, Long> seen = new HashMap<>();
    private volatile long activeAt;
    private long nextCheckAt, nextPassiveAt;
    private double lx, ly, lz;
    private float lyaw, lpitch;
    private String lastPage = "";
    private long spentTotal;

    public AhWatchlistModule() {
        super("ah-watchlist", "AH Watchlist", "Tells you when one of your items is on the AH for your price, and can buy it.", ModuleCategory.DONUT_MACROS);
        for (int i = 0; i < SLOTS; i++) {
            int n = i + 1;
            int self = i;
            this.items[i] = this.addSetting("item-" + n, new StringSetting("Item " + n, "").itemPicker());
            this.prices[i] = this.addSetting("max-" + n, new StringSetting("Max Price Each " + n, "").hint("e.g. 50k or 1.2m"));
            if (i > 0) {
                int prev = i - 1;
                this.items[i].visibleWhen(() -> !blank(this.items[prev].get()) || !blank(this.items[self].get()));
            }
            this.prices[i].visibleWhen(() -> !blank(this.items[self].get()));
        }
        this.every = this.addSetting("every-sec", new NumberSetting("Look Up Every (s, 0 = off)", 30.0f, 0.0f, 600.0f).step(5.0f));
        this.background = this.addSetting("background", new BooleanSetting("Background Look Up", true));
        this.onlyAfk = this.addSetting("only-afk-v2", new BooleanSetting("Look Up Only While AFK", false));
        this.autoBuy = this.addSetting("auto-buy", new BooleanSetting("Auto Buy", false));
        this.buyAmount = this.addSetting("buy-amount", new NumberSetting("Buy Up To (items)", 1.0f, 1.0f, 576.0f).step(1.0f));
        this.budget = this.addSetting("budget", new StringSetting("Auto Buy Budget", "").hint("e.g. 2m, empty = no limit"));
        this.sound = this.addSetting("sound", new BooleanSetting("Sound", true));
        this.url = this.addSetting("webhook-url", new StringSetting("Webhook URL", "").hint("https://discord.com/api/webhooks/..."));
        this.ping = this.addSetting("ping", new BooleanSetting("Ping @everyone", false));
        this.url.privateValue();
        this.onlyAfk.visibleWhen(() -> this.every.getInt() > 0);
        this.background.visibleWhen(() -> this.every.getInt() > 0);
        this.autoBuy.visibleWhen(() -> this.every.getInt() > 0);
        this.buyAmount.visibleWhen(() -> this.every.getInt() > 0 && this.autoBuy.get());
        this.budget.visibleWhen(() -> this.every.getInt() > 0 && this.autoBuy.get());
        this.ping.visibleWhen(() -> Webhook.valid(this.url.get()));
        this.addSetting("look-up", new ActionSetting("Look Up Now", () -> this.lookUp(true)));
        this.addSetting("test", new ActionSetting("Send Test", () -> Webhook.post(this.url.get(), "AH Watchlist",
            "AH Watchlist is connected. Deals will appear here.", 0xC8404A, false, msg -> ModuleChat.send(this, msg))));
    }

    /** One watched item. */
    private record Watch(class_1792 item, double max, String label) {
    }

    @Override
    protected void onEnable() {
        this.activeAt = System.currentTimeMillis();
        this.nextCheckAt = System.currentTimeMillis() + 10000L;
        this.lastPage = "";
        this.spentTotal = 0L;
        List<Watch> watches = this.watches(true);
        if (watches.isEmpty()) {
            ModuleChat.send(this, ModuleChat.body().warn("Pick an item and a max price").text(" to watch."));
        }
    }

    @Override
    protected void onDisable() {
        this.macro.stop();
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    /** The filled-in entries; with complain=true unreadable ones are reported once. */
    private List<Watch> watches(boolean complain) {
        List<Watch> out = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            if (blank(this.items[i].get())) {
                continue;
            }
            class_1792 item = Ah.item(this.items[i].get());
            double max = Ah.money(this.prices[i].get());
            if (item == null || Double.isNaN(max) || max <= 0.0) {
                if (complain) {
                    ModuleChat.send(this, ModuleChat.body().warn("Item " + (i + 1)).text(item == null ? ": unknown item." : ": set a max price, like 50k."));
                }
                continue;
            }
            out.add(new Watch(item, max, Ah.label(item)));
        }
        return out;
    }

    @EventHandler
    public void onKey(KeyInputEvent event) {
        this.activeAt = System.currentTimeMillis();
    }

    @EventHandler
    public void onMouse(MouseInputEvent event) {
        this.activeAt = System.currentTimeMillis();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        if (me == null || mc.method_1562() == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (me.method_23317() != this.lx || me.method_23318() != this.ly || me.method_23321() != this.lz || me.method_36454() != this.lyaw || me.method_36455() != this.lpitch) {
            this.lx = me.method_23317();
            this.ly = me.method_23318();
            this.lz = me.method_23321();
            this.lyaw = me.method_36454();
            this.lpitch = me.method_36455();
            if (!this.macro.running()) {
                this.activeAt = now;
            }
        }
        if (now >= this.nextPassiveAt) {
            this.nextPassiveAt = now + 500L;
            this.passive();
        }
        if (this.every.getInt() > 0 && !this.macro.running() && now >= this.nextCheckAt) {
            boolean busy = this.background.get() ? Ah.playerMenuOpen() : mc.field_1755 != null;
            if (busy || this.onlyAfk.get() && now - this.activeAt < AFK_MS) {
                this.nextCheckAt = now + 1000L;
                return;
            }
            this.nextCheckAt = now + Math.max(5000L, this.every.getInt() * 1000L);
            this.lookUp(false);
        }
    }

    /** Checks the AH page that is open right now. */
    private void passive() {
        if (!Ah.open()) {
            this.lastPage = "";
            return;
        }
        String page = Menus.fingerprint();
        if (page.equals(this.lastPage)) {
            return;
        }
        this.lastPage = page;
        List<Watch> watches = this.watches(false);
        if (watches.isEmpty()) {
            return;
        }
        for (Ah.Listing listing : Ah.listings(null)) {
            for (Watch w : watches) {
                if (matches(listing.stack(), w.item()) && listing.unit() <= w.max()) {
                    this.alert(w, listing);
                }
            }
        }
    }

    private static boolean matches(class_1799 stack, class_1792 item) {
        return !stack.method_7960() && stack.method_31574(item) && !Ah.extraGlint(stack, item);
    }

    private static String listingKey(Ah.Listing listing) {
        return Menus.id(listing.stack()) + "|" + listing.count() + "|" + Math.round(listing.total()) + "|" + Menus.name(listing.stack()).hashCode();
    }

    /** Tells you about a listing once. Returns true if it was new. Game thread. */
    private boolean alert(Watch w, Ah.Listing listing) {
        long now = System.currentTimeMillis();
        this.seen.values().removeIf(t -> now - t > SEEN_MS);
        String key = listingKey(listing);
        if (this.seen.containsKey(key)) {
            return false;
        }
        this.seen.put(key, now);
        String each = AhText.money(listing.unit());
        ModuleChat.Body body = ModuleChat.body().good(w.label()).text(" for ").value(each).text(listing.count() > 1 ? " each (" + listing.count() + " for " + AhText.money(listing.total()) + ")" : "")
            .text(", your max ").value(AhText.money(w.max())).text(".");
        ModuleChat.sendAlways(this, body);
        ChallengeToast.addOrUpdate(new class_1799((class_1935) w.item()), "AH Watchlist", class_2561.method_43470(w.label() + " for " + each), this.sound.get());
        if (Webhook.valid(this.url.get())) {
            Webhook.post(this.url.get(), "AH deal: " + w.label(), "**" + each + "** each" + (listing.count() > 1 ? " (" + listing.count() + " for " + AhText.money(listing.total()) + ")" : "")
                + ", your max " + AhText.money(w.max()) + ".", 0x5BC85B, this.ping.get(), null);
        }
        return true;
    }

    /** Looks every watched item up with /ah. Auto Buy buys what is at or below the max. */
    private void lookUp(boolean byHand) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || mc.method_1562() == null) {
            return;
        }
        if (this.macro.running()) {
            if (byHand) {
                ModuleChat.send(this, ModuleChat.body().text("Already looking."));
            }
            return;
        }
        List<Watch> watches = this.watches(byHand);
        if (watches.isEmpty()) {
            if (byHand) {
                ModuleChat.send(this, ModuleChat.body().warn("Nothing to look up").text(": pick an item and a max price."));
            }
            return;
        }
        boolean buy = this.autoBuy.get();
        int amount = this.buyAmount.getInt();
        double limit = Ah.money(this.budget.get());
        long budgetLeft = Double.isNaN(limit) || limit <= 0.0 ? 0L : Math.max(1L, Math.round(limit) - this.spentTotal);
        boolean budgetSet = !Double.isNaN(limit) && limit > 0.0;
        if (buy && budgetSet && Math.round(limit) - this.spentTotal <= 0L) {
            buy = false;
            ModuleChat.send(this, ModuleChat.body().text("Auto Buy budget used up (").value(AhText.money(this.spentTotal)).text("), only looking."));
        }
        boolean doBuy = buy;
        boolean hidden = this.background.get();
        this.macro.start(m -> this.run(m, watches, byHand, doBuy, amount, budgetLeft, hidden), error -> ModuleChat.send(this,
            error instanceof Macro.Problem ? ModuleChat.body().warn(error.getMessage()).text(".") : ModuleChat.body().danger("Stopped").text(": " + error)), null);
    }

    private void run(Macro m, List<Watch> watches, boolean byHand, boolean buy, int amount, long budgetLeft, boolean hidden) {
        long startedAt = System.currentTimeMillis();
        int deals = 0;
        long left = budgetLeft;
        for (Watch w : watches) {
            if (!byHand && this.onlyAfk.get() && this.activeAt > startedAt) {
                m.run(Menus::closeScreen);
                return;
            }
            Predicate<class_1799> match = s -> matches(s, w.item());
            List<Ah.Listing> listings;
            try {
                listings = Ah.scan(m, Ah.search(w.item()), match, 1, hidden);
            } catch (Ah.Paused paused) {
                // you opened a menu of your own; the next look-up tries again
                return;
            }
            List<Ah.Listing> cheap = new ArrayList<>();
            for (Ah.Listing l : listings) {
                if (l.unit() <= w.max()) {
                    cheap.add(l);
                }
            }
            int fresh = m.call(() -> {
                int n = 0;
                for (Ah.Listing l : cheap) {
                    if (this.alert(w, l)) {
                        n++;
                    }
                }
                return n;
            });
            deals += cheap.size();
            if (byHand && cheap.isEmpty()) {
                String low = listings.isEmpty() ? "none listed" : "cheapest " + AhText.money(listings.get(0).unit());
                m.run(() -> ModuleChat.send(this, ModuleChat.body().name(w.label()).text(": " + low + ", your max ").value(AhText.money(w.max())).text(".")));
            }
            if (!hidden) {
                m.run(Menus::closeScreen);
            }
            if (buy && !cheap.isEmpty() && (fresh > 0 || byHand)) {
                if (hidden && m.call(Ah::playerMenuOpen)) {
                    // buying shows the AH, so wait until your own menu is closed
                    m.waitFor(() -> !Ah.playerMenuOpen(), 60000L);
                }
                left = this.buy(m, w, amount, left, budgetLeft > 0L);
                if (left < 0L) {
                    break;
                }
            }
            m.sleep(hidden ? 400L : 1200L);
        }
        if (!hidden) {
            m.run(Menus::closeScreen);
        }
        if (byHand && deals == 0) {
            m.run(() -> ModuleChat.send(this, ModuleChat.body().text("No deals right now.")));
        }
    }

    /** Buys with the client's AH buyer; returns the budget left (-1 when it is used up). */
    private long buy(Macro m, Watch w, int amount, long left, boolean limited) {
        long maxUnit = (long) Math.floor(w.max());
        long perListing = maxUnit * 64L;
        Predicate<class_1799> filter = s -> matches(s, w.item()) && AhPurchase.unitPrice(s) <= w.max();
        AhPurchase purchase = m.call(() -> AhPurchase.startAny(this, w.item(), w.label(), Ah.search(w.item()), filter, amount, perListing, AuctionFlipperModule.REFRESH_MS, limited ? left : 0L));
        long until = System.currentTimeMillis() + 30000L;
        try {
            while (purchase.status() == AhPurchase.Status.RUNNING && System.currentTimeMillis() < until) {
                m.sleep(250L);
            }
        } finally {
            if (purchase.status() == AhPurchase.Status.RUNNING) {
                purchase.cancel();
            }
        }
        int got = purchase.boughtItems();
        long spent = purchase.spent();
        m.run(() -> {
            this.spentTotal += spent;
            if (got > 0) {
                ModuleChat.sendAlways(this, ModuleChat.body().good("Bought " + got + "x " + w.label()).text(" for ").value(AhText.money(spent)).text("."));
                if (Webhook.valid(this.url.get())) {
                    Webhook.post(this.url.get(), "AH Watchlist bought " + w.label(), "Bought **" + got + "x " + w.label() + "** for **" + AhText.money(spent) + "**.", 0x5BC85B, false, null);
                }
            } else {
                ModuleChat.send(this, ModuleChat.body().text("Could not buy ").name(w.label()).text(", someone was faster."));
            }
        });
        m.sleep(600L);
        if (!limited) {
            return 0L;
        }
        long rest = left - spent;
        return rest <= 0L ? -1L : rest;
    }
}
