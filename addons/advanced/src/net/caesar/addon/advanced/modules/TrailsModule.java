package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.minecraft.class_1657;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_638;

/** A fading line behind you (and optionally other players) showing the path of the last seconds. */
public final class TrailsModule extends ClientModule {
    private final NumberSetting length = this.addSetting("length", new NumberSetting("Length (s)", 2.0f, 0.5f, 10.0f).step(0.5f));
    private final NumberSetting width = this.addSetting("width", new NumberSetting("Width", 2.5f, 1.0f, 6.0f).step(0.5f));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFC8404A));
    private final BooleanSetting rainbow = this.addSetting("rainbow", new BooleanSetting("Rainbow", false));
    private final BooleanSetting others = this.addSetting("others", new BooleanSetting("Other Players", false));
    private final NumberSetting range = this.addSetting("range", new NumberSetting("Other Range", 48.0f, 8.0f, 128.0f).step(4.0f));

    private final Map<Integer, ArrayDeque<class_243>> trails = new HashMap<>();
    private class_638 trackedLevel;

    public TrailsModule() {
        super("trails", "Trails", "Draws a fading line along the path you (and other players) walked in the last seconds.", ModuleCategory.VISUALS);
        this.color.visibleWhen(() -> !this.rainbow.get());
        this.range.visibleWhen(this.others::get);
    }

    @Override
    protected void onDisable() {
        this.trails.clear();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        if (level == null || mc.field_1724 == null) {
            this.trails.clear();
            return;
        }
        if (level != this.trackedLevel) {
            this.trails.clear();
            this.trackedLevel = level;
        }
        int max = Math.round(this.length.get() * 20.0f);
        java.util.Set<Integer> alive = new java.util.HashSet<>();
        double rangeSq = this.range.get() * this.range.get();
        for (class_1657 p : level.method_18456()) {
            boolean self = p == mc.field_1724;
            if (!self && (!this.others.get() || p.method_5858(mc.field_1724) > rangeSq)) {
                continue;
            }
            alive.add(p.method_5628());
            ArrayDeque<class_243> q = this.trails.computeIfAbsent(p.method_5628(), k -> new ArrayDeque<>());
            class_243 at = new class_243(p.method_23317(), p.method_23318() + 0.08, p.method_23321());
            class_243 last = q.peekLast();
            if (last != null && last.method_1025(at) > 64.0) {
                q.clear(); // teleported
            }
            if (last == null || last.method_1025(at) > 0.0025) {
                q.addLast(at);
            } else if (!q.isEmpty()) {
                q.pollFirst(); // standing still: let the tail catch up
            }
            while (q.size() > max) {
                q.pollFirst();
            }
        }
        this.trails.keySet().retainAll(alive);
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        if (this.trails.isEmpty()) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        float w = this.width.get();
        long now = System.currentTimeMillis();
        for (ArrayDeque<class_243> q : this.trails.values()) {
            int n = q.size();
            if (n < 2) {
                continue;
            }
            Iterator<class_243> it = q.iterator();
            class_243 prev = it.next();
            int i = 1;
            while (it.hasNext()) {
                class_243 cur = it.next();
                float f = (float) i / n;
                int rgb = this.rainbow.get() ? java.awt.Color.HSBtoRGB(((now % 4000L) / 4000.0f + f * 0.35f) % 1.0f, 0.75f, 1.0f) & 0xFFFFFF : this.color.rgb();
                int a = Math.round(220 * f);
                lines.line(prev, cur, a << 24 | rgb, w * (0.4f + 0.6f * f));
                prev = cur;
                i++;
            }
        }
    }
}
