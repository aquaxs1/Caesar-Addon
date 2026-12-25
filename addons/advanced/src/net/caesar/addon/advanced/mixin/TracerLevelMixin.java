package net.caesar.addon.advanced.mixin;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.caesar.addon.advanced.modules.FlagReasons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Sus Chunk Finder and Chunk Scanner: tracers only to chunks from "Ping & Tracer From %" on, see {@link FlagReasons#traced}. */
@Pseudo
@Mixin(targets = {"net/anubis/client/module/impl/render/SusChunkFinderModule", "net/anubis/client/module/impl/render/ChunkScannerModule"}, remap = false)
public abstract class TracerLevelMixin {
    @ModifyArg(method = "onRender3D", at = @At(value = "INVOKE", target = "Lnet/anubis/client/util/ChunkAreas;drawTracers(Lit/unimi/dsi/fastutil/longs/LongSet;DI)V"), index = 0, require = 0, remap = false)
    private LongSet caesar$onlySure(LongSet chunks) {
        return FlagReasons.traced(this, chunks);
    }
}
