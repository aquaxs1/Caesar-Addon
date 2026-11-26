package net.caesar.addon.classic.codes;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Map;

/** Reads Caesar Client share codes (CP1/CM1/CT1 and the older CaesarProfile/CaesarModule) and turns them into Anubis JSON. */
public final class CaesarCodes {
    private CaesarCodes() {
    }

    /** Which Caesar kind matches the Anubis prefix the caller asked for, or null. */
    private static ProfileCodes.Kind kindFor(String anubisPrefix) {
        if ("AnubisProfile:".equals(anubisPrefix)) {
            return ProfileCodes.PROFILE;
        }
        if ("AnubisModule:".equals(anubisPrefix)) {
            return ProfileCodes.MODULE;
        }
        return null;
    }

    public static boolean holds(String text, String anubisPrefix) {
        ProfileCodes.Kind kind = CaesarCodes.kindFor(anubisPrefix);
        return kind != null && text != null && CaesarCodes.holdsCaesar(text, kind);
    }

    private static boolean holdsCaesar(String text, ProfileCodes.Kind kind) {
        return ProfileCodes.contains(text, kind.prefix) || kind.legacyPrefix != null && ProfileCodes.contains(text, kind.legacyPrefix);
    }

    /** Decodes a Caesar profile or module code; throws IllegalArgumentException with a readable message on failure. */
    public static JsonObject decode(String text, String anubisPrefix) {
        try {
            return CaesarCodes.toAnubis(ProfileCodes.decode(text, CaesarCodes.kindFor(anubisPrefix))).getAsJsonObject();
        } catch (ProfileException e) {
            throw new IllegalArgumentException(e.getMessage().replace("Caesar", "Caesar Client"), e);
        }
    }

    public static boolean holdsTheme(String text) {
        return text != null && ProfileCodes.contains(text, ProfileCodes.THEME.prefix);
    }

    /** Decodes a Caesar theme or HUD theme code (CT1:) into Anubis JSON, or null. */
    public static JsonObject decodeTheme(String text) {
        try {
            JsonObject json = ProfileCodes.decodeTheme(text);
            return json == null ? null : CaesarCodes.toAnubis(json).getAsJsonObject();
        } catch (ProfileException | RuntimeException e) {
            return null;
        }
    }

    static JsonElement toAnubis(JsonElement element) {
        if (element instanceof JsonObject object) {
            JsonObject out = new JsonObject();
            for (Map.Entry<String, JsonElement> e : object.entrySet()) {
                out.add(CaesarCodes.key(e.getKey()), CaesarCodes.toAnubis(e.getValue()));
            }
            return out;
        }
        if (element instanceof JsonArray array) {
            JsonArray out = new JsonArray();
            for (JsonElement e : array) {
                out.add(CaesarCodes.toAnubis(e));
            }
            return out;
        }
        if (element instanceof JsonPrimitive p && p.isString()) {
            String s = p.getAsString();
            if (s.equals("Caesar")) {
                return new JsonPrimitive("Anubis");
            }
            if (s.equals("laurel-wreath")) {
                return new JsonPrimitive("pharaoh-headdress");
            }
            if (s.equals("Laurel Wreath")) {
                return new JsonPrimitive("Pharaoh Headdress");
            }
        }
        return element;
    }

    private static String key(String key) {
        return key.replace("laurel-wreath", "pharaoh-headdress").replace("caesar", "anubis").replace("Caesar", "Anubis").replace("CAESAR", "ANUBIS");
    }
}
