package net.caesar.addon.advanced.modules;

import net.anubis.client.chat.ModuleChat;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.Setting;
import net.anubis.client.module.setting.StringSetting;
import net.minecraft.class_2338;
import net.minecraft.class_310;

/** Adds "Area Around Me" to Area Miner: sets both corners to a square around you, going down from your feet. */
public final class AreaMinerExtras {
    private static NumberSetting width, depth;

    private AreaMinerExtras() {
    }

    public static void attach() {
        ClientModule miner = null;
        for (ClientModule m : ModuleRegistry.all()) {
            if ("Area Miner".equals(m.name())) {
                miner = m;
            }
        }
        if (miner == null || width != null) {
            return;
        }
        ClientModule target = miner;
        width = miner.addSetting("around-width", new NumberSetting("Around Me Width", 9.0f, 1.0f, 64.0f).step(1.0f));
        depth = miner.addSetting("around-depth", new NumberSetting("Around Me Depth", 4.0f, 1.0f, 64.0f).step(1.0f));
        miner.addSetting("around-me", new ActionSetting("Area Around Me", () -> around(target)));
    }

    private static void around(ClientModule miner) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null) {
            return;
        }
        class_2338 feet = mc.field_1724.method_24515();
        int w = Math.round(width.get()), d = Math.round(depth.get());
        int lo = -(w - 1) / 2, hi = w / 2;
        String c1 = (feet.method_10263() + lo) + " " + (feet.method_10264() - 1) + " " + (feet.method_10260() + lo);
        String c2 = (feet.method_10263() + hi) + " " + (feet.method_10264() - d) + " " + (feet.method_10260() + hi);
        StringSetting a = corner(miner, "Corner 1"), b = corner(miner, "Corner 2");
        if (a == null || b == null) {
            return;
        }
        a.set(c1);
        b.set(c2);
        ModuleChat.send(miner, ModuleChat.body().text("Area set: " + w + "x" + w + ", " + d + " deep, from " + c1 + " to " + c2 + ". Turn Area Miner on to start."));
    }

    private static StringSetting corner(ClientModule miner, String name) {
        for (Setting s : miner.settings()) {
            if (s instanceof StringSetting str && name.equals(s.name())) {
                return str;
            }
        }
        return null;
    }
}
