package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import net.minecraft.class_1694;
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
 * down there, sounds, block changes and placed entities. Chunks that pass the alert score get flagged, and ping once they are
 * likely enough ("Ping & Tracer From %").
 *
 * Servers with anti-xray show the hidden ground bit by bit while you walk. That is no activity: a block only counts as mined
 * when the server also tells that somebody broke it, and rock that turns into a chest was a chest all along, see {@link HiddenGround}.
 * The more often the same thing happens in a chunk, the less each time counts.
 */
public final class ActivityTrackerModule extends ClientModule {
    private static final int MAX_HOTSPOTS = 512;
    private static final double OWN_RANGE_SQ = 10.0 * 10.0;
    /** Moving this far within one tick is a teleport (RTP, home, spawn); beyond the second distance a chunk is forgotten. */
    private static final double TELEPORT = 64.0, KEEP_RANGE = 384.0;
    /** The same player going out of sight counts once in this time: many servers hide everybody you cannot see. */
    private static final long VANISH_PAUSE_MS = 60_000L;
    /** A broken block is judged this many ticks later, once it is gone and the tunnel around it can be seen. */
    private static final int BROKEN_TICKS = 10;
    private static final int MAX_PENDING = 4000, MAX_COUNTED = 20_000;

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
    private final NumberSetting ping = this.addSetting(PingLevel.ID, PingLevel.setting());
    private final ColorSetting chunkColor = this.addSetting("chunk-color", new ColorSetting("Chunk Color", 0x50E0A030));
    private final BooleanSetting tracers = this.addSetting("tracers", new BooleanSetting("Tracers", true));
    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat Alerts", true));
    private final BooleanSetting sound = this.addSetting("sound", new BooleanSetting("Sound", true));

    private final Long2ObjectOpenHashMap<Spot> spots = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet flagged = new LongOpenHashSet();
    private final LongOpenHashSet shown = new LongOpenHashSet();
    /** Those of the shown chunks that are likely enough for a tracer. */
    private final LongOpenHashSet sure = new LongOpenHashSet();
    private final Map<UUID, Seen> seen = new HashMap<>();
    private final Map<UUID, Long> vanishedAt = new HashMap<>();
    /** Minecarts, villagers and so on that have counted already; they come into view again and again. */
    private final Set<UUID> counted = new HashSet<>();
    private final HiddenGround ground = new HiddenGround();
    private Object trackedLevel;
    private final ChunkOverlay overlay = new ChunkOverlay();
    private final ChunkAreas areas = new ChunkAreas();
    private int ticks;
    private double lastX, lastZ;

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
        this.brokenBlocks.clear();
        this.ground.clear();
        this.spots.clear();
        this.flagged.clear();
        this.shown.clear();
        this.sure.clear();
        this.seen.clear();
        this.vanishedAt.clear();
        this.counted.clear();
    }

    private void onPacket(PacketReceiveNettyEvent event) {
        class_2596<?> packet = event.packet;
        if (this.sounds.get() && packet instanceof class_2767 s) {
            class_3419 category = s.method_11888();
            if (category != class_3419.field_15245 && category != class_3419.field_15254 && category != class_3419.field_15248) {
                return;
            }
            // bats, dripping water, sculk and the like make noise on their own
            SoundFinderModule.Kind kind = SoundFinderModule.kindOfSound(soundName(s));
            if (kind == SoundFinderModule.Kind.OTHER) {
                return;
            }
            double x = s.method_11890(), y = s.method_11889(), z = s.method_11893();
            class_310.method_1551().execute(() -> this.signal(x, y, z, kind.weight, "sound: " + kind.label));
        } else if (packet instanceof class_2673 w && !w.method_11533()) {
            class_2338 pos = w.method_11531();
            if (w.method_11532() == 2001) { // broken by hand, sent to everybody within 64 blocks
                this.ground.broke(pos);
                if (this.sounds.get() || this.blocks.get()) {
                    class_310.method_1551().execute(() -> {
                        if (this.brokenBlocks.size() < MAX_PENDING) {
                            this.brokenBlocks.add(new Broken(pos, this.ticks + BROKEN_TICKS));
                        }
                    });
                }
                return;
            }
            SoundFinderModule.Kind kind = SoundFinderModule.kindOfLevelEvent(w.method_11532());
            if (this.sounds.get() && kind != null && kind != SoundFinderModule.Kind.BLOCK) {
                class_310.method_1551().execute(() -> this.signal(pos.method_10263() + 0.5, pos.method_10264() + 0.5, pos.method_10260() + 0.5, kind.weight, "sound: " + kind.label));
            }
        }
    }

    private record Broken(class_2338 pos, int due) {
    }

    private final List<Broken> brokenBlocks = new ArrayList<>();

    private static String soundName(class_2767 s) {
        try {
            return s.method_11894().comp_349().comp_3319().method_12832();
        } catch (Throwable t) {
            return "";
        }
    }

    @EventHandler
    public void onBlockUpdate(BlockUpdateEvent event) {
        if (!this.blocks.get() || event.oldState == event.newState || class_310.method_1551().field_1687 == null) {
            return;
        }
        class_2680 was = event.oldState, now = event.newState;
        if (event.pos == null || was == null || now == null || was.method_26204() == now.method_26204()) {
            return;
        }
        this.ground.update(event.pos, was, now);
        if (moving(was) || moving(now)) {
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
        if (pos.method_10264() < this.maxY.get() && this.pending.size() < MAX_PENDING) {
            this.pending.add(new Change(pos.method_10062(), was, now, weight, what));
        }
    }

    private record Change(class_2338 pos, class_2680 was, class_2680 now, float weight, String what) {
        long section() {
            return class_2338.method_10064(this.pos.method_10263() >> 4, this.pos.method_10264() >> 4, this.pos.method_10260() >> 4);
        }
    }

    private final List<Change> pending = new ArrayList<>();

    /**
     * Anti-xray servers (DonutSMP) hide the underground and send the real blocks once you get close. Those are reveals
     * of old tunnels, caves and bases, not someone working there. With "Ignore Reveals" a block only counts as mined or removed when the
     * server also told that somebody broke it, and as placed when there was real air before; many changes in one 16x16x16 section
     * within the same tick are dropped as a whole. Blocks mined inside a 3x3 tunnel are dropped too: those tunnels run all over the
     * underground and say nothing about a base.
     */
    private void flushBlocks(class_638 level) {
        for (var it = this.brokenBlocks.iterator(); it.hasNext(); ) {
            Broken b = it.next();
            if (b.due > this.ticks) {
                break; // in the order they came
            }
            it.remove();
            int x = b.pos.method_10263(), y = b.pos.method_10264(), z = b.pos.method_10260();
            // ground the server sent as air looks like one huge tunnel
            if (!this.ignoreTunnels.get() || !inTunnel(level, x, y, z) || HiddenGround.isEmpty(level, x, y, z)) {
                this.signal(x + 0.5, y + 0.5, z + 0.5, 2.0f, "block broken");
            }
        }
        Map<Long, Integer> perSection = new HashMap<>();
        for (Change c : this.pending) {
            perSection.merge(c.section(), 1, Integer::sum);
        }
        int burst = this.revealBurst.getInt();
        for (Change c : this.pending) {
            boolean placed = c.what.equals("block placed");
            if (this.ground.wasBroken(c.pos)) {
                continue; // counts as a broken block already
            }
            if (this.ignoreReveals.get() && (!placed || perSection.get(c.section()) >= burst || this.ground.isShownOnly(level, c.pos, c.was, c.now))) {
                continue;
            }
            int x = c.pos.method_10263(), y = c.pos.method_10264(), z = c.pos.method_10260();
            if (this.ignoreTunnels.get() && c.what.equals("block mined") && inTunnel(level, x, y, z)) {
                continue;
            }
            this.signal(x + 0.5, y + 0.5, z + 0.5, c.weight, c.what);
        }
        this.pending.clear();
        this.ground.endTick();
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
        } else if (e instanceof class_1688 && !(e instanceof class_1694) || e instanceof class_10255) { // chest minecarts stand in every mineshaft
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
        if (e.method_23318() < this.maxY.get() && (this.counted.size() >= MAX_COUNTED || this.counted.add(e.method_5667()))) {
            this.signal(e.method_23317(), e.method_23318(), e.method_23321(), weight, what);
        }
    }

    /** A player who was tracked last time but is no longer in the world (Anubis 1.0 has no entity-remove event). */
    private void vanished(class_310 mc, UUID who, Seen last) {
        double dx = last.x - mc.field_1724.method_23317(), dz = last.z - mc.field_1724.method_23321();
        double range = this.vanishRange.get();
        long now = System.currentTimeMillis();
        // Gone while still close and low: they most likely dropped into the unrendered layer below.
        if (dx * dx + dz * dz <= range * range && last.y < this.maxY.get() + 24.0 && now - this.vanishedAt.getOrDefault(who, 0L) > VANISH_PAUSE_MS) {
            this.vanishedAt.put(who, now);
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
        double x = mc.field_1724.method_23317(), z = mc.field_1724.method_23321();
        if ((x - this.lastX) * (x - this.lastX) + (z - this.lastZ) * (z - this.lastZ) > TELEPORT * TELEPORT) {
            this.reset(); // what happened at the last place says nothing about this one
        }
        this.lastX = x;
        this.lastZ = z;
        this.flushBlocks(level);
        if (++this.ticks % 20 == 0) {
            this.trackPlayers(mc, level);
            this.decay();
        }
        this.shown.clear();
        this.sure.clear();
        for (long key : this.flagged) {
            if (LevelUtil.isLoaded(level, class_1923.method_8325(key), class_1923.method_8332(key))) {
                this.shown.add(key);
                if (this.percent(key) >= this.ping.getInt()) {
                    this.sure.add(key);
                }
            }
        }
    }

    /** How likely somebody lives in this chunk. */
    int percent(long chunkKey) {
        Spot spot = this.spots.get(chunkKey);
        return spot == null ? 0 : PingLevel.percent(spot.score, this.alertScore.get());
    }

    int alertScore() {
        return this.alertScore.getInt();
    }

    /** What is known about a flagged chunk, or null. */
    Spot spotIn(long chunkKey) {
        return this.flagged.contains(chunkKey) ? this.spots.get(chunkKey) : null;
    }

    /** Flagged chunks in view, and those of them that are likely enough to ping. */
    LongSet shown() {
        return this.shown;
    }

    LongSet flagged() {
        return this.flagged;
    }

    LongSet sure() {
        return this.sure;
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
            this.vanished(mc, entry.getKey(), entry.getValue());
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
            double dx = class_1923.method_8325(entry.getLongKey()) * 16 + 8 - this.lastX, dz = class_1923.method_8332(entry.getLongKey()) * 16 + 8 - this.lastZ;
            boolean far = dx * dx + dz * dz > KEEP_RANGE * KEEP_RANGE;
            if (far) {
                this.flagged.remove(entry.getLongKey());
            }
            if (far || spot.score < 0.25f && !this.flagged.contains(entry.getLongKey())) {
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
        if (spot.score >= this.alertScore.get()) {
            this.flagged.add(key);
            if (!spot.told && this.percent(key) >= this.ping.getInt()) {
                spot.told = true;
                this.alert(spot, this.percent(key));
            }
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

    private void alert(Spot spot, int percent) {
        int x = spot.x(), y = spot.y(), z = spot.z();
        if (this.chat.get()) {
            ModuleChat.send(this, ModuleChat.body().warn("Possible base (" + percent + "%)").text(" at").coords(x, y, z).text(" (" + spot.reasons() + ")"));
        }
        if (this.notificationsOn()) {
            ChallengeToast.addOrUpdate(new class_1799((class_1935) class_1802.field_8733), this.name(), class_2561.method_43470("Base activity " + percent + "%: " + x + ", " + y + ", " + z), this.sound.get());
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
        if (this.tracers.get() && !this.sure.isEmpty()) {
            this.areas.drawTracers(this.sure, ChunkOverlay.MARKER_Y, class_9848.method_61334(fill));
        }
    }

    private record Seen(String name, double x, double y, double z) {
    }

    /** Everything that happened in one chunk. */
    static final class Spot {
        float score;
        private double sx, sy, sz, sw;
        private boolean told;
        private final Map<String, Tally> kinds = new HashMap<>();

        /** How often one kind of sign was seen, and what it gave in all. */
        private static final class Tally {
            int count;
            float points;
        }

        private void add(double x, double y, double z, float weight, String what) {
            Tally t = this.kinds.computeIfAbsent(what.contains("(") ? what.substring(0, what.indexOf('(')).trim() : what, k -> new Tally());
            // the hundredth block of the same tunnel says less than the first
            float points = weight / (float) Math.sqrt(++t.count);
            t.points += points;
            this.score += points;
            this.sx += x * weight;
            this.sy += y * weight;
            this.sz += z * weight;
            this.sw += weight;
        }

        int x() { return (int) Math.floor(this.sx / this.sw); }
        int y() { return (int) Math.floor(this.sy / this.sw); }
        int z() { return (int) Math.floor(this.sz / this.sw); }

        /** The signs with the points they still give, the strongest first. */
        List<String[]> parts() {
            float sum = 0.0f;
            for (Tally t : this.kinds.values()) {
                sum += t.points;
            }
            List<Map.Entry<String, Tally>> list = new ArrayList<>(this.kinds.entrySet());
            list.sort((a, b) -> Float.compare(b.getValue().points, a.getValue().points));
            List<String[]> out = new ArrayList<>();
            for (Map.Entry<String, Tally> e : list) {
                // the score fades with time, all kinds alike
                out.add(new String[]{e.getValue().count + "x " + e.getKey(), "+" + Math.max(1, Math.round(e.getValue().points * this.score / sum))});
            }
            return out;
        }

        String reasons() {
            StringBuilder sb = new StringBuilder();
            for (String[] part : this.parts().subList(0, Math.min(3, this.kinds.size()))) {
                sb.append(sb.isEmpty() ? "" : ", ").append(part[0]);
            }
            return sb.toString();
        }
    }
}
