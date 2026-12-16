package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.lang.reflect.Field;
import net.minecraft.class_1923;
import net.minecraft.class_310;
import net.minecraft.class_638;

/**
 * Better Sus Chunk flagged chunks near the edge of what the client had loaded: a chunk next to evidence was flagged
 * before the chunks around it had arrived, and when they arrived and showed normal activity the flag vanished again.
 * Now a chunk only stays flagged once every chunk within the simulation distance around it is loaded and scanned,
 * so the flags that show are the ones that hold.
 */
public final class BetterSusSettle {
    private static Field primary, scanned, simDistance, lock;
    private static boolean broken;

    private BetterSusSettle() {
    }

    public static void filter(Object module) {
        if (broken) {
            return;
        }
        try {
            if (primary == null) {
                Class<?> c = module.getClass();
                primary = field(c, "primary");
                scanned = field(c, "scanned");
                simDistance = field(c, "simDistance");
                lock = field(c, "lock");
            }
            class_638 level = class_310.method_1551().field_1687;
            LongSet flagged = (LongSet) primary.get(module);
            if (level == null || flagged == null || flagged.isEmpty()) {
                return;
            }
            Object sim = simDistance.get(module);
            int r = (int) (float) (Float) sim.getClass().getMethod("get").invoke(sim);
            LongSet done = (LongSet) scanned.get(module);
            LongOpenHashSet kept = new LongOpenHashSet();
            synchronized (lock.get(module)) {
                LongIterator it = flagged.iterator();
                while (it.hasNext()) {
                    long key = it.nextLong();
                    if (settled(level, done, class_1923.method_8325(key), class_1923.method_8332(key), r)) {
                        kept.add(key);
                    }
                }
            }
            if (kept.size() != flagged.size()) {
                primary.set(module, kept);
            }
        } catch (Throwable e) {
            broken = true; // a different build of the module: leave it as it is
        }
    }

    private static boolean settled(class_638 level, LongSet done, int cx, int cz, int r) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (!level.method_8393(cx + dx, cz + dz) || !done.contains(class_1923.method_8331(cx + dx, cz + dz))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static Field field(Class<?> c, String name) throws NoSuchFieldException {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }
}
