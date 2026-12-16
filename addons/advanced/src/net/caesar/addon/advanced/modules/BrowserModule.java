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
    private static final Deque<List<ChatSeg>> CHAT = new ArrayDeque<>();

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

    /** One coloured piece of a chat line: text and its colour as 0xRRGGBB (-1 = default). */
    public record ChatSeg(String text, int rgb) {
    }

    private static final String SMALL_CAPS = "\u1D00\u0299\u1D04\u1D05\u1D07\uA730\u0262\u029C\u026A\u1D0A\u1D0B\u029F\u1D0D\u0274\u1D0F\u1D18\u01EB\u0280\uA731\u1D1B\u1D1C\u1D20\u1D21x\u028F\u1D22";

    /**
     * Makes a chat string drawable with the menu font: small-caps letters (used by many servers) become normal letters,
     * server icon glyphs from private-use code points (they showed up as "?") are left out.
     */
    static String clean(String in) {
        StringBuilder b = new StringBuilder(in.length());
        for (int i = 0; i < in.length(); i++) {
            char c = in.charAt(i);
            int caps = c == 'x' ? -1 : SMALL_CAPS.indexOf(c);
            if (caps >= 0) {
                b.append((char) ('A' + caps));
            } else if (Character.isSurrogate(c) || (c >= 0xE000 && c <= 0xF8FF) || c == 0xFFFD || c == 0xFE0F
                || Character.getType(c) == Character.FORMAT || Character.getType(c) == Character.UNASSIGNED) {
                // icon glyph or emoji: nothing the menu font can draw
            } else {
                b.append(c);
            }
        }
        return b.toString();
    }

    /** Every chat line the game shows, with its colours, kept for the chat panel (ChatCaptureMixin). */
    public static void chat(net.minecraft.class_2561 message) {
        List<ChatSeg> segs = new ArrayList<>();
        try {
            message.method_27658((style, text) -> {
                String t = clean(text);
                if (!t.isEmpty()) {
                    net.minecraft.class_5251 color = style.method_10973();
                    segs.add(new ChatSeg(t, color == null ? -1 : color.method_27716() & 0xFFFFFF));
                }
                return java.util.Optional.empty();
            }, net.minecraft.class_2583.field_24360);
        } catch (RuntimeException e) {
            segs.clear();
            segs.add(new ChatSeg(clean(message.getString()), -1));
        }
        add(segs);
    }

    public static void chat(String line) {
        add(List.of(new ChatSeg(clean(line), -1)));
    }

    private static void add(List<ChatSeg> segs) {
        synchronized (CHAT) {
            CHAT.addLast(segs);
            while (CHAT.size() > CHAT_LINES) {
                CHAT.removeFirst();
            }
        }
    }

    static List<List<ChatSeg>> chatLines() {
        synchronized (CHAT) {
            return new ArrayList<>(CHAT);
        }
    }

    /** The chat as plain text, one line each (for copying). */
    static String chatText() {
        StringBuilder b = new StringBuilder();
        for (List<ChatSeg> line : chatLines()) {
            for (ChatSeg s : line) {
                b.append(s.text());
            }
            b.append('\n');
        }
        return b.toString();
    }
}
