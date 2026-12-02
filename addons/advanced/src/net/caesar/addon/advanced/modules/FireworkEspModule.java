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
import net.anubis.client.util.FoglessLines;
import net.minecraft.class_1297;
import net.minecraft.class_1671;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_638;

/** Boxes and flight trails on firework rockets, through walls; handy to spot elytra flyers boosting nearby. */
public final class FireworkEspModule extends ClientModule {
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFF0CB78));
    private final BooleanSetting trails = this.addSetting("trails", new BooleanSetting("Trails", true));

    private final Map<Integer, ArrayDeque<class_243>> paths = new HashMap<>();

    public FireworkEspModule() {
        super("firework-esp", "Firework ESP", "Boxes and trails on firework rockets through walls, to spot elytra flyers.", ModuleCategory.VISUALS);
    }

    @Override
    protected void onDisable() {
        this.paths.clear();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_638 level = class_310.method_1551().field_1687;
        if (level == null) {
            this.paths.clear();
            return;
        }
        java.util.Set<Integer> alive = new java.util.HashSet<>();
        for (class_1297 e : level.method_18112()) {
            if (e instanceof class_1671) {
                alive.add(e.method_5628());
                if (this.trails.get()) {
                    ArrayDeque<class_243> q = this.paths.computeIfAbsent(e.method_5628(), k -> new ArrayDeque<>());
                    q.addLast(new class_243(e.method_23317(), e.method_23318(), e.method_23321()));
                    while (q.size() > 40) q.pollFirst();
                }
            }
        }
        this.paths.keySet().retainAll(alive);
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_638 level = class_310.method_1551().field_1687;
        if (level == null) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        int rgb = this.color.rgb();
        for (class_1297 e : level.method_18112()) {
            if (!(e instanceof class_1671)) {
                continue;
            }
            class_243 p = e.method_30950(event.partialTick);
            lines.box(new class_238(p.field_1352 - 0.2, p.field_1351 - 0.2, p.field_1350 - 0.2, p.field_1352 + 0.2, p.field_1351 + 0.2, p.field_1350 + 0.2), 0xFF000000 | rgb, 2.0f);
        }
        if (!this.trails.get()) {
            return;
        }
        for (ArrayDeque<class_243> q : this.paths.values()) {
            int n = q.size(), i = 0;
            class_243 prev = null;
            for (Iterator<class_243> it = q.iterator(); it.hasNext(); i++) {
                class_243 cur = it.next();
                if (prev != null) {
                    lines.line(prev, cur, Shapes.withAlpha(rgb, 0.9f * i / n), 2.0f);
                }
                prev = cur;
            }
        }
    }
}
