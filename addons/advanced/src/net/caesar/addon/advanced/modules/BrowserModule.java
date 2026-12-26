package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.StringListSetting;
import net.anubis.client.module.setting.StringSetting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_310;

/**
 * Browser: a web browser inside the game (PC only, needs the bundled MCEF Modern library, which downloads Chromium once,
 * about 150 MB). Tabs, bookmarks, history and a start page are drawn by us (BrowserScreen), the chat can stay beside the
 * page: read it and send messages or commands while you browse.
 */
public final class BrowserModule extends ClientModule {
    private static final int CHAT_LINES = 200;
    private static volatile BrowserModule instance;
    /** True while the browser screen is open (hides the HUD). */
    public static volatile boolean screenOpen;
    private static final Deque<List<ChatSeg>> CHAT = new ArrayDeque<>();

    private static final String START_PAGE = "Start Page", HOME_PAGE = "Home Page";
    /** Name and address of the search engines; the words go to the end. */
    private static final String[][] ENGINES = {{"DuckDuckGo", "https://duckduckgo.com/?q="}, {"Google", "https://www.google.com/search?q="}, {"Bing", "https://www.bing.com/search?q="},
        {"Brave", "https://search.brave.com/search?q="}, {"Startpage", "https://www.startpage.com/sp/search?query="}, {"Ecosia", "https://www.ecosia.org/search?q="}};

    final ModeSetting search = this.addSetting("search-engine", new ModeSetting("Search Engine", ENGINES[0][0], names()));
    final ModeSetting newTab = this.addSetting("new-tab", new ModeSetting("New Tab Shows", START_PAGE, START_PAGE, HOME_PAGE));
    final StringSetting home = this.addSetting("home", new StringSetting("Home Page", "https://duckduckgo.com"));
    final BooleanSetting live = this.addSetting("start-scene", new BooleanSetting("Live Background On Start Page", true));
    /** The old list of sites; it became bookmarks (BrowserStore.load). */
    final StringListSetting sites = this.addSetting("sites", new StringListSetting("Quick Sites"));
    final BooleanSetting showChat = this.addSetting("show-chat", new BooleanSetting("Show Chat", true));
    final BooleanSetting keepOpen = this.addSetting("keep-page", new BooleanSetting("Keep Page On Esc", true));
    final BooleanSetting lastTabs = this.addSetting("last-tabs", new BooleanSetting("Open Last Tabs Again", true));
    final BooleanSetting history = this.addSetting("history", new BooleanSetting("Save History", true));

    public BrowserModule() {
        super("browser", "Browser", "A web browser inside the game: tabs, bookmarks, history, a start page with clock and search, and the chat beside the page so you can talk and run commands while you browse. PC only; downloads Chromium once (about 150 MB). Videos on YouTube play, some other sites (Twitch, for example) need a video format the engine does not have.", ModuleCategory.MISC);
        instance = this;
        this.home.visibleWhen(() -> this.newTab.is(HOME_PAGE));
        this.live.visibleWhen(() -> this.newTab.is(START_PAGE));
        this.sites.visibleWhen(() -> false);
        this.addSetting("clear-history", new ActionSetting("Clear History", () -> {
            BrowserStore.load(this.sites.get());
            BrowserStore.clearHistory();
            ModuleChat.send(this, ModuleChat.body().text("The browser's history is empty now."));
        }));
        this.addSetting("clear-cookies", new ActionSetting("Clear Cookies", () -> {
            if (engine()) {
                BrowserStore.load(this.sites.get());
                BrowserHost.clearCookies();
                BrowserStore.save(true);
                ModuleChat.send(this, ModuleChat.body().text("You are signed out of all sites in the browser."));
            }
        }));
    }

    /** Where Chromium keeps its data; every further game that runs with this folder has a place of its own. */
    public static String dataFolder(String path) {
        int n = BrowserStore.seat();
        return n == 1 ? path : path + "-" + n;
    }

    /** False in the Mobile build and in Anubis without MCEF Modern. */
    static boolean engine() {
        return FabricLoader.getInstance().isModLoaded("mcef-modern");
    }

    /** The menu saves the settings when it closes; the browser changes them too. */
    static void save() {
        try {
            net.anubis.client.config.ModuleConfigStore.getInstance().saveIfChanged();
        } catch (Throwable ignored) {
            // saved when the game closes
        }
    }

    private static String[] names() {
        String[] out = new String[ENGINES.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = ENGINES[i][0];
        }
        return out;
    }

    static String searchName() {
        return instance == null ? ENGINES[0][0] : instance.search.get();
    }

    static String searchUrl() {
        for (String[] e : ENGINES) {
            if (e[0].equals(searchName())) {
                return e[1];
            }
        }
        return ENGINES[0][1];
    }

    static boolean keepsHistory() {
        return instance == null || instance.history.get();
    }

    /** Address a new tab opens with, "" for the start page. */
    static String newTabUrl() {
        String url = instance != null && instance.newTab.is(HOME_PAGE) ? BrowserStore.address(instance.home.get(), searchUrl()) : null;
        return url == null ? "" : url;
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
        if (!engine()) {
            ModuleChat.send(this, ModuleChat.body().warn("The browser needs MCEF Modern, which is not in this build (the Mobile build has no browser)."));
            return;
        }
        mc.execute(() -> mc.method_1507(new BrowserScreen(mc.field_1755)));
    }

    /** One coloured piece of a chat line: text, its colour as 0xRRGGBB (-1 = default) and what a click on it does (or null). */
    public record ChatSeg(String text, int rgb, net.minecraft.class_2558 click) {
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
                    segs.add(new ChatSeg(t, color == null ? -1 : color.method_27716() & 0xFFFFFF, style.method_10970()));
                }
                return java.util.Optional.empty();
            }, net.minecraft.class_2583.field_24360);
        } catch (RuntimeException e) {
            segs.clear();
            segs.add(new ChatSeg(clean(message.getString()), -1, null));
        }
        add(segs);
    }

    public static void chat(String line) {
        add(List.of(new ChatSeg(clean(line), -1, null)));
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
