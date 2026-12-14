package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.StringListSetting;
import net.anubis.client.module.setting.StringSetting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_310;

/**
 * Browser: a web browser inside the game (PC only, needs the bundled MCEF Modern library, which downloads Chromium once,
 * about 150 MB). The chat stays on the right: read it and send messages or commands while you browse.
 */
public final class BrowserModule extends ClientModule {
    private static final int CHAT_LINES = 200;
    private static volatile BrowserModule instance;
    /** True while the browser screen is open (hides the HUD). */
    public static volatile boolean screenOpen;
    private static final Deque<String> CHAT = new ArrayDeque<>();

    final StringSetting home = this.addSetting("home", new StringSetting("Home Page", "https://duckduckgo.com"));
    final StringListSetting sites = this.addSetting("sites", new StringListSetting("Quick Sites"));
    final BooleanSetting showChat = this.addSetting("show-chat", new BooleanSetting("Show Chat", true));
    final BooleanSetting keepOpen = this.addSetting("keep-page", new BooleanSetting("Keep Page When Closed", true));

    public BrowserModule() {
        super("browser", "Browser", "A web browser inside the game, with the chat beside it so you can talk and run commands while you browse. PC only; downloads Chromium once (about 150 MB). Add your own sites under Quick Sites.", ModuleCategory.MISC);
        instance = this;
    }

    public static BrowserModule instance() {
        return instance;
    }

    @Override
    public boolean isAction() {
        return true;
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    @Override
    public void onClick() {
        class_310 mc = class_310.method_1551();
        if (!FabricLoader.getInstance().isModLoaded("mcef-modern")) {
            ModuleChat.send(this, ModuleChat.body().warn("The browser needs MCEF Modern, which is not in this build (the Mobile build has no browser)."));
            return;
        }
        mc.execute(() -> mc.method_1507(new BrowserScreen(mc.field_1755)));
    }

    /** Every chat line the game shows, kept for the chat panel (ChatCaptureMixin). */
    public static void chat(String line) {
        synchronized (CHAT) {
            CHAT.addLast(line);
            while (CHAT.size() > CHAT_LINES) {
                CHAT.removeFirst();
            }
        }
    }

    static List<String> chatLines() {
        synchronized (CHAT) {
            return new ArrayList<>(CHAT);
        }
    }
}
