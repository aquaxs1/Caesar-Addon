package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.IdentityHashMap;
import java.util.Map;
import net.anubis.client.event.EventPriority;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.HudPanel;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.impl.render.BetterSusChunkModule;
import net.anubis.client.module.impl.render.ChunkScannerModule;
import net.anubis.client.module.impl.render.SusChunkFinderModule;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.Setting;
import net.minecraft.class_1923;
import net.minecraft.class_243;
import net.minecraft.class_2818;
import net.minecraft.class_310;
import net.minecraft.class_408;
import net.minecraft.class_638;

/**
 * "Show Reasons" option of Activity Tracker, Sus Chunk Finder, Better Sus Chunk and Chunk Scanner. install()
 * adds the option to each of those modules; look at a chunk one of them marked (with the option on) and a card
 * lists what made it flag the chunk. It only reads what the modules already found and never changes their state
 * or what they send. The card is drawn through {@link DiscordLinkModule}, because the HUD only draws overlays of
 * registered modules.
 */
public final class FlagReasons {
    private static final String[] SUS_KINDS = {"amethyst", "kelp", "cave vines", "vines", "bamboo", "cocoa", "bee nest"};
    private static final String[] BETTER_KINDS = {"kelp", "cave vines", "weeping vines", "bamboo", "sugar cane", "cactus", "cocoa", "berry bush", "nether wart", "crops", "melon/pumpkin stem", "amethyst", "vines", "leaves", "grass/dirt", "mangrove propagule", "eyeblossom", "snow", "ice"};
    private static final int MAX_LINES = 14;
    private static final int MAX_BETTER_SOURCES = 12;

    static final String OPTION_ID = "show-reasons";
    private static final FlagReasons INSTANCE = new FlagReasons();
    private static boolean installed;

    /** The "Show Reasons" option of each module it was added to. */
    private final Map<ClientModule, BooleanSetting> options = new IdentityHashMap<>();
    // card position/size; kept with Activity Tracker's settings (hidden) so it is saved with the config
    private final NumberSetting boxX = HudPanel.coordinate("Reasons Box X");
    private final NumberSetting boxY = HudPanel.coordinate("Reasons Box Y");
    private final NumberSetting boxScale = new NumberSetting("Reasons Box Scale", 1.0f, 0.5f, 2.0f).step(0.05f);
    private final NumberSetting boxOpacity = HudPanel.opacitySetting();
    private final HudPanel panel = new HudPanel(this.boxX, this.boxY, this.boxScale, this.boxOpacity);
    private boolean boxAttached;

    /** What the box shows, rebuilt a few times a second on the client thread. */
    private volatile Shown current;
    private int ticks;
    private class_638 lastLevel;

    // Better Sus Chunk only stores a total weight per chunk; a private copy of it rescans the source chunks one
    // evidence kind at a time so the box can say which kinds they were.
    private BetterSusChunkModule probe;
    private boolean probeBroken;
    private final Long2ObjectOpenHashMap<int[]> betterKinds = new Long2ObjectOpenHashMap<>();
    private final Long2IntOpenHashMap betterKindsAt = new Long2IntOpenHashMap();
    private final LongArrayFIFOQueue betterQueue = new LongArrayFIFOQueue();
    private final LongOpenHashSet betterQueued = new LongOpenHashSet();

    private FlagReasons() {
    }

    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        try {
            INSTANCE.attach(); // before the saved settings are read, otherwise the options would start with their default each time
        } catch (Throwable t) {
            System.out.println("[Caesar] Show Reasons: options come later: " + t);
        }
        TickEvent.TYPE.listen(FlagReasons.class, Stage.POST, EventPriority.NORMAL, INSTANCE::onTick);
        FindLog.INSTANCE.install();
    }

    /** Adds the option to the modules that are registered by now (Anubis' own ones may come after the addon). */
    private void attach() {
        this.option(ModuleRegistry.get(ActivityTrackerModule.class));
        this.option(ModuleRegistry.get(SusChunkFinderModule.class));
        this.option(ModuleRegistry.get(BetterSusChunkModule.class));
        this.option(ModuleRegistry.get(ChunkScannerModule.class));
        this.pingOption(ModuleRegistry.get(SusChunkFinderModule.class));
        this.pingOption(ModuleRegistry.get(ChunkScannerModule.class));
        if (!this.boxAttached && ModuleRegistry.get(ActivityTrackerModule.class) instanceof ActivityTrackerModule at) {
            this.boxAttached = true;
            try {
                hidden(at, "reasons-box-x", this.boxX);
                hidden(at, "reasons-box-y", this.boxY);
                hidden(at, "reasons-box-scale", this.boxScale);
                hidden(at, "reasons-box-opacity", this.boxOpacity);
            } catch (Throwable t) {
                System.out.println("[Caesar] Show Reasons: box settings not saved: " + t);
            }
        }
    }

    private static void hidden(ClientModule m, String id, Setting s) {
        if (!has(m, id)) {
            m.addSetting(id, s.visibleWhen(() -> false));
        }
    }

    private static boolean has(ClientModule m, String id) {
        for (Setting s : m.settings()) {
            if (id.equals(s.id())) {
                return true;
            }
        }
        return false;
    }

    private void option(ClientModule m) {
        if (m == null || this.options.containsKey(m)) {
            return;
        }
        BooleanSetting show = null;
        for (Setting s : m.settings()) {
            if (OPTION_ID.equals(s.id()) && s instanceof BooleanSetting b) {
                show = b;
            }
        }
        try {
            if (show == null) {
                show = m.addSetting(OPTION_ID, new BooleanSetting("Show Reasons", true));
            }
        } catch (Throwable t) {
            System.out.println("[Caesar] Show Reasons: could not add the option to " + m.name() + ": " + t);
            show = new BooleanSetting("Show Reasons", true);
        }
        this.options.put(m, show);
    }

    // ---- "Ping & Tracer From %" for the client's own finders, applied by TracerLevelMixin ------------------------

    private final Map<ClientModule, NumberSetting> pings = new IdentityHashMap<>();
    /** Chunks of the client's own finders that are likely enough for a tracer. */
    private final Map<ClientModule, LongOpenHashSet> sure = new IdentityHashMap<>();

    private void pingOption(ClientModule m) {
        if (m == null || this.pings.containsKey(m)) {
            return;
        }
        NumberSetting level = null;
        for (Setting s : m.settings()) {
            if (PingLevel.ID.equals(s.id()) && s instanceof NumberSetting n) {
                level = n;
            }
        }
        try {
            this.pings.put(m, level == null ? m.addSetting(PingLevel.ID, PingLevel.setting()) : level);
        } catch (Throwable t) {
            System.out.println("[Caesar] Ping level: could not add the option to " + m.name() + ": " + t);
            this.pings.put(m, PingLevel.setting());
        }
    }

    private void sortOut(ClientModule m, LongSet chunks, java.util.function.LongToIntFunction percent) {
        NumberSetting level = this.pings.get(m);
        if (level == null) {
            return;
        }
        LongOpenHashSet out = new LongOpenHashSet();
        for (long key : chunks) {
            if (percent.applyAsInt(key) >= level.getInt()) {
                out.add(key);
            }
        }
        this.sure.put(m, out);
    }

    /** The chunks out of this set that get a tracer. */
    public static LongSet traced(Object module, LongSet chunks) {
        LongOpenHashSet sure = INSTANCE.sure.get(module);
        if (sure == null || chunks.isEmpty()) {
            return INSTANCE.pings.containsKey(module) ? LongSet.of() : chunks;
        }
        LongOpenHashSet out = new LongOpenHashSet();
        for (long key : chunks) {
            if (sure.contains(key)) {
                out.add(key);
            }
        }
        return out;
    }

    /** Whether Chunk Scanner may ping for these new finds. */
    public static boolean pings(Object module, List<?> finds) {
        NumberSetting level = INSTANCE.pings.get(module);
        if (level == null) {
            return true;
        }
        for (Object find : finds) {
            if (shaftPct((int) call(find, "height", 0)) >= level.getInt()) {
                return true;
            }
        }
        return false;
    }

    private boolean on(ClientModule m, boolean display) {
        return display ? this.wants(m) : m != null && m.isEnabled();
    }

    private boolean wants(ClientModule m) {
        BooleanSetting b = m == null ? null : this.options.get(m);
        return b != null && b.get() && m.isEnabled();
    }

    private void clearBetter() {
        this.betterKinds.clear();
        this.betterKindsAt.clear();
        this.betterQueue.clear();
        this.betterQueued.clear();
    }

    /** One module's part of the card: its name, how likely it alone makes a base (0-100), and why. */
    record Section(String title, int pct, List<String[]> lines) {
    }

    /** Chance from several modules together: 1 - (1-p1)(1-p2)... */
    static int combined(List<Section> sections) {
        double miss = 1.0;
        for (Section s : sections) {
            miss *= 1.0 - s.pct() / 100.0;
        }
        return (int) Math.max(1, Math.min(99, Math.round((1.0 - miss) * 100.0)));
    }

    /** A flagged chunk sits at its alert score, so it starts at ~52 %; the further above, the closer to 95 %. */
    private static int pct(double value, double threshold) {
        return threshold <= 0.0 ? PingLevel.percent(1.0, 1.0) : PingLevel.percent(Math.max(value, threshold), threshold);
    }

    /** Chunk Scanner has no alert score to compare with: a 5 high shaft is ~45 %, 12+ high ~75 %. */
    private static int shaftPct(int height) {
        return (int) Math.max(20, Math.min(90, Math.round((1.0 - Math.exp(-Math.max(1, height) / 8.0)) * 100.0)));
    }

    private record Shown(long key, List<Section> sections) {
    }

    private void onTick(TickEvent event) {
        if (this.options.size() < 4 || !this.boxAttached) {
            this.attach();
        }
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        if (level == null || mc.field_1724 == null) {
            this.current = null;
            this.lastLevel = null;
            return;
        }
        if (level != this.lastLevel) {
            this.lastLevel = level;
            this.clearBetter();
        }
        this.ticks++;
        this.workBetterQueue(level);
        if (this.ticks % 20 == 0) {
            if (ModuleRegistry.get(SusChunkFinderModule.class) instanceof SusChunkFinderModule m && m.isEnabled()) {
                this.sortOut(m, m.flaggedChunks(), key -> pct(susHeat(m, key), setting(m, "packet-sensitivity")));
            }
            if (ModuleRegistry.get(ChunkScannerModule.class) instanceof ChunkScannerModule m && m.isEnabled() && read(ChunkScannerModule.class, "shown", m) instanceof LongSet shown) {
                this.sortOut(m, shown, key -> shaftPct(tallestShaft(m, key)));
            }
            FindLog.INSTANCE.scan(this, mc, level);
        }
        if (this.ticks % 4 != 0) {
            return;
        }
        if (mc.field_1755 != null && !(mc.field_1755 instanceof class_408)) {
            this.current = null;
            return;
        }
        class_243 eye = Markers.eye(mc);
        if (eye == null) {
            this.current = null;
            return;
        }
        Probes probes = new Probes();
        long key = this.lookedAt(mc, eye, probes);
        if (key == Long.MIN_VALUE) {
            this.current = null;
            return;
        }
        List<Section> sections = this.evaluate(probes, level, key);
        this.current = sections.isEmpty() ? null : new Shown(key, sections);
    }

    /** The modules that are on (and wanted here), with the chunk sets they currently draw. */
    final class Probes {
        BaseFinderModule base;
        BaseOutlineModule outline;
        SoundFinderModule sounds;
        LightFinderModule light;
        BaseRadarModule radar;
        ActivityTrackerModule activity;
        SusChunkFinderModule sus;
        BetterSusChunkModule better;
        ChunkScannerModule scanner;
        LongSet scannerShown = LongSet.of();

        Probes() {
            this(true);
        }

        /** display: only modules whose "Show Reasons" is on; otherwise every module that is on (for the find list). */
        Probes(boolean display) {
            if (ModuleRegistry.get(BaseFinderModule.class) instanceof BaseFinderModule m && m.isEnabled()) {
                this.base = m;
            }
            if (ModuleRegistry.get(BaseOutlineModule.class) instanceof BaseOutlineModule m && m.isEnabled() && (!display || m.showReasons())) {
                this.outline = m;
            }
            if (ModuleRegistry.get(SoundFinderModule.class) instanceof SoundFinderModule m && m.isEnabled() && (!display || m.showReasons())) {
                this.sounds = m;
            }
            if (ModuleRegistry.get(LightFinderModule.class) instanceof LightFinderModule m && m.isEnabled() && (!display || m.showReasons())) {
                this.light = m;
            }
            if (ModuleRegistry.get(BaseRadarModule.class) instanceof BaseRadarModule m && m.isEnabled() && (!display || m.showReasons())) {
                this.radar = m;
            }
            if (ModuleRegistry.get(ActivityTrackerModule.class) instanceof ActivityTrackerModule m && on(m, display)) {
                this.activity = m;
            }
            if (ModuleRegistry.get(SusChunkFinderModule.class) instanceof SusChunkFinderModule m && on(m, display)) {
                this.sus = m;
            }
            if (ModuleRegistry.get(BetterSusChunkModule.class) instanceof BetterSusChunkModule m && on(m, display)) {
                this.better = m;
            }
            if (ModuleRegistry.get(ChunkScannerModule.class) instanceof ChunkScannerModule m && on(m, display)) {
                Object shown = read(ChunkScannerModule.class, "shown", m);
                if (shown instanceof LongSet set) {
                    this.scanner = m;
                    this.scannerShown = set;
                }
            }
        }

        /** Every chunk each module flags right now, by module name (for the find list). */
        Map<String, LongSet> flaggedSets() {
            Map<String, LongSet> out = new java.util.LinkedHashMap<>();
            if (this.activity != null) {
                out.put("Activity Tracker", this.activity.flagged());
            }
            if (this.sus != null) {
                out.put("Sus Chunk Finder", this.sus.flaggedChunks());
            }
            if (this.better != null) {
                out.put("Better Sus Chunk", this.better.flaggedChunks());
            }
            if (this.scanner != null) {
                out.put("Chunk Scanner", this.scannerShown);
            }
            if (this.base != null && read(BaseFinderModule.class, "flagged", this.base) instanceof Long2ObjectOpenHashMap<?> m) {
                out.put("Base Finder", m.keySet());
            }
            if (this.outline != null) {
                out.put("Base Outline", this.outline.chunks());
            }
            if (this.sounds != null) {
                out.put("Sound Finder", this.sounds.chunks());
            }
            if (this.light != null) {
                out.put("Light Finder", this.light.chunks());
            }
            if (this.radar != null) {
                out.put("Base Radar", this.radar.chunks());
            }
            return out;
        }

        boolean any() {
            return this.activity != null || this.sus != null || this.better != null || this.scanner != null || this.outline != null || this.sounds != null || this.light != null || this.radar != null;
        }

        boolean flags(long key) {
            return this.activity != null && this.activity.shown().contains(key)
                || this.sus != null && this.sus.flaggedChunks().contains(key)
                || this.better != null && this.better.flaggedChunks().contains(key)
                || this.scanner != null && this.scannerShown.contains(key)
                || this.outline != null && this.outline.chunks().contains(key)
                || this.sounds != null && this.sounds.spotIn(key) != null
                || this.light != null && this.light.placeIn(key) != null
                || this.radar != null && this.radar.findIn(key) != null;
        }
    }

    /** The chunk itself if the set has it, else the first flagged neighbour (bases span chunks), else MIN_VALUE. */
    private static long near(LongSet set, long key) {
        if (set == null) {
            return Long.MIN_VALUE;
        }
        if (set.contains(key)) {
            return key;
        }
        int cx = class_1923.method_8325(key), cz = class_1923.method_8332(key);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long k = class_1923.method_8331(cx + dx, cz + dz);
                if (set.contains(k)) {
                    return k;
                }
            }
        }
        return Long.MIN_VALUE;
    }

    /** Every module that flags this chunk or a neighbour, with its reasons and its own chance. */
    List<Section> evaluate(Probes probes, class_638 level, long key) {
        List<Section> sections = new ArrayList<>();
        Map<String, LongSet> sets = probes.flaggedSets();
        long k;
        if (probes.activity != null && (k = near(sets.get("Activity Tracker"), key)) != Long.MIN_VALUE) {
            List<String[]> lines = explainActivity(probes.activity, k);
            if (lines != null) {
                sections.add(new Section("Activity Tracker", probes.activity.percent(k), lines));
            }
        }
        if (probes.sus != null && (k = near(sets.get("Sus Chunk Finder"), key)) != Long.MIN_VALUE) {
            List<String[]> lines = this.explainSus(probes.sus, k);
            sections.add(new Section("Sus Chunk Finder", pct(susHeat(probes.sus, k), setting(probes.sus, "packet-sensitivity")), lines));
        }
        if (probes.better != null && (k = near(sets.get("Better Sus Chunk"), key)) != Long.MIN_VALUE) {
            List<String[]> lines = this.explainBetter(probes.better, level, k);
            int support = lines.isEmpty() || !lines.get(0)[0].startsWith("Support ") ? 0 : parseLead(lines.get(0)[0].substring(8));
            sections.add(new Section("Better Sus Chunk", pct(support, setting(probes.better, "min-flag")), lines));
        }
        if (probes.scanner != null && (k = near(sets.get("Chunk Scanner"), key)) != Long.MIN_VALUE) {
            List<String[]> lines = this.explainScanner(probes.scanner, k);
            sections.add(new Section("Chunk Scanner", shaftPct(tallestShaft(probes.scanner, k)), lines));
        }
        if (probes.outline != null && (k = near(sets.get("Base Outline"), key)) != Long.MIN_VALUE) {
            BaseOutlineModule.Area a = probes.outline.areaAt(k);
            if (a != null) {
                List<String[]> lines = new ArrayList<>();
                lines.add(new String[]{a.blocks() + " base blocks close together", ""});
                lines.add(new String[]{a.summary(), ""});
                if (probes.outline.isActive(a)) {
                    lines.add(new String[]{"ACTIVE: Activity Tracker flags it too", ""});
                }
                sections.add(new Section("Base Outline", pct(a.blocks(), probes.outline.minBlocks()), lines));
            }
        }
        if (probes.sounds != null && (k = near(sets.get("Sound Finder"), key)) != Long.MIN_VALUE) {
            SoundFinderModule.Spot s = probes.sounds.spotIn(k);
            if (s != null) {
                List<String[]> lines = new ArrayList<>();
                for (String part : s.parts()) {
                    lines.add(new String[]{"heard " + part, ""});
                }
                sections.add(new Section("Sound Finder", pct(s.score, SoundFinderModule.findScore()), lines));
            }
        }
        if (probes.light != null && (k = near(sets.get("Light Finder"), key)) != Long.MIN_VALUE) {
            LightFinderModule.Place p = probes.light.placeIn(k);
            if (p != null) {
                List<String[]> lines = new ArrayList<>();
                lines.add(new String[]{p.summary() + " below Y 0", ""});
                sections.add(new Section("Light Finder", pct(p.score(), LightFinderModule.findScore()), lines));
            }
        }
        if (probes.radar != null && (k = near(sets.get("Base Radar"), key)) != Long.MIN_VALUE) {
            RadarCore.Find f = probes.radar.findIn(k);
            if (f != null) {
                List<String[]> lines = new ArrayList<>();
                for (String why : BaseRadarModule.why(f)) {
                    lines.add(new String[]{why, ""});
                }
                sections.add(new Section("Base Radar", f.percent(), lines));
            }
        }
        // Base Finder has its own box; it only joins here so the chance covers everything that agrees on the spot
        if (probes.base != null && !sections.isEmpty() && (k = near(sets.get("Base Finder"), key)) != Long.MIN_VALUE) {
            Section b = explainBase(probes.base, k);
            if (b != null) {
                sections.add(b);
            }
        }
        return sections;
    }

    private static int parseLead(String text) {
        int end = 0;
        while (end < text.length() && Character.isDigit(text.charAt(end))) {
            end++;
        }
        return end == 0 ? 0 : Integer.parseInt(text.substring(0, end));
    }

    static Section explainBase(BaseFinderModule m, long key) {
        if (!(read(BaseFinderModule.class, "flagged", m) instanceof Long2ObjectOpenHashMap<?> map)) {
            return null;
        }
        Object find = map.get(key);
        if (find == null) {
            return null;
        }
        float score = read(find.getClass(), "score", find) instanceof Float f ? f : 0.0f;
        List<String[]> lines = new ArrayList<>();
        if (read(find.getClass(), "why", find) instanceof Map<?, ?> why) {
            List<Map.Entry<?, ?>> list = new ArrayList<>(why.entrySet());
            list.sort((a, b) -> Float.compare((Float) b.getValue(), (Float) a.getValue()));
            for (int i = 0; i < Math.min(3, list.size()); i++) {
                float pts = (Float) list.get(i).getValue();
                lines.add(new String[]{String.valueOf(list.get(i).getKey()), pts >= 1.0f ? "+" + Math.round(pts) : ""});
            }
        }
        // same formula as Base Finder's own percentage
        double p = 1.0 - Math.exp(-score / (setting(m, "alert-score") * 1.35));
        return new Section("Base Finder", (int) Math.max(1, Math.min(99, Math.round(p * 100.0))), lines);
    }

    /** The first flagged chunk along the crosshair (its whole column counts), or Long.MIN_VALUE. */
    private long lookedAt(class_310 mc, class_243 eye, Probes probes) {
        if (!probes.any()) {
            return Long.MIN_VALUE;
        }
        class_243 dir = mc.field_1724.method_5828(1.0f);
        double hx = dir.method_10216(), hz = dir.method_10215();
        double len = Math.sqrt(hx * hx + hz * hz);
        long here = class_1923.method_8331((int) Math.floor(eye.method_10216()) >> 4, (int) Math.floor(eye.method_10215()) >> 4);
        if (len < 1.0e-4) {
            return probes.flags(here) ? here : Long.MIN_VALUE;
        }
        hx /= len;
        hz /= len;
        long last = Long.MIN_VALUE;
        for (double d = 0.0; d <= 384.0; d += 2.0) {
            long key = class_1923.method_8331((int) Math.floor(eye.method_10216() + hx * d) >> 4, (int) Math.floor(eye.method_10215() + hz * d) >> 4);
            if (key == last) {
                continue;
            }
            last = key;
            if (probes.flags(key)) {
                return key;
            }
        }
        return Long.MIN_VALUE;
    }

    // ---- Activity Tracker -------------------------------------------------------------------------------

    private static List<String[]> explainActivity(ActivityTrackerModule m, long key) {
        ActivityTrackerModule.Spot spot = m.spotIn(key);
        if (spot == null) {
            return null;
        }
        List<String[]> out = new ArrayList<>();
        out.add(new String[]{"Score " + Math.round(spot.score) + " / " + m.alertScore() + " at " + spot.x() + " " + spot.y() + " " + spot.z(), ""});
        out.addAll(spot.parts());
        return out;
    }

    // ---- Sus Chunk Finder -------------------------------------------------------------------------------

    /** How much grew in and around a chunk, over all plants that nothing speaks against. */
    private static int susHeat(SusChunkFinderModule m, long key) {
        int total = 0;
        if (read(SusChunkFinderModule.class, "heat", m) instanceof Long2IntOpenHashMap[] heat && read(SusChunkFinderModule.class, "vetoes", m) instanceof Long2IntOpenHashMap[] vetoes) {
            for (int k = 0; k < heat.length && k < SUS_KINDS.length && k < vetoes.length; k++) {
                total += vetoes[k].containsKey(key) ? 0 : heat[k].get(key);
            }
        }
        return total;
    }

    private List<String[]> explainSus(SusChunkFinderModule m, long key) {
        List<String[]> out = new ArrayList<>();
        Long2IntOpenHashMap[] heat = (Long2IntOpenHashMap[]) read(SusChunkFinderModule.class, "heat", m);
        Long2IntOpenHashMap[] vetoes = (Long2IntOpenHashMap[]) read(SusChunkFinderModule.class, "vetoes", m);
        int total = 0;
        if (heat != null && vetoes != null) {
            List<String[]> kinds = new ArrayList<>();
            for (int k = 0; k < heat.length && k < SUS_KINDS.length; k++) {
                if (vetoes[k].containsKey(key)) {
                    continue;
                }
                int v = heat[k].get(key);
                if (v > 0) {
                    total += v;
                    kinds.add(new String[]{k == 0 ? "hidden amethyst" : "fully grown " + SUS_KINDS[k], "+" + v});
                }
            }
            kinds.sort((a, b) -> Integer.parseInt(b[1].substring(1)) - Integer.parseInt(a[1].substring(1)));
            out.add(new String[]{"Heat " + total + " (Sensitivity " + setting(m, "packet-sensitivity", "sensitivity") + ")", ""});
            out.addAll(kinds);
        }
        // what was actually seen in and around the chunk
        int radius = Math.max(0, Math.round(setting(m, "spread-radius")));
        @SuppressWarnings("unchecked")
        Long2ObjectOpenHashMap<int[]> grown = (Long2ObjectOpenHashMap<int[]>) read(SusChunkFinderModule.class, "chunkGrown", m);
        Long2IntOpenHashMap ungrown = (Long2IntOpenHashMap) read(SusChunkFinderModule.class, "chunkUngrown", m);
        LongOpenHashSet geodes = (LongOpenHashSet) read(SusChunkFinderModule.class, "geodeChunks", m);
        Long2IntOpenHashMap lightClusters = (Long2IntOpenHashMap) read(SusChunkFinderModule.class, "bestLightClusters", m);
        Long2IntOpenHashMap lightBuds = (Long2IntOpenHashMap) read(SusChunkFinderModule.class, "bestLightBuds", m);
        int[] seen = new int[SUS_KINDS.length];
        int natural = 0, geodeChunks = 0, clusters = 0, buds = 0;
        int cx = class_1923.method_8325(key), cz = class_1923.method_8332(key);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                long k = class_1923.method_8331(cx + dx, cz + dz);
                int[] g = grown == null ? null : grown.get(k);
                if (g != null) {
                    for (int i = 0; i < g.length && i < seen.length; i++) {
                        seen[i] += g[i];
                    }
                }
                if (ungrown != null) {
                    natural += ungrown.get(k);
                }
                if (geodes != null && geodes.contains(k)) {
                    geodeChunks++;
                }
                if (lightClusters != null) {
                    clusters = Math.max(clusters, lightClusters.get(k));
                }
                if (lightBuds != null) {
                    buds = Math.max(buds, lightBuds.get(k));
                }
            }
        }
        String area = radius == 0 ? "in this chunk" : "within " + radius + " chunks";
        for (int i = 1; i < seen.length; i++) {
            if (seen[i] > 0) {
                out.add(new String[]{seen[i] + "x fully grown " + SUS_KINDS[i] + " " + area, ""});
            }
        }
        if (seen[0] > 0) {
            out.add(new String[]{seen[0] + "x grown amethyst " + area, ""});
        }
        if (clusters > 0 || buds > 0) {
            out.add(new String[]{"amethyst lit by the server: " + clusters + " clusters, " + buds + " buds", ""});
        }
        if (geodeChunks > 0) {
            out.add(new String[]{geodeChunks + " geode chunk" + (geodeChunks == 1 ? "" : "s") + " " + area, ""});
        }
        if (natural > 0) {
            out.add(new String[]{natural + "x not grown (natural) " + area, ""});
        }
        if (out.isEmpty()) {
            out.add(new String[]{"growth heat peak", ""});
        }
        return out;
    }

    // ---- Better Sus Chunk -------------------------------------------------------------------------------

    private List<String[]> explainBetter(BetterSusChunkModule m, class_638 level, long key) {
        List<String[]> out = new ArrayList<>();
        Object lock = read(BetterSusChunkModule.class, "lock", m);
        Long2IntOpenHashMap support = (Long2IntOpenHashMap) read(BetterSusChunkModule.class, "support", m);
        @SuppressWarnings("unchecked")
        Long2ObjectOpenHashMap<Object> records = (Long2ObjectOpenHashMap<Object>) read(BetterSusChunkModule.class, "records", m);
        int cx = class_1923.method_8325(key), cz = class_1923.method_8332(key);
        int supportHere = 0;
        List<long[]> sources = new ArrayList<>(); // {chunk, weight, hole}
        if (lock != null && records != null) {
            synchronized (lock) {
                supportHere = support == null ? 0 : support.get(key);
                for (var e : records.long2ObjectEntrySet()) {
                    Object r = e.getValue();
                    int radius = (int) call(r, "radius", 0);
                    int weight = (int) call(r, "weight", 0);
                    boolean clears = (boolean) call(r, "clears", false);
                    if (weight <= 0 || clears) {
                        continue;
                    }
                    long k = e.getLongKey();
                    if (Math.abs(class_1923.method_8325(k) - cx) <= radius && Math.abs(class_1923.method_8332(k) - cz) <= radius) {
                        sources.add(new long[]{k, weight, (boolean) call(r, "hole", false) ? 1 : 0});
                    }
                }
            }
        }
        out.add(new String[]{"Support " + supportHere + " (Sensitivity " + Math.round(setting(m, "min-flag")) + ")", ""});
        sources.sort((a, b) -> Long.compare(b[1], a[1]));
        int[] kinds = new int[BETTER_KINDS.length];
        boolean waiting = false;
        int holes = 0;
        for (int i = 0; i < sources.size(); i++) {
            long[] s = sources.get(i);
            if (s[2] != 0) {
                holes++;
            }
            if (i >= MAX_BETTER_SOURCES) {
                continue;
            }
            int[] k = this.betterKinds.get(s[0]);
            if (k == null || this.ticks - this.betterKindsAt.get(s[0]) > 200) {
                this.queueBetter(s[0]);
                if (k == null) {
                    waiting = true;
                    continue;
                }
            }
            for (int j = 0; j < kinds.length && j < k.length; j++) {
                kinds[j] += k[j];
            }
        }
        List<String[]> kindLines = new ArrayList<>();
        for (int j = 0; j < kinds.length; j++) {
            if (kinds[j] > 0) {
                kindLines.add(new String[]{"grown/changed " + BETTER_KINDS[j], "+" + kinds[j]});
            }
        }
        kindLines.sort((a, b) -> Integer.parseInt(b[1].substring(1)) - Integer.parseInt(a[1].substring(1)));
        out.addAll(kindLines);
        out.add(new String[]{sources.size() + " chunk" + (sources.size() == 1 ? "" : "s") + " with evidence reach this one", ""});
        if (holes > 0) {
            out.add(new String[]{holes + " of them next to a dug hole/shaft", ""});
        }
        if (waiting && !this.probeBroken) {
            out.add(new String[]{"checking evidence kinds...", ""});
        }
        return out;
    }

    private void queueBetter(long chunk) {
        if (this.betterQueued.add(chunk)) {
            this.betterQueue.enqueue(chunk);
        }
    }

    /** Rescans one source chunk per tick with the private Better Sus copy, once per evidence kind. */
    private void workBetterQueue(class_638 level) {
        if (this.betterQueue.isEmpty() || this.probeBroken) {
            return;
        }
        long chunk = this.betterQueue.dequeueLong();
        this.betterQueued.remove(chunk);
        try {
            BetterSusChunkModule live = ModuleRegistry.get(BetterSusChunkModule.class);
            if (live == null) {
                return;
            }
            if (this.probe == null) {
                this.probe = new BetterSusChunkModule();
                if (scanMethod == null) {
                    scanMethod = BetterSusChunkModule.class.getDeclaredMethod("scanChunk", class_638.class, long.class, class_2818.class);
                    scanMethod.setAccessible(true);
                    countedField = BetterSusChunkModule.class.getDeclaredField("counted");
                    countedField.setAccessible(true);
                    kelpField = BetterSusChunkModule.class.getDeclaredField("kelpChunks");
                    kelpField.setAccessible(true);
                }
            }
            // same settings as the real module (hole filter and so on)
            List<Setting> mine = this.probe.settings(), theirs = live.settings();
            for (int i = 0; i < mine.size() && i < theirs.size(); i++) {
                if (mine.get(i) instanceof BooleanSetting a && theirs.get(i) instanceof BooleanSetting b && a.get() != b.get()) {
                    a.set(b.get());
                } else if (mine.get(i) instanceof NumberSetting a && theirs.get(i) instanceof NumberSetting b && a.get() != b.get()) {
                    a.set(b.get());
                }
            }
            @SuppressWarnings("unchecked")
            Set<Long> kelpMine = (Set<Long>) kelpField.get(this.probe);
            @SuppressWarnings("unchecked")
            Set<Long> kelpLive = (Set<Long>) kelpField.get(live);
            kelpMine.clear();
            kelpMine.addAll(kelpLive);
            boolean[] liveCounted = (boolean[]) countedField.get(live);
            int cx = class_1923.method_8325(chunk), cz = class_1923.method_8332(chunk);
            if (!level.method_8393(cx, cz)) {
                return;
            }
            class_2818 c = level.method_8497(cx, cz);
            int[] result = new int[BETTER_KINDS.length];
            for (int k = 0; k < result.length; k++) {
                if (liveCounted != null && (k >= liveCounted.length || !liveCounted[k])) {
                    continue;
                }
                boolean[] only = new boolean[liveCounted == null ? BETTER_KINDS.length : liveCounted.length];
                only[k] = true;
                countedField.set(this.probe, only);
                Object source = scanMethod.invoke(this.probe, level, chunk, c);
                if (source != null) {
                    result[k] = (int) call(source, "weight", 0);
                }
            }
            this.betterKinds.put(chunk, result);
            this.betterKindsAt.put(chunk, this.ticks);
            if (this.betterKinds.size() > 256) {
                this.betterKinds.clear();
                this.betterKindsAt.clear();
            }
        } catch (Throwable t) {
            this.probeBroken = true;
            this.probe = null;
            System.out.println("[Caesar] Show Reasons: Better Sus Chunk kinds unavailable: " + t);
        }
    }

    private static Method scanMethod;
    private static Field countedField, kelpField;

    // ---- Chunk Scanner ----------------------------------------------------------------------------------

    /** Height of the tallest filled shaft that marks this chunk. */
    private static int tallestShaft(ChunkScannerModule m, long key) {
        int most = 0, radius = Math.max(0, Math.round(setting(m, "spread-radius")));
        if (read(ChunkScannerModule.class, "flagged", m) instanceof Long2ObjectOpenHashMap<?> flagged) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    Object find = flagged.get(class_1923.method_8331(class_1923.method_8325(key) + dx, class_1923.method_8332(key) + dz));
                    most = find == null ? most : Math.max(most, (int) call(find, "height", 0));
                }
            }
        }
        return most;
    }

    private List<String[]> explainScanner(ChunkScannerModule m, long key) {
        List<String[]> out = new ArrayList<>();
        @SuppressWarnings("unchecked")
        Long2ObjectOpenHashMap<Object> flagged = (Long2ObjectOpenHashMap<Object>) read(ChunkScannerModule.class, "flagged", m);
        Long2IntOpenHashMap heat = (Long2IntOpenHashMap) read(ChunkScannerModule.class, "heat", m);
        int cx = class_1923.method_8325(key), cz = class_1923.method_8332(key);
        int radius = Math.max(0, Math.round(setting(m, "spread-radius")));
        Object best = null;
        int bestHeight = -1, finds = 0, stacks = 0;
        if (flagged != null) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    Object f = flagged.get(class_1923.method_8331(cx + dx, cz + dz));
                    if (f == null) {
                        continue;
                    }
                    int h = (int) call(f, "height", -1);
                    if (h <= 0) {
                        continue;
                    }
                    finds++;
                    long[] st = (long[]) call(f, "stacks", null);
                    stacks += st == null ? 0 : st.length;
                    if (h > bestHeight) {
                        bestHeight = h;
                        best = f;
                    }
                }
            }
        }
        if (best != null) {
            long pos = (long) call(best, "pos", 0L);
            int x = (int) (pos >> 38), y = (int) (pos << 52 >> 52), z = (int) (pos << 26 >> 38);
            out.add(new String[]{"patched shaft, " + bestHeight + " blocks tall", ""});
            out.add(new String[]{"stone/deepslate filled back in at " + x + " " + y + " " + z, ""});
            if (stacks > 0) {
                out.add(new String[]{stacks + " filled column" + (stacks == 1 ? "" : "s") + " in " + finds + " chunk" + (finds == 1 ? "" : "s"), ""});
            }
        }
        if (heat != null && heat.get(key) > 0) {
            out.add(new String[]{"Heat " + heat.get(key) + " (Sensitivity " + Math.round(setting(m, "stack-height")) + ")", ""});
        }
        if (out.isEmpty()) {
            out.add(new String[]{"patched shaft nearby", ""});
        }
        return out;
    }

    // ---- box ----------------------------------------------------------------------------------------------

    static boolean overlayEnabled() {
        return INSTANCE.current != null;
    }

    static void renderOverlay(ImDrawList dl, float screenW, float screenH) {
        INSTANCE.render(dl, screenW, screenH);
    }

    private void render(ImDrawList dl, float screenW, float screenH) {
        Shown shown = this.current;
        class_310 mc = class_310.method_1551();
        if (shown == null || mc.field_1724 == null || mc.field_1755 != null && !(mc.field_1755 instanceof class_408)) {
            return;
        }
        if (shown.sections().size() == 1 && shown.sections().get(0).title().equals("Base Radar") && ModuleRegistry.get(BaseRadarModule.class) instanceof BaseRadarModule radar && radar.tells(shown.key())) {
            return;
        }
        List<HudPanel.Line> lines = new ArrayList<>();
        int cx = class_1923.method_8325(shown.key()), cz = class_1923.method_8332(shown.key());
        class_243 eye = Markers.eye(mc);
        String dist = eye == null ? "" : Markers.distance(Math.hypot(cx * 16 + 8 - eye.method_10216(), cz * 16 + 8 - eye.method_10215()));
        lines.add(new HudPanel.Line(0, "Chunk " + cx + ", " + cz + "  (" + (cx * 16 + 8) + " " + (cz * 16 + 8) + ")", 0xFF55FFFF, dist, HudPanel.LABEL));
        int left = MAX_LINES;
        for (Section s : shown.sections()) {
            if (left <= 1) {
                break;
            }
            lines.add(new HudPanel.Line(0, s.title(), HudPanel.CAUTION, s.pct() + "%", HudPanel.VALUE));
            left--;
            for (String[] l : s.lines()) {
                if (left <= 0) {
                    break;
                }
                lines.add(new HudPanel.Line(0, "  " + l[0], HudPanel.LABEL, l[1], HudPanel.VALUE));
                left--;
            }
        }
        int all = combined(shown.sections());
        if (shown.sections().size() > 1) {
            lines.add(1, new HudPanel.Line(0, shown.sections().size() + " modules agree: " + all + "% together", HudPanel.GOOD, "", HudPanel.LABEL));
        }
        int color = all >= 80 ? 0xFF55FF55 : all >= 60 ? 0xFFFFFF55 : 0xFFFFAA00;
        float x1 = screenW * 0.5f, x2 = screenW * 0.72f, high = screenH * 0.1f;
        float top = LightFinderModule.below(x1, x2, BaseRadarModule.below(x1, x2, screenH * 0.18f, high, screenW, screenH), high, screenW, screenH);
        this.panel.card(dl, "WHY FLAGGED", all + "%", color, lines, "staff_list", screenW, screenH, 0.62f, top);
    }

    // ---- reflection helpers -------------------------------------------------------------------------------

    private static final java.util.Map<String, Field> FIELDS = new java.util.concurrent.ConcurrentHashMap<>();

    private static Object read(Class<?> owner, String name, Object target) {
        try {
            Field f = FIELDS.computeIfAbsent(owner.getName() + "#" + name, k -> {
                try {
                    Field x = owner.getDeclaredField(name);
                    x.setAccessible(true);
                    return x;
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
            return f.get(target);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object call(Object target, String name, Object fallback) {
        try {
            Method m = target.getClass().getDeclaredMethod(name);
            m.setAccessible(true);
            Object v = m.invoke(target);
            return v == null ? fallback : v;
        } catch (Throwable t) {
            return fallback;
        }
    }

    /** A module's number setting by id (first id that exists), or 0. */
    private static float setting(ClientModule m, String... ids) {
        for (String id : ids) {
            for (Setting s : m.settings()) {
                if (id.equals(s.id()) && s instanceof NumberSetting n) {
                    return n.get();
                }
            }
        }
        return 0.0f;
    }
}
