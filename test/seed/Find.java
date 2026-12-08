package test;

import java.nio.file.Path;
import net.caesar.addon.advanced.seed.SeedWorld;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.ProtoChunk;

/** Lists geodes and deep-water spots in an area (to pick test spots). */
public class Find {
    public static void main(String[] a) throws Exception {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        SeedWorld w = SeedWorld.create(Long.parseLong(a[0]), Path.of("/tmp/w/seed/work"));
        int x0 = Integer.parseInt(a[1]), z0 = Integer.parseInt(a[2]), x1 = Integer.parseInt(a[3]), z1 = Integer.parseInt(a[4]);
        int water = 0;
        for (int cx = x0; cx <= x1; cx++) for (int cz = z0; cz <= z1; cz++) {
            for (var g : w.featuresOf(cx, cz).geodes()) System.out.println("geode " + g.origin().toShortString() + " shell " + g.shell().size());
            for (var s : w.featuresOf(cx, cz).spawners()) System.out.println("dungeon " + s.toShortString());
            ProtoChunk c = w.terrainCached(cx, cz);
            for (int dx = 0; dx < 16 && water < 6; dx += 4) for (int dz = 0; dz < 16 && water < 6; dz += 4) {
                int x = (cx << 4) + dx, z = (cz << 4) + dz;
                if (c.getBlockState(new BlockPos(x, 62, z)).getFluidState().isStill() && c.getBlockState(new BlockPos(x, 57, z)).getFluidState().isStill()) {
                    System.out.println("deep water at " + x + " " + z);
                    water++;
                }
            }
        }
        System.exit(0);
    }
}
