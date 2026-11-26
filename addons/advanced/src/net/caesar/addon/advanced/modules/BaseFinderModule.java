package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.BlockUpdateEvent;
import net.anubis.client.event.impl.Render2DEvent;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.ChallengeToast;
import imgui.ImDrawList;
import net.anubis.client.event.impl.PacketAppliedEvent;
import net.anubis.client.event.impl.PacketReceiveNettyEvent;
import net.anubis.client.gui.HudPanel;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.impl.render.BetterSusChunkModule;
import net.anubis.client.module.impl.render.SusChunkFinderModule;
import net.anubis.client.module.setting.Setting;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.ChunkAreas;
import net.anubis.client.util.ChunkOverlay;
import net.anubis.client.util.LevelUtil;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_124;
import net.minecraft.class_1297;
import net.minecraft.class_1531;
import net.minecraft.class_1533;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1917;
import net.minecraft.class_1923;
import net.minecraft.class_1935;
import net.minecraft.class_1937;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_408;
import net.anubis.client.gui.WorldLabel;
import org.joml.Matrix3x2fStack;
import net.minecraft.class_2596;
import net.minecraft.class_2673;
import net.minecraft.class_2767;
import net.minecraft.class_3419;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_2586;
import net.minecraft.class_2636;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_310;
import net.minecraft.class_5321;
import net.minecraft.class_638;
import net.minecraft.class_642;
import net.minecraft.class_7923;
import net.minecraft.class_9848;

/**
 * Scans every loaded chunk for things players leave behind: storage and utility blocks, beds, signs,
 * item frames, armor stands, built blocks and, above all, spawners that a player has already been near
 * (an untouched spawner still has its initial delay of 20 ticks). Each chunk gets a score; chunks above
 * the alert score are marked, announced, listed and written to a log file.
 *
 * <p>Growth signs (how far kelp, amethyst, vines, bamboo, cocoa and bee nests have grown, which only
 * happens while a player keeps the area loaded) come from Anubis' own Sus Chunk Finder scan by 4ldenz,
 * run here as a private engine so its DonutSMP handling (amethyst read from light below Y 0) applies.
 */
public final class BaseFinderModule extends ClientModule implements HudOverlayProvider {
    private static final int UNTOUCHED_DELAY = 20;
    private static final double SPAWNER_RANGE_SQ = 17.0 * 17.0;
    private static final int RESCAN_TICKS = 20 * 10;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final NumberSetting alertScore = this.addSetting("alert-score", new NumberSetting("Alert Score", 12.0f, 3.0f, 80.0f).step(1.0f));
    private final NumberSetting speed = this.addSetting("scan-speed", new NumberSetting("Chunks per Tick", 4.0f, 1.0f, 16.0f).step(1.0f));
    private final BooleanSetting onlyBelow = this.addSetting("only-below", new BooleanSetting("Only Below Y", false));
    private final NumberSetting maxY = this.addSetting("max-y", new NumberSetting("Max Y", 0.0f, -64.0f, 320.0f).step(1.0f));
    private final BooleanSetting spawners = this.addSetting("spawners", new BooleanSetting("Activated Spawners", true));
    private final BooleanSetting storage = this.addSetting("storage", new BooleanSetting("Storage & Utility", true));
    private final BooleanSetting built = this.addSetting("built", new BooleanSetting("Built Blocks", true));
    private final BooleanSetting growth = this.addSetting("growth", new BooleanSetting("Growth Signs", true));
    private final NumberSetting growthSensitivity = this.addSetting("growth-sensitivity", new NumberSetting("Growth Sensitivity", 6.0f, 1.0f, 20.0f).step(1.0f));
    private final NumberSetting simDistance = this.addSetting("sim-distance", new NumberSetting("Simulation Distance", 5.0f, 2.0f, 16.0f).step(1.0f));
    private final BooleanSetting liveGrowth = this.addSetting("live-growth", new BooleanSetting("Live Growth", true));
    private final BooleanSetting sounds = this.addSetting("sounds", new BooleanSetting("Underground Sounds", true));
    private final NumberSetting soundY = this.addSetting("sound-y", new NumberSetting("Sounds Below Y", 0.0f, -64.0f, 64.0f).step(1.0f));
    private final BooleanSetting entities = this.addSetting("entities", new BooleanSetting("Frames & Stands", true));
    private final ColorSetting chunkColor = this.addSetting("chunk-color", new ColorSetting("Chunk Color", 0x55D23C3C));
    private final ColorSetting spawnerColor = this.addSetting("spawner-color", new ColorSetting("Spawner Color", 0xFFE05050));
    private final BooleanSetting tracers = this.addSetting("tracers", new BooleanSetting("Tracers", true));
    private final BooleanSetting labels = this.addSetting("labels", new BooleanSetting("Labels", true));
    private final NumberSetting maxLabels = this.addSetting("max-labels", new NumberSetting("Max Labels", 5.0f, 1.0f, 20.0f).step(1.0f));
    private final NumberSetting scale = this.addSetting("scale", new NumberSetting("Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final BooleanSetting infoBox = this.addSetting("info-box", new BooleanSetting("Info Box", true));
    private final NumberSetting boxScale = this.addSetting("box-scale", new NumberSetting("Box Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final NumberSetting boxOpacity = this.addSetting("box-opacity", HudPanel.opacitySetting());
    private final HudPanel panel = new HudPanel(this.addSetting("box-x", HudPanel.coordinate("Box X")), this.addSetting("box-y", HudPanel.coordinate("Box Y")), this.boxScale, this.boxOpacity);
    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat Alerts", true));
    private final BooleanSetting sound = this.addSetting("sound", new BooleanSetting("Sound", true));
    private final BooleanSetting log = this.addSetting("log", new BooleanSetting("Log File", true));

    private final Long2ObjectOpenHashMap<Find> finds = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<Find> flagged = new Long2ObjectOpenHashMap<>();
    private final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap scannedAt = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
    private final LongOpenHashSet queued = new LongOpenHashSet();
    private final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
    private final LongOpenHashSet shown = new LongOpenHashSet();
    /** Chunks already announced, kept when a far find is dropped so coming back does not spam the chat. */
    private final LongOpenHashSet announcedKeys = new LongOpenHashSet();
    /** The find whose label is under the crosshair (or under the mouse with the chat open), for the info box. */
    private volatile Find hovered;
    /** Chunks holding blocks only world generation makes (village bell, trial chamber, ancient city). */
    private final LongOpenHashSet structureChunks = new LongOpenHashSet();
    /** Spawner positions with a decided state: true = activated, false = untouched. Never re-judged from close range. */
    private final Map<Long, Boolean> spawnerState = new HashMap<>();
    private final Map<class_2248, Float> blockWeights = new IdentityHashMap<>();
    private final ChunkOverlay overlay = new ChunkOverlay();
    private final ChunkAreas areas = new ChunkAreas();
    /** Recent growth block updates per chunk: something there is being random-ticked right now. */
    private final it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap live = new it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap();
    private final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap grownSince = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
    /** Recent sounds from below the sound line per chunk, decaying; these arrive even when the blocks down there are hidden. */
    private final it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap heard = new it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap();
    private final Long2ObjectOpenHashMap<double[]> heardAt = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<String> heardWhat = new Long2ObjectOpenHashMap<>();
    private SusChunkFinderModule engine;
    private TickEvent lastTick;
    private class_638 trackedLevel;
    private String server = "";
    private boolean overworld = true;
    private int ticks;

    private static final boolean DEBUG = Boolean.getBoolean("caesar.basefinder.debug");
    private static Field delayField;
    private static boolean delayLookupDone;

    public BaseFinderModule() {
        super("base-finder", "Base Finder", "Scores loaded chunks by activated spawners, storage, beds, signs, frames and built blocks, and lists the likeliest bases.", ModuleCategory.BASE_RAID);
        BooleanSetting notifications = this.usesNotifications();
        this.sound.visibleWhen(notifications::get);
        this.maxY.visibleWhen(this.onlyBelow::get);
        this.maxLabels.visibleWhen(this.labels::get);
        this.scale.visibleWhen(this.labels::get);
        this.boxScale.visibleWhen(this.infoBox::get);
        this.boxOpacity.visibleWhen(this.infoBox::get);
        this.growthSensitivity.visibleWhen(this.growth::get);
        this.soundY.visibleWhen(this.sounds::get);
        this.simDistance.visibleWhen(this.growth::get);
        this.addSetting("print", new ActionSetting("Print List", this::printList));
        this.addSetting("rescan", new ActionSetting("Rescan", this::rescan));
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
        this.finds.clear();
        this.flagged.clear();
        this.scannedAt.clear();
        this.queued.clear();
        this.queue.clear();
        this.shown.clear();
        this.spawnerState.clear();
        this.structureChunks.clear();
        this.live.clear();
        this.grownSince.clear();
        this.heard.clear();
        this.announcedKeys.clear();
        this.hovered = null;
        this.heardAt.clear();
        this.heardWhat.clear();
        this.engine = null;
        this.trackedLevel = null;
    }

    private void rescan() {
        this.scannedAt.clear();
        this.queued.clear();
        this.queue.clear();
        this.blockWeights.clear();
    }

    // ---------------------------------------------------------------- scanning

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        if (level == null || mc.field_1724 == null) {
            this.reset();
            return;
        }
        if (level != this.trackedLevel) {
            this.reset();
            this.trackedLevel = level;
            this.server = server(mc);
            this.overworld = LevelUtil.isOverworld(level);
            this.blockWeights.clear();
        }
        this.ticks++;
        this.tickGrowth(event);
        if (this.ticks % 20 == 0) {
            this.decaySounds();
            this.dropFar(mc);
        }
        if (this.ticks % 10 == 0) {
            this.enqueueAround(mc, level);
        }
        int budget = this.speed.getInt();
        while (budget > 0 && !this.queue.isEmpty()) {
            long key = this.queue.dequeueLong();
            this.queued.remove(key);
            int cx = class_1923.method_8325(key), cz = class_1923.method_8332(key);
            if (!LevelUtil.isLoaded(level, cx, cz)) {
                continue;
            }
            this.scanChunk(mc, level, cx, cz, key);
            budget--;
        }
        this.shown.clear();
        for (long key : this.flagged.keySet()) {
            if (LevelUtil.isLoaded(level, class_1923.method_8325(key), class_1923.method_8332(key))) {
                this.shown.add(key);
            }
        }
    }

    /** After a teleport the old hits are far away: forget everything outside the loaded area around us. */
    private void dropFar(class_310 mc) {
        int pcx = mc.field_1724.method_31477() >> 4, pcz = mc.field_1724.method_31479() >> 4;
        int keep = Math.max(2, mc.field_1690.method_38521()) + 2;
        var it = this.finds.long2ObjectEntrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Find f = e.getValue();
            if (Math.max(Math.abs(f.cx - pcx), Math.abs(f.cz - pcz)) > keep) {
                long key = e.getLongKey();
                it.remove();
                this.flagged.remove(key);
                this.shown.remove(key);
            }
        }
        this.flagged.long2ObjectEntrySet().removeIf(e -> Math.max(Math.abs(e.getValue().cx - pcx), Math.abs(e.getValue().cz - pcz)) > keep);
    }

    private void enqueueAround(class_310 mc, class_638 level) {
        int pcx = mc.field_1724.method_31477() >> 4, pcz = mc.field_1724.method_31479() >> 4;
        int r = Math.max(2, mc.field_1690.method_38521()) + 1;
        // nearest rings first so what you just flew into is scanned first
        for (int ring = 0; ring <= r; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
                        continue;
                    }
                    int cx = pcx + dx, cz = pcz + dz;
                    long key = class_1923.method_8331(cx, cz);
                    if (this.queued.contains(key) || !LevelUtil.isLoaded(level, cx, cz)) {
                        continue;
                    }
                    int at = this.scannedAt.getOrDefault(key, Integer.MIN_VALUE);
                    if (at != Integer.MIN_VALUE && this.ticks - at < RESCAN_TICKS) {
                        continue;
                    }
                    this.queued.add(key);
                    this.queue.enqueue(key);
                }
            }
        }
    }

    @EventHandler
    public void onBlockUpdate(BlockUpdateEvent event) {
        if (event.pos == null || event.oldState == event.newState || event.newState == null || event.oldState == null) {
            return;
        }
        if (this.engine != null) {
            try {
                this.engine.onBlockUpdate(event);
            } catch (Throwable t) {
                this.engineFailed(t);
            }
        }
        if (this.noteLiveGrowth(event)) {
            return;
        }
        // only changes that can move the score matter; caves and fluids update all the time
        if (this.weight(event.newState) <= 0.0f && this.weight(event.oldState) <= 0.0f && !event.newState.method_31709() && !event.oldState.method_31709()) {
            return;
        }
        long key = class_1923.method_8331(event.pos.method_10263() >> 4, event.pos.method_10260() >> 4);
        // a change in a chunk makes it worth looking at again soon
        int at = this.scannedAt.getOrDefault(key, Integer.MIN_VALUE);
        if (at != Integer.MIN_VALUE) {
            this.scannedAt.put(key, this.ticks - RESCAN_TICKS + 40);
        }
    }

    private void scanChunk(class_310 mc, class_638 level, int cx, int cz, long key) {
        this.scannedAt.put(key, this.ticks);
        class_2818 chunk = level.method_8497(cx, cz);
        if (chunk == null) {
            return;
        }
        Find find = new Find(cx, cz, level.method_27983());
        int limitY = this.onlyBelow.get() ? this.maxY.getInt() : Integer.MAX_VALUE;
        if (this.spawners.get() || this.storage.get()) {
            this.scanBlockEntities(mc, chunk, find, limitY);
        }
        if (this.built.get()) {
            this.scanBlocks(chunk, find, limitY);
        }
        if (this.entities.get()) {
            this.scanEntities(level, cx, cz, find, limitY);
        }
        this.addGrowth(find, key);
        this.addSounds(find, key);
        if (this.nearStructure(cx, cz) && find.score > find.strong) {
            // villages, trial chambers and ancient cities bring chests, beds and built blocks of their own
            float rest = find.score - find.strong;
            find.score = find.strong + rest * 0.2f;
            find.why.put("near structure", 0.0f);
        }
        Find old = this.finds.get(key);
        if (find.score <= 0.0f) {
            this.finds.remove(key);
            this.flagged.remove(key);
            return;
        }
        if (old != null) {
            find.firstSeen = old.firstSeen;
            find.announced = old.announced;
        }
        find.announced |= this.announcedKeys.contains(key);
        this.finds.put(key, find);
        if (find.score >= this.alertScore.get()) {
            this.flagged.put(key, find);
            if (!find.announced) {
                find.announced = true;
                this.announcedKeys.add(key);
                // an activated spawner is always worth its own alert
                if (find.strong > 0.0f || !this.coveredByNeighbour(find, true)) {
                    this.announce(find);
                }
            }
        } else {
            this.flagged.remove(key);
        }
    }

    // ---------------------------------------------------------------- underground sounds

    /**
     * Sound packets are sent for things the anti-xray hides: someone opening chests, using furnaces or mining below
     * Y 0 still makes the server tell every player nearby. That is the only sign of a base you can get from above.
     */
    private void onPacket(PacketReceiveNettyEvent event) {
        if (!this.sounds.get()) {
            return;
        }
        class_2596<?> packet = event.packet;
        if (packet instanceof class_2767 s) {
            class_3419 category = s.method_11888();
            if (category != class_3419.field_15245 && category != class_3419.field_15254 && category != class_3419.field_15248) {
                return;
            }
            String what = soundId(s);
            float weight = soundWeight(what);
            if (weight <= 0.0f) {
                return;
            }
            double x = s.method_11890(), y = s.method_11889(), z = s.method_11893();
            class_310.method_1551().execute(() -> this.hear(x, y, z, weight, what));
        } else if (packet instanceof class_2673 w) {
            if (w.method_11533()) {
                return;
            }
            int id = w.method_11532();
            // 1000-1099 are door/dispenser/anvil sounds, 2001 is a block being broken
            if (id != 2001 && (id < 1000 || id > 1099)) {
                return;
            }
            class_2338 pos = w.method_11531();
            class_310.method_1551().execute(() -> this.hear(pos.method_10263() + 0.5, pos.method_10264() + 0.5, pos.method_10260() + 0.5, id == 2001 ? 1.0f : 1.5f, id == 2001 ? "block broken" : "door/block"));
        }
    }

    private static String soundId(class_2767 s) {
        try {
            // registry sounds carry a key, sounds sent by id (e.g. /playsound) only their own id
            return s.method_11894().method_40230().map(k -> k.method_29177().method_12832()).orElseGet(() -> s.method_11894().comp_349().comp_3319().method_12832());
        } catch (Throwable t) {
            return "sound";
        }
    }

    /** Containers and workstations only players use count most; mining a little; ambience and mobs not at all. */
    private static float soundWeight(String id) {
        if (id.startsWith("ambient") || id.startsWith("music") || id.contains("dripstone") || id.contains("lava") || id.contains("water")
            || id.contains("bubble") || id.contains("sculk") || id.contains("amethyst") || id.contains("pointed")) {
            return 0.0f;
        }
        String[] strong = {"chest", "barrel", "shulker_box", "furnace", "smoker", "anvil", "smithing", "enchant", "brewing", "grindstone",
            "loom", "cartography", "crafter", "ender_chest", "door", "trapdoor", "fence_gate", "beacon", "respawn_anchor", "bed", "piston", "hopper"};
        for (String k : strong) {
            if (id.contains(k)) {
                return 2.0f;
            }
        }
        if (id.contains(".place") || id.contains("item.pickup") || id.contains("button") || id.contains("lever") || id.contains("comparator")) {
            return 1.0f;
        }
        if (id.contains(".break") || id.contains(".hit")) {
            return 0.7f;
        }
        return 0.0f;
    }

    private void hear(double x, double y, double z, float weight, String what) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || mc.field_1687 == null || y >= this.soundY.get()) {
            return;
        }
        double dx = x - mc.field_1724.method_23317(), dy = y - mc.field_1724.method_23318(), dz = z - mc.field_1724.method_23321();
        if (dx * dx + dy * dy + dz * dz < 10.0 * 10.0) {
            // most likely our own doing
            return;
        }
        long key = class_1923.method_8331((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
        this.heard.addTo(key, weight);
        double[] at = this.heardAt.computeIfAbsent(key, k -> new double[4]);
        at[0] += x;
        at[1] += y;
        at[2] += z;
        at[3]++;
        this.heardWhat.put(key, what.replace("block.", "").replace("entity.", ""));
        if (DEBUG) {
            System.out.println("[base-finder] heard " + what + " at " + (int) x + " " + (int) y + " " + (int) z + " -> " + this.heard.get(key));
        }
        // look at it again right away
        this.scannedAt.remove(key);
        if (!this.queued.contains(key)) {
            this.queued.add(key);
            this.queue.enqueue(key);
        }
    }

    private void decaySounds() {
        var it = this.heard.long2FloatEntrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            // about half after 45 seconds of silence
            float v = e.getFloatValue() * 0.985f;
            if (v < 0.3f) {
                long key = e.getLongKey();
                it.remove();
                this.heardAt.remove(key);
                this.heardWhat.remove(key);
            } else {
                e.setValue(v);
            }
        }
    }

    private void addSounds(Find find, long key) {
        float v = this.heard.get(key);
        if (v < 1.0f) {
            return;
        }
        float pts = Math.min(18.0f, 1.5f * v);
        String last = this.heardWhat.get(key);
        find.add(pts, "sounds below Y " + this.soundY.getInt() + (last != null ? " (" + last + ")" : ""));
        find.strong += pts;
        double[] at = this.heardAt.get(key);
        if (at != null && at[3] > 0) {
            int n = (int) Math.min(8, at[3]);
            for (int i = 0; i < n; i++) {
                find.mark((int) Math.floor(at[0] / at[3]), (int) Math.floor(at[1] / at[3]), (int) Math.floor(at[2] / at[3]));
            }
        }
    }

    // ---------------------------------------------------------------- growth signs

    private static final String[] GROWTH_KINDS = {"amethyst", "kelp", "cave vines", "vines", "bamboo", "cocoa", "bee nests"};
    private static final java.util.Set<String> LIVE_GROWTH = java.util.Set.of("kelp", "sugar_cane", "cactus", "bamboo", "small_amethyst_bud",
            "medium_amethyst_bud", "large_amethyst_bud", "amethyst_cluster", "wheat", "carrots", "potatoes", "beetroots", "nether_wart", "cocoa",
            "sweet_berry_bush", "cave_vines", "weeping_vines", "twisting_vines", "melon_stem", "pumpkin_stem", "attached_melon_stem",
            "attached_pumpkin_stem", "melon", "pumpkin", "vine", "torchflower_crop", "pitcher_crop");
    private static Field heatField, vetoField;
    private boolean engineBroken;

    private void tickGrowth(TickEvent event) {
        this.lastTick = event;
        if (!this.growth.get() || this.engineBroken) {
            this.engine = null;
        } else {
            try {
                if (this.engine == null) {
                    this.engine = new SusChunkFinderModule();
                }
                if (this.ticks % 20 == 1) {
                    for (Setting st : this.engine.settings()) {
                        if (st instanceof NumberSetting n) {
                            float want = "packet-sensitivity".equals(st.id()) ? this.growthSensitivity.get() : "spread-radius".equals(st.id()) ? this.simDistance.get() : Float.NaN;
                            if (!Float.isNaN(want) && n.get() != want) {
                                n.set(want);
                            }
                        }
                    }
                }
                this.engine.onTick(event);
            } catch (Throwable t) {
                this.engineFailed(t);
            }
        }
        if (this.ticks % 20 == 0 && !this.live.isEmpty()) {
            // half-life of ten minutes
            var it = this.live.long2FloatEntrySet().fastIterator();
            while (it.hasNext()) {
                var e = it.next();
                e.setValue(e.getFloatValue() * 0.99885f);
                if (e.getFloatValue() < 0.3f) {
                    it.remove();
                }
            }
        }
    }

    private void engineFailed(Throwable t) {
        this.engineBroken = true;
        this.engine = null;
        System.out.println("[base-finder] growth scan turned off: " + t);
    }

    @EventHandler
    public void onPacketApplied(PacketAppliedEvent event) {
        if (this.engine != null) {
            try {
                this.engine.onPacketApplied(event);
            } catch (Throwable t) {
                this.engineFailed(t);
            }
        }
    }

    /** A plant or crystal that just grew far from us means another player is keeping that chunk ticking. */
    private boolean noteLiveGrowth(BlockUpdateEvent event) {
        class_310 mc = class_310.method_1551();
        if (!this.liveGrowth.get() || mc.field_1724 == null || event.newState.method_26215()) {
            return false;
        }
        String id = class_7923.field_41175.method_10221(event.newState.method_26204()).method_12832();
        if (!LIVE_GROWTH.contains(id)) {
            return false;
        }
        int cx = event.pos.method_10263() >> 4, cz = event.pos.method_10260() >> 4;
        int far = Math.max(Math.abs(cx - (mc.field_1724.method_31477() >> 4)), Math.abs(cz - (mc.field_1724.method_31479() >> 4)));
        // the server tells the client its simulation distance; one chunk of margin on top
        int own = mc.field_1687 != null && mc.field_1687.method_39024() > 0 ? mc.field_1687.method_39024() + 1 : this.simDistance.getInt();
        if (far <= own) {
            // inside our own simulation distance we make things grow ourselves
            return false;
        }
        long key = class_1923.method_8331(cx, cz);
        this.live.addTo(key, 1.0f);
        this.scannedAt.remove(key);
        if (DEBUG) {
            System.out.println("[base-finder] live growth " + id + " in chunk " + cx + "," + cz);
        }
        return true;
    }

    private void addGrowth(Find find, long key) {
        float now = this.live.get(key);
        if (now >= 0.5f) {
            float pts = Math.min(12.0f, 4.0f * now);
            find.add(pts, "growing right now x" + Math.round(now));
            find.strong += pts;
        }
        if (this.engine != null) {
            try {
                boolean grown = this.engine.flaggedChunks().contains(key);
                if (!grown) {
                    this.grownSince.remove(key);
                } else if (!this.grownSince.containsKey(key)) {
                    // the peak of a grown area wanders while chunks are still loading in; wait until it holds
                    this.grownSince.put(key, this.ticks);
                    this.scannedAt.put(key, this.ticks - RESCAN_TICKS + 320);
                } else if (this.ticks - this.grownSince.get(key) >= 300) {
                    int total = 0;
                    String top = "plants";
                    int best = 0;
                    if (heatField == null) {
                        heatField = SusChunkFinderModule.class.getDeclaredField("heat");
                        heatField.setAccessible(true);
                        vetoField = SusChunkFinderModule.class.getDeclaredField("vetoes");
                        vetoField.setAccessible(true);
                    }
                    it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap[] heat = (it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap[]) heatField.get(this.engine);
                    it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap[] vetoes = (it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap[]) vetoField.get(this.engine);
                    for (int kind = 0; kind < GROWTH_KINDS.length && kind < heat.length; kind++) {
                        int v = vetoes[kind].containsKey(key) ? 0 : heat[kind].get(key);
                        if (v <= 0) {
                            continue;
                        }
                        total += v;
                        find.why.put("fully grown " + GROWTH_KINDS[kind] + " x" + v, (float) v / 100.0f);
                        if (v > best) {
                            best = v;
                            top = GROWTH_KINDS[kind];
                        }
                    }
                    // the more has grown out around here, the longer someone must have stayed
                    float pts = 6.0f + Math.min(8.0f, 2.0f * total / Math.max(1.0f, this.growthSensitivity.get()));
                    find.add(pts, "grown area (" + top + ")");
                    find.strong += pts;
                }
            } catch (Throwable t) {
                this.engineFailed(t);
            }
        }
        try {
            if (ModuleRegistry.byName("Better Sus Chunk") instanceof BetterSusChunkModule better && better.isEnabled() && better.flaggedChunks().contains(key)) {
                find.add(6.0f, "Better Sus Chunk");
                find.strong += 6.0f;
            }
        } catch (Throwable ignored) {
        }
    }

    private void scanBlockEntities(class_310 mc, class_2818 chunk, Find find, int limitY) {
        double px = mc.field_1724.method_23317(), py = mc.field_1724.method_23318(), pz = mc.field_1724.method_23321();
        for (class_2586 be : chunk.method_12214().values()) {
            class_2338 pos = be.method_11016();
            if (pos.method_10264() >= limitY) {
                continue;
            }
            if (be instanceof class_2636 spawner) {
                if (!this.spawners.get()) {
                    continue;
                }
                long pk = pos.method_10063();
                Boolean state = this.spawnerState.get(pk);
                if (state == null) {
                    double dx = pos.method_10263() + 0.5 - px, dy = pos.method_10264() + 0.5 - py, dz = pos.method_10260() + 0.5 - pz;
                    // Within ~16 blocks our own client starts ticking the spawner, so only judge it from afar.
                    if (dx * dx + dy * dy + dz * dz > SPAWNER_RANGE_SQ) {
                        int delay = delay(spawner.method_11390());
                        if (delay != Integer.MIN_VALUE) {
                            state = delay != UNTOUCHED_DELAY;
                            this.spawnerState.put(pk, state);
                        }
                    }
                }
                find.spawners++;
                if (Boolean.TRUE.equals(state)) {
                    find.activated.add(pos.method_10062());
                    find.add(14.0f, "activated spawner");
                    find.strong += 14.0f;
                }
                continue;
            }
            if (!this.storage.get()) {
                continue;
            }
            String id = class_7923.field_41181.method_10221(be.method_11017()).method_12832();
            if (STRUCTURE_MARKERS.contains(id)) {
                this.markStructure(find.cx, find.cz);
                continue;
            }
            float w = storageWeight(id);
            if (w > 0.0f) {
                find.add(w, label(id));
                find.mark(pos.method_10263(), pos.method_10264(), pos.method_10260());
            }
        }
        // Several spawners in one chunk almost never generate naturally.
        if (find.spawners >= 2) {
            find.add(4.0f * (find.spawners - 1), "spawner cluster");
            find.strong += 4.0f * (find.spawners - 1);
        }
    }

    private static final java.util.Set<String> STRUCTURE_MARKERS = java.util.Set.of("bell", "trial_spawner", "vault", "sculk_shrieker", "sculk_catalyst", "end_portal", "end_gateway");
    private static final int STRUCTURE_RADIUS = 3;

    private void markStructure(int cx, int cz) {
        if (!this.structureChunks.add(class_1923.method_8331(cx, cz))) {
            return;
        }
        // neighbours scanned before we knew about the structure get judged again
        for (int dx = -STRUCTURE_RADIUS; dx <= STRUCTURE_RADIUS; dx++) {
            for (int dz = -STRUCTURE_RADIUS; dz <= STRUCTURE_RADIUS; dz++) {
                if (dx != 0 || dz != 0) {
                    this.scannedAt.remove(class_1923.method_8331(cx + dx, cz + dz));
                }
            }
        }
    }

    private boolean nearStructure(int cx, int cz) {
        for (int dx = -STRUCTURE_RADIUS; dx <= STRUCTURE_RADIUS; dx++) {
            for (int dz = -STRUCTURE_RADIUS; dz <= STRUCTURE_RADIUS; dz++) {
                if (this.structureChunks.contains(class_1923.method_8331(cx + dx, cz + dz))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** True when a stronger find within one chunk already stands for the same base. */
    private boolean coveredByNeighbour(Find find, boolean announcedOnly) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                Find other = this.flagged.get(class_1923.method_8331(find.cx + dx, find.cz + dz));
                if (other != null && other.dimension == find.dimension && (announcedOnly ? other.announced : other.score > find.score)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void scanBlocks(class_2818 chunk, Find find, int limitY) {
        class_2826[] sections = chunk.method_12006();
        int minY = chunk.method_31607();
        float builtScore = 0.0f;
        int count = 0;
        for (int i = 0; i < sections.length; i++) {
            class_2826 section = sections[i];
            int baseY = minY + i * 16;
            if (section == null || section.method_38292() || baseY >= limitY) {
                continue;
            }
            boolean storage = this.storage.get();
            if (!section.method_19523(s -> this.weight(s) > 0.0f || storage && s.method_31709())) {
                continue;
            }
            for (int y = 0; y < 16; y++) {
                if (baseY + y >= limitY) {
                    break;
                }
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        class_2680 st = section.method_12254(x, y, z);
                        if (storage && st.method_31709()) {
                            this.bareStorage(chunk, find, st, (chunk.method_12004().field_9181 << 4) + x, baseY + y, (chunk.method_12004().field_9180 << 4) + z);
                        }
                        float w = this.weight(st);
                        if (w > 0.0f) {
                            if (DEBUG) {
                                find.debug.merge(class_7923.field_41175.method_10221(st.method_26204()).method_12832(), 1, Integer::sum);
                            }
                            // below the deepslate line only a few structures bring crafted blocks with them
                            builtScore += baseY + y < 0 ? w * 2.0f : w;
                            if (count++ < 256) {
                                find.mark((chunk.method_12004().field_9181 << 4) + x, baseY + y, (chunk.method_12004().field_9180 << 4) + z);
                            }
                        }
                    }
                }
            }
        }
        if (count > 0) {
            if (DEBUG) {
                System.out.println("[base-finder] chunk " + find.cx + "," + find.cz + " built " + find.debug);
            }
            find.add(Math.min(10.0f, builtScore), count + " built blocks");
        }
    }

    /**
     * A chest, furnace or bed whose block came with the chunk but whose block entity did not. Anti-xray plugins often
     * send the blocks of a dug-out area but leave the block entity data out, so these would otherwise not count.
     */
    private void bareStorage(class_2818 chunk, Find find, class_2680 st, int x, int y, int z) {
        class_2338 pos = new class_2338(x, y, z);
        if (chunk.method_12214().containsKey(pos)) {
            // counted with its data in scanBlockEntities
            return;
        }
        String id = entityTypeOf(class_7923.field_41175.method_10221(st.method_26204()).method_12832());
        if (STRUCTURE_MARKERS.contains(id)) {
            this.markStructure(find.cx, find.cz);
            return;
        }
        float w = storageWeight(id);
        if (w > 0.0f) {
            find.add(w, label(id));
            find.mark(x, y, z);
        }
    }

    /** Block id to the id of its block entity type: red_bed -> bed, oak_wall_sign -> sign, lime_shulker_box -> shulker_box. */
    private static String entityTypeOf(String block) {
        if (block.endsWith("shulker_box")) {
            return "shulker_box";
        }
        if (block.endsWith("_bed")) {
            return "bed";
        }
        if (block.endsWith("hanging_sign")) {
            return "hanging_sign";
        }
        if (block.endsWith("_sign")) {
            return "sign";
        }
        if (block.endsWith("_banner")) {
            return "banner";
        }
        if (block.endsWith("_skull") || block.endsWith("_head")) {
            return "skull";
        }
        if (block.endsWith("campfire")) {
            return "campfire";
        }
        return block;
    }

    private void scanEntities(class_638 level, int cx, int cz, Find find, int limitY) {
        int frames = 0, stands = 0;
        for (class_1297 e : level.method_18112()) {
            if (e.method_31477() >> 4 != cx || e.method_31479() >> 4 != cz || e.method_31478() >= limitY) {
                continue;
            }
            if (e instanceof class_1533) {
                frames++;
                find.mark(e.method_31477(), e.method_31478(), e.method_31479());
            } else if (e instanceof class_1531) {
                stands++;
                find.mark(e.method_31477(), e.method_31478(), e.method_31479());
            }
        }
        if (frames > 0) {
            find.add(Math.min(12.0f, frames * 3.0f), frames + " item frame" + (frames == 1 ? "" : "s"));
        }
        if (stands > 0) {
            find.add(Math.min(12.0f, stands * 4.0f), stands + " armor stand" + (stands == 1 ? "" : "s"));
        }
    }

    private static int delay(class_1917 logic) {
        if (!delayLookupDone) {
            delayLookupDone = true;
            for (String name : new String[] {"field_9154", "spawnDelay", "delay"}) {
                try {
                    Field f = class_1917.class.getDeclaredField(name);
                    f.setAccessible(true);
                    delayField = f;
                    break;
                } catch (Throwable ignored) {
                }
            }
        }
        if (delayField == null || logic == null) {
            return Integer.MIN_VALUE;
        }
        try {
            return delayField.getInt(logic);
        } catch (Throwable t) {
            return Integer.MIN_VALUE;
        }
    }

    /** Points for one block entity of this type. Things that generate in villages and structures count little. */
    static float storageWeight(String id) {
        if (id.endsWith("shulker_box")) {
            return 6.0f;
        }
        return switch (id) {
            case "beacon", "conduit" -> 8.0f;
            case "ender_chest", "enchanting_table", "crafter" -> 5.0f;
            case "hopper", "trapped_chest", "sign", "hanging_sign", "daylight_detector", "comparator", "brewing_stand" -> 3.0f;
            case "bed", "banner", "jukebox", "dispenser", "dropper", "chiseled_bookshelf" -> 2.0f;
            case "chest", "barrel", "furnace", "blast_furnace", "smoker", "lectern", "campfire", "skull" -> 1.0f;
            default -> 0.0f;
        };
    }

    private static String label(String id) {
        if (id.endsWith("shulker_box")) {
            return "shulker";
        }
        return id.replace('_', ' ');
    }

    private float weight(class_2680 state) {
        class_2248 block = state.method_26204();
        Float w = this.blockWeights.get(block);
        if (w == null) {
            String id = class_7923.field_41175.method_10221(block).method_12832();
            w = this.overworld || !OTHER_DIMENSION_NATURAL.contains(id) ? builtWeight(id) : 0.0f;
            this.blockWeights.put(block, w);
        }
        return w;
    }

    /** Built-looking blocks that generate on their own in the Nether (fortresses, bastions) or the End (cities). */
    private static final java.util.Set<String> OTHER_DIMENSION_NATURAL = java.util.Set.of("nether_bricks", "glowstone", "shroomlight", "end_stone_bricks", "purpur_block", "end_rod", "gold_block", "quartz_block", "ladder", "chest");

    /**
     * Blocks players place but world generation (villages, mineshafts, monuments, ancient cities,
     * trial chambers, ruined portals) rarely does. Valuable blocks weigh most.
     */
    static float builtWeight(String id) {
        switch (id) {
            case "netherite_block", "diamond_block", "emerald_block", "beacon":
                return 3.0f;
            case "gold_block", "iron_block", "lapis_block", "redstone_block":
                return 0.6f;
            case "observer", "piston", "sticky_piston", "repeater", "comparator",
                 "redstone_wire", "target", "note_block", "slime_block", "honey_block", "respawn_anchor",
                 "end_rod", "glowstone", "shroomlight", "ochre_froglight", "verdant_froglight",
                 "pearlescent_froglight", "end_stone_bricks", "purpur_block", "quartz_block", "smooth_quartz",
                 "quartz_bricks", "nether_bricks", "bookshelf", "anvil",
                 "chipped_anvil", "damaged_anvil", "grindstone", "smithing_table", "cartography_table",
                 "fletching_table", "loom", "stonecutter", "composter", "crafting_table":
                return 0.25f;
            default:
                break;
        }
        if (id.endsWith("_concrete") || id.endsWith("_concrete_powder") || id.endsWith("_glazed_terracotta")
                || id.endsWith("_stained_glass") || id.endsWith("_stained_glass_pane") || id.endsWith("_wool")
                || (id.endsWith("_carpet") && !id.contains("moss")) || id.endsWith("_bed") || id.endsWith("_candle") || id.endsWith("shulker_box")) {
            return 0.25f;
        }
        if (id.endsWith("torch") || id.endsWith("lantern")) {
            return 0.15f;
        }
        return 0.0f;
    }

    // ---------------------------------------------------------------- output

    private void announce(Find find) {
        int x = find.x(), y = find.y(), z = find.z();
        if (this.chat.get()) {
            say(foundLine(null, find));
        }
        if (this.notificationsOn()) {
            ChallengeToast.addOrUpdate(new class_1799((class_1935) class_1802.field_8106), this.name(), class_2561.method_43470("Base " + this.percent(find) + "% (" + x + " " + y + " " + z + ")"), this.sound.get());
        }
        if (this.log.get()) {
            this.writeLog(find);
        }
    }

    private void writeLog(Find find) {
        try {
            Path dir = FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("base-finder");
            Files.createDirectories(dir);
            Path file = dir.resolve(this.server.replaceAll("[^a-z0-9._-]", "_") + ".csv");
            boolean fresh = !Files.exists(file);
            StringBuilder sb = new StringBuilder();
            if (fresh) {
                sb.append("time,dimension,x,y,z,score,reasons\n");
            }
            sb.append(LocalDateTime.now().format(TIME)).append(',').append(Markers.dimension(find.dimension)).append(',')
                    .append(find.x()).append(',').append(find.y()).append(',').append(find.z()).append(',')
                    .append(Math.round(find.score)).append(",\"").append(find.reasons(8)).append("\"\n");
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Throwable t) {
            // logging must never break scanning
        }
    }

    static final String PREFIX = "[Caesar Addon]";

    /** Chance that this is a real base, from how far the score is above the alert score. */
    private int percent(Find find) {
        double p = 1.0 - Math.exp(-find.score / (this.alertScore.get() * 1.35));
        return (int) Math.max(1, Math.min(99, Math.round(p * 100.0)));
    }

    private static class_124 percentColor(int percent) {
        return percent >= 80 ? class_124.field_1060 : percent >= 60 ? class_124.field_1054 : class_124.field_1065;
    }

    /** "[Caesar Addon] Found Base 90% (1 1 1)"; why it was flagged is in the box you get when looking at the chunk. */
    private class_2561 foundLine(String rank, Find find) {
        int pct = this.percent(find);
        return class_2561.method_43470(PREFIX).method_27692(class_124.field_1061)
                .method_10852(class_2561.method_43470(rank == null ? " Found Base " : " " + rank + " Base ").method_27692(class_124.field_1068))
                .method_10852(class_2561.method_43470(pct + "%").method_27692(percentColor(pct)))
                .method_10852(class_2561.method_43470(" (" + find.x() + " " + find.y() + " " + find.z() + ")").method_27692(class_124.field_1075));
    }

    private static void say(class_2561 line) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1705 != null) {
            mc.field_1705.method_1743().method_1812(line);
        }
    }

    /** The flagged chunk the crosshair points at (its whole column counts), or null. */
    private Find lookedAt(class_310 mc, class_243 eye) {
        class_243 dir = mc.field_1724.method_5828(1.0f);
        double hx = dir.method_10216(), hz = dir.method_10215();
        double len = Math.sqrt(hx * hx + hz * hz);
        if (len < 1.0e-4) {
            return this.flagged.get(class_1923.method_8331((int) Math.floor(eye.method_10216()) >> 4, (int) Math.floor(eye.method_10215()) >> 4));
        }
        hx /= len;
        hz /= len;
        class_5321<class_1937> here = mc.field_1687.method_27983();
        long last = Long.MIN_VALUE;
        for (double d = 0.0; d <= 384.0; d += 2.0) {
            long key = class_1923.method_8331((int) Math.floor(eye.method_10216() + hx * d) >> 4, (int) Math.floor(eye.method_10215() + hz * d) >> 4);
            if (key == last) {
                continue;
            }
            last = key;
            Find f = this.flagged.get(key);
            if (f != null && f.dimension == here && this.shown.contains(key)) {
                // a base usually spans chunks: show the strongest part of it
                Find best = f;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        Find n = this.flagged.get(class_1923.method_8331(f.cx + dx, f.cz + dz));
                        if (n != null && n.dimension == here && n.score > best.score) {
                            best = n;
                        }
                    }
                }
                return best;
            }
        }
        return null;
    }

    @Override
    public boolean isHudOverlayEnabled() {
        class_310 mc = class_310.method_1551();
        return this.isEnabled() && this.infoBox.get() && mc.field_1724 != null && mc.field_1687 != null && !this.flagged.isEmpty();
    }

    /** The box in the client's own HUD card style (draggable in the HUD editor like the other cards). */
    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        class_310 mc = class_310.method_1551();
        class_243 eye = Markers.eye(mc);
        if (eye == null || mc.field_1755 != null && !(mc.field_1755 instanceof class_408)) {
            return;
        }
        Find find = this.hovered;
        if (find == null && mc.field_1755 == null) {
            find = this.lookedAt(mc, eye);
        }
        if (find == null) {
            return;
        }
        int pct = this.percent(find);
        Integer rgb = percentColor(pct).method_532();
        List<HudPanel.Line> lines = new ArrayList<>();
        lines.add(new HudPanel.Line(0, find.x() + " " + find.y() + " " + find.z(), 0xFF55FFFF, Markers.distance(find.center().method_1022(eye)), HudPanel.LABEL));
        List<Map.Entry<String, Float>> why = new ArrayList<>(find.why.entrySet());
        why.sort((a, b) -> Float.compare(b.getValue(), a.getValue()));
        int shown = 0;
        for (Map.Entry<String, Float> e : why) {
            float pts = e.getValue();
            if (shown >= 7 && pts > 0.0f) {
                continue;
            }
            shown++;
            lines.add(new HudPanel.Line(0, e.getKey(), pts >= 1.0f ? HudPanel.VALUE : HudPanel.LABEL, pts >= 1.0f ? "+" + Math.round(pts) : "", HudPanel.LABEL));
        }
        this.panel.card(dl, "BASE", pct + "%", 0xFF000000 | (rgb == null ? 0xFFFFFF : rgb), lines, "staff_list", screenW, screenH, 0.62f, screenH * 0.52f);
    }

    private List<Find> ranked() {
        List<Find> list = new ArrayList<>(this.flagged.values());
        list.sort((a, b) -> Float.compare(b.score, a.score));
        return list;
    }

    private void printList() {
        List<Find> top = new ArrayList<>();
        for (Find f : this.finds.values()) {
            if (f.score >= 4.0f) {
                top.add(f);
            }
        }
        top.sort((a, b) -> Float.compare(b.score, a.score));
        if (top.isEmpty()) {
            ModuleChat.send(this, "Nothing found in the loaded chunks yet.");
            return;
        }
        for (int i = 0; i < Math.min(10, top.size()); i++) {
            Find f = top.get(i);
            say(foundLine("#" + (i + 1), f));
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

    @EventHandler
    public void onRender2D(Render2DEvent event) {
        if (this.flagged.isEmpty()) {
            return;
        }
        class_310 mc = class_310.method_1551();
        class_243 eye = Markers.eye(mc);
        if (eye == null) {
            return;
        }
        if (!this.labels.get()) {
            this.hovered = null;
            return;
        }
        class_5321<class_1937> here = mc.field_1687.method_27983();
        List<Find> top = new ArrayList<>();
        for (Find f : this.ranked()) {
            if (f.dimension == here && this.shown.contains(class_1923.method_8331(f.cx, f.cz)) && !this.coveredByNeighbour(f, false)) {
                top.add(f);
                if (top.size() >= this.maxLabels.getInt()) {
                    break;
                }
            }
        }
        // far first so near labels draw on top
        top.sort((a, b) -> Double.compare(b.center().method_1022(eye), a.center().method_1022(eye)));
        int accent = this.chunkColor.argb() | 0xFF000000;
        int spawnerAccent = this.spawnerColor.argb() | 0xFF000000;
        // what points at a label: the crosshair, or the mouse while the chat is open
        float hx, hy;
        if (mc.field_1755 instanceof class_408) {
            hx = (float) (mc.field_1729.method_1603() * event.graphics.method_51421() / mc.method_22683().method_4480());
            hy = (float) (mc.field_1729.method_1604() * event.graphics.method_51443() / mc.method_22683().method_4507());
        } else if (mc.field_1755 == null) {
            hx = event.graphics.method_51421() / 2.0f;
            hy = event.graphics.method_51443() / 2.0f;
        } else {
            hx = hy = Float.NaN;
        }
        Find hit = null;
        for (Find f : top) {
            class_243 at = f.center();
            boolean spawner = !f.activated.isEmpty();
            if (this.card(event.graphics, mc, eye, at, f, spawner ? spawnerAccent : accent, hx, hy)) {
                // the nearest label is drawn last and wins
                hit = f;
            }
            // the first activated spawner is the label's anchor; mark any others on their own
            for (class_2338 sp : f.activated.subList(Math.min(1, f.activated.size()), f.activated.size())) {
                class_243 s = new class_243(sp.method_10263() + 0.5, sp.method_10264() + 1.2, sp.method_10260() + 0.5);
                Markers.draw(event.graphics, mc, eye, s, "Spawner", "activated", null, spawnerAccent, this.scale.get() * 0.85f);
            }
        }
        this.hovered = hit;
    }

    private static final int CARD_BG = 0xF0181A1E;
    private static final int CARD_TITLE = 0xFFF0F0F5;
    private static final int CARD_TEXT = 0xFFA9AEBA;
    private static class_1799 cardIcon, spawnerIcon;

    private static class_1799 icon(String item) {
        return new class_1799((class_1935) class_7923.field_41178.method_63535(net.minecraft.class_2960.method_60656(item)));
    }

    /**
     * A label in the look of the client's notification toast: rounded dark card, item icon, white title, grey line.
     * Returns true when (hx, hy) is over the card.
     */
    private boolean card(class_332 g, class_310 mc, class_243 eye, class_243 at, Find f, int accent, float hx, float hy) {
        double distance = at.method_1022(eye);
        float alpha = Math.min(1.0f, Math.max(0.0f, (float) (distance - 2.0) / 4.0f));
        if (alpha <= 0.02f) {
            return false;
        }
        class_243 toward = at.method_1020(eye);
        class_243 aim = distance > 64.0 ? eye.method_1019(toward.method_1021(64.0 / distance)) : at;
        float[] screen = WorldLabel.project(mc, aim, g.method_51421(), g.method_51443());
        if (screen == null) {
            return false;
        }
        class_327 font = mc.field_1772;
        int pct = this.percent(f);
        Integer pc = percentColor(pct).method_532();
        int pctColor = 0xFF000000 | (pc == null ? 0xFFFFFF : pc);
        String title = "Base ";
        String pctText = pct + "%";
        String line = f.x() + " " + f.y() + " " + f.z() + "  " + Markers.distance(distance);
        int textW = Math.max(font.method_1727(title + pctText), font.method_1727(line));
        int w = 26 + textW + 7, h = 30;
        float sc = this.scale.get();
        int left = -w / 2, top = -h - 8;
        boolean over = !Float.isNaN(hx) && hx >= screen[0] + left * sc && hx <= screen[0] + (left + w) * sc && hy >= screen[1] + top * sc && hy <= screen[1] + (top + h) * sc;
        Matrix3x2fStack pose = g.method_51448();
        pose.pushMatrix();
        pose.translate(screen[0], screen[1]);
        pose.scale(sc, sc);
        int bg = Markers.fade(CARD_BG, alpha * (over ? 1.0f : 0.9f));
        // anchor dot on the spot itself
        g.method_25294(-2, -2, 3, 3, Markers.fade(0xFF000000, alpha * 0.6f));
        g.method_25294(-1, -1, 2, 2, Markers.fade(accent, alpha));
        int x0 = left, y0 = top, x1 = left + w, y1 = top + h;
        g.method_25294(x0 + 2, y0, x1 - 2, y0 + 1, bg);
        g.method_25294(x0 + 1, y0 + 1, x1 - 1, y0 + 2, bg);
        g.method_25294(x0, y0 + 2, x1, y1 - 2, bg);
        g.method_25294(x0 + 1, y1 - 2, x1 - 1, y1 - 1, bg);
        g.method_25294(x0 + 2, y1 - 1, x1 - 2, y1, bg);
        // thin bar at the bottom like the toast timer, in the percent colour
        g.method_25294(x0 + 4, y1 - 3, x1 - 4, y1 - 2, Markers.fade(over ? pctColor : accent, alpha * 0.85f));
        if (alpha > 0.5f) {
            if (cardIcon == null) {
                cardIcon = icon("chest");
                spawnerIcon = icon("spawner");
            }
            g.method_51445(f.activated.isEmpty() ? cardIcon : spawnerIcon, x0 + 5, y0 + 7);
        }
        g.method_51433(font, title, x0 + 26, y0 + 5, Markers.fade(CARD_TITLE, alpha), true);
        g.method_51433(font, pctText, x0 + 26 + font.method_1727(title), y0 + 5, Markers.fade(pctColor, alpha), true);
        g.method_51433(font, line, x0 + 26, y0 + 16, Markers.fade(CARD_TEXT, alpha), true);
        pose.popMatrix();
        return over;
    }

    private static String server(class_310 mc) {
        class_642 entry = mc.method_1558();
        if (entry != null && entry.field_3761 != null) {
            return entry.field_3761.toLowerCase(Locale.ROOT);
        }
        return mc.method_1542() ? "singleplayer" : "unknown";
    }

    private static final class Find {
        final int cx, cz;
        final class_5321<class_1937> dimension;
        final Map<String, Float> why = new LinkedHashMap<>();
        final List<class_2338> activated = new ArrayList<>();
        final Map<String, Integer> debug = new HashMap<>();
        float score;
        float strong;
        int spawners;
        double sx, sy, sz;
        int marks;
        long firstSeen = System.currentTimeMillis();
        boolean announced;

        Find(int cx, int cz, class_5321<class_1937> dimension) {
            this.cx = cx;
            this.cz = cz;
            this.dimension = dimension;
        }

        void add(float weight, String what) {
            this.score += weight;
            this.why.merge(what, weight, Float::sum);
        }

        void mark(int x, int y, int z) {
            this.sx += x;
            this.sy += y;
            this.sz += z;
            this.marks++;
        }

        int x() {
            if (!this.activated.isEmpty()) {
                return this.activated.get(0).method_10263();
            }
            return this.marks > 0 ? (int) Math.floor(this.sx / this.marks) : (this.cx << 4) + 8;
        }

        int y() {
            if (!this.activated.isEmpty()) {
                return this.activated.get(0).method_10264();
            }
            return this.marks > 0 ? (int) Math.floor(this.sy / this.marks) : 64;
        }

        int z() {
            if (!this.activated.isEmpty()) {
                return this.activated.get(0).method_10260();
            }
            return this.marks > 0 ? (int) Math.floor(this.sz / this.marks) : (this.cz << 4) + 8;
        }

        class_243 center() {
            return new class_243(this.x() + 0.5, this.y() + 2.0, this.z() + 0.5);
        }

        /** One line per reason, strongest first. */
        List<String> reasonLines(int max) {
            List<Map.Entry<String, Float>> list = new ArrayList<>(this.why.entrySet());
            list.sort((a, b) -> Float.compare(b.getValue(), a.getValue()));
            List<String> out = new ArrayList<>();
            for (Map.Entry<String, Float> e : list) {
                if (out.size() < max || e.getValue() <= 0.0f) {
                    out.add(e.getKey());
                }
            }
            return out;
        }

        String reasons(int max) {
            List<Map.Entry<String, Float>> list = new ArrayList<>(this.why.entrySet());
            list.sort((a, b) -> Float.compare(b.getValue(), a.getValue()));
            StringBuilder sb = new StringBuilder();
            int n = 0;
            for (Map.Entry<String, Float> e : list) {
                if (n++ >= max && e.getValue() > 0.0f) {
                    continue;
                }
                if (sb.length() > 0) {
                    sb.append(", ");
                }
                sb.append(e.getKey());
            }
            return sb.toString();
        }
    }
}
