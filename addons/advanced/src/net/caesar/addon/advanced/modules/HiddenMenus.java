package net.caesar.addon.advanced.modules;

import net.minecraft.class_1703;
import net.minecraft.class_2561;
import net.minecraft.class_2815;
import net.minecraft.class_310;
import net.minecraft.class_3936;
import net.minecraft.class_437;
import net.minecraft.class_465;
import net.minecraft.class_746;

/**
 * Server menus opened by a background look-up stay hidden: the screen is never shown, but the player's open menu
 * (and so its slots) is the server's, so {@link Menus} can read and click it while you play. Opening a menu of your own
 * during a look-up closes the hidden one first and ends the look-up.
 */
public final class HiddenMenus {
    private static volatile boolean wanted;
    private static volatile boolean interrupted;
    private static volatile class_2561 title;
    private static volatile int syncId = -1;

    private HiddenMenus() {
    }

    /** Starts hiding server menus (look-up thread). */
    static void begin() {
        interrupted = false;
        title = null;
        syncId = -1;
        wanted = true;
    }

    /** Stops hiding; a hidden menu that is still open is closed (game thread). */
    static void end() {
        wanted = false;
        class_746 p = Menus.player();
        if (p != null && syncId >= 0 && p.field_7512 != p.field_7498 && p.field_7512.field_7763 == syncId) {
            drop(p);
        }
        syncId = -1;
        title = null;
        interrupted = false;
    }

    static boolean active() {
        return wanted;
    }

    /** You opened a menu of your own during the look-up. */
    static boolean interrupted() {
        return interrupted;
    }

    /** A hidden menu is open right now (game thread). */
    static boolean open() {
        class_746 p = Menus.player();
        return wanted && syncId >= 0 && p != null && p.field_7512 != p.field_7498 && p.field_7512.field_7763 == syncId;
    }

    /** Closes the hidden menu without touching the screen you have open (chat stays open). */
    static void drop(class_746 p) {
        if (p.field_3944 != null) {
            p.field_3944.method_52787(new class_2815(p.field_7512.field_7763));
        }
        p.field_7512.method_7595(p);
        p.field_7512 = p.field_7498;
    }

    static class_2561 title() {
        return title;
    }

    /** Called from the setScreen mixin. True = do not show this screen. */
    public static boolean onSetScreen(class_310 mc, class_437 screen) {
        if (!wanted || screen == null) {
            return false;
        }
        class_746 p = mc.field_1724;
        if (p == null) {
            return false;
        }
        class_1703 open = p.field_7512;
        if (screen instanceof class_465<?> handled && screen instanceof class_3936<?> provider && provider.method_17577() == open && open != p.field_7498
            && !(mc.field_1755 instanceof class_465<?>) && !interrupted) {
            syncId = open.field_7763;
            title = handled.method_25440();
            return true;
        }
        if (screen instanceof class_465<?> && open() ) {
            // you opened your own inventory or a chest: drop the hidden menu so your clicks work
            drop(p);
            syncId = -1;
            interrupted = true;
        }
        return false;
    }
}
