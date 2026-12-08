package net.caesar.addon.advanced.modules;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_124;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_465;
import net.minecraft.class_7923;
import net.minecraft.class_9304;
import net.minecraft.class_9334;

/**
 * Remembers every price seen in the auction house and shows the usual price, the lowest price and
 * whether the hovered offer is cheap or expensive in the item tooltip.
 */
public final class AhPriceHistoryModule extends ClientModule {
    private static final int MAX_PER_ITEM = 300;
    private static final long SAME_LISTING_MS = 6L * 3600L * 1000L;
    private static final long DAY_MS = 24L * 3600L * 1000L;
    private static AhPriceHistoryModule instance;

    private final NumberSetting days = this.addSetting("days", new NumberSetting("Days", 14.0f, 1.0f, 60.0f).step(1.0f));
    private final BooleanSetting everywhere = this.addSetting("everywhere", new BooleanSetting("Show Everywhere", true));
    private final BooleanSetting deal = this.addSetting("deal", new BooleanSetting("Show Deal %", true));
    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat On Deals", false));
    private final NumberSetting dealPercent = this.addSetting("deal-percent", new NumberSetting("Deal Below %", 30.0f, 5.0f, 90.0f).step(1.0f));
    private final ActionSetting clear = this.addSetting("clear", new ActionSetting("Clear History", this::clearAll));

    private final Map<String, Entry> entries = new HashMap<>();
    private final Map<String, Long> seenListings = new HashMap<>();
    private final Map<String, Stats> statsCache = new HashMap<>();
    private boolean loaded;
    private boolean dirty;
    private long lastSave;
    private int scanCooldown;

    public AhPriceHistoryModule() {
        super("ah-price-history", "AH Price History", "Records auction house prices and shows the usual price in item tooltips.", ModuleCategory.DONUT);
        this.chat.visibleWhen(this.deal::get);
        this.dealPercent.visibleWhen(() -> this.deal.get() && this.chat.get());
        instance = this;
    }

    @Override
    protected void onEnable() {
        this.load();
    }

    @Override
    protected void onDisable() {
        this.save();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        if (this.dirty && System.currentTimeMillis() - this.lastSave > 30000L) {
            this.save();
        }
        if (!(mc.field_1755 instanceof class_465<?> screen) || mc.field_1724 == null) {
            return;
        }
        if (--this.scanCooldown > 0) {
            return;
        }
        this.scanCooldown = 10;
        if (!AhText.isAuctionTitle(screen.method_25440())) {
            return;
        }
        this.load();
        long now = System.currentTimeMillis();
        for (class_1735 slot : screen.method_17577().field_7761) {
            if (slot.field_7871 instanceof class_1661 || !slot.method_7681()) {
                continue;
            }
            class_1799 stack = slot.method_7677();
            double price = AhText.listingPrice(stack);
            if (price <= 0.0) {
                continue;
            }
            int count = Math.max(1, stack.method_7947());
            double unit = price / count;
            String key = key(stack);
            String fingerprint = key + "|" + price + "|" + count + "|" + AhText.lore(stack).hashCode();
            Long seen = this.seenListings.get(fingerprint);
            if (seen != null && now - seen < SAME_LISTING_MS) {
                continue;
            }
            this.seenListings.put(fingerprint, now);
            Entry entry = this.entries.computeIfAbsent(key, k -> new Entry());
            entry.name = stack.method_7964().getString();
            if (this.deal.get() && this.chat.get()) {
                Stats stats = this.stats(key);
                if (stats != null && stats.count >= 5 && unit <= stats.median * (1.0 - this.dealPercent.get() / 100.0)) {
                    ModuleChat.send(this, ModuleChat.body().good("Deal: ").name(entry.name).text(" for " + AhText.money(unit) + " each, usual " + AhText.money(stats.median) + "."));
                }
            }
            entry.times.add(now);
            entry.prices.add(unit);
            while (entry.times.size() > MAX_PER_ITEM) {
                entry.times.remove(0);
                entry.prices.remove(0);
            }
            this.statsCache.remove(key);
            this.dirty = true;
        }
        if (this.seenListings.size() > 20000) {
            this.seenListings.values().removeIf(t -> now - t > SAME_LISTING_MS);
        }
    }

    /** Extra tooltip lines for the stack, or null. Called for every tooltip. */
    public static List<class_2561> tooltip(class_1799 stack) {
        AhPriceHistoryModule module = instance;
        if (module == null || !module.isEnabled() || stack == null || stack.method_7960()) {
            return null;
        }
        class_310 mc = class_310.method_1551();
        boolean inAh = mc.field_1755 instanceof class_465<?> screen && AhText.isAuctionTitle(screen.method_25440());
        if (!inAh && !module.everywhere.get()) {
            return null;
        }
        module.load();
        Stats stats = module.stats(key(stack));
        if (stats == null) {
            return null;
        }
        List<class_2561> out = new ArrayList<>();
        out.add(class_2561.method_43470("AH price (" + module.days.getInt() + "d): ").method_27692(class_124.field_1080)
            .method_10852(class_2561.method_43470(AhText.money(stats.median) + " each").method_27692(class_124.field_1065)));
        out.add(class_2561.method_43470("low " + AhText.money(stats.low) + " / avg " + AhText.money(stats.mean) + " / " + stats.count + " seen").method_27692(class_124.field_1063));
        if (inAh && module.deal.get()) {
            double price = AhText.listingPrice(stack);
            if (price > 0.0 && stats.median > 0.0) {
                double unit = price / Math.max(1, stack.method_7947());
                double diff = (unit - stats.median) / stats.median * 100.0;
                long rounded = Math.round(Math.abs(diff));
                if (rounded == 0L) {
                    out.add(class_2561.method_43470("This offer: about the usual price").method_27692(class_124.field_1054));
                } else if (diff < 0.0) {
                    out.add(class_2561.method_43470("This offer: " + rounded + "% below usual").method_27692(class_124.field_1060));
                } else {
                    out.add(class_2561.method_43470("This offer: " + rounded + "% above usual").method_27692(class_124.field_1061));
                }
            }
        }
        return out;
    }

    /** The usual price for one of this item from the recorded listings, or NaN when fewer than minSeen were seen. Game thread. */
    static double usualPrice(class_1799 stack, int minSeen) {
        AhPriceHistoryModule module = instance;
        if (module == null || stack == null || stack.method_7960()) {
            return Double.NaN;
        }
        module.load();
        Stats stats = module.stats(key(stack));
        return stats == null || stats.count < minSeen ? Double.NaN : stats.median;
    }

    private Stats stats(String key) {
        long cutoff = System.currentTimeMillis() - (long) this.days.getInt() * DAY_MS;
        Stats cached = this.statsCache.get(key);
        if (cached != null && cached.cutoff / 60000L == cutoff / 60000L) {
            return cached.count == 0 ? null : cached;
        }
        Entry entry = this.entries.get(key);
        Stats stats = new Stats();
        stats.cutoff = cutoff;
        if (entry != null) {
            double[] values = new double[entry.prices.size()];
            int n = 0;
            double sum = 0.0;
            for (int i = 0; i < entry.prices.size(); ++i) {
                if (entry.times.get(i) >= cutoff) {
                    values[n++] = entry.prices.get(i);
                    sum += entry.prices.get(i);
                }
            }
            if (n > 0) {
                Arrays.sort(values, 0, n);
                stats.count = n;
                stats.low = values[0];
                stats.mean = sum / n;
                stats.median = n % 2 == 1 ? values[n / 2] : (values[n / 2 - 1] + values[n / 2]) / 2.0;
            }
        }
        this.statsCache.put(key, stats);
        return stats.count == 0 ? null : stats;
    }

    static String key(class_1799 stack) {
        StringBuilder key = new StringBuilder(class_7923.field_41178.method_10221(stack.method_7909()).toString());
        key.append('|').append(AhText.key(stack.method_7964().getString()));
        appendEnchants(key, stack.method_58694(class_9334.field_49633));
        appendEnchants(key, stack.method_58694(class_9334.field_49643));
        return key.toString();
    }

    private static void appendEnchants(StringBuilder key, class_9304 enchants) {
        if (enchants == null || enchants.method_57541() == 0) {
            return;
        }
        TreeSet<String> parts = new TreeSet<>();
        for (Object2IntMap.Entry<?> e : enchants.method_57539()) {
            parts.add(((net.minecraft.class_6880<?>) e.getKey()).method_55840() + e.getIntValue());
        }
        key.append('|').append(String.join(",", parts));
    }

    private void clearAll() {
        this.load();
        this.entries.clear();
        this.seenListings.clear();
        this.statsCache.clear();
        this.dirty = true;
        this.save();
        ModuleChat.send(this, "Price history cleared.");
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("ah-prices.json");
    }

    private void load() {
        if (this.loaded) {
            return;
        }
        this.loaded = true;
        try {
            Path path = file();
            if (!Files.exists(path)) {
                return;
            }
            JsonObject root = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject items = root.has("items") ? root.getAsJsonObject("items") : root;
            long cutoff = System.currentTimeMillis() - 60L * DAY_MS;
            for (Map.Entry<String, JsonElement> item : items.entrySet()) {
                JsonObject o = item.getValue().getAsJsonObject();
                Entry entry = new Entry();
                entry.name = o.has("name") ? o.get("name").getAsString() : item.getKey();
                for (JsonElement s : o.getAsJsonArray("s")) {
                    JsonArray pair = s.getAsJsonArray();
                    long t = pair.get(0).getAsLong();
                    if (t >= cutoff) {
                        entry.times.add(t);
                        entry.prices.add(pair.get(1).getAsDouble());
                    }
                }
                if (!entry.times.isEmpty()) {
                    this.entries.put(item.getKey(), entry);
                }
            }
        } catch (Exception e) {
            this.entries.clear();
        }
    }

    private void save() {
        this.lastSave = System.currentTimeMillis();
        if (!this.dirty) {
            return;
        }
        this.dirty = false;
        try {
            JsonObject items = new JsonObject();
            for (Map.Entry<String, Entry> item : this.entries.entrySet()) {
                JsonObject o = new JsonObject();
                o.addProperty("name", item.getValue().name);
                JsonArray s = new JsonArray();
                for (int i = 0; i < item.getValue().times.size(); ++i) {
                    JsonArray pair = new JsonArray();
                    pair.add(item.getValue().times.get(i));
                    pair.add(item.getValue().prices.get(i));
                    s.add(pair);
                }
                o.add("s", s);
                items.add(item.getKey(), o);
            }
            JsonObject root = new JsonObject();
            root.addProperty("version", 1);
            root.add("items", items);
            Path path = file();
            Files.createDirectories(path.getParent());
            Gson gson = new GsonBuilder().create();
            Files.writeString(path, gson.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private static final class Entry {
        String name = "";
        final List<Long> times = new ArrayList<>();
        final List<Double> prices = new ArrayList<>();
    }

    private static final class Stats {
        long cutoff;
        int count;
        double low;
        double mean;
        double median;
    }
}
