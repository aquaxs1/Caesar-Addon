/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.addon;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.caesar.client.addon.CaesarAddon;
import net.caesar.client.config.ModuleConfigStore;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleRegistry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public final class AddonManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
    public static final String ENTRYPOINT = "caesar";
    private static final String CLIENT_PACKAGE = "net.caesar.client";
    private static List<CaesarAddon> addons;
    private static boolean configLoaded;

    private AddonManager() {
    }

    public static List<CaesarAddon> addons() {
        List<CaesarAddon> loaded = addons;
        return loaded != null ? loaded : List.of();
    }

    public static void init() {
        if (addons != null) {
            return;
        }
        List<CaesarAddon> loaded = AddonManager.create();
        loaded.removeIf(addon -> !AddonManager.run(addon, "register its categories", CaesarAddon::onRegisterCategories));
        loaded.removeIf(addon -> {
            if (AddonManager.run(addon, "initialise", CaesarAddon::onInitialize)) {
                return false;
            }
            AddonManager.removeModules(addon);
            return true;
        });
        for (CaesarAddon addon2 : loaded) {
            LOGGER.info("[Caesar] Loaded addon {} v{} by {}", addon2.name(), addon2.version(), addon2.authors().isEmpty() ? "unknown" : String.join((CharSequence)", ", addon2.authors()));
        }
        addons = List.copyOf(loaded);
    }

    public static void configLoaded() {
        if (addons == null || configLoaded) {
            return;
        }
        configLoaded = true;
        ArrayList<CaesarAddon> loaded = new ArrayList<CaesarAddon>(addons);
        loaded.removeIf(addon -> {
            if (AddonManager.run(addon, "start", CaesarAddon::onConfigLoaded)) {
                return false;
            }
            AddonManager.removeModules(addon);
            return true;
        });
        addons = List.copyOf(loaded);
    }

    private static List<CaesarAddon> create() {
        List<EntrypointContainer<CaesarAddon>> containers;
        ArrayList<CaesarAddon> created = new ArrayList<CaesarAddon>();
        try {
            containers = FabricLoader.getInstance().getEntrypointContainers(ENTRYPOINT, CaesarAddon.class);
        }
        catch (LinkageError | RuntimeException e) {
            LOGGER.error("[Caesar] Could not list addons; starting without them", e);
            return created;
        }
        for (EntrypointContainer<CaesarAddon> container : containers) {
            String pkg;
            CaesarAddon addon;
            ModMetadata metadata = container.getProvider().getMetadata();
            try {
                addon = container.getEntrypoint();
                pkg = addon.getPackage();
            }
            catch (LinkageError | RuntimeException e) {
                LOGGER.error("[Caesar] Addon {} ({}) could not be created and is skipped", metadata.getName(), metadata.getId(), e);
                continue;
            }
            addon.bind(metadata);
            String problem = AddonManager.packageProblem(addon, pkg, created);
            if (problem != null) {
                LOGGER.error("[Caesar] Addon {} is skipped: {}", (Object)addon.name(), (Object)problem);
                continue;
            }
            addon.packageName = pkg;
            created.add(addon);
        }
        return created;
    }

    private static String packageProblem(CaesarAddon addon, String pkg, List<CaesarAddon> created) {
        if (pkg == null || !addon.getClass().getName().startsWith(pkg + ".")) {
            return "getPackage() is \"" + pkg + "\", which doesn't hold its class " + addon.getClass().getName();
        }
        if (AddonManager.overlap(pkg, CLIENT_PACKAGE)) {
            return "its package " + pkg + " overlaps Caesar' own (net.caesar.client)";
        }
        for (CaesarAddon other : created) {
            if (!AddonManager.overlap(pkg, other.packageName)) continue;
            return "its package " + pkg + " overlaps " + other.name() + "'s (" + other.packageName + "); an addon made from the template needs its package renamed";
        }
        return null;
    }

    private static boolean overlap(String a, String b) {
        return (a + ".").startsWith(b + ".") || (b + ".").startsWith(a + ".");
    }

    private static boolean run(CaesarAddon addon, String step, Consumer<CaesarAddon> action) {
        try {
            action.accept(addon);
            return true;
        }
        catch (LinkageError | RuntimeException e) {
            LOGGER.error("[Caesar] Addon {} failed to {} and is skipped{}", addon.name(), step, AddonManager.reportHint(addon), e);
            return false;
        }
    }

    private static String reportHint(CaesarAddon addon) {
        try {
            CaesarAddon.GithubRepo repo = addon.getRepo();
            Object where = repo != null ? repo.url() + "/issues" : addon.getWebsite();
            return where != null ? " - report it at " + (String)where : "";
        }
        catch (LinkageError | RuntimeException e) {
            return "";
        }
    }

    private static void removeModules(CaesarAddon addon) {
        String prefix = addon.packageName + ".";
        for (ClientModule module : ModuleRegistry.all()) {
            if (!module.getClass().getName().startsWith(prefix)) continue;
            ModuleConfigStore.getInstance().release(module);
            if (module.isEnabled()) {
                module.setEnabled(false);
            }
            ModuleRegistry.remove(module);
        }
    }
}
