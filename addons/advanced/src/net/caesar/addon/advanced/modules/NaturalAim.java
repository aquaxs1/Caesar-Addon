package net.caesar.addon.advanced.modules;

import java.util.Random;

/**
 * Turns the view the way a hand on a mouse does: it speeds up and slows down again, sometimes goes a little too far, never takes the same time twice and wanders a bit
 * around the point it looks at. Knows none of the game's classes, one step per tick. Used by {@link TunnelWalk}.
 */
final class NaturalAim {
    /** A goal that jumps by more than this is a new turn of the hand (degrees). */
    private static final double NEW_TURN = 12.0;

    private final Random random;
    /** 0: straight to the point, 1: as people do, 2: a restless hand. */
    private double wobble = 1.0;
    private double yawSpeed, pitchSpeed;
    /** How this one turn is made: how hard the goal pulls, how much the hand brakes, how fast it can speed up and move. */
    private double pull = 0.2, brake = 0.85, push = 7.0, most = 24.0;
    private double goalYaw = Double.NaN, goalPitch;
    private int reaction;
    /** Where the wandering is, and where it is going. */
    private double driftYaw, driftPitch, towardYaw, towardPitch, driftRate = 0.1;
    private int driftTicks;

    NaturalAim(Random random) {
        this.random = random;
    }

    void wobble(double wobble) {
        this.wobble = wobble;
    }

    /** Between two numbers, those in the middle more often. */
    double about(double low, double high) {
        return low + (high - low) * (this.random.nextDouble() + this.random.nextDouble()) * 0.5;
    }

    /** The hand is off the mouse. */
    void rest() {
        this.yawSpeed = 0.0;
        this.pitchSpeed = 0.0;
        this.goalYaw = Double.NaN;
        this.reaction = 0;
    }

    /**
     * One tick: turns {yaw, pitch} towards the wanted view and returns by how much. wander: how far the view may be off, in degrees, 0 where it has to be exact.
     */
    double[] turn(double yaw, double pitch, double wantYaw, double wantPitch, double wander) {
        if (this.wobble <= 0.0) {
            this.drift(0.0);
            return new double[] {limit(wrap(wantYaw - yaw) * 0.45, 30.0), limit((wantPitch - pitch) * 0.45, 30.0)};
        }
        this.drift(wander * this.wobble);
        if (Double.isNaN(this.goalYaw) || Math.abs(wrap(wantYaw - this.goalYaw)) + Math.abs(wantPitch - this.goalPitch) > NEW_TURN) {
            double far = Math.hypot(wrap(wantYaw - yaw), wantPitch - pitch);
            if (far > NEW_TURN) {
                this.pull = this.about(0.13, 0.30);
                // below the critical value the view goes a little too far and comes back
                this.brake = 2.0 * Math.sqrt(this.pull) * this.about(0.48, 0.92);
                this.push = this.about(3.5, 10.0);
                this.most = this.about(0.7, 1.3) * Math.min(38.0, 9.0 + 0.24 * far);
                this.reaction = Math.max(this.reaction, this.random.nextInt(3));
            }
        }
        this.goalYaw = wantYaw;
        this.goalPitch = wantPitch;
        double offYaw = wrap(wantYaw + this.driftYaw - yaw), offPitch = Math.max(-89.0, Math.min(89.0, wantPitch + this.driftPitch)) - pitch;
        if (this.reaction > 0) {
            this.reaction--;
            offYaw = 0.0;
            offPitch = 0.0;
        }
        this.yawSpeed = limit(this.faster(this.yawSpeed, offYaw), this.most);
        this.pitchSpeed = limit(this.faster(this.pitchSpeed, offPitch), this.most * 0.7);
        return new double[] {this.yawSpeed, Math.max(-90.0, Math.min(90.0, pitch + this.pitchSpeed)) - pitch};
    }

    /** Speeding up takes a moment, stopping is quicker. */
    private double faster(double speed, double off) {
        double change = this.pull * off - this.brake * speed;
        return speed + (change * speed >= 0.0 ? limit(change, this.push) : change);
    }

    /** Nobody holds the view on one point: it stays for a moment, then moves on a little. */
    private void drift(double amount) {
        if (--this.driftTicks <= 0) {
            this.driftTicks = 5 + (int) (this.random.nextDouble() * this.random.nextDouble() * 45.0);
            this.towardYaw = this.random.nextGaussian();
            this.towardPitch = this.random.nextGaussian() * 0.8;
            this.driftRate = this.about(0.05, 0.3);
        }
        this.driftYaw += (limit(this.towardYaw, 2.2) * amount - this.driftYaw) * this.driftRate;
        this.driftPitch += (limit(this.towardPitch, 2.2) * amount - this.driftPitch) * this.driftRate;
    }

    static double limit(double v, double most) {
        return Math.max(-most, Math.min(most, v));
    }

    static double wrap(double deg) {
        deg %= 360.0;
        return deg >= 180.0 ? deg - 360.0 : deg < -180.0 ? deg + 360.0 : deg;
    }
}
