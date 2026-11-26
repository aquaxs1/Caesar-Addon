package net.caesar.addon.classic.panels;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.anubis.client.config.HudTheme;
import net.anubis.client.config.Surface;
import net.anubis.client.config.ThemeStore;
import net.anubis.client.gui.ThemeImages;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Per-panel styles for the ClickGUI: every category panel can get its own fill and background
 * (colour, pattern or image) instead of the shared "Panels" style. Setting ids match Caesar Client's
 * ("panel_combat.own", "panel_combat.color", ...) so Caesar theme codes carry them over.
 */
public final class PanelStyles {
    private static final Logger LOGGER = LoggerFactory.getLogger("Anubis");
    private static final String ALL = "All panels";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static PanelStyles instance;

    public final ModeSetting selector = new ModeSetting("Edit", ALL, ALL);
    private final Map<String, Style> styles = new LinkedHashMap<>();
    private final Map<String, JsonElement> pending = new HashMap<>();
    private String saved = "";
    private int ticks;

    public static final class Style {
        public final String key;
        public final String label;
        public final BooleanSetting own;
        public final Surface surface;

        Style(String key, String label, Surface surface) {
            this.key = key;
            this.label = label;
            this.surface = surface;
            this.own = new BooleanSetting("Own style", false);
            this.own.bindId("panel_" + key + ".own");
        }

        List<Setting> settings() {
            ArrayList<Setting> all = new ArrayList<>();
            all.add(this.own);
            all.addAll(this.surface.settings());
            return all;
        }
    }

    public static synchronized PanelStyles get() {
        if (instance == null) {
            instance = new PanelStyles();
            instance.load();
        }
        instance.ensure();
        return instance;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("anubis").resolve("caesar-classic").resolve("panels.json");
    }

    private void ensure() {
        List<ModuleCategory> categories = ModuleCategory.values();
        if (categories.size() == this.styles.size()) {
            return;
        }
        for (ModuleCategory category : categories) {
            if (this.styles.containsKey(category.name())) continue;
            String key = category.name().toLowerCase(Locale.ROOT);
            Surface surface = PanelStyles.newSurface("panel_" + key, category.displayName());
            if (surface == null) continue;
            Style style = new Style(key, category.displayName(), surface);
            for (Setting setting : style.settings()) {
                JsonElement value = this.pending.remove(setting.id());
                if (value != null) {
                    try {
                        setting.deserialize(value);
                    } catch (RuntimeException ignored) {
                    }
                }
            }
            this.styles.put(category.name(), style);
        }
        ArrayList<String> modes = new ArrayList<>();
        modes.add(ALL);
        for (Style style : this.styles.values()) {
            modes.add(style.label);
        }
        this.selector.setModes(modes);
        this.saved = this.snapshot(true).toString();
    }

    private static Surface newSurface(String key, String label) {
        try {
            Constructor<Surface> c = Surface.class.getDeclaredConstructor(String.class, String.class, boolean.class, int.class, float.class, float.class, String.class);
            c.setAccessible(true);
            Surface base = ThemeStore.get().panels;
            return c.newInstance(key, label, false, base.color.argb(), 1.0f, 0.45f, "Flow");
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("[Anubis] Caesar Classic: couldn't create the {} panel style", label, e);
            return null;
        }
    }

    /** The surface a category panel draws with: its own style when switched on, otherwise the shared one. */
    public Surface surfaceFor(ModuleCategory category, Surface fallback) {
        if (category == null) {
            return fallback;
        }
        Style style = this.styles.get(category.name());
        return style != null && style.own.get() ? style.surface : fallback;
    }

    public Style selected() {
        String label = this.selector.get();
        for (Style style : this.styles.values()) {
            if (style.label.equals(label)) return style;
        }
        return null;
    }

    public JsonObject snapshot(boolean withPrivate) {
        JsonObject values = new JsonObject();
        for (Style style : this.styles.values()) {
            for (Setting setting : style.settings()) {
                if (!withPrivate && setting.isPrivate()) continue;
                values.add(setting.id(), setting.serialize());
            }
        }
        return values;
    }

    /** Applies "panel_*" values from a theme (Caesar theme codes or an Anubis theme exported with this addon). */
    public void apply(JsonObject values) {
        if (values == null) return;
        Map<String, Setting> byId = new HashMap<>();
        for (Style style : this.styles.values()) {
            for (Setting setting : style.settings()) byId.put(setting.id(), setting);
        }
        for (Map.Entry<String, JsonElement> e : values.entrySet()) {
            if (!e.getKey().startsWith("panel_")) continue;
            Setting setting = byId.get(e.getKey());
            try {
                if (setting != null) setting.deserialize(e.getValue());
                else this.pending.put(e.getKey(), e.getValue());
            } catch (RuntimeException ignored) {
            }
        }
        this.save();
    }

    /** Called while the theme editor is open; saves when something changed. */
    public void tick() {
        if (++this.ticks % 20 != 0) return;
        if (!this.snapshot(true).toString().equals(this.saved)) this.save();
    }

    private void load() {
        Path path = PanelStyles.file();
        if (!Files.isRegularFile(path)) return;
        try (Reader reader = Files.newBufferedReader(path)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (root.has("values") && root.get("values").isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("values").entrySet()) this.pending.put(e.getKey(), e.getValue());
            }
        } catch (Exception e) {
            LOGGER.warn("[Anubis] Caesar Classic: couldn't read {}", path, e);
        }
    }

    public synchronized void save() {
        JsonObject values = this.snapshot(true);
        for (Map.Entry<String, JsonElement> e : this.pending.entrySet()) values.add(e.getKey(), e.getValue());
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.add("values", values);
        Path path = PanelStyles.file();
        try {
            Files.createDirectories(path.getParent());
            Path tmp = path.resolveSibling("panels.json.tmp");
            try (Writer writer = Files.newBufferedWriter(tmp)) {
                GSON.toJson(root, writer);
            }
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            this.saved = this.snapshot(true).toString();
        } catch (Exception e) {
            LOGGER.warn("[Anubis] Caesar Classic: couldn't save {}", path, e);
        }
    }

    /** HUD elements without their own background use the panels' background image. */
    public static Surface hudSource(Surface surface) {
        if (surface == null || !surface.background.is("None")) return surface;
        try {
            if (!HudTheme.get().surfaces().contains(surface)) return surface;
            Surface panels = ThemeStore.get().panels;
            return panels.isImage() && ThemeImages.get().texture(panels.image.get()) != null ? panels : surface;
        } catch (RuntimeException e) {
            return surface;
        }
    }
}
