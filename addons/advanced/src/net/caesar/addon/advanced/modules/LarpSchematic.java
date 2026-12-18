package net.caesar.addon.advanced.modules;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.class_2246;
import net.minecraft.class_2259;
import net.minecraft.class_2487;
import net.minecraft.class_2499;
import net.minecraft.class_2505;
import net.minecraft.class_2507;
import net.minecraft.class_2512;
import net.minecraft.class_2680;
import net.minecraft.class_7923;

/**
 * A schematic loaded for Larp Base: a box of block states (null = the schematic says nothing there, the real world
 * stays) plus block entity data (chest, sign, banner ...). Reads Litematica (.litematic), Sponge/WorldEdit (.schem,
 * versions 1 to 3) and vanilla structure files (.nbt). Index of (x, y, z) is (y * sizeZ + z) * sizeX + x.
 */
public final class LarpSchematic {
    /** Biggest box we accept (blocks), so a huge file cannot freeze the game. */
    private static final long MAX_VOLUME = 6_000_000L;

    public final int sizeX, sizeY, sizeZ;
    public final class_2680[] states;
    public final Map<Integer, class_2487> blockEntities = new HashMap<>();

    private LarpSchematic(int sx, int sy, int sz) {
        if ((long) sx * sy * sz > MAX_VOLUME || sx <= 0 || sy <= 0 || sz <= 0) {
            throw new IllegalArgumentException("schematic too big or empty: " + sx + "x" + sy + "x" + sz);
        }
        this.sizeX = sx;
        this.sizeY = sy;
        this.sizeZ = sz;
        this.states = new class_2680[sx * sy * sz];
    }

    public int index(int x, int y, int z) {
        return (y * this.sizeZ + z) * this.sizeX + x;
    }

    /** Count of blocks that are not air. */
    public int solidCount() {
        int n = 0;
        for (class_2680 s : this.states) {
            if (s != null && !s.method_26215()) {
                n++;
            }
        }
        return n;
    }

    public static LarpSchematic load(Path file) throws Exception {
        class_2487 root;
        try (InputStream in = Files.newInputStream(file)) {
            root = class_2507.method_10629(in, class_2505.method_53898());
        }
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".litematic")) {
            return litematic(root);
        }
        if (name.endsWith(".nbt")) {
            return structure(root);
        }
        return sponge(root);
    }

    // ---- block states ----

    private static class_2680 fromTag(class_2487 tag) {
        try {
            class_2680 s = class_2512.method_10681(class_7923.field_41175, tag);
            return voidToNull(s);
        } catch (Throwable t) {
            return null;
        }
    }

    private static class_2680 fromString(String text) {
        try {
            return voidToNull(class_2259.method_41957(class_7923.field_41175, text, false).comp_622());
        } catch (Throwable t) {
            return null; // block unknown in this version
        }
    }

    /** Structure void means "leave the world as it is". */
    private static class_2680 voidToNull(class_2680 s) {
        return s == null || s.method_26204() == class_2246.field_10369 ? null : s;
    }

    // ---- Litematica ----

    private static LarpSchematic litematic(class_2487 root) {
        class_2487 regions = root.method_68568("Regions");
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (String key : regions.method_10541()) {
            class_2487 r = regions.method_68568(key);
            int[] p = vec(r.method_68568("Position")), s = vec(r.method_68568("Size"));
            for (int a = 0; a < 3; a++) {
                int lo = p[a] + (s[a] < 0 ? s[a] + 1 : 0), hi = lo + Math.abs(s[a]) - 1;
                if (a == 0) { minX = Math.min(minX, lo); maxX = Math.max(maxX, hi); }
                if (a == 1) { minY = Math.min(minY, lo); maxY = Math.max(maxY, hi); }
                if (a == 2) { minZ = Math.min(minZ, lo); maxZ = Math.max(maxZ, hi); }
            }
        }
        if (minX == Integer.MAX_VALUE) {
            throw new IllegalArgumentException("no regions in litematic");
        }
        LarpSchematic out = new LarpSchematic(maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1);
        for (String key : regions.method_10541()) {
            class_2487 r = regions.method_68568(key);
            int[] p = vec(r.method_68568("Position")), s = vec(r.method_68568("Size"));
            int sx = Math.abs(s[0]), sy = Math.abs(s[1]), sz = Math.abs(s[2]);
            int ox = p[0] + (s[0] < 0 ? s[0] + 1 : 0) - minX;
            int oy = p[1] + (s[1] < 0 ? s[1] + 1 : 0) - minY;
            int oz = p[2] + (s[2] < 0 ? s[2] + 1 : 0) - minZ;
            class_2499 paletteTag = r.method_68569("BlockStatePalette");
            class_2680[] palette = new class_2680[paletteTag.size()];
            for (int i = 0; i < palette.length; i++) {
                palette[i] = fromTag(paletteTag.method_68582(i));
            }
            long[] data = r.method_10565("BlockStates").orElse(new long[0]);
            int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(Math.max(1, palette.length - 1)));
            long mask = (1L << bits) - 1L;
            long volume = (long) sx * sy * sz;
            for (long i = 0; i < volume; i++) {
                long start = i * bits;
                int si = (int) (start >>> 6), ei = (int) ((start + bits - 1) >>> 6), off = (int) (start & 63);
                if (ei >= data.length) {
                    break;
                }
                long v = si == ei ? (data[si] >>> off) & mask : ((data[si] >>> off) | (data[ei] << (64 - off))) & mask;
                if (v >= palette.length) {
                    continue;
                }
                int x = (int) (i % sx), z = (int) ((i / sx) % sz), y = (int) (i / ((long) sx * sz));
                class_2680 st = palette[(int) v];
                if (st != null) {
                    out.states[out.index(ox + x, oy + y, oz + z)] = st;
                }
            }
            class_2499 tiles = r.method_68569("TileEntities");
            for (int i = 0; i < tiles.size(); i++) {
                class_2487 t = tiles.method_68582(i);
                int x = t.method_68083("x", 0), y = t.method_68083("y", 0), z = t.method_68083("z", 0);
                if (x >= 0 && y >= 0 && z >= 0 && x < sx && y < sy && z < sz) {
                    out.blockEntities.put(out.index(ox + x, oy + y, oz + z), t);
                }
            }
        }
        return out;
    }

    private static int[] vec(class_2487 t) {
        return new int[] {t.method_68083("x", 0), t.method_68083("y", 0), t.method_68083("z", 0)};
    }

    // ---- Sponge / WorldEdit .schem ----

    private static LarpSchematic sponge(class_2487 root) {
        class_2487 s = root.method_10562("Schematic").orElse(root);
        int version = s.method_68083("Version", 2);
        LarpSchematic out = new LarpSchematic(s.method_68565("Width", (short) 0) & 0xFFFF,
            s.method_68565("Height", (short) 0) & 0xFFFF, s.method_68565("Length", (short) 0) & 0xFFFF);
        class_2487 blocks = version >= 3 ? s.method_68568("Blocks") : s;
        class_2487 paletteTag = blocks.method_68568("Palette");
        Map<Integer, class_2680> palette = new HashMap<>();
        for (String key : paletteTag.method_10541()) {
            palette.put(paletteTag.method_68083(key, -1), fromString(key));
        }
        byte[] data = (version >= 3 ? blocks.method_10547("Data") : s.method_10547("BlockData")).orElse(new byte[0]);
        int i = 0, pos = 0, total = out.states.length;
        while (pos < data.length && i < total) {
            int value = 0, shift = 0;
            byte b;
            do {
                b = data[pos++];
                value |= (b & 0x7F) << shift;
                shift += 7;
            } while ((b & 0x80) != 0 && pos < data.length);
            out.states[i++] = palette.get(value); // same (y, z, x) order as ours
        }
        class_2499 tiles = version >= 3 ? blocks.method_68569("BlockEntities")
            : s.method_10554("BlockEntities").orElse(s.method_68569("TileEntities"));
        for (int t = 0; t < tiles.size(); t++) {
            class_2487 e = tiles.method_68582(t);
            int[] p = e.method_10561("Pos").orElse(null);
            if (p == null || p.length < 3) {
                continue;
            }
            class_2487 nbt = e.method_10562("Data").orElse(e).method_10553();
            e.method_10558("Id").ifPresent(id -> nbt.method_10582("id", id));
            if (p[0] >= 0 && p[1] >= 0 && p[2] >= 0 && p[0] < out.sizeX && p[1] < out.sizeY && p[2] < out.sizeZ) {
                out.blockEntities.put(out.index(p[0], p[1], p[2]), nbt);
            }
        }
        return out;
    }

    // ---- vanilla structure .nbt ----

    private static LarpSchematic structure(class_2487 root) {
        class_2499 size = root.method_68569("size");
        LarpSchematic out = new LarpSchematic(size.method_68576(0, 0), size.method_68576(1, 0), size.method_68576(2, 0));
        class_2499 paletteTag = root.method_10554("palette").orElse(null);
        if (paletteTag == null) {
            class_2499 palettes = root.method_68569("palettes");
            paletteTag = palettes.size() > 0 ? palettes.method_10603(0).orElse(new class_2499()) : new class_2499();
        }
        class_2680[] palette = new class_2680[paletteTag.size()];
        for (int i = 0; i < palette.length; i++) {
            palette[i] = fromTag(paletteTag.method_68582(i));
        }
        class_2499 blocks = root.method_68569("blocks");
        for (int i = 0; i < blocks.size(); i++) {
            class_2487 b = blocks.method_68582(i);
            class_2499 p = b.method_68569("pos");
            int x = p.method_68576(0, -1), y = p.method_68576(1, -1), z = p.method_68576(2, -1);
            int st = b.method_68083("state", -1);
            if (x < 0 || y < 0 || z < 0 || x >= out.sizeX || y >= out.sizeY || z >= out.sizeZ || st < 0 || st >= palette.length) {
                continue;
            }
            int idx = out.index(x, y, z);
            out.states[idx] = palette[st];
            b.method_10562("nbt").ifPresent(n -> out.blockEntities.put(idx, n));
        }
        return out;
    }
}
