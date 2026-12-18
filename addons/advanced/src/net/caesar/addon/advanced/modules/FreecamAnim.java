package net.caesar.addon.advanced.modules;

import java.lang.reflect.Field;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1297;
import net.minecraft.class_243;
import net.minecraft.class_2338;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_638;

/**
 * Freecam animations, added to the client's Freecam module as extra settings: when Freecam turns on, the camera flies
 * out of your head to a spot behind and above you; when it turns off, it flies from wherever it is back into your head.
 *
 * Freecam itself sets the camera at the end of Camera.setup; this runs right after it (see FreecamAnimMixin). The
 * Freecam module is only reached by reflection, so the addon keeps working on clients without it.
 */
public final class FreecamAnim {
    private static final String MODULE = "net.anubis.client.module.impl.misc.FreecamModule";

    private static BooleanSetting animations;
    private static NumberSetting distance;
    private static NumberSetting outTime;
    private static NumberSetting backTime;

    private static Field activeField, posField, prevField;
    private static boolean broken;

    private static Object lastActive;
    private static boolean flyingOut, flyingBack;
    private static long outAt, backAt;
    private static double camX, camY, camZ, backX, backY, backZ;
    private static float camYaw, camPitch, backYaw, backPitch;

    private FreecamAnim() {
    }

    /** Adds the animation settings to the Freecam module. Called once while the addon registers modules. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void attach() {
        if (animations != null) {
            return;
        }
        try {
            Class type = Class.forName(MODULE);
            ClientModule fc = ModuleRegistry.get(type);
            if (fc == null) {
                return;
            }
            activeField = type.getField("active");
            posField = type.getDeclaredField("pos");
            prevField = type.getDeclaredField("prev");
            posField.setAccessible(true);
            prevField.setAccessible(true);
            animations = fc.addSetting("fly-animations", new BooleanSetting("Fly Animations", true));
            distance = fc.addSetting("fly-distance", new NumberSetting("Fly Out Distance", 4.0f, 1.0f, 12.0f).step(0.5f));
            outTime = fc.addSetting("fly-out-ms", new NumberSetting("Fly Out (ms)", 450.0f, 100.0f, 1500.0f).step(10.0f));
            backTime = fc.addSetting("fly-back-ms", new NumberSetting("Fly Back (ms)", 400.0f, 100.0f, 1500.0f).step(10.0f));
            distance.visibleWhen(animations::get);
            outTime.visibleWhen(animations::get);
            backTime.visibleWhen(animations::get);
        } catch (Throwable t) {
            broken = true;
        }
    }

    private static boolean enabled() {
        return !broken && animations != null && animations.get();
    }

    private static Object active() {
        try {
            return activeField.get(null);
        } catch (Throwable t) {
            broken = true;
            return null;
        }
    }

    private static double easeOut(double t) {
        double f = 1.0 - Math.max(0.0, Math.min(1.0, t));
        return 1.0 - f * f * f;
    }

    private static double easeInOut(double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        return t < 0.5 ? 4.0 * t * t * t : 1.0 - Math.pow(-2.0 * t + 2.0, 3.0) / 2.0;
    }

    /** True while the camera flies back into the head, so the player model is drawn on the way. */
    public static boolean flyingBack() {
        return flyingBack;
    }

    /**
     * Called at the end of Camera.setup with the camera Freecam (or vanilla) just placed. Returns the position and
     * rotation to use instead, or null to keep them: {x, y, z, yaw, pitch}.
     */
    public static double[] after(class_1297 entity, double x, double y, double z, float yaw, float pitch) {
        class_310 mc = class_310.method_1551();
        if (activeField == null || mc.field_1724 == null || entity == null) {
            flyingOut = flyingBack = false;
            lastActive = null;
            return null;
        }
        Object active = active();
        if (!enabled()) {
            flyingOut = flyingBack = false;
            lastActive = active;
            return null;
        }
        long now = System.nanoTime();
        if (active != null && lastActive == null) {
            start(mc, active, entity);
            flyingOut = true;
            flyingBack = false;
            outAt = now;
        } else if (active == null && lastActive != null) {
            flyingOut = false;
            flyingBack = true;
            backAt = now;
            backX = camX;
            backY = camY;
            backZ = camZ;
            backYaw = camYaw;
            backPitch = camPitch;
        }
        lastActive = active;
        double[] out = null;
        if (active != null && flyingOut) {
            double p = (now - outAt) / 1.0e6 / outTime.get();
            if (p >= 1.0) {
                flyingOut = false;
            } else {
                double e = easeOut(p);
                double eyeY = entity.method_23318() + entity.method_18381(entity.method_18376());
                out = new double[] {
                    class_3532.method_16436(e, entity.method_23317(), x),
                    class_3532.method_16436(e, eyeY, y),
                    class_3532.method_16436(e, entity.method_23321(), z),
                    yaw, pitch};
            }
        } else if (active == null && flyingBack) {
            double p = (now - backAt) / 1.0e6 / backTime.get();
            if (p >= 1.0) {
                flyingBack = false;
            } else {
                double e = easeInOut(p);
                out = new double[] {
                    class_3532.method_16436(e, backX, x),
                    class_3532.method_16436(e, backY, y),
                    class_3532.method_16436(e, backZ, z),
                    class_3532.method_17821((float) e, backYaw, yaw),
                    class_3532.method_16439((float) e, backPitch, pitch)};
            }
        }
        if (active != null) {
            camX = out != null ? out[0] : x;
            camY = out != null ? out[1] : y;
            camZ = out != null ? out[2] : z;
            camYaw = yaw;
            camPitch = pitch;
        }
        return out;
    }

    /** Moves Freecam's own start spot behind and above the player, so the fly-out ends where Freecam continues. */
    private static void start(class_310 mc, Object freecam, class_1297 entity) {
        try {
            class_243 eye = (class_243) posField.get(freecam);
            float yawRad = entity.method_36454() * ((float) Math.PI / 180.0f);
            double dx = Math.sin(yawRad);
            double dz = -Math.cos(yawRad);
            double up = 0.45;
            double len = Math.sqrt(1.0 + up * up);
            double want = distance.get();
            double ux = dx / len, uy = up / len, uz = dz / len;
            double reach = clear(mc.field_1687, eye, ux, uy, uz, want);
            if (reach < want * 0.5) {
                // a wall or tree right behind you: fly straight up instead when there is more room there
                double above = clear(mc.field_1687, eye, 0.0, 1.0, 0.0, want);
                if (above > reach) {
                    ux = 0.0;
                    uy = 1.0;
                    uz = 0.0;
                    reach = above;
                }
            }
            class_243 target = new class_243(eye.field_1352 + ux * reach, eye.field_1351 + uy * reach, eye.field_1350 + uz * reach);
            posField.set(freecam, target);
            prevField.set(freecam, target);
        } catch (Throwable t) {
            // Freecam keeps its own start spot; the camera then just stays in the head
        }
    }

    /** How far the camera can fly along the direction before it would end inside a block you collide with (leaves too). */
    private static double clear(class_638 level, class_243 from, double dx, double dy, double dz, double want) {
        if (level == null) {
            return want;
        }
        double last = 0.0;
        for (double d = 0.25; d <= want + 1.0e-6; d += 0.25) {
            class_2338 pos = class_2338.method_49637(from.field_1352 + dx * d, from.field_1351 + dy * d, from.field_1350 + dz * d);
            if (!level.method_8320(pos).method_26220(level, pos).method_1110()) {
                return Math.max(0.0, last - 0.3);
            }
            last = d;
        }
        return want;
    }
}
