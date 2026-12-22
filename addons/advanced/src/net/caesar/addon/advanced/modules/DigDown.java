package net.caesar.addon.advanced.modules;

import net.minecraft.class_1268;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_3486;
import net.minecraft.class_638;
import net.minecraft.class_746;
import net.minecraft.class_7923;

/**
 * Digs straight down below the player to a height, with the fastest tool of the hotbar. It looks before every block
 * and gives up at lava, water, deep drops, unbreakable blocks, a worn or missing pickaxe, or when nothing moves.
 * Lava the server hides from the client cannot be seen in advance. Used by RTP Base Hunt.
 */
final class DigDown {
    enum State {
        DIGGING, DONE, FAILED
    }

    private static final int MAX_DROP = 3, MIN_DURABILITY = 20;
    private static final long STUCK_MS = 20000L;

    private final int targetY;
    private String problem = "";
    private class_2338 mining;
    private double lowest = Double.MAX_VALUE;
    private long movedAt;

    DigDown(int targetY, long now) {
        this.targetY = targetY;
        this.movedAt = now;
    }

    String problem() {
        return this.problem;
    }

    /** One game tick. */
    State tick(class_310 mc, class_746 me, long now) {
        class_638 level = mc.field_1687;
        if (me.method_23318() < this.lowest - 0.5) {
            this.lowest = me.method_23318();
            this.movedAt = now;
        }
        if (me.method_5799() || me.method_5771()) {
            return this.fail(me.method_5771() ? "lava" : "water");
        }
        if (now - this.movedAt > STUCK_MS) {
            return this.fail("no progress");
        }
        if (!me.method_24828()) {
            this.stop(mc);
            return State.DIGGING; // falling into the hole
        }
        int feet = (int) Math.floor(me.method_23318() + 0.001);
        if (feet <= this.targetY) {
            this.stop(mc);
            return State.DONE;
        }
        class_2338 block = this.support(level, me, feet - 1);
        if (block == null) {
            return State.DIGGING;
        }
        String danger = danger(level, block);
        if (danger != null) {
            return this.fail(danger);
        }
        class_2680 state = level.method_8320(block);
        if (state.method_26214(level, block) < 0.0f) {
            return this.fail("unbreakable block");
        }
        if (!this.tool(me, state)) {
            return this.fail("no good pickaxe in the hotbar");
        }
        double dx = block.method_10263() + 0.5 - me.method_23317(), dz = block.method_10260() + 0.5 - me.method_23321();
        double flat = Math.sqrt(dx * dx + dz * dz), down = me.method_33571().field_1351 - (block.method_10264() + 1.0);
        if (flat > 0.05) {
            me.method_36456((float) Math.toDegrees(Math.atan2(-dx, dz)));
        }
        me.method_36457((float) Math.min(90.0, Math.toDegrees(Math.atan2(down, flat))));
        this.mining = block;
        if (mc.field_1761.method_2902(block, class_2350.field_11036)) {
            me.method_6104(class_1268.field_5808);
        }
        return State.DIGGING;
    }

    /** Lets go of the block. */
    void stop(class_310 mc) {
        if (this.mining != null) {
            this.mining = null;
            if (mc.field_1761 != null) {
                mc.field_1761.method_2925();
            }
        }
    }

    private State fail(String why) {
        this.problem = why;
        this.stop(class_310.method_1551());
        return State.FAILED;
    }

    /** The block to break next: below the middle of the player first, then whatever still holds the player up. */
    private class_2338 support(class_638 level, class_746 me, int y) {
        class_2338 best = null;
        double bestDist = Double.MAX_VALUE;
        for (int x = (int) Math.floor(me.method_23317() - 0.3); x <= (int) Math.floor(me.method_23317() + 0.3); x++) {
            for (int z = (int) Math.floor(me.method_23321() - 0.3); z <= (int) Math.floor(me.method_23321() + 0.3); z++) {
                class_2338 pos = new class_2338(x, y, z);
                if (level.method_8320(pos).method_26220(level, pos).method_1110()) {
                    continue;
                }
                double dx = x + 0.5 - me.method_23317(), dz = z + 0.5 - me.method_23321(), d = dx * dx + dz * dz;
                if (d < bestDist) {
                    bestDist = d;
                    best = pos;
                }
            }
        }
        return best;
    }

    private static String danger(class_638 level, class_2338 block) {
        for (int dy = 0; dy >= -MAX_DROP - 1; dy--) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    var fluid = level.method_8320(block.method_10069(dx, dy, dz)).method_26227();
                    if (fluid.method_15767(class_3486.field_15518)) {
                        return "lava below";
                    }
                    if (!fluid.method_15769() && dy >= -1) {
                        return "water below";
                    }
                }
            }
        }
        int drop = 0;
        while (drop <= MAX_DROP) {
            class_2338 pos = block.method_10087(drop + 1);
            if (!level.method_8320(pos).method_26220(level, pos).method_1110()) {
                return null;
            }
            drop++;
        }
        return "a cave below";
    }

    /** Selects the fastest usable tool for the block; false when stone would have to be dug without a pickaxe. */
    private boolean tool(class_746 me, class_2680 state) {
        class_1661 inv = me.method_31548();
        int best = -1;
        float speed = 1.0f;
        boolean pickaxe = false;
        for (int i = 0; i < 9; i++) {
            class_1799 stack = inv.method_5438(i);
            if (stack.method_7960() || stack.method_7963() && stack.method_7936() - stack.method_7919() <= MIN_DURABILITY) {
                continue;
            }
            pickaxe |= class_7923.field_41178.method_10221(stack.method_7909()).method_12832().endsWith("_pickaxe");
            float s = stack.method_7924(state);
            if (s > speed) {
                speed = s;
                best = i;
            }
        }
        if (!pickaxe) {
            return false;
        }
        if (best >= 0 && inv.method_67532() != best) {
            inv.method_61496(best);
        }
        return true;
    }
}
