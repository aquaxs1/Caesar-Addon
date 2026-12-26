package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import java.util.HashMap;
import java.util.Map;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;

/**
 * Line icons for modules, drawn from short stroke lists in a box from -1 to 1: "l" open line, "p" closed shape, "c" circle,
 * "d" dot, "a" arc (centre, radius, from, to in degrees). Which icon a module gets follows from the words in its name;
 * modules without a match show the icon of their category.
 */
final class ModuleIcons {
    /** Words in the module id (the parts between its dashes) and the icon for them; the first match wins. */
    private static final String[][] WORDS = {
        {"heart", "health", "eat"}, {"lamp", "light", "fullbright"}, {"sun", "sky", "atmosphere", "weather", "time"}, {"drop", "water", "jesus", "drip"},
        {"radar", "radar", "sonar", "satellite", "scanner", "detection", "finder", "debug", "activity"},
        {"map", "map", "region", "waypoint", "waypoints", "snapper", "home", "rtp", "outline", "seed", "spots", "tpahere"},
        {"totem", "totem", "totems", "hovertotem", "autototem", "autoinvtotem", "shield", "guard", "protect", "bypass", "trap", "nofall", "anticheat"},
        {"sword", "aura", "mace", "sword", "triggerbot", "tap", "spear", "trident", "knife", "swords", "backtrack", "weapon"},
        {"target", "aim", "crosshair", "tracers", "hit", "arrows", "trajectory", "trajectories", "reach", "target"},
        {"crystal", "crystal", "anchor", "amethyst", "netherite"}, {"pickaxe", "mine", "miner", "tunnel", "hole", "tool", "dig", "city"},
        {"chest", "storage", "shulker", "loot", "inventory", "inv", "dropper", "bone", "picker"},
        {"coin", "ah", "auction", "pay", "earnings", "flipper", "sniper", "stats", "watchlist", "sell", "order"},
        {"chat", "chat", "spam", "roles", "staff", "notifier", "warning", "alerts"}, {"key", "keystrokes", "hotkeys", "key", "macro", "clicker", "click"},
        {"tag", "nametags", "name", "tags"}, {"crown", "crown", "wings", "wreath", "relics"},
        {"person", "character", "skin", "capes", "pet", "emotes", "vanish", "player", "aoi", "luna", "mika", "miku", "sakura", "tralalero", "robot"},
        {"hand", "hand", "swing", "pose"}, {"camera", "freecam", "freelook", "fov", "stream", "hide"}, {"search", "zoom"},
        {"wing", "elytra", "fly", "glide", "firework"}, {"clock", "history", "death", "timer", "blink", "lag"}, {"globe", "browser", "discord", "reconnect", "relog"},
        {"up", "jump", "spider", "walk", "boat", "sneak", "tp", "step", "hotbar", "stuck", "entity"},
        {"note", "music", "spotify", "sound", "video"}, {"eye", "esp", "chams", "xray", "render", "overlay", "glow", "preview"},
        {"spark", "particles", "effect", "effects", "trails", "bubbles", "circles", "glint", "glass", "blur", "spirit"},
        {"palette", "color", "style", "title", "grading", "hud", "gui", "menu"}, {"cube", "block", "blocks", "jelly", "base", "chunk", "chunks", "larp", "spawner"},
        {"text", "font"}, {"gear", "mod", "config", "panel", "settings"},
        {"bolt", "speed", "sprint", "fast", "fastxp", "performance", "reset", "delay", "optimizer", "auto"},
    };
    /** Modules whose words point to the wrong icon. */
    private static final Map<String, String> EXACT = Map.ofEntries(Map.entry("crystal-aura", "crystal"), Map.entry("anchor-aura", "crystal"), Map.entry("click-effects", "spark"),
        Map.entry("amethyst-bypass", "crystal"), Map.entry("low-health-warning", "heart"), Map.entry("name-protect", "tag"), Map.entry("liquid-glass", "drop"),
        Map.entry("click-tp", "up"), Map.entry("logout-spots", "clock"), Map.entry("jump-reset", "up"), Map.entry("no-jump-delay", "up"), Map.entry("sound-finder", "note"),
        Map.entry("hit-bubbles", "spark"), Map.entry("hit-particles", "spark"), Map.entry("hole-esp", "eye"), Map.entry("shulker-preview", "chest"), Map.entry("hand-aura", "hand"),
        Map.entry("autosave-config", "gear"), Map.entry("entity-speed", "bolt"), Map.entry("tp-macro", "up"), Map.entry("light-finder", "lamp"));

    private static final Map<String, String> SHAPES = new HashMap<>();
    private static final Map<String, float[][]> PARSED = new HashMap<>();
    private static final Map<String, String> CHOSEN = new HashMap<>();

    static {
        SHAPES.put("eye", "l -1 0 -.72 -.36 -.38 -.6 0 -.68 .38 -.6 .72 -.36 1 0 ; l -1 0 -.72 .36 -.38 .6 0 .68 .38 .6 .72 .36 1 0 ; c 0 0 .3");
        SHAPES.put("sword", "l .92 -.92 -.28 .28 ; l -.7 0 0 .7 ; l -.42 .42 -.9 .9");
        SHAPES.put("totem", "p 0 -.95 .78 -.62 .7 .2 .4 .66 0 .95 -.4 .66 -.7 .2 -.78 -.62 ; l -.3 -.02 -.06 .24 .36 -.24");
        SHAPES.put("bolt", "p .24 -.98 -.62 .16 -.04 .16 -.24 .98 .62 -.16 .04 -.16");
        SHAPES.put("cube", "p 0 -.95 .82 -.48 .82 .48 0 .95 -.82 .48 -.82 -.48 ; l -.82 -.48 0 0 .82 -.48 ; l 0 0 0 .95");
        SHAPES.put("radar", "c 0 0 .92 ; c 0 0 .46 ; l 0 0 .65 -.65 ; d .36 .28 .13");
        SHAPES.put("coin", "c 0 0 .92 ; l .36 -.38 .1 -.5 -.2 -.46 -.36 -.26 -.24 -.06 .22 .08 .36 .28 .2 .48 -.12 .52 -.38 .38 ; l 0 -.72 0 .72");
        SHAPES.put("chat", "p -.92 -.72 .92 -.72 .92 .42 -.1 .42 -.52 .86 -.52 .42 -.92 .42 ; l -.45 -.32 .45 -.32 ; l -.45 .04 .15 .04");
        SHAPES.put("key", "p -.95 -.6 .95 -.6 .95 .6 -.95 .6 ; d -.55 -.2 .1 ; d -.18 -.2 .1 ; d .18 -.2 .1 ; d .55 -.2 .1 ; l -.45 .24 .45 .24");
        SHAPES.put("camera", "p -.95 -.5 .36 -.5 .36 .5 -.95 .5 ; l .36 -.12 .95 -.45 .95 .45 .36 .12");
        SHAPES.put("search", "c -.16 -.16 .62 ; l .3 .3 .9 .9");
        SHAPES.put("note", "c -.55 .58 .3 ; c .5 .38 .3 ; l -.25 .58 -.25 -.62 .8 -.86 .8 .38");
        SHAPES.put("sun", "c 0 0 .42 ; l 0 -.98 0 -.7 ; l 0 .7 0 .98 ; l -.98 0 -.7 0 ; l .7 0 .98 0 ; l -.69 -.69 -.5 -.5 ; l .5 .5 .69 .69 ; l -.69 .69 -.5 .5 ; l .5 -.5 .69 -.69");
        SHAPES.put("drop", "p 0 -.95 .36 -.38 .6 .1 .6 .44 .36 .78 0 .92 -.36 .78 -.6 .44 -.6 .1 -.36 -.38 ; a 0 .36 .3 20 100");
        SHAPES.put("crown", "p -.92 -.45 -.46 .02 0 -.72 .46 .02 .92 -.45 .72 .66 -.72 .66 ; l -.6 .34 .6 .34");
        SHAPES.put("person", "c 0 -.46 .4 ; l -.78 .92 -.7 .5 -.36 .22 .36 .22 .7 .5 .78 .92");
        SHAPES.put("people", "c -.3 -.42 .36 ; l -.98 .8 -.9 .42 -.6 .18 0 .18 .3 .42 .38 .8 ; a .34 -.42 .36 -85 85 ; l .56 .2 .8 .4 .9 .8");
        SHAPES.put("donut", "c 0 0 .92 ; c 0 0 .34 ; l -.5 -.42 -.34 -.58 ; l .1 -.66 .3 -.6 ; l .6 -.2 .62 .04 ; l .42 .46 .26 .58 ; l -.22 .62 -.42 .5 ; l -.66 .16 -.62 -.06");
        SHAPES.put("power", "a 0 .06 .82 -58 238 ; l 0 -.92 0 -.02");
        SHAPES.put("play", "p -.5 -.78 .82 0 -.5 .78");
        SHAPES.put("image", "p -.95 -.72 .95 -.72 .95 .72 -.95 .72 ; c .44 -.28 .18 ; l -.95 .44 -.4 -.12 .1 .38 .42 .08 .95 .54");
        SHAPES.put("target", "c 0 0 .6 ; l 0 -1 0 -.32 ; l 0 1 0 .32 ; l -1 0 -.32 0 ; l 1 0 .32 0 ; d 0 0 .09");
        SHAPES.put("crystal", "p 0 -.96 .62 -.2 0 .96 -.62 -.2 ; l -.62 -.2 .62 -.2 ; l -.22 -.2 0 .96 .22 -.2 0 -.96 -.22 -.2");
        SHAPES.put("pickaxe", "l -.86 .86 .4 -.4 ; l -.5 -.84 .1 -.72 .52 -.52 .72 -.1 .84 .5");
        SHAPES.put("chest", "p -.92 -.62 .92 -.62 .92 .68 -.92 .68 ; l -.92 -.06 -.18 -.06 ; l .18 -.06 .92 -.06 ; p -.18 -.2 .18 -.2 .18 .2 -.18 .2");
        SHAPES.put("clock", "c 0 0 .92 ; l 0 -.52 0 .06 .4 .3");
        SHAPES.put("map", "p -.92 -.6 -.3 -.84 .3 -.6 .92 -.84 .92 .6 .3 .84 -.3 .6 -.92 .84 ; l -.3 -.84 -.3 .6 ; l .3 -.6 .3 .84");
        SHAPES.put("gear", "c 0 0 .3 ; c 0 0 .64 ; l 0 -.98 0 -.64 ; l 0 .64 0 .98 ; l -.98 0 -.64 0 ; l .64 0 .98 0 ; l -.69 -.69 -.45 -.45 ; l .45 .45 .69 .69 ; l -.69 .69 -.45 .45 ; l .45 -.45 .69 -.69");
        SHAPES.put("globe", "c 0 0 .92 ; l -.92 0 .92 0 ; l 0 -.92 -.4 -.45 -.46 0 -.4 .45 0 .92 .4 .45 .46 0 .4 -.45 0 -.92");
        SHAPES.put("spark", "p -.15 -.95 .08 -.32 .72 -.08 .08 .16 -.15 .8 -.38 .16 -.98 -.08 -.38 -.32 ; l .62 .4 .62 .92 ; l .36 .66 .88 .66");
        SHAPES.put("heart", "p 0 .86 -.7 .2 -.92 -.22 -.8 -.62 -.46 -.78 -.14 -.62 0 -.34 .14 -.62 .46 -.78 .8 -.62 .92 -.22 .7 .2");
        SHAPES.put("palette", "a 0 0 .9 60 380 ; l .85 .3 .6 .42 .3 .36 .2 .56 .45 .78 ; d -.42 -.2 .12 ; d 0 -.5 .12 ; d .44 -.24 .12 ; d -.36 .3 .12");
        SHAPES.put("tag", "p -.95 0 -.4 -.62 .92 -.62 .92 .62 -.4 .62 ; d -.34 0 .13 ; l .02 -.14 .56 -.14 ; l .02 .18 .4 .18");
        SHAPES.put("text", "l -.72 -.5 -.72 -.82 .72 -.82 .72 -.5 ; l 0 -.82 0 .82 ; l -.28 .82 .28 .82");
        SHAPES.put("lamp", "l -.3 .42 -.6 0 -.64 -.34 -.42 -.76 0 -.94 .42 -.76 .64 -.34 .6 0 .3 .42 -.3 .42 ; l -.28 .68 .28 .68 ; l -.14 .94 .14 .94");
        SHAPES.put("hand", "l -.5 .1 -.5 -.5 ; l -.2 .1 -.2 -.86 ; l .1 .1 .1 -.9 ; l .4 .1 .4 -.7 ; l -.5 -.5 -.5 .3 -.2 .9 .4 .9 .7 .4 .86 -.1 .4 .3");
        SHAPES.put("wing", "l -.9 -.7 -.3 -.75 .3 -.5 .75 0 .9 .75 ; l -.9 -.7 -.8 -.2 -.4 -.1 -.45 .25 0 .3 -.05 .62 .45 .55 .9 .75");
        // signs of the browser
        SHAPES.put("back", "l .34 -.74 -.4 0 .34 .74");
        SHAPES.put("forward", "l -.34 -.74 .4 0 -.34 .74");
        SHAPES.put("reload", "a 0 0 .74 -8 298 ; l .4 -1 .37 -.62 .76 -.6");
        SHAPES.put("cross", "l -.56 -.56 .56 .56 ; l .56 -.56 -.56 .56");
        SHAPES.put("plus", "l 0 -.7 0 .7 ; l -.7 0 .7 0");
        SHAPES.put("minus", "l -.7 0 .7 0");
        SHAPES.put("star", "p 0 -.94 .28 -.32 .94 -.26 .44 .18 .6 .84 0 .5 -.6 .84 -.44 .18 -.94 -.26 -.28 -.32");
        SHAPES.put("more", "d -.68 0 .15 ; d 0 0 .15 ; d .68 0 .15");
        SHAPES.put("side", "p -.94 -.72 .94 -.72 .94 .72 -.94 .72 ; l -.26 -.72 -.26 .72 ; l -.7 -.34 -.52 -.34 ; l -.7 -.02 -.52 -.02");
        SHAPES.put("outside", "l .14 -.84 .84 -.84 .84 -.14 ; l .84 -.84 0 0 ; l -.24 -.66 -.84 -.66 -.84 .84 .66 .84 .66 .24");
        SHAPES.put("copy", "p -.3 -.3 .84 -.3 .84 .84 -.3 .84 ; l -.3 .36 -.84 .36 -.84 -.84 .36 -.84 .36 -.3");
        SHAPES.put("check", "l -.74 .04 -.22 .54 .76 -.5");
        SHAPES.put("cut", "c -.5 .6 .3 ; c .5 .6 .3 ; l -.33 .35 .5 -.94 ; l .33 .35 -.5 -.94");
        SHAPES.put("paste", "l -.32 -.72 -.7 -.72 -.7 .92 .7 .92 .7 -.72 .32 -.72 ; p -.32 -.94 .32 -.94 .32 -.5 -.32 -.5 ; l -.34 .04 .34 .04 ; l -.34 .42 .1 .42");
        SHAPES.put("whole", "l -.84 -.34 -.84 -.84 -.34 -.84 ; l .34 -.84 .84 -.84 .84 -.34 ; l .84 .34 .84 .84 .34 .84 ; l -.34 .84 -.84 .84 -.84 .34");
        SHAPES.put("trash", "l -.84 -.56 .84 -.56 ; l -.32 -.56 -.32 -.9 .32 -.9 .32 -.56 ; l -.64 -.56 -.54 .9 .54 .9 .64 -.56");
        SHAPES.put("warn", "p 0 -.88 .96 .8 -.96 .8 ; l 0 -.26 0 .24 ; d 0 .52 .1");
        SHAPES.put("lock", "p -.66 -.12 .66 -.12 .66 .82 -.66 .82 ; l -.4 -.12 -.4 -.42 -.28 -.72 0 -.84 .28 -.72 .4 -.42 .4 -.12");
        SHAPES.put("pen", "p -.86 .86 -.72 .3 .42 -.84 .84 -.42 -.3 .72 ; l .16 -.58 .58 -.16");
        SHAPES.put("undo", "l -.4 -.86 -.86 -.4 -.4 .06 ; l -.86 -.4 .3 -.4 .72 -.18 .86 .2 .72 .58 .3 .8 -.3 .8");
        SHAPES.put("corner", "p -.94 -.72 .94 -.72 .94 .72 -.94 .72 ; p .1 .04 .66 .04 .66 .44 .1 .44");
        SHAPES.put("down", "l -.74 -.34 0 .4 .74 -.34");
        SHAPES.put("above", "l -.74 .34 0 -.4 .74 .34");
        SHAPES.put("up", "l -.6 -.05 0 -.7 .6 -.05 ; l -.6 .65 0 0 .6 .65");
    }

    private ModuleIcons() {
    }

    /** Icon name for a module, or "" when its category icon fits best. */
    static String of(ClientModule m) {
        return CHOSEN.computeIfAbsent(m.id(), id -> {
            if (EXACT.containsKey(id)) {
                return EXACT.get(id);
            }
            java.util.Set<String> parts = new java.util.HashSet<>(java.util.Arrays.asList(id.toLowerCase(java.util.Locale.ROOT).split("[-_ ]")));
            for (String[] row : WORDS) {
                for (int i = 1; i < row.length; i++) {
                    if (parts.contains(row[i])) {
                        return row[0];
                    }
                }
            }
            return "";
        });
    }

    /** Draws the module's icon with radius r; the colour is ARGB. */
    static void draw(ImDrawList dl, ClientModule m, float cx, float cy, float r, int argb, float line) {
        String name = of(m);
        if (name.isEmpty()) {
            category(dl, m.category(), cx, cy, r, argb);
        } else {
            draw(dl, name, cx, cy, r, argb, line);
        }
    }

    static void category(ImDrawList dl, ModuleCategory c, float cx, float cy, float r, int argb) {
        GuiStyles.icon(dl, c, cx, cy, r, SoftUi.abgr(argb));
    }

    static void draw(ImDrawList dl, String name, float cx, float cy, float r, int argb, float line) {
        String shape = SHAPES.get(name);
        if (shape == null || (argb >>> 24) == 0) {
            return;
        }
        int col = SoftUi.abgr(argb);
        for (float[] s : PARSED.computeIfAbsent(name, k -> parse(shape))) {
            switch ((int) s[0]) {
                case 'c' -> dl.addCircle(cx + s[1] * r, cy + s[2] * r, s[3] * r, col, 0, line);
                case 'd' -> dl.addCircleFilled(cx + s[1] * r, cy + s[2] * r, Math.max(line * 0.6f, s[3] * r), col);
                case 'a' -> {
                    dl.pathArcTo(cx + s[1] * r, cy + s[2] * r, s[3] * r, (float) Math.toRadians(s[4]), (float) Math.toRadians(s[5]));
                    dl.pathStroke(col, 0, line);
                }
                default -> {
                    for (int i = 1; i + 1 < s.length; i += 2) {
                        dl.pathLineTo(cx + s[i] * r, cy + s[i + 1] * r);
                    }
                    dl.pathStroke(col, s[0] == 'p' ? imgui.flag.ImDrawFlags.Closed : 0, line);
                    if (s[0] == 'l' && line > 1.4f) { // round ends
                        int n = s.length;
                        dl.addCircleFilled(cx + s[1] * r, cy + s[2] * r, line * 0.48f, col, 8);
                        dl.addCircleFilled(cx + s[n - 2] * r, cy + s[n - 1] * r, line * 0.48f, col, 8);
                    }
                }
            }
        }
    }

    private static float[][] parse(String shape) {
        String[] parts = shape.split(";");
        float[][] out = new float[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            String[] t = parts[i].trim().split("\\s+");
            float[] s = new float[t.length];
            s[0] = t[0].charAt(0);
            for (int k = 1; k < t.length; k++) {
                s[k] = Float.parseFloat(t[k]);
            }
            out[i] = s;
        }
        return out;
    }
}
