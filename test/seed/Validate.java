package test;

import java.io.DataInputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import net.caesar.addon.advanced.seed.SeedWorld;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettesFactory;
import net.minecraft.world.chunk.ProtoChunk;
import net.minecraft.world.chunk.SerializedChunk;
import net.minecraft.world.storage.RegionFile;
import net.minecraft.world.storage.StorageKey;

/** Generates chunks with SeedWorld and compares them with a vanilla server's region files. */
public class Validate {
    public static void main(String[] a) throws Exception {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        long seed = Long.parseLong(a[0]);
        Path regionDir = Path.of(a[1]);
        int x0 = Integer.parseInt(a[2]), z0 = Integer.parseInt(a[3]), x1 = Integer.parseInt(a[4]), z1 = Integer.parseInt(a[5]);
        long t = System.currentTimeMillis();
        SeedWorld w = SeedWorld.create(seed, Path.of("/tmp/w/seed/work"));
        System.out.println("world ready " + (System.currentTimeMillis() - t) + " ms");
        PalettesFactory pf = PalettesFactory.fromRegistryManager(w.registries);
        HeightLimitView hv = HeightLimitView.create(-64, 384);
        Map<String, Long> confusion = new HashMap<>();
        long[][] cat = new long[4][4];
        long same = 0, total = 0, genMs = 0, chunks = 0;
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                ChunkSection[] got = read(regionDir, cx, cz, hv, pf);
                if (got == null) continue;
                long g0 = System.nanoTime();
                ProtoChunk exp = w.terrain(cx, cz);
                genMs += (System.nanoTime() - g0) / 1_000_000;
                chunks++;
                long cs = 0, ct = 0;
                for (int i = 0; i < 24; i++) {
                    ChunkSection es = exp.getSection(i);
                    ChunkSection gs = got[i];
                    if (gs == null) continue;
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                        BlockState e = es.getBlockState(x, y, z);
                        BlockState g = gs.getBlockState(x, y, z);
                        int ec = cat(e), gc = cat(g);
                        cat[ec][gc]++;
                        String en = base(e), gn = base(g);
                        total++;
                        ct++;
                        if (en.equals(gn)) {
                            same++;
                            cs++;
                        } else confusion.merge(en + " -> " + gn, 1L, Long::sum);
                    }
                }
                if (a.length > 6) System.out.printf("chunk %d %d: %.2f%% same%n", cx, cz, 100.0 * cs / Math.max(1, ct));
            }
        }
        System.out.printf("times ms: structures %d noise %d surface %d carve %d%n", SeedWorld.TIMES[0]/1000000, SeedWorld.TIMES[1]/1000000, SeedWorld.TIMES[2]/1000000, SeedWorld.TIMES[3]/1000000);
        System.out.printf("chunks %d, avg gen %d ms, exact(base) %.3f%%%n", chunks, genMs / Math.max(1, chunks), 100.0 * same / Math.max(1, total));
        String[] n = {"AIR", "WATER", "LAVA", "SOLID"};
        for (int i = 0; i < 4; i++) {
            StringBuilder sb = new StringBuilder("exp " + n[i] + ":");
            for (int j = 0; j < 4; j++) sb.append(' ').append(n[j]).append('=').append(cat[i][j]);
            System.out.println(sb);
        }
        TreeMap<Long, String> top = new TreeMap<>();
        confusion.forEach((k, v) -> top.put(-v * 1000 - (k.hashCode() & 511), k));
        int i = 0;
        for (var e : top.entrySet()) {
            System.out.println("  " + (-e.getKey() / 1000) + "  " + e.getValue());
            if (++i >= 45) break;
        }
        w.close();
        System.exit(0);
    }

    static int cat(BlockState s) {
        if (s.isAir()) return 0;
        String id = Registries.BLOCK.getId(s.getBlock()).getPath();
        if (id.equals("water") || id.equals("bubble_column")) return 1;
        if (id.equals("lava")) return 2;
        return 3;
    }

    static String base(BlockState s) {
        String id = Registries.BLOCK.getId(s.getBlock()).getPath();
        if (id.equals("cave_air") || id.equals("void_air")) return "air";
        if (id.startsWith("deepslate_") && id.endsWith("_ore")) return "deepslate";
        if (id.endsWith("_ore")) return "stone";
        return id;
    }

    static ChunkSection[] read(Path dir, int cx, int cz, HeightLimitView hv, PalettesFactory pf) throws Exception {
        Path file = dir.resolve("r." + (cx >> 5) + "." + (cz >> 5) + ".mca");
        if (!file.toFile().exists() || file.toFile().length() == 0) return null;
        try (RegionFile rf = new RegionFile(new StorageKey("v", World.OVERWORLD, "chunk"), file, dir, false)) {
            DataInputStream in = rf.getChunkInputStream(new ChunkPos(cx, cz));
            if (in == null) return null;
            NbtCompound nbt;
            try (in) {
                nbt = NbtIo.readCompound(in);
            }
            String status = nbt.getString("Status", "");
            if (!status.endsWith("full")) return null;
            SerializedChunk sc = SerializedChunk.fromNbt(hv, pf, nbt);
            ChunkSection[] out = new ChunkSection[24];
            for (SerializedChunk.SectionData sd : sc.comp_2959()) {
                int idx = sd.comp_2963() + 4;
                if (idx >= 0 && idx < 24) out[idx] = sd.comp_2964();
            }
            return out;
        }
    }
}
