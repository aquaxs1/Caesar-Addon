package net.caesar.addon.advanced.mixin;

import net.anubis.client.gui.ThemeImages;
import net.anubis.client.module.ClientModule;
import org.spongepowered.asm.mixin.Mixin;

/** Has no code of its own: it brings its targets to SwapPlugin, which opens the methods this addon calls. */
@Mixin(value = {ClientModule.class, ThemeImages.class}, remap = false)
public abstract class OpenMixin {
}
