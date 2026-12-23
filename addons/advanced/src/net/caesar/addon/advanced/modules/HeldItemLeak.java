package net.caesar.addon.advanced.modules;

import net.anubis.client.module.impl.misc.NoInvLeakModule;
import net.anubis.client.module.setting.BooleanSetting;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_746;

/**
 * No Inv Leak covered the slots only: the item in the hand and worn armour still showed what you carry. "Hide Held Item"
 * covers both. In first person the hand holds the stand-in of the chosen style, your own body in third person is bare.
 */
public final class HeldItemLeak {
    private static final int OFFHAND = 40;
    private static NoInvLeakModule module;
    private static BooleanSetting hide;

    private HeldItemLeak() {
    }

    public static void attach(NoInvLeakModule m) {
        module = m;
        hide = m.addSetting("hide-held-item", new BooleanSetting("Hide Held Item", true));
    }

    private static boolean on() {
        return hide != null && hide.get() && module.isEnabled();
    }

    public static class_1799 firstPerson(class_1799 stack, class_1268 hand) {
        if (stack == null || stack.method_7960() || !on()) {
            return stack;
        }
        class_746 me = class_310.method_1551().field_1724;
        return NoInvLeakModule.fakeFor(hand == class_1268.field_5810 || me == null ? OFFHAND : me.method_31548().method_67532());
    }

    public static boolean bareBody(class_1297 entity) {
        return entity != null && on() && entity == class_310.method_1551().field_1724;
    }
}
