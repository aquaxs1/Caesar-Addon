package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

/**
 * Reads the block data of one chunk packet the way the server wrote it, for {@link BaseRadarModule}.
 *
 * Each 16x16x16 section comes with a list of its block states and, for every block, a number in that list. A section that
 * was just read from disk lists its states in the order in which they first turn up, and only those that are there. From then on
 * every new state goes to the end of the list and states that are gone stay in it. So an entry nothing points to, or one that is out of
 * order, means: this section changed after it was loaded, before you came. Nobody near, no change: without a player no chunk ticks.
 * Ores and plain stone are left out of this, because servers with an anti-xray swap them; everything else keeps its place there too.
 * Where a server covers up the ground as a whole ({@link #covers}), blocks are missing that are still in the list. There only what no cover can explain counts.
 *
 * Not thread safe: one reader per thread, its buffers are reused.
 */
final class ChunkPrint {
    private static final int CELLS = 4096;
    /** No section has this many kinds of ore and ground by nature. */
    private static final int PADDING = 16;
    /** Highest section such structures reach. Further up their stones are the walls of a base. */
    static final int STRUCTURE_TOP = 1;
    /** Below this height is what lies under the ground or the sea. */
    static final int DEEP_TOP = 40;

    /** A block players use that is listed without being there: gone since the chunk was loaded, or hidden by the server. id: its number as in {@link #has}. */
    record Trace(int id, String name, int sectionY) {
    }

    private final RadarStates states;
    private short[][] cells = new short[0][];
    private int[][] palettes = new int[0][];
    private int sections, lowest;
    private int at;
    private byte[] data;

    /** Sections with a block history, by index from the lowest section. */
    long changed;
    /** Sections where trees, patches of stone, flowing water and the like are new: the world generator finished this chunk only now. */
    long laid;
    /** Entries that tell of a change. */
    int entries;
    /**
     * Sections above and below Y 0 that still carry what the world generator filled them with first: this chunk was made just now, nobody has ever
     * been here. Chunks from disk never have one.
     */
    int rawHigh, rawLow;
    /** Nearly every section above Y 0 has a history: these lists were written by the world generator and not by somebody who lives here. */
    boolean disorder;
    final List<Trace> traces = new ArrayList<>();
    /**
     * Which blocks the chunk has and which of them tell of a change, as numbers of {@link RadarStates#block}, those below Y 0 counted on from
     * {@link RadarStates#blocks}. A server that alters blocks before it sends them makes a block tell of a change everywhere.
     */
    final BitSet has = new BitSet();
    /** The telling blocks, and per block the sections as bits. */
    int[] odd = new int[16];
    long[] oddSections = new long[16];
    int oddCount;
    /** Set before reading: this server covers up ground, also in this chunk. */
    boolean covers;
    /** Every section below Y 0 came as one and the same block. The world generator never makes that. */
    boolean blank;
    /** Machines and storage blocks that stand there to be seen, and how many there are: kind << 24 | y from the bottom of the world << 8 | z << 4 | x, see {@link RadarStates#gear}. */
    int[] places = new int[64];
    int placeCount;
    /** What nature does not have down there, see {@link RadarStates#worth}: its place as above without the kind, and its state. */
    int[] deep = new int[64], deepStates = new int[64];
    int deepCount;
    /** Part of a trial chamber, an ancient city or a stronghold: machines and chests in it are not built by players. Or part of a village, that has some as well. */
    boolean structure, village;

    ChunkPrint(RadarStates states) {
        this.states = states;
    }

    /** False when the data does not look like chunk data; the fields are then worthless. */
    boolean read(byte[] bytes, int lowestSection, int sectionCount) {
        this.data = bytes;
        this.at = 0;
        this.lowest = lowestSection;
        this.sections = sectionCount;
        this.changed = 0L;
        this.laid = 0L;
        this.entries = 0;
        this.rawHigh = 0;
        this.rawLow = 0;
        this.traces.clear();
        this.has.clear();
        this.oddCount = 0;
        this.blank = false;
        this.structure = false;
        this.village = false;
        this.placeCount = 0;
        this.deepCount = 0;
        if (this.cells.length < sectionCount) {
            this.cells = new short[sectionCount][CELLS];
            this.palettes = new int[sectionCount][];
        }
        try {
            int listed = 0, odd = 0, plain = 0;
            for (int s = 0; s < sectionCount; s++) {
                this.at += 2; // number of blocks that are not air
                this.section(s);
                this.skipBiomes();
                this.gear(s);
                if (lowestSection + s < 0 && this.palettes[s] != null && this.palettes[s].length == 1 && this.states.isCover(this.palettes[s][0])) {
                    plain++;
                    this.blank = plain == -lowestSection;
                }
                if (lowestSection + s >= 0 && this.palettes[s] != null && this.palettes[s].length > 1) {
                    listed++;
                    odd += (this.changed >> s & 1L) != 0L ? 1 : 0;
                }
            }
            this.disorder = odd >= 3 && odd >= 0.6 * listed;
            return this.at <= bytes.length;
        } catch (RuntimeException e) {
            return false;
        } finally {
            this.data = null;
        }
    }

    private void section(int s) {
        int bits = this.data[this.at++] & 255;
        short[] out = this.cells[s];
        if (bits == 0) {
            this.palettes[s] = new int[]{this.varInt()};
            Arrays.fill(out, (short) 0);
            return;
        }
        if (bits > 8) {
            // no list: every block carries its state number itself
            this.palettes[s] = null;
            this.unpack(bits, out, null);
            return;
        }
        int[] palette = new int[this.varInt()];
        for (int i = 0; i < palette.length; i++) {
            palette[i] = this.varInt();
        }
        int[] first = new int[palette.length];
        Arrays.fill(first, Integer.MAX_VALUE);
        this.unpack(Math.max(4, bits), out, first);
        this.palettes[s] = palette;
        this.history(s, palette, first);
    }

    private void unpack(int bits, short[] out, int[] first) {
        int perLong = 64 / bits, mask = (1 << bits) - 1;
        for (int n = 0; n < CELLS; ) {
            long word = 0L;
            for (int i = 0; i < 8; i++) {
                word = word << 8 | this.data[this.at++] & 255;
            }
            for (int k = 0; k < perLong && n < CELLS; k++, n++, word >>>= bits) {
                int v = (int) word & mask;
                out[n] = (short) v;
                if (first != null && v < first.length && first[v] == Integer.MAX_VALUE) {
                    first[v] = n;
                }
            }
        }
    }

    private void history(int s, int[] palette, int[] first) {
        int latest = -1, found = 0, deep = this.lowest + s < 0 ? this.states.blocks() : 0, listed = this.padding(palette);
        boolean raw = false, covered = this.covers || this.blank; // raw: the filling is listed first and no longer there
        for (int i = 0; i < palette.length; i++) {
            int block = this.states.block(palette[i]) + deep;
            this.has.set(block);
            boolean unused = first[i] == Integer.MAX_VALUE;
            if (unused && this.states.isMade(palette[i], deep > 0)) {
                this.traces.add(new Trace(block, this.states.name(palette[i]), this.lowest + s));
            }
            int place = covered ? this.earliest(s, palette, i, first[i], latest) : unused || first[i] <= latest || listed >= 0 && i >= listed ? -1 : first[i];
            raw |= unused && place < 0 && i <= 1 && listed < 0 && this.states.isFiller(palette[i]);
            if (this.states.isMasked(palette[i])) {
                continue;
            }
            if (place >= 0) {
                latest = place;
                continue;
            }
            found++;
            this.tell(block, s);
            if (this.states.isLaid(palette[i])) {
                this.laid |= 1L << s;
            }
        }
        if (listed >= 0 ? found >= 3 && this.madeWith(palette) : raw && found > 0) {
            if (deep == 0) {
                this.rawHigh++;
            } else {
                this.rawLow++;
            }
        }
        if (found > 0) {
            this.changed |= 1L << s;
            this.entries += found;
        }
    }

    /**
     * The first block after the last one where this entry can have been when the list was written: a place that shows it, or one that is covered up now.
     * -1: there is none, so the entry came later.
     */
    private int earliest(int s, int[] palette, int entry, int shown, int last) {
        boolean cover = this.states.isCover(palette[entry]); // where it is to be seen it may itself be the cover
        if (!cover && shown <= last) {
            return -1;
        }
        short[] cells = this.cells[s];
        int end = cover || shown == Integer.MAX_VALUE ? CELLS : shown;
        for (int n = last + 1; n < end; n++) {
            int v = cells[n];
            if (v < palette.length && this.states.isCover(palette[v])) {
                return n;
            }
        }
        return cover || shown == Integer.MAX_VALUE ? -1 : shown;
    }

    /** Counts what players build with, as far as it can be seen. */
    private void gear(int s) {
        int[] palette = this.palettes[s];
        int top = isDeep(this.lowest, s << 4) ? DEEP_TOP - this.lowest * 16 << 8 : 0;
        if (palette != null) {
            boolean any = false;
            for (int id : palette) {
                any |= this.states.gear(id) != RadarStates.NONE || top > 0 && this.states.worth(id) > 0;
                this.structure |= this.states.isStructure(id) && this.lowest + s <= STRUCTURE_TOP;
                this.village |= this.states.isVillageMark(id);
            }
            if (!any) {
                return;
            }
        }
        short[] cells = this.cells[s];
        for (int n = 0; n < CELLS; n++) {
            int v = cells[n] & 0xFFFF, id = palette == null ? v : v < palette.length ? palette[v] : -1, place = s << 12 | n;
            byte kind = this.states.gear(id);
            if (kind != RadarStates.NONE) {
                if (this.placeCount == this.places.length) {
                    this.places = Arrays.copyOf(this.places, this.placeCount * 2);
                }
                this.places[this.placeCount++] = kind << 24 | place;
            }
            if (place < top && this.states.worth(id) > 0) {
                if (this.deepCount == this.deep.length) {
                    this.deep = Arrays.copyOf(this.deep, this.deepCount * 2);
                    this.deepStates = Arrays.copyOf(this.deepStates, this.deepCount * 2);
                }
                this.deep[this.deepCount] = place;
                this.deepStates[this.deepCount++] = id;
            }
        }
    }

    /** y counts from the bottom of the world. Only the overworld goes below Y 0, and there nature has none of these blocks this far down. */
    static boolean isDeep(int lowestSection, int y) {
        return lowestSection < 0 && y + lowestSection * 16 < DEEP_TOP;
    }

    /**
     * An anti-xray that mixes ores into the ground adds all of them to every list, right behind the states read from disk. Whatever comes after
     * them came later. Gives the place of the last one, or -1 when the list is a plain one.
     */
    private int padding(int[] palette) {
        int ores = 0, last = -1;
        for (int i = 0; i < palette.length; i++) {
            if (this.states.isMasked(palette[i])) {
                ores++;
                last = i;
            }
        }
        return ores >= PADDING ? last : -1;
    }

    /** With such an anti-xray a section made just now starts with its filling and then these ores; one from disk starts with what is in it. */
    private boolean madeWith(int[] palette) {
        int run = 0;
        while (1 + run < palette.length && this.states.isMasked(palette[1 + run])) {
            run++;
        }
        return run >= PADDING;
    }

    private void tell(int block, int section) {
        int i = 0;
        while (i < this.oddCount && this.odd[i] != block) {
            i++;
        }
        if (i == this.oddCount) {
            if (i == this.odd.length) {
                this.odd = Arrays.copyOf(this.odd, i * 2);
                this.oddSections = Arrays.copyOf(this.oddSections, i * 2);
            }
            this.odd[i] = block;
            this.oddSections[i] = 0L;
            this.oddCount++;
        }
        this.oddSections[i] |= 1L << section;
    }

    private void skipBiomes() {
        int bits = this.data[this.at++] & 255;
        if (bits == 0) {
            this.varInt();
            return;
        }
        if (bits <= 3) {
            for (int n = this.varInt(); n > 0; n--) {
                this.varInt();
            }
        }
        int perLong = 64 / bits;
        this.at += (64 + perLong - 1) / perLong * 8;
    }

    private int varInt() {
        int value = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            byte b = this.data[this.at++];
            value |= (b & 127) << shift;
            if (b >= 0) {
                break;
            }
        }
        return value;
    }

    int sections() {
        return this.sections;
    }

    int lowestSection() {
        return this.lowest;
    }

    /** State number at a place in the chunk; y counts from the bottom of the world, outside of it there is -1. */
    int state(int x, int y, int z) {
        int s = y >> 4;
        if (y < 0 || s >= this.sections) {
            return -1;
        }
        int v = this.cells[s][(y & 15) << 8 | z << 4 | x] & 0xFFFF;
        int[] palette = this.palettes[s];
        return palette == null ? v : v < palette.length ? palette[v] : -1;
    }

    /** The states listed for a section, or null when it has no list. */
    int[] palette(int s) {
        return this.palettes[s];
    }

    short[] cells(int s) {
        return this.cells[s];
    }
}
