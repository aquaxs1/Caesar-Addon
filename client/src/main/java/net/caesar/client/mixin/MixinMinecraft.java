/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyExpressionValue
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.caesar.client.event.EventBus;
import net.caesar.client.event.impl.TickEvent;
import net.caesar.client.gui.screen.CaesarTitleScreen;
import net.caesar.client.module.impl.misc.automation.AutoEatModule;
import net.caesar.client.util.perf.PerformanceBudget;
import net.caesar.client.util.pvp.ServerRotation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_155;
import net.minecraft.class_239;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_442;
import net.minecraft.class_638;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_310.class})
public abstract class MixinMinecraft {
    @Shadow
    public class_638 field_1687;

    @Shadow
    public abstract void method_1507(class_437 var1);

    @Inject(method={"method_1507"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$replaceTitleScreen(class_437 screen, CallbackInfo ci) {
        boolean title;
        if (screen instanceof CaesarTitleScreen) {
            return;
        }
        boolean bl = title = screen instanceof class_442 || screen == null && this.field_1687 == null;
        if (!title || !CaesarTitleScreen.enabled()) {
            return;
        }
        ci.cancel();
        this.method_1507(new CaesarTitleScreen());
    }

    @Inject(method={"method_24287"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$windowTitle(CallbackInfoReturnable<String> cir) {
        if (!CaesarTitleScreen.enabled()) {
            return;
        }
        cir.setReturnValue("Minecraft " + class_155.method_16673().comp_4025() + " - Caesar Client");
    }

    @Inject(method={"method_1574"}, at={@At(value="HEAD")})
    private void caesar$onTickStart(CallbackInfo ci) {
        PerformanceBudget.beginTick();
        EventBus.INSTANCE.drainAsync();
        ServerRotation.startTick();
        TickEvent.dispatch();
    }

    @Inject(method={"method_1574"}, at={@At(value="RETURN")})
    private void caesar$onTickEnd(CallbackInfo ci) {
        TickEvent.dispatchPost();
    }

    @ModifyExpressionValue(method={"method_1583"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_239;method_17783()Lnet/minecraft/class_239$class_240;")})
    private class_239.class_240 caesar$autoEatIgnoreCrosshair(class_239.class_240 type) {
        return AutoEatModule.isEating() ? class_239.class_240.field_1333 : type;
    }
}
