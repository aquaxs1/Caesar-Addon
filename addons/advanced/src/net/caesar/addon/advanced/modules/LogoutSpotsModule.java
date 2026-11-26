package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.Render2DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1657;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_5321;
import net.minecraft.class_634;
import net.minecraft.class_638;

/** Marks where nearby players logged out, until they log back in. */
public final class LogoutSpotsModule extends ClientModule {
    private static final int CONFIRM_TICKS = 40;

    private final NumberSetting maxAge = this.addSetting("max-age", new NumberSetting("Max Age (min)", 30.0f, 1.0f, 240.0f).step(1.0f));
    private final NumberSetting maxSpots = this.addSetting("max-spots", new NumberSetting("Max Spots", 30.0f, 1.0f, 100.0f).step(1.0f));
    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat Alerts", true));
    private final BooleanSetting rejoin = this.addSetting("rejoin", new BooleanSetting("Rejoin Alerts", true));
    private final BooleanSetting coords = this.addSetting("coords", new BooleanSetting("Show Coords", true));
    private final NumberSetting scale = this.addSetting("scale", new NumberSetting("Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFE0A030));
    private final ActionSetting clear = this.addSetting("clear", new ActionSetting("Clear Spots", this::clearSpots));

    private final Map<UUID, Seen> seen = new HashMap<>();
    private final Map<UUID, Pending> pending = new HashMap<>();
    private final Map<UUID, Spot> spots = new LinkedHashMap<>();
    private class_638 trackedLevel;

    public LogoutSpotsModule() {
        super("logout-spots", "Logout Spots", "Marks where nearby players logged out and tells you when they come back.", ModuleCategory.BASE_RAID);
        this.rejoin.visibleWhen(this.chat::get);
    }

    @Override
    protected void onEnable() {
        this.reset();
    }

    @Override
    protected void onDisable() {
        this.reset();
    }

    private void reset() {
        this.seen.clear();
        this.pending.clear();
        this.spots.clear();
        this.trackedLevel = null;
    }

    private void clearSpots() {
        this.spots.clear();
        this.pending.clear();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        class_634 net = mc.method_1562();
        if (level == null || mc.field_1724 == null || net == null) {
            this.reset();
            return;
        }
        if (level != this.trackedLevel) {
            this.reset();
            this.trackedLevel = level;
        }
        long now = System.currentTimeMillis();
        UUID self = mc.field_1724.method_5667();
        Map<UUID, Seen> current = new HashMap<>();
        for (class_1657 player : level.method_18456()) {
            UUID id = player.method_5667();
            if (id.equals(self)) {
                continue;
            }
            current.put(id, new Seen(player.method_5477().getString(), player.method_23317(), player.method_23318(), player.method_23321()));
            this.pending.remove(id);
            this.backOnline(id, true);
        }
        for (Map.Entry<UUID, Seen> old : this.seen.entrySet()) {
            if (!current.containsKey(old.getKey())) {
                this.pending.put(old.getKey(), new Pending(old.getValue(), level.method_27983(), 0, now));
            }
        }
        this.seen.clear();
        this.seen.putAll(current);
        for (Iterator<Map.Entry<UUID, Pending>> it = this.pending.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Pending> e = it.next();
            Pending p = e.getValue();
            if (net.method_2871(e.getKey()) == null) {
                it.remove();
                this.addSpot(e.getKey(), p);
            } else if (++p.ticks > CONFIRM_TICKS) {
                it.remove();
            }
        }
        long maxMs = (long) this.maxAge.getInt() * 60000L;
        for (Iterator<Map.Entry<UUID, Spot>> it = this.spots.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Spot> e = it.next();
            if (now - e.getValue().time > maxMs) {
                it.remove();
            } else if (net.method_2871(e.getKey()) != null) {
                it.remove();
                if (this.chat.get() && this.rejoin.get()) {
                    ModuleChat.send(this, ModuleChat.body().name(e.getValue().name).text(" logged back in."));
                }
            }
        }
    }

    private void backOnline(UUID id, boolean visible) {
        Spot spot = this.spots.remove(id);
        if (spot != null && this.chat.get() && this.rejoin.get()) {
            ModuleChat.send(this, ModuleChat.body().name(spot.name).text(" logged back in."));
        }
    }

    private void addSpot(UUID id, Pending p) {
        Spot spot = new Spot(p.seen.name, new class_243(p.seen.x, p.seen.y, p.seen.z), p.dimension, p.time);
        this.spots.remove(id);
        this.spots.put(id, spot);
        while (this.spots.size() > this.maxSpots.getInt()) {
            Iterator<UUID> first = this.spots.keySet().iterator();
            first.next();
            first.remove();
        }
        if (this.chat.get()) {
            ModuleChat.send(this, ModuleChat.body().warn(spot.name).text(" logged out at ").coords((int) Math.floor(p.seen.x), (int) Math.floor(p.seen.y), (int) Math.floor(p.seen.z)).text("."));
        }
    }

    @EventHandler
    public void onRender2D(Render2DEvent event) {
        class_310 mc = class_310.method_1551();
        class_243 eye = Markers.eye(mc);
        if (eye == null || this.spots.isEmpty()) {
            return;
        }
        class_5321<class_1937> here = mc.field_1687.method_27983();
        long now = System.currentTimeMillis();
        List<Spot> visible = new ArrayList<>();
        for (Spot spot : this.spots.values()) {
            if (spot.dimension == here) {
                visible.add(spot);
            }
        }
        visible.sort((a, b) -> Double.compare(b.at.method_1022(eye), a.at.method_1022(eye)));
        for (Spot spot : visible) {
            class_243 head = new class_243(spot.at.method_10216(), spot.at.method_10214() + 2.1, spot.at.method_10215());
            String sub = this.coords.get() ? (int) Math.floor(spot.at.method_10216()) + ", " + (int) Math.floor(spot.at.method_10214()) + ", " + (int) Math.floor(spot.at.method_10215()) : null;
            Markers.draw(event.graphics, mc, eye, head, spot.name, Markers.distance(spot.at.method_1022(eye)) + " - logout " + Markers.ago(now - spot.time), sub, this.color.argb() | 0xFF000000, this.scale.get());
        }
    }

    private record Seen(String name, double x, double y, double z) {
    }

    private static final class Pending {
        final Seen seen;
        final class_5321<class_1937> dimension;
        int ticks;
        final long time;

        Pending(Seen seen, class_5321<class_1937> dimension, int ticks, long time) {
            this.seen = seen;
            this.dimension = dimension;
            this.ticks = ticks;
            this.time = time;
        }
    }

    private record Spot(String name, class_243 at, class_5321<class_1937> dimension, long time) {
    }
}
