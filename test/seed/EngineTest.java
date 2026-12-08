package test;

import java.nio.file.Path;
import net.caesar.addon.advanced.seed.SeedDiff;
import net.caesar.addon.advanced.seed.SeedEngine;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettesFactory;

/** Drives SeedEngine like the module does: submit chunks, poll reports. */
public class EngineTest {
    public static void main(String[] a) throws Exception {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        long seed = SeedEngine.parseSeed(a[0]);
        Path regionDir = Path.of(a[1]);
        int threads = Integer.parseInt(a[2]);
        long t = System.currentTimeMillis();
        SeedEngine e = SeedEngine.get(seed, Path.of("/tmp/w/seed/work"), threads);
        while (!e.ready()) {
            if (e.error() != null) throw new IllegalStateException(e.error());
            Thread.sleep(50);
        }
        System.out.println("engine ready " + (System.currentTimeMillis() - t) + " ms");
        PalettesFactory pf = PalettesFactory.fromRegistryManager(e.world().registries);
        HeightLimitView hv = HeightLimitView.create(-64, 384);
        int n = 0;
        t = System.currentTimeMillis();
        for (int cx = -8; cx <= 7; cx++) for (int cz = -8; cz <= 7; cz++) {
            ChunkSection[] got = Validate.read(regionDir, cx, cz, hv, pf);
            if (got == null) continue;
            ChunkSection[] copy = new ChunkSection[got.length];
            for (int i = 0; i < got.length; i++) copy[i] = got[i] == null ? null : got[i].copy();
            e.submit(cx, cz, copy, null, cx * cx + cz * cz);
            n++;
        }
        e.naturalSpawner(30, 40, 30);
        e.naturalSpawner(42, -39, 57);
        while (e.pending() > 0) Thread.sleep(100);
        Thread.sleep(300);
        System.out.println(n + " chunks in " + (System.currentTimeMillis() - t) + " ms with " + threads + " threads; busy " + e.busyMillis());
        int f = 0;
        for (int cx = -8; cx <= 7; cx++) for (int cz = -8; cz <= 7; cz++) {
            SeedDiff.Report r = e.report(ChunkPos.toLong(cx, cz));
            if (r != null) f += r.findings().size();
        }
        System.out.println("findings " + f + "; spawner 30,40,30 natural=" + e.naturalSpawner(30, 40, 30) + "; 42,-39,57 natural=" + e.naturalSpawner(42, -39, 57));
        e.describe(65).forEach(System.out::println);
        System.exit(0);
    }
}
