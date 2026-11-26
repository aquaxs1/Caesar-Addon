package net.caesar.addon.classic.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Path;
import net.anubis.client.config.ThemeStore;
import net.caesar.addon.classic.codes.CaesarCodes;
import net.caesar.addon.classic.panels.BuiltinBackgrounds;
import net.caesar.addon.classic.panels.PanelStyles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ThemeStore.class, remap = false)
public abstract class ThemeStoreMixin {
    /** Caesar theme codes (CT1:) are converted to Anubis JSON; per-panel styles in a theme are applied. */
    @Inject(method = "importString", at = @At("HEAD"), cancellable = true, remap = false)
    private void caesar$import(String text, CallbackInfoReturnable<Boolean> cir) {
        if (text == null || text.isBlank()) {
            return;
        }
        JsonObject root = null;
        if (CaesarCodes.holdsTheme(text)) {
            root = CaesarCodes.decodeTheme(text);
            if (root == null) {
                cir.setReturnValue(false);
                return;
            }
        } else {
            try {
                JsonElement parsed = JsonParser.parseString(text.trim());
                root = parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
            } catch (RuntimeException ignored) {
            }
        }
        if (root != null && root.has("anubisTheme") && root.get("anubisTheme").isJsonObject()) {
            PanelStyles.get().apply(root.getAsJsonObject("anubisTheme"));
        }
        if (CaesarCodes.holdsTheme(text)) {
            cir.setReturnValue(((ThemeStore) (Object) this).importString(root.toString()));
        }
    }

    /** Exported themes carry the per-panel styles; plain Anubis ignores the extra keys. */
    @Inject(method = "exportString", at = @At("RETURN"), cancellable = true, remap = false)
    private void caesar$export(CallbackInfoReturnable<String> cir) {
        try {
            JsonObject root = JsonParser.parseString(cir.getReturnValue()).getAsJsonObject();
            JsonObject values = root.getAsJsonObject("anubisTheme");
            JsonObject panels = PanelStyles.get().snapshot(false);
            boolean any = false;
            for (var e : panels.entrySet()) {
                if (e.getKey().endsWith(".own") && e.getValue().getAsBoolean()) any = true;
            }
            if (!any || values == null) return;
            for (var e : panels.entrySet()) values.add(e.getKey(), e.getValue());
            cir.setReturnValue(root.toString());
        } catch (RuntimeException ignored) {
        }
    }

    @Inject(method = "backgroundsDir", at = @At("RETURN"), remap = false)
    private static void caesar$seed(CallbackInfoReturnable<Path> cir) {
        BuiltinBackgrounds.seed(cir.getReturnValue());
    }
}
