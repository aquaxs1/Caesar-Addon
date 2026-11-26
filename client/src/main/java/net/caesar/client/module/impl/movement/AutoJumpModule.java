/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.movement;

import net.caesar.client.event.Stage;
import net.caesar.client.event.impl.TickEvent;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.setting.ModeSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_746;

@Environment(value=EnvType.CLIENT)
public final class AutoJumpModule
extends ClientModule {
    private final ModeSetting mode = this.addSetting("mode", new ModeSetting("Mode", "Jump", "Jump", "LowHop"));
    private final ModeSetting jumpIf = this.addSetting("jump-if", new ModeSetting("Jump If", "Always", "Sprinting", "Walking", "Always"));
    private final NumberSetting velocityHeight = this.addSetting("velocity-height", new NumberSetting("Velocity Height", 0.25f, 0.0f, 2.0f).step(0.05f));

    public AutoJumpModule() {
        super("auto-jump", "Auto Jump", "Automatically jumps.", ModuleCategory.MOVEMENT);
    }

    @Override
    protected void onEnable() {
        this.on(TickEvent.TYPE, Stage.PRE, this::onPreTick);
    }

    private void onPreTick(TickEvent event) {
        class_746 player = class_310.method_1551().field_1724;
        if (player == null) {
            return;
        }
        if (!player.method_24828() || player.method_5715() || !this.shouldJump(player)) {
            return;
        }
        if (this.mode.is("Jump")) {
            player.method_6043();
        } else {
            class_243 velocity = player.method_18798();
            player.method_18800(velocity.field_1352, this.velocityHeight.get(), velocity.field_1350);
        }
    }

    private boolean shouldJump(class_746 player) {
        boolean moving = player.field_6250 != 0.0f || player.field_6212 != 0.0f;
        return switch (this.jumpIf.get()) {
            case "Sprinting" -> {
                if (player.method_5624() && moving) {
                    yield true;
                }
                yield false;
            }
            case "Walking" -> moving;
            default -> true;
        };
    }
}
