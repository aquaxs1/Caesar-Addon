package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.List;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2586;
import net.minecraft.class_2595;
import net.minecraft.class_2601;
import net.minecraft.class_2609;
import net.minecraft.class_2611;
import net.minecraft.class_2614;
import net.minecraft.class_2627;
import net.minecraft.class_2636;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_310;
import net.minecraft.class_3719;
import net.minecraft.class_638;
import net.minecraft.class_746;
import net.minecraft.class_9199;

/**
 * Anti-ESP Bypass: servers that hide stashes from ESP swap the block the client sees, but the server still has to send
 * the block entity (chest contents, shulker, spawner ...) for that position. This module reads the block entities of
 * the chunks the server already sent you and boxes the ones you pick. "Mismatch" marks block entities whose block
 * does not fit them (what the client shows is not what is really there), which is how a hidden container gives
 * itself away. Nothing is requested from the server and nothing is sent; it only reads what arrived.
 */
public final class AntiEspBypassModule extends ClientModule {
    private final BooleanSetting chests = this.addSetting("chests", new BooleanSetting("Chests And Barrels", true));
    private final BooleanSetting shulkers = this.addSetting("shulkers", new BooleanSetting("Shulkers And Ender Chests", true));
    private final BooleanSetting spawners = this.addSetting("spawners", new BooleanSetting("Spawners And Vaults", true));
    private final BooleanSetting others = this.addSetting("others", new BooleanSetting("Hoppers, Dispensers, Furnaces", false));
    private final BooleanSetting mismatchOnly = this.addSetting("mismatch-only", new BooleanSetting("Only Mismatches (Hidden Blocks)", false));
    private final NumberSetting radius = this.addSetting("radius", new NumberSetting("Scan Radius (chunks)", 8.0f, 2.0f, 24.0f).step(1.0f));
    private final NumberSetting limit = this.addSetting("limit", new NumberSetting("Max Marks", 300.0f, 50.0f, 2000.0f).step(50.0f));
    private final BooleanSetting tracers = this.addSetting("tracers", new BooleanSetting("Tracers To Mismatches", true));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFF40D0FF));
    private final ColorSetting mismatchColor = this.addSetting("mismatch-color", new ColorSetting("Mismatch Color", 0xFFFF4060));

    private record Mark(class_2338 pos, boolean mismatch) {
    }

    private volatile List<Mark> marks = List.of();
    private int ticks;
    private int announced;

    public AntiEspBypassModule() {
        super("anti-esp-bypass", "Anti-ESP Bypass", "Boxes stashes, spawners and hidden containers from the block data the server already sent you.", ModuleCategory.DONUT);
    }

    @Override
    protected void onEnable() {
        this.ticks = 19;
        this.announced = -1;
    }

    @Override
    protected void onDisable() {
        this.marks = List.of();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 p = mc.field_1724;
        class_638 world = mc.field_1687;
        if (p == null || world == null) {
            this.marks = List.of();
            return;
        }
        if (++this.ticks < 20) {
            return;
        }
        this.ticks = 0;
        int r = this.radius.getInt(), max = this.limit.getInt();
        int pcx = (int) Math.floor(p.method_23317()) >> 4, pcz = (int) Math.floor(p.method_23321()) >> 4;
        List<Mark> out = new ArrayList<>();
        for (int cx = pcx - r; cx <= pcx + r && out.size() < max; cx++) {
            for (int cz = pcz - r; cz <= pcz + r && out.size() < max; cz++) {
                class_2818 chunk = world.method_2935().method_12126(cx, cz, false);
                if (chunk == null) {
                    continue;
                }
                for (class_2586 be : new ArrayList<>(chunk.method_12214().values())) {
                    if (out.size() >= max) {
                        break;
                    }
                    class_2338 at = be.method_11016();
                    class_2680 shown = world.method_8320(at);
                    boolean mismatch = !be.method_11017().method_20526(shown);
                    if ((this.mismatchOnly.get() && !mismatch) || (!mismatch && !this.wanted(be))) {
                        continue;
                    }
                    out.add(new Mark(at, mismatch));
                }
            }
        }
        this.marks = out;
        long hidden = out.stream().filter(Mark::mismatch).count();
        if (hidden > 0 && (int) hidden != this.announced) {
            this.announced = (int) hidden;
            ModuleChat.send(this, ModuleChat.body().text("Hidden blocks with a container behind them: ").value(String.valueOf(hidden)));
        }
    }

    private boolean wanted(class_2586 be) {
        if (be instanceof class_2595 || be instanceof class_3719) {
            return this.chests.get();
        }
        if (be instanceof class_2627 || be instanceof class_2611) {
            return this.shulkers.get();
        }
        if (be instanceof class_2636 || be instanceof class_9199) {
            return this.spawners.get();
        }
        if (be instanceof class_2614 || be instanceof class_2601 || be instanceof class_2609) {
            return this.others.get();
        }
        return false;
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        List<Mark> list = this.marks;
        if (list.isEmpty() || class_310.method_1551().field_1724 == null) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        int normal = this.color.argb() | 0xFF000000, hidden = this.mismatchColor.argb() | 0xFF000000;
        class_243 eye = class_310.method_1551().field_1724.method_33571();
        for (Mark m : list) {
            class_2338 b = m.pos();
            lines.box(new class_238(b.method_10263(), b.method_10264(), b.method_10260(), b.method_10263() + 1, b.method_10264() + 1, b.method_10260() + 1), m.mismatch() ? hidden : normal, m.mismatch() ? 2.5f : 1.5f);
            if (m.mismatch() && this.tracers.get()) {
                lines.line(eye.field_1352, eye.field_1351 - 0.2, eye.field_1350, b.method_10263() + 0.5, b.method_10264() + 0.5, b.method_10260() + 0.5, hidden, 1.0f);
            }
        }
    }
}
