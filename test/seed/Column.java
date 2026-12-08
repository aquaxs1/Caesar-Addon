package test;

import java.nio.file.Path;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.registry.Registries;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettesFactory;
import net.minecraft.world.chunk.ProtoChunk;
import net.caesar.addon.advanced.seed.SeedWorld;

/** Prints expected vs received (optionally hidden) blocks of one column. */
public class Column {
    public static void main(String[] a) throws Exception {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        long seed = Long.parseLong(a[0]);
        int x = Integer.parseInt(a[2]), z = Integer.parseInt(a[3]), y0 = Integer.parseInt(a[4]), y1 = Integer.parseInt(a[5]);
        String mode = a[6];
        SeedWorld w = SeedWorld.create(seed, Path.of("/tmp/w/seed/work"));
        PalettesFactory pf = PalettesFactory.fromRegistryManager(w.registries);
        ChunkSection[] got = Validate.read(Path.of(a[1]), x >> 4, z >> 4, HeightLimitView.create(-64, 384), pf);
        ChunkSection[] raw = Validate.read(Path.of(a[1]), x >> 4, z >> 4, HeightLimitView.create(-64, 384), pf);
        if (!mode.equals("none")) HideTest.hide(got, mode);
        ProtoChunk exp = w.terrainCached(x >> 4, z >> 4);
        for (int y = y1; y >= y0; y--) {
            int s = (y + 64) >> 4;
            var e = exp.getSection(s).getBlockState(x & 15, (y + 64) & 15, z & 15);
            var r = got[s].getBlockState(x & 15, (y + 64) & 15, z & 15);
            var o = raw[s].getBlockState(x & 15, (y + 64) & 15, z & 15);
            System.out.printf("%4d exp %-22s recv %-22s real %-22s opaque=%s%n", y, Registries.BLOCK.getId(e.getBlock()).getPath(), Registries.BLOCK.getId(r.getBlock()).getPath(), Registries.BLOCK.getId(o.getBlock()).getPath(), o.isOpaque());
        }
        System.exit(0);
    }
}
