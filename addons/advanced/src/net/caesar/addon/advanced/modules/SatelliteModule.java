package net.caesar.addon.advanced.modules;

import net.anubis.client.event.EventHandler;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.anubis.client.util.WorldQuads;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_746;

/** Small cubes circle around you on a tilted orbit, with a faint ring. Only you see them (in F5). */
public final class SatelliteModule extends ClientModule {
    private final NumberSetting count = this.addSetting("count", new NumberSetting("Count", 3.0f, 1.0f, 8.0f).step(1.0f));
    private final NumberSetting radius = this.addSetting("radius", new NumberSetting("Radius", 1.1f, 0.5f, 3.0f).step(0.1f));
    private final NumberSetting speed = this.addSetting("speed", new NumberSetting("Speed", 1.0f, 0.2f, 4.0f).step(0.1f));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFF7FD4FF));
    private final BooleanSetting rainbow = this.addSetting("rainbow", new BooleanSetting("Rainbow", false));
    private final BooleanSetting orbitRing = this.addSetting("ring", new BooleanSetting("Show Orbit", true));

    public SatelliteModule() {
        super("satellite", "Satellite", "Small cubes orbit around you (visible in third person).", ModuleCategory.VISUALS);
        this.color.visibleWhen(() -> !this.rainbow.get());
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        if (me == null || mc.field_1687 == null || mc.field_1690.method_31044().method_31034()) {
            return;
        }
        class_243 at = me.method_30950(event.partialTick);
        double cx = at.field_1352, cy = at.field_1351 + me.method_17682() * 0.55, cz = at.field_1350;
        double t = System.currentTimeMillis() / 1000.0 * this.speed.get();
        int n = this.count.getInt();
        double r = this.radius.get(), tilt = Math.toRadians(20);
        WorldQuads q = WorldQuads.layer(false);
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        double lx = 0, ly = 0, lz = 0;
        for (int i = 0; i <= 48 && this.orbitRing.get(); i++) {
            double a = Math.PI * 2 * i / 48;
            double x = cx + Math.cos(a) * r, y = cy + Math.sin(a) * r * Math.sin(tilt), z = cz + Math.sin(a) * r * Math.cos(tilt);
            if (i > 0) {
                lines.line(lx, ly, lz, x, y, z, Shapes.withAlpha(this.colorAt(0, t), 0.25f), 1.2f);
            }
            lx = x;
            ly = y;
            lz = z;
        }
        for (int i = 0; i < n; i++) {
            double a = t * 1.6 + Math.PI * 2 * i / n;
            double x = cx + Math.cos(a) * r, y = cy + Math.sin(a) * r * Math.sin(tilt), z = cz + Math.sin(a) * r * Math.cos(tilt);
            Shapes.box(q, x, y, z, 0.08, 0.08, 0.08, (float) (t * 90 + i * 40), Shapes.withAlpha(this.colorAt(i / (float) n, t), 0.85f));
        }
    }

    private int colorAt(float f, double t) {
        return this.rainbow.get() ? java.awt.Color.HSBtoRGB((float) ((t * 0.1 + f) % 1.0), 0.6f, 1.0f) & 0xFFFFFF : this.color.rgb();
    }
}
