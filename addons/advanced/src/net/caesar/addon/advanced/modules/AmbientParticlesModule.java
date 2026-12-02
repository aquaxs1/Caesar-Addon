package net.caesar.addon.advanced.modules;

import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_2398;
import net.minecraft.class_2400;
import net.minecraft.class_310;
import net.minecraft.class_638;
import net.minecraft.class_746;

/** Drifting particles in the air around you: snow, ash, cherry petals, sparks or fireflies. Only you see them. */
public final class AmbientParticlesModule extends ClientModule {
    private final ModeSetting kind = this.addSetting("kind", new ModeSetting("Particle", "Snow", "Snow", "Ash", "Cherry", "Sparks", "Fireflies", "Souls"));
    private final NumberSetting amount = this.addSetting("amount", new NumberSetting("Amount", 6.0f, 1.0f, 30.0f).step(1.0f));
    private final NumberSetting radius = this.addSetting("radius", new NumberSetting("Radius", 10.0f, 3.0f, 24.0f).step(1.0f));

    public AmbientParticlesModule() {
        super("ambient-particles", "Ambient Particles", "Snow, ash, petals or sparks drift in the air around you (only you see them).", ModuleCategory.VISUALS);
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        class_746 me = mc.field_1724;
        if (level == null || me == null || mc.method_1493()) {
            return;
        }
        class_2400 p = switch (this.kind.get()) {
            case "Ash" -> class_2398.field_23956;
            case "Cherry" -> class_2398.field_43379;
            case "Sparks" -> class_2398.field_29644;
            case "Fireflies" -> class_2398.field_28479;
            case "Souls" -> class_2398.field_22246;
            default -> class_2398.field_28013;
        };
        double r = this.radius.get();
        boolean falling = this.kind.is("Snow") || this.kind.is("Ash") || this.kind.is("Cherry");
        for (int i = 0; i < this.amount.getInt(); i++) {
            double x = me.method_23317() + (Math.random() * 2 - 1) * r;
            double z = me.method_23321() + (Math.random() * 2 - 1) * r;
            double y = me.method_23318() + (falling ? 4 + Math.random() * 4 : Math.random() * 4 - 0.5);
            double vy = falling ? -0.05 - Math.random() * 0.05 : (Math.random() - 0.3) * 0.03;
            level.method_8494(p, x, y, z, (Math.random() - 0.5) * 0.02, vy, (Math.random() - 0.5) * 0.02);
        }
    }
}
