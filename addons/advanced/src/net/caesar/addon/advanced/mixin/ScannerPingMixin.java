package net.caesar.addon.advanced.mixin;

import java.util.List;
import net.caesar.addon.advanced.modules.FlagReasons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chunk Scanner: no ping for finds below "Ping & Tracer From %", see {@link FlagReasons#pings}. */
@Pseudo
@Mixin(targets = "net/anubis/client/module/impl/render/ChunkScannerModule", remap = false)
public abstract class ScannerPingMixin {
    @Inject(method = "announce", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void caesar$onlySure(List<?> finds, CallbackInfo ci) {
        if (!FlagReasons.pings(this, finds)) {
            ci.cancel();
        }
    }
}
