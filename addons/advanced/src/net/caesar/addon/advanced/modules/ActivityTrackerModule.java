package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.BlockUpdateEvent;
import net.anubis.client.event.impl.PacketReceiveNettyEvent;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.event.impl.WorldEntityAddEvent;
import net.anubis.client.gui.ChallengeToast;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.ChunkAreas;
import net.anubis.client.util.ChunkOverlay;
import net.anubis.client.util.LevelUtil;
import net.minecraft.class_1297;
import net.minecraft.class_1303;
import net.minecraft.class_1321;
import net.minecraft.class_1530;
import net.minecraft.class_1531;
import net.minecraft.class_1542;
import net.minecraft.class_1646;
import net.minecraft.class_1657;
import net.minecraft.class_1688;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1923;
import net.minecraft.class_1935;
import net.minecraft.class_10255;
import net.minecraft.class_2237;
import net.minecraft.class_2338;
import net.minecraft.class_2346;
import net.minecraft.class_2404;
import net.minecraft.class_2680;
import net.minecraft.class_7923;
import net.minecraft.class_2561;
import net.minecraft.class_2596;
import net.minecraft.class_2673;
import net.minecraft.class_2767;
import net.minecraft.class_3419;
import net.minecraft.class_310;
import net.minecraft.class_638;
import net.minecraft.class_8113;
import net.minecraft.class_9848;

/**
 * Scores chunks by signs of other players living below the deepslate line: players seen or vanishing
 * down there, sounds, block changes and placed entities. Chunks that pass the alert score get flagged.
 */
public final class ActivityTrackerModule extends ClientModule {
    private static final int MAX_HOTSPOTS = 512;
    private static final double OWN_RANGE_SQ = 10.0 * 10.0;

    private final NumberSetting maxY = this.addSetting("max-y", new NumberSetting("Max Y", 0.0f, -64.0f, 64.0f).step(1.0f));
    private final NumberSetting alertScore = this.addSetting("alert-score", new NumberSetting("Alert Score", 10.0f, 2.0f, 60.0f).step(1.0f));
    private final NumberSetting memory = this.addSetting("memory", new NumberSetting("Memory (min)", 10.0f, 1.0f, 60.0f).step(1.0f));
    private final BooleanSetting players = this.addSetting("players", new BooleanSetting("Players", true));
    private final NumberSetting vanishRange = this.addSetting("vanish-range", new NumberSetting("Vanish Range", 48.0f, 8.0f, 128.0f).step(1.0f));
    private final BooleanSetting sounds = this.addSetting("sounds", new BooleanSetting("Sounds", true));
    private final BooleanSetting blocks = this.addSetting("block-changes", new BooleanSetting("Block Changes", true));
    private final BooleanSetting ignoreReveals = this.addSetting("ignore-reveals", new BooleanSetting("Ignore Reveals", true));
    private final NumberSetting revealBurst = this.addSetting("reveal-burst", new NumberSetting("Reveal Burst", 6.0f, 3.0f, 32.0f).step(1.0f));
    private final BooleanSetting ignoreTunnels = this.addSetting("ignore-tunnels", new BooleanSetting("Ignore 3x3 Tunnels", true));
    private final BooleanSetting entities = this.addSetting("entities", new BooleanSetting("Entities", true));
    private final ColorSetting chunkColor = this.addSetting("chunk-color", new ColorSetting("Chunk Color", 0x50E0A030));
    private final BooleanSetting tracers = this.addSetting("tracers", new BooleanSetting("Tracers", true));
    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat Alerts", true));
    private final BooleanSetting sound = this.addSetting("sound", new BooleanSetting("Sound", true));

    private final Long2ObjectOpenHashMap<Spot> spots = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet flagged = new LongOpenHashSet();
    private final LongOpenHashSet shown = new LongOpenHashSet();
    private final Map<UUID, Seen> seen = new HashMap<>();
    private Object trackedLevel;
    private final ChunkOverlay overlay = new ChunkOverlay();
    private final ChunkAreas areas = new ChunkAreas();
    private int ticks;

    public ActivityTrackerModule() {
        super("activity-tracker", "Activity Tracker", "Tracks player activity below the deepslate line and flags likely underground bases.", ModuleCategory.BASE_RAID);
        BooleanSetting notifications = this.usesNotifications();
        this.sound.visibleWhen(notifications::get);
        this.vanishRange.visibleWhen(this.players::get);
        this.ignoreReveals.visibleWhen(this.blocks::get);
        this.revealBurst.visibleWhen(() -> this.blocks.get() && this.ignoreReveals.get());
        this.ignoreTunnels.visibleWhen(this.blocks::get);
        this.addSetting("print", new ActionSetting("Print Hotspots", this::printHotspots));
        this.addSetting("clear", new ActionSetting("Clear", this::reset));
    }

    @Override
    protected void onEnable() {
        this.reset();
        this.on(PacketReceiveNettyEvent.TYPE, this::onPacket);
    }

    @Override
    protected void onDisable() {
        this.reset();
    }

    private void reset() {
        this.pending.clear();
        this.spots.clear();
        this.flagged.clear();
        this.shown.clear();
        this.seen.clear();
    }

    private void onPacket(PacketReceiveNettyEvent event) {
        class_2596<?> packet = event.packet;
        if (this.sounds.get() && packet instanceof class_2767 s) {
            class_3419 category = s.method_11888();
            if (category != class_3419.field_15245 && category != class_3419.field_15254 && category != class_3419.field_15248) {
                return;
            }
            double x = s.method_11890(), y = s.method_11889(), z = s.method_11893();
            String what = soundName(s);
            class_310.method_1551().execute(() -> this.signal(x, y, z, 2.0f, "sound " + what));
        } else if (this.sounds.get() && packet instanceof class_2673 w) {
            if (w.method_11533()) {
                return;
            }
            class_2338 pos = w.method_11531();
            int id = w.method_11532();
            // 1000-1099 are block/door/dispenser sounds, 2001 is a block break.
            if (id != 2001 && (id < 1000 || id > 1099)) {
                return;
            }
            class_310.method_1551().execute(() -> this.signal(pos.method_10263() + 0.5, pos.method_10264() + 0.5, pos.method_10260() + 0.5, id == 2001 ? 2.0f : 1.5f, id == 2001 ? "block broken" : "block event"));
        }
    }

    private static String soundName(class_2767 s) {
        try {
            return s.method_11894().method_40230().map(k -> k.method_29177().method_12832()).orElse("sound");
        } catch (Throwable t) {
            return "sound";
        }
    }

    @EventHandler
    public void onBlockUpdate(BlockUpdateEvent event) {
        if (!this.blocks.get() || event.oldState == event.newState || class_310.method_1551().field_1687 == null) {
            return;
        }
        class_2680 was = event.oldState, now = event.newState;
        if (was.method_26204() == now.method_26204() || moving(was) || moving(now)) {
            return;
        }
        float weight;
        String what;
        if (crafted(now)) {
            weight = now.method_26204() instanceof class_2237 ? 4.0f : 2.0f;
            what = "block placed";
        } else if (crafted(was)) {
            weight = 2.0f;
            what = "block removed";
        } else if (now.method_26215() && !was.method_26215()) {
            weight = 0.5f;
            what = "block mined";
        } else {
            return;
        }
        class_2338 pos = event.pos;
        if (Boolean.getBoolean("caesar.activity.debug")) {
            System.out.println("[activity] " + blockId(was) + " -> " + blockId(now) + " @ " + pos.method_10263() + " " + pos.method_10264() + " " + pos.method_10260());
        }
        // judged at the end of the tick, once it is clear whether this came in a burst (see flushBlocks)
        this.pending.add(new Change(pos.method_10263(), pos.method_10264(), pos.method_10260(), weight, what));
    }

    private record Change(int x, int y, int z, float weight, String what) {
    }

    private final List<Change> pending = new ArrayList<>();

    /**
     * Anti-xray servers (DonutSMP) hide the underground and send the real blocks once you get close: many block
     * changes in one 16x16x16 section within the same tick. Those are reveals of old tunnels and caves, not
     * someone working there, so a burst like that is dropped. Blocks mined inside a 3x3 tunnel are dropped too:
     * those tunnels run all over the underground and say nothing about a base.
     */
    private void flushBlocks(class_638 level) {
        if (this.pending.isEmpty()) {
            return;
        }
        List<Change> batch = new ArrayList<>(this.pending);
        this.pending.clear();
        Map<Long, Integer> perSection = new HashMap<>();
        for (Change c : batch) {
            perSection.merge(sectionKey(c), 1, Integer::sum);
        }
        int burst = this.revealBurst.getInt();
        for (Change c : batch) {
            if (this.ignoreReveals.get() && perSection.get(sectionKey(c)) >= burst) {
                continue;
            }
            if (this.ignoreTunnels.get() && c.what().equals("block mined") && inTunnel(level, c.x(), c.y(), c.z())) {
                continue;
            }
            this.signal(c.x() + 0.5, c.y() + 0.5, c.z() + 0.5, c.weight(), c.what());
        }
    }

    private static long sectionKey(Change c) {
        return ((long) (c.x() >> 4) & 0x3FFFFFL) << 42 | ((long) (c.z() >> 4) & 0x3FFFFFL) << 20 | ((long) (c.y() >> 4) & 0xFFFFFL);
    }

    /** True if the block sits in a corridor at least 3 wide and 3 high that runs along X or Z for 3+ blocks. */
    private static boolean inTunnel(class_638 level, int x, int y, int z) {
        for (int axis = 0; axis < 2; axis++) {
            // every 3x3 cross-section that contains the block, centred one step around it
            for (int du = -1; du <= 1; du++) {
                for (int dy = -1; dy <= 1; dy++) {
                    int cy = y + dy;
                    int cu = (axis == 0 ? z : x) + du;
                    int along = axis == 0 ? x : z;
                    boolean open = true;
                    for (int a = -1; a <= 1 && open; a++) {
                        for (int u = -1; u <= 1 && open; u++) {
                            for (int v = -1; v <= 1 && open; v++) {
                                int bx = axis == 0 ? along + a : cu + u;
                                int bz = axis == 0 ? cu + u : along + a;
                                open = level.method_8320(new class_2338(bx, cy + v, bz)).method_26215();
                            }
                        }
                    }
                    if (open) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Fluids and falling blocks change on their own all the time underground. */
    private static boolean moving(class_2680 state) {
        return state.method_26204() instanceof class_2404 || state.method_26204() instanceof class_2346 || !state.method_26227().method_15769();
    }

    private static String blockId(class_2680 state) {
        return class_7923.field_41175.method_10221(state.method_26204()).method_12832();
    }

    /** True for blocks that do not generate below Y 0 on their own (storage, light, wood, glass, redstone...). */
    private static boolean crafted(class_2680 state) {
        if (state.method_26215()) {
            return false;
        }
        if (state.method_26204() instanceof class_2237) {
            return !NATURAL_ENTITY_BLOCKS.contains(blockId(state));
        }
        String id = blockId(state);
        for (String b : BUILT) {
            if (id.contains(b)) {
                return true;
            }
        }
        for (String n : NATURAL) {
            if (id.contains(n)) {
                return false;
            }
        }
        return true;
    }

    // Block entities that generate naturally underground (spawners, trial chambers, ancient cities, mineshafts).
    private static final java.util.Set<String> NATURAL_ENTITY_BLOCKS = java.util.Set.of("spawner", "trial_spawner", "vault", "sculk_sensor", "calibrated_sculk_sensor", "sculk_shrieker", "sculk_catalyst", "suspicious_gravel", "suspicious_sand");
    private static final String[] NATURAL = {"stone", "deepslate", "ore", "tuff", "dirt", "gravel", "granite", "diorite", "andesite", "calcite", "basalt", "dripstone", "moss", "sculk", "clay", "amethyst", "lichen", "vine", "root", "azalea", "lava", "water", "obsidian", "bedrock", "magma", "sand", "infested", "cobweb", "budding", "cluster", "bud", "dripleaf", "spore", "berries", "grass", "fern", "mushroom", "cave_air", "bubble", "kelp", "seagrass", "fire", "snow", "ice", "copper", "leaves", "cocoa", "pointed"};
    private static final String[] BUILT = {"slab", "stairs", "_wall", "bricks", "tiles", "polished", "chiseled", "cut_", "smooth", "glass", "wool", "concrete", "terracotta", "plank", "torch", "lantern", "rail", "door", "bed", "sign", "button", "lever", "pressure_plate", "redstone_wire", "repeater", "comparator", "piston", "hopper", "scaffolding", "ladder"};
    @EventHandler
    public void onEntityAdd(WorldEntityAddEvent event) {
        class_1297 e = event.entity;
        if (!this.entities.get() || e == null || e instanceof class_1657) {
            return;
        }
        float weight;
        String what;
        if (e instanceof class_1530 || e instanceof class_1531 || e instanceof class_8113) {
            weight = 5.0f;
            what = "decoration";
        } else if (e instanceof class_1688 || e instanceof class_10255) {
            weight = 4.0f;
            what = "vehicle";
        } else if (e instanceof class_1646 || e instanceof class_1321 t && t.method_6181()) {
            weight = 4.0f;
            what = "villager/pet";
        } else if (e instanceof class_1542 || e instanceof class_1303) {
            weight = 1.0f;
            what = "dropped item";
        } else {
            return;
        }
        this.signal(e.method_23317(), e.method_23318(), e.method_23321(), weight, what);
    }

    /** A player who was tracked last time but is no longer in the world (Anubis 1.0 has no entity-remove event). */
    private void vanished(class_310 mc, Seen last) {
        double dx = last.x - mc.field_1724.method_23317(), dz = last.z - mc.field_1724.method_23321();
        double range = this.vanishRange.get();
        // Gone while still close and low: they most likely dropped into the unrendered layer below.
        if (dx * dx + dz * dz <= range * range && last.y < this.maxY.get() + 24.0) {
            this.signal(last.x, Math.min(last.y, this.maxY.get() - 1.0), last.z, 6.0f, "player vanished (" + last.name + ")");
        }
    }

    @EventHandler(stage=Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        if (level == null || mc.field_1724 == null) {
            this.reset();
            return;
        }
        this.flushBlocks(level);
        if (++this.ticks % 20 == 0) {
            this.trackPlayers(mc, level);
            this.decay();
        }
        this.shown.clear();
        for (long key : this.flagged) {
            if (LevelUtil.isLoaded(level, class_1923.method_8325(key), class_1923.method_8332(key))) {
                this.shown.add(key);
            }
        }
    }

    private void trackPlayers(class_310 mc, class_638 level) {
        if (!this.players.get()) {
            this.seen.clear();
            return;
        }
        if (level != this.trackedLevel) {
            // new world or dimension: everyone "vanishing" here is not a signal
            this.trackedLevel = level;
            this.seen.clear();
        }
        java.util.Set<UUID> present = new java.util.HashSet<>();
        for (class_1657 p : level.method_18456()) {
            if (p == mc.field_1724) {
                continue;
            }
            present.add(p.method_5667());
            Seen last = new Seen(p.method_5477().getString(), p.method_23317(), p.method_23318(), p.method_23321());
            this.seen.put(p.method_5667(), last);
            if (last.y < this.maxY.get()) {
                this.signal(last.x, last.y, last.z, 1.0f, "player below (" + last.name + ")");
            }
        }
        for (var it = this.seen.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            if (present.contains(entry.getKey())) continue;
            it.remove();
            this.vanished(mc, entry.getValue());
        }
    }

    private void decay() {
        // Half-life of the score is the Memory setting.
        float factor = (float) Math.pow(0.5, 1.0 / (this.memory.get() * 60.0));
        var it = this.spots.long2ObjectEntrySet().fastIterator();
        while (it.hasNext()) {
            var entry = it.next();
            Spot spot = entry.getValue();
            spot.score *= factor;
            if (spot.score < 0.25f && !this.flagged.contains(entry.getLongKey())) {
                it.remove();
            }
        }
    }

    private void signal(double x, double y, double z, float weight, String what) {
        class_310 mc = class_310.method_1551();
        if (!this.isEnabled() || mc.field_1687 == null || mc.field_1724 == null || y >= this.maxY.get()) {
            return;
        }
        if (!LevelUtil.isOverworld(mc.field_1687)) {
            return;
        }
        double dx = x - mc.field_1724.method_23317(), dy = y - mc.field_1724.method_23318(), dz = z - mc.field_1724.method_23321();
        if (dx * dx + dy * dy + dz * dz < OWN_RANGE_SQ) {
            return;
        }
        long key = class_1923.method_8331((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
        Spot spot = this.spots.get(key);
        if (spot == null) {
            if (this.spots.size() >= MAX_HOTSPOTS) {
                this.dropWeakest();
            }
            spot = new Spot();
            this.spots.put(key, spot);
        }
        spot.add(x, y, z, weight, what);
        if (spot.score >= this.alertScore.get() && this.flagged.add(key)) {
            this.shown.add(key);
            this.alert(spot);
        }
    }

    private void dropWeakest() {
        long weakest = 0L;
        float low = Float.MAX_VALUE;
        for (var e : this.spots.long2ObjectEntrySet()) {
            if (e.getValue().score < low && !this.flagged.contains(e.getLongKey())) {
                low = e.getValue().score;
                weakest = e.getLongKey();
            }
        }
        this.spots.remove(weakest);
    }

    private void alert(Spot spot) {
        int x = spot.x(), y = spot.y(), z = spot.z();
        if (this.chat.get()) {
            ModuleChat.send(this, ModuleChat.body().warn("Possible base").text(" at").coords(x, y, z).text(" (" + spot.reasons() + ")"));
        }
        if (this.notificationsOn()) {
            ChallengeToast.addOrUpdate(new class_1799((class_1935) class_1802.field_8733), this.name(), class_2561.method_43470("Base activity " + x + ", " + y + ", " + z), this.sound.get());
        }
    }

    private void printHotspots() {
        List<Spot> top = new ArrayList<>(this.spots.values());
        top.sort((a, b) -> Float.compare(b.score, a.score));
        if (top.isEmpty()) {
            ModuleChat.send(this, "No activity below Y " + this.maxY.getInt() + " yet.");
            return;
        }
        for (int i = 0; i < Math.min(8, top.size()); i++) {
            Spot s = top.get(i);
            ModuleChat.send(this, ModuleChat.body().text("#" + (i + 1)).coords(s.x(), s.y(), s.z()).text(" score").value(Math.round(s.score)).text(" (" + s.reasons() + ")"));
        }
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        if (this.shown.isEmpty() || class_310.method_1551().field_1687 == null) {
            return;
        }
        int fill = this.chunkColor.argb();
        this.overlay.draw(this.shown, fill, event.partialTick);
        if (this.tracers.get()) {
            this.areas.drawTracers(this.shown, ChunkOverlay.MARKER_Y, class_9848.method_61334(fill));
        }
    }

    private record Seen(String name, double x, double y, double z) {
    }

    private static final class Spot {
        float score;
        double sx, sy, sz, sw;
        final Map<String, Integer> kinds = new HashMap<>();

        void add(double x, double y, double z, float weight, String what) {
            this.score += weight;
            this.sx += x * weight;
            this.sy += y * weight;
            this.sz += z * weight;
            this.sw += weight;
            String kind = what.contains("(") ? what.substring(0, what.indexOf('(')).trim() : what;
            this.kinds.merge(kind, 1, Integer::sum);
        }

        int x() { return (int) Math.floor(this.sx / this.sw); }
        int y() { return (int) Math.floor(this.sy / this.sw); }
        int z() { return (int) Math.floor(this.sz / this.sw); }

        String reasons() {
            List<Map.Entry<String, Integer>> list = new ArrayList<>(this.kinds.entrySet());
            list.sort((a, b) -> b.getValue() - a.getValue());
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Math.min(3, list.size()); i++) {
                if (i > 0) sb.append(", ");
                sb.append(list.get(i).getValue()).append("x ").append(list.get(i).getKey());
            }
            return sb.toString();
        }
    }
}
