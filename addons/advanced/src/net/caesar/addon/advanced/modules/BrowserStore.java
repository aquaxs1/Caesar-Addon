package net.caesar.addon.advanced.modules;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.anubis.client.gui.ThemeImages;
import net.fabricmc.loader.api.FabricLoader;

/**
 * What the browser remembers: bookmarks, history, open tabs, zoom (config/caesar/browser/browser.json) and the small
 * icons of the sites. It all stays on this computer and is no part of configs or config codes.
 */
final class BrowserStore {
    private static final int MOST_VISITS = 600, MOST_ICONS = 300;

    /** A page with a name. at = last visit in milliseconds, 0 for bookmarks. */
    static final class Site {
        String title, url;
        long at;

        Site(String title, String url, long at) {
            this.title = title == null ? "" : title;
            this.url = url;
            this.at = at;
        }

        String name() {
            return this.title.isBlank() ? host(this.url) : this.title;
        }
    }

    private static final ExecutorService DISK = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Caesar browser files");
        t.setDaemon(true);
        return t;
    });
    static final List<Site> BOOKMARKS = new ArrayList<>();
    /** Newest first. */
    static final List<Site> HISTORY = new ArrayList<>();
    /** Tabs of the last time. */
    static final List<Site> TABS = new ArrayList<>();
    static int activeTab;
    static float zoom = 1;
    /** Cookies are to be deleted as soon as the engine runs. */
    static boolean forgetCookies;
    private static final Map<String, ThemeImages.Texture> ICONS = new HashMap<>();
    private static boolean loaded;
    private static long changed;

    private BrowserStore() {
    }

    private static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("browser");
    }

    // ---- two games with the same folder ----

    private static FileChannel held; // a file that stays locked as long as this game runs
    private static int seat;
    private static long asked;

    /**
     * 1 for the first running game that uses this folder, 2 for the next. Chromium can't share its data between two
     * programs: the second one would never get a page and the first would suddenly show a window of Chromium itself.
     * So each further game has data of its own (sign-ins, tabs, history) and starts with a copy of the bookmarks.
     */
    static int seat() {
        for (int n = 1; seat == 0 && n < 20; n++) {
            if (take(n)) {
                seat = n;
            }
        }
        return seat;
    }

    private static boolean take(int n) {
        try {
            Path dir = folder();
            Files.createDirectories(dir);
            FileChannel c = FileChannel.open(dir.resolve("game-" + n + ".lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            if (c.tryLock() == null) {
                c.close();
                return false;
            }
            held = c;
            return true;
        } catch (Exception e) {
            return true; // this disk knows no locks: go on as the only game
        }
    }

    /** True while another game unpacks the engine. When that game was closed meanwhile, this one takes over. */
    static boolean waits() {
        if (seat() == 1 || Files.exists(FabricLoader.getInstance().getConfigDir().resolve("mcef-modern").resolve("jcef").resolve("install.lock"))) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - asked < 1000) {
            return true;
        }
        asked = now;
        FileChannel before = held;
        if (take(1)) {
            seat = 1;
            try {
                before.close();
            } catch (Exception e) {
                // stays locked until the game ends
            }
        }
        return seat != 1;
    }

    private static String file() {
        return seat() == 1 ? "browser.json" : "browser-" + seat() + ".json";
    }

    /** Reads the file once; the first time ever it takes over the old list "Quick Sites". */
    static void load(List<String> quickSites) {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            Path file = folder().resolve(file());
            if (!Files.isRegularFile(file) && Files.isRegularFile(folder().resolve("browser.json"))) {
                read(JsonParser.parseString(Files.readString(folder().resolve("browser.json"), StandardCharsets.UTF_8)).getAsJsonObject(), "bookmarks", BOOKMARKS);
                touch();
                return;
            }
            if (Files.isRegularFile(file)) {
                JsonObject o = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                read(o, "bookmarks", BOOKMARKS);
                read(o, "history", HISTORY);
                read(o, "tabs", TABS);
                activeTab = o.has("active") ? o.get("active").getAsInt() : 0;
                forgetCookies = o.has("forgetCookies");
                zoom = o.has("zoom") ? Math.max(0.5f, Math.min(3, o.get("zoom").getAsFloat())) : 1;
                return;
            }
        } catch (Exception e) {
            System.err.println("[Caesar] The browser's file could not be read: " + e);
        }
        for (String s : quickSites) {
            String url = address(s, "");
            if (url != null) {
                BOOKMARKS.add(new Site("", url, 0));
            }
        }
        if (BOOKMARKS.isEmpty()) {
            BOOKMARKS.add(new Site("YouTube", "https://www.youtube.com/", 0));
            BOOKMARKS.add(new Site("Discord", "https://discord.com/app", 0));
            BOOKMARKS.add(new Site("Minecraft Wiki", "https://minecraft.wiki/", 0));
            BOOKMARKS.add(new Site("DonutSMP", "https://www.donutsmp.net/", 0));
            BOOKMARKS.add(new Site("Reddit", "https://www.reddit.com/", 0));
        }
        touch();
    }

    private static void read(JsonObject o, String key, List<Site> to) {
        if (o.get(key) instanceof JsonArray a) {
            for (JsonElement e : a) {
                JsonObject s = e.getAsJsonObject();
                String url = s.get("url").getAsString();
                if (url.isEmpty() || allowed(url)) {
                    to.add(new Site(s.has("title") ? s.get("title").getAsString() : "", url, s.has("at") ? s.get("at").getAsLong() : 0));
                }
            }
        }
    }

    static void touch() {
        if (changed == 0) {
            changed = System.currentTimeMillis();
        }
    }

    /** Writes the file a few seconds after a change, or at once. */
    static void save(boolean now) {
        if (changed == 0 || !loaded || !now && System.currentTimeMillis() - changed < 4000) {
            return;
        }
        changed = 0;
        JsonObject o = new JsonObject();
        write(o, "bookmarks", BOOKMARKS);
        write(o, "history", HISTORY);
        write(o, "tabs", TABS);
        o.addProperty("active", activeTab);
        if (forgetCookies) {
            o.addProperty("forgetCookies", true);
        }
        o.addProperty("zoom", zoom);
        String text = o.toString(), name = file();
        DISK.execute(() -> {
            try {
                Path dir = folder(), part = dir.resolve(name + ".part");
                Files.createDirectories(dir);
                Files.writeString(part, text, StandardCharsets.UTF_8);
                Files.move(part, dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception e) {
                System.err.println("[Caesar] The browser's file could not be written: " + e);
            }
        });
    }

    private static void write(JsonObject o, String key, List<Site> from) {
        JsonArray a = new JsonArray();
        for (Site s : from) {
            JsonObject e = new JsonObject();
            e.addProperty("title", s.title);
            e.addProperty("url", s.url);
            if (s.at > 0) {
                e.addProperty("at", s.at);
            }
            a.add(e);
        }
        o.add(key, a);
    }

    // ---- addresses ----

    /** Only web pages; no files of this computer, no pages of the engine itself, no other programs. */
    static boolean allowed(String url) {
        String u = url.toLowerCase(Locale.ROOT);
        return u.startsWith("https://") || u.startsWith("http://") || u.equals("about:blank");
    }

    /**
     * Address for what was typed: a web address as it is, "name.end" with https in front, everything else as a search
     * (searchUrl with the words at its end). Null when there is nothing to open.
     */
    static String address(String typed, String searchUrl) {
        String s = typed == null ? "" : typed.strip();
        if (s.isEmpty()) {
            return null;
        }
        if (allowed(s)) {
            return s;
        }
        boolean words = s.contains(" ") || s.contains("://");
        String host = s.split("[/?#]", 2)[0], name = host.replaceFirst(":\\d{1,5}$", "");
        boolean local = name.equalsIgnoreCase("localhost") || name.matches("\\d{1,3}(\\.\\d{1,3}){3}");
        if (!words && (local || name.matches("(?i)[\\p{L}\\p{N}_-]+(\\.[\\p{L}\\p{N}_-]+)*\\.[\\p{L}]{2,}\\.?"))) {
            return (local ? "http://" : "https://") + s;
        }
        return searchUrl.isEmpty() ? null : search(s, searchUrl);
    }

    /** Address that searches for the words, also when they look like an address. */
    static String search(String words, String searchUrl) {
        return searchUrl + java.net.URLEncoder.encode(words.strip(), StandardCharsets.UTF_8);
    }

    static String host(String url) {
        String s = url == null ? "" : url.replaceFirst("^[a-zA-Z]+://", "").split("[/?#]", 2)[0];
        int at = s.lastIndexOf('@');
        s = at >= 0 ? s.substring(at + 1) : s;
        return s.startsWith("www.") ? s.substring(4) : s;
    }

    /** Address without the parts nobody reads. */
    static String brief(String url) {
        String s = url.replaceFirst("^https?://(www\\.)?", "");
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    // ---- bookmarks ----

    static Site bookmark(String url) {
        for (Site s : BOOKMARKS) {
            if (brief(s.url).equalsIgnoreCase(brief(url))) {
                return s;
            }
        }
        return null;
    }

    /** Adds the page or takes it out again; true when it is a bookmark now. */
    static boolean mark(String title, String url) {
        Site old = bookmark(url);
        touch();
        if (old != null) {
            BOOKMARKS.remove(old);
            return false;
        }
        BOOKMARKS.add(new Site(title, url, 0));
        return true;
    }

    // ---- history ----

    static void visited(String url, String title) {
        if (!allowed(url) || url.startsWith("about:")) {
            return;
        }
        String known = title;
        for (int i = 0; i < HISTORY.size(); i++) {
            Site s = HISTORY.get(i);
            if (s.url.equals(url)) {
                known = title.isBlank() ? s.title : title;
                HISTORY.remove(i);
                break;
            }
        }
        HISTORY.add(0, new Site(known, url, System.currentTimeMillis()));
        while (HISTORY.size() > MOST_VISITS) {
            HISTORY.remove(HISTORY.size() - 1);
        }
        touch();
    }

    /** The name of a page comes after its address. */
    static void named(String url, String title) {
        for (int i = 0; i < Math.min(20, HISTORY.size()); i++) {
            if (HISTORY.get(i).url.equals(url)) {
                HISTORY.get(i).title = title;
                touch();
                return;
            }
        }
    }

    /** Pages for typed letters: every word has to be in the name or the address; bookmarks come first. */
    static List<Site> find(String typed, int most) {
        List<Site> out = new ArrayList<>();
        String[] words = typed.toLowerCase(Locale.ROOT).strip().split("\\s+");
        if (words.length == 0 || words[0].isEmpty()) {
            return out;
        }
        List<Site> late = new ArrayList<>();
        for (List<Site> list : List.of(BOOKMARKS, HISTORY)) {
            for (Site s : list) {
                String brief = brief(s.url).toLowerCase(Locale.ROOT), all = brief + " " + s.title.toLowerCase(Locale.ROOT);
                boolean fits = true;
                for (String w : words) {
                    fits &= all.contains(w);
                }
                if (fits && !has(out, s) && !has(late, s)) {
                    (brief.startsWith(words[0]) || s.title.toLowerCase(Locale.ROOT).startsWith(words[0]) ? out : late).add(s);
                }
            }
        }
        out.addAll(late);
        return out.size() > most ? new ArrayList<>(out.subList(0, most)) : out;
    }

    private static boolean has(List<Site> list, Site s) {
        for (Site o : list) {
            if (brief(o.url).equalsIgnoreCase(brief(s.url))) {
                return true;
            }
        }
        return false;
    }

    // ---- icons of the sites ----

    private static String file(String host) {
        return host.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9.-]", "_") + ".png";
    }

    /** Texture number of the site's icon, or 0 when none is known. */
    static int icon(String url) {
        String host = host(url);
        if (host.isEmpty()) {
            return 0;
        }
        if (!ICONS.containsKey(host)) {
            ICONS.put(host, null);
            DISK.execute(() -> {
                try {
                    Path f = folder().resolve("icons").resolve(file(host));
                    if (Files.isRegularFile(f) && Files.size(f) < 200_000) {
                        byte[] png = Files.readAllBytes(f);
                        net.minecraft.class_310.method_1551().execute(() -> put(host, png));
                    }
                } catch (Exception ignored) {
                    // the letter stays
                }
            });
        }
        ThemeImages.Texture t = ICONS.get(host);
        return t == null ? 0 : t.id();
    }

    private static void put(String host, byte[] png) {
        try {
            if (ICONS.get(host) == null) {
                ICONS.put(host, ThemeImages.decode(png, "site icon", false));
            }
        } catch (Throwable ignored) {
            // no picture: the letter stays
        }
    }

    /** A page sent its icon as a PNG of 64 x 64 pixels. */
    static void icon(String url, byte[] png) {
        String host = host(url);
        if (host.isEmpty() || !png(png) || ICONS.get(host) != null || ICONS.size() > MOST_ICONS) {
            return;
        }
        put(host, png);
        DISK.execute(() -> {
            try {
                Path dir = folder().resolve("icons");
                Files.createDirectories(dir);
                Files.write(dir.resolve(file(host)), png);
            } catch (Exception ignored) {
                // only a picture
            }
        });
    }

    /** A real, small PNG: signature and size are read before any decoder sees it. */
    private static boolean png(byte[] b) {
        if (b.length < 33 || b.length > 100_000 || (b[0] & 0xFF) != 0x89 || b[1] != 'P' || b[2] != 'N' || b[3] != 'G') {
            return false;
        }
        int w = java.nio.ByteBuffer.wrap(b, 16, 4).getInt(), h = java.nio.ByteBuffer.wrap(b, 20, 4).getInt();
        return w == 64 && h == 64;
    }

    static void clearHistory() {
        HISTORY.clear();
        touch();
        save(true);
    }
}
