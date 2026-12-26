package net.caesar.addon.advanced.mixin;

import java.util.Arrays;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * How MCEF starts Chromium. It switches off the wall between sites ("--disable-web-security"), with which any page could
 * read the mails or messages of a site you are signed in to; the wall stays up here. And it gives the browser a name no
 * site knows, so that many refuse it; now Chromium says what it is.
 */
@Pseudo
@Mixin(targets = "net.dimaskama.mcef.impl.MCEFApiImpl", remap = false)
public abstract class BrowserStartMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lme/friwi/jcefmaven/CefAppBuilder;addJcefArgs([Ljava/lang/String;)V"), require = 0)
    private String[] caesar$keepWalls(String[] args) {
        return Arrays.stream(args).filter(a -> !a.contains("disable-web-security")).toArray(String[]::new);
    }

    @Redirect(method = "<init>", at = @At(value = "FIELD", target = "Lorg/cef/CefSettings;user_agent_product:Ljava/lang/String;", opcode = 181 /* PUTFIELD */), require = 0)
    private void caesar$name(org.cef.CefSettings settings, String name) {
    }

    /** Two games with one folder must not share Chromium's data. */
    @Redirect(method = "<init>", at = @At(value = "FIELD", target = "Lorg/cef/CefSettings;root_cache_path:Ljava/lang/String;", opcode = 181 /* PUTFIELD */), require = 0)
    private void caesar$data(org.cef.CefSettings settings, String path) {
        settings.root_cache_path = net.caesar.addon.advanced.modules.BrowserModule.dataFolder(path);
    }
}
