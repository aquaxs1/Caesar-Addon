package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.anubis.client.event.impl.TickEvent;
import net.caesar.addon.advanced.mixin.BlockDisplayInvoker;
import net.caesar.addon.advanced.mixin.DisplayInvoker;
import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1944;
import net.minecraft.class_4590;
import net.minecraft.class_8104;
import net.minecraft.class_8113;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1747;
import net.minecraft.class_1799;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_239;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_3965;
import net.minecraft.class_638;
import net.minecraft.class_746;

/**
 * Jelly Blocks: a block you place wobbles into place like jelly, the whole block with its own texture. While it wobbles,
 * the real block is left out of the chunk mesh (JellyHideMixin) and a client-side block display plays the animation.
 * Only a visual effect, nothing is sent. Idea from the Jelly Blocks module of SoberClient by Violet (GPL-3.0).
 */
public final class JellyBlocksModule extends ClientModule {
    private static final int MAX_POPS = 24;
    private static final Set<Long> HIDDEN = ConcurrentHashMap.newKeySet();
    private static int nextId = -1_900_000_000;

    private final NumberSetting duration = this.addSetting("duration", new NumberSetting("Duration (ms)", 450.0f, 150.0f, 900.0f).step(10.0f));
    private final NumberSetting bounce = this.addSetting("bounce", new NumberSetting("Bounce", 60.0f, 0.0f, 100.0f).step(1.0f));

    private final ArrayDeque<Pop> pops = new ArrayDeque<>();
    private class_2338 candidate;
    private class_2680 candidateState;

    public JellyBlocksModule() {
        super("jelly-blocks", "Jelly Blocks", "Blocks you place wobble into place like jelly, the whole block. Only a visual effect.", ModuleCategory.VISUALS);
    }

    /** True while the block at pos is animating (read by the chunk builder threads). */
    public static boolean hidden(class_2338 pos) {
        return !HIDDEN.isEmpty() && HIDDEN.contains(pos.method_10063());
    }

    @Override
    protected void onDisable() {
        for (Pop pop : this.pops) {
            this.finish(pop);
        }
        this.pops.clear();
        this.candidate = null;
        this.candidateState = null;
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        this.watchPlacement();
    }

    @EventHandler
    public void onTick(TickEvent event) {
        class_638 level = class_310.method_1551().field_1687;
        if (level == null) {
            this.pops.clear();
            HIDDEN.clear();
            return;
        }
        long now = System.nanoTime();
        double length = Math.max(50.0f, this.duration.get()) * 1_000_000.0;
        Iterator<Pop> it = this.pops.iterator();
        while (it.hasNext()) {
            Pop pop = it.next();
            if (pop.entity == null || pop.entity.method_73183() != level) {
                this.finish(pop);
                it.remove();
                continue;
            }
            // aim at where the wobble will be at the next tick; the display interpolates over the tick
            double t = (now + 50_000_000L - pop.start) / length;
            if (t >= 1.0) {
                if (!pop.released) {
                    pop.released = true;
                    this.transform(pop, 1.0);
                    HIDDEN.remove(pop.pos.method_10063());
                    rerender(pop.pos);
                }
                if (++pop.afterTicks > 3) {
                    this.finish(pop);
                    it.remove();
                }
                continue;
            }
            this.transform(pop, t);
        }
    }

    private void transform(Pop pop, double t) {
        double amount = Math.max(0.0f, Math.min(100.0f, this.bounce.get())) / 100.0;
        double width = 1.0, height = 1.0;
        if (t < 1.0) {
            double damp = Math.exp(-5.0 * t);
            double grow = 1.0 - 0.55 * damp * Math.cos(10.0 * t);
            double squish = amount * damp * Math.sin(10.0 * t);
            height = grow * (1.0 + 0.28 * squish);
            width = grow * (1.0 - 0.16 * squish);
        }
        DisplayInvoker d = (DisplayInvoker) pop.entity;
        // a changed start value makes the display lerp from where it is now over one tick
        d.caesar$setStartInterpolation(1);
        d.caesar$setStartInterpolation(0);
        d.caesar$setTransformation(new class_4590(new Vector3f((float) (1.0 - width) / 2.0f, 0.0f, (float) (1.0 - width) / 2.0f), new Quaternionf(),
            new Vector3f((float) width, (float) height, (float) width), new Quaternionf()));
    }

    private void start(class_2338 pos, class_2680 state) {
        class_638 level = class_310.method_1551().field_1687;
        if (level == null) {
            return;
        }
        if (this.pops.size() >= MAX_POPS) {
            Pop old = this.pops.pollFirst();
            if (old != null) {
                this.finish(old);
            }
        }
        class_8113.class_8115 e = new class_8113.class_8115(class_1299.field_42460, level);
        e.method_5838(nextId++);
        e.method_5814(pos.method_10263(), pos.method_10264(), pos.method_10260());
        ((BlockDisplayInvoker) e).caesar$setBlockState(state);
        class_2338 light = pos.method_10084();
        ((DisplayInvoker) e).caesar$setBrightness(new class_8104(level.method_8314(class_1944.field_9282, light), level.method_8314(class_1944.field_9284, light)));
        ((DisplayInvoker) e).caesar$setInterpolationDuration(1);
        Pop pop = new Pop(pos.method_10062(), System.nanoTime(), e);
        this.transform(pop, 0.0);
        level.method_53875(e);
        this.pops.addLast(pop);
        HIDDEN.add(pos.method_10063());
        rerender(pos);
    }

    private void finish(Pop pop) {
        if (HIDDEN.remove(pop.pos.method_10063())) {
            rerender(pop.pos);
        }
        class_638 level = class_310.method_1551().field_1687;
        if (pop.entity != null && level != null && pop.entity.method_73183() == level) {
            level.method_2945(pop.entity.method_5628(), class_1297.class_5529.field_26999);
        }
    }

    private static void rerender(class_2338 pos) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1769 != null) {
            int x = pos.method_10263(), y = pos.method_10264(), z = pos.method_10260();
            mc.field_1769.method_18146(x, y, z, x, y, z);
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
                this.start(this.candidate, now);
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

    private static final class Pop {
        final class_2338 pos;
        final long start;
        final class_8113.class_8115 entity;
        boolean released;
        int afterTicks;

        Pop(class_2338 pos, long start, class_8113.class_8115 entity) {
            this.pos = pos;
            this.start = start;
            this.entity = entity;
        }
    }
}
