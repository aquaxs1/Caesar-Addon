package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.Iterator;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.anubis.client.util.WorldQuads;
import net.minecraft.class_1747;
import net.minecraft.class_1799;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_3965;
import net.minecraft.class_638;
import net.minecraft.class_746;

/**
 * Jelly Blocks: blocks you place grow into place with a jelly wobble. Only a visual effect, nothing is sent.
 * Ported from the Jelly Blocks module of SoberClient by Violet (GPL-3.0).
 */
public final class JellyBlocksModule extends ClientModule {
    private static final int MAX_POPS = 24;

    private final NumberSetting duration = this.addSetting("duration", new NumberSetting("Duration (ms)", 380.0f, 150.0f, 900.0f).step(10.0f));
    private final NumberSetting bounce = this.addSetting("bounce", new NumberSetting("Bounce", 60.0f, 0.0f, 100.0f).step(1.0f));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFFFFFFFF));

    private final ArrayDeque<Pop> pops = new ArrayDeque<>();
    private class_2338 candidate;
    private class_2680 candidateState;

    public JellyBlocksModule() {
        super("jelly-blocks", "Jelly Blocks", "Blocks you place grow into place with a jelly wobble. Only a visual effect.", ModuleCategory.VISUALS);
    }

    @Override
    protected void onDisable() {
        this.pops.clear();
        this.candidate = null;
        this.candidateState = null;
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        this.watchPlacement();
        if (this.pops.isEmpty()) {
            return;
        }
        long now = System.nanoTime();
        double length = Math.max(50.0f, this.duration.get()) * 1_000_000.0;
        double amount = Math.max(0.0f, Math.min(100.0f, this.bounce.get())) / 100.0;
        int rgb = this.color.rgb();
        WorldQuads quads = WorldQuads.layer(false);
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        Iterator<Pop> it = this.pops.iterator();
        while (it.hasNext()) {
            Pop pop = it.next();
            double t = (now - pop.start) / length;
            if (t >= 1.0) {
                it.remove();
                continue;
            }
            double damp = Math.exp(-6.0 * t);
            double grow = 1.0 - 0.68 * damp * Math.cos(9.0 * t);
            double squish = amount * damp * Math.sin(9.0 * t);
            double height = grow * (1.0 + 0.24 * squish);
            double width = grow * (1.0 - 0.12 * squish);
            double cx = pop.x + 0.5, cz = pop.z + 0.5, y = pop.y;
            double fade = Math.pow(1.0 - t, 0.8);
            int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, b = rgb & 0xFF;
            int fill = (int) (110.0 * fade) << 24 | rgb & 0xFFFFFF;
            int edge = (int) (230.0 * fade) << 24 | Math.min(255, r + 60) << 16 | Math.min(255, g + 60) << 8 | Math.min(255, b + 60);
            Shapes.box(quads, cx, y + height / 2.0, cz, width / 2.0, height / 2.0, width / 2.0, 0.0f, fill);
            lines.box(new class_238(cx - width / 2.0, y, cz - width / 2.0, cx + width / 2.0, y + height, cz + width / 2.0), edge, 1.5f);
        }
    }

    private void watchPlacement() {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        class_746 player = mc.field_1724;
        if (level == null || player == null) {
            this.candidate = null;
            this.candidateState = null;
            return;
        }
        if (this.candidate != null && this.candidateState != null) {
            class_2680 now = level.method_8320(this.candidate);
            if (now != null && now != this.candidateState && !now.method_26215()
                && (this.candidateState.method_26215() || this.candidateState.method_45474()) && holding(player, now.method_26204())) {
                if (this.pops.size() >= MAX_POPS) {
                    this.pops.pollFirst();
                }
                this.pops.addLast(new Pop(this.candidate.method_10263(), this.candidate.method_10264(), this.candidate.method_10260(), System.nanoTime()));
            }
        }
        this.candidate = null;
        this.candidateState = null;
        class_239 hit = mc.field_1765;
        if (hit instanceof class_3965 blockHit && hit.method_17783() == class_239.class_240.field_1332) {
            class_2338 pos = blockHit.method_17777();
            class_2680 state = level.method_8320(pos);
            class_2338 target = state != null && state.method_45474() ? pos : pos.method_10093(blockHit.method_17780());
            this.candidate = target;
            this.candidateState = level.method_8320(target);
        }
    }

    private static boolean holding(class_746 player, class_2248 block) {
        return holds(player.method_6047(), block) || holds(player.method_6079(), block);
    }

    private static boolean holds(class_1799 stack, class_2248 block) {
        return stack != null && stack.method_7909() instanceof class_1747 item && item.method_7711() == block;
    }

    private record Pop(int x, int y, int z, long start) {
    }
}
