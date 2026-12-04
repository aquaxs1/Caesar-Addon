package net.caesar.addon.advanced.modules;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.class_310;

/** Posts one Discord embed to a webhook on Java's HTTP thread. Only discord.com webhook URLs are accepted. */
final class Webhook {
    private static HttpClient http;

    private Webhook() {
    }

    static boolean valid(String u) {
        String l = u == null ? "" : u.trim().toLowerCase(Locale.ROOT);
        return l.startsWith("https://discord.com/api/webhooks/") || l.startsWith("https://discordapp.com/api/webhooks/")
            || l.startsWith("https://ptb.discord.com/api/webhooks/") || l.startsWith("https://canary.discord.com/api/webhooks/");
    }

    /** result (may be null) gets a short status text on the game thread. */
    static void post(String url, String title, String description, int color, boolean ping, Consumer<String> result) {
        if (!valid(url)) {
            if (result != null) {
                result.accept("Paste a Discord webhook URL first (https://discord.com/api/webhooks/...).");
            }
            return;
        }
        String content = ping ? "@everyone" : "";
        String json = "{\"username\":\"Caesar\",\"content\":" + quote(content) + ",\"allowed_mentions\":{\"parse\":[" + (ping ? "\"everyone\"" : "")
            + "]},\"embeds\":[{\"title\":" + quote(title) + ",\"description\":" + quote(description) + ",\"color\":" + color
            + ",\"footer\":{\"text\":\"Caesar Client\"}}]}";
        try {
            if (http == null) {
                http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
            }
            HttpRequest req = HttpRequest.newBuilder(URI.create(url.trim())).timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build();
            http.sendAsync(req, HttpResponse.BodyHandlers.discarding()).whenComplete((res, err) -> {
                if (result == null) {
                    return;
                }
                String msg = err != null ? "Discord did not answer (" + err.getClass().getSimpleName() + ")."
                    : res.statusCode() / 100 == 2 ? "Sent to Discord." : "Discord refused it (HTTP " + res.statusCode() + ").";
                class_310.method_1551().execute(() -> result.accept(msg));
            });
        } catch (Throwable t) {
            if (result != null) {
                result.accept("Could not send: " + t.getClass().getSimpleName());
            }
        }
    }

    static String quote(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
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
