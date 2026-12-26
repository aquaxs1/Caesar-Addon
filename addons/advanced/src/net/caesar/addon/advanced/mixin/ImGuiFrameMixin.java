package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.BooleanSupplier;
import net.anubis.client.imgui.ImGuiManager;
import net.caesar.addon.advanced.modules.ClickFx;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Click effects lie on top of everything the client draws and also show in menus where it draws nothing itself. */
@Mixin(value = ImGuiManager.class, remap = false)
public abstract class ImGuiFrameMixin {
    @WrapOperation(method = "renderIfActive", at = @At(value = "INVOKE", target = "Ljava/util/function/BooleanSupplier;getAsBoolean()Z", ordinal = 0), require = 0)
    private boolean caesar$keepDrawing(BooleanSupplier hud, Operation<Boolean> original) {
        return original.call(hud) || ClickFx.busy();
    }

    @Inject(method = "renderIfActive", at = @At(value = "INVOKE", target = "Limgui/ImGui;render()V"), require = 0)
    private void caesar$clickEffects(CallbackInfo ci) {
        ClickFx.draw();
    }
}
