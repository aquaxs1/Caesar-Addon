package net.caesar.addon.advanced.modules;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.Setting;
import net.anubis.client.module.setting.StringSetting;
import net.minecraft.class_1799;
import net.minecraft.class_310;

/**
 * "Auto Price" for the client's AH Sniper, the Auction Flipper's way: before sniping it reads the AH (in the
 * background), takes the usual price (AH Price History, else the middle of the listings), and sets Buy Below so a
 * resale just under that price still leaves Min Profit % after the AH tax. With Auto Sell on, Sell Price is set too.
 */
public final class SniperAutoPrice {
    private static final class State {
        BooleanSetting auto;
        NumberSetting minPct, tax, undercut;
        final Macro macro = new Macro("Caesar Sniper Auto Price");
        boolean resolving;
    }

    private static final Map<ClientModule, State> STATES = new WeakHashMap<>();

    private SniperAutoPrice() {
    }

    public static void install(ClientModule module) {
        try {
            State st = new State();
            st.auto = module.addSetting("auto-price", new BooleanSetting("Auto Price", false));
            st.minPct = module.addSetting("auto-min-profit", new NumberSetting("Min Profit %", 15.0f, 1.0f, 200.0f).step(1.0f));
            st.tax = module.addSetting("auto-tax", new NumberSetting("AH Tax %", 5.0f, 0.0f, 30.0f).step(0.5f));
            st.undercut = module.addSetting("auto-undercut", new NumberSetting("Undercut %", 1.0f, 0.0f, 20.0f).step(0.5f));
            st.minPct.visibleWhen(st.auto::get);
            st.tax.visibleWhen(st.auto::get);
            st.undercut.visibleWhen(st.auto::get);
            Object maxPrice = field(module, "maxPrice");
            Object sellPrice = field(module, "sellPrice");
            Object autoSell = field(module, "autoSell");
            if (maxPrice instanceof Setting s) {
                s.visibleWhen(() -> !st.auto.get());
            }
            if (sellPrice instanceof Setting s && autoSell instanceof BooleanSetting sell) {
                s.visibleWhen(() -> sell.get() && !st.auto.get());
            }
            synchronized (STATES) {
                STATES.put(module, st);
            }
        } catch (Throwable ignored) {
            // another client version: the sniper stays as it is
        }
    }

    public static void stop(ClientModule module) {
        State st = state(module);
        if (st != null) {
            st.macro.stop();
        }
    }

    /** True = the sniper waits: the prices are worked out first and the sniper starts afterwards. */
    public static boolean beforeEnable(ClientModule module) {
        State st = state(module);
        if (st == null || !st.auto.get()) {
            return false;
        }
        if (st.resolving) {
            st.resolving = false;
            return false;
        }
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || mc.method_1562() == null) {
            return false;
        }
        try {
            String raw = ((StringSetting) field(module, "item")).get();
            String enchants = field(module, "enchants") instanceof StringSetting e ? e.get() : "";
            boolean exact = !(field(module, "enchantMatch") instanceof net.anubis.client.module.setting.ModeSetting mode) || mode.is("Exactly these");
            Class<?> targetType = Class.forName(module.getClass().getPackageName() + ".SnipeTarget");
            Method parse = targetType.getDeclaredMethod("parse", String.class, String.class, boolean.class, long.class, int.class);
            parse.setAccessible(true);
            Object target = parse.invoke(null, raw, enchants, exact, 1L, 0);
            if (target == null) {
                ModuleChat.send(module, ModuleChat.body().warn("Pick an item to snipe first."));
                module.requestDisable();
                return true;
            }
            Field searchField = targetType.getDeclaredField("search");
            searchField.setAccessible(true);
            Field labelField = targetType.getDeclaredField("displayName");
            labelField.setAccessible(true);
            Method sameKind = targetType.getDeclaredMethod("sameKind", class_1799.class);
            sameKind.setAccessible(true);
            String search = (String) searchField.get(target);
            String label = (String) labelField.get(target);
            Predicate<class_1799> kind = stack -> {
                try {
                    return (Boolean) sameKind.invoke(target, stack);
                } catch (ReflectiveOperationException e) {
                    return false;
                }
            };
            String ign = mc.field_1724.method_7334() == null ? "" : AhText.key(mc.field_1724.method_7334().name());
            ModuleChat.send(module, ModuleChat.body().text("Auto Price: reading the AH for ").name(label).text("..."));
            st.macro.start(m -> resolve(m, module, st, search, label, kind, ign), error -> {
                ModuleChat.send(module, error instanceof Macro.Problem ? ModuleChat.body().warn(error.getMessage()).text(".") : ModuleChat.body().danger("Auto Price failed").text(": " + error));
                module.requestDisable();
            }, null);
            return true;
        } catch (Throwable t) {
            ModuleChat.send(module, ModuleChat.body().warn("Auto Price is not available here").text(", set Buy Below yourself."));
            module.requestDisable();
            return true;
        }
    }

    private static void resolve(Macro m, ClientModule module, State st, String search, String label, Predicate<class_1799> kind, String ign) {
        List<Ah.Listing> all = null;
        for (int attempt = 0; attempt < 3 && all == null; attempt++) {
            try {
                all = Ah.scan(m, search, kind, 2, true);
            } catch (Ah.Paused paused) {
                m.waitFor(() -> !Ah.playerMenuOpen(), 120000L);
                m.sleep(500L);
            }
        }
        if (all == null) {
            throw new Macro.Problem("Auto Price: could not read the AH");
        }
        List<Ah.Listing> listings = new ArrayList<>();
        for (Ah.Listing l : all) {
            boolean own = false;
            if (ign.length() >= 3) {
                for (String line : AhText.lore(l.stack())) {
                    own |= AhText.key(line).contains(ign);
                }
            }
            if (!own) {
                listings.add(l);
            }
        }
        double usual = listings.isEmpty() ? Double.NaN : m.call(() -> AhPriceHistoryModule.usualPrice(listings.get(0).stack(), 5));
        double market = !Double.isNaN(usual) && usual > 0.0 ? usual : listings.size() >= 3 ? Ah.median(listings) : Double.NaN;
        if (Double.isNaN(market) || market <= 0.0) {
            throw new Macro.Problem("Auto Price: only " + listings.size() + " listings of " + label + " and no AH Price History yet, set Buy Below yourself");
        }
        double keep = 1.0 - st.tax.get() / 100.0;
        long sell = (long) AuctionFlipperModule.roundDown(market * (1.0 - st.undercut.get() / 100.0));
        long buyBelow = (long) Math.floor(sell * keep / (1.0 + st.minPct.get() / 100.0));
        if (buyBelow <= 0L || sell <= buyBelow) {
            throw new Macro.Problem("Auto Price: the usual price is too low to make a profit");
        }
        String cheapest = listings.isEmpty() ? "none listed" : "cheapest " + AhText.money(listings.get(0).unit());
        m.run(() -> {
            try {
                ((StringSetting) field(module, "maxPrice")).set(Ah.exactMoney(buyBelow));
                boolean autoSell = field(module, "autoSell") instanceof BooleanSetting b && b.get();
                if (autoSell) {
                    ((StringSetting) field(module, "sellPrice")).set(Ah.exactMoney(sell));
                }
                ModuleChat.send(module, ModuleChat.body().text("Auto Price: usual ").value(AhText.money(market)).text(" (" + cheapest + "), buys below ")
                    .good(AhText.money(buyBelow)).text(autoSell ? ", sells at " + AhText.money(sell) : "").text("."));
                if (module.isEnabled()) {
                    st.resolving = true;
                    Method onEnable = ClientModule.class.getDeclaredMethod("onEnable");
                    onEnable.setAccessible(true);
                    onEnable.invoke(module);
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            } finally {
                st.resolving = false;
            }
        });
    }

    private static State state(ClientModule module) {
        synchronized (STATES) {
            return STATES.get(module);
        }
    }

    private static Object field(Object o, String name) throws ReflectiveOperationException {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(o);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }
}
