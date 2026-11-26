/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.ModifyReturnValue
 *  com.llamalad7.mixinextras.injector.wrapoperation.Operation
 *  com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
 */
package net.caesar.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caesar.client.module.impl.misc.client.NameProtectModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2561;
import net.minecraft.class_355;
import net.minecraft.class_5348;
import net.minecraft.class_640;
import net.minecraft.class_8685;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_355.class})
public abstract class MixinNameProtectPlayerTabOverlay {
    @ModifyReturnValue(method={"method_1918"}, at={@At(value="RETURN")})
    private class_2561 caesar$nameProtectTabName(class_2561 original) {
        return NameProtectModule.protect(original);
    }

    @ModifyArg(method={"method_1919"}, at=@At(value="INVOKE", ordinal=0, target="Lnet/minecraft/class_327;method_1728(Lnet/minecraft/class_5348;I)Ljava/util/List;"), index=0)
    private class_5348 caesar$nameProtectTabHeader(class_5348 header) {
        return NameProtectModule.protectText(header);
    }

    @ModifyArg(method={"method_1919"}, at=@At(value="INVOKE", ordinal=1, target="Lnet/minecraft/class_327;method_1728(Lnet/minecraft/class_5348;I)Ljava/util/List;"), index=0)
    private class_5348 caesar$nameProtectTabFooter(class_5348 footer) {
        return NameProtectModule.protectText(footer);
    }

    @WrapOperation(method={"method_1919"}, at={@At(value="INVOKE", target="Lnet/minecraft/class_640;method_52810()Lnet/minecraft/class_8685;")})
    private class_8685 caesar$nameProtectTabHead(class_640 info, Operation<class_8685> original) {
        class_8685 real = (class_8685)original.call(new Object[]{info});
        return NameProtectModule.hidesName(info.method_2966().name()) ? NameProtectModule.hiddenHead(info.method_2966().id(), real) : real;
    }
}
