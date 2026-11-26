/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.combat;

import net.caesar.client.event.EventHandler;
import net.caesar.client.event.impl.TickEvent;
import net.caesar.client.mixin.AccessorAbstractContainerScreen;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.impl.combat.AutoInvTotemModule;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1703;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_1802;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_465;
import net.minecraft.class_746;

@Environment(value=EnvType.CLIENT)
public final class HoverTotemModule
extends ClientModule {
    private final BooleanSetting hotbarRefill = this.addSetting("hotbar-refill", new BooleanSetting("Hotbar Refill", false));
    private final NumberSetting hotbarSlot = this.addSetting("hotbar-slot", new NumberSetting("Hotbar Slot", 1.0f, 1.0f, 9.0f).step(1.0f));

    public HoverTotemModule() {
        super("hovertotem", "Hover Totem", "Swaps a hovered totem from any open container into the offhand or selected hotbar slot.", ModuleCategory.COMBAT);
        this.hotbarSlot.visibleWhen(this.hotbarRefill::get);
    }

    @EventHandler
    public void onTick(TickEvent event) {
        int swapButton;
        class_465 screen;
        class_746 player;
        class_310 mc;
        block13: {
            block12: {
                mc = class_310.method_1551();
                player = mc.field_1724;
                if (player == null || mc.field_1761 == null || player.method_56992()) {
                    return;
                }
                class_437 class_4372 = mc.field_1755;
                if (!(class_4372 instanceof class_465)) break block12;
                screen = (class_465)class_4372;
                if (AutoInvTotemModule.clickSafe(player) && !AutoInvTotemModule.busy()) break block13;
            }
            return;
        }
        Object menu = screen.method_17577();
        class_1735 hovered = ((AccessorAbstractContainerScreen)((Object)screen)).caesar$getHoveredSlot();
        if (hovered == null || !((class_1703)menu).method_34255().method_7960() || !hovered.method_7677().method_31574(class_1802.field_8288)) {
            return;
        }
        if (hovered.field_7871 == player.method_31548() && hovered.method_34266() == 40) {
            return;
        }
        if (!player.method_6079().method_31574(class_1802.field_8288)) {
            swapButton = 40;
        } else if (this.hotbarRefill.get()) {
            swapButton = this.hotbarSlot.getInt() - 1;
            if (player.method_31548().method_5438(swapButton).method_31574(class_1802.field_8288)) {
                return;
            }
        } else {
            return;
        }
        mc.field_1761.method_2906(((class_1703)menu).field_7763, hovered.field_7874, swapButton, class_1713.field_7791, player);
    }
}
