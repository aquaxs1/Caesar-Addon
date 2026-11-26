/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.zip.Deflater;
import java.util.zip.GZIPInputStream;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;
import net.caesar.client.config.ProfileCodesPacker;
import net.caesar.client.config.ProfileException;
import net.caesar.client.config.ShareDictionary;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
final class ProfileCodes {
    static final String PREFIX = "CP1:";
    static final String MODULE_PREFIX = "CM1:";
    static final String LEGACY_PREFIX = "CaesarProfile:";
    static final String LEGACY_MODULE_PREFIX = "CaesarModule:";
    static final String ANUBIS_PREFIX = "AnubisProfile:";
    static final String ANUBIS_MODULE_PREFIX = "AnubisModule:";
    static final Kind PROFILE = new Kind("CP1:", "CaesarProfile:", "AnubisProfile:", "No Caesar profile code on the clipboard");
    static final Kind MODULE = new Kind("CM1:", "CaesarModule:", "AnubisModule:", "No module config on the clipboard");
    static final Kind THEME = new Kind("CT1:", null, null, "No theme code on the clipboard");
    static final int MAX_JSON_BYTES = 0x400000;
    private static final int MAX_CODE_CHARS = 0x100000;
    private static final String DAMAGED = "That code is damaged or incomplete";
    private static final byte[] DICTIONARY = ShareDictionary.bytes();
    private static byte[] anubisDictionary;

    private ProfileCodes() {
    }

    static String encode(JsonObject jsonObject) {
        return ProfileCodes.encode(jsonObject, PROFILE);
    }

    static String encode(JsonObject jsonObject, Kind kind) {
        return kind.prefix + ProfileCodesPacker.pack(ProfileCodes.tidyNumbers(jsonObject.deepCopy()).getAsJsonObject());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static String encodeLegacy(JsonObject jsonObject, String string) {
        byte[] byArray = ProfileCodes.tidyNumbers(jsonObject.deepCopy()).toString().getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(byArray.length / 3 + 64);
        Deflater deflater = new Deflater(9, true);
        try {
            deflater.setDictionary(DICTIONARY);
            deflater.setInput(byArray);
            deflater.finish();
            byte[] byArray2 = new byte[4096];
            while (!deflater.finished()) {
                byteArrayOutputStream.write(byArray2, 0, deflater.deflate(byArray2));
            }
        }
        finally {
            deflater.end();
        }
        return string + Base64.getEncoder().withoutPadding().encodeToString(byteArrayOutputStream.toByteArray());
    }

    static JsonObject decode(String string) throws ProfileException {
        return ProfileCodes.decode(string, PROFILE);
    }

    static JsonObject decode(String string, Kind kind) throws ProfileException {
        if (string == null || string.isBlank()) {
            throw new ProfileException("The clipboard is empty");
        }
        if (string.length() > 0x200000) {
            throw new ProfileException("That code is too large");
        }
        if (ProfileCodes.contains(string, kind.prefix)) {
            String string2 = ProfileCodes.extract(string, kind.prefix, true);
            boolean bl = false;
            for (int i = 0; i <= 2 && i < string2.length() && (i <= 0 || ".,;!?)]}>".indexOf(string2.charAt(string2.length() - i)) >= 0); ++i) {
                try {
                    return ProfileCodes.parseObject(ProfileCodesPacker.unpack(string2.substring(0, string2.length() - i), 0x400000), DAMAGED);
                }
                catch (ProfileCodesPacker.NewerFormatException newerFormatException) {
                    bl = true;
                    continue;
                }
                catch (IOException | RuntimeException | ProfileException exception) {
                    // empty catch block
                }
            }
            throw new ProfileException(bl ? "Made by a newer Caesar - update to open it" : DAMAGED);
        }
        if (kind.legacyPrefix != null && ProfileCodes.contains(string, kind.legacyPrefix)) {
            return ProfileCodes.parseObject(ProfileCodes.legacyJson(ProfileCodes.extract(string, kind.legacyPrefix, false), DICTIONARY), DAMAGED);
        }
        if (kind.anubisPrefix != null && ProfileCodes.contains(string, kind.anubisPrefix)) {
            String string3 = ProfileCodes.legacyJson(ProfileCodes.extract(string, kind.anubisPrefix, false), ProfileCodes.anubisDictionary());
            return ProfileCodes.parseObject(ProfileCodes.fromAnubis(string3), DAMAGED);
        }
        throw new ProfileException(kind.missing);
    }

    static boolean holds(String string, Kind kind) {
        return ProfileCodes.contains(string, kind.prefix) || kind.legacyPrefix != null && ProfileCodes.contains(string, kind.legacyPrefix) || kind.anubisPrefix != null && ProfileCodes.contains(string, kind.anubisPrefix);
    }

    static String encodeTheme(JsonObject jsonObject) {
        return ProfileCodes.encode(jsonObject, THEME);
    }

    static JsonObject decodeTheme(String string) throws ProfileException {
        if (string == null || !ProfileCodes.contains(string, ProfileCodes.THEME.prefix)) {
            return null;
        }
        return ProfileCodes.decode(string, THEME);
    }

    private static synchronized byte[] anubisDictionary() {
        if (anubisDictionary == null) {
            anubisDictionary = ShareDictionary.anubisBytes();
        }
        return anubisDictionary;
    }

    private static String legacyJson(String string, byte[] byArray) throws ProfileException {
        byte[] byArray2;
        try (InputStream inputStream = ProfileCodes.unpackLegacy(Base64.getDecoder().decode(string.replace('-', '+').replace('_', '/')), byArray);){
            byArray2 = inputStream.readNBytes(0x400001);
        }
        catch (IOException | IllegalArgumentException exception) {
            throw new ProfileException(DAMAGED);
        }
        if (byArray2.length > 0x400000) {
            throw new ProfileException("That code is too large");
        }
        return new String(byArray2, StandardCharsets.UTF_8);
    }

    private static InputStream unpackLegacy(byte[] byArray, byte[] byArray2) throws IOException {
        if (byArray.length > 1 && (byArray[0] & 0xFF) == 31 && (byArray[1] & 0xFF) == 139) {
            return new GZIPInputStream(new ByteArrayInputStream(byArray));
        }
        Inflater inflater = new Inflater(true);
        inflater.setDictionary(byArray2);
        return new InflaterInputStream(new ByteArrayInputStream(Arrays.copyOf(byArray, byArray.length + 1)), inflater);
    }

    static String fromAnubis(String string) {
        return string.replace("\"anubisProfile\":", "\"caesarProfile\":").replace("\"pharaoh-headdress\"", "\"laurel-wreath\"").replace("\"anubis-hud\":", "\"caesar-hud\":");
    }

    private static JsonElement tidyNumbers(JsonElement jsonElement) {
        double d;
        if (jsonElement.isJsonObject()) {
            JsonObject jsonObject = jsonElement.getAsJsonObject();
            for (String string : List.copyOf(jsonObject.keySet())) {
                jsonObject.add(string, ProfileCodes.tidyNumbers(jsonObject.get(string)));
            }
        } else if (jsonElement.isJsonArray()) {
            JsonArray jsonArray = jsonElement.getAsJsonArray();
            for (int i = 0; i < jsonArray.size(); ++i) {
                jsonArray.set(i, ProfileCodes.tidyNumbers(jsonArray.get(i)));
            }
        } else if (jsonElement.isJsonPrimitive() && jsonElement.getAsJsonPrimitive().isNumber() && (d = jsonElement.getAsDouble()) == Math.rint(d) && Math.abs(d) < 1.0E15) {
            return new JsonPrimitive((long)d);
        }
        return jsonElement;
    }

    static JsonObject parseObject(String string, String string2) throws ProfileException {
        String string3 = string.startsWith("\ufeff") ? string.substring(1) : string;
        try {
            JsonElement jsonElement = JsonParser.parseString(string3);
            if (jsonElement.isJsonObject()) {
                JsonObject jsonObject = jsonElement.getAsJsonObject();
                if (jsonObject.has("anubisProfile") && !jsonObject.has("caesarProfile")) {
                    return JsonParser.parseString(ProfileCodes.fromAnubis(jsonObject.toString())).getAsJsonObject();
                }
                return jsonObject;
            }
        }
        catch (RuntimeException runtimeException) {
            throw new ProfileException(string2);
        }
        throw new ProfileException(string2);
    }

    static boolean contains(String string, String string2) {
        if (string == null) {
            return false;
        }
        int n = 0;
        while (n + string2.length() <= string.length()) {
            if (string.regionMatches(true, n, string2, 0, string2.length())) {
                return true;
            }
            ++n;
        }
        return false;
    }

    private static String extract(String string, String string2, boolean bl) throws ProfileException {
        int n;
        int n2;
        int n3 = -1;
        int n4 = 0;
        while (n4 + string2.length() <= string.length() && n3 < 0) {
            if (string.regionMatches(true, n4, string2, 0, string2.length())) {
                n3 = n4;
            }
            ++n4;
        }
        for (n2 = n = n3 + string2.length(); n2 < string.length() && (bl ? ProfileCodesPacker.isDigit(string.charAt(n2)) : ProfileCodes.isCodeChar(string.charAt(n2))); ++n2) {
        }
        if (n2 == n) {
            throw new ProfileException(DAMAGED);
        }
        if (n2 - n > 0x100000) {
            throw new ProfileException("That code is too large");
        }
        return string.substring(n, n2);
    }

    private static boolean isCodeChar(char c) {
        return c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '+' || c == '/' || c == '=' || c == '-' || c == '_';
    }

    @Environment(value=EnvType.CLIENT)
    static final class Kind {
        final String prefix;
        final String legacyPrefix;
        final String anubisPrefix;
        final String missing;

        Kind(String string, String string2, String string3, String string4) {
            this.prefix = string;
            this.legacyPrefix = string2;
            this.anubisPrefix = string3;
            this.missing = string4;
        }
    }
}
