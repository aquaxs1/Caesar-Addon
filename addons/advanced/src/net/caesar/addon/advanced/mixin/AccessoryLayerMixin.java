package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.AccessoryLayer;
import net.caesar.addon.advanced.modules.CaesarCapeLayer;
import net.caesar.addon.advanced.modules.CapesModule;
import net.minecraft.class_10055;
import net.minecraft.class_1007;
import net.minecraft.class_11890;
import net.minecraft.class_5617;
import net.minecraft.class_591;
import net.minecraft.class_922;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the Wings & Crown layer to the player renderer and puts the Caesar cape into the player's render state. */
@Mixin(class_1007.class)
public abstract class AccessoryLayerMixin<T extends class_11890> extends class_922<T, class_10055, class_591> {
    protected AccessoryLayerMixin(class_5617.class_5618 context, class_591 model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void caesar$addAccessories(class_5617.class_5618 context, boolean slim, CallbackInfo ci) {
        this.method_4046(new AccessoryLayer(this));
        try {
            this.method_4046(new CaesarCapeLayer(this, context.method_32170(), context.method_64071()));
        } catch (Throwable ignored) {
            // no cape model in this version: the cape falls back to the vanilla layer
        }
    }

    @Inject(method = "method_62604(Lnet/minecraft/class_11890;Lnet/minecraft/class_10055;F)V", at = @At("TAIL"), require = 0)
    private void caesar$cape(class_11890 entity, class_10055 state, float tickProgress, CallbackInfo ci) {
        CapesModule.apply(entity, state);
    }
}
