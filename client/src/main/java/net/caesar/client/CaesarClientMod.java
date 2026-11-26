/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client;

import net.caesar.client.addon.AddonManager;
import net.caesar.client.config.HudTheme;
import net.caesar.client.config.ModuleConfigStore;
import net.caesar.client.config.ProfileAutoLoad;
import net.caesar.client.config.ThemeStore;
import net.caesar.client.esp.ChunkScanner;
import net.caesar.client.event.impl.PacketAppliedEvent;
import net.caesar.client.event.impl.PacketReceiveNettyEvent;
import net.caesar.client.event.impl.Render2DEvent;
import net.caesar.client.event.impl.TickEvent;
import net.caesar.client.gui.hud.HudLayoutStore;
import net.caesar.client.gui.hud.HudRenderer;
import net.caesar.client.gui.hud.StaffGhost;
import net.caesar.client.gui.hud.ToggleToasts;
import net.caesar.client.gui.screen.BorderlessFullscreen;
import net.caesar.client.gui.screen.ImGuiScreen;
import net.caesar.client.gui.screen.LoadingScreens;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.input.CaesarKeyPolling;
import net.caesar.client.input.ModuleKeybinds;
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.impl.misc.noinvleak.StreamOverlay;
import net.caesar.client.util.combat.CombatTarget;
import net.caesar.client.util.netherite.NetheriteChunkTracker;
import net.caesar.client.util.playerbypass.PlayerBypassLightTracker;
import net.caesar.client.util.playerbypass.ProtectedChunkStore;
import net.caesar.client.util.world.BlockEntityLeakTracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.class_11908;
import net.minecraft.class_2960;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_3414;
import net.minecraft.class_3675;
import net.minecraft.class_437;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public final class CaesarClientMod
implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
    public static final class_2960 SPAWNER_NOTIFY_SOUND_ID = class_2960.method_60655("caesar", "spawner_notify");
    public static final class_3414 SPAWNER_NOTIFY_SOUND = class_3414.method_47908(SPAWNER_NOTIFY_SOUND_ID);
    public static final class_304.class_11900 KEY_CATEGORY = class_304.class_11900.method_74698(class_2960.method_60655("caesar", "controls"));
    private static class_304 openGuiKey;
    private final ModuleKeybinds keybinds = new ModuleKeybinds();
    private static final Object LEAK_TRACKER_OWNER;
    private static final Object PLAYER_BYPASS_TRACKER_OWNER;
    private static final Object NETHERITE_TRACKER_OWNER;

    @Override
    public void onInitializeClient() {
        LOGGER.info("[Caesar] Initialising");
        AddonManager.init();
        ImGuiManager.getInstance().setHudRenderer(HudRenderer.getInstance()::render, HudRenderer.getInstance()::hasWork);
        ImGuiManager.getInstance().setStreamRenderer(StreamOverlay::drawFakes, StreamOverlay::hasFakes);
        ImGuiManager.getInstance().setToastRenderer(ToggleToasts::render, ToggleToasts::hasWork);
        ImGuiManager.getInstance().setOverlayRenderer(LoadingScreens::render, LoadingScreens::hasWork);
        ImGuiManager.getInstance().setAlertRenderer(StaffGhost::render, StaffGhost::hasWork);
        Render2DEvent.TYPE.listen(StaffGhost.class, StaffGhost::renderNote);
        ChunkScanner.init();
        PacketReceiveNettyEvent.TYPE.listen(LEAK_TRACKER_OWNER, event -> BlockEntityLeakTracker.ingest(event.packet));
        PacketAppliedEvent.TYPE.listen(PLAYER_BYPASS_TRACKER_OWNER, event -> PlayerBypassLightTracker.onPacketApplied(event.packet));
        TickEvent.TYPE.listen(PLAYER_BYPASS_TRACKER_OWNER, event -> PlayerBypassLightTracker.onTick());
        TickEvent.TYPE.listen(BorderlessFullscreen.class, event -> BorderlessFullscreen.tick());
        CombatTarget.install();
        PacketAppliedEvent.TYPE.listen(NETHERITE_TRACKER_OWNER, event -> NetheriteChunkTracker.onPacketApplied(event.packet));
        ToggleToasts.install();
        ProfileAutoLoad.install();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            HudLayoutStore.getInstance().save();
            ModuleConfigStore.getInstance().save();
            ThemeStore.get().save();
            HudTheme.get().save();
            ProtectedChunkStore.get().flushAndWait();
            StreamOverlay.stop();
        });
        openGuiKey = KeyBindingHelper.registerKeyBinding(new class_304("key.caesar.open_gui", class_3675.class_307.field_1668, 344, KEY_CATEGORY));
        ModuleConfigStore.getInstance().load();
        AddonManager.configLoaded();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ModuleConfigStore.getInstance().applyPendingEnabled();
            while (openGuiKey.method_1436()) {
                if (client.field_1755 instanceof ImGuiScreen) {
                    client.method_1507(null);
                    continue;
                }
                client.method_1507(new ImGuiScreen());
            }
            this.keybinds.update(ModuleRegistry.all(), CaesarClientMod::isBoundKeyDown, client.field_1755 == null && client.method_1569() && client.field_1724 != null);
            ModuleConfigStore.getInstance().tickAutosave();
        });
    }

    public static boolean isGuiKey(long window, class_11908 event) {
        return openGuiKey != null && window == class_310.method_1551().method_22683().method_4490() && openGuiKey.method_1417(event);
    }

    public static boolean toggleGuiFromKey() {
        ImGuiScreen gui;
        class_310 client = class_310.method_1551();
        if (client.field_1755 == null) {
            client.method_1507(new ImGuiScreen());
            return true;
        }
        class_437 class_4372 = client.field_1755;
        if (class_4372 instanceof ImGuiScreen && !(gui = (ImGuiScreen)class_4372).capturesKeys()) {
            client.method_1507(null);
        }
        return false;
    }

    public static void dropGuiClicks() {
        while (openGuiKey.method_1436()) {
        }
    }

    private static boolean isBoundKeyDown(int key) {
        class_310 client = class_310.method_1551();
        return key >= 1000 ? GLFW.glfwGetMouseButton(client.method_22683().method_4490(), key - 1000) == 1 : CaesarKeyPolling.isKeyDown(client.method_22683(), key);
    }

    static {
        LEAK_TRACKER_OWNER = new Object();
        PLAYER_BYPASS_TRACKER_OWNER = new Object();
        NETHERITE_TRACKER_OWNER = new Object();
    }
}
