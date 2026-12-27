package net.caesar.addon.advanced.modules;

import net.minecraft.class_239;
import net.minecraft.class_3965;

/**
 * Holds the attack button for modules that dig. The game then mines the block under the crosshair by itself, with the same steps as when the player does it. Mining from
 * outside while the button is up does not work well: every tick the game would tell the server that the player let go of the block, and strict servers put it back then.
 */
public final class AttackHold {
    private static long[] blocks;

    private AttackHold() {
    }

    /** For the next tick: the button is down as long as the crosshair is on one of these blocks (packed positions). */
    static void on(long... blocks) {
        AttackHold.blocks = blocks;
    }

    static void off() {
        blocks = null;
    }

    /** Asked by the game once per tick, right before it mines. */
    public static boolean down(class_239 hit) {
        long[] on = blocks;
        blocks = null;
        if (on != null && hit instanceof class_3965 h && h.method_17783() == class_239.class_240.field_1332) {
            long at = h.method_17777().method_10063();
            for (long block : on) {
                if (block == at) {
                    return true;
                }
            }
        }
        return false;
    }
}
