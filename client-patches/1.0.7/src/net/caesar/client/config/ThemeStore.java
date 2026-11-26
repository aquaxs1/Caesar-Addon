/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 *  com.google.gson.GsonBuilder
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  com.google.gson.JsonParser
 *  net.fabricmc.api.EnvType
 *  net.fabricmc.api.Environment
 *  net.fabricmc.loader.api.FabricLoader
 *  net.minecraft.class_310
 *  org.slf4j.Logger
 *  org.slf4j.LoggerFactory
 */
package net.caesar.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.caesar.client.config.Surface;
import net.caesar.client.imgui.UiFont;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.ColorSetting;
import net.caesar.client.module.setting.ModeSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.caesar.client.module.setting.Setting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_310;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public final class ThemeStore {
    private static final Logger LOGGER = LoggerFactory.getLogger((String)"Caesar");
    private static final String[][] PANEL_KEYS = new String[][]{{"combat", "Combat"}, {"misc", "Misc"}, {"donut", "Donut"}, {"render", "Render"}, {"client", "Caesar Client"}, {"movement", "Movement"}, {"base_raid", "Base Finding"}, {"visuals", "Visuals"}, {"donut_macros", "Macro"}, {"search", "Search"}};
    private static final ThemeStore INSTANCE = new ThemeStore();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int CONFIG_VERSION = 3;
    private static final String THEME_KEY = "caesarTheme";
    public static final List<Preset> PRESETS = List.of(new Preset("Imperial", -3657154, -14804443, -15330532), new Preset("Midnight", -7643914, -15001050, -15461603), new Preset("Rose", -770210, -14410720, -15002344), new Preset("Mint", -15681151, -15064288, -15459560), new Preset("Amber", -680437, -14409445, -15001324), new Preset("Mono", -1710101, -14671840, -15263977));
    public final ColorSetting accent = new ColorSetting("Accent", -3657154);
    public final NumberSetting rounding = new NumberSetting("Corner radius", 16.0f, 0.0f, 16.0f).step(1.0f);
    public final NumberSetting backgroundDim = new NumberSetting("Background dim", 0.55f, 0.0f, 0.8f).step(0.05f);
    public final BooleanSetting menuBlur = new BooleanSetting("Menu blur", true);
    public final BooleanSetting moduleDividers = new BooleanSetting("Module dividers", true);
    public final NumberSetting uiScale = new NumberSetting("UI scale", 1.0f, 0.75f, 1.5f).step(0.05f);
    public final ModeSetting font;
    public final NumberSetting animationSpeed;
    public final BooleanSetting animateLines;
    public final BooleanSetting customMainMenu;
    public final BooleanSetting communityPopup;
    public final Surface panels;
    public final Surface cards;
    public final Surface tabBar;
    public final PanelStyle panelFrame;
    public final PanelStyle dockStyle;
    private final Map<String, PanelStyle> panelStyles = new LinkedHashMap<String, PanelStyle>();
    private final List<Surface> surfaces;
    private final List<Setting> shared;
    private final List<Setting> settings;
    private final JsonObject defaults;
    private boolean loaded;
    private boolean readOnly;

    private ThemeStore() {
        this.font = new ModeSetting("Font", UiFont.GEIST.label, UiFont.labels());
        this.animationSpeed = new NumberSetting("Animation speed", 1.3f, 0.0f, 2.0f).step(0.1f);
        this.animateLines = new BooleanSetting("Animate patterns", true);
        this.customMainMenu = new BooleanSetting("Custom menus", true);
        this.communityPopup = new BooleanSetting("Community popup", true);
        this.panels = new Surface("panels", "Panels", false, -14804443, 1.0f, 0.45f, "Flow");
        this.cards = new Surface("cards", "Cards", true, -15330532, 1.0f, 0.85f);
        this.tabBar = new Surface("tabbar", "Dock", false, -15330532, 1.0f, 0.5f, "Flow");
        this.panelFrame = new PanelStyle("panels", "All panels", this.panels, false);
        this.dockStyle = new PanelStyle("tabbar", "Dock", this.tabBar, false);
        this.dockStyle.border.set(1.0f);
        this.dockStyle.borderColor.setArgb(0x4CF0CB78);
        this.dockStyle.radius.set(18.0f);
        ArrayList<Surface> surfaceList = new ArrayList<Surface>(List.of(this.panels, this.cards, this.tabBar));
        for (String[] entry : PANEL_KEYS) {
            PanelStyle style = new PanelStyle(entry[0], entry[1], new Surface("panel_" + entry[0], entry[1], false, -14804443, 1.0f, 0.45f, "Flow"), true);
            this.panelStyles.put(entry[0], style);
            surfaceList.add(style.surface);
        }
        this.surfaces = List.copyOf(surfaceList);
        ArrayList<Setting> all = new ArrayList<Setting>(List.<Setting>of(this.accent, this.rounding, this.backgroundDim, this.menuBlur, this.moduleDividers, this.uiScale, this.font, this.animationSpeed, this.animateLines));
        for (Surface surface : List.of(this.panels, this.cards, this.tabBar)) {
            all.addAll(surface.settings());
        }
        all.addAll(this.panelFrame.frameSettings());
        all.addAll(this.dockStyle.frameSettings());
        for (PanelStyle style : this.panelStyles.values()) {
            all.addAll(style.settings());
        }
        this.shared = List.copyOf(all);
        all.add(this.customMainMenu);
        all.add(this.communityPopup);
        this.settings = List.copyOf(all);
        this.defaults = ThemeStore.snapshot(this.settings, true);
        this.customMainMenu.onChange(() -> {
            class_310 mc = class_310.method_1551();
            if (mc != null && mc.method_22683() != null) {
                mc.method_24288();
            }
        });
    }

    public static ThemeStore get() {
        INSTANCE.ensureLoaded();
        return INSTANCE;
    }

    public List<Surface> surfaces() {
        return this.surfaces;
    }

    public PanelStyle panelStyle(String key) {
        PanelStyle own = key == null ? null : this.panelStyles.get(key);
        return own != null && own.isCustom() ? own : this.panelFrame;
    }

    public PanelStyle panelStyleExact(String key) {
        return key == null ? null : this.panelStyles.get(key);
    }

    public List<PanelStyle> panelStyles() {
        return List.copyOf(this.panelStyles.values());
    }

    public void applyPreset(Preset preset) {
        this.accent.setArgb(preset.accent());
        this.panels.color.setArgb(preset.panel());
        this.cards.color.setArgb(preset.card());
        this.tabBar.color.setArgb(preset.card());
    }

    public boolean matchesPreset(Preset preset) {
        return this.accent.rgb() == (preset.accent() & 0xFFFFFF) && this.panels.color.rgb() == (preset.panel() & 0xFFFFFF) && this.cards.color.rgb() == (preset.card() & 0xFFFFFF);
    }

    public void resetToDefaults() {
        ThemeStore.apply(this.shared, this.defaults, true);
    }

    public static Path backgroundsDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("backgrounds");
    }

    public String exportString() {
        JsonObject root = new JsonObject();
        JsonObject values = ThemeStore.snapshot(this.shared, false);
        for (PanelStyle style : this.panelStyles.values()) {
            if (style.isCustom()) continue;
            for (Setting setting : style.settings()) {
                if (setting == style.custom) continue;
                values.remove(setting.id());
            }
        }
        root.add(THEME_KEY, (JsonElement)values);
        return ProfileCodes.encodeTheme(root);
    }

    public boolean importString(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        try {
            JsonObject coded;
            try {
                coded = ProfileCodes.decodeTheme(text);
            }
            catch (ProfileException e) {
                return false;
            }
            JsonElement parsed = coded != null ? coded : JsonParser.parseString((String)text.trim());
            if (!parsed.isJsonObject() || !parsed.getAsJsonObject().has(THEME_KEY)) {
                return false;
            }
            JsonElement values = parsed.getAsJsonObject().get(THEME_KEY);
            if (!values.isJsonObject()) {
                return false;
            }
            ThemeStore.apply(this.shared, values.getAsJsonObject(), false);
            return true;
        }
        catch (RuntimeException e) {
            return false;
        }
    }

    public JsonObject profileSnapshot() {
        return ThemeStore.snapshot(this.shared, true);
    }

    public void applyProfile(JsonObject values) {
        for (Setting setting : this.shared) {
            JsonElement value = values.get(setting.id());
            if (value == null && !setting.isPrivate()) {
                value = this.defaults.get(setting.id());
            }
            if (value == null) continue;
            setting.deserialize(value);
        }
    }

    public JsonObject shareable(JsonObject values) {
        JsonObject kept = new JsonObject();
        for (Setting setting : this.shared) {
            JsonElement value = values.get(setting.id());
            if (value == null || setting.isPrivate() || Setting.sameValue(value, this.defaults.get(setting.id()))) continue;
            kept.add(setting.id(), value.deepCopy());
        }
        return kept;
    }

    public synchronized void load() {
        if (this.loaded) {
            return;
        }
        this.loaded = true;
        Path path = this.configPath();
        if (!Files.isRegularFile(path, new LinkOption[0])) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(path);){
            int version;
            JsonObject root = JsonParser.parseReader((Reader)reader).getAsJsonObject();
            int n = version = root.has("version") ? root.get("version").getAsInt() : 0;
            if (version > 3) {
                this.readOnly = true;
                LOGGER.warn("[Caesar] Theme version {} is newer than supported {}; skipping load", (Object)version, (Object)3);
                return;
            }
            if (root.has("values") && root.get("values").isJsonObject()) {
                ThemeStore.apply(this.settings, root.getAsJsonObject("values"), true);
            }
            if (version < 3) {
                this.adoptNewDefaults();
            }
        }
        catch (IOException | RuntimeException e) {
            LOGGER.warn("[Caesar] Failed to load theme; preserving the file", (Throwable)e);
            this.readOnly = true;
        }
    }

    private void adoptNewDefaults() {
        if (this.panels.background.is("None")) {
            this.panels.background.set("Flow");
        }
        if (Math.abs(this.panels.opacity.get() - 0.92f) < 0.001f) {
            this.panels.opacity.set(1.0f);
        }
        for (Surface surface : List.of(this.cards, this.tabBar)) {
            if (!(Math.abs(surface.opacity.get() - 0.97f) < 0.001f)) continue;
            surface.opacity.set(1.0f);
        }
    }

    public synchronized void save() {
        if (this.readOnly || !this.loaded) {
            return;
        }
        JsonObject root = new JsonObject();
        root.addProperty("version", (Number)3);
        root.add("values", (JsonElement)ThemeStore.snapshot(this.settings, true));
        Path path = this.configPath();
        try {
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            Path tmp = path.resolveSibling(path.getFileName().toString() + ".tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(tmp, new OpenOption[0]);){
                GSON.toJson((JsonElement)root, (Appendable)writer);
            }
            try {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
            catch (IOException atomicFail) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        catch (IOException e) {
            LOGGER.warn("[Caesar] Failed to save theme", (Throwable)e);
        }
    }

    private static JsonObject snapshot(List<Setting> from, boolean withPrivate) {
        JsonObject values = new JsonObject();
        for (Setting setting : from) {
            if (!withPrivate && setting.isPrivate()) continue;
            values.add(setting.id(), setting.serialize());
        }
        return values;
    }

    private static void apply(List<Setting> from, JsonObject values, boolean withPrivate) {
        for (Setting setting : from) {
            if (!withPrivate && setting.isPrivate() || !values.has(setting.id())) continue;
            setting.deserialize(values.get(setting.id()));
        }
    }

    private void ensureLoaded() {
        if (!this.loaded) {
            this.load();
        }
    }

    private Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("theme.json");
    }

    @Environment(value=EnvType.CLIENT)
    public static final class PanelStyle {
        public final String key;
        public final String label;
        public final BooleanSetting custom;
        public final Surface surface;
        public final NumberSetting width = new NumberSetting("Panel width", 212.0f, 160.0f, 320.0f).step(2.0f);
        public final NumberSetting scale = new NumberSetting("Scale", 1.0f, 0.7f, 1.4f).step(0.05f);
        public final NumberSetting titleHeight = new NumberSetting("Title height", 42.0f, 30.0f, 64.0f).step(1.0f);
        public final BooleanSetting customCorners = new BooleanSetting("Own corner radius", false);
        public final NumberSetting radius = new NumberSetting("Corner radius", 16.0f, 0.0f, 24.0f).step(1.0f);
        public final NumberSetting border = new NumberSetting("Border width", 0.0f, 0.0f, 4.0f).step(0.5f);
        public final ColorSetting borderColor = new ColorSetting("Border color", 0x8CF0CB78);
        public final BooleanSetting shadow = new BooleanSetting("Shadow", true);
        private final List<Setting> frame;
        private final List<Setting> settings;

        PanelStyle(String key, String label, Surface surface, boolean perPanel) {
            this.key = key;
            this.label = label;
            this.surface = surface;
            String prefix = perPanel ? "panel_" + key : key;
            this.custom = perPanel ? new BooleanSetting("Own style", false) : null;
            this.frame = List.of(this.width, this.scale, this.titleHeight, this.customCorners, this.radius, this.border, this.borderColor, this.shadow);
            String[] ids = new String[]{"panel-width", "panel-scale", "title-height", "custom-corners", "corner-radius", "border-width", "border-color", "shadow"};
            for (int i = 0; i < this.frame.size(); ++i) {
                this.frame.get(i).bindId(prefix + "." + ids[i]);
            }
            this.radius.visibleWhen(this.customCorners::get);
            this.borderColor.visibleWhen(() -> this.border.get() > 0.0f);
            ArrayList<Setting> all = new ArrayList<Setting>();
            if (this.custom != null) {
                this.custom.bindId(prefix + ".own");
                all.add(this.custom);
                all.addAll(surface.settings());
            }
            all.addAll(this.frame);
            this.settings = List.copyOf(all);
        }

        public boolean isCustom() {
            return this.custom != null && this.custom.get();
        }

        public List<Setting> frameSettings() {
            return this.frame;
        }

        public List<Setting> settings() {
            return this.settings;
        }

        public void copyFrom(PanelStyle other) {
            for (int i = 0; i < this.frame.size(); ++i) {
                this.frame.get(i).deserialize(other.frame.get(i).serialize());
            }
            List<Setting> mine = this.surface.settings();
            List<Setting> theirs = other.surface.settings();
            for (int i = 0; i < mine.size() && i < theirs.size(); ++i) {
                mine.get(i).deserialize(theirs.get(i).serialize());
            }
        }
    }

    @Environment(value=EnvType.CLIENT)
    public record Preset(String name, int accent, int panel, int card) {
    }
}
