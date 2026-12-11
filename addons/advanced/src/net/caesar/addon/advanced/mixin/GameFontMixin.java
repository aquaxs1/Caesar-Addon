package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.GameFontModule;
import net.minecraft.class_11719;
import net.minecraft.class_327;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Font Changer: the text renderer looks up its glyphs through this method, so swapping the font here covers all text. */
@Mixin(class_327.class)
public abstract class GameFontMixin {
    @ModifyVariable(method = "method_72732", at = @At("HEAD"), argsOnly = true, require = 0)
    private class_11719 caesar$gameFont(class_11719 source) {
        return GameFontModule.swap(source);
    }
}
