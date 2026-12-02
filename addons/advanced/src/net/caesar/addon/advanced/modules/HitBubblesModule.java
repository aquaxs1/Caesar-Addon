package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.Iterator;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.impl.PlayerAttackEntityEvent;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.minecraft.class_1297;
import net.minecraft.class_243;
import net.minecraft.class_310;

/** A bubble of three rings that grows and fades where your hit landed. */
public final class HitBubblesModule extends ClientModule {
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFF7FD4FF));
    private final BooleanSetting rainbow = this.addSetting("rainbow", new BooleanSetting("Rainbow", false));
    private final NumberSetting size = this.addSetting("size", new NumberSetting("Size", 0.6f, 0.2f, 1.5f).step(0.05f));
    private final NumberSetting duration = this.addSetting("duration", new NumberSetting("Duration (ms)", 600.0f, 200.0f, 2000.0f).step(50.0f));

    private final ArrayDeque<Bubble> bubbles = new ArrayDeque<>();

    private record Bubble(class_243 at, long time, float hue) {
    }

    public HitBubblesModule() {
        super("hit-bubbles", "Hit Bubbles", "A bubble grows and fades where your hit lands.", ModuleCategory.VISUALS);
        this.color.visibleWhen(() -> !this.rainbow.get());
    }

    @Override
    protected void onDisable() {
        this.bubbles.clear();
    }

    @EventHandler
    public void onAttack(PlayerAttackEntityEvent event) {
        class_1297 t = event.target;
        if (t == null) {
            return;
        }
        var me = class_310.method_1551().field_1724;
        class_243 at = new class_243(t.method_23317(), t.method_23318() + t.method_17682() * 0.6, t.method_23321());
        if (me != null) {
            class_243 eye = new class_243(me.method_23317(), me.method_23320(), me.method_23321());
            class_243 d = at.method_1020(eye);
            double len = d.method_1033();
            if (len > 0.01) {
                at = at.method_1020(d.method_1021(Math.min(t.method_17681() * 0.5, len) / len));
            }
        }
        this.bubbles.addLast(new Bubble(at, System.currentTimeMillis(), (float) Math.random()));
        while (this.bubbles.size() > 24) {
            this.bubbles.pollFirst();
        }
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        if (this.bubbles.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        float dur = this.duration.get();
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        for (Iterator<Bubble> it = this.bubbles.iterator(); it.hasNext(); ) {
            Bubble b = it.next();
            float t = (now - b.time) / dur;
            if (t >= 1.0f) {
                it.remove();
                continue;
            }
            float ease = 1.0f - (1.0f - t) * (1.0f - t);
            double r = this.size.get() * (0.25 + 0.75 * ease);
            int rgb = this.rainbow.get() ? java.awt.Color.HSBtoRGB(b.hue, 0.6f, 1.0f) & 0xFFFFFF : this.color.rgb();
            int argb = Shapes.withAlpha(rgb, (1.0f - t) * 0.9f);
            for (int axis = 0; axis < 3; axis++) {
                Shapes.ring(lines, b.at.field_1352, b.at.field_1351, b.at.field_1350, r, axis, argb, 2.0f, 28);
            }
        }
    }
}
