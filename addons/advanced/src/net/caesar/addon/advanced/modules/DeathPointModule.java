package net.caesar.addon.advanced.modules;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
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
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_642;
import net.minecraft.class_746;

/** Remembers where you died, posts the coordinates in chat and shows a marker until you get back there. */
public final class DeathPointModule extends ClientModule {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat Message", true));
    private final BooleanSetting marker = this.addSetting("marker", new BooleanSetting("Show Marker", true));
    private final NumberSetting clearWithin = this.addSetting("clear-within", new NumberSetting("Clear Within", 4.0f, 0.0f, 32.0f).step(1.0f));
    private final NumberSetting scale = this.addSetting("scale", new NumberSetting("Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFFF4545));
    private final ActionSetting clear = this.addSetting("clear", new ActionSetting("Clear Point", this::clearPoint));

    private boolean wasDead;
    private boolean loaded;
    private Point point;
    private int armTicks;

    public DeathPointModule() {
        super("death-point", "Death Point", "Posts your death coordinates in chat and marks the spot until you are back.", ModuleCategory.RENDER);
        this.scale.visibleWhen(this.marker::get);
        this.color.visibleWhen(this.marker::get);
        this.clearWithin.visibleWhen(this.marker::get);
    }

    @Override
    protected void onEnable() {
        this.load();
        this.wasDead = false;
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 player = mc.field_1724;
        if (player == null || mc.field_1687 == null) {
            this.wasDead = false;
            return;
        }
        this.load();
        boolean dead = player.method_29504();
        if (dead && !this.wasDead) {
            String dim = Markers.dimensionId(mc.field_1687.method_27983());
            this.point = new Point(server(mc), dim, player.method_31477(), player.method_31478(), player.method_31479(), LocalTime.now().format(TIME));
            this.armTicks = 100;
            this.save();
            if (this.chat.get()) {
                ModuleChat.sendAlways(this, ModuleChat.body().danger("You died").text(" at ").coords(this.point.x, this.point.y, this.point.z)
                    .text(" in the " + Markers.dimension(mc.field_1687.method_27983()) + "."));
            }
        }
        this.wasDead = dead;
        if (!dead && this.armTicks > 0) {
            --this.armTicks;
        }
        Point p = this.point;
        if (!dead && this.armTicks == 0 && p != null && this.clearWithin.getInt() > 0 && p.server.equals(server(mc))
            && p.dimension.equals(Markers.dimensionId(mc.field_1687.method_27983()))) {
            double dx = player.method_23317() - (p.x + 0.5);
            double dy = player.method_23318() - p.y;
            double dz = player.method_23321() - (p.z + 0.5);
            double r = this.clearWithin.get();
            if (dx * dx + dy * dy + dz * dz <= r * r) {
                this.point = null;
                this.save();
                if (this.chat.get()) {
                    ModuleChat.send(this, ModuleChat.body().good("Back at your death point."));
                }
            }
        }
    }

    @EventHandler
    public void onRender2D(Render2DEvent event) {
        Point p = this.point;
        if (p == null || !this.marker.get()) {
            return;
        }
        class_310 mc = class_310.method_1551();
        class_243 eye = Markers.eye(mc);
        if (eye == null || !p.server.equals(server(mc)) || !p.dimension.equals(Markers.dimensionId(mc.field_1687.method_27983()))) {
            return;
        }
        class_243 at = new class_243(p.x + 0.5, p.y + 0.5, p.z + 0.5);
        Markers.draw(event.graphics, mc, eye, at, "Death " + p.time, Markers.distance(at.method_1022(eye)), p.x + ", " + p.y + ", " + p.z, this.color.argb() | 0xFF000000, this.scale.get());
    }

    private void clearPoint() {
        this.point = null;
        this.save();
        ModuleChat.send(this, "Death point cleared.");
    }

    private static String server(class_310 mc) {
        class_642 entry = mc.method_1558();
        if (entry != null && entry.field_3761 != null) {
            return entry.field_3761.toLowerCase(java.util.Locale.ROOT);
        }
        return mc.method_1542() ? "singleplayer" : "unknown";
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("death-point.json");
    }

    private void load() {
        if (this.loaded) {
            return;
        }
        this.loaded = true;
        try {
            Path path = file();
            if (Files.exists(path)) {
                JsonObject o = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
                if (o.has("x")) {
                    this.point = new Point(o.get("server").getAsString(), o.get("dimension").getAsString(), o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt(), o.get("time").getAsString());
                }
            }
        } catch (Exception e) {
            this.point = null;
        }
    }

    private void save() {
        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            JsonObject o = new JsonObject();
            Point p = this.point;
            if (p != null) {
                o.addProperty("server", p.server);
                o.addProperty("dimension", p.dimension);
                o.addProperty("x", p.x);
                o.addProperty("y", p.y);
                o.addProperty("z", p.z);
                o.addProperty("time", p.time);
            }
            Files.writeString(path, o.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private record Point(String server, String dimension, int x, int y, int z, String time) {
    }
}
