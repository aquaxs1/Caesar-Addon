package net.caesar.addon.advanced.modules;

import java.util.Comparator;
import java.util.List;
import net.minecraft.class_310;
import net.minecraft.class_34;
import net.minecraft.class_437;

/** The singleplayer world that was played last, for the "go on" button of the title screen. Read in the background. */
final class LastWorld {
    private static volatile String id, name;
    private static volatile long played;
    private static volatile boolean looking;

    private LastWorld() {
    }

    /** Looks through the saves again. */
    static void look() {
        if (looking) {
            return;
        }
        looking = true;
        class_310 mc = class_310.method_1551();
        Thread t = new Thread(() -> {
            try {
                List<class_34> all = mc.method_1586().method_43417(mc.method_1586().method_235()).join();
                class_34 last = all.stream().filter(w -> !w.method_33784() && w.method_54552()).max(Comparator.comparingLong(class_34::method_249)).orElse(null);
                played = last == null ? 0 : last.method_249();
                name = last == null ? null : TitleKit.strip(last.method_252());
                id = last == null ? null : last.method_248();
            } catch (Throwable e) {
                id = null; // no saves folder yet or unreadable: no button
            } finally {
                looking = false;
            }
        }, "caesar-last-world");
        t.setDaemon(true);
        t.start();
    }

    /** Name of the world, null when there is none. */
    static String name() {
        String n = name;
        return id == null || n == null || n.isBlank() ? null : n;
    }

    static String since() {
        long min = Math.max(0, (System.currentTimeMillis() - played) / 60000);
        return min < 2 ? "just now" : min < 60 ? min + " min ago" : min < 48 * 60 ? min / 60 + " h ago" : min / (24 * 60) + " days ago";
    }

    /** Queued like the menu's own buttons, so the screen does not change in the middle of a frame. */
    static void open() {
        String world = id;
        class_310 mc = class_310.method_1551();
        class_437 back = mc.field_1755;
        if (world != null) {
            mc.method_63588(() -> mc.method_41735().method_57784(world, () -> mc.method_1507(back)));
        }
    }
}
