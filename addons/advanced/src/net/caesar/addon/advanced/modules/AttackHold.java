package net.caesar.addon.advanced.modules;

import net.minecraft.class_1268;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_239;
import net.minecraft.class_310;
import net.minecraft.class_3965;
import net.minecraft.class_746;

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

    /** Mines a block the view is on, also while a menu is open: the game does not look at the buttons then and does not let go either, so it can be done from here. */
    static void mine(class_310 mc, class_746 me, class_2338 block, class_2350 side) {
        if (mc.field_1755 == null) {
            on(block.method_10063());
            return;
        }
        off();
        if (mc.field_1761.method_2902(block, side)) {
            me.method_6104(class_1268.field_5808);
        }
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
