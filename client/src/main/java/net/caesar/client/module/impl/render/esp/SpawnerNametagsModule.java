/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.render.esp;

import imgui.ImDrawList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.LongPredicate;
import net.caesar.client.esp.ChunkScanner;
import net.caesar.client.event.EventHandler;
import net.caesar.client.event.impl.Render3DEvent;
import net.caesar.client.gui.clickgui.GuiPalette;
import net.caesar.client.gui.hud.WorldLabel;
import net.caesar.client.gui.hud.WorldText;
import net.caesar.client.mixin.AccessorSpawnerNametagsBaseSpawner;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.HudOverlayProvider;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.caesar.client.util.perf.MobilePerformance;
import net.caesar.client.util.perf.StableTopK;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_12180;
import net.minecraft.class_1299;
import net.minecraft.class_1923;
import net.minecraft.class_1952;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2586;
import net.minecraft.class_2636;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_638;

@Environment(value=EnvType.CLIENT)
public final class SpawnerNametagsModule
extends ClientModule
implements HudOverlayProvider,
ChunkScanner.Consumer {
    private static final int MAX_LABELS = 48;
    private static final int RING_SEGMENTS = 64;
    private static final float RING_WIDTH = 1.5f;
    private static final float RING_ALPHA_INSIDE = 0.8f;
    private static final float RING_ALPHA_OUTSIDE = 0.4f;
    private static final double LABEL_HEIGHT = 1.2;
    private static final double FADE_SHARE = 0.125;
    private static final String SEPARATOR = "  \u00b7  ";
    private final StableTopK<Candidate> mobileCandidates = new StableTopK<Candidate>(Comparator.comparingDouble(Candidate::distance));
    private final List<Shown> mobileShown = new ArrayList<Shown>(48);
    private static final double[] RING_COS = new double[65];
    private static final double[] RING_SIN = new double[65];
    private final NumberSetting sRange = this.addSetting("range", new NumberSetting("Range", 64.0f, 8.0f, 256.0f).step(1.0f));
    private final BooleanSetting sRadius = this.addSetting("activation-radius", new BooleanSetting("Activation Radius", true));
    private final LongOpenHashSet spawners = new LongOpenHashSet();

    public SpawnerNametagsModule() {
        super("spawner-nametags", "Spawner Nametags", "Shows each spawner's mob and activation range over the block.", ModuleCategory.RENDER);
    }

    @Override
    protected void onEnable() {
        ChunkScanner.register(this);
    }

    @Override
    protected void onDisable() {
        ChunkScanner.unregister(this);
        this.spawners.clear();
        this.mobileShown.clear();
        this.mobileCandidates.reset(0);
    }

    public static String mobName(class_2636 spawner) {
        class_1952 data = ((AccessorSpawnerNametagsBaseSpawner)((Object)spawner.method_11390())).caesar$spawnerNametagsNextSpawnData();
        if (data == null) {
            return null;
        }
        String id = data.comp_64().method_68564("id", "");
        if (id.isEmpty()) {
            return null;
        }
        return class_1299.method_5898(id).map(type -> type.method_5897().getString()).orElse(null);
    }

    public static int activationRange(class_2636 spawner) {
        return ((AccessorSpawnerNametagsBaseSpawner)((Object)spawner.method_11390())).caesar$spawnerNametagsRequiredPlayerRange();
    }

    @Override
    public boolean wants(class_2680 state) {
        return state.method_27852(class_2246.field_10260);
    }

    @Override
    public void found(long pos, class_2680 state) {
        this.spawners.add(pos);
    }

    @Override
    public void removed(long pos) {
        this.spawners.remove(pos);
    }

    @Override
    public void reset() {
        this.spawners.clear();
    }

    @Override
    public void chunkScanned(long chunkKey, LongPredicate stillThere) {
        LongIterator it = this.spawners.iterator();
        while (it.hasNext()) {
            long pos = it.nextLong();
            if (class_1923.method_8331(class_2338.method_10061(pos) >> 4, class_2338.method_10083(pos) >> 4) != chunkKey || stillThere.test(pos)) continue;
            it.remove();
        }
    }

    private List<Shown> inRange(class_310 mc) {
        if (MobilePerformance.active()) {
            return this.mobileInRange(mc);
        }
        this.mobileShown.clear();
        ArrayList<Shown> shown = new ArrayList<Shown>();
        if (this.spawners.isEmpty() || mc.field_1687 == null || mc.field_1724 == null) {
            return shown;
        }
        class_638 level = mc.field_1687;
        class_243 player = mc.field_1724.method_73189();
        double range = this.sRange.get();
        LongIterator it = this.spawners.iterator();
        while (it.hasNext()) {
            class_2586 class_25862;
            class_2338 pos = class_2338.method_10092(it.nextLong());
            double distanceSq = player.method_1028((double)pos.method_10263() + 0.5, (double)pos.method_10264() + 0.5, (double)pos.method_10260() + 0.5);
            if (distanceSq > range * range || !((class_25862 = level.method_8321(pos)) instanceof class_2636)) continue;
            class_2636 spawner = (class_2636)class_25862;
            int activation = SpawnerNametagsModule.activationRange(spawner);
            boolean inside = activation < 0 || distanceSq < (double)activation * (double)activation;
            shown.add(new Shown(pos, Math.sqrt(distanceSq), SpawnerNametagsModule.mobName(spawner), activation, inside));
        }
        shown.sort(Comparator.comparingDouble(Shown::distance));
        return shown.size() > 48 ? shown.subList(0, 48) : shown;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private List<Shown> mobileInRange(class_310 mc) {
        this.mobileShown.clear();
        this.mobileCandidates.reset(48);
        if (this.spawners.isEmpty() || mc.field_1687 == null || mc.field_1724 == null) {
            return this.mobileShown;
        }
        class_243 player = mc.field_1724.method_73189();
        double range = this.sRange.get();
        double rangeSq = range * range;
        try {
            LongIterator it = this.spawners.iterator();
            while (it.hasNext()) {
                class_2338 pos;
                class_2586 class_25862;
                long packed = it.nextLong();
                double distanceSq = player.method_1028((double)class_2338.method_10061(packed) + 0.5, (double)class_2338.method_10071(packed) + 0.5, (double)class_2338.method_10083(packed) + 0.5);
                if (distanceSq > rangeSq) continue;
                double distance = Math.sqrt(distanceSq);
                Candidate worst = this.mobileCandidates.worst();
                if (worst != null && Double.compare(distance, worst.distance()) >= 0 || !((class_25862 = mc.field_1687.method_8321(pos = class_2338.method_10092(packed))) instanceof class_2636)) continue;
                class_2636 spawner = (class_2636)class_25862;
                this.mobileCandidates.offer(new Candidate(pos, distance, distanceSq, spawner));
            }
            List<Candidate> nearest = this.mobileCandidates.result();
            nearest.sort(Comparator.comparingDouble(Candidate::distance));
            for (Candidate candidate : nearest) {
                int activation = SpawnerNametagsModule.activationRange(candidate.spawner());
                boolean inside = activation < 0 || candidate.distanceSq() < (double)activation * (double)activation;
                this.mobileShown.add(new Shown(candidate.pos(), candidate.distance(), SpawnerNametagsModule.mobName(candidate.spawner()), activation, inside));
            }
            List<Shown> list = this.mobileShown;
            return list;
        }
        finally {
            this.mobileCandidates.reset(0);
        }
    }

    private float fade(double distance) {
        double range = this.sRange.get();
        return (float)Math.max(0.0, Math.min(1.0, (range - distance) / (range * 0.125)));
    }

    @Override
    public boolean isHudOverlayEnabled() {
        return this.isEnabled() && !this.spawners.isEmpty();
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1690.field_1842) {
            return;
        }
        List<Shown> shown = this.inRange(mc);
        int accent = WorldText.hudAccent();
        for (int i = shown.size() - 1; i >= 0; --i) {
            int[] colors;
            String[] runs;
            Shown spawner = shown.get(i);
            float[] screen = SpawnerNametagsModule.labelAnchor(mc, spawner.pos(), screenW, screenH);
            if (screen == null) continue;
            String name = spawner.mob() == null ? "Spawner" : spawner.mob() + " Spawner";
            String distance = Math.round(spawner.distance()) + "m";
            if (this.sRadius.get() && spawner.range() > 0) {
                runs = new String[]{distance, SEPARATOR, spawner.range() + "m range"};
                colors = new int[]{WorldText.LABEL, WorldText.LABEL, spawner.inside() ? accent : WorldText.LABEL};
            } else {
                runs = new String[]{distance};
                colors = new int[]{WorldText.LABEL};
            }
            WorldText.draw(dl, screen[0], screen[1], name, runs, colors, this.fade(spawner.distance()));
        }
    }

    public static float[] labelAnchor(class_310 mc, class_2338 pos, float screenW, float screenH) {
        float[] anchor = WorldLabel.project(mc, new class_243((double)pos.method_10263() + 0.5, (double)pos.method_10264() + 1.2, (double)pos.method_10260() + 0.5), screenW, screenH);
        if (anchor == null) {
            return null;
        }
        for (int corner = 0; corner < 4; ++corner) {
            float[] top = WorldLabel.project(mc, new class_243(pos.method_10263() + (corner & 1), (double)pos.method_10264() + 1.0, pos.method_10260() + (corner >> 1)), screenW, screenH);
            if (top == null) continue;
            anchor[1] = Math.min(anchor[1], top[1]);
        }
        return anchor;
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        if (!this.sRadius.get()) {
            return;
        }
        class_310 mc = class_310.method_1551();
        List<Shown> shown = this.inRange(mc);
        if (shown.isEmpty()) {
            return;
        }
        int accent = GuiPalette.abgr(WorldText.hudAccent()) & 0xFFFFFF;
        for (Shown spawner : shown) {
            float alpha;
            int color;
            if (spawner.range() <= 0 || (color = Math.round((alpha = (spawner.inside() ? 0.8f : 0.4f) * this.fade(spawner.distance())) * 255.0f) << 24 | accent) >>> 24 < 4) continue;
            SpawnerNametagsModule.drawRing(class_243.method_24953(spawner.pos()), spawner.range(), color);
        }
    }

    private static void drawRing(class_243 centre, double radius, int color) {
        class_243 previous = null;
        boolean mobile = MobilePerformance.active();
        for (int i = 0; i <= 64; ++i) {
            double angle = Math.PI * 2 * (double)i / 64.0;
            class_243 point = centre.method_1031((mobile ? RING_COS[i] : Math.cos(angle)) * radius, 0.0, (mobile ? RING_SIN[i] : Math.sin(angle)) * radius);
            if (previous != null) {
                class_12180.method_75546(previous, point, color, 1.5f).method_75533();
            }
            previous = point;
        }
    }

    static {
        for (int i = 0; i <= 64; ++i) {
            double angle = Math.PI * 2 * (double)i / 64.0;
            SpawnerNametagsModule.RING_COS[i] = Math.cos(angle);
            SpawnerNametagsModule.RING_SIN[i] = Math.sin(angle);
        }
    }

    @Environment(value=EnvType.CLIENT)
    private record Shown(class_2338 pos, double distance, String mob, int range, boolean inside) {
    }

    @Environment(value=EnvType.CLIENT)
    private record Candidate(class_2338 pos, double distance, double distanceSq, class_2636 spawner) {
    }
}
