package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.class_2338;
import net.minecraft.class_2346;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_315;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_638;
import net.minecraft.class_746;

/**
 * Legs and hands of the Auto Tunnel Runner: takes the player along a way and digs what is in it. It moves the way people do: straight across where there is room instead
 * of from block to block, a little to the left and right, with a look around now and then, a short rest, and never twice with the same timing. It only holds the normal
 * movement keys, turns the view and mines the block under the crosshair; everything else is up to the game.
 *
 * When the server puts the player back, it lets go of everything, waits for a moment of random length, and goes on more slowly for a while ({@link #setBack}).
 */
final class TunnelWalk {
    enum State {
        GOING, WAITING, ARRIVED, LOST
    }

    private enum Dig {
        WORKING, HIDDEN, FAILED
    }

    /** A place on the way. y: the block the feet are in. */
    record Spot(double x, int y, double z) {
        static Spot of(class_2338 cell) {
            return new Spot(cell.method_10263() + 0.5, cell.method_10264(), cell.method_10260() + 0.5);
        }

        int bx() {
            return (int) Math.floor(this.x);
        }

        int bz() {
            return (int) Math.floor(this.z);
        }

        boolean above(Spot other) {
            return this.bx() == other.bx() && this.bz() == other.bz();
        }
    }

    /** Half the width of a player. */
    private static final double HALF = 0.3;
    /** Spots looked ahead for the straight way on. */
    private static final int AHEAD = 14;
    /** Ticks without getting closer until the way is given up. */
    private static final int STUCK = 70, NUDGE = 28, MAX_MINING = 400;
    /** Resets by the server are remembered for a minute. */
    private static final int MINUTE = 1200;

    private final Random random = new Random();
    private final NaturalAim aim = new NaturalAim(this.random);
    private boolean natural = true, sprint = true, mayDig;
    private double wobble = 1.0, longestWait = 2.0;

    private class_638 level;
    private List<Spot> path = List.of();
    private int step, now;
    private final Long2ByteOpenHashMap room = new Long2ByteOpenHashMap();

    // getting on
    private double best;
    private int idle, nudge, nudgeSide;
    private boolean keys, toolMissing;

    // small irregularities
    private double weave, weaveTo, weaveRate, gait;
    private int weaveTicks, aside, asideWay, asideIn, restIn, resting, glance, peek, peekIn, coast, walkFor;
    private double lookYaw, lookPitch, peekYaw, peekPitch, pitchBase = 8.0;

    // mining
    private class_2338 mining;
    private class_243 point;
    private int miningTicks, unseen, hold;
    private double digFrom = 2.6;
    /** Blocks the hands were at since the way last changed, those that are gone since, and how often one came back. */
    private final LongOpenHashSet hands = new LongOpenHashSet();
    private final Long2IntOpenHashMap gone = new Long2IntOpenHashMap(), returned = new Long2IntOpenHashMap();

    // set back by the server
    private final ArrayDeque<Integer> resets = new ArrayDeque<>();
    private final LongOpenHashSet avoid = new LongOpenHashSet();
    private double resetX, resetZ;
    private int sameSpot, waiting, gentleUntil;
    private boolean blockBack;

    // the view turns between two ticks, frame by frame
    private double turnYaw, turnPitch, turned;

    TunnelWalk() {
        this.gone.defaultReturnValue(Integer.MIN_VALUE / 2);
    }

    void reset() {
        this.path = List.of();
        this.step = 0;
        this.now = 0;
        this.waiting = 0;
        this.gentleUntil = 0;
        this.sameSpot = 0;
        this.resets.clear();
        this.gone.clear();
        this.returned.clear();
        this.avoid.clear();
        this.weave = 0.0;
        this.weaveTicks = 0;
        this.aside = 0;
        this.asideIn = 60 + this.random.nextInt(200);
        this.resting = 0;
        this.glance = 0;
        this.restIn = 300 + this.random.nextInt(600);
        this.peek = 0;
        this.peekIn = 60 + this.random.nextInt(160);
        this.toolMissing = false;
        this.aim.rest();
        this.turnYaw = 0.0;
        this.turnPitch = 0.0;
    }

    /** wobble: 0 to 2, 0 = straight and quick like a machine. longestWait: seconds after the server put the player back. */
    void setup(double wobble, boolean sprint, double longestWait) {
        this.natural = wobble > 0.0;
        this.wobble = wobble;
        this.aim.wobble(wobble);
        this.sprint = sprint;
        this.longestWait = longestWait;
    }

    // ---- the way ------------------------------------------------------------------------------------------------

    static List<Spot> spots(List<class_2338> cells) {
        List<Spot> out = new ArrayList<>(cells.size());
        for (class_2338 cell : cells) {
            out.add(Spot.of(cell));
        }
        return out;
    }

    /** A new way, which may start anywhere near the player. dig: blocks in it may be mined. */
    void go(List<Spot> path, boolean dig) {
        boolean first = this.path.isEmpty();
        this.path = path;
        this.mayDig = dig;
        this.step = 0;
        this.idle = 0;
        this.best = Double.MAX_VALUE;
        if (first && this.natural && this.waiting == 0) {
            this.coast = this.random.nextInt(5); // nobody starts in the same moment
        }
    }

    void drop() {
        this.path = List.of();
        this.step = 0;
    }

    List<Spot> path() {
        return this.path;
    }

    int step() {
        return this.step;
    }

    /** Spots left to go. */
    int left() {
        return Math.max(0, this.path.size() - 1 - this.step);
    }

    /** Cells the server would not let the player into, or put back after they were mined. */
    LongOpenHashSet avoid() {
        return this.avoid;
    }

    boolean toolMissing() {
        return this.toolMissing;
    }

    // ---- set back by the server ---------------------------------------------------------------------------------

    /** The server put the player somewhere else: stop, wait a moment, go on slowly. Times in the last minute: {@link #resets}. */
    void setBack(class_746 me) {
        if (this.waiting > 0) {
            // some servers do it for several ticks in a row, that is one time
            this.waiting = Math.max(this.waiting, 4 + this.random.nextInt(8));
            return;
        }
        if (!this.path.isEmpty() && this.sameSpot >= 2) {
            // the third time at this place: not through here
            for (int i = this.step + 1; i <= Math.min(this.path.size() - 1, this.step + 2); i++) {
                Spot s = this.path.get(i);
                this.avoid.add(class_2338.method_10064(s.bx(), s.y(), s.bz()));
            }
        }
        boolean here = Math.hypot(me.method_23317() - this.resetX, me.method_23321() - this.resetZ) < 3.0;
        this.sameSpot = here ? this.sameSpot + 1 : 1;
        this.resetX = me.method_23317();
        this.resetZ = me.method_23321();
        this.resets.add(this.now);
        this.blockBack = false;
        this.pause(0.25, this.sameSpot);
        this.drop();
    }

    /** Stands still for a while. time: 1 for the first time, longer when it keeps happening. */
    private void pause(double least, int time) {
        double most = this.longestWait * (1.0 + 0.5 * Math.min(4, time - 1));
        this.waiting = Math.max(4, (int) Math.round(20.0 * (least + this.random.nextDouble() * Math.max(0.0, most - least))));
        this.gentleUntil = this.now + this.waiting + 60 + this.random.nextInt(90);
    }

    /** How often the server put the player back in the last minute. */
    int resets() {
        while (!this.resets.isEmpty() && this.now - this.resets.peek() > MINUTE) {
            this.resets.poll();
        }
        return this.resets.size();
    }

    /** How often in a row at this place. */
    int resetsHere() {
        return this.sameSpot;
    }

    boolean waiting() {
        return this.waiting > 0;
    }

    /** It waits because a mined block came back, not because the player was put back. */
    boolean blockBack() {
        return this.blockBack;
    }

    // ---- one tick -----------------------------------------------------------------------------------------------

    /** One tick along the way: walks on, or clears what is in it. */
    State tick(class_310 mc, class_746 me, class_638 level) {
        this.begin(level);
        if (this.waiting > 0) {
            this.waiting--;
            this.halt(mc);
            this.lookAbout(me, 1.2);
            return State.WAITING;
        }
        if (this.path.isEmpty()) {
            this.halt(mc);
            return State.ARRIVED;
        }
        this.progress(me);
        int last = this.path.size() - 1;
        if (this.step >= last && this.off(me, this.path.get(last)) < 0.35) {
            this.stopMining(mc);
            this.release(mc);
            return State.ARRIVED;
        }
        if (this.resting > 0 && this.breath(mc, me)) {
            return State.GOING;
        }

        // how far it is only walking on
        int e = this.step, far = Math.min(last, this.step + AHEAD);
        while (e < far && this.plain(e)) {
            e++;
        }
        Spot end = this.path.get(e);
        double toEnd = this.off(me, end);
        if (e == far) {
            this.stopMining(mc);
            return this.walk(mc, me, e, e == last ? 0.3 : 0.0);
        }
        Spot next = this.path.get(e + 1);
        class_2338 block = this.inTheWay(end, next);
        if (block != null) {
            return this.dig(mc, me, e, block, toEnd);
        }
        this.stopMining(mc);
        if (next.above(end)) {
            // the shaft is open: fall, and stay in its middle
            this.steer(mc, me, next.x(), next.z(), this.view(me), 60.0, 0.1, false, false);
            return this.gettingOn(me) ? State.GOING : State.LOST;
        }
        if (next.y() == end.y()) {
            return this.lost(mc); // no ground there any more, or water, or lava
        }
        // a step up or down
        if (toEnd > 0.45 && e > this.step) {
            return this.walk(mc, me, e, 0.4);
        }
        double off = Math.hypot(next.x() - me.method_23317(), next.z() - me.method_23321());
        double side = Math.abs(this.steer(mc, me, next.x(), next.z(), direction(me, next.x(), next.z()), next.y() > end.y() ? -4.0 : 18.0, 1.0, false, false));
        boolean up = next.y() > end.y() && footing(me) && off < 1.35 && side < 35.0 && feetY(me) < next.y();
        this.press(mc.field_1690.field_1903, up || me.method_5799() && next.y() >= feetY(me));
        return this.gettingOn(me) ? State.GOING : State.LOST;
    }

    /** Nothing to do right now: stands there and looks around a little. */
    void stand(class_310 mc, class_746 me, class_638 level) {
        this.begin(level);
        if (this.waiting > 0) {
            this.waiting--;
        }
        this.halt(mc);
        this.lookAbout(me, 1.0);
    }

    private void begin(class_638 level) {
        this.level = level;
        this.now++;
        this.room.clear();
        this.turnYaw = 0.0;
        this.turnPitch = 0.0;
        this.turned = 0.0;
        this.done();
    }

    private State lost(class_310 mc) {
        this.halt(mc);
        return State.LOST;
    }

    /** Moves on to the spot of the way the player is at. */
    private void progress(class_746 me) {
        int fy = feetY(me), best = this.step;
        double near = this.off(me, this.path.get(best));
        for (int i = this.step + 1; i <= Math.min(this.path.size() - 1, this.step + 8); i++) {
            Spot a = this.path.get(i - 1), s = this.path.get(i);
            double off = this.off(me, s);
            if (s.y() != a.y()) {
                // a step or a shaft counts once the feet are there
                if (fy != s.y() || off > 0.72) {
                    break;
                }
                best = i;
                near = off;
            } else if (off <= near + 0.02 && fy == s.y()) {
                best = i;
                near = off;
            }
        }
        if (best > this.step) {
            this.step = best;
            this.idle = 0;
            this.best = Double.MAX_VALUE;
        }
    }

    /** False when nothing has moved for too long. */
    private boolean gettingOn(class_746 me) {
        Spot next = this.path.get(Math.min(this.path.size() - 1, this.step + 1));
        double left = this.off(me, next) + Math.abs(next.y() - me.method_23318());
        if (left < this.best - 0.04) {
            this.best = left;
            this.idle = 0;
        } else {
            this.idle++;
        }
        if (this.idle == NUDGE) {
            this.nudge = 5 + this.random.nextInt(5);
            this.nudgeSide = this.random.nextBoolean() ? 1 : -1;
        }
        return this.idle <= STUCK;
    }

    // ---- walking ------------------------------------------------------------------------------------------------

    /** Walks on towards spot e, or as far in that direction as there is a straight way. stop: how close to come to it, 0 = walk through. */
    private State walk(class_310 mc, class_746 me, int e, double stop) {
        double px = me.method_23317(), pz = me.method_23321();
        int y = this.path.get(this.step).y(), to = Math.min(e, this.step + 1);
        for (int i = e; i > to; i--) {
            Spot s = this.path.get(i);
            if (this.clear(px, pz, s.x(), s.z(), y)) {
                to = i;
                break;
            }
        }
        Spot goal = this.path.get(to);
        double off = Math.hypot(goal.x() - px, goal.z() - pz);
        if (stop > 0.0 && to == e && off < stop) {
            this.release(mc);
            this.turn(me, this.view(me), this.pitchBase, 1.0);
            return this.gettingOn(me) ? State.GOING : State.LOST;
        }
        double yaw = direction(me, goal.x(), goal.z()), by = this.weave(px, pz, y, yaw, off), tx = goal.x(), tz = goal.z();
        if (by != 0.0) {
            yaw += by;
            tx = px - Math.sin(Math.toRadians(yaw)) * off;
            tz = pz + Math.cos(Math.toRadians(yaw)) * off;
        }
        // the eyes are already on the way behind the bend
        double look = yaw, bend = 0.0;
        if (to + 1 < this.path.size() && !this.path.get(to + 1).above(goal)) {
            Spot then = this.path.get(Math.min(this.path.size() - 1, to + 3));
            bend = NaturalAim.wrap(direction(goal.x(), goal.z(), then.x(), then.z()) - yaw);
            look += bend * 0.55 * Math.max(0.0, Math.min(1.0, (2.4 - off) / 2.4));
        }
        double pitch = this.pitchBase;
        if (this.natural && this.gentleUntil < this.now && to == e && off > 4.0) {
            this.pastime(me, px, pz, y, yaw);
        }
        if (this.peek > 0 && off > 3.0) {
            // a look to the side while walking on
            this.peek--;
            look = yaw + this.peekYaw;
            pitch = this.peekPitch;
        } else {
            this.peek = 0;
        }
        boolean corner = Math.abs(bend) > 35.0 && off < 1.5 && me.method_5624();
        boolean run = this.sprint && this.gentleUntil < this.now && off > 3.0 && this.peek == 0;
        this.steer(mc, me, tx, tz, look, pitch, 2.4, run, corner);
        this.press(mc.field_1690.field_1903, me.method_5799());
        return this.gettingOn(me) ? State.GOING : State.LOST;
    }

    /**
     * Presses the keys that take the player to a point while the view goes where it wants to look, and returns how far the way there is off the view (degrees). fast: may
     * sprint. wait: lets the player roll out, as before a corner.
     */
    private double steer(class_310 mc, class_746 me, double tx, double tz, double look, double pitch, double wander, boolean fast, boolean wait) {
        double px = me.method_23317(), pz = me.method_23321(), dist = Math.hypot(tx - px, tz - pz);
        this.turn(me, look, pitch, wander);
        double view = me.method_36454() + this.turnYaw, side = NaturalAim.wrap(direction(me, tx, tz) - view), off = Math.abs(side);
        int ahead = 0, across = 0;
        class_243 v = me.method_18798();
        double rolling = dist < 0.01 ? 0.0 : (v.field_1352 * (tx - px) + v.field_1350 * (tz - pz)) / dist * 1.2;
        if (this.coast > 0) {
            this.coast--;
        } else if (!wait && dist > rolling + 0.03) {
            boolean close = dist < 0.9;
            if (off <= 24.0) {
                ahead = 1;
            } else if (off <= 66.0) {
                ahead = 1;
                across = side > 0.0 ? 1 : -1;
            } else if (close) {
                // lines up like a person does, without turning round
                across = off <= 156.0 ? side > 0.0 ? 1 : -1 : 0;
                ahead = off > 113.0 ? -1 : 0;
            }
        }
        if (this.aside > 0) {
            this.aside--;
            across = ahead > 0 && across == 0 ? this.asideWay : across;
        }
        if (this.nudge > 0) {
            // caught at an edge
            this.nudge--;
            ahead = -1;
            across = this.nudgeSide;
        }
        class_315 o = mc.field_1690;
        this.press(o.field_1894, ahead > 0);
        this.press(o.field_1881, ahead < 0);
        this.press(o.field_1849, across > 0);
        this.press(o.field_1913, across < 0);
        this.press(o.field_1867, fast && ahead > 0 && off < 15.0 && this.gait());
        return off;
    }

    /** People do not sprint all the way. */
    private boolean gait() {
        if (!this.natural) {
            return true;
        }
        if (--this.walkFor < -this.gait) {
            this.walkFor = 4 + this.random.nextInt(30);
            this.gait = 80 + this.random.nextInt(500);
        }
        return this.walkFor <= 0;
    }

    /** How far off the straight line the player walks right now (degrees): it swings to one side and back, never the same way twice, and away from walls. */
    private double weave(double px, double pz, int y, double yaw, double left) {
        if (!this.natural) {
            return 0.0;
        }
        if (--this.weaveTicks <= 0) {
            this.weaveTicks = 8 + this.random.nextInt(40);
            // often hardly at all, now and then a lot
            this.weaveTo = NaturalAim.limit(this.random.nextGaussian(), 2.2) * 6.5 * this.random.nextDouble() * this.wobble;
            this.weaveRate = this.aim.about(0.06, 0.26);
            if (this.random.nextInt(4) == 0) {
                this.pitchBase = this.aim.about(1.0, 17.0);
            }
        }
        this.weave += (this.weaveTo - this.weave) * this.weaveRate;
        // straight on when the goal is close
        double by = this.weave * Math.max(0.0, Math.min(1.0, (left - 1.2) / 3.0));
        if (Math.abs(by) < 0.4) {
            return by;
        }
        double rad = Math.toRadians(yaw + by), far = Math.min(left, 2.6);
        if (this.clear(px, pz, px - Math.sin(rad) * far, pz + Math.cos(rad) * far, y)) {
            return by;
        }
        if (this.weaveTo * by > 0.0) {
            this.weaveTo *= -this.aim.about(0.0, 0.7);
        }
        return 0.0;
    }

    /** What people do on a long way: a rest, a look to the side, a step to the side. */
    private void pastime(class_746 me, double px, double pz, int y, double yaw) {
        if (--this.restIn <= 0) {
            this.startRest(me, yaw);
            return;
        }
        this.peekIn--;
        this.asideIn--;
        if (this.peekIn > 0 && this.asideIn > 0) {
            return;
        }
        double left = this.room(px, pz, y, yaw, 1), right = this.room(px, pz, y, yaw, -1);
        if (this.peekIn <= 0) {
            this.peekIn = 90 + this.random.nextInt(260);
            if (left + right > 1.4) {
                this.peek = 9 + this.random.nextInt(16);
                this.peekYaw = (this.random.nextBoolean() ? 1.0 : -1.0) * this.aim.about(37.0, 53.0);
                this.peekPitch = this.aim.about(-6.0, 20.0);
            }
        }
        if (this.asideIn <= 0) {
            this.asideIn = 70 + this.random.nextInt(360);
            if (Math.max(left, right) > 1.2) {
                this.aside = 2 + this.random.nextInt(3);
                this.asideWay = left > right ? -1 : 1;
            }
        }
    }

    /** Free width with ground on one side of the way, up to 2.5 blocks. side: 1 = left, -1 = right. */
    private double room(double px, double pz, int y, double yaw, int side) {
        double rad = Math.toRadians(yaw), cos = Math.cos(rad) * side, sin = Math.sin(rad) * side, k = 0.25;
        while (k <= 2.5) {
            int x = (int) Math.floor(px + cos * k), z = (int) Math.floor(pz + sin * k);
            if (!this.open(x, y, z) || !this.ground(x, y - 1, z)) {
                break;
            }
            k += 0.25;
        }
        return k - 0.25;
    }

    // ---- standing and looking -----------------------------------------------------------------------------------

    private void startRest(class_746 me, double yaw) {
        this.restIn = 350 + this.random.nextInt(1100);
        this.resting = 10 + this.random.nextInt(28);
        this.lookYaw = yaw + (this.random.nextBoolean() ? 1.0 : -1.0) * this.aim.about(20.0, 105.0);
        this.lookPitch = this.aim.about(-14.0, 26.0);
    }

    /** A short rest with a look to the side. False when it is over. */
    private boolean breath(class_310 mc, class_746 me) {
        this.halt(mc);
        if (--this.resting <= 0) {
            this.coast = this.random.nextInt(4);
            return false;
        }
        if (this.resting == 14 && this.random.nextBoolean()) {
            this.lookYaw += (this.random.nextBoolean() ? 1.0 : -1.0) * this.aim.about(40.0, 120.0);
        }
        this.turn(me, this.lookYaw, this.lookPitch, 1.5);
        return true;
    }

    private void lookAbout(class_746 me, double wander) {
        if (!this.natural) {
            return;
        }
        if (this.glance <= 0) {
            this.glance = 16 + this.random.nextInt(60);
            boolean stay = this.random.nextInt(3) == 0;
            this.lookYaw = me.method_36454() + (stay ? 0.0 : (this.random.nextBoolean() ? 1.0 : -1.0) * this.aim.about(8.0, 95.0));
            this.lookPitch = stay ? me.method_36455() * 0.5 : this.aim.about(-12.0, 28.0);
        }
        this.glance--;
        this.turn(me, this.lookYaw, this.lookPitch, wander);
    }

    // ---- the view -----------------------------------------------------------------------------------------------

    /** Plans how the view turns until the next tick. */
    private void turn(class_746 me, double yaw, double pitch, double wander) {
        double[] by = this.aim.turn(me.method_36454(), me.method_36455(), yaw, pitch, wander);
        this.turnYaw = by[0];
        this.turnPitch = by[1];
    }

    /** Turns the view a part of the way in every frame, so it moves as smoothly as with a mouse. part: how much of the tick is over. */
    void frame(class_746 me, float part) {
        double to = Math.max(this.turned, Math.min(1.0, part)), by = to - this.turned;
        if (by > 0.0 && (this.turnYaw != 0.0 || this.turnPitch != 0.0)) {
            this.turned = to;
            me.method_36456((float) (me.method_36454() + this.turnYaw * by));
            me.method_36457((float) Math.max(-90.0, Math.min(90.0, me.method_36455() + this.turnPitch * by)));
        }
    }

    /** Before the player moves the view has to be where it was planned. */
    void settle(class_746 me) {
        this.frame(me, 1.0f);
        this.turnYaw = 0.0;
        this.turnPitch = 0.0;
    }

    private double view(class_746 me) {
        return me.method_36454();
    }

    private static double direction(class_746 me, double x, double z) {
        return direction(me.method_23317(), me.method_23321(), x, z);
    }

    private static double direction(double x, double z, double tx, double tz) {
        return Math.toDegrees(Math.atan2(x - tx, tz - z));
    }

    // ---- digging ------------------------------------------------------------------------------------------------

    /** Clears a block of the move from spot e to the next one. */
    private State dig(class_310 mc, class_746 me, int e, class_2338 block, double toEnd) {
        Spot end = this.path.get(e), next = this.path.get(e + 1);
        boolean shaft = next.above(end);
        if (!footing(me)) {
            this.release(mc);
            this.steer(mc, me, end.x(), end.z(), this.view(me), me.method_36455(), 0.0, false, false);
            return this.gettingOn(me) ? State.GOING : State.LOST;
        }
        class_243 eye = me.method_33571();
        double away = Math.sqrt(eye.method_1028(block.method_10263() + 0.5, block.method_10264() + 0.5, block.method_10260() + 0.5));
        if (shaft ? toEnd > 0.24 : toEnd > 0.35 && away > this.digFrom) {
            this.stopMining(mc);
            return this.walk(mc, me, e, shaft ? 0.12 : 0.3);
        }
        Dig d = this.mine(mc, me, e, block, eye);
        if (d == Dig.FAILED) {
            return this.lost(mc);
        }
        if (d == Dig.HIDDEN) {
            // not to be seen from here
            if (toEnd > 0.3) {
                return this.walk(mc, me, e, 0.25);
            }
            if (++this.unseen > 40) {
                this.avoid.add(block.method_10063());
                return this.lost(mc);
            }
            this.release(mc);
            this.lookAbout(me, 1.0);
            return State.GOING;
        }
        // on to the wall while the hands are at work
        class_315 o = mc.field_1690;
        double side = Math.abs(NaturalAim.wrap(direction(me, end.x(), end.z()) - me.method_36454() - this.turnYaw));
        boolean closer = !shaft && toEnd > 0.4 && side < 40.0 && this.clear(me.method_23317(), me.method_23321(), end.x(), end.z(), end.y());
        this.press(o.field_1894, closer);
        this.press(o.field_1881, false);
        this.press(o.field_1849, false);
        this.press(o.field_1913, false);
        this.press(o.field_1867, false);
        this.press(o.field_1903, me.method_5799());
        this.idle = 0;
        return State.GOING;
    }

    private Dig mine(class_310 mc, class_746 me, int e, class_2338 block, class_243 eye) {
        long key = block.method_10063();
        if (!this.mayDig || !TunnelPath.diggable(this.level, block.method_10263(), block.method_10264(), block.method_10260())) {
            this.stopMining(mc);
            return Dig.FAILED; // changed since the way was planned, or lava showed up behind it
        }
        if (!block.equals(this.mining)) {
            this.stopMining(mc);
            if (this.now - this.gone.get(key) < 200 && !(this.level.method_8320(block).method_26204() instanceof class_2346)) {
                // it was mined and is back
                this.gone.remove(key);
                int before = this.returned.addTo(key, 1);
                if (before >= 2) {
                    this.avoid.add(key);
                    return Dig.FAILED;
                }
                this.blockBack = true;
                this.pause(0.15, before + 1);
                return Dig.WORKING;
            }
            this.mining = block;
            this.miningTicks = 0;
            this.unseen = 0;
            this.point = null;
            this.hold = this.natural ? this.random.nextInt(4) : 0;
        }
        if (++this.miningTicks > MAX_MINING) {
            this.stopMining(mc);
            this.avoid.add(key);
            return Dig.FAILED;
        }
        double reach = Math.min(4.4, me.method_55754());
        if (this.point == null || this.unseen > 14) {
            this.point = this.aimAt(me, block, eye, reach);
            if (this.point == null) {
                return Dig.HIDDEN;
            }
            this.unseen = 0;
        }
        double dx = this.point.field_1352 - eye.field_1352, dy = this.point.field_1351 - eye.field_1351, dz = this.point.field_1350 - eye.field_1350, flat = Math.hypot(dx, dz);
        this.turn(me, flat < 0.05 ? this.view(me) : Math.toDegrees(Math.atan2(-dx, dz)), -Math.toDegrees(Math.atan2(dy, flat)), 0.5);
        if (this.hold > 0) {
            this.hold--;
            return Dig.WORKING;
        }
        // only what the crosshair will really be on
        class_243 to = eye.method_1019(me.method_5631((float) (me.method_36455() + this.turnPitch), (float) (me.method_36454() + this.turnYaw)).method_1021(reach));
        class_3965 hit = this.level.method_17742(new class_3959(eye, to, class_3959.class_3960.field_17559, class_3959.class_242.field_1348, me));
        class_2338 on = hit.method_17783() == class_239.class_240.field_1332 ? hit.method_17777() : null;
        boolean right = on != null && (on.equals(block) || (this.belongs(on, e) || this.open(on.method_10263(), on.method_10264(), on.method_10260()))
            && TunnelPath.diggable(this.level, on.method_10263(), on.method_10264(), on.method_10260()));
        if (!right || mc.field_1765 != null && mc.field_1765.method_17783() == class_239.class_240.field_1331) {
            this.unseen++; // the hand is still on its way, or a mob stands in front of it
            return Dig.WORKING;
        }
        this.unseen = 0;
        if (!DigDown.tool(me, this.level.method_8320(on))) {
            this.toolMissing = true;
            return Dig.FAILED;
        }
        AttackHold.on(block.method_10063(), on.method_10063());
        this.hands.add(on.method_10063());
        return Dig.WORKING;
    }

    /** What was mined since the last tick. */
    private void done() {
        for (LongIterator it = this.hands.iterator(); it.hasNext();) {
            long at = it.nextLong();
            if (this.level.method_8320(class_2338.method_10092(at)).method_26215()) {
                this.mined(at);
                it.remove();
            }
        }
    }

    private void mined(long block) {
        this.gone.put(block, this.now);
        this.digFrom = this.natural ? this.aim.about(1.9, 3.7) : 3.4;
        if (this.gone.size() > 400) {
            this.gone.long2IntEntrySet().removeIf(g -> this.now - g.getIntValue() > 200);
        }
    }

    /** In the way of one of the next moves too, so it may go first. */
    private boolean belongs(class_2338 block, int e) {
        for (int i = e; i < Math.min(this.path.size() - 1, e + 3); i++) {
            Spot a = this.path.get(i), b = this.path.get(i + 1);
            int x = block.method_10263(), y = block.method_10264(), z = block.method_10260();
            if (b.above(a)) {
                if (x == b.bx() && z == b.bz() && y < a.y() && y >= b.y()) {
                    return true;
                }
            } else if (x == b.bx() && z == b.bz() && y >= b.y() && y <= Math.max(a.y(), b.y()) + 1 || b.y() > a.y() && x == a.bx() && z == a.bz() && y == a.y() + 2) {
                return true;
            }
        }
        return false;
    }

    /**
     * A point on the block the eye can see: a different one every time, rather one close to where the view is. When carpet, grass or the like covers all of it, a point on
     * that, so it goes first.
     */
    private class_243 aimAt(class_746 me, class_2338 block, class_243 eye, double reach) {
        class_265 shape = this.level.method_8320(block).method_26218(this.level, block);
        if (shape.method_1110()) {
            return null;
        }
        class_238 b = shape.method_1107();
        double[] low = {block.method_10263() + b.field_1323, block.method_10264() + b.field_1322, block.method_10260() + b.field_1321};
        double[] high = {block.method_10263() + b.field_1320, block.method_10264() + b.field_1325, block.method_10260() + b.field_1324};
        double[] from = {eye.field_1352, eye.field_1351, eye.field_1350};
        class_243 found = null, cover = null;
        double least = Double.MAX_VALUE, leastCover = Double.MAX_VALUE;
        for (int n = 0; n < 30; n++) {
            int side = n % 3;
            if (from[side] > low[side] && from[side] < high[side]) {
                continue; // this side cannot be seen
            }
            double[] p = new double[3];
            for (int k = 0; k < 3; k++) {
                double part = this.natural ? this.aim.about(0.12, 0.88) : n < 3 ? 0.5 : this.aim.about(0.12, 0.88);
                p[k] = k == side ? from[k] < low[k] ? low[k] : high[k] : low[k] + (high[k] - low[k]) * part;
            }
            double dx = p[0] - from[0], dy = p[1] - from[1], dz = p[2] - from[2], len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len > reach - 0.05 || len < 0.01) {
                continue;
            }
            double past = 1.0 + 0.05 / len;
            class_3965 hit = this.level.method_17742(new class_3959(eye, new class_243(from[0] + dx * past, from[1] + dy * past, from[2] + dz * past),
                class_3959.class_3960.field_17559, class_3959.class_242.field_1348, me));
            if (hit.method_17783() != class_239.class_240.field_1332) {
                continue;
            }
            class_2338 on = hit.method_17777();
            boolean itself = on.equals(block);
            if (!itself && !(this.open(on.method_10263(), on.method_10264(), on.method_10260()) && TunnelPath.diggable(this.level, on.method_10263(), on.method_10264(), on.method_10260()))) {
                continue;
            }
            double turn = Math.abs(NaturalAim.wrap(Math.toDegrees(Math.atan2(-dx, dz)) - me.method_36454())) + Math.abs(-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))) - me.method_36455());
            double cost = turn + (this.natural ? this.random.nextDouble() * 18.0 : 0.0);
            if (itself && cost < least) {
                least = cost;
                found = new class_243(p[0], p[1], p[2]);
            } else if (!itself && cost < leastCover) {
                leastCover = cost;
                cover = new class_243(p[0], p[1], p[2]);
            }
        }
        return found != null ? found : cover;
    }

    /** The next block between two spots that has to go, from the top down. */
    private class_2338 inTheWay(Spot from, Spot to) {
        int x = to.bx(), z = to.bz(), low = to.y(), high = Math.max(from.y(), low) + 1;
        if (to.above(from)) {
            high = from.y() - 1;
        } else if (low > from.y() && !this.open(from.bx(), from.y() + 2, from.bz())) {
            return new class_2338(from.bx(), from.y() + 2, from.bz());
        }
        for (int y = high; y >= low; y--) {
            class_2338 pos = new class_2338(x, y, z);
            // blanked space is air to the client: nothing to hit until the server shows it
            if (!this.open(x, y, z) && !this.level.method_8320(pos).method_26215()) {
                return pos;
            }
        }
        return null;
    }

    // ---- room ---------------------------------------------------------------------------------------------------

    private boolean open(int x, int y, int z) {
        return (this.cell(x, y, z) & 1) != 0;
    }

    private boolean ground(int x, int y, int z) {
        return (this.cell(x, y, z) & 2) != 0;
    }

    private byte cell(int x, int y, int z) {
        long key = class_2338.method_10064(x, y, z);
        byte k = this.room.get(key);
        if (k == 0) {
            k = (byte) (4 | (TunnelPath.open(this.level, x, y, z) ? 1 : 0) | (TunnelPath.floor(this.level, x, y, z) ? 2 : 0));
            this.room.put(key, k);
        }
        return k;
    }

    /** From spot i to the next one it is only walking: level, open and with ground below. */
    private boolean plain(int i) {
        Spot a = this.path.get(i), b = this.path.get(i + 1);
        int x = b.bx(), z = b.bz();
        return a.y() == b.y() && this.open(x, b.y(), z) && this.open(x, b.y() + 1, z) && this.ground(x, b.y() - 1, z);
    }

    /** The player can go there in a straight line: room for the shoulders, and ground below all the way. */
    private boolean clear(double x, double z, double tx, double tz, int y) {
        double dist = Math.hypot(tx - x, tz - z);
        int n = (int) Math.ceil(dist / 0.2);
        for (int i = 1; i <= n; i++) {
            double way = dist * i / n, px = x + (tx - x) * i / n, pz = z + (tz - z) * i / n;
            // whoever stands at a wall may still walk along it
            double half = way < 0.7 ? HALF - 0.01 : HALF + 0.05;
            for (int k = 0; k < 4; k++) {
                int bx = (int) Math.floor(px + ((k & 1) == 0 ? -half : half)), bz = (int) Math.floor(pz + ((k & 2) == 0 ? -half : half));
                if (!this.open(bx, y, bz) || !this.open(bx, y + 1, bz)) {
                    return false;
                }
                bx = (int) Math.floor(px + ((k & 1) == 0 ? -0.2 : 0.2));
                bz = (int) Math.floor(pz + ((k & 2) == 0 ? -0.2 : 0.2));
                if (!this.ground(bx, y - 1, bz)) {
                    return false;
                }
            }
        }
        return true;
    }

    private double off(class_746 me, Spot s) {
        return Math.hypot(s.x() - me.method_23317(), s.z() - me.method_23321());
    }

    /** Standing, or in water, where the feet bob and never rest for long. */
    static boolean footing(class_746 me) {
        return me.method_24828() || me.method_5799();
    }

    static int feetY(class_746 me) {
        return (int) Math.floor(me.method_23318() + 0.2);
    }

    // ---- keys ---------------------------------------------------------------------------------------------------

    private void press(class_304 key, boolean down) {
        key.method_23481(down);
        this.keys |= down;
    }

    /** Lets go of everything. */
    void halt(class_310 mc) {
        this.release(mc);
        this.stopMining(mc);
    }

    private void release(class_310 mc) {
        if (this.keys) {
            this.keys = false;
            class_315 o = mc.field_1690;
            for (class_304 key : new class_304[] {o.field_1894, o.field_1881, o.field_1849, o.field_1913, o.field_1903, o.field_1867}) {
                key.method_23481(false);
            }
        }
    }

    private void stopMining(class_310 mc) {
        this.mining = null;
        this.point = null;
        this.hands.clear();
        AttackHold.off();
    }
}
