package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tells when a mob was loaded, from its entity number. The server counts all entities of all worlds with one counter and gives out the next
 * number whenever one is spawned or a chunk with it is loaded. The highest number seen at each moment is where the counter stood then, so a lower one is older.
 *
 * Some servers hand out made up numbers instead. With a counter the animals of a herd or a chunk follow each other closely, made up numbers are spread
 * over the whole range and never do. Until some came close together this clock tells nothing.
 */
final class IdClock {
    private static final int MAX_POINTS = 720;
    /** Plugins make up numbers for holograms and the like, mostly huge ones. */
    private static final int HIGHEST = 1_500_000_000;
    private static final double MIN_SECONDS = 4.0;
    /** The least age of what is older than your visit to this server. */
    private static final double BEFORE_SECONDS = 60.0;
    /** Numbers looked at to tell a counter from made up ones, and how close two of them are when a counter gave them out one after the other. */
    private static final int SAMPLE = 64, CLOSE = 2000;
    /** From so many close ones on it is a counter, after so many without that it is none. */
    private static final int COUNTER = 3, MADE_UP = 8;

    private record Point(long at, int id) {
    }

    /** Where the counter stood, oldest first. */
    private final List<Point> points = new ArrayList<>();
    /** A number far above the rest waits for others next to it. */
    private int oddId, oddCount;
    /** The first numbers seen on this server, sorted. */
    private final int[] sample = new int[SAMPLE];
    private int sampled;
    /** How many of them have another one close by. */
    private int close;

    void reset() {
        this.points.clear();
        this.oddCount = 0;
        this.sampled = 0;
        this.close = 0;
    }

    void seen(int id, long now, boolean counted) {
        if (!counted || id <= 0) {
            return;
        }
        this.sample(id);
        if (id > HIGHEST) {
            return;
        }
        if (this.points.isEmpty()) {
            this.points.add(new Point(now, id));
            return;
        }
        Point last = this.points.get(this.points.size() - 1);
        if (id <= last.id) {
            return;
        }
        double seconds = Math.max(1.0, (now - last.at) / 1000.0), allowed = 5000.0 + 20.0 * Math.max(100.0, this.rate()) * seconds;
        if (id - last.id > allowed) {
            if (this.oddCount == 0 || Math.abs((long) id - this.oddId) > allowed) {
                this.oddId = id;
                this.oddCount = 0;
            }
            if (++this.oddCount < 4) {
                return;
            }
        }
        this.oddCount = 0;
        if (now - last.at < 500L && this.points.size() > 1) {
            this.points.set(this.points.size() - 1, new Point(last.at, id));
        } else {
            this.points.add(new Point(now, id));
        }
        if (this.points.size() > MAX_POINTS) {
            // keep the old ones at half the detail
            for (int i = this.points.size() / 2; i > 0; i -= 2) {
                this.points.remove(i);
            }
        }
    }

    private void sample(int id) {
        if (this.sampled == SAMPLE || this.close >= COUNTER) {
            return;
        }
        int at = Arrays.binarySearch(this.sample, 0, this.sampled, id);
        if (at >= 0) {
            return; // the same mob again
        }
        at = -at - 1;
        System.arraycopy(this.sample, at, this.sample, at + 1, this.sampled - at);
        this.sample[at] = id;
        this.sampled++;
        this.close = 0;
        for (int i = 0; i < this.sampled; i++) {
            if (i > 0 && this.sample[i] - this.sample[i - 1] <= CLOSE || i + 1 < this.sampled && this.sample[i + 1] - this.sample[i] <= CLOSE) {
                this.close++;
            }
        }
    }

    /** The numbers come from a counter. */
    boolean counts() {
        return this.close >= COUNTER;
    }

    /** The server makes the numbers up, so they tell nothing. */
    boolean madeUp() {
        return this.sampled >= MADE_UP && !this.counts();
    }

    /** New entities per second, over the whole time on this server; 0 while unknown. */
    double rate() {
        if (this.points.size() < 2) {
            return 0.0;
        }
        Point a = this.points.get(0), b = this.points.get(this.points.size() - 1);
        double seconds = (b.at - a.at) / 1000.0;
        return seconds < MIN_SECONDS ? 0.0 : (b.id - a.id) / seconds;
    }

    /** Seconds between the moment an entity got its number and the given time; negative when it came later, NaN when nobody can tell. */
    double ageAt(int id, long time) {
        if (this.points.isEmpty() || id > HIGHEST || !this.counts()) {
            return Double.NaN;
        }
        Point first = this.points.get(0), last = this.points.get(this.points.size() - 1);
        if (id >= first.id) {
            if (id > last.id) {
                return Double.NaN;
            }
            int lo = 0, hi = this.points.size() - 1;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (this.points.get(mid).id >= id) {
                    hi = mid;
                } else {
                    lo = mid + 1;
                }
            }
            Point p = this.points.get(lo);
            if (lo == 0) {
                return (time - p.at) / 1000.0;
            }
            // between two points the counter ran evenly
            Point before = this.points.get(lo - 1);
            double part = (double) (id - before.id) / Math.max(1, p.id - before.id);
            return (time - before.at - part * (p.at - before.at)) / 1000.0;
        }
        // it was there before you joined, so somebody else had it loaded; for how long shows once the counter has moved on a little
        double rate = this.rate();
        return (time - first.at) / 1000.0 + Math.max(BEFORE_SECONDS, rate <= 0.0 ? 0.0 : Math.min(172_800.0, (first.id - id) / rate));
    }
}
