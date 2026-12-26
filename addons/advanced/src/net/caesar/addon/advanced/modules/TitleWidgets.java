package net.caesar.addon.advanced.modules;

import static net.caesar.addon.advanced.modules.TitleScreens.c;
import static net.caesar.addon.advanced.modules.TitleScreens.mix;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.jna.Function;
import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Guid;
import com.sun.jna.platform.win32.Ole32;
import com.sun.jna.platform.win32.WTypes;
import com.sun.jna.ptr.FloatByReference;
import com.sun.jna.ptr.PointerByReference;
import imgui.ImDrawList;
import imgui.ImFont;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.management.ManagementFactory;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.anubis.client.gui.ThemeImages;
import net.anubis.client.gui.mainmenu.MenuContext;
import net.anubis.client.util.spotify.MediaSession;
import net.anubis.client.util.spotify.PlayerSource;
import net.minecraft.class_2960;
import net.minecraft.class_310;

/**
 * The extra title screen widgets: Smooth Clock, Music Player, Weather, System Monitor, Rotating Block and Music
 * Visualizer (see {@link TitleKit#column}). Every data source runs on its own daemon thread and only while a widget that
 * needs it was drawn in the last few seconds, so nothing polls in game.
 *
 * Sources: music = the client's media-session reader (Windows: any app that plays media, e.g. Spotify or a browser;
 * macOS/Linux: Spotify); weather = wttr.in (location from the PC's IP address, or the city set in the module);
 * CPU/RAM = Java's OperatingSystemMXBean, CPU temperature = OSHI sensors, GPU = nvidia-smi or Windows' GPU engine
 * performance counters (via OSHI's WMI); visualizer = the Windows audio peak meter of the default output device
 * (loudness of whatever plays on the PC, not a frequency spectrum).
 */
final class TitleWidgets {
    private TitleWidgets() {
    }

    /** Widget height in GUI units (times ctx.scale()), used to skip widgets that would not fit on screen. */
    static float height(String kind) {
        return switch (kind) {
            case "smoothclock" -> 116;
            case "music" -> 104;
            case "visualizer" -> 70;
            case "weather" -> 92;
            case "system" -> 128;
            case "block" -> 104;
            default -> 90;
        };
    }

    static float draw(MenuContext ctx, String kind, float x, float y, float w, float a) {
        return switch (kind) {
            case "smoothclock" -> smoothClock(ctx, x, y, w, a);
            case "music" -> music(ctx, x, y, w, a);
            case "visualizer" -> visualizer(ctx, x, y, w, a);
            case "weather" -> weather(ctx, x, y, w, a);
            case "system" -> system(ctx, x, y, w, a);
            default -> block(ctx, x, y, w, a);
        } ;
    }

    // ------------------------------------------------------------------ helpers

    private static float textW(ImFont f, int size, String s) {
        return f.calcTextSizeA(size, Float.MAX_VALUE, 0, s).x;
    }

    private static float approach(float current, float target, float dt, float speed) {
        return current + (target - current) * (1 - (float) Math.exp(-speed * Math.max(0.0f, dt)));
    }

    private static boolean clickIn(MenuContext ctx, float x, float y, float w, float h, float a) {
        return a > 0.5f && ctx.inside(x, y, w, h) && ctx.clicked() && !TitleScreens.wasClicked;
    }

    private static String mmss(long ms) {
        long s = Math.max(0, ms / 1000);
        return s / 60 + ":" + String.format("%02d", s % 60);
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static Thread daemon(Runnable r, String name) {
        Thread t = new Thread(r, name);
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
        return t;
    }

    // ------------------------------------------------------------------ Smooth Clock

    private static final char[] SHOWN = new char[8];
    private static final char[] PREVIOUS = new char[8];
    private static final float[] CHANGED = new float[8];

    /**
     * Digits for the smooth clock, drawn once with Java2D at 192 px into one texture so the big time stays sharp
     * (ImGui fonts here are baked at 28 px at most and turn blurry when scaled up).
     */
    static final class ClockGlyphs {
        static final String CHARS = "0123456789:";
        static final int PX = 192;
        static final float[] U0 = new float[CHARS.length()], U1 = new float[CHARS.length()], ADV = new float[CHARS.length()];
        static float lineH;
        static ThemeImages.Texture tex;
        static boolean tried;

        static ThemeImages.Texture get() {
            if (tried) {
                return tex;
            }
            tried = true;
            try {
                java.awt.Font font = null;
                for (String path : new String[]{"/assets/caesar/fonts/geist-semibold.ttf", "/assets/anubis/fonts/geist-semibold.ttf"}) {
                    try (InputStream in = TitleWidgets.class.getResourceAsStream(path)) {
                        if (in != null) {
                            font = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, in);
                            break;
                        }
                    } catch (Throwable ignored) {
                        // next
                    }
                }
                if (font == null) {
                    font = new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, PX);
                }
                font = font.deriveFont((float) PX);
                java.awt.image.BufferedImage probe = new java.awt.image.BufferedImage(1, 1, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                java.awt.FontMetrics fm = probe.createGraphics().getFontMetrics(font);
                int pad = 6, width = pad, height = fm.getAscent() + fm.getDescent();
                int[] xs = new int[CHARS.length()];
                for (int i = 0; i < CHARS.length(); i++) {
                    xs[i] = width;
                    width += fm.charWidth(CHARS.charAt(i)) + pad * 2;
                }
                java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                java.awt.Graphics2D g = img.createGraphics();
                g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setRenderingHint(java.awt.RenderingHints.KEY_FRACTIONALMETRICS, java.awt.RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g.setFont(font);
                g.setColor(java.awt.Color.WHITE);
                for (int i = 0; i < CHARS.length(); i++) {
                    int cw = fm.charWidth(CHARS.charAt(i));
                    g.drawString(String.valueOf(CHARS.charAt(i)), xs[i] + pad, fm.getAscent());
                    U0[i] = (float) (xs[i] + pad) / width;
                    U1[i] = (float) (xs[i] + pad + cw) / width;
                    ADV[i] = cw / (float) PX;
                }
                g.dispose();
                lineH = height / (float) PX;
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                javax.imageio.ImageIO.write(img, "png", out);
                tex = ThemeImages.decode(out.toByteArray(), "title clock digits", false);
            } catch (Throwable e) {
                tex = null;
            }
            return tex;
        }
    }

    private static float glyphW(ImFont f, int size, char ch) {
        int i = ClockGlyphs.CHARS.indexOf(ch);
        return ClockGlyphs.get() != null && i >= 0 ? ClockGlyphs.ADV[i] * size : textW(f, size, String.valueOf(ch));
    }

    private static void glyph(ImDrawList dl, ImFont f, int size, float x, float y, int col, char ch) {
        ThemeImages.Texture t = ClockGlyphs.get();
        int i = ClockGlyphs.CHARS.indexOf(ch);
        if (t == null || i < 0) {
            dl.addText(f, size, x, y, col, String.valueOf(ch));
            return;
        }
        // the Java2D line is taller than the ImGui one: centre it on the same box
        float lh = ClockGlyphs.lineH * size, oy = (size - lh) / 2;
        dl.addImage(t.id(), x, y + oy, x + ClockGlyphs.ADV[i] * size, y + oy + lh, ClockGlyphs.U0[i], 0, ClockGlyphs.U1[i], 1, col);
    }

    /** Big time without a card: changing digits roll up, the seconds run along a thin line. */
    static float smoothClock(MenuContext ctx, float x, float y, float w, float a) {
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), h = height("smoothclock") * u, t = ctx.time();
        ImFont f = ctx.nameFont();
        int size = Math.round(Math.min(78 * u, w * 0.26f));
        LocalDateTime now = LocalDateTime.now();
        String time = now.format(DateTimeFormatter.ofPattern("HH:mm"));
        float digit = glyphW(f, size, '0'), colon = glyphW(f, size, ':') * 1.2f;
        float total = digit * 4 + colon, cx = x + (w - total) / 2, ty = y + 4 * u;
        dl.pushClipRect(x, ty, x + w, ty + size * 1.05f, true);
        for (int i = 0; i < time.length(); i++) {
            char ch = time.charAt(i);
            float cw = ch == ':' ? colon : digit;
            if (SHOWN[i] != ch) {
                PREVIOUS[i] = SHOWN[i] == 0 ? ch : SHOWN[i];
                SHOWN[i] = ch;
                CHANGED[i] = t;
            } else if (CHANGED[i] > t) {
                CHANGED[i] = -1; // the menu time starts again with every title screen
            }
            float p = Math.min(1, (t - CHANGED[i]) / 0.45f);
            p = 1 - (1 - p) * (1 - p) * (1 - p);
            float gx = cx + (cw - glyphW(f, size, ch)) / 2;
            if (ch == ':') {
                float blink = 0.55f + 0.45f * (float) Math.cos(now.getNano() / 1.0e9 * Math.PI * 2);
                glyph(dl, f, size, gx, ty, c(0xFFFFFFFF, a * blink), ch);
            } else if (p < 1 && PREVIOUS[i] != ch) {
                char old = PREVIOUS[i];
                float ox = cx + (cw - glyphW(f, size, old)) / 2;
                glyph(dl, f, size, ox, ty - p * size * 0.7f, c(0xFFFFFFFF, a * (1 - p)), old);
                glyph(dl, f, size, gx, ty + (1 - p) * size * 0.7f, c(0xFFFFFFFF, a * p), ch);
            } else {
                glyph(dl, f, size, gx, ty, c(0xFFFFFFFF, a), ch);
            }
            cx += cw;
        }
        dl.popClipRect();
        // seconds: a soft gold line that fills once per minute
        float lineY = ty + size * 1.08f, lw = total, lx = x + (w - lw) / 2;
        float sec = (now.getSecond() + now.getNano() / 1.0e9f) / 60.0f;
        dl.addRectFilled(lx, lineY, lx + lw, lineY + 3 * u, c(0xFFFFFFFF, 0.18f * a), 2 * u);
        dl.addRectFilled(lx, lineY, lx + lw * sec, lineY + 3 * u, c(TitleScreenModule.widgetAccent(), 0.9f * a), 2 * u);
        dl.addCircleFilled(lx + lw * sec, lineY + 1.5f * u, 4 * u, c(0xFFFFE6B0, a), 12);
        String date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH));
        ImFont tag = TitleKit.tag(ctx);
        ctx.text(dl, tag, x + (w - ctx.textWidth(tag, date)) / 2, lineY + 10 * u, 0xFFFFFFFF, 0.75f * a, date);
        return h;
    }

    // ------------------------------------------------------------------ Music Player

    static final class Media {
        static volatile String title, artist;
        static volatile long duration, position, sampledAt;
        static volatile boolean playing, available;
        static volatile double rate = 1;
        static volatile byte[] cover;
        static volatile int coverVersion;
        static volatile long seen;
        /** Clicks not handed on yet: skips to the next (+) or previous (-) song, and presses of play/pause. */
        private static final AtomicInteger SKIPS = new AtomicInteger(), TOGGLES = new AtomicInteger();
        /** Until when the clicked state counts: the player needs a moment before it reports the new one. */
        private static volatile long settleUntil;
        private static final Object WAKE = new Object();
        private static final int COVER_SIDE = 256;
        private static byte[] coverSource;
        private static int coverSourceVersion = -1;
        private static Thread thread;
        private static ThemeImages.Texture coverTexture;
        private static int coverTextureVersion = -1;

        static void ensure() {
            seen = System.currentTimeMillis();
            if (thread == null) {
                thread = daemon(Media::run, "Caesar title music");
            }
        }

        /** A click on the widget (render thread): shown at once, handed to the player by the reader thread right away. */
        static void click(int kind) {
            if (kind == 1) {
                if (!available) {
                    return;
                }
                position = positionNow();
                sampledAt = System.currentTimeMillis();
                playing = !playing;
                settleUntil = sampledAt + 2500;
                TOGGLES.incrementAndGet();
            } else {
                SKIPS.addAndGet(kind == 2 ? 1 : -1);
            }
            synchronized (WAKE) {
                WAKE.notifyAll();
            }
        }

        private static boolean clicked() {
            return TOGGLES.get() != 0 || SKIPS.get() != 0;
        }

        private static void pause(long ms) {
            synchronized (WAKE) {
                if (!clicked()) {
                    try {
                        WAKE.wait(ms);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }

        /** The picture at the size the widget needs, made here so the title screen does not stop for a large cover. */
        private static byte[] shrink(byte[] bytes) {
            try {
                java.awt.image.BufferedImage in = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                if (in == null || Math.max(in.getWidth(), in.getHeight()) <= COVER_SIDE) {
                    return bytes;
                }
                float k = COVER_SIDE / (float) Math.max(in.getWidth(), in.getHeight());
                int w = Math.max(1, Math.round(in.getWidth() * k)), h = Math.max(1, Math.round(in.getHeight() * k));
                java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                java.awt.Graphics2D g = out.createGraphics();
                g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(in.getScaledInstance(w, h, java.awt.Image.SCALE_AREA_AVERAGING), 0, 0, null);
                g.dispose();
                java.io.ByteArrayOutputStream png = new java.io.ByteArrayOutputStream();
                return javax.imageio.ImageIO.write(out, "png", png) ? png.toByteArray() : bytes;
            } catch (Exception | LinkageError e) {
                return bytes;
            }
        }

        private static void run() {
            Object source = null;
            while (true) {
                if (System.currentTimeMillis() - seen > 5000) {
                    sleep(500);
                    continue;
                }
                try {
                    if (source == null) {
                        // Windows: the current media session of any app; macOS/Linux: Spotify
                        source = Platform.isWindows() ? new MediaSession(null) : PlayerSource.spotify();
                    }
                    PlayerSource p = (PlayerSource) source;
                    if ((TOGGLES.getAndSet(0) & 1) == 1) {
                        p.togglePlayPause();
                    }
                    int skips = SKIPS.getAndSet(0);
                    if (skips > 0) {
                        p.skipNext();
                    } else if (skips < 0) {
                        p.skipPrevious();
                    }
                    MediaSession.Snapshot s = p.poll();
                    if (TOGGLES.get() != 0) {
                        continue; // clicked while reading: this state is old already
                    }
                    if (s != null && s.title() != null && !s.title().isBlank()) {
                        title = s.title();
                        artist = s.artist();
                        duration = s.durationMs();
                        boolean now = s.state() == MediaSession.PlaybackState.PLAYING;
                        if (now == playing || System.currentTimeMillis() > settleUntil) {
                            position = s.positionMs();
                            sampledAt = s.sampledAtMs() > 0 ? s.sampledAtMs() : System.currentTimeMillis();
                            playing = now;
                        }
                        rate = s.rate() > 0 ? s.rate() : 1;
                        if (s.hasThumbnail() && s.thumbnailVersion() != coverSourceVersion) {
                            coverSourceVersion = s.thumbnailVersion();
                            byte[] art = s.thumbnail();
                            if (!java.util.Arrays.equals(art, coverSource)) { // players send the same cover again on pause and play
                                coverSource = art;
                                cover = shrink(art);
                                coverVersion++;
                            }
                        }
                        available = true;
                    } else {
                        available = false;
                        playing = false;
                    }
                } catch (Throwable e) {
                    available = false;
                    if (e instanceof LinkageError) {
                        // no media reader in this client: stop asking
                        return;
                    }
                }
                pause(System.currentTimeMillis() < settleUntil ? 250 : 1000);
            }
        }

        static long positionNow() {
            long p = position;
            if (playing) {
                p += (long) ((System.currentTimeMillis() - sampledAt) * rate);
            }
            return duration > 0 ? Math.min(duration, Math.max(0, p)) : Math.max(0, p);
        }

        static ThemeImages.Texture cover() {
            byte[] bytes = cover;
            if (bytes != null && coverTextureVersion != coverVersion) {
                coverTextureVersion = coverVersion;
                ThemeImages.get().retireTexture(coverTexture);
                try {
                    coverTexture = ThemeImages.decode(bytes, "title music cover", false);
                } catch (Throwable e) {
                    coverTexture = null;
                }
            }
            return coverTexture;
        }
    }

    static float music(MenuContext ctx, float x, float y, float w, float a) {
        Media.ensure();
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), h = height("music") * u, pad = 14 * u, cs = h - 2 * pad;
        TitleScreens.glass(dl, x, y, w, h, 16 * u, a);
        float cx = x + pad, cy = y + pad;
        ThemeImages.Texture cover = Media.available ? Media.cover() : null;
        if (cover != null) {
            dl.addImageRounded(cover.id(), cx, cy, cx + cs, cy + cs, 0, 0, 1, 1, c(0xFFFFFFFF, a), 10 * u);
        } else {
            dl.addRectFilledMultiColor(cx, cy, cx + cs, cy + cs, c(0xFF7A1424, a), c(0xFFB0302A, a), c(0xFFE8742C, a), c(0xFF5A1420, a));
            // a note glyph
            float nx = cx + cs * 0.42f, ny = cy + cs * 0.68f, r = cs * 0.11f;
            dl.addCircleFilled(nx, ny, r, c(0xFFFFFFFF, 0.9f * a), 16);
            dl.addRectFilled(nx + r * 0.6f, cy + cs * 0.26f, nx + r * 1.0f, ny, c(0xFFFFFFFF, 0.9f * a));
            dl.addRectFilled(nx + r * 0.6f, cy + cs * 0.26f, nx + r * 2.6f, cy + cs * 0.36f, c(0xFFFFFFFF, 0.9f * a));
        }
        float tx = cx + cs + 12 * u, tw = x + w - pad - tx;
        String title = Media.available ? Media.title : "Nothing playing";
        String artist = Media.available ? (Media.artist == null ? "" : Media.artist) : "Play a song to see it here";
        ctx.text(dl, TitleKit.body(ctx), tx, cy, 0xFFFFFFFF, a, fit(ctx, TitleKit.body(ctx), title, tw));
        ctx.text(dl, TitleKit.tag(ctx), tx, cy + ctx.textHeight(TitleKit.body(ctx)) + 2 * u, 0xFFFFE6D2, 0.7f * a, fit(ctx, TitleKit.tag(ctx), artist, tw));
        // progress bar along the bottom, buttons centred above it with the times on both sides
        float barY = y + h - pad - 4 * u, barX = tx, barW = x + w - pad - tx;
        float br = 12 * u, by = barY - 8 * u - br, mid = barX + barW / 2;
        button(ctx, dl, mid - 2 * br - 6 * u, by, br * 0.8f, a, 3);
        button(ctx, dl, mid, by, br, a, 1);
        button(ctx, dl, mid + 2 * br + 6 * u, by, br * 0.8f, a, 2);
        long dur = Media.duration, pos = Media.available ? Media.positionNow() : 0;
        float p = dur > 0 ? Math.min(1, pos / (float) dur) : 0;
        dl.addRectFilled(barX, barY, barX + barW, barY + 4 * u, c(0xFFFFFFFF, 0.2f * a), 2 * u);
        dl.addRectFilled(barX, barY, barX + barW * p, barY + 4 * u, c(TitleScreenModule.widgetAccent(), 0.95f * a), 2 * u);
        if (dur > 0) {
            dl.addCircleFilled(barX + barW * p, barY + 2 * u, 4 * u, c(0xFFFFE6B0, a), 12);
            ImFont tag = TitleKit.tag(ctx);
            String left = mmss(pos), right = mmss(dur);
            float ly = by - ctx.textHeight(tag) / 2;
            ctx.text(dl, tag, barX, ly, 0xFFFFFFFF, 0.6f * a, left);
            ctx.text(dl, tag, barX + barW - ctx.textWidth(tag, right), ly, 0xFFFFFFFF, 0.6f * a, right);
        }
        return h;
    }

    /** kind 1 = play/pause, 2 = next, 3 = previous. */
    private static void button(MenuContext ctx, ImDrawList dl, float cx, float cy, float r, float a, int kind) {
        boolean over = a > 0.5f && ctx.inside(cx - r, cy - r, 2 * r, 2 * r);
        dl.addCircleFilled(cx, cy, r, c(kind == 1 ? 0xFFFFFFFF : 0x33FFFFFF, (over ? 1.0f : 0.85f) * a), 24);
        int col = kind == 1 ? c(0xFF1A1420, a) : c(0xFFFFFFFF, a);
        float s = r * 0.45f;
        if (kind == 1) {
            if (Media.playing) {
                dl.addRectFilled(cx - s * 0.8f, cy - s, cx - s * 0.25f, cy + s, col, 1);
                dl.addRectFilled(cx + s * 0.25f, cy - s, cx + s * 0.8f, cy + s, col, 1);
            } else {
                dl.addTriangleFilled(cx - s * 0.6f, cy - s, cx - s * 0.6f, cy + s, cx + s, cy, col);
            }
        } else {
            float d = kind == 2 ? 1 : -1;
            dl.addTriangleFilled(cx - d * s * 0.7f, cy - s * 0.8f, cx - d * s * 0.7f, cy + s * 0.8f, cx + d * s * 0.5f, cy, col);
            dl.addRectFilled(Math.min(cx + d * s * 0.5f, cx + d * s * 0.8f), cy - s * 0.8f, Math.max(cx + d * s * 0.5f, cx + d * s * 0.8f), cy + s * 0.8f, col);
        }
        if (over && ctx.clicked() && !TitleScreens.wasClicked) {
            Media.click(kind);
        }
    }

    private static String fit(MenuContext ctx, ImFont f, String s, float max) {
        if (s == null) {
            return "";
        }
        if (ctx.textWidth(f, s) <= max) {
            return s;
        }
        while (s.length() > 1 && ctx.textWidth(f, s + "...") > max) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "...";
    }

    // ------------------------------------------------------------------ Music Visualizer

    /** Peak level (0..1) of the default Windows output device, read through the Core Audio COM interfaces. */
    static final class AudioMeter {
        static volatile float peak;
        static volatile boolean available;
        static volatile long seen;
        private static Thread thread;
        private static final String CLSID_ENUMERATOR = "BCDE0395-E52F-467C-8E3D-C4579291692E";
        private static final String IID_ENUMERATOR = "A95664D2-9614-4F35-A746-DE8DB63617E6";
        private static final String IID_METER = "C02216F6-8C67-4B5B-9D00-D008E73E0064";

        static void ensure() {
            seen = System.currentTimeMillis();
            if (thread == null && Platform.isWindows()) {
                thread = daemon(AudioMeter::run, "Caesar title audio meter");
            }
        }

        /** Calls method number index of a COM object's vtable (stdcall), the object pointer first. */
        private static int call(Pointer obj, int index, Object... args) {
            Pointer vtbl = obj.getPointer(0);
            Function f = Function.getFunction(vtbl.getPointer((long) index * Native.POINTER_SIZE), Function.ALT_CONVENTION);
            Object[] all = new Object[args.length + 1];
            all[0] = obj;
            System.arraycopy(args, 0, all, 1, args.length);
            return f.invokeInt(all);
        }

        private static void release(Pointer obj) {
            if (obj != null) {
                call(obj, 2);
            }
        }

        private static void run() {
            try {
                Ole32.INSTANCE.CoInitializeEx(null, Ole32.COINIT_MULTITHREADED);
                PointerByReference ref = new PointerByReference();
                if (Ole32.INSTANCE.CoCreateInstance(new Guid.GUID(CLSID_ENUMERATOR), null, WTypes.CLSCTX_ALL, new Guid.GUID(IID_ENUMERATOR), ref).intValue() != 0) {
                    return;
                }
                Pointer enumerator = ref.getValue();
                Pointer meter = null;
                long deviceAt = 0;
                FloatByReference value = new FloatByReference();
                while (true) {
                    long now = System.currentTimeMillis();
                    if (now - seen > 4000) {
                        release(meter);
                        meter = null;
                        available = false;
                        sleep(400);
                        continue;
                    }
                    if (meter == null || now - deviceAt > 5000) {
                        // the default output device can change (headset plugged in): look it up again every few seconds
                        release(meter);
                        meter = null;
                        deviceAt = now;
                        PointerByReference device = new PointerByReference();
                        if (call(enumerator, 4, 0, 1, device) == 0 && device.getValue() != null) {
                            PointerByReference m = new PointerByReference();
                            if (call(device.getValue(), 3, new Guid.GUID(IID_METER), WTypes.CLSCTX_ALL, Pointer.NULL, m) == 0) {
                                meter = m.getValue();
                            }
                            release(device.getValue());
                        }
                    }
                    if (meter != null && call(meter, 3, value) == 0) {
                        peak = Math.max(0, Math.min(1, value.getValue()));
                        available = true;
                    } else {
                        available = false;
                    }
                    sleep(30);
                }
            } catch (Throwable e) {
                available = false;
            }
        }
    }

    private static final float[] BARS = new float[28];
    private static float level, lastBarsTime = -1;

    /** Bars that move with the loudness of the music that plays on the PC. */
    static float visualizer(MenuContext ctx, float x, float y, float w, float a) {
        AudioMeter.ensure();
        Media.ensure();
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), h = height("visualizer") * u, t = ctx.time();
        float dt = lastBarsTime < 0 ? 0.016f : Math.min(0.1f, Math.max(0, t - lastBarsTime));
        lastBarsTime = t;
        TitleScreens.glass(dl, x, y, w, h, 16 * u, a);
        float target;
        if (AudioMeter.available) {
            target = (float) Math.pow(AudioMeter.peak, 0.6);
        } else if (Media.playing) {
            // no meter (macOS/Linux): a soft beat while music plays
            target = 0.45f + 0.3f * (float) Math.pow(Math.abs(Math.sin(t * Math.PI * 2.0)), 4);
        } else {
            target = 0.05f;
        }
        level = target > level ? approach(level, target, dt, 30) : approach(level, target, dt, 5);
        int n = BARS.length;
        float pad = 14 * u, gap = 3 * u, bw = (w - 2 * pad - gap * (n - 1)) / n, base = y + h - 12 * u, maxH = h - 26 * u;
        for (int i = 0; i < n; i++) {
            // each bar has its own wobble so the row looks alive; the level drives all of them
            float k = 0.35f + 0.65f * (float) Math.abs(Math.sin(t * (2.1 + (i % 7) * 0.53) + i * 1.7) * Math.cos(t * (1.3 + (i % 5) * 0.41) + i));
            float shape = 0.55f + 0.45f * (float) Math.sin(Math.PI * (i + 0.5) / n);
            float v = Math.max(0.04f, level * k * shape + 0.03f);
            BARS[i] = v > BARS[i] ? approach(BARS[i], v, dt, 25) : approach(BARS[i], v, dt, 7);
            float bh = Math.max(2 * u, BARS[i] * maxH), bx = x + pad + i * (bw + gap);
            int top = c(mix(0xFFE8742C, TitleScreenModule.widgetAccent(), BARS[i]), a), bottom = c(0xFFB0302A, a);
            dl.addRectFilledMultiColor(bx, base - bh, bx + bw, base, top, top, bottom, bottom);
            dl.addRectFilled(bx, base - bh - 2 * u, bx + bw, base - bh, c(0xFFFFE6B0, 0.8f * a));
        }
        String label = AudioMeter.available || Media.playing ? "NOW PLAYING" : "SILENCE";
        ctx.text(dl, TitleKit.tag(ctx), x + 14 * u, y + 7 * u, 0xFFFFFFFF, 0.5f * a, label);
        return h;
    }

    // ------------------------------------------------------------------ Weather

    static final class Weather {
        static volatile String temp = null, desc = "", place = "";
        static volatile int code;
        static volatile boolean failed;
        private static volatile long fetchedAt, triedAt;
        private static volatile String fetchedFor;
        private static volatile boolean busy;

        static void ensure() {
            String city = TitleScreenModule.weatherCity();
            long now = System.currentTimeMillis();
            boolean stale = !city.equals(fetchedFor) || now - fetchedAt > 20 * 60_000L;
            if (stale && !busy && now - triedAt > (failed ? 120_000L : 5_000L)) {
                busy = true;
                triedAt = now;
                daemon(() -> fetch(city), "Caesar title weather");
            }
        }

        private static void fetch(String city) {
            try {
                String path = city.isBlank() ? "" : URLEncoder.encode(city.trim(), StandardCharsets.UTF_8).replace("+", "%20");
                HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
                HttpRequest req = HttpRequest.newBuilder(URI.create("https://wttr.in/" + path + "?format=j1"))
                    .timeout(Duration.ofSeconds(15)).header("User-Agent", "curl/8.0 CaesarClient").build();
                HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() != 200) {
                    throw new IllegalStateException("weather " + res.statusCode());
                }
                JsonObject root = JsonParser.parseString(res.body()).getAsJsonObject();
                JsonObject cur = root.getAsJsonArray("current_condition").get(0).getAsJsonObject();
                temp = cur.get("temp_C").getAsString();
                code = cur.get("weatherCode").getAsInt();
                desc = cur.getAsJsonArray("weatherDesc").get(0).getAsJsonObject().get("value").getAsString().trim();
                try {
                    place = root.getAsJsonArray("nearest_area").get(0).getAsJsonObject().getAsJsonArray("areaName").get(0).getAsJsonObject().get("value").getAsString();
                } catch (Throwable e) {
                    place = city;
                }
                if (!city.isBlank()) {
                    place = city.trim();
                }
                fetchedFor = city;
                fetchedAt = System.currentTimeMillis();
                failed = false;
            } catch (Throwable e) {
                failed = true;
            } finally {
                busy = false;
            }
        }

        /** 0 clear, 1 partly cloudy, 2 cloudy, 3 fog, 4 rain, 5 snow, 6 thunder (wttr.in / WWO weather codes). */
        static int kind() {
            int c = code;
            if (c == 113) {
                return 0;
            }
            if (c == 116) {
                return 1;
            }
            if (c == 119 || c == 122) {
                return 2;
            }
            if (c == 143 || c == 248 || c == 260) {
                return 3;
            }
            if (c == 200 || c >= 386 && c <= 395) {
                return 6;
            }
            if (c == 179 || c == 182 || c == 185 || c == 227 || c == 230 || c >= 320 && c <= 338 || c >= 368 && c <= 377 || c == 350) {
                return 5;
            }
            return 4;
        }
    }

    static float weather(MenuContext ctx, float x, float y, float w, float a) {
        Weather.ensure();
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), h = height("weather") * u, t = ctx.time();
        TitleScreens.glass(dl, x, y, w, h, 16 * u, a);
        // animated icon on the left
        float ix = x + 52 * u, iy = y + h / 2;
        int kind = Weather.temp == null ? 1 : Weather.kind();
        if (kind <= 1) {
            float sx = ix - (kind == 1 ? 10 * u : 0), sy = iy - (kind == 1 ? 8 * u : 0);
            for (int i = 0; i < 8; i++) {
                double ang = t * 0.4 + Math.PI * 2 * i / 8;
                float r0 = 17 * u, r1 = (22 + 2 * (float) Math.sin(t * 2 + i)) * u;
                dl.addLine(sx + (float) Math.cos(ang) * r0, sy + (float) Math.sin(ang) * r0, sx + (float) Math.cos(ang) * r1, sy + (float) Math.sin(ang) * r1, c(0xFFFFD27A, a), Math.max(1, 2 * u));
            }
            dl.addCircleFilled(sx, sy, 13 * u, c(0xFFFFC94A, a), 24);
        }
        if (kind >= 1) {
            int col = kind >= 4 ? 0xFFB9C2D6 : 0xFFF4F6FA;
            for (int i = 0; i < (kind == 1 ? 1 : 2); i++) {
                float drift = (float) Math.sin(t * 0.5 + i * 2.1) * 6 * u;
                float cxx = ix + (i == 0 ? 6 : -12) * u + drift, cyy = iy + (i == 0 ? 6 : -6) * u;
                cloud(dl, cxx, cyy, (i == 0 ? 1.0f : 0.8f) * u, c(col, a * (i == 0 ? 1 : 0.75f)));
            }
        }
        if (kind == 4 || kind == 6) {
            for (int i = 0; i < 6; i++) {
                float p = (float) ((t * 1.6 + i * 0.37) % 1.0);
                float dx = ix - 12 * u + i * 5 * u, dy = iy + 16 * u + p * 18 * u;
                dl.addLine(dx, dy, dx - 2 * u, dy + 5 * u, c(0xFF7FB8FF, a * (1 - p)), Math.max(1, 1.6f * u));
            }
        }
        if (kind == 5) {
            for (int i = 0; i < 6; i++) {
                float p = (float) ((t * 0.6 + i * 0.29) % 1.0);
                float dx = ix - 12 * u + i * 5 * u + (float) Math.sin(t * 2 + i) * 2 * u, dy = iy + 16 * u + p * 18 * u;
                dl.addCircleFilled(dx, dy, 1.8f * u, c(0xFFFFFFFF, a * (1 - p)), 8);
            }
        }
        if (kind == 6 && (t % 3.0f) < 0.12f) {
            dl.addTriangleFilled(ix, iy + 10 * u, ix - 6 * u, iy + 24 * u, ix + 2 * u, iy + 22 * u, c(0xFFFFE27A, a));
        }
        if (kind == 3) {
            for (int i = 0; i < 3; i++) {
                float yy = iy + 14 * u + i * 6 * u, off = (float) Math.sin(t + i) * 4 * u;
                dl.addLine(ix - 18 * u + off, yy, ix + 18 * u + off, yy, c(0xFFE0E4EC, 0.7f * a), Math.max(1, 2 * u));
            }
        }
        // text
        float tx = x + 100 * u;
        ImFont big = TitleKit.name(ctx);
        String temp = Weather.temp == null ? (Weather.failed ? "--" : "...") : Weather.temp + "\u00b0C";
        ctx.text(dl, big, tx, y + 14 * u, 0xFFFFFFFF, a, temp);
        String desc = Weather.temp == null ? (Weather.failed ? "Weather not available" : "Loading weather") : Weather.desc;
        ctx.text(dl, TitleKit.body(ctx), tx, y + 18 * u + ctx.textHeight(big), 0xFFFFFFFF, 0.85f * a, fit(ctx, TitleKit.body(ctx), desc, x + w - tx - 12 * u));
        if (!Weather.place.isBlank()) {
            ctx.text(dl, TitleKit.tag(ctx), tx, y + h - 14 * u - ctx.textHeight(TitleKit.tag(ctx)), 0xFFFFE6D2, 0.6f * a, fit(ctx, TitleKit.tag(ctx), Weather.place, x + w - tx - 12 * u));
        }
        return h;
    }

    private static void cloud(ImDrawList dl, float cx, float cy, float s, int col) {
        dl.addCircleFilled(cx - 10 * s, cy + 2 * s, 8 * s, col, 20);
        dl.addCircleFilled(cx, cy - 4 * s, 11 * s, col, 24);
        dl.addCircleFilled(cx + 11 * s, cy + 1 * s, 8.5f * s, col, 20);
        dl.addRectFilled(cx - 10 * s, cy + 1 * s, cx + 11 * s, cy + 10 * s, col, 4 * s);
    }

    // ------------------------------------------------------------------ System Monitor

    static final class SystemStats {
        static volatile float cpu = -1, ram = -1, gpu = -1, cpuTemp = -1, gpuTemp = -1;
        static volatile String ramText = "";
        static volatile long seen;
        private static Thread thread;
        private static boolean nvidia = true, wmi = true, sensors = true;

        static void ensure() {
            seen = System.currentTimeMillis();
            if (thread == null) {
                thread = daemon(SystemStats::run, "Caesar title system monitor");
            }
        }

        private static void run() {
            Object sensorObj = null;
            int round = 0;
            while (true) {
                if (System.currentTimeMillis() - seen > 4000) {
                    sleep(500);
                    continue;
                }
                try {
                    java.lang.management.OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
                    if (os instanceof com.sun.management.OperatingSystemMXBean sun) {
                        double load = sun.getCpuLoad();
                        cpu = load >= 0 ? (float) load : cpu;
                        long total = sun.getTotalMemorySize(), free = sun.getFreeMemorySize();
                        if (total > 0) {
                            ram = (total - free) / (float) total;
                            ramText = String.format(Locale.ROOT, "%.1f / %.0f GB", (total - free) / 1073741824.0, total / 1073741824.0);
                        }
                    }
                } catch (Throwable ignored) {
                }
                if (sensors && round % 2 == 0) {
                    try {
                        if (sensorObj == null) {
                            sensorObj = new oshi.SystemInfo().getHardware().getSensors();
                        }
                        double ct = ((oshi.hardware.Sensors) sensorObj).getCpuTemperature();
                        cpuTemp = ct > 1 && ct < 130 ? (float) ct : -1;
                    } catch (Throwable e) {
                        sensors = false;
                    }
                }
                if (!readNvidia() && Platform.isWindows() && wmi) {
                    readWmiGpu();
                }
                round++;
                sleep(1500);
            }
        }

        /** NVIDIA cards: utilisation and temperature from nvidia-smi (ships with the driver). */
        private static boolean readNvidia() {
            if (!nvidia) {
                return false;
            }
            try {
                Process p = new ProcessBuilder("nvidia-smi", "--query-gpu=utilization.gpu,temperature.gpu", "--format=csv,noheader,nounits")
                    .redirectErrorStream(true).start();
                String out;
                try (InputStream in = p.getInputStream()) {
                    out = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
                }
                if (!p.waitFor(3, TimeUnit.SECONDS)) {
                    p.destroyForcibly();
                }
                String[] parts = out.split("\\R")[0].split(",");
                gpu = Float.parseFloat(parts[0].trim()) / 100f;
                gpuTemp = Float.parseFloat(parts[1].trim());
                return true;
            } catch (Throwable e) {
                nvidia = false;
                return false;
            }
        }

        private enum GpuEngine { NAME, UTILIZATIONPERCENTAGE }

        /** Any vendor on Windows 10/11: sum of the 3D engine utilisation counters (class names are not localised). */
        private static void readWmiGpu() {
            try {
                com.sun.jna.platform.win32.COM.WbemcliUtil.WmiQuery<GpuEngine> q =
                    new com.sun.jna.platform.win32.COM.WbemcliUtil.WmiQuery<>("Win32_PerfFormattedData_GPUPerformanceCounters_GPUEngine", GpuEngine.class);
                com.sun.jna.platform.win32.COM.WbemcliUtil.WmiResult<GpuEngine> r = oshi.util.platform.windows.WmiQueryHandler.createInstance().queryWMI(q);
                double sum = 0;
                boolean any = false;
                for (int i = 0; i < r.getResultCount(); i++) {
                    Object name = r.getValue(GpuEngine.NAME, i);
                    if (name != null && name.toString().contains("engtype_3D")) {
                        Object v = r.getValue(GpuEngine.UTILIZATIONPERCENTAGE, i);
                        if (v != null) {
                            sum += Double.parseDouble(v.toString());
                            any = true;
                        }
                    }
                }
                gpu = any ? (float) Math.min(1.0, sum / 100.0) : -1;
            } catch (Throwable e) {
                wmi = false;
            }
        }
    }

    private static final float[] SHOWN_BARS = {0, 0, 0};
    private static float lastSysTime = -1;

    static float system(MenuContext ctx, float x, float y, float w, float a) {
        SystemStats.ensure();
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), h = height("system") * u, t = ctx.time();
        float dt = lastSysTime < 0 ? 0.016f : Math.min(0.1f, Math.max(0, t - lastSysTime));
        lastSysTime = t;
        TitleScreens.glass(dl, x, y, w, h, 16 * u, a);
        ctx.text(dl, TitleKit.tag(ctx), x + 16 * u, y + 11 * u, 0xFFFFFFFF, 0.6f * a, "SYSTEM");
        String[] names = {"CPU", "GPU", "RAM"};
        float[] values = {SystemStats.cpu, SystemStats.gpu, SystemStats.ram};
        float[] temps = {SystemStats.cpuTemp, SystemStats.gpuTemp, -1};
        float ry = y + 34 * u, row = 30 * u;
        ImFont body = TitleKit.body(ctx), tag = TitleKit.tag(ctx);
        for (int i = 0; i < 3; i++) {
            float v = values[i];
            SHOWN_BARS[i] = approach(SHOWN_BARS[i], Math.max(0, v), dt, 4);
            ctx.text(dl, body, x + 16 * u, ry, 0xFFFFFFFF, 0.9f * a, names[i]);
            String right = v < 0 ? "n/a" : Math.round(SHOWN_BARS[i] * 100) + "%";
            if (temps[i] > 0) {
                right = Math.round(temps[i]) + "\u00b0C   " + right;
            } else if (i == 2 && !SystemStats.ramText.isEmpty()) {
                right = SystemStats.ramText + "   " + right;
            }
            ctx.text(dl, tag, x + w - 16 * u - ctx.textWidth(tag, right), ry + 2 * u, 0xFFFFE6D2, 0.75f * a, right);
            float bx = x + 16 * u, by = ry + ctx.textHeight(body) + 3 * u, bw = w - 32 * u;
            dl.addRectFilled(bx, by, bx + bw, by + 5 * u, c(0xFFFFFFFF, 0.16f * a), 3 * u);
            if (v >= 0) {
                float k = SHOWN_BARS[i];
                int col = c(k < 0.6f ? mix(0xFF55E07A, TitleScreenModule.widgetAccent(), k / 0.6f) : mix(TitleScreenModule.widgetAccent(), 0xFFFF5A4A, (k - 0.6f) / 0.4f), a);
                dl.addRectFilled(bx, by, bx + Math.max(5 * u, bw * k), by + 5 * u, col, 3 * u);
            }
            ry += row;
        }
        return h;
    }

    // ------------------------------------------------------------------ Rotating Block

    static final String[] BLOCKS = {"Grass Block", "Gold Block", "Diamond Block", "Netherite Block", "TNT", "Crafting Table", "Spawner"};
    private static final Map<String, ThemeImages.Texture> BLOCK_TEX = new HashMap<>();
    private static final float[][] V = {{-1, 1, 1}, {1, 1, 1}, {1, -1, 1}, {-1, -1, 1}, {1, 1, -1}, {-1, 1, -1}, {-1, -1, -1}, {1, -1, -1}};
    // faces as vertex indices TL, TR, BR, BL seen from outside: front, back, right, left, top, bottom
    private static final int[][] FACES = {{0, 1, 2, 3}, {4, 5, 6, 7}, {1, 4, 7, 2}, {5, 0, 3, 6}, {5, 4, 1, 0}, {3, 2, 7, 6}};
    private static final float[][] NORMALS = {{0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};

    /** Vanilla block texture, scaled up with hard pixels so it stays crisp in ImGui. */
    private static ThemeImages.Texture blockTexture(String name) {
        if (BLOCK_TEX.containsKey(name)) {
            return BLOCK_TEX.get(name);
        }
        ThemeImages.Texture t = null;
        try {
            byte[] raw;
            try (InputStream in = class_310.method_1551().method_1478().method_14486(class_2960.method_60656("textures/block/" + name + ".png")).orElseThrow().method_14482()) {
                raw = in.readAllBytes();
            }
            byte[] png = raw;
            try {
                java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(raw));
                int side = src.getWidth(), scale = Math.max(1, 128 / side);
                java.awt.image.BufferedImage big = new java.awt.image.BufferedImage(side * scale, side * scale, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                for (int py = 0; py < side * scale; py++) {
                    for (int px = 0; px < side * scale; px++) {
                        big.setRGB(px, py, src.getRGB(px / scale, Math.min(src.getHeight() - 1, py / scale)));
                    }
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                javax.imageio.ImageIO.write(big, "png", out);
                png = out.toByteArray();
            } catch (Throwable ignored) {
                // keep the 16 px picture
            }
            t = ThemeImages.decode(png, "title block " + name, false);
        } catch (Throwable e) {
            t = null;
        }
        BLOCK_TEX.put(name, t);
        return t;
    }

    /** Texture names for front, back, right, left, top, bottom; tint for the grass top. */
    private static String[] faces(String block) {
        return switch (block) {
            case "Gold Block" -> six("gold_block");
            case "Diamond Block" -> six("diamond_block");
            case "Netherite Block" -> six("netherite_block");
            case "TNT" -> new String[]{"tnt_side", "tnt_side", "tnt_side", "tnt_side", "tnt_top", "tnt_bottom"};
            case "Crafting Table" -> new String[]{"crafting_table_front", "crafting_table_front", "crafting_table_side", "crafting_table_side", "crafting_table_top", "oak_planks"};
            case "Spawner" -> six("spawner");
            default -> new String[]{"grass_block_side", "grass_block_side", "grass_block_side", "grass_block_side", "grass_block_top", "dirt"};
        };
    }

    private static String[] six(String n) {
        return new String[]{n, n, n, n, n, n};
    }

    static float block(MenuContext ctx, float x, float y, float w, float a) {
        ImDrawList dl = ctx.bg();
        float u = ctx.scale(), h = height("block") * u, t = ctx.time();
        // a square card around the block, centred in the column
        x += (w - h) / 2;
        w = h;
        TitleScreens.glass(dl, x, y, w, h, 18 * u, a);
        String block = TitleScreenModule.block();
        String[] tex = faces(block);
        float cx = x + w / 2, cy = y + h / 2 - 6 * u + (float) Math.sin(t * 1.4) * 3 * u, s = 26 * u;
        // soft flat shadow under the floating block
        float shY = y + h - 12 * u, bob = (float) Math.sin(t * 1.4) * 0.15f;
        for (int k = 0; k < 3; k++) {
            float rx = (30 - k * 7) * u * (1 - bob), ry = (5 - k) * u;
            for (int i = 0; i <= 24; i++) {
                double ang = Math.PI * 2 * i / 24;
                dl.pathLineTo(cx + (float) Math.cos(ang) * rx, shY + (float) Math.sin(ang) * ry);
            }
            dl.pathFillConvex(c(0xFF000000, 0.12f * a));
        }
        double yaw = t * 0.7, pitch = 0.42;
        float cyw = (float) Math.cos(yaw), syw = (float) Math.sin(yaw), cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float[][] p = new float[8][3];
        for (int i = 0; i < 8; i++) {
            float vx = V[i][0], vy = V[i][1], vz = V[i][2];
            float x1 = vx * cyw - vz * syw, z1 = vx * syw + vz * cyw;
            float y2 = vy * cp - z1 * sp, z2 = vy * sp + z1 * cp;
            p[i] = new float[]{cx + x1 * s, cy - y2 * s, z2};
        }
        boolean see = block.equals("Spawner");
        Integer[] order = {0, 1, 2, 3, 4, 5};
        float[] depth = new float[6], facing = new float[6];
        for (int f = 0; f < 6; f++) {
            float nx = NORMALS[f][0], ny = NORMALS[f][1], nz = NORMALS[f][2];
            float z1 = nx * syw + nz * cyw;
            facing[f] = ny * sp + z1 * cp;
            for (int k : FACES[f]) {
                depth[f] += p[k][2];
            }
        }
        java.util.Arrays.sort(order, (i, j) -> Float.compare(depth[i], depth[j]));
        for (int f : order) {
            if (!see && facing[f] <= 0.001f) {
                continue;
            }
            ThemeImages.Texture tx = blockTexture(tex[f]);
            float light = f == 4 ? 1.0f : f == 5 ? 0.5f : 0.62f + 0.25f * Math.abs(NORMALS[f][0] * cyw - NORMALS[f][2] * syw);
            int tint = f == 4 && tex[f].equals("grass_block_top") ? 0xFF7CBD5A : 0xFFFFFFFF;
            int col = c(mix(0xFF000000 | (tint & 0xFFFFFF), 0xFF000000, 1 - light) | 0xFF000000, a * (see && facing[f] <= 0 ? 0.7f : 1));
            int[] q = FACES[f];
            if (tx != null) {
                dl.addImageQuad(tx.id(), p[q[0]][0], p[q[0]][1], p[q[1]][0], p[q[1]][1], p[q[2]][0], p[q[2]][1], p[q[3]][0], p[q[3]][1], 0, 0, 1, 0, 1, 1, 0, 1, col);
            } else {
                dl.addQuadFilled(p[q[0]][0], p[q[0]][1], p[q[1]][0], p[q[1]][1], p[q[2]][0], p[q[2]][1], p[q[3]][0], p[q[3]][1], c(mix(0xFFC9A24A, 0xFF000000, 1 - light), a));
            }
        }
        return h;
    }
}
