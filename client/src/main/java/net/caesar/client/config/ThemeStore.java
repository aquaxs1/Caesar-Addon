/*
 * Decompiled with CFR 0.152.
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
import net.caesar.client.config.ProfileCodes;
import net.caesar.client.config.ProfileException;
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
    private static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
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
        ArrayList<Surface> arrayList = new ArrayList<Surface>(List.of(this.panels, this.cards, this.tabBar));
        for (String[] stringArray : PANEL_KEYS) {
            PanelStyle panelStyle = new PanelStyle(stringArray[0], stringArray[1], new Surface("panel_" + stringArray[0], stringArray[1], false, -14804443, 1.0f, 0.45f, "Flow"), true);
            this.panelStyles.put(stringArray[0], panelStyle);
            arrayList.add(panelStyle.surface);
        }
        this.surfaces = List.copyOf(arrayList);
        ArrayList<BooleanSetting> arrayList2 = new ArrayList<BooleanSetting>(List.of(this.accent, this.rounding, this.backgroundDim, this.menuBlur, this.moduleDividers, this.uiScale, this.font, this.animationSpeed, this.animateLines));
        for (Surface surface : List.of(this.panels, this.cards, this.tabBar)) {
            arrayList2.addAll(surface.settings());
        }
        arrayList2.addAll(this.panelFrame.frameSettings());
        for (PanelStyle panelStyle : this.panelStyles.values()) {
            arrayList2.addAll(panelStyle.settings());
        }
        this.shared = List.copyOf(arrayList2);
        arrayList2.add(this.customMainMenu);
        arrayList2.add(this.communityPopup);
        this.settings = List.copyOf(arrayList2);
        this.defaults = ThemeStore.snapshot(this.settings, true);
        this.customMainMenu.onChange(() -> {
            class_310 class_3102 = class_310.method_1551();
            if (class_3102 != null && class_3102.method_22683() != null) {
                class_3102.method_24288();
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

    public PanelStyle panelStyle(String string) {
        PanelStyle panelStyle = string == null ? null : this.panelStyles.get(string);
        return panelStyle != null && panelStyle.isCustom() ? panelStyle : this.panelFrame;
    }

    public PanelStyle panelStyleExact(String string) {
        return string == null ? null : this.panelStyles.get(string);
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
        JsonObject jsonObject = new JsonObject();
        JsonObject jsonObject2 = ThemeStore.snapshot(this.shared, false);
        for (PanelStyle panelStyle : this.panelStyles.values()) {
            if (panelStyle.isCustom()) continue;
            for (Setting setting : panelStyle.settings()) {
                if (setting == panelStyle.custom) continue;
                jsonObject2.remove(setting.id());
            }
        }
        jsonObject.add(THEME_KEY, jsonObject2);
        return ProfileCodes.encodeTheme(jsonObject);
    }

    public boolean importString(String string) {
        if (string == null || string.isBlank()) {
            return false;
        }
        try {
            JsonObject jsonObject;
            JsonObject jsonObject2;
            try {
                jsonObject2 = ProfileCodes.decodeTheme(string);
            }
            catch (ProfileException profileException) {
                return false;
            }
            JsonElement jsonElement = jsonObject = jsonObject2 != null ? jsonObject2 : JsonParser.parseString(string.trim());
            if (!jsonObject.isJsonObject() || !jsonObject.getAsJsonObject().has(THEME_KEY)) {
                return false;
            }
            JsonElement jsonElement2 = jsonObject.getAsJsonObject().get(THEME_KEY);
            if (!jsonElement2.isJsonObject()) {
                return false;
            }
            ThemeStore.apply(this.shared, jsonElement2.getAsJsonObject(), false);
            return true;
        }
        catch (RuntimeException runtimeException) {
            return false;
        }
    }

    public JsonObject profileSnapshot() {
        return ThemeStore.snapshot(this.shared, true);
    }

    public void applyProfile(JsonObject jsonObject) {
        for (Setting setting : this.shared) {
            JsonElement jsonElement = jsonObject.get(setting.id());
            if (jsonElement == null && !setting.isPrivate()) {
                jsonElement = this.defaults.get(setting.id());
            }
            if (jsonElement == null) continue;
            setting.deserialize(jsonElement);
        }
    }

    public JsonObject shareable(JsonObject jsonObject) {
        JsonObject jsonObject2 = new JsonObject();
        for (Setting setting : this.shared) {
            JsonElement jsonElement = jsonObject.get(setting.id());
            if (jsonElement == null || setting.isPrivate() || Setting.sameValue(jsonElement, this.defaults.get(setting.id()))) continue;
            jsonObject2.add(setting.id(), jsonElement.deepCopy());
        }
        return jsonObject2;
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
        try (BufferedReader bufferedReader = Files.newBufferedReader(path);){
            JsonObject jsonObject = JsonParser.parseReader(bufferedReader).getAsJsonObject();
            int n = jsonObject.has("version") ? jsonObject.get("version").getAsInt() : 0;
            int n2 = n;
            if (n > 3) {
                this.readOnly = true;
                LOGGER.warn("[Caesar] Theme version {} is newer than supported {}; skipping load", (Object)n, (Object)3);
                return;
            }
            if (jsonObject.has("values") && jsonObject.get("values").isJsonObject()) {
                ThemeStore.apply(this.settings, jsonObject.getAsJsonObject("values"), true);
            }
            if (n < 3) {
                this.adoptNewDefaults();
            }
        }
        catch (IOException | RuntimeException exception) {
            LOGGER.warn("[Caesar] Failed to load theme; preserving the file", exception);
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
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("version", 3);
        jsonObject.add("values", ThemeStore.snapshot(this.settings, true));
        Path path = this.configPath();
        try {
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            Path path2 = path.resolveSibling(path.getFileName().toString() + ".tmp");
            try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path2, new OpenOption[0]);){
                GSON.toJson((JsonElement)jsonObject, (Appendable)bufferedWriter);
            }
            try {
                Files.move(path2, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            }
            catch (IOException iOException) {
                Files.move(path2, path, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        catch (IOException iOException) {
            LOGGER.warn("[Caesar] Failed to save theme", iOException);
        }
    }

    private static JsonObject snapshot(List<Setting> list, boolean bl) {
        JsonObject jsonObject = new JsonObject();
        for (Setting setting : list) {
            if (!bl && setting.isPrivate()) continue;
            jsonObject.add(setting.id(), setting.serialize());
        }
        return jsonObject;
    }

    private static void apply(List<Setting> list, JsonObject jsonObject, boolean bl) {
        for (Setting setting : list) {
            if (!bl && setting.isPrivate() || !jsonObject.has(setting.id())) continue;
            setting.deserialize(jsonObject.get(setting.id()));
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
        public final NumberSetting scale = new NumberSetting("Panel scale", 1.0f, 0.7f, 1.4f).step(0.05f);
        public final NumberSetting titleHeight = new NumberSetting("Title height", 42.0f, 30.0f, 64.0f).step(1.0f);
        public final BooleanSetting customCorners = new BooleanSetting("Own corner radius", false);
        public final NumberSetting radius = new NumberSetting("Panel radius", 16.0f, 0.0f, 24.0f).step(1.0f);
        public final NumberSetting border = new NumberSetting("Border width", 0.0f, 0.0f, 4.0f).step(0.5f);
        public final ColorSetting borderColor = new ColorSetting("Border color", -1930376328);
        public final BooleanSetting shadow = new BooleanSetting("Shadow", true);
        private final List<Setting> frame;
        private final List<Setting> settings;

        PanelStyle(String string, String string2, Surface surface, boolean bl) {
            this.key = string;
            this.label = string2;
            this.surface = surface;
            Object object = bl ? "panel_" + string : string;
            this.custom = bl ? new BooleanSetting("Own style", false) : null;
            this.frame = List.of(this.width, this.scale, this.titleHeight, this.customCorners, this.radius, this.border, this.borderColor, this.shadow);
            String[] stringArray = new String[]{"panel-width", "panel-scale", "title-height", "custom-corners", "corner-radius", "border-width", "border-color", "shadow"};
            for (int i = 0; i < this.frame.size(); ++i) {
                this.frame.get(i).bindId((String)object + "." + stringArray[i]);
            }
            this.radius.visibleWhen(this.customCorners::get);
            this.borderColor.visibleWhen(() -> this.border.get() > 0.0f);
            ArrayList<Setting> arrayList = new ArrayList<Setting>();
            if (this.custom != null) {
                this.custom.bindId((String)object + ".own");
                arrayList.add(this.custom);
                arrayList.addAll(surface.settings());
            }
            arrayList.addAll(this.frame);
            this.settings = List.copyOf(arrayList);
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

        public void copyFrom(PanelStyle panelStyle) {
            for (int i = 0; i < this.frame.size(); ++i) {
                this.frame.get(i).deserialize(panelStyle.frame.get(i).serialize());
            }
            List<Setting> list = this.surface.settings();
            List<Setting> list2 = panelStyle.surface.settings();
            for (int i = 0; i < list.size() && i < list2.size(); ++i) {
                list.get(i).deserialize(list2.get(i).serialize());
            }
        }
    }

    @Environment(value=EnvType.CLIENT)
    public record Preset(String name, int accent, int panel, int card) {
    }
}
