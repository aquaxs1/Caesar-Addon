/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.movement.JesusModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1297;
import net.minecraft.class_310;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_1297.class})
public abstract class MixinJesusEntity {
    @Inject(method={"method_5700"}, at={@At(value="HEAD")})
    private void caesar$jesusAboveBubbleColumn(CallbackInfo ci) {
        this.caesar$jesusMarkBubbleColumn();
    }

    @Inject(method={"method_5764"}, at={@At(value="HEAD")})
    private void caesar$jesusInsideBubbleColumn(CallbackInfo ci) {
        this.caesar$jesusMarkBubbleColumn();
    }

    @Unique
    private void caesar$jesusMarkBubbleColumn() {
        JesusModule jesus = JesusModule.active;
        if (jesus != null && this == class_310.method_1551().field_1724) {
            jesus.markInBubbleColumn();
        }
    }
}
