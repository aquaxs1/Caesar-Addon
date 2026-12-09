package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ModeSetting;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_310;
import net.minecraft.class_5250;
import net.minecraft.class_5251;

/**
 * Fake Roles: puts a role badge in front of your own name in the tab list and on your own name tag. It is drawn by your
 * client only; the server and other players still see your real name. Chat lines the server sends are not touched.
 */
public final class FakeRolesModule extends ClientModule {
    private static volatile FakeRolesModule instance;

    private final ModeSetting role = this.addSetting("role", new ModeSetting("Role", "Staff", "Staff", "Dev", "Media"));

    public FakeRolesModule() {
        super("fake-roles", "Fake Roles", "Shows a role badge in front of your own name, only on your screen.", ModuleCategory.MISC);
        instance = this;
    }

    private static String glyph(String role) {
        return "Media".equals(role) ? "📹 " : "★ ";
    }

    private static int rgb(String role) {
        return switch (role) {
            case "Dev" -> 10814460;
            case "Media" -> 16711846;
            default -> 64648;
        };
    }

    /** True while the module is on. */
    public static boolean active() {
        FakeRolesModule m = instance;
        return m != null && m.isEnabled();
    }

    /** Own name, or null when this is not the local player or the module is off. Mixins call this. */
    public static String ownName() {
        class_310 mc = class_310.method_1551();
        return active() && mc.field_1724 != null ? mc.field_1724.method_5477().getString() : null;
    }

    /** The badge in front of the given name text. */
    public static class_2561 decorate(class_2561 name) {
        FakeRolesModule m = instance;
        if (m == null) {
            return name;
        }
        String r = m.role.get();
        class_5250 badge = class_2561.method_43470(glyph(r)).method_10862(class_2583.field_24360.method_27703(class_5251.method_27717(rgb(r))));
        return class_2561.method_43473().method_10852(badge).method_10852(name);
    }
}
