package net.caesar.addon.advanced.modules;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import imgui.ImDrawList;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.HudPanel;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringSetting;
import net.anubis.client.util.WorldQuads;
import net.minecraft.class_1109;
import net.minecraft.class_1937;
import net.minecraft.class_310;
import net.minecraft.class_3414;
import net.minecraft.class_3417;

/**
 * Anticheat ON/OFF: reads the public DonutSMP anticheat feed and shows whether the anticheat is on or off and where it
 * is off, as a HUD card, sky beams and alerts. Ported from the Anti Cheat module of SoberClient by Violet (GPL-3.0).
 */
public final class AnticheatStatusModule extends ClientModule implements HudOverlayProvider {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static final int ON = 0xFF4ADE80, OFF = 0xFFFF5C8A, UNKNOWN = 0xFFB8BEC8;

    private final StringSetting feedUrl = this.addSetting("feed-url", new StringSetting("Feed URL", "https://anticheat.imjules.be/api.json"));
    private final NumberSetting interval = this.addSetting("interval", new NumberSetting("Check Every (s)", 10.0f, 3.0f, 120.0f).step(1.0f));
    private final ModeSetting regionMap = this.addSetting("region-map", new ModeSetting("Region Map", "New", "New", "Old"));
    private final BooleanSetting testAlerts = this.addSetting("test-alerts", new BooleanSetting("Test Alerts", false));
    private final BooleanSetting card = this.addSetting("status-card", new BooleanSetting("Status Card", true));
    private final BooleanSetting beams = this.addSetting("beams", new BooleanSetting("Beams", true));
    private final BooleanSetting sound = this.addSetting("alert-sound", new BooleanSetting("Alert Sound", true));
    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat Message", true));
    private final NumberSetting boxScale = this.addSetting("box-scale", new NumberSetting("Box Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final NumberSetting boxOpacity = this.addSetting("box-opacity", HudPanel.opacitySetting());
    private final HudPanel panel = new HudPanel(this.addSetting("box-x", HudPanel.coordinate("Box X")), this.addSetting("box-y", HudPanel.coordinate("Box Y")), this.boxScale, this.boxOpacity);

    private volatile List<Spot> spots = List.of();
    private volatile String error;
    private volatile boolean loaded, polling;
    private long lastPoll;
    private final Set<String> known = new HashSet<>();
    private boolean announcedOnce;

    public AnticheatStatusModule() {
        super("anticheat-status", "Anticheat Status", "Shows if the DonutSMP anticheat is on or off and where it is off, from the public anticheat feed.", ModuleCategory.DONUT);
    }

    @Override
    protected void onDisable() {
        this.spots = List.of();
        this.error = null;
        this.loaded = false;
        this.lastPoll = 0;
        this.known.clear();
        this.announcedOnce = false;
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        if (class_310.method_1551().field_1724 == null || this.polling) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - this.lastPoll < this.interval.getInt() * 1000L) {
            return;
        }
        this.lastPoll = now;
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(this.feedUrl.get().trim())).timeout(Duration.ofSeconds(8)).header("User-Agent", "CaesarClient").GET().build();
        } catch (IllegalArgumentException e) {
            this.error = "Invalid feed URL";
            this.loaded = true;
            return;
        }
        this.polling = true;
        HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).whenComplete((response, failure) -> {
            List<Spot> next = null;
            String err = null;
            if (failure != null) {
                err = "Feed not reachable";
            } else if (response.statusCode() != 200) {
                err = "Feed answered " + response.statusCode();
            } else {
                try {
                    next = parse(response.body());
                } catch (RuntimeException e) {
                    err = "Feed sent unreadable data";
                }
            }
            List<Spot> result = next;
            String problem = err;
            class_310.method_1551().execute(() -> this.apply(result, problem));
        });
    }

    private void apply(List<Spot> next, String problem) {
        this.polling = false;
        this.loaded = true;
        this.error = problem;
        if (next == null || !this.isEnabled()) {
            return;
        }
        this.spots = next;
        List<Spot> shown = this.visible();
        Set<String> now = new HashSet<>();
        List<Spot> fresh = new ArrayList<>();
        for (Spot s : shown) {
            now.add(s.key());
            if (!this.known.contains(s.key())) {
                fresh.add(s);
            }
        }
        boolean wasOff = !this.known.isEmpty();
        this.known.clear();
        this.known.addAll(now);
        boolean first = !this.announcedOnce;
        this.announcedOnce = true;
        if (!fresh.isEmpty()) {
            if (first && fresh.size() > 1) {
                this.announce("Anticheat OFF at " + fresh.size() + " places right now.");
            } else {
                for (Spot s : fresh) {
                    this.announce("Anticheat OFF" + (s.test ? " (test)" : "") + ": " + this.place(s) + " · " + s.coords + this.distance(s, " · "));
                }
            }
            class_310 mc = class_310.method_1551();
            if (this.sound.get() && mc.method_1483() != null) {
                mc.method_1483().method_4873(class_1109.method_4757((class_3414) class_3417.field_14622.comp_349(), 1.5f, 0.8f));
            }
        } else if (wasOff && shown.isEmpty()) {
            this.announce("Anticheat is back ON everywhere.");
        }
    }

    private void announce(String text) {
        if (this.chat.get()) {
            ModuleChat.send(this, text);
        }
    }

    private List<Spot> visible() {
        List<Spot> out = new ArrayList<>();
        for (Spot s : this.spots) {
            if (!s.test || this.testAlerts.get()) {
                out.add(s);
            }
        }
        return out;
    }

    private String place(Spot s) {
        int number = this.regionMap.is("Old") ? s.oldGoliath : s.goliath;
        return s.region + (number >= 0 ? " · G#" + number : "");
    }

    private String distance(Spot s, String prefix) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || s.x == 0 && s.z == 0) {
            return "";
        }
        double dx = mc.field_1724.method_23317() - s.x, dz = mc.field_1724.method_23321() - s.z;
        return prefix + Math.round(Math.sqrt(dx * dx + dz * dz)) + "m";
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_310 mc = class_310.method_1551();
        if (!this.beams.get() || mc.field_1687 == null || mc.field_1687.method_27983() != class_1937.field_25179) {
            return;
        }
        WorldQuads q = WorldQuads.layer(false);
        float pulse = 0.65f + 0.2f * (float) Math.sin(System.currentTimeMillis() / 300.0);
        for (Spot s : this.visible()) {
            if (s.x == 0 && s.z == 0) {
                continue;
            }
            double bottom = s.y - 2.0, top = 320.0;
            Shapes.box(q, s.x, (bottom + top) / 2.0, s.z, 0.3, (top - bottom) / 2.0, 0.3, 0.0f, Shapes.withAlpha(OFF, pulse * 0.8f));
            Shapes.box(q, s.x, (bottom + top) / 2.0, s.z, 0.6, (top - bottom) / 2.0, 0.6, 45.0f, Shapes.withAlpha(OFF, pulse * 0.25f));
        }
    }

    @Override
    public boolean isHudOverlayEnabled() {
        class_310 mc = class_310.method_1551();
        return this.isEnabled() && this.card.get() && mc.field_1724 != null && !mc.field_1690.field_1842;
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        List<Spot> shown = this.visible();
        List<HudPanel.Line> lines = new ArrayList<>();
        for (int i = 0; i < shown.size() && i < 4; i++) {
            lines.add(new HudPanel.Line(0, this.place(shown.get(i)), HudPanel.LABEL, this.distance(shown.get(i), ""), HudPanel.VALUE));
        }
        if (shown.size() > 4) {
            lines.add(new HudPanel.Line(0, "+" + (shown.size() - 4) + " more", HudPanel.LABEL, "", HudPanel.LABEL));
        }
        String status;
        int color;
        if (!this.loaded) {
            status = "Checking...";
            color = UNKNOWN;
        } else if (!shown.isEmpty()) {
            boolean pulse = (System.currentTimeMillis() / 500) % 2 == 0;
            status = "OFF · " + shown.size() + (shown.size() == 1 ? " place" : " places");
            color = pulse ? OFF : 0xFFFF8FB0;
        } else if (this.error != null) {
            status = this.error;
            color = UNKNOWN;
        } else {
            status = "ON";
            color = ON;
        }
        this.panel.card(dl, "ANTICHEAT", status, color, lines, "staff_list", screenW, screenH, 0.02f, screenH * 0.22f);
    }

    static List<Spot> parse(String body) {
        JsonObject root = JsonParser.parseString(body).getAsJsonObject();
        List<Spot> out = new ArrayList<>();
        if (root.has("alerts") && root.get("alerts").isJsonArray()) {
            for (JsonElement e : root.getAsJsonArray("alerts")) {
                if (!e.isJsonObject()) {
                    continue;
                }
                JsonObject o = e.getAsJsonObject();
                boolean test = o.has("test") && o.get("test").getAsBoolean();
                int goliath = o.has("goliath") ? o.get("goliath").getAsInt() : -1;
                int newG = o.has("newGoliath") ? o.get("newGoliath").getAsInt() : goliath;
                int oldG = o.has("oldGoliath") ? o.get("oldGoliath").getAsInt() : goliath;
                String region = o.has("region") ? o.get("region").getAsString() : "Unknown";
                String coords = o.has("coords") ? o.get("coords").getAsString() : "";
                double x = 0, y = 0, z = 0;
                if (o.has("position") && o.get("position").isJsonObject()) {
                    JsonObject p = o.getAsJsonObject("position");
                    x = p.has("x") ? p.get("x").getAsDouble() : 0;
                    y = p.has("y") ? p.get("y").getAsDouble() : 0;
                    z = p.has("z") ? p.get("z").getAsDouble() : 0;
                } else {
                    String[] parts = coords.trim().split("\\s+");
                    if (parts.length >= 3) {
                        try {
                            x = Double.parseDouble(parts[0]);
                            y = Double.parseDouble(parts[1]);
                            z = Double.parseDouble(parts[2]);
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
                out.add(new Spot(test, newG, oldG, region, coords, x, y, z));
            }
        }
        return List.copyOf(out);
    }

    record Spot(boolean test, int goliath, int oldGoliath, String region, String coords, double x, double y, double z) {
        String key() {
            return this.region + "|" + this.coords + "|" + this.goliath + "|" + this.test;
        }
    }
}
