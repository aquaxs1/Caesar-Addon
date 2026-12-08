package test;

import java.nio.file.Path;
import net.caesar.addon.advanced.seed.SeedDiff;
import net.caesar.addon.advanced.seed.SeedWorld;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettesFactory;

/** Runs SeedDiff over server chunks and prints what it finds. */
public class DiffTest {
    public static void main(String[] a) throws Exception {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        long seed = Long.parseLong(a[0]);
        Path regionDir = Path.of(a[1]);
        int x0 = Integer.parseInt(a[2]), z0 = Integer.parseInt(a[3]), x1 = Integer.parseInt(a[4]), z1 = Integer.parseInt(a[5]);
        SeedWorld w = SeedWorld.create(seed, Path.of("/tmp/w/seed/work"));
        PalettesFactory pf = PalettesFactory.fromRegistryManager(w.registries);
        HeightLimitView hv = HeightLimitView.create(-64, 384);
        long t = System.currentTimeMillis();
        int chunks = 0, findings = 0, match = 0, cols = 0;
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                ChunkSection[] got = Validate.read(regionDir, cx, cz, hv, pf);
                if (got == null) continue;
                chunks++;
                SeedDiff.Report rep = SeedDiff.diff(w, cx, cz, got, null);
                match += rep.surfaceMatch();
                cols += rep.surfaceColumns();
                for (SeedDiff.Finding f : rep.findings()) {
                    findings++;
                    System.out.printf("chunk %d,%d: %s %.1f pts at %d %d %d%s%n", cx, cz, f.reason(), f.points(), f.x(), f.y(), f.z(), f.strong() ? " STRONG" : "");
                }
            }
        }
        for (String q : new String[]{"42 -39 57", "73 -22 -9", "30 40 30"}) {
            String[] p = q.split(" ");
            System.out.println("spawner " + q + " natural=" + w.isNaturalSpawner(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])));
        }
        System.out.printf("%d chunks, %d findings, surface match %.1f%%, %d ms%n", chunks, findings, 100.0 * match / Math.max(1, cols), System.currentTimeMillis() - t);
        System.exit(0);
    }
}
