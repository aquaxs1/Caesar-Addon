package test;

import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettesFactory;
import net.caesar.addon.advanced.seed.SeedWorld;

/** Lists received solid blocks with six solid neighbours in one section after hiding. */
public class Enclosed {
    public static void main(String[] a) throws Exception {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        int cx = Integer.parseInt(a[1]), cz = Integer.parseInt(a[2]), sec = Integer.parseInt(a[3]);
        SeedWorld w = SeedWorld.create(Long.parseLong(a[0]), Path.of("/tmp/w/seed/work"));
        PalettesFactory pf = PalettesFactory.fromRegistryManager(w.registries);
        ChunkSection[] got = Validate.read(Path.of("/tmp/w/seed/server/world/region"), cx, cz, HeightLimitView.create(-64, 384), pf);
        HideTest.hide(got, "air");
        Map<String, Integer> kinds = new TreeMap<>();
        int n = 0;
        for (int y = sec * 16; y < sec * 16 + 16; y++) for (int z = 1; z < 15; z++) for (int x = 1; x < 15; x++) {
            if (!solid(got, x, y, z)) continue;
            if (solid(got, x - 1, y, z) && solid(got, x + 1, y, z) && solid(got, x, y, z - 1) && solid(got, x, y, z + 1) && solid(got, x, y - 1, z) && solid(got, x, y + 1, z)) {
                BlockState st = got[y >> 4].getBlockState(x, y & 15, z);
                kinds.merge(Registries.BLOCK.getId(st.getBlock()).getPath() + " y" + (y - 64), 1, Integer::sum);
                if (n++ < 10) System.out.println("enclosed " + Registries.BLOCK.getId(st.getBlock()).getPath() + " at " + ((cx << 4) + x) + " " + (y - 64) + " " + ((cz << 4) + z));
            }
        }
        System.out.println(kinds);
        System.exit(0);
    }

    static boolean solid(ChunkSection[] s, int x, int y, int z) {
        BlockState st = s[y >> 4].getBlockState(x, y & 15, z);
        return !st.isAir() && st.getFluidState().isEmpty() && !st.getCollisionShape(net.minecraft.world.EmptyBlockView.field_12294, net.minecraft.util.math.BlockPos.ORIGIN).isEmpty();
    }
}
