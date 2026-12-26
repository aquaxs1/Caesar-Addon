package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import imgui.ImDrawList;
import java.util.List;
import net.anubis.client.config.Surface;
import net.anubis.client.gui.GuiPalette;
import net.anubis.client.gui.HudLayoutStore;
import net.anubis.client.gui.HudRenderer;
import net.anubis.client.module.impl.client.RegionMapModule;
import net.caesar.addon.advanced.modules.HudGlass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** HUD tab: dragged widgets swing after the mouse and the guides glow. Glass Widgets: the stepped lists are frosted. */
@Mixin(value = HudRenderer.class, remap = false)
public abstract class HudMotionMixin {
    @Shadow
    private Float snapGuideX;
    @Shadow
    private Float snapGuideY;
    @Shadow
    private String draggingId;

    @Shadow
    static boolean editing(net.minecraft.class_310 client) {
        throw new AssertionError();
    }

    @Inject(method = "transform", at = @At("RETURN"), cancellable = true, require = 0)
    private void caesar$swing(HudLayoutStore.HudElementState state, boolean editing, boolean shown, CallbackInfoReturnable<Object> cir) {
        float[] lag = HudGlass.lag(state.id, state.x, state.y, editing || state.id.equals(this.draggingId));
        if (lag != null) {
            cir.setReturnValue(HudGlass.moved(cir.getReturnValue(), lag));
        }
    }

    /** The region map reads its place itself, so the place is moved while it draws. */
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/anubis/client/gui/RegionMapRenderer;render(Limgui/ImDrawList;Lnet/anubis/client/module/impl/client/RegionMapModule;Lnet/anubis/client/gui/HudLayoutStore$HudElementState;F)V"), require = 0)
    private void caesar$swingMap(ImDrawList dl, RegionMapModule module, HudLayoutStore.HudElementState state, float alpha, Operation<Void> original) {
        float[] lag = HudGlass.lag(state.id, state.x, state.y, editing(net.minecraft.class_310.method_1551()) || state.id.equals(this.draggingId));
        if (lag == null) {
            original.call(dl, module, state, alpha);
            return;
        }
        float x = state.x, y = state.y;
        state.x += lag[0];
        state.y += lag[1];
        try {
            original.call(dl, module, state, alpha);
        } finally {
            state.x = x;
            state.y = y;
        }
    }

    @Inject(method = "drawSnapGuides", at = @At("HEAD"), cancellable = true, require = 0)
    private void caesar$guides(ImDrawList dl, float w, float h, CallbackInfo ci) {
        HudGlass.guides(dl, this.snapGuideX, this.snapGuideY, w, h);
        ci.cancel();
    }

    @Inject(method = "drawRows", at = @At("HEAD"), cancellable = true, require = 0)
    private void caesar$rows(ImDrawList dl, List<?> steps, Surface surface, float x, float y, float w, float h, float r, float u, boolean shadow, CallbackInfo ci) {
        if (!steps.isEmpty() && HudGlass.rows(dl, steps, GuiPalette.fill(surface), r, u, shadow, x + w * 0.5f >= imgui.ImGui.getIO().getDisplaySizeX() * 0.5f)) {
            ci.cancel();
        }
    }
}
