package test;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.nio.file.Path;
import net.caesar.addon.advanced.seed.SeedDiff;
import net.caesar.addon.advanced.seed.SeedWorld;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettesFactory;

/**
 * Runs SeedDiff on chunks as a server that hides the underground would send them (DonutSMP style, like
 * caesar-testserver "surface" mode): only sky-lit non-opaque cells, fluids connected to them and solids
 * touching them are sent, everything else becomes air ("air" mode), deepslate ("deepslate" mode) or the
 * whole section below Y 0 is blank ("blank" mode). "none" sends everything.
 */
public class HideTest {
    public static void main(String[] a) throws Exception {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        long seed = Long.parseLong(a[0]);
        Path regionDir = Path.of(a[1]);
        int x0 = Integer.parseInt(a[2]), z0 = Integer.parseInt(a[3]), x1 = Integer.parseInt(a[4]), z1 = Integer.parseInt(a[5]);
        String mode = a[6];
        SeedWorld w = SeedWorld.create(seed, Path.of("/tmp/w/seed/work"));
        PalettesFactory pf = PalettesFactory.fromRegistryManager(w.registries);
        HeightLimitView hv = HeightLimitView.create(-64, 384);
        long t = System.currentTimeMillis();
        int chunks = 0, findings = 0, match = 0, cols = 0, foreign = 0, revealed = 0;
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                ChunkSection[] got = Validate.read(regionDir, cx, cz, hv, pf);
                if (got == null) continue;
                chunks++;
                if (!mode.equals("none")) hide(got, mode);
                SeedDiff.Report rep = SeedDiff.diff(w, cx, cz, got, null);
                match += rep.surfaceMatch();
                cols += rep.surfaceColumns();
                revealed += rep.revealed();
                if (rep.foreign()) foreign++;
                for (SeedDiff.Finding f : rep.findings()) {
                    findings++;
                    System.out.printf("chunk %d,%d: %s %.1f pts at %d %d %d%s%n", cx, cz, f.reason(), f.points(), f.x(), f.y(), f.z(), f.strong() ? " STRONG" : "");
                }
            }
        }
        System.out.printf("[%s] %d chunks, %d findings, match %.1f%%, foreign %d, revealed sections %.1f/chunk, %d ms%n", mode, chunks, findings,
                100.0 * match / Math.max(1, cols), foreign, revealed / (double) Math.max(1, chunks), System.currentTimeMillis() - t);
        System.exit(0);
    }

    static void hide(ChunkSection[] s, String mode) {
        int size = 24 * 4096;
        BlockState[] st = new BlockState[size];
        boolean[] clear = new boolean[size];
        for (int i = 0; i < size; i++) {
            int y = i >> 8, z = i >> 4 & 15, x = i & 15;
            ChunkSection sec = s[y >> 4];
            st[i] = sec == null ? Blocks.field_10124.getDefaultState() : sec.getBlockState(x, y & 15, z);
            clear[i] = st[i].isAir() || !st[i].isOpaque();
        }
        if (mode.equals("blank")) {
            for (int sy = 0; sy < 4; sy++) {
                if (s[sy] == null) continue;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) s[sy].setBlockState(x, y, z, Blocks.field_10124.getDefaultState(), false);
            }
            return;
        }
        int[] light = new int[size];
        IntArrayList queue = new IntArrayList();
        for (int c = 0; c < 256; c++) {
            for (int y = 383; y >= 0; y--) {
                int i = (y << 8) | c;
                if (!clear[i]) break;
                light[i] = 15;
                queue.add(i);
            }
        }
        for (int q = 0; q < queue.size(); q++) {
            int i = queue.getInt(q);
            int lv = light[i] - 1;
            if (lv <= 0) continue;
            int x = i & 15, z = i >> 4 & 15, y = i >> 8;
            int[] nb = {x > 0 ? i - 1 : -1, x < 15 ? i + 1 : -1, z > 0 ? i - 16 : -1, z < 15 ? i + 16 : -1, y > 0 ? i - 256 : -1, y < 383 ? i + 256 : -1};
            for (int j : nb) {
                if (j < 0 || !clear[j] || light[j] >= lv) continue;
                light[j] = lv;
                queue.add(j);
            }
        }
        boolean[] visible = new boolean[size];
        IntArrayList fluids = new IntArrayList();
        for (int i = 0; i < size; i++) {
            if (clear[i] && light[i] > 0) {
                visible[i] = true;
                if (!st[i].getFluidState().isEmpty()) fluids.add(i);
            }
        }
        for (int q = 0; q < fluids.size(); q++) {
            int i = fluids.getInt(q);
            int x = i & 15, z = i >> 4 & 15, y = i >> 8;
            int[] nb = {x > 0 ? i - 1 : -1, x < 15 ? i + 1 : -1, z > 0 ? i - 16 : -1, z < 15 ? i + 16 : -1, y > 0 ? i - 256 : -1, y < 383 ? i + 256 : -1};
            for (int j : nb) {
                if (j < 0 || visible[j] || st[j].getFluidState().isEmpty()) continue;
                visible[j] = true;
                fluids.add(j);
            }
        }
        boolean[] shown = visible.clone();
        for (int i = 0; i < size; i++) {
            if (!visible[i] || !clear[i]) continue;
            int x = i & 15, z = i >> 4 & 15, y = i >> 8;
            int[] nb = {x > 0 ? i - 1 : -1, x < 15 ? i + 1 : -1, z > 0 ? i - 16 : -1, z < 15 ? i + 16 : -1, y > 0 ? i - 256 : -1, y < 383 ? i + 256 : -1};
            for (int j : nb) {
                if (j >= 0) shown[j] = true;
            }
        }
        BlockState fill = mode.equals("deepslate") ? net.minecraft.registry.Registries.BLOCK.get(net.minecraft.util.Identifier.of("minecraft", "deepslate")).getDefaultState() : Blocks.field_10124.getDefaultState();
        for (int i = 0; i < size; i++) {
            if (shown[i]) continue;
            int y = i >> 8, z = i >> 4 & 15, x = i & 15;
            ChunkSection sec = s[y >> 4];
            if (sec != null) sec.setBlockState(x, y & 15, z, fill, false);
        }
    }
}
