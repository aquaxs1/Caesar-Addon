package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.Render2DEvent;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.anubis.client.util.LevelUtil;
import net.minecraft.class_1923;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2338;
import net.minecraft.class_2586;
import net.minecraft.class_2818;
import net.minecraft.class_310;
import net.minecraft.class_638;
import net.minecraft.class_7923;

/**
 * Groups the blocks players place to live somewhere (storage, furnaces, beds, signs, beacons, ...) into areas and
 * draws one box around each area, so a whole base stands out instead of single chunks. Villages, trial chambers and
 * ancient cities bring such blocks of their own, so areas near a bell, vault or shrieker are skipped.
 */
public final class BaseOutlineModule extends ClientModule {
    private static final int RESCAN_TICKS = 20 * 8;
    private static final int MAX_POINTS = 6000;
    private static final Set<String> STRUCTURE = Set.of("bell", "vault", "trial_spawner", "sculk_shrieker");

    private final NumberSetting minBlocks = this.addSetting("min-blocks", new NumberSetting("Min Blocks", 6.0f, 3.0f, 40.0f).step(1.0f));
    private final NumberSetting minKinds = this.addSetting("min-kinds", new NumberSetting("Min Kinds", 2.0f, 1.0f, 6.0f).step(1.0f));
    private final NumberSetting link = this.addSetting("link", new NumberSetting("Link Distance", 6.0f, 2.0f, 16.0f).step(1.0f));
    private final BooleanSetting skipStructures = this.addSetting("skip-structures", new BooleanSetting("Skip Villages & Structures", true));
    private final BooleanSetting machines = this.addSetting("redstone", new BooleanSetting("Redstone Below Y 0", true));
    private final BooleanSetting onlyDeep = this.addSetting("only-deep", new BooleanSetting("Only Below Y 0", false));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFF0CB78));
    private final BooleanSetting labels = this.addSetting("labels", new BooleanSetting("Labels", true));
    private final NumberSetting scale = this.addSetting("scale", new NumberSetting("Label Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final NumberSetting ping = this.addSetting(PingLevel.ID, PingLevel.setting("Ping From %"));
    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat Alerts", true));
    private final BooleanSetting markActive = this.addSetting("mark-active", new BooleanSetting("Mark Active (Activity Tracker)", true));
    private final ColorSetting activeColor = this.addSetting("active-color", new ColorSetting("Active Color", 0xFFE05050));
    private final BooleanSetting reasons = this.addSetting(FlagReasons.OPTION_ID, new BooleanSetting("Show Reasons", true));

    /** Per chunk: packed positions of base blocks, and their kind index. */
    private final Long2ObjectOpenHashMap<long[]> points = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<String[]> kinds = new Long2ObjectOpenHashMap<>();
    private final LongOpenHashSet structureChunks = new LongOpenHashSet();
    private final Long2IntOpenHashMap scannedAt = new Long2IntOpenHashMap();
    private final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
    private final LongOpenHashSet queued = new LongOpenHashSet();
    private final LongOpenHashSet announced = new LongOpenHashSet();
    private volatile List<Area> areas = List.of();
    /** Chunks each area covers, for the reasons card and the find list. */
    private volatile Long2ObjectOpenHashMap<Area> byChunk = new Long2ObjectOpenHashMap<>();
    private volatile LongOpenHashSet covered = new LongOpenHashSet();
    private volatile java.util.Set<Area> active = java.util.Set.of();
    private final java.util.Set<Long> announcedActive = new java.util.HashSet<>();
    private boolean dirty;
    private class_638 trackedLevel;
    private int ticks;

    record Area(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int blocks, String summary) {
        class_243 center() {
            return new class_243((this.minX + this.maxX) / 2.0, this.maxY + 1.5, (this.minZ + this.maxZ) / 2.0);
        }
    }

    public BaseOutlineModule() {
        super("base-outline", "Base Outline", "Draws one box around each group of player-placed storage, furnaces, beds and signs, so whole bases stand out.", ModuleCategory.BASE_RAID);
        this.scale.visibleWhen(this.labels::get);
        this.activeColor.visibleWhen(this.markActive::get);
        this.addSetting("rescan", new ActionSetting("Rescan", this::reset));
    }

    @Override
    protected void onEnable() {
        this.reset();
    }

    @Override
    protected void onDisable() {
        this.reset();
    }

    private void reset() {
        this.points.clear();
        this.kinds.clear();
        this.structureChunks.clear();
        this.scannedAt.clear();
        this.queue.clear();
        this.queued.clear();
        this.areas = List.of();
        this.byChunk = new Long2ObjectOpenHashMap<>();
        this.covered = new LongOpenHashSet();
        this.active = java.util.Set.of();
        this.trackedLevel = null;
    }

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
            this.announced.clear();
            this.announcedActive.clear();
            this.trackedLevel = level;
        }
        this.ticks++;
        int pcx = mc.field_1724.method_31477() >> 4, pcz = mc.field_1724.method_31479() >> 4;
        int r = Math.max(2, mc.field_1690.method_38521()) + 1;
        if (this.ticks % 10 == 0) {
            for (int ring = 0; ring <= r; ring++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    for (int dz = -ring; dz <= ring; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
                            continue;
                        }
                        long key = class_1923.method_8331(pcx + dx, pcz + dz);
                        if (this.queued.contains(key) || !LevelUtil.isLoaded(level, pcx + dx, pcz + dz)) {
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
        for (int budget = 3; budget > 0 && !this.queue.isEmpty(); budget--) {
            long key = this.queue.dequeueLong();
            this.queued.remove(key);
            int cx = class_1923.method_8325(key), cz = class_1923.method_8332(key);
            if (LevelUtil.isLoaded(level, cx, cz)) {
                this.scan(level, cx, cz, key);
            }
        }
        if (this.ticks % 20 == 0) {
            // forget what is far away (after a teleport)
            int keep = r + 2;
            this.points.long2ObjectEntrySet().removeIf(e -> far(e.getLongKey(), pcx, pcz, keep));
            this.kinds.long2ObjectEntrySet().removeIf(e -> far(e.getLongKey(), pcx, pcz, keep));
            this.structureChunks.removeIf(k -> far(k, pcx, pcz, keep));
            this.scannedAt.long2IntEntrySet().removeIf(e -> far(e.getLongKey(), pcx, pcz, keep));
            if (this.dirty) {
                this.dirty = false;
                this.rebuild();
            }
            this.checkActive();
        }
    }

    private static boolean far(long key, int pcx, int pcz, int keep) {
        return Math.max(Math.abs(class_1923.method_8325(key) - pcx), Math.abs(class_1923.method_8332(key) - pcz)) > keep;
    }

    private void scan(class_638 level, int cx, int cz, long key) {
        this.scannedAt.put(key, this.ticks);
        class_2818 chunk = level.method_8497(cx, cz);
        if (chunk == null) {
            return;
        }
        LongArrayList found = new LongArrayList();
        List<String> what = new ArrayList<>();
        boolean structure = false;
        for (class_2586 be : chunk.method_12214().values()) {
            String id;
            try {
                id = class_7923.field_41181.method_10221(be.method_11017()).method_12832();
            } catch (Throwable t) {
                continue;
            }
            if (STRUCTURE.contains(id)) {
                structure = true;
                continue;
            }
            String kind = kind(id);
            if (kind != null && (!this.onlyDeep.get() || be.method_11016().method_10264() < 0)) {
                found.add(be.method_11016().method_10063());
                what.add(kind);
            }
        }
        if (this.machines.get() && LevelUtil.isOverworld(level)) {
            addMachines(chunk, found, what);
        }
        long[] before = this.points.get(key);
        if (structure) {
            this.structureChunks.add(key);
        } else {
            this.structureChunks.remove(key);
        }
        if (found.isEmpty()) {
            if (before != null) {
                this.points.remove(key);
                this.kinds.remove(key);
                this.dirty = true;
            }
            return;
        }
        long[] now = found.toLongArray();
        if (before == null || !java.util.Arrays.equals(before, now)) {
            this.points.put(key, now);
            this.kinds.put(key, what.toArray(new String[0]));
            this.dirty = true;
        }
    }

    /** Pistons, observers, dust and the like below Y 0; hoppers and droppers already count with their block entity. */
    private static void addMachines(class_2818 chunk, LongArrayList found, List<String> what) {
        net.minecraft.class_2826[] sections = chunk.method_12006();
        int minY = chunk.method_31607(), x0 = chunk.method_12004().field_9181 << 4, z0 = chunk.method_12004().field_9180 << 4, n = 0;
        for (int i = 0; i < sections.length && minY + i * 16 < 0; i++) {
            net.minecraft.class_2826 section = sections[i];
            if (section == null || section.method_38292() || !section.method_19523(s -> !s.method_31709() && DugTerrain.machine(s))) {
                continue;
            }
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                net.minecraft.class_2680 st = section.method_12254(x, y, z);
                if (!st.method_31709() && DugTerrain.machine(st) && n++ < 200) {
                    found.add(new class_2338(x0 + x, minY + i * 16 + y, z0 + z).method_10063());
                    what.add("redstone");
                }
            }
        }
    }

    /** Which block entities count as signs of someone living here, grouped into readable kinds. */
    private static String kind(String id) {
        if (id.equals("chest") || id.equals("trapped_chest") || id.equals("barrel")) return "chest";
        if (id.contains("shulker_box")) return "shulker";
        if (id.equals("ender_chest")) return "ender chest";
        if (id.equals("furnace") || id.equals("blast_furnace") || id.equals("smoker")) return "furnace";
        if (id.equals("hopper") || id.equals("dispenser") || id.equals("dropper") || id.equals("crafter")) return "redstone";
        if (id.equals("beacon")) return "beacon";
        if (id.equals("enchanting_table") || id.equals("brewing_stand") || id.equals("chiseled_bookshelf")) return "utility";
        if (id.equals("sign") || id.equals("hanging_sign")) return "sign";
        if (id.equals("bed")) return "bed";
        if (id.equals("banner") || id.equals("decorated_pot") || id.equals("jukebox")) return "decor";
        return null;
    }

    /** Joins points closer than the link distance (grid hashing), then keeps the groups that look like a base. */
    private void rebuild() {
        int n = 0;
        for (long[] p : this.points.values()) n += p.length;
        n = Math.min(n, MAX_POINTS);
        long[] pos = new long[n];
        String[] kind = new String[n];
        int i = 0;
        outer:
        for (var e : this.points.long2ObjectEntrySet()) {
            if (this.skipStructures.get() && this.nearStructure(e.getLongKey())) {
                continue;
            }
            long[] p = e.getValue();
            String[] k = this.kinds.get(e.getLongKey());
            for (int j = 0; j < p.length; j++) {
                if (i >= n) break outer;
                pos[i] = p[j];
                kind[i] = k != null && j < k.length ? k[j] : "block";
                i++;
            }
        }
        n = i;
        int cell = Math.max(2, this.link.getInt());
        double linkSq = (double) cell * cell;
        int[] parent = new int[n];
        Map<Long, List<Integer>> grid = new HashMap<>();
        for (int a = 0; a < n; a++) {
            parent[a] = a;
            grid.computeIfAbsent(cellKey(pos[a], cell, 0, 0, 0), x -> new ArrayList<>()).add(a);
        }
        for (int a = 0; a < n; a++) {
            for (int ox = -1; ox <= 1; ox++) for (int oy = -1; oy <= 1; oy++) for (int oz = -1; oz <= 1; oz++) {
                List<Integer> near = grid.get(cellKey(pos[a], cell, ox, oy, oz));
                if (near == null) continue;
                for (int b : near) {
                    if (b <= a) continue;
                    double dx = class_2338.method_10061(pos[a]) - class_2338.method_10061(pos[b]);
                    double dy = class_2338.method_10071(pos[a]) - class_2338.method_10071(pos[b]);
                    double dz = class_2338.method_10083(pos[a]) - class_2338.method_10083(pos[b]);
                    if (dx * dx + dy * dy + dz * dz <= linkSq) {
                        union(parent, a, b);
                    }
                }
            }
        }
        Map<Integer, List<Integer>> groups = new HashMap<>();
        for (int a = 0; a < n; a++) {
            groups.computeIfAbsent(find(parent, a), x -> new ArrayList<>()).add(a);
        }
        List<Area> out = new ArrayList<>();
        for (List<Integer> g : groups.values()) {
            if (g.size() < this.minBlocks.getInt()) continue;
            Map<String, Integer> count = new HashMap<>();
            double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
            for (int a : g) {
                count.merge(kind[a], 1, Integer::sum);
                int x = class_2338.method_10061(pos[a]), y = class_2338.method_10071(pos[a]), z = class_2338.method_10083(pos[a]);
                minX = Math.min(minX, x); minY = Math.min(minY, y); minZ = Math.min(minZ, z);
                maxX = Math.max(maxX, x + 1); maxY = Math.max(maxY, y + 1); maxZ = Math.max(maxZ, z + 1);
            }
            if (count.size() < this.minKinds.getInt()) continue;
            List<Map.Entry<String, Integer>> sorted = new ArrayList<>(count.entrySet());
            sorted.sort((x, y) -> y.getValue() - x.getValue());
            StringBuilder sum = new StringBuilder();
            for (int s = 0; s < Math.min(3, sorted.size()); s++) {
                if (s > 0) sum.append(", ");
                sum.append(sorted.get(s).getValue()).append(' ').append(sorted.get(s).getKey());
            }
            out.add(new Area(minX - 1, minY - 1, minZ - 1, maxX + 1, maxY + 1, maxZ + 1, g.size(), sum.toString()));
        }
        out.sort((a, b) -> b.blocks - a.blocks);
        Long2ObjectOpenHashMap<Area> map = new Long2ObjectOpenHashMap<>();
        for (Area a : out) {
            for (int cx = (int) Math.floor(a.minX) >> 4; cx <= (int) Math.floor(a.maxX) >> 4; cx++) {
                for (int cz = (int) Math.floor(a.minZ) >> 4; cz <= (int) Math.floor(a.maxZ) >> 4; cz++) {
                    map.putIfAbsent(class_1923.method_8331(cx, cz), a);
                }
            }
        }
        this.byChunk = map;
        this.covered = new LongOpenHashSet(map.keySet());
        this.areas = out;
        if (this.chat.get()) {
            for (Area a : out) {
                if (this.percent(a) < this.ping.getInt()) {
                    continue;
                }
                long id = class_1923.method_8331(((int) a.center().field_1352) >> 5, ((int) a.center().field_1350) >> 5);
                if (this.announced.add(id)) {
                    ModuleChat.send(this, "Base area (" + this.percent(a) + "%): " + a.blocks + " blocks (" + a.summary + ") at " + (int) a.center().field_1352 + " " + (int) a.minY + " " + (int) a.center().field_1350);
                }
            }
        }
    }

    /** An area is active when Activity Tracker flags one of its chunks or a neighbour: someone is there right now. */
    private void checkActive() {
        List<Area> list = this.areas;
        if (!this.markActive.get() || list.isEmpty()) {
            this.active = java.util.Set.of();
            return;
        }
        it.unimi.dsi.fastutil.longs.LongSet flagged = activityFlagged();
        if (flagged == null || flagged.isEmpty()) {
            this.active = java.util.Set.of();
            return;
        }
        java.util.Set<Area> now = new java.util.HashSet<>();
        for (Area a : list) {
            search:
            for (int cx = ((int) Math.floor(a.minX) >> 4) - 1; cx <= ((int) Math.floor(a.maxX) >> 4) + 1; cx++) {
                for (int cz = ((int) Math.floor(a.minZ) >> 4) - 1; cz <= ((int) Math.floor(a.maxZ) >> 4) + 1; cz++) {
                    if (flagged.contains(class_1923.method_8331(cx, cz))) {
                        now.add(a);
                        break search;
                    }
                }
            }
        }
        this.active = now;
        if (this.chat.get()) {
            for (Area a : now) {
                long id = class_1923.method_8331(((int) a.center().field_1352) >> 5, ((int) a.center().field_1350) >> 5);
                if (this.announcedActive.add(id)) {
                    ModuleChat.send(this, "ACTIVE base: Activity Tracker flags the base area at " + (int) a.center().field_1352 + " " + (int) a.minY + " " + (int) a.center().field_1350 + " (" + a.blocks + " blocks)");
                }
            }
        }
    }

    /** Chunks Activity Tracker would ping for. */
    private static it.unimi.dsi.fastutil.longs.LongSet activityFlagged() {
        return net.anubis.client.module.ModuleRegistry.get(ActivityTrackerModule.class) instanceof ActivityTrackerModule m && m.isEnabled() ? m.sure() : null;
    }

    /** How likely this is a base; "Min Blocks" is 52 %, twice as many are 77 %. */
    private int percent(Area a) {
        return PingLevel.percent(a.blocks(), this.minBlocks.get());
    }

    boolean showReasons() {
        return this.reasons.get();
    }

    int minBlocks() {
        return this.minBlocks.getInt();
    }

    it.unimi.dsi.fastutil.longs.LongSet chunks() {
        return this.covered;
    }

    Area areaAt(long chunkKey) {
        return this.byChunk.get(chunkKey);
    }

    boolean isActive(Area a) {
        return this.active.contains(a);
    }

    private boolean nearStructure(long chunkKey) {
        int cx = class_1923.method_8325(chunkKey), cz = class_1923.method_8332(chunkKey);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (this.structureChunks.contains(class_1923.method_8331(cx + dx, cz + dz))) return true;
        }
        return false;
    }

    private static long cellKey(long packed, int cell, int ox, int oy, int oz) {
        long x = Math.floorDiv(class_2338.method_10061(packed), cell) + ox;
        long y = Math.floorDiv(class_2338.method_10071(packed), cell) + oy;
        long z = Math.floorDiv(class_2338.method_10083(packed), cell) + oz;
        return (x & 0x1FFFFF) << 42 | (y & 0x1FFFFF) << 21 | (z & 0x1FFFFF);
    }

    private static int find(int[] p, int a) {
        while (p[a] != a) {
            p[a] = p[p[a]];
            a = p[a];
        }
        return a;
    }

    private static void union(int[] p, int a, int b) {
        int ra = find(p, a), rb = find(p, b);
        if (ra != rb) p[ra] = rb;
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        List<Area> list = this.areas;
        if (list.isEmpty() || class_310.method_1551().field_1687 == null) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        int c = this.color.argb() | 0xFF000000;
        int hot = this.activeColor.argb() | 0xFF000000;
        java.util.Set<Area> act = this.active;
        for (Area a : list) {
            boolean on = act.contains(a);
            lines.box(new class_238(a.minX, a.minY, a.minZ, a.maxX, a.maxY, a.maxZ), on ? hot : c, on ? 3.0f : 2.0f);
        }
    }

    @EventHandler
    public void onRender2D(Render2DEvent event) {
        List<Area> list = this.areas;
        if (!this.labels.get() || list.isEmpty()) {
            return;
        }
        class_310 mc = class_310.method_1551();
        class_243 eye = Markers.eye(mc);
        if (eye == null) {
            return;
        }
        int c = this.color.argb() | 0xFF000000;
        int hot = this.activeColor.argb() | 0xFF000000;
        java.util.Set<Area> act = this.active;
        for (int i = Math.min(list.size(), 6) - 1; i >= 0; i--) {
            Area a = list.get(i);
            class_243 at = a.center();
            boolean on = act.contains(a);
            Markers.draw(event.graphics, mc, eye, at, on ? "BASE \u00b7 ACTIVE" : "BASE", a.blocks + " blocks", a.summary + "  " + Markers.distance(at.method_1022(eye)), on ? hot : c, this.scale.get());
        }
    }
}
