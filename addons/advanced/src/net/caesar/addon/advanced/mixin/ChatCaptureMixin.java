package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.BrowserModule;
import net.minecraft.class_2561;
import net.minecraft.class_338;
import net.minecraft.class_7469;
import net.minecraft.class_7591;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps a copy of the chat for the browser's chat panel. */
@Mixin(class_338.class)
public abstract class ChatCaptureMixin {
    @Inject(method = "method_44811", at = @At("HEAD"), require = 0)
    private void caesar$capture(class_2561 message, class_7469 signature, class_7591 indicator, CallbackInfo ci) {
        BrowserModule.chat(message.getString());
    }
}
