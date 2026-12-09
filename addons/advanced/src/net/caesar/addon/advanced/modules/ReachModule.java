package net.caesar.addon.advanced.modules;

import java.util.concurrent.ThreadLocalRandom;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_310;
import net.minecraft.class_746;

/**
 * Reach: raises the distance at which your client lets you hit an entity (the mixin in {@code ReachMixin} reads
 * {@link #entityRange(double)}). Whether the server accepts a hit beyond the vanilla 3.0 blocks is up to the server;
 * most servers with movement and combat checks reject or flag it. The chance setting rolls once per tick, so the extra
 * reach is only there part of the time.
 */
public final class ReachModule extends ClientModule {
    private static volatile ReachModule instance;

    private final NumberSetting range = this.addSetting("range", new NumberSetting("Range", 3.2f, 3.0f, 6.0f).step(0.05f));
    private final NumberSetting chance = this.addSetting("chance", new NumberSetting("Chance %", 100.0f, 0.0f, 100.0f).step(5.0f));
    private final BooleanSetting sprintOnly = this.addSetting("sprint-only", new BooleanSetting("Only While Sprinting", false));
    private final BooleanSetting noLiquid = this.addSetting("no-liquid", new BooleanSetting("Off In Water And Lava", false));

    private volatile double active;

    public ReachModule() {
        super("reach", "Reach", "Lets your client hit entities from further away. The server decides if the hit counts.", ModuleCategory.COMBAT);
        instance = this;
    }

    @Override
    protected void onDisable() {
        this.active = 0.0;
    }

    @EventHandler(stage = Stage.PRE)
    public void onTick(TickEvent event) {
        class_746 p = class_310.method_1551().field_1724;
        if (p == null) {
            this.active = 0.0;
            return;
        }
        boolean ok = (!this.sprintOnly.get() || p.method_5624()) && (!this.noLiquid.get() || (!p.method_5799() && !p.method_5771()));
        this.active = ok && ThreadLocalRandom.current().nextFloat() * 100.0f < this.chance.get() ? this.range.get() : 0.0;
    }

    /** Called from the mixin on the local player's entity interaction range; returns the larger of vanilla and Reach. */
    public static double entityRange(double vanilla) {
        ReachModule m = instance;
        if (m == null || !m.isEnabled()) {
            return vanilla;
        }
        double a = m.active;
        return a > vanilla ? a : vanilla;
    }
}
