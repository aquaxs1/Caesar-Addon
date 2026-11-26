/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.misc.automation;

import net.caesar.client.event.EventHandler;
import net.caesar.client.event.EventPriority;
import net.caesar.client.event.impl.TickEvent;
import net.caesar.client.mixin.AccessorCombatMinecraft;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.impl.combat.melee.MeleeAttacks;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.caesar.client.util.pvp.ServerRotation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1747;
import net.minecraft.class_1799;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_746;

@Environment(value=EnvType.CLIENT)
public final class FastUseModule
extends ClientModule {
    private final NumberSetting delay = this.addSetting("delay", new NumberSetting("Delay", 0.0f, 0.0f, 3.0f).step(1.0f));
    private final BooleanSetting blocks = this.addSetting("blocks", new BooleanSetting("Blocks", true));
    private final BooleanSetting items = this.addSetting("items", new BooleanSetting("Items", true));

    public FastUseModule() {
        super("fast-use", "Fast Use", "Places blocks and uses items faster while use is held.", ModuleCategory.MISC);
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 player = mc.field_1724;
        if (player == null || mc.field_1755 != null || !mc.field_1690.field_1904.method_1434()) {
            return;
        }
        if (player.method_6115() || !this.covers(player)) {
            return;
        }
        AccessorCombatMinecraft access = (AccessorCombatMinecraft)((Object)mc);
        int wait = access.caesar$rightClickDelay();
        if (ServerRotation.pending() || MeleeAttacks.actedThisTick(player)) {
            access.caesar$setRightClickDelay(Math.max(wait, 2));
            class_304 use = mc.field_1690.field_1904;
            while (use.method_1436()) {
            }
        } else if (wait > this.delay.getInt() + 1) {
            access.caesar$setRightClickDelay(this.delay.getInt() + 1);
        }
    }

    private boolean covers(class_746 player) {
        class_1799 held = player.method_6047();
        if (held.method_7960()) {
            held = player.method_6079();
        }
        if (held.method_7960()) {
            return false;
        }
        return held.method_7909() instanceof class_1747 ? this.blocks.get() : this.items.get();
    }
}
