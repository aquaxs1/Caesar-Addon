package net.caesar.addon.advanced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import imgui.ImDrawList;
import imgui.type.ImString;
import java.util.List;
import net.caesar.addon.advanced.modules.LiquidWidgets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Liquid Glass: the client's switches, sliders, buttons, tab bars and lists are drawn by LiquidWidgets. */
@Pseudo
@Mixin(targets = {"net.anubis.client.gui.CaesarWidgets", "net.anubis.client.gui.AnubisWidgets"}, remap = false)
public abstract class LiquidWidgetsMixin {
    @Unique
    private static final String SLIDER = "sliderFloat(Ljava/lang/String;[FFFFLnet/anubis/client/gui/CaesarWidgets$Snap;)Z";
    @Unique
    private static final String SLIDER_ANUBIS = "sliderFloat(Ljava/lang/String;[FFFFLnet/anubis/client/gui/AnubisWidgets$Snap;)Z";

    /** The client's grey boxes (values, keys, fields) become clear. */
    @ModifyVariable(method = "c", at = @At("HEAD"), argsOnly = true, require = 0, remap = false)
    private static int caesar$box(int color) {
        return LiquidWidgets.box(color);
    }

    @Inject(method = "drawSwitch", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void caesar$switch(ImDrawList dl, float x, float y, float w, float h, float t, CallbackInfo ci) {
        if (LiquidWidgets.on()) {
            LiquidWidgets.toggle(dl, x, y, w, h, t);
            ci.cancel();
        }
    }

    @Inject(method = "chipButton", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void caesar$button(String id, String label, float w, float h, boolean lit, CallbackInfoReturnable<Boolean> cir) {
        if (LiquidWidgets.on()) {
            cir.setReturnValue(LiquidWidgets.button(id, label, w, h, lit));
        }
    }

    @Inject(method = "iconButton", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void caesar$round(String id, float size, CallbackInfoReturnable<Boolean> cir) {
        if (LiquidWidgets.on()) {
            cir.setReturnValue(LiquidWidgets.round(id, size));
        }
    }

    @Inject(method = "segmented", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void caesar$tabs(String id, String[] names, int at, float w, float h, CallbackInfoReturnable<Integer> cir) {
        if (LiquidWidgets.on()) {
            cir.setReturnValue(LiquidWidgets.tabs(id, names, at, w, h));
        }
    }

    @Inject(method = "dropdown(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;FFLimgui/type/ImString;)I", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void caesar$list(String id, String value, String shown, List<String> options, float w, float h, ImString search, CallbackInfoReturnable<Integer> cir) {
        if (LiquidWidgets.on()) {
            cir.setReturnValue(LiquidWidgets.list(id, value, shown, options, w, h, search));
        }
    }

    // the slider keeps its own mouse handling; its first box is the track, all circles share the place of the knob
    @WrapOperation(method = {SLIDER, SLIDER_ANUBIS}, at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addRectFilled(FFFFIF)V", ordinal = 0), require = 0, remap = false)
    private static void caesar$track(ImDrawList dl, float x1, float y1, float x2, float y2, int color, float rounding, Operation<Void> original) {
        if (LiquidWidgets.on()) {
            LiquidWidgets.track(x1, y1, x2, y2);
        } else {
            original.call(dl, x1, y1, x2, y2, color, rounding);
        }
    }

    @WrapOperation(method = {SLIDER, SLIDER_ANUBIS}, at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addRectFilled(FFFFIF)V", ordinal = 1), require = 0, remap = false)
    private static void caesar$filled(ImDrawList dl, float x1, float y1, float x2, float y2, int color, float rounding, Operation<Void> original) {
        if (!LiquidWidgets.on()) {
            original.call(dl, x1, y1, x2, y2, color, rounding);
        }
    }

    @WrapOperation(method = {SLIDER, SLIDER_ANUBIS}, at = @At(value = "INVOKE", target = "Limgui/ImDrawList;addCircleFilled(FFFII)V"), require = 0, remap = false)
    private static void caesar$knob(ImDrawList dl, float x, float y, float r, int color, int segments, Operation<Void> original) {
        if (LiquidWidgets.on()) {
            LiquidWidgets.knob(x);
        } else {
            original.call(dl, x, y, r, color, segments);
        }
    }

    @Inject(method = {SLIDER, SLIDER_ANUBIS}, at = @At("RETURN"), require = 0, remap = false)
    private static void caesar$slider(CallbackInfoReturnable<Boolean> cir) {
        if (LiquidWidgets.on()) {
            LiquidWidgets.slider();
        }
    }
}
