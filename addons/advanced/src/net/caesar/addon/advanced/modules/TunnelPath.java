package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import net.anubis.client.util.LevelUtil;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2346;
import net.minecraft.class_2350;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_3486;
import net.minecraft.class_638;
import net.minecraft.class_7923;

/**
 * Way for a player through the blocks the client knows: walking, also across the corners where there is room, stepping up one block, dropping up to three, and,
 * if allowed, digging sideways, down and up in steps. Never next to lava, never into water, never over a deep drop.
 * The search runs in slices so a long one does not stall the game. Used by Auto Tunnel Runner, {@link TunnelWalk} walks it.
 */
final class TunnelPath {
    enum State {
        SEARCHING, FOUND, FAILED
    }

    interface Goal {
        boolean reached(int x, int y, int z);

        /** Lower bound of the blocks left to go. */
        double left(int x, int y, int z);
    }

    static final int MAX_DROP = 3;
    private static final int MAX_NODES = 40000, NODES_PER_STEP = 2500;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}, CORNERS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private static final class Node {
        final int x, y, z;
        Node from;
        double cost, total;
        boolean closed;

        Node(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private record Open(Node node, double total) {
    }

    private final class_638 level;
    private final Goal goal;
    private final boolean dig;
    private final LongOpenHashSet avoid;
    private final double greed;
    private final Long2ObjectOpenHashMap<Node> nodes = new Long2ObjectOpenHashMap<>();
    private final PriorityQueue<Open> open = new PriorityQueue<>((a, b) -> Double.compare(a.total, b.total));
    private int expanded;
    private List<class_2338> path = List.of();
    private double cost;

    /** avoid: cells and blocks the way must not go through. */
    TunnelPath(class_638 level, class_2338 start, Goal goal, boolean dig, LongOpenHashSet avoid) {
        this.level = level;
        this.goal = goal;
        this.dig = dig;
        this.avoid = avoid;
        // digging opens every direction, so lean harder towards the goal
        this.greed = dig ? 3.0 : 1.2;
        Node n = new Node(start.method_10263(), start.method_10264(), start.method_10260());
        n.total = this.greed * goal.left(n.x, n.y, n.z);
        this.nodes.put(class_2338.method_10064(n.x, n.y, n.z), n);
        this.open.add(new Open(n, n.total));
    }

    /** The cells the feet pass, start included. */
    List<class_2338> path() {
        return this.path;
    }

    State step() {
        for (int i = 0; i < NODES_PER_STEP; i++) {
            Open top = this.open.poll();
            if (top == null || this.expanded >= MAX_NODES) {
                return State.FAILED;
            }
            Node n = top.node;
            if (n.closed) {
                continue;
            }
            n.closed = true;
            this.expanded++;
            if (this.goal.reached(n.x, n.y, n.z)) {
                List<class_2338> out = new ArrayList<>();
                for (Node at = n; at != null; at = at.from) {
                    out.add(new class_2338(at.x, at.y, at.z));
                }
                Collections.reverse(out);
                this.path = out;
                this.cost = n.cost;
                return State.FOUND;
            }
            this.expand(n);
        }
        return State.SEARCHING;
    }

    private void expand(Node n) {
        for (int[] d : SIDES) {
            int x = n.x + d[0], z = n.z + d[1];
            if (!LevelUtil.isLoaded(this.level, x >> 4, z >> 4)) {
                continue;
            }
            double head = this.clear(x, n.y + 1, z);
            if (head < 0.0) {
                continue;
            }
            double feet = this.clear(x, n.y, z);
            if (feet >= 0.0) {
                double through = head + feet;
                if (floor(this.level, x, n.y - 1, z)) {
                    this.offer(n, x, n.y, z, 1.0 + through);
                } else {
                    // step or drop down; what is below has to be open already
                    for (int k = 1; k <= MAX_DROP; k++) {
                        if (!open(this.level, x, n.y - k, z)) {
                            break;
                        }
                        if (floor(this.level, x, n.y - k - 1, z)) {
                            this.offer(n, x, n.y - k, z, 1.0 + k * 0.5 + through);
                            break;
                        }
                    }
                }
            }
            // one up: room above the own head and above the step
            if (floor(this.level, x, n.y, z)) {
                double over = this.clear(n.x, n.y + 2, n.z), top = this.clear(x, n.y + 2, z);
                if (over >= 0.0 && top >= 0.0) {
                    this.offer(n, x, n.y + 1, z, 2.0 + over + top + head);
                }
            }
        }
        for (int[] d : CORNERS) {
            // across a corner only where nothing has to go and nobody can slip off
            int x = n.x + d[0], z = n.z + d[1];
            if (LevelUtil.isLoaded(this.level, x >> 4, z >> 4) && this.room(x, n.y, z) && this.room(x, n.y, n.z) && this.room(n.x, n.y, z)) {
                this.offer(n, x, n.y, z, 1.414);
            }
        }
        if (this.dig) {
            double below = this.clear(n.x, n.y - 1, n.z);
            if (below > 0.0) {
                for (int k = 1; k <= MAX_DROP + 1; k++) {
                    if (floor(this.level, n.x, n.y - k - 1, n.z)) {
                        this.offer(n, n.x, n.y - k, n.z, 1.0 + below + k * 0.2);
                        break;
                    }
                    if (!open(this.level, n.x, n.y - k - 1, n.z)) {
                        break;
                    }
                }
            }
        }
    }

    /** Room for a player who stands there. */
    private boolean room(int x, int y, int z) {
        return open(this.level, x, y, z) && open(this.level, x, y + 1, z) && floor(this.level, x, y - 1, z);
    }

    private void offer(Node from, int x, int y, int z, double step) {
        long key = class_2338.method_10064(x, y, z);
        if (this.avoid.contains(key)) {
            return;
        }
        Node n = this.nodes.get(key);
        double cost = from.cost + step;
        if (n == null) {
            n = new Node(x, y, z);
            this.nodes.put(key, n);
        } else if (n.closed || cost >= n.cost) {
            return;
        }
        n.from = from;
        n.cost = cost;
        n.total = cost + this.greed * this.goal.left(x, y, z);
        this.open.add(new Open(n, n.total));
    }

    /** 0 when the player fits through, the effort when it has to be dug first, -1 when it must stay as it is. */
    private double clear(int x, int y, int z) {
        if (open(this.level, x, y, z)) {
            return 0.0;
        }
        class_2338 pos = new class_2338(x, y, z);
        if (!this.dig || !diggable(this.level, x, y, z) || this.avoid.contains(pos.method_10063())) {
            return -1.0;
        }
        class_2680 st = this.level.method_8320(pos);
        double hard = st.method_26215() ? 3.0 : st.method_26214(this.level, pos);
        boolean falls = this.level.method_8320(pos.method_10084()).method_26204() instanceof class_2346;
        return 1.5 + hard + (falls ? 4.0 : 0.0) + (this.waterClose(x, y, z) ? 15.0 : 0.0);
    }

    /** Water a few blocks away: sand slides or a wall goes, and the shaft is flooded. */
    private boolean waterClose(int x, int y, int z) {
        class_2338.class_2339 pos = new class_2338.class_2339();
        for (int[] d : SIDES) {
            for (int k = 2; k <= 4; k++) {
                for (int side = -1; side <= 1; side++) {
                    pos.method_10103(x + d[0] * k + d[1] * side, y, z + d[1] * k + d[0] * side);
                    class_2680 st = this.level.method_8320(pos);
                    if (!st.method_26227().method_15769() || melts(st)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ---- block checks, also used while walking ------------------------------------------------------------------

    /** Free to walk or fall through: no collision to speak of, no fluid, nothing that hurts, not blanked by anti-xray. */
    static boolean open(class_638 level, int x, int y, int z) {
        class_2338 pos = new class_2338(x, y, z);
        class_2680 st = level.method_8320(pos);
        if (st.method_26215()) {
            return !TunnelMap.hidden(level, x, y, z);
        }
        if (!st.method_26227().method_15769() || hurts(st)) {
            return false;
        }
        class_265 shape = st.method_26220(level, pos);
        return shape.method_1110() || shape.method_1105(class_2350.class_2351.field_11052) <= 0.2;
    }

    /** Something to stand on. Blanked space counts: the server only shows it once you are close. */
    static boolean floor(class_638 level, int x, int y, int z) {
        class_2338 pos = new class_2338(x, y, z);
        class_2680 st = level.method_8320(pos);
        if (st.method_26215()) {
            return TunnelMap.hidden(level, x, y, z);
        }
        if (hurts(st)) {
            return false;
        }
        class_265 shape = st.method_26220(level, pos);
        if (shape.method_1110()) {
            return false;
        }
        double top = shape.method_1105(class_2350.class_2351.field_11052);
        return top >= 0.5 && top <= 1.0;
    }

    /** May be broken: not unbreakable, holds nothing, and no lava or water would run out of it. */
    static boolean diggable(class_638 level, int x, int y, int z) {
        class_2338 pos = new class_2338(x, y, z);
        class_2680 st = level.method_8320(pos);
        if (st.method_26215()) {
            return TunnelMap.hidden(level, x, y, z);
        }
        if (st.method_31709() || melts(st) || !st.method_26227().method_15769() || st.method_26214(level, pos) < 0.0f || st.method_26214(level, pos) > 10.0f) {
            return false;
        }
        for (class_2350 d : class_2350.values()) {
            if (d != class_2350.field_11033 && !level.method_8320(pos.method_10093(d)).method_26227().method_15769()) {
                return false;
            }
        }
        return !lavaNear(level, x, y, z);
    }

    /** Turns into water when it is mined. */
    private static boolean melts(class_2680 st) {
        return st.method_27852(class_2246.field_10295) || st.method_27852(class_2246.field_10110);
    }

    static boolean lavaNear(class_638 level, int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (level.method_8320(new class_2338(x + dx, y + dy, z + dz)).method_26227().method_15767(class_3486.field_15518)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static final java.util.Map<net.minecraft.class_2248, Boolean> HURTS = new java.util.IdentityHashMap<>();

    private static boolean hurts(class_2680 st) {
        return HURTS.computeIfAbsent(st.method_26204(), b -> {
            String id = class_7923.field_41175.method_10221(b).method_12832();
            return switch (id) {
                case "fire", "soul_fire", "lava", "magma_block", "cactus", "sweet_berry_bush", "powder_snow", "wither_rose", "cobweb", "campfire",
                    "soul_campfire", "nether_portal", "end_portal", "end_gateway", "pointed_dripstone", "tripwire", "sculk_sensor", "sculk_shrieker",
                    "stone_pressure_plate", "tnt" -> true;
                default -> id.endsWith("_pressure_plate");
            };
        });
    }
}
