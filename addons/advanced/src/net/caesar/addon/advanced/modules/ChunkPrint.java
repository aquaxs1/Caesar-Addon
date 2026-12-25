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
 *
 * Not thread safe: one reader per thread, its buffers are reused.
 */
final class ChunkPrint {
    private static final int CELLS = 4096;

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
    /** Entries that tell of a change. */
    int entries;
    /**
     * Sections above and below Y 0 that still carry what the world generator filled them with first: this chunk was made just now, nobody has ever
     * been here. Chunks from disk never have one.
     */
    int rawHigh, rawLow;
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
        this.entries = 0;
        this.rawHigh = 0;
        this.rawLow = 0;
        this.traces.clear();
        this.has.clear();
        this.oddCount = 0;
        if (this.cells.length < sectionCount) {
            this.cells = new short[sectionCount][CELLS];
            this.palettes = new int[sectionCount][];
        }
        try {
            for (int s = 0; s < sectionCount; s++) {
                this.at += 2; // number of blocks that are not air
                this.section(s);
                this.skipBiomes();
            }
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
        int latest = -1, found = 0, deep = this.lowest + s < 0 ? this.states.blocks() : 0;
        boolean generated = false;
        for (int i = 0; i < palette.length; i++) {
            int block = this.states.block(palette[i]) + deep;
            this.has.set(block);
            boolean unused = first[i] == Integer.MAX_VALUE;
            if (!unused && first[i] > latest) {
                latest = first[i];
                continue;
            }
            found++;
            this.tell(block, s);
            if (unused) {
                generated |= i <= 1 && this.states.isFiller(palette[i]);
                if (this.states.isMade(palette[i], deep > 0)) {
                    this.traces.add(new Trace(block, this.states.name(palette[i]), this.lowest + s));
                }
            }
        }
        if (generated) {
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
