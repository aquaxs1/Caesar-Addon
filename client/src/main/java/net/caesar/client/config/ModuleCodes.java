/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.caesar.client.config.ProfileCodes;
import net.caesar.client.config.ProfileException;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.setting.Setting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class ModuleCodes {
    private static final int FORMAT = 2;

    private ModuleCodes() {
    }

    public static String copy(ClientModule clientModule) {
        JsonObject jsonObject = new JsonObject();
        for (Setting setting : clientModule.settings()) {
            if (setting.isPrivate() || setting.isDefault()) continue;
            jsonObject.add(setting.id(), setting.compact(setting.serialize()));
        }
        JsonObject jsonObject2 = new JsonObject();
        jsonObject2.addProperty("format", 2);
        jsonObject2.addProperty("module", clientModule.id());
        if (clientModule.settingsVersion() > 0) {
            jsonObject2.addProperty("settingsVersion", clientModule.settingsVersion());
        }
        jsonObject2.add("settings", jsonObject);
        return ProfileCodes.encode(jsonObject2, ProfileCodes.MODULE);
    }

    public static void paste(ClientModule clientModule, String string) throws ProfileException {
        if (!clientModule.inConfigs()) {
            throw new ProfileException(clientModule.name() + " can't be set by configs");
        }
        if (!ProfileCodes.holds(string, ProfileCodes.MODULE) && ProfileCodes.holds(string, ProfileCodes.PROFILE)) {
            throw new ProfileException("That's a whole profile, paste it in the Config tab");
        }
        JsonObject jsonObject = ProfileCodes.decode(string, ProfileCodes.MODULE);
        int n = 0;
        if (jsonObject.has("format") && jsonObject.get("format").isJsonPrimitive()) {
            try {
                n = jsonObject.get("format").getAsInt();
            }
            catch (RuntimeException runtimeException) {
                // empty catch block
            }
        }
        if (n < 2) {
            throw new ProfileException("Made by an old Caesar - old configs no longer work");
        }
        String string2 = jsonObject.has("module") && jsonObject.get("module").isJsonPrimitive() ? jsonObject.get("module").getAsString() : "";
        String string3 = string2;
        if (!clientModule.id().equals(string2)) {
            ClientModule clientModule2 = string2.isEmpty() ? null : ModuleRegistry.resolve(string2);
            throw new ProfileException("That config is for " + (clientModule2 != null ? clientModule2.name() : "another module"));
        }
        JsonObject jsonObject2 = jsonObject.has("settings") && jsonObject.get("settings").isJsonObject() ? jsonObject.getAsJsonObject("settings") : new JsonObject();
        for (Setting setting : clientModule.settings()) {
            if (setting.isPrivate()) continue;
            JsonElement jsonElement = jsonObject2.get(setting.id());
            if (jsonElement != null) {
                setting.deserialize(jsonElement);
                continue;
            }
            setting.resetToDefault();
        }
        int n2 = clientModule.settingsVersion();
        int n3 = 0;
        if (jsonObject.has("settingsVersion") && jsonObject.get("settingsVersion").isJsonPrimitive()) {
            try {
                n3 = jsonObject.get("settingsVersion").getAsInt();
            }
            catch (RuntimeException runtimeException) {
                // empty catch block
            }
        }
        if (n2 > 0 && n3 < n2) {
            clientModule.migrateSettings(n3);
        }
    }
}
