package net.caesar.addon.advanced.modules;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringSetting;

/**
 * Sends every entry of the find list (Activity Tracker, Sus Chunk, Better Sus, Chunk Scanner, Base Finder) above a
 * chosen percentage to a Discord webhook. The request runs on Java's HTTP client thread, so a slow Discord never
 * stalls the game. Only discord.com webhook URLs are accepted.
 */
public final class DiscordAlertsModule extends ClientModule {
    static volatile DiscordAlertsModule INSTANCE;
    private static final long MIN_GAP_MS = 2500L;

    private final StringSetting url = this.addSetting("webhook-url", new StringSetting("Webhook URL", "")).hint("https://discord.com/api/webhooks/...");
    private final NumberSetting minPercent = this.addSetting("min-percent", new NumberSetting("Min Percent", PingLevel.DEFAULT, 10.0f, 95.0f).step(5.0f));
    private final NumberSetting cooldown = this.addSetting("cooldown", new NumberSetting("Same Spot Cooldown (min)", 10.0f, 0.0f, 120.0f).step(1.0f));
    private final BooleanSetting ping = this.addSetting("ping", new BooleanSetting("Ping @everyone", false));
    private final BooleanSetting showServer = this.addSetting("show-server", new BooleanSetting("Show Server", true));
    private final BooleanSetting chatEcho = this.addSetting("chat-echo", new BooleanSetting("Chat Confirmation", false));

    private final Map<String, Long> lastSpot = new HashMap<>();
    private HttpClient http;
    private long lastSent;

    public DiscordAlertsModule() {
        super("discord-alerts", "Discord Alerts", "Posts finds from the find list (/finds) with coordinates and percent to a Discord webhook.", ModuleCategory.BASE_RAID);
        this.url.privateValue();
        this.addSetting("test", new ActionSetting("Send Test", this::test));
        INSTANCE = this;
    }

    // 2.2.6: finders ping from 80 % on, not from 60 % any more. A percentage somebody chose stays.
    @Override
    public int settingsVersion() {
        return 1;
    }

    @Override
    public void migrateSettings(int from) {
        PingLevel.lift(this.minPercent);
    }

    /** Called by the find list whenever an entry is new or got stronger. */
    static void offer(String server, FindLog.Entry e) {
        DiscordAlertsModule m = INSTANCE;
        if (m == null || !m.isEnabled() || e.pct < m.minPercent.getInt()) {
            return;
        }
        String spot = server + "|" + e.dimension + "|" + (e.cx >> 1) + "|" + (e.cz >> 1);
        long now = System.currentTimeMillis();
        Long before = m.lastSpot.get(spot);
        if (before != null && now - before < (long) (m.cooldown.get() * 60_000L)) {
            return;
        }
        if (now - m.lastSent < MIN_GAP_MS) {
            return;
        }
        m.lastSpot.put(spot, now);
        if (m.lastSpot.size() > 2000) {
            m.lastSpot.clear();
        }
        String title = "Find " + e.pct + "% at " + e.x() + " " + e.z();
        StringBuilder desc = new StringBuilder();
        desc.append("**Modules:** ").append(e.modules).append('\n');
        desc.append("**Coords:** `").append(e.x()).append(" ~ ").append(e.z()).append("` (").append(e.dimension).append(")\n");
        if (m.showServer.get()) {
            desc.append("**Server:** ").append(server).append('\n');
        }
        if (e.reasons != null && !e.reasons.isEmpty()) {
            desc.append("**Why:** ").append(e.reasons);
        }
        m.post(title, desc.toString(), color(e.pct), false);
    }

    private void test() {
        this.post("Caesar test", "Discord Alerts is connected. Finds from **" + this.minPercent.getInt() + "%** up will appear here.", 0xC8404A, true);
    }

    private void post(String title, String description, int color, boolean confirm) {
        String target = this.url.get() == null ? "" : this.url.get().trim();
        if (!valid(target)) {
            if (confirm) {
                ModuleChat.send(this, "Paste a Discord webhook URL first (https://discord.com/api/webhooks/...).");
            }
            return;
        }
        this.lastSent = System.currentTimeMillis();
        String content = this.ping.get() && !confirm ? "@everyone" : "";
        String json = "{\"username\":\"Caesar\",\"content\":" + quote(content) + ",\"allowed_mentions\":{\"parse\":[" + (content.isEmpty() ? "" : "\"everyone\"")
            + "]},\"embeds\":[{\"title\":" + quote(title) + ",\"description\":" + quote(description) + ",\"color\":" + color
            + ",\"footer\":{\"text\":\"Caesar Client\"}}]}";
        try {
            if (this.http == null) {
                this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
            }
            HttpRequest req = HttpRequest.newBuilder(URI.create(target)).timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build();
            boolean echo = confirm || this.chatEcho.get();
            this.http.sendAsync(req, HttpResponse.BodyHandlers.discarding()).whenComplete((res, err) -> {
                if (!echo) {
                    return;
                }
                String msg = err != null ? "Discord did not answer (" + err.getClass().getSimpleName() + ")."
                    : res.statusCode() / 100 == 2 ? "Sent to Discord." : "Discord refused it (HTTP " + res.statusCode() + ").";
                net.minecraft.class_310.method_1551().execute(() -> ModuleChat.send(this, msg));
            });
        } catch (Throwable t) {
            if (confirm) {
                ModuleChat.send(this, "Could not send: " + t.getClass().getSimpleName());
            }
        }
    }

    private static boolean valid(String u) {
        String l = u.toLowerCase(Locale.ROOT);
        return l.startsWith("https://discord.com/api/webhooks/") || l.startsWith("https://discordapp.com/api/webhooks/")
            || l.startsWith("https://ptb.discord.com/api/webhooks/") || l.startsWith("https://canary.discord.com/api/webhooks/");
    }

    private static int color(int pct) {
        return pct >= 80 ? 0x55D27A : pct >= 60 ? 0xF0CB78 : 0xE8893C;
    }

    private static String quote(String s) {
        StringBuilder b = new StringBuilder(s.length() + 2).append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> { }
                case '\t' -> b.append("\\t");
                default -> {
                    if (c < 0x20) {
                        b.append(String.format("\\u%04x", (int) c));
                    } else {
                        b.append(c);
                    }
                }
            }
        }
        return b.append('"').toString();
    }
}
