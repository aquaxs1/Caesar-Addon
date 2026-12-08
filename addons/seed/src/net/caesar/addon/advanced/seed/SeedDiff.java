package net.caesar.addon.advanced.seed;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.state.property.Properties;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EmptyBlockView;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ProtoChunk;

/**
 * Compares what the server sent for a chunk with what the seed says was generated there.
 * Differences that natural generation cannot explain (structures and space-making features are
 * simulated, decoration blocks are ignored) are grouped into findings: dug tunnels and rooms,
 * placed blocks, drained or filled water, mined geodes.
 *
 * <p>Only what the server really sent is judged. Servers that hide the underground (anti-xray that
 * sends hidden space as air or fills it with stone) are recognised per section: missing blocks count
 * only where the section came in full or where the spot is open to the sky, so hidden space is never
 * mistaken for a dug tunnel and nothing hidden is revealed.
 */
public final class SeedDiff {
    public static final byte OPEN = 1, WATER = 2, LAVA = 3, SOLID = 4;
    private static final int FLAG_DECOR = 8, FLAG_FALLING = 16, FLAG_FLUID_MADE = 32, FLAG_SOIL = 64;
    /** Received block is plain "air": what breaking a block leaves. World generation leaves cave_air in carved space. */
    private static final int FLAG_PLAIN_AIR = 128;
    /** Light passes through: air, fluids, glass, leaves and other non-opaque blocks. */
    private static final int FLAG_CLEAR = 256;
    /** Plain underground stone, what anti-xray plugins fill hidden space with. */
    private static final int FLAG_FILLER = 512;

    public record Finding(String reason, float points, int x, int y, int z, boolean strong, String kind) {
    }

    /**
     * @param surfaceMatch weighted agreement of ground height and cave air with the seed, out of surfaceColumns
     * @param structure    generated structure (not mineshafts) with a piece in or right next to this chunk, or null
     * @param foreign      the ground here does not look like this seed (other generator or a reshaped area): no findings
     * @param revealed     sections whose underground the server sent in full
     */
    public record Report(int cx, int cz, List<Finding> findings, int surfaceMatch, int surfaceColumns, int dugBlocks, boolean slime,
                         String structure, boolean foreign, int revealed, long millis) {
    }

    private static final Map<BlockState, Integer> INFO = new ConcurrentHashMap<>();

    /** Category of a block for the comparison, with flag bits for decoration/falling/fluid-made blocks. */
    static int info(BlockState state) {
        Integer cached = INFO.get(state);
        if (cached != null) return cached;
        int v = classify(state);
        INFO.put(state, v);
        return v;
    }

    private static int classify(BlockState state) {
        String id = Registries.BLOCK.getId(state.getBlock()).getPath();
        int flags = 0;
        if (decoration(id)) flags |= FLAG_DECOR;
        if (id.equals("sand") || id.equals("red_sand") || id.equals("gravel") || id.startsWith("suspicious_") || id.endsWith("concrete_powder")
                || id.equals("powder_snow") || id.equals("snow")) flags |= FLAG_FALLING;
        if (id.equals("stone") || id.equals("cobblestone") || id.equals("obsidian") || id.equals("basalt") || id.equals("cobbled_deepslate")
                || id.equals("magma_block")) flags |= FLAG_FLUID_MADE;
        if (id.equals("dirt") || id.equals("coarse_dirt") || id.equals("podzol") || id.equals("rooted_dirt") || id.equals("grass_block")
                || id.equals("mycelium") || id.equals("mud") || id.equals("muddy_mangrove_roots")) flags |= FLAG_SOIL;
        if (id.equals("air")) flags |= FLAG_PLAIN_AIR;
        if (filler(id, state)) flags |= FLAG_FILLER;
        if (state.isAir()) return OPEN | FLAG_CLEAR | flags;
        if (id.equals("ice") || id.equals("packed_ice") || id.equals("blue_ice") || id.equals("frosted_ice")) return WATER | FLAG_CLEAR | flags | FLAG_DECOR;
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) return (fluid.isIn(FluidTags.field_15518) ? LAVA : WATER) | FLAG_CLEAR | flags;
        boolean noCollision, clear;
        try {
            noCollision = state.getCollisionShape(EmptyBlockView.field_12294, BlockPos.ORIGIN).isEmpty();
        } catch (Throwable t) {
            noCollision = false;
        }
        try {
            clear = !state.isOpaque();
        } catch (Throwable t) {
            clear = false;
        }
        return (noCollision ? OPEN | FLAG_CLEAR : SOLID | (clear ? FLAG_CLEAR : 0)) | flags;
    }

    /** Blocks that trees, plants, geodes, dripstone, icebergs and other decoration put into open space. */
    private static boolean decoration(String id) {
        if (id.endsWith("_leaves") || id.endsWith("_log") || id.endsWith("_wood") && !id.startsWith("stripped") || id.endsWith("mushroom_block")
                || id.equals("mushroom_stem") || id.endsWith("coral_block") || id.endsWith("_coral") || id.endsWith("_coral_fan") || id.endsWith("_coral_wall_fan")
                || id.contains("amethyst") || id.contains("sculk") || id.contains("dripstone") || id.contains("dripleaf") || id.contains("azalea")
                || id.contains("moss") || id.contains("mangrove_roots") || id.endsWith("_bud") || id.startsWith("infested_")) return true;
        return switch (id) {
            case "calcite", "smooth_basalt", "bee_nest", "cactus", "bamboo", "pumpkin", "melon", "snow_block", "snow", "powder_snow", "ice",
                 "packed_ice", "blue_ice", "mossy_cobblestone", "bone_block", "cocoa", "lily_pad", "sea_pickle", "turtle_egg", "clay", "mud",
                 "creaking_heart", "pale_moss_block", "pale_moss_carpet", "sweet_berry_bush", "vine", "glow_lichen", "hanging_roots",
                 "pointed_dripstone", "dripstone_block", "tuff", "magma_block", "obsidian", "crying_obsidian", "spawner", "chest", "cobweb",
                 "firefly_bush", "bush", "leaf_litter", "cactus_flower", "dried_kelp_block", "sugar_cane", "kelp", "kelp_plant" -> true;
            default -> false;
        };
    }

    /** Natural stone a server may send in place of hidden space. Rotated deepslate is only ever placed by players. */
    private static boolean filler(String id, BlockState state) {
        return switch (id) {
            case "stone", "tuff", "granite", "diorite", "andesite", "netherrack", "end_stone", "bedrock" -> true;
            case "deepslate" -> !state.contains(Properties.AXIS) || state.get(Properties.AXIS).isVertical();
            default -> false;
        };
    }

    static int cat(int info) {
        return info & 7;
    }

    // ------------------------------------------------------------------------------------------

    private static int index(int sy, int y, int z, int x) {
        return ((sy << 4 | y) << 8) | z << 4 | x;
    }

    /**
     * @param received the client's sections of the chunk, index 0 = Y -64 (may contain nulls)
     * @param ignore   block positions to leave out (our own digging), may be null
     */
    public static Report diff(SeedWorld world, int cx, int cz, ChunkSection[] received, LongSet ignore) {
        long start = System.currentTimeMillis();
        ProtoChunk exp = world.terrainCached(cx, cz);
        int sections = Math.min(24, received.length);
        int size = 24 * 4096;
        short[] e = new short[size];
        short[] r = new short[size];
        boolean[] present = new boolean[24], blank = new boolean[24], masked = new boolean[24];
        for (int s = 0; s < sections; s++) {
            ChunkSection rs = received[s];
            ChunkSection es = exp.getSection(s);
            if (rs == null) continue;
            present[s] = true;
            int expSolid = 0, expOpen = 0, filledOpen = 0;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        int i = index(s, y, z, x);
                        int ei = info(es.getBlockState(x, y, z));
                        int ri = info(rs.getBlockState(x, y, z));
                        e[i] = (short) ei;
                        r[i] = (short) ri;
                        int ec = ei & 7, rc = ri & 7;
                        if (ec == SOLID) {
                            expSolid++;
                        } else if (ec == OPEN) {
                            expOpen++;
                            if (rc == SOLID) filledOpen++;
                        }
                    }
                }
            }
            // a section sent as air (server hides it) or filled with solid blocks (server masks caves) says nothing about players
            blank[s] = rs.isEmpty() && expSolid > 256;
            masked[s] = expOpen >= 64 && filledOpen > expOpen * 0.5;
        }

        // Solid blocks with solid blocks on all six sides. A server that hides the underground never sends them,
        // so a section that has (most of) them came in full and its missing blocks are really missing.
        int[] expInner = new int[24], recInner = new int[24];
        for (int y = 1; y < 383; y++) {
            int s = y >> 4;
            if (!present[s]) continue;
            for (int z = 1; z < 15; z++) {
                for (int x = 1; x < 15; x++) {
                    int i = (y << 8) | z << 4 | x;
                    if (enclosed(e, i)) expInner[s]++;
                    if (enclosed(r, i)) recInner[s]++;
                }
            }
        }
        boolean[] inner = new boolean[24];
        for (int s = 0; s < 24; s++) {
            inner[s] = present[s] && !blank[s] && expInner[s] >= 256 && recInner[s] >= expInner[s] * 0.35f;
        }
        boolean[] revealed = new boolean[24];
        int revealedCount = 0;
        for (int s = 0; s < 24; s++) {
            // a section dug out almost completely is still trusted when the sections around it came in full
            revealed[s] = present[s] && !blank[s] && !masked[s] && (inner[s] || s > 0 && s < 23 && inner[s - 1] && inner[s + 1]);
            if (revealed[s]) revealedCount++;
        }
        // per column: from which height up only light-passing blocks were received (open to the sky, so never hidden)
        int[] skyFloor = new int[256];
        for (int c = 0; c < 256; c++) {
            int y = 383;
            while (y >= 0 && clear(r[(y << 8) | c])) y--;
            skyFloor[c] = y + 1;
        }

        // Seed check: land surface height per column (sea level water says nothing about the seed)
        // plus whether the generated cave air below the surface is open in the received chunk too.
        int columns = 0, matching = 0, same = 0, lower = 0;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int eTop = top(e, x, z, true, blank), rTop = top(r, x, z, false, blank);
                if (eTop < 0 || rTop < 0) continue;
                if ((e[(eTop << 8) | z << 4 | x] & 7) == WATER) continue;
                columns += 4;
                int d = rTop - eTop;
                if (Math.abs(d) <= 1) {
                    matching += 4;
                    same++;
                } else if (d < 0) {
                    lower++;
                }
                int caves = 0, open = 0;
                for (int y = eTop - 3; y >= 0 && caves < 64; y--) {
                    int i = (y << 8) | z << 4 | x;
                    if (!revealed[y >> 4] || (e[i] & 7) != OPEN) continue;
                    caves++;
                    if ((r[i] & 7) != SOLID) open++;
                }
                if (caves > 0) {
                    columns += 4;
                    matching += Math.round(4.0f * open / caves);
                }
            }
        }
        // Ground lower than the seed says almost everywhere (built-up columns do not count): another generator or version
        boolean foreign = same + lower >= 96 && same < (same + lower) * 0.35f;

        // candidates
        IntArrayList dug = new IntArrayList(), built = new IntArrayList(), drained = new IntArrayList(), filled = new IntArrayList();
        for (int i = 0; i < size; i++) {
            int s = i >> 12;
            if (!present[s] || blank[s]) continue;
            int ei = e[i], ri = r[i];
            int ec = ei & 7, rc = ri & 7;
            if (ec == rc || rc == 0) continue;
            // missing blocks only count where the server cannot have hidden them
            boolean seen = revealed[s] || (i >> 8) >= skyFloor[i & 255];
            if (ec == SOLID && rc == OPEN) {
                // only plain air counts: a broken block leaves "air", generated hollows are "cave_air"
                if (seen && (ei & FLAG_FALLING) == 0 && (ri & FLAG_PLAIN_AIR) != 0 && !aboveFallenPile(r, i)) dug.add(i);
            } else if (ec == OPEN && rc == SOLID) {
                if (!masked[s] && (ri & (FLAG_DECOR | FLAG_FALLING)) == 0 && touches(r, i, OPEN) && !soilUnderTree(r, i)) built.add(i);
            } else if (ec == WATER && rc == OPEN) {
                if (seen && (ri & FLAG_PLAIN_AIR) != 0) drained.add(i);
            } else if (ec == WATER && rc == SOLID) {
                if (!masked[s] && (ri & (FLAG_DECOR | FLAG_FALLING)) == 0) filled.add(i);
            }
        }
        // lava and water make stone, cobblestone and obsidian on their own
        filterFluidMade(built, r, e);
        filterFluidMade(filled, r, e);

        int baseX = cx << 4, baseZ = cz << 4;
        if (ignore != null && !ignore.isEmpty()) {
            removeIgnored(dug, ignore, baseX, baseZ);
            removeIgnored(built, ignore, baseX, baseZ);
            removeIgnored(drained, ignore, baseX, baseZ);
            removeIgnored(filled, ignore, baseX, baseZ);
        }
        String structure = null;
        List<StructureStart> starts = world.startsTouching(cx, cz);
        if (!starts.isEmpty()) {
            structure = structureIn(world, starts, baseX, baseZ);
            if (!dug.isEmpty() || !built.isEmpty() || !drained.isEmpty() || !filled.isEmpty()) {
                List<int[]> boxes = structureBoxes(world, starts, baseX, baseZ);
                if (!boxes.isEmpty()) {
                    removeInside(dug, boxes, baseX, baseZ);
                    removeInside(built, boxes, baseX, baseZ);
                    removeInside(drained, boxes, baseX, baseZ);
                    removeInside(filled, boxes, baseX, baseZ);
                }
            }
        }

        List<Finding> findings = new ArrayList<>();
        Map<SeedFeatures.Geode, int[]> mined = new HashMap<>();
        if (!dug.isEmpty() || !built.isEmpty() || !drained.isEmpty() || !filled.isEmpty()) {
            List<SeedFeatures.Result> features = world.featuresAround(cx, cz);
            if (!features.isEmpty()) {
                Long2ObjectOpenHashMap<BlockState> overlay = new Long2ObjectOpenHashMap<>();
                for (SeedFeatures.Result result : features) overlay.putAll(result.changes());
                explain(dug, overlay, r, baseX, baseZ, features, mined);
                explain(built, overlay, r, baseX, baseZ, null, null);
                explain(drained, overlay, r, baseX, baseZ, null, null);
                explain(filled, overlay, r, baseX, baseZ, null, null);
            }
        }

        int dugTotal = 0;
        for (int[] cluster : clusters(dug)) {
            if (cluster.length < 6) continue;
            dugTotal += cluster.length;
            findings.add(dugFinding(cluster, baseX, baseZ));
        }
        for (int[] cluster : clusters(built)) {
            if (cluster.length < 3 || mostlyFiller(cluster, r)) continue;
            findings.add(builtFinding(cluster, received, baseX, baseZ));
        }
        for (int[] cluster : clusters(drained)) {
            if (cluster.length < 6) continue;
            int[] c = centre(cluster);
            float pts = 4.0f + Math.min(6.0f, cluster.length / 20.0f);
            findings.add(new Finding("drained water (" + cluster.length + ")", pts, baseX + c[0], c[1] - 64, baseZ + c[2], cluster.length >= 60, "drained"));
        }
        for (int[] cluster : clusters(filled)) {
            if (cluster.length < 6 || mostlyFiller(cluster, r)) continue;
            int[] c = centre(cluster);
            float pts = 2.0f + Math.min(4.0f, cluster.length / 15.0f);
            findings.add(new Finding("filled water (" + cluster.length + ")", pts, baseX + c[0], c[1] - 64, baseZ + c[2], false, "filled"));
        }
        for (Map.Entry<SeedFeatures.Geode, int[]> m : mined.entrySet()) {
            int missing = m.getValue()[0];
            if (missing < 4) continue;
            BlockPos at = m.getKey().origin();
            float pts = 3.0f + Math.min(3.0f, missing / 20.0f);
            findings.add(new Finding("mined geode (" + missing + " blocks)", pts, at.getX(), at.getY(), at.getZ(), false, "geode"));
        }
        if (foreign) {
            findings.clear();
            dugTotal = 0;
        }
        return new Report(cx, cz, findings, matching, columns, dugTotal, world.isSlimeChunk(cx, cz), structure, foreign, revealedCount,
                System.currentTimeMillis() - start);
    }

    private static boolean clear(int v) {
        return (v & 7) == 0 || (v & FLAG_CLEAR) != 0;
    }

    /** Opaque solid ground (no decoration such as trees) with opaque solid blocks on all six sides. */
    private static boolean enclosed(short[] d, int i) {
        return (d[i] & FLAG_DECOR) == 0 && opaque(d[i]) && opaque(d[i - 1]) && opaque(d[i + 1]) && opaque(d[i - 16]) && opaque(d[i + 16])
                && opaque(d[i - 256]) && opaque(d[i + 256]);
    }

    private static boolean opaque(int v) {
        return (v & 7) == SOLID && (v & FLAG_CLEAR) == 0;
    }

    /** Highest non-open block of a column (decoration skipped in what the server sent), -1 if none. */
    private static int top(short[] data, int x, int z, boolean expected, boolean[] blank) {
        for (int y = 383; y >= 0; y--) {
            if (blank[y >> 4]) continue;
            int v = data[(y << 8) | z << 4 | x];
            int c = v & 7;
            if (c == OPEN || c == 0) continue;
            if (!expected && (v & FLAG_DECOR) != 0) continue;
            return y;
        }
        return -1;
    }

    /** Gravel or sand that generated above a cave falls when touched and leaves air behind. */
    private static boolean aboveFallenPile(short[] r, int i) {
        for (int j = i - 256, steps = 0; j >= 0 && steps < 64; j -= 256, steps++) {
            int v = r[j];
            if ((v & FLAG_FALLING) != 0) return true;
            int c = v & 7;
            if (c != OPEN && c != WATER) return false;
        }
        return false;
    }

    /** Big trees turn the ground under their trunk into dirt, also where the slope left air. */
    private static boolean soilUnderTree(short[] r, int i) {
        if ((r[i] & FLAG_SOIL) == 0) return false;
        for (int j = i + 256, steps = 0; j < r.length && steps < 3; j += 256, steps++) {
            if ((r[j] & FLAG_DECOR) != 0) return true;
            if ((r[j] & FLAG_SOIL) == 0) return false;
        }
        return false;
    }

    private static boolean touches(short[] data, int i, int category) {
        int x = i & 15, z = i >> 4 & 15, y = i >> 8;
        if (x > 0 && (data[i - 1] & 7) == category) return true;
        if (x < 15 && (data[i + 1] & 7) == category) return true;
        if (z > 0 && (data[i - 16] & 7) == category) return true;
        if (z < 15 && (data[i + 16] & 7) == category) return true;
        if (y > 0 && (data[i - 256] & 7) == category) return true;
        return y < 383 && (data[i + 256] & 7) == category;
    }

    private static void filterFluidMade(IntArrayList list, short[] r, short[] e) {
        list.removeIf((int i) -> (r[i] & FLAG_FLUID_MADE) != 0 && nearFluid(r, e, i));
    }

    private static boolean nearFluid(short[] r, short[] e, int i) {
        int x0 = i & 15, z0 = i >> 4 & 15, y0 = i >> 8;
        for (int dy = -2; dy <= 2; dy++) {
            int y = y0 + dy;
            if (y < 0 || y > 383) continue;
            for (int dz = -2; dz <= 2; dz++) {
                int z = z0 + dz;
                if (z < 0 || z > 15) continue;
                for (int dx = -2; dx <= 2; dx++) {
                    int x = x0 + dx;
                    if (x < 0 || x > 15) continue;
                    int j = (y << 8) | z << 4 | x;
                    int rc = r[j] & 7, ec = e[j] & 7;
                    if (rc == LAVA || ec == LAVA || rc == WATER || ec == WATER) return true;
                }
            }
        }
        return false;
    }

    /** Most of the cluster is plain stone: an anti-xray fill or natural rock, not something a player built. */
    private static boolean mostlyFiller(int[] cluster, short[] r) {
        int filler = 0;
        for (int i : cluster) {
            if ((r[i] & FLAG_FILLER) != 0) filler++;
        }
        return filler * 5 >= cluster.length * 4;
    }

    private static void removeIgnored(IntArrayList list, LongSet ignore, int baseX, int baseZ) {
        list.removeIf((int i) -> ignore.contains(BlockPos.asLong(baseX + (i & 15), (i >> 8) - 64, baseZ + (i >> 4 & 15))));
    }

    /** The structure (mineshafts aside, they run under everything) with a piece in or within 8 blocks of this chunk. */
    private static String structureIn(SeedWorld world, List<StructureStart> starts, int minX, int minZ) {
        for (StructureStart start : starts) {
            String name = world.structureName(start);
            if (name.startsWith("mineshaft")) continue;
            for (StructurePiece piece : start.getChildren()) {
                BlockBox b = piece.getBoundingBox();
                if (b.getMaxX() >= minX - 8 && b.getMinX() <= minX + 23 && b.getMaxZ() >= minZ - 8 && b.getMinZ() <= minZ + 23) return name;
            }
        }
        return null;
    }

    /** Structure pieces touching the chunk, grown a little: [minX, minY, minZ, maxX, maxY, maxZ]. */
    private static List<int[]> structureBoxes(SeedWorld world, List<StructureStart> starts, int minX, int minZ) {
        List<int[]> boxes = new ArrayList<>();
        for (StructureStart start : starts) {
            // mineshaft corridors hang chains up to the ceiling of the cave they cross
            int up = world.structureName(start).startsWith("mineshaft") ? 40 : 3;
            for (StructurePiece piece : start.getChildren()) {
                BlockBox b = piece.getBoundingBox();
                if (b.getMaxX() < minX - 4 || b.getMinX() > minX + 19 || b.getMaxZ() < minZ - 4 || b.getMinZ() > minZ + 19) continue;
                boxes.add(new int[]{b.getMinX() - 3, b.getMinY() - 8, b.getMinZ() - 3, b.getMaxX() + 3, b.getMaxY() + up, b.getMaxZ() + 3});
            }
        }
        return boxes;
    }

    private static void removeInside(IntArrayList list, List<int[]> boxes, int baseX, int baseZ) {
        list.removeIf((int i) -> {
            int x = baseX + (i & 15), z = baseZ + (i >> 4 & 15), y = (i >> 8) - 64;
            for (int[] b : boxes) {
                if (x >= b[0] && x <= b[3] && y >= b[1] && y <= b[4] && z >= b[2] && z <= b[5]) return true;
            }
            return false;
        });
    }

    /** Drops differences that simulated features (geodes, dungeons, lava lakes, wells) explain. */
    private static void explain(IntArrayList list, Long2ObjectOpenHashMap<BlockState> overlay, short[] r, int baseX, int baseZ,
                                List<SeedFeatures.Result> features, Map<SeedFeatures.Geode, int[]> mined) {
        list.removeIf((int i) -> {
            long key = BlockPos.asLong(baseX + (i & 15), (i >> 8) - 64, baseZ + (i >> 4 & 15));
            if (features != null) {
                for (SeedFeatures.Result result : features) {
                    for (SeedFeatures.Geode geode : result.geodes()) {
                        if (geode.hollow().contains(key)) return true;
                        if (geode.shell().contains(key)) {
                            int[] m = mined.computeIfAbsent(geode, g -> new int[2]);
                            m[0]++;
                            return true;
                        }
                    }
                }
            }
            BlockState state = overlay.get(key);
            if (state == null) return false;
            int ec = info(state) & 7, rc = r[i] & 7;
            return ec == rc || ec != SOLID && rc != SOLID;
        });
    }

    // ---- clusters ----------------------------------------------------------------------------

    private static List<int[]> clusters(IntArrayList cells) {
        List<int[]> out = new ArrayList<>();
        if (cells.isEmpty()) return out;
        it.unimi.dsi.fastutil.ints.IntOpenHashSet left = new it.unimi.dsi.fastutil.ints.IntOpenHashSet(cells);
        IntArrayList stack = new IntArrayList();
        IntArrayList cluster = new IntArrayList();
        for (int seed : cells) {
            if (!left.remove(seed)) continue;
            cluster.clear();
            stack.add(seed);
            while (!stack.isEmpty()) {
                int i = stack.popInt();
                cluster.add(i);
                int x = i & 15, z = i >> 4 & 15, y = i >> 8;
                if (x > 0 && left.remove(i - 1)) stack.add(i - 1);
                if (x < 15 && left.remove(i + 1)) stack.add(i + 1);
                if (z > 0 && left.remove(i - 16)) stack.add(i - 16);
                if (z < 15 && left.remove(i + 16)) stack.add(i + 16);
                if (y > 0 && left.remove(i - 256)) stack.add(i - 256);
                if (y < 383 && left.remove(i + 256)) stack.add(i + 256);
            }
            out.add(cluster.toIntArray());
        }
        return out;
    }

    /** [x, y(0..383), z] of the cell closest to the cluster's mean. */
    private static int[] centre(int[] cluster) {
        double sx = 0, sy = 0, sz = 0;
        for (int i : cluster) {
            sx += i & 15;
            sz += i >> 4 & 15;
            sy += i >> 8;
        }
        double mx = sx / cluster.length, my = sy / cluster.length, mz = sz / cluster.length;
        int best = cluster[0];
        double bestD = Double.MAX_VALUE;
        for (int i : cluster) {
            double dx = (i & 15) - mx, dy = (i >> 8) - my, dz = (i >> 4 & 15) - mz;
            double d = dx * dx + dy * dy + dz * dz;
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return new int[]{best & 15, best >> 8, best >> 4 & 15};
    }

    private static Finding dugFinding(int[] cluster, int baseX, int baseZ) {
        int minX = 16, maxX = -1, minY = 400, maxY = -1, minZ = 16, maxZ = -1;
        for (int i : cluster) {
            int x = i & 15, z = i >> 4 & 15, y = i >> 8;
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minZ = Math.min(minZ, z);
            maxZ = Math.max(maxZ, z);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        int dx = maxX - minX + 1, dy = maxY - minY + 1, dz = maxZ - minZ + 1;
        int n = cluster.length;
        int horizontal = Math.max(dx, dz);
        int[] c = centre(cluster);
        int y = c[1] - 64;
        String kind;
        float pts;
        boolean strong = false;
        boolean edge = minX == 0 || maxX == 15 || minZ == 0 || maxZ == 15;
        int cross = dx >= dz ? dz * dy : dx * dy;
        if (dy >= 8 && Math.max(dx, dz) <= 3) {
            kind = "dug shaft";
            pts = 1.5f + Math.min(2.0f, dy / 16.0f);
        } else if (horizontal >= 8 && n <= horizontal * 8 || edge && horizontal >= 5 && cross <= 9 && n <= horizontal * 6) {
            // a tunnel crossing chunk borders is cut into pieces; a thin piece at the border still is one
            kind = "dug tunnel";
            pts = 2.5f + Math.min(4.0f, horizontal / 8.0f);
            strong = horizontal >= 14;
        } else if (n >= 40) {
            kind = "dug room";
            pts = 3.0f + Math.min(5.0f, n / 60.0f);
            strong = n >= 150;
        } else {
            kind = "dug pocket";
            pts = 1.0f + Math.min(1.0f, n / 20.0f);
        }
        if (y < 0) pts *= 1.3f;
        return new Finding(kind + " (" + n + ")", pts, baseX + c[0], y, baseZ + c[2], strong, "dug");
    }

    private static Finding builtFinding(int[] cluster, ChunkSection[] received, int baseX, int baseZ) {
        Map<String, Integer> names = new HashMap<>();
        for (int i : cluster) {
            int x = i & 15, z = i >> 4 & 15, y = i >> 8;
            BlockState st = received[y >> 4].getBlockState(x, y & 15, z);
            names.merge(Registries.BLOCK.getId(st.getBlock()).getPath().replace('_', ' '), 1, Integer::sum);
        }
        String top = names.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(2)
                .map(en -> en.getValue() + " " + en.getKey()).reduce((a, b) -> a + ", " + b).orElse("");
        int[] c = centre(cluster);
        int n = cluster.length;
        float pts = 1.5f + Math.min(5.0f, n / 6.0f);
        return new Finding("placed " + top, pts, baseX + c[0], c[1] - 64, baseZ + c[2], n >= 30, "built");
    }

    static final BlockState AIR = Blocks.field_10124.getDefaultState();
}
