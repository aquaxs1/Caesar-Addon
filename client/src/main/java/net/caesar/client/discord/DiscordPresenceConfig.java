/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.discord;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public final class DiscordPresenceConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final String FALLBACK_APPLICATION_ID = "1553391775840866314";
    public static final String DEFAULT_LARGE_IMAGE = "logo";
    public static final String DEFAULT_LARGE_TEXT = "Caesar Client";
    public static final String DEFAULT_BUTTON_LABEL = "Join the Discord";
    private static final String HELP = "Discord Developer Portal > New Application 'Caesar Client' > copy its Application ID here. Rich Presence > Art Assets: upload the logo with the key 'logo'. inviteUrl: your server invite (https://discord.gg/...), empty = no button. Toggle Discord Presence off and on to apply.";
    public final String applicationId;
    public final boolean fallbackApplication;
    public final String inviteUrl;
    public final String buttonLabel;
    public final String largeImage;
    public final String largeText;

    private DiscordPresenceConfig(String string, boolean bl, String string2, String string3, String string4, String string5) {
        this.applicationId = string;
        this.fallbackApplication = bl;
        this.inviteUrl = string2;
        this.buttonLabel = string3;
        this.largeImage = string4;
        this.largeText = string5;
    }

    public boolean hasButton() {
        return !this.inviteUrl.isEmpty();
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("discord.json");
    }

    public static DiscordPresenceConfig load() {
        Path path;
        JsonObject jsonObject = new JsonObject();
        try {
            path = DiscordPresenceConfig.path();
        }
        catch (RuntimeException runtimeException) {
            LOGGER.warn("[Caesar] Discord Presence: config folder unavailable, using defaults", runtimeException);
            return DiscordPresenceConfig.from(jsonObject, null);
        }
        if (Files.isRegularFile(path, new LinkOption[0])) {
            try (BufferedReader bufferedReader = Files.newBufferedReader(path, StandardCharsets.UTF_8);){
                JsonElement jsonElement = JsonParser.parseReader(bufferedReader);
                if (jsonElement != null && jsonElement.isJsonObject()) {
                    jsonObject = jsonElement.getAsJsonObject();
                } else {
                    LOGGER.warn("[Caesar] Discord Presence: {} is not a JSON object, using defaults", (Object)path);
                }
            }
            catch (IOException | RuntimeException exception) {
                LOGGER.warn("[Caesar] Discord Presence: could not read {} ({}), using defaults", (Object)path, (Object)exception.toString());
            }
        } else {
            DiscordPresenceConfig.writeDefaults(path);
        }
        return DiscordPresenceConfig.from(jsonObject, path);
    }

    static DiscordPresenceConfig from(JsonObject jsonObject, Path path) {
        String string = path == null ? "config/caesar/discord.json" : path.toString();
        String string2 = DiscordPresenceConfig.text(jsonObject, "applicationId");
        boolean bl = false;
        if (string2.isEmpty()) {
            bl = true;
            LOGGER.info("[Caesar] Discord Presence: no applicationId in {} - using the old Anubis Discord application {} (Discord will show \"Anubis\"). Create a \"Caesar Client\" application in the Discord Developer Portal and put its Application ID there.", (Object)string, (Object)FALLBACK_APPLICATION_ID);
        } else if (!DiscordPresenceConfig.isSnowflake(string2)) {
            bl = true;
            LOGGER.warn("[Caesar] Discord Presence: applicationId \"{}\" in {} is not a Discord Application ID (it is a long number) - using the Anubis application {} instead", string2, string, FALLBACK_APPLICATION_ID);
        } else {
            LOGGER.info("[Caesar] Discord Presence: using Discord application {} from {}", (Object)string2, (Object)string);
        }
        String string3 = DiscordPresenceConfig.text(jsonObject, "inviteUrl");
        if (!string3.isEmpty() && !DiscordPresenceConfig.isUrl(string3)) {
            LOGGER.warn("[Caesar] Discord Presence: inviteUrl \"{}\" is not an https:// link - no button shown", (Object)string3);
            string3 = "";
        }
        return new DiscordPresenceConfig(bl ? FALLBACK_APPLICATION_ID : string2, bl, string3, DiscordPresenceConfig.cut(DiscordPresenceConfig.text(jsonObject, "buttonLabel", DEFAULT_BUTTON_LABEL), 32), DiscordPresenceConfig.cut(DiscordPresenceConfig.text(jsonObject, "largeImage", DEFAULT_LARGE_IMAGE), 256), DiscordPresenceConfig.cut(DiscordPresenceConfig.text(jsonObject, "largeText", DEFAULT_LARGE_TEXT), 128));
    }

    private static void writeDefaults(Path path) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("_help", HELP);
        jsonObject.addProperty("applicationId", "");
        jsonObject.addProperty("inviteUrl", "");
        jsonObject.addProperty("buttonLabel", DEFAULT_BUTTON_LABEL);
        jsonObject.addProperty("largeImage", DEFAULT_LARGE_IMAGE);
        jsonObject.addProperty("largeText", DEFAULT_LARGE_TEXT);
        try {
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            Files.writeString(path, (CharSequence)(GSON.toJson(jsonObject) + "\n"), StandardCharsets.UTF_8, new OpenOption[0]);
            LOGGER.info("[Caesar] Discord Presence: created {}", (Object)path);
        }
        catch (IOException | RuntimeException exception) {
            LOGGER.warn("[Caesar] Discord Presence: could not create {} ({})", (Object)path, (Object)exception.toString());
        }
    }

    private static String text(JsonObject jsonObject, String string) {
        return DiscordPresenceConfig.text(jsonObject, string, "");
    }

    private static String text(JsonObject jsonObject, String string, String string2) {
        JsonElement jsonElement = jsonObject.get(string);
        if (jsonElement == null || !jsonElement.isJsonPrimitive()) {
            return string2;
        }
        String string3 = jsonElement.getAsString().trim();
        return string3.isEmpty() && !string2.isEmpty() ? string2 : string3;
    }

    static boolean isSnowflake(String string) {
        if (string.length() < 15 || string.length() > 21) {
            return false;
        }
        for (int i = 0; i < string.length(); ++i) {
            char c = string.charAt(i);
            if (c >= '0' && c <= '9') continue;
            return false;
        }
        return true;
    }

    static boolean isUrl(String string) {
        String string2 = string.toLowerCase(Locale.ROOT);
        return (string2.startsWith("https://") || string2.startsWith("http://")) && string.length() > 10 && string.length() <= 512 && string.indexOf(32) < 0;
    }

    private static String cut(String string, int n) {
        return string.length() <= n ? string : string.substring(0, n);
    }
}
