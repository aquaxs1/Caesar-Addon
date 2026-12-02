package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.PlayerAttackEntityEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1309;
import net.minecraft.class_1538;
import net.minecraft.class_1657;
import net.minecraft.class_2398;
import net.minecraft.class_2400;
import net.minecraft.class_310;
import net.minecraft.class_3417;
import net.minecraft.class_3419;
import net.minecraft.class_638;

/** Client-side effect where something you hit dies: a lightning bolt, a burst of particles, or both. Only you see it. */
public final class KillEffectModule extends ClientModule {
    private final ModeSetting mode = this.addSetting("mode", new ModeSetting("Effect", "Lightning", "Lightning", "Particles", "Both"));
    private final ModeSetting particle = this.addSetting("particle", new ModeSetting("Particle", "Totem", "Totem", "Soul", "Spark", "Heart", "End Rod"));
    private final BooleanSetting players = this.addSetting("players-only", new BooleanSetting("Players Only", false));
    private final BooleanSetting sound = this.addSetting("sound", new BooleanSetting("Sound", true));

    private final List<Hit> hits = new ArrayList<>();

    private record Hit(class_1309 target, long at) {
    }

    public KillEffectModule() {
        super("kill-effect", "Kill Effect", "Lightning or a burst of particles where something you hit dies (only you see it).", ModuleCategory.VISUALS);
        this.particle.visibleWhen(() -> !this.mode.is("Lightning"));
    }

    @Override
    protected void onDisable() {
        this.hits.clear();
    }

    @EventHandler
    public void onAttack(PlayerAttackEntityEvent event) {
        if (event.target instanceof class_1309 living && (!this.players.get() || living instanceof class_1657)) {
            this.hits.removeIf(h -> h.target == living);
            this.hits.add(new Hit(living, System.currentTimeMillis()));
        }
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_638 level = class_310.method_1551().field_1687;
        if (level == null) {
            this.hits.clear();
            return;
        }
        long now = System.currentTimeMillis();
        for (Iterator<Hit> it = this.hits.iterator(); it.hasNext(); ) {
            Hit h = it.next();
            if (now - h.at > 3000L) {
                it.remove();
            } else if (h.target.method_29504() || !h.target.method_5805()) {
                it.remove();
                this.play(level, h.target);
            }
        }
    }

    private void play(class_638 level, class_1309 t) {
        double x = t.method_23317(), y = t.method_23318(), z = t.method_23321();
        if (!this.mode.is("Particles")) {
            class_1538 bolt = new class_1538(class_1299.field_6112, level);
            bolt.method_29498(true);
            bolt.method_5814(x, y, z);
            level.method_53875(bolt);
        }
        if (!this.mode.is("Lightning")) {
            class_2400 p = switch (this.particle.get()) {
                case "Soul" -> class_2398.field_22246;
                case "Spark" -> class_2398.field_29644;
                case "Heart" -> class_2398.field_11201;
                case "End Rod" -> class_2398.field_11207;
                default -> class_2398.field_11220;
            };
            double h = t.method_17682();
            for (int i = 0; i < 40; i++) {
                double a = Math.random() * Math.PI * 2, s = 0.15 + Math.random() * 0.35;
                level.method_8494(p, x, y + Math.random() * h, z, Math.cos(a) * s, 0.1 + Math.random() * 0.4, Math.sin(a) * s);
            }
        }
        if (this.sound.get()) {
            level.method_8486(x, y, z, this.mode.is("Particles") ? class_3417.field_26980 : class_3417.field_14956, class_3419.field_15248, 0.8f, 1.0f, false);
        }
    }
}
