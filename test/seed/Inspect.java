package test;

import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import net.caesar.addon.advanced.seed.SeedWorld;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettesFactory;
import net.minecraft.world.chunk.ProtoChunk;

/** Prints expected vs received blocks around a position. */
public class Inspect {
    public static void main(String[] a) throws Exception {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        long seed = Long.parseLong(a[0]);
        Path regionDir = Path.of(a[1]);
        int px = Integer.parseInt(a[2]), py = Integer.parseInt(a[3]), pz = Integer.parseInt(a[4]);
        int rad = a.length > 5 ? Integer.parseInt(a[5]) : 6;
        SeedWorld w = SeedWorld.create(seed, Path.of("/tmp/w/seed/work"));
        PalettesFactory pf = PalettesFactory.fromRegistryManager(w.registries);
        HeightLimitView hv = HeightLimitView.create(-64, 384);
        Map<String, Integer> recNames = new TreeMap<>(), diffNames = new TreeMap<>();
        for (int dy = rad; dy >= -rad; dy -= Math.max(1, rad / 3)) {
            int y = py + dy;
            StringBuilder sb = new StringBuilder("y=" + y + "\n");
            for (int z = pz - rad; z <= pz + rad; z++) {
                StringBuilder ex = new StringBuilder(), rc = new StringBuilder();
                for (int x = px - rad; x <= px + rad; x++) {
                    ProtoChunk e = w.terrainCached(x >> 4, z >> 4);
                    ChunkSection[] r = Validate.read(regionDir, x >> 4, z >> 4, hv, pf);
                    BlockState es = e.getBlockState(new BlockPos(x, y, z));
                    BlockState rs = r == null ? null : r[(y + 64) >> 4].getBlockState(x & 15, y & 15, z & 15);
                    ex.append(ch(es));
                    rc.append(rs == null ? '?' : ch(rs));
                    if (rs != null) {
                        String n = Registries.BLOCK.getId(rs.getBlock()).getPath();
                        recNames.merge(n, 1, Integer::sum);
                        if (ch(es) != ch(rs)) diffNames.merge(Registries.BLOCK.getId(es.getBlock()).getPath() + "->" + n, 1, Integer::sum);
                    }
                }
                sb.append(ex).append("   ").append(rc).append('\n');
            }
            System.out.print(sb);
        }
        System.out.println("received: " + recNames);
        System.out.println("diffs: " + diffNames);
        for (StructureStart s : w.startsTouching(px >> 4, pz >> 4)) System.out.println("structure " + w.structureName(s) + " " + s.getBoundingBox());
        for (var r : w.featuresAround(px >> 4, pz >> 4)) {
            for (var g : r.geodes()) System.out.println("geode at " + g.origin() + " shell " + g.shell().size() + " hollow " + g.hollow().size());
            for (var sp : r.spawners()) System.out.println("dungeon spawner " + sp);
            if (!r.lakes().isEmpty()) System.out.println("lake/well blocks " + r.lakes().size());
        }
        System.exit(0);
    }

    static char ch(BlockState s) {
        if (s.isAir()) return '.';
        String n = Registries.BLOCK.getId(s.getBlock()).getPath();
        if (n.equals("water")) return '~';
        if (n.equals("lava")) return 'L';
        if (!s.getFluidState().isEmpty()) return 'w';
        return '#';
    }
}
