package net.caesar.addon.advanced.modules;

import com.sun.jna.Platform;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.Setting;
import net.anubis.client.module.setting.StringListSetting;
import net.minecraft.class_310;

/**
 * Performance Mode: one switch (also on the title screen) for the things that save FPS and memory without making the
 * game look worse. Caps the frame rate while the game is in the background or in a menu without a world (frees the
 * GPU and CPU for the rest), turns on Caesar's own client optimizations, and cleans up memory when you leave a world.
 * Turning off the heavy Caesar visuals is optional, because that does change the look.
 */
public final class PerformanceModeModule extends ClientModule {
    private static volatile PerformanceModeModule instance;
    private static final String[] HEAVY = {"3D Character", "Motion Blur", "Jelly Blocks", "Realistic Water", "Custom Sky", "Wings & Crown", "Capes", "Jump Circles"};

    private final NumberSetting backgroundFps = this.addSetting("background-fps", new NumberSetting("Background FPS", 15.0f, 5.0f, 60.0f).step(1.0f));
    private final NumberSetting menuFps = this.addSetting("menu-fps", new NumberSetting("Menu FPS", 60.0f, 30.0f, 240.0f).step(5.0f));
    private final BooleanSetting optimize = this.addSetting("optimize", new BooleanSetting("Client Optimizations", true));
    private final BooleanSetting cleanMemory = this.addSetting("clean-memory", new BooleanSetting("Clean Memory On Leave", true));
    private final BooleanSetting heavyOff = this.addSetting("heavy-off", new BooleanSetting("Turn Off Heavy Visuals", false));
    private final BooleanSetting titleButton = this.addSetting("title-button", new BooleanSetting("Title Screen Button", true));
    private final BooleanSetting borderless = this.addSetting("borderless-fullscreen", new BooleanSetting("Borderless Fullscreen (F11)", true));
    private final StringListSetting paused = this.addSetting("paused-visuals", new StringListSetting("Paused Visuals"));
    private boolean hadWorld;

    public PerformanceModeModule() {
        super("performance-mode", "Performance Mode", "More FPS and less memory without a worse look: lower frame rate in the background and in menus, client optimizations, memory clean-up after leaving a world. Can also turn off the heavy Caesar visuals.", ModuleCategory.CLIENT);
        this.heavyOff.onChange(this::applyHeavy);
        this.optimize.onChange(this::applyOptimize);
        this.paused.visibleWhen(() -> false);
        this.borderless.visibleWhen(Platform::isWindows);
        instance = this;
    }

    public static PerformanceModeModule instance() {
        return instance;
    }

    public static boolean on() {
        PerformanceModeModule m = instance;
        return m != null && m.isEnabled();
    }

    /** "Turn Off Heavy Visuals" is active. */
    public static boolean noVisuals() {
        return on() && instance.heavyOff.get();
    }

    public static boolean showTitleButton() {
        PerformanceModeModule m = instance;
        return m != null && m.titleButton.get();
    }

    /** Full screen as a window without a frame; works whether the module is on or not. */
    public static boolean borderless() {
        PerformanceModeModule m = instance;
        return Platform.isWindows() && (m == null || m.borderless.get());
    }

    @Override
    protected void onEnable() {
        this.applyOptimize();
        this.applyHeavy();
    }

    @Override
    protected void onDisable() {
        this.restoreHeavy();
    }

    /** Called by PerformanceModeMixin with vanilla's frame-rate cap; returns the cap to use. */
    public static int limit(int vanilla) {
        PerformanceModeModule m = instance;
        frame();
        if (m == null || !m.isEnabled()) {
            return vanilla;
        }
        class_310 mc = class_310.method_1551();
        if (!mc.method_1569()) {
            return Math.min(vanilla, Math.round(m.backgroundFps.get()));
        }
        if (mc.field_1687 == null && mc.field_1755 != null) {
            return Math.min(vanilla, Math.round(m.menuFps.get()));
        }
        return vanilla;
    }

    /** Called every frame by the title-screen mixin and on world changes. */
    public static void frame() {
        PerformanceModeModule m = instance;
        if (m == null) {
            return;
        }
        boolean world = class_310.method_1551().field_1687 != null;
        if (m.hadWorld && !world && m.isEnabled() && m.cleanMemory.get()) {
            Thread t = new Thread(System::gc, "Caesar-MemoryCleanup");
            t.setDaemon(true);
            t.start();
        }
        m.hadWorld = world;
    }

    private void applyOptimize() {
        if (!this.isEnabled() || !this.optimize.get()) {
            return;
        }
        for (ClientModule other : ModuleRegistry.all()) {
            if (!"performance".equals(other.id())) {
                continue;
            }
            for (Setting s : other.settings()) {
                if (s instanceof BooleanSetting b && "Optimize Client".equals(s.name())) {
                    b.set(true);
                }
            }
            if (!other.isEnabled()) {
                other.setEnabled(true);
            }
        }
    }

    private void applyHeavy() {
        if (!this.isEnabled()) {
            return;
        }
        if (!this.heavyOff.get()) {
            this.restoreHeavy();
            return;
        }
        for (ClientModule other : ModuleRegistry.all()) {
            for (String name : HEAVY) {
                if (name.equals(other.name()) && other.isEnabled() && !other.isAction()) {
                    other.setEnabled(false);
                    if (!this.paused.get().contains(other.id())) {
                        this.paused.addValue(other.id());
                    }
                }
            }
        }
    }

    private void restoreHeavy() {
        if (this.paused.size() == 0) {
            return;
        }
        for (ClientModule other : ModuleRegistry.all()) {
            if (this.paused.get().contains(other.id()) && !other.isEnabled()) {
                other.setEnabled(true);
            }
        }
        this.paused.clear();
    }
}
