package net.caesar.addon.advanced.modules;

import net.anubis.client.module.impl.misc.StaffListModule;
import net.anubis.client.module.setting.StringListSetting;

/**
 * "Own Staff Names" of Staff List. The client only knows the names of the DonutSMP team, so on every other server the list
 * stayed empty. Names entered here count like those everywhere the client asks for staff, in Anti Vanish too.
 */
public final class OwnStaff {
    private static StringListSetting names;

    private OwnStaff() {
    }

    public static void attach(StaffListModule m) {
        names = m.addSetting("own-staff-names", new StringListSetting("Own Staff Names"));
    }

    public static boolean has(String name) {
        StringListSetting own = names;
        if (own == null || name == null) {
            return false;
        }
        for (String entry : own.get()) {
            if (name.equalsIgnoreCase(entry.trim())) {
                return true;
            }
        }
        return false;
    }
}
