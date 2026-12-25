package net.caesar.addon.advanced.modules;

import net.anubis.client.module.setting.NumberSetting;

/**
 * The setting all finder modules share: from which percentage on a find pings (chat, toast, sound) and gets a tracer. Weaker finds are
 * only marked where they are.
 */
final class PingLevel {
    static final String ID = "ping-percent";
    static final float DEFAULT = 80.0f;

    private PingLevel() {
    }

    static NumberSetting setting() {
        return setting("Ping & Tracer From %");
    }

    static NumberSetting setting(String name) {
        return new NumberSetting(name, DEFAULT, 10.0f, 95.0f).step(1.0f);
    }

    /** Lifts a saved percentage that was never changed from the old default of 60. */
    static void lift(NumberSetting saved) {
        if (saved.getInt() == 60) {
            saved.set(DEFAULT);
        }
    }

    /** How likely a score stands for a base: about 52 % at the score a module flags from, 77 % at twice that and 95 % at most. */
    static int percent(double score, double flag) {
        return (int) Math.max(1, Math.min(95, Math.round((1.0 - Math.exp(-score / flag / 1.35)) * 100.0)));
    }
}
