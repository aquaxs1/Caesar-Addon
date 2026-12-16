package net.caesar.addon.advanced.mixin;

import net.caesar.addon.advanced.modules.BetterSusSettle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Better Sus Chunk: no flag until every chunk that could clear it has been loaded and scanned (see BetterSusSettle). */
@Pseudo
@Mixin(targets = "net/anubis/client/module/impl/render/BetterSusChunkModule", remap = false)
public abstract class BetterSusSettleMixin {
    @Inject(method = "rebuildDisplaySets", at = @At("TAIL"), require = 0, remap = false)
    private void caesar$settle(@org.spongepowered.asm.mixin.injection.Coerce Object level, CallbackInfo ci) {
        BetterSusSettle.filter(this);
    }
}
