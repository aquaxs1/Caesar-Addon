package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.List;

/**
 * Tells when a mob was loaded, from its entity number. The server counts all entities of all worlds with one counter and gives out the next
 * number whenever one is spawned or a chunk with it is loaded. The highest number seen at each moment is where the counter stood then, so a lower one is older.
 */
final class IdClock {
    private static final int MAX_POINTS = 720;
    /** Plugins make up numbers for holograms and the like, mostly huge ones. */
    private static final int HIGHEST = 1_500_000_000;
    private static final double MIN_SECONDS = 4.0;
    /** The least age of what is older than your visit to this server. */
    private static final double BEFORE_SECONDS = 60.0;

    private record Point(long at, int id) {
    }

    /** Where the counter stood, oldest first. */
    private final List<Point> points = new ArrayList<>();
    /** A number far above the rest waits for others next to it. */
    private int oddId, oddCount;

    void reset() {
        this.points.clear();
        this.oddCount = 0;
    }

    void seen(int id, long now, boolean counted) {
        if (!counted || id <= 0 || id > HIGHEST) {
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
        if (this.points.isEmpty() || id > HIGHEST) {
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
