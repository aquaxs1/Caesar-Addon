/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.misc.donut;

import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongListIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.lang.invoke.CallSite;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import net.caesar.client.chat.ModuleChat;
import net.caesar.client.event.EventHandler;
import net.caesar.client.event.Stage;
import net.caesar.client.event.impl.Render3DEvent;
import net.caesar.client.event.impl.TickEvent;
import net.caesar.client.gui.hud.ChallengeToast;
import net.caesar.client.gui.render.GlintHeadRenderer;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.setting.NumberSetting;
import net.caesar.client.util.playerbypass2.SimulationSignals;
import net.caesar.client.util.render.FoglessLines;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_12179;
import net.minecraft.class_12180;
import net.minecraft.class_1923;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_5321;
import net.minecraft.class_7134;
import net.minecraft.class_746;
import net.minecraft.class_9848;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public final class PlayerBypass2Module
extends ClientModule {
    private static final float LINE_WIDTH = 2.0f;
    private static final int MARK_COLOR = -11205;
    private static final int MARK_FILL_ALPHA = 34;
    private static final int MEMORY_SECONDS = 45;
    private static final float FALLOFF = 0.3f;
    private static final float MIN_SOURCE = 0.5f;
    private static final int MAX_FOUND = 256;
    private static final int ALERT_SPACING = 4;
    private static final int PIN_SPACING = 1;
    private static final float FROZEN_NEIGHBOUR = 0.5f;
    private static final int REPORT_SOURCES = 4;
    private static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
    private final NumberSetting sensitivity = this.addSetting("sens", new NumberSetting("Sensitivity", 1.0f, 1.0f, 10.0f).step(1.0f));
    private final LongOpenHashSet peaks = new LongOpenHashSet();
    private final Map<class_5321<class_1937>, LongLinkedOpenHashSet> foundByDimension = new HashMap<class_5321<class_1937>, LongLinkedOpenHashSet>();
    private LongLinkedOpenHashSet found = new LongLinkedOpenHashSet();
    private int session = -1;
    private final LongOpenHashSet shown = new LongOpenHashSet();
    private final Long2FloatOpenHashMap field = new Long2FloatOpenHashMap();
    private final Long2FloatOpenHashMap raw = new Long2FloatOpenHashMap();
    private int ticks;

    public PlayerBypass2Module() {
        super("player-bypass-2", "Player Bypass 2", "Finds hidden players from chunks that keep ticking outside your simulation distance.", ModuleCategory.BASE_RAID);
    }

    @Override
    protected void onEnable() {
        this.foundByDimension.clear();
        this.found = new LongLinkedOpenHashSet();
        this.session = SimulationSignals.session();
        SimulationSignals.clear();
        this.configure();
        this.on(TickEvent.TYPE, Stage.POST, this::onTick);
    }

    @Override
    protected void onDisable() {
        SimulationSignals.configure(false, 0, 0, true, 30);
        this.peaks.clear();
        this.foundByDimension.clear();
        this.found = new LongLinkedOpenHashSet();
        this.shown.clear();
        this.field.clear();
        this.raw.clear();
    }

    private void configure() {
        SimulationSignals.configure(true, 0, 0, true, 45);
    }

    private static boolean netherOrEnd(class_1937 level) {
        class_5321<class_1937> dimension = level.method_27983();
        return dimension.equals(class_1937.field_25180) || dimension.equals(class_1937.field_25181) || level.method_40134().method_40225(class_7134.field_37667) || level.method_40134().method_40225(class_7134.field_37668) || !level.method_8597().comp_642();
    }

    private float threshold() {
        return 8.0f * (float)Math.pow(2.0, (5.0 - (double)this.sensitivity.get()) / 2.5);
    }

    private void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1687 == null || mc.field_1724 == null) {
            return;
        }
        if (this.session != SimulationSignals.session()) {
            this.session = SimulationSignals.session();
            this.foundByDimension.clear();
            this.peaks.clear();
            this.shown.clear();
        }
        this.found = this.foundByDimension.computeIfAbsent(mc.field_1687.method_27983(), key -> new LongLinkedOpenHashSet());
        this.configure();
        SimulationSignals.tick();
        if (PlayerBypass2Module.netherOrEnd(mc.field_1687)) {
            SimulationSignals.dropPins();
            this.shown.clear();
            return;
        }
        this.drainPins();
        if (++this.ticks % 5 != 0) {
            return;
        }
        this.collect(mc.field_1724);
        this.alert();
        this.refreshShown(mc.field_1724);
    }

    private void collect(class_746 self) {
        this.peaks.clear();
        this.field.clear();
        this.raw.clear();
        long now = SimulationSignals.now();
        int sim = SimulationSignals.simulation();
        int pcx = self.method_24515().method_10263() >> 4;
        int pcz = self.method_24515().method_10260() >> 4;
        int start = SimulationSignals.ringStart();
        int view = SimulationSignals.view();
        int side = 2 * sim + 1;
        float[] weights = new float[side * side];
        float span = (float)sim * 1.4143f + 1.0f;
        for (int dx = -sim; dx <= sim; ++dx) {
            for (int i = -sim; i <= sim; ++i) {
                weights[(dx + sim) * side + i + sim] = 1.0f - 0.3f * (float)Math.sqrt(dx * dx + i * i) / span;
            }
        }
        for (Long2ObjectMap.Entry entry : SimulationSignals.chunks().long2ObjectEntrySet()) {
            float score;
            int cz;
            long key = entry.getLongKey();
            int cx = class_1923.method_8325(key);
            int d = SimulationSignals.distance(cx, cz = class_1923.method_8332(key), pcx, pcz);
            if (d < start || d > view || (score = ((SimulationSignals.ChunkSignal)entry.getValue()).score(now)) < 0.5f) continue;
            for (int dx = -sim; dx <= sim; ++dx) {
                for (int dz = -sim; dz <= sim; ++dz) {
                    long area = class_1923.method_8331(cx + dx, cz + dz);
                    this.field.addTo(area, score * weights[(dx + sim) * side + dz + sim]);
                    this.raw.addTo(area, score);
                }
            }
        }
        Iterator dx = SimulationSignals.frozen().iterator();
        while (dx.hasNext()) {
            long l = (Long)dx.next();
            this.field.remove(l);
            this.raw.remove(l);
            int fx = class_1923.method_8325(l);
            int fz = class_1923.method_8332(l);
            for (int dx2 = -1; dx2 <= 1; ++dx2) {
                for (int dz = -1; dz <= 1; ++dz) {
                    long near = class_1923.method_8331(fx + dx2, fz + dz);
                    if (!this.field.containsKey(near)) continue;
                    this.field.put(near, this.field.get(near) * 0.5f);
                    this.raw.put(near, this.raw.get(near) * 0.5f);
                }
            }
        }
        float threshold = this.threshold();
        for (Long2FloatMap.Entry entry : this.field.long2FloatEntrySet()) {
            long key = entry.getLongKey();
            if (this.raw.get(key) < threshold || !this.isPeak(key, entry.getFloatValue(), sim)) continue;
            this.peaks.add(key);
        }
    }

    private boolean isPeak(long key, float value, int reach) {
        int cx = class_1923.method_8325(key);
        int cz = class_1923.method_8332(key);
        for (int dx = -reach; dx <= reach; ++dx) {
            for (int dz = -reach; dz <= reach; ++dz) {
                long other;
                float near;
                if (dx == 0 && dz == 0 || !((near = this.field.get(other = class_1923.method_8331(cx + dx, cz + dz))) > value) && (near != value || other >= key)) continue;
                return false;
            }
        }
        return true;
    }

    private void drainPins() {
        SimulationSignals.Pin pin;
        while ((pin = SimulationSignals.pollPin()) != null) {
            class_2338 pos = pin.pos();
            long key = class_1923.method_8331(pos.method_10263() >> 4, pos.method_10260() >> 4);
            LOGGER.info("[Player Bypass 2] {}", (Object)pin.detail());
            boolean known = false;
            LongListIterator longListIterator = this.found.iterator();
            while (longListIterator.hasNext()) {
                long old = (Long)longListIterator.next();
                if (SimulationSignals.distance(class_1923.method_8325(old), class_1923.method_8332(old), class_1923.method_8325(key), class_1923.method_8332(key)) > 1) continue;
                known = true;
                break;
            }
            if (known) continue;
            this.found.add(key);
            while (this.found.size() > 256) {
                this.found.removeFirstLong();
            }
            ModuleChat.send((ClientModule)this, pin.detail());
            ChallengeToast.addOrUpdate(GlintHeadRenderer.stack(), "Player Activity Detected", class_2561.method_43470("at " + pos.method_10263() + ", " + pos.method_10264() + ", " + pos.method_10260()), true);
        }
    }

    private void alert() {
        long now = SimulationSignals.now();
        int spacing = Math.max(4, 2 * SimulationSignals.simulation());
        LongIterator longIterator = this.peaks.iterator();
        while (longIterator.hasNext()) {
            long key = (Long)longIterator.next();
            boolean known = false;
            LongListIterator longListIterator = this.found.iterator();
            while (longListIterator.hasNext()) {
                long old = (Long)longListIterator.next();
                if (SimulationSignals.distance(class_1923.method_8325(old), class_1923.method_8332(old), class_1923.method_8325(key), class_1923.method_8332(key)) > spacing) continue;
                known = true;
                break;
            }
            if (known) continue;
            this.found.add(key);
            while (this.found.size() > 256) {
                this.found.removeFirstLong();
            }
            int x = (class_1923.method_8325(key) << 4) + 8;
            int z = (class_1923.method_8332(key) << 4) + 8;
            this.report(key, x, z, now);
            ChallengeToast.addOrUpdate(GlintHeadRenderer.stack(), "Player Activity Detected", class_2561.method_43470("at " + x + ", " + z), true);
        }
    }

    private void refreshShown(class_746 self) {
        this.shown.clear();
        int pcx = self.method_24515().method_10263() >> 4;
        int pcz = self.method_24515().method_10260() >> 4;
        int reach = SimulationSignals.view() + SimulationSignals.simulation() + 2;
        LongListIterator longListIterator = this.found.iterator();
        while (longListIterator.hasNext()) {
            long key = (Long)longListIterator.next();
            if (SimulationSignals.distance(class_1923.method_8325(key), class_1923.method_8332(key), pcx, pcz) > reach) continue;
            this.shown.add(key);
        }
    }

    /*
     * WARNING - void declaration
     */
    private void report(long found, int x, int z, long now) {
        void var12_12;
        int sim = SimulationSignals.simulation();
        int fx = class_1923.method_8325(found);
        int fz = class_1923.method_8332(found);
        ArrayList<Long2ObjectMap.Entry> sources = new ArrayList<Long2ObjectMap.Entry>();
        for (Long2ObjectMap.Entry entry : SimulationSignals.chunks().long2ObjectEntrySet()) {
            long l = entry.getLongKey();
            if (SimulationSignals.distance(class_1923.method_8325(l), class_1923.method_8332(l), fx, fz) > sim || ((SimulationSignals.ChunkSignal)entry.getValue()).score(now) < 0.5f) continue;
            sources.add(entry);
        }
        sources.sort((a, b) -> Float.compare(((SimulationSignals.ChunkSignal)b.getValue()).score(now), ((SimulationSignals.ChunkSignal)a.getValue()).score(now)));
        ArrayList<CallSite> lines = new ArrayList<CallSite>();
        lines.add((CallSite)((Object)("Found " + x + ", " + z + " from " + sources.size() + " chunks (sim " + sim + ", ring " + SimulationSignals.ringStart() + "-" + SimulationSignals.view() + ")")));
        boolean bl = false;
        while (var12_12 < Math.min(4, sources.size())) {
            SimulationSignals.ChunkSignal chunkSignal = (SimulationSignals.ChunkSignal)((Long2ObjectMap.Entry)sources.get((int)var12_12)).getValue();
            long key = ((Long2ObjectMap.Entry)sources.get((int)var12_12)).getLongKey();
            StringBuilder kinds = new StringBuilder();
            for (SimulationSignals.Kind kind : SimulationSignals.Kind.values()) {
                if (chunkSignal.count(kind) <= 0) continue;
                kinds.append(kinds.isEmpty() ? "" : ", ").append(kind.title).append(" x").append(chunkSignal.count(kind));
            }
            lines.add((CallSite)((Object)(" chunk " + ((class_1923.method_8325(key) << 4) + 8) + ", " + ((class_1923.method_8332(key) << 4) + 8) + String.format(Locale.ROOT, " score %.1f: ", Float.valueOf(chunkSignal.score(now))) + String.valueOf(kinds))));
            for (String recent : chunkSignal.recent()) {
                lines.add((CallSite)((Object)("   " + recent)));
            }
            ++var12_12;
        }
        for (String string : lines) {
            LOGGER.info("[Player Bypass 2] {}", (Object)string);
            ModuleChat.send((ClientModule)this, string);
        }
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1687 == null || mc.field_1724 == null || PlayerBypass2Module.netherOrEnd(mc.field_1687)) {
            return;
        }
        if (this.shown.isEmpty()) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        double bottom = mc.field_1687.method_31607();
        double top = mc.field_1687.method_31600() + 1;
        class_12179 fill = class_12179.method_75539(class_9848.method_61330(34, -11205));
        LongIterator longIterator = this.shown.iterator();
        while (longIterator.hasNext()) {
            long key = (Long)longIterator.next();
            double x0 = class_1923.method_8325(key) << 4;
            double z0 = class_1923.method_8332(key) << 4;
            double x1 = x0 + 16.0;
            double z1 = z0 + 16.0;
            class_12180.method_75541(new class_238(x0, bottom, z0, x1, top, z1), fill).method_75533();
            PlayerBypass2Module.column(lines, x0, z0, x1, z1, bottom, top);
        }
    }

    private static void column(FoglessLines lines, double x0, double z0, double x1, double z1, double bottom, double top) {
        double[][] corners = new double[][]{{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
        for (int i = 0; i < corners.length; ++i) {
            double[] a = corners[i];
            double[] b = corners[(i + 1) % corners.length];
            lines.line(new class_243(a[0], bottom, a[1]), new class_243(a[0], top, a[1]), -11205, 2.0f);
            lines.line(new class_243(a[0], bottom, a[1]), new class_243(b[0], bottom, b[1]), -11205, 2.0f);
            lines.line(new class_243(a[0], top, a[1]), new class_243(b[0], top, b[1]), -11205, 2.0f);
        }
    }
}
