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
import java.util.List;
import net.caesar.client.config.ProfileCodes;
import net.caesar.client.config.ProfileException;
import net.caesar.client.config.Surface;
import net.caesar.client.imgui.UiFont;
import net.caesar.client.module.setting.ModeSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.caesar.client.module.setting.Setting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public final class HudTheme {
    private static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
    private static final HudTheme INSTANCE = new HudTheme();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int CONFIG_VERSION = 1;
    private static final String THEME_KEY = "caesarHudTheme";
    private static final int DEFAULT_COLOR = -15329251;
    private static final float DEFAULT_OPACITY = 0.85f;
    private static final float DEFAULT_IMAGE_OPACITY = 0.4f;
    private static final float ROWS_OPACITY = 0.6f;
    public final NumberSetting rounding = new NumberSetting("Corner radius", 8.0f, 0.0f, 16.0f).step(1.0f);
    public final ModeSetting font;
    public final Surface infoBar;
    public final Surface coordinates;
    public final Surface moduleList;
    public final Surface potions;
    public final Surface regionMap;
    public final Surface antiVanish;
    public final Surface staffList;
    public final Surface spotify;
    public final Surface hotkeys;
    public final Surface radar;
    public final Surface toasts;
    public final Surface targetCard;
    public final Surface armorStatus;
    public final Surface itemCooldowns;
    private final List<Surface> surfaces;
    private final List<Setting> settings;
    private final JsonObject defaults;
    private boolean loaded;
    private boolean readOnly;

    private HudTheme() {
        this.font = new ModeSetting("Font", UiFont.GEIST.label, UiFont.labels());
        this.infoBar = HudTheme.surface("hud_info_bar", "Info Bar");
        this.coordinates = HudTheme.surface("hud_coordinates", "Coordinates", 0.6f);
        this.moduleList = HudTheme.surface("hud_module_list", "Module List", 0.6f);
        this.potions = HudTheme.surface("hud_potions", "Potions", 0.6f);
        this.regionMap = HudTheme.surface("hud_region_map", "Region Map");
        this.antiVanish = HudTheme.surface("hud_anti_vanish", "Anti Vanish", 0.6f);
        this.staffList = HudTheme.surface("hud_staff_list", "Staff List", 0.6f);
        this.spotify = HudTheme.surface("hud_spotify", "Spotify");
        this.hotkeys = HudTheme.surface("hud_hotkeys", "Hotkeys", 0.6f);
        this.radar = HudTheme.surface("hud_radar", "Radar", 0.6f);
        this.toasts = HudTheme.surface("hud_toasts", "Toggle Toasts");
        this.targetCard = HudTheme.surface("hud_target_card", "Target HUD");
        this.armorStatus = HudTheme.surface("hud_armor_status", "Armor HUD", 0.6f);
        this.itemCooldowns = HudTheme.surface("hud_item_cooldowns", "Cooldown", 0.6f);
        this.surfaces = List.of(this.infoBar, this.coordinates, this.moduleList, this.potions, this.regionMap, this.antiVanish, this.staffList, this.spotify, this.hotkeys, this.radar, this.toasts, this.targetCard, this.armorStatus, this.itemCooldowns);
        ArrayList<ModeSetting> arrayList = new ArrayList<ModeSetting>(List.of(this.rounding, this.font));
        for (Surface surface : this.surfaces) {
            arrayList.addAll(surface.settings());
        }
        this.settings = List.copyOf(arrayList);
        this.defaults = this.snapshot(true);
    }

    private static Surface surface(String string, String string2) {
        return HudTheme.surface(string, string2, 0.85f);
    }

    private static Surface surface(String string, String string2, float f) {
        return new Surface(string, string2, false, -15329251, f, 0.4f);
    }

    public static HudTheme get() {
        INSTANCE.ensureLoaded();
        return INSTANCE;
    }

    public List<Surface> surfaces() {
        return this.surfaces;
    }

    public Surface forElementId(String string) {
        if ("info_bar".equals(string)) {
            return this.infoBar;
        }
        if ("coordinates".equals(string)) {
            return this.coordinates;
        }
        if ("module_list".equals(string)) {
            return this.moduleList;
        }
        if ("potion_tracker".equals(string)) {
            return this.potions;
        }
        if ("region_map".equals(string)) {
            return this.regionMap;
        }
        if ("anti_vanish".equals(string)) {
            return this.antiVanish;
        }
        if ("staff_list".equals(string)) {
            return this.staffList;
        }
        if ("spotify".equals(string)) {
            return this.spotify;
        }
        if ("hotkeys".equals(string)) {
            return this.hotkeys;
        }
        if ("radar".equals(string)) {
            return this.radar;
        }
        if ("toggle_toasts".equals(string)) {
            return this.toasts;
        }
        if ("target_card".equals(string)) {
            return this.targetCard;
        }
        if ("armor_status".equals(string)) {
            return this.armorStatus;
        }
        if ("item_cooldowns".equals(string)) {
            return this.itemCooldowns;
        }
        return null;
    }

    public void resetToDefaults() {
        this.apply(this.defaults, true);
    }

    public String exportString() {
        JsonObject jsonObject = new JsonObject();
        jsonObject.add(THEME_KEY, this.snapshot(false));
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
            this.apply(jsonElement2.getAsJsonObject(), false);
            return true;
        }
        catch (RuntimeException runtimeException) {
            return false;
        }
    }

    public JsonObject profileSnapshot() {
        return this.snapshot(true);
    }

    public void applyProfile(JsonObject jsonObject) {
        for (Setting setting : this.settings) {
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
        for (Setting setting : this.settings) {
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
            if (n > 1) {
                this.readOnly = true;
                LOGGER.warn("[Caesar] HUD theme version {} is newer than supported {}; skipping load", (Object)n, (Object)1);
                return;
            }
            if (jsonObject.has("values") && jsonObject.get("values").isJsonObject()) {
                this.apply(jsonObject.getAsJsonObject("values"), true);
            }
        }
        catch (IOException | RuntimeException exception) {
            LOGGER.warn("[Caesar] Failed to load HUD theme; preserving the file", exception);
            this.readOnly = true;
        }
    }

    public synchronized void save() {
        if (this.readOnly || !this.loaded) {
            return;
        }
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("version", 1);
        jsonObject.add("values", this.snapshot(true));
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
            LOGGER.warn("[Caesar] Failed to save HUD theme", iOException);
        }
    }

    private JsonObject snapshot(boolean bl) {
        JsonObject jsonObject = new JsonObject();
        for (Setting setting : this.settings) {
            if (!bl && setting.isPrivate()) continue;
            jsonObject.add(setting.id(), setting.serialize());
        }
        return jsonObject;
    }

    private void apply(JsonObject jsonObject, boolean bl) {
        for (Setting setting : this.settings) {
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
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("hud_theme.json");
    }
}
