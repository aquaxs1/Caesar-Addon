package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.BlockUpdateEvent;
import net.anubis.client.event.impl.PacketAppliedEvent;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.ChunkOverlay;
import net.anubis.client.util.LevelUtil;
import net.minecraft.class_1923;
import net.minecraft.class_2672;
import net.minecraft.class_2818;
import net.minecraft.class_310;
import net.minecraft.class_3610;
import net.minecraft.class_638;

/**
 * Tells freshly generated chunks from chunks that existed before. A chunk the server has just generated still has
 * water and lava settling, so within seconds of the chunk arriving the server sends updates for flowing fluid in it.
 * A chunk that has existed for a while has settled fluids and sends none. Chunks with fluid that stayed quiet inside
 * the simulation distance are therefore "old": somebody was here before (or the map was pre-generated).
 */
public final class NewChunksModule extends ClientModule {
    private static final int MAX_CHUNKS = 6000;

    private final NumberSetting window = this.addSetting("window", new NumberSetting("Detection Window (s)", 8.0f, 2.0f, 30.0f).step(1.0f));
    private final NumberSetting ignoreNear = this.addSetting("ignore-near", new NumberSetting("Ignore Near Me", 6.0f, 0.0f, 16.0f).step(1.0f));
    private final BooleanSetting showNew = this.addSetting("show-new", new BooleanSetting("Show New", true));
    private final ColorSetting newColor = this.addSetting("new-color", new ColorSetting("New Color", 0x55E05050));
    private final BooleanSetting showOld = this.addSetting("show-old", new BooleanSetting("Show Old", true));
    private final ColorSetting oldColor = this.addSetting("old-color", new ColorSetting("Old Color", 0x3555D27A));

    private final Long2IntOpenHashMap loadedAt = new Long2IntOpenHashMap();
    private final LongOpenHashSet fresh = new LongOpenHashSet();
    private final LongOpenHashSet old = new LongOpenHashSet();
    private final LongOpenHashSet judged = new LongOpenHashSet();
    private final LongOpenHashSet shownNew = new LongOpenHashSet();
    private final LongOpenHashSet shownOld = new LongOpenHashSet();
    private final ChunkOverlay newOverlay = new ChunkOverlay();
    private final ChunkOverlay oldOverlay = new ChunkOverlay();
    private class_638 trackedLevel;
    private int ticks;

    public NewChunksModule() {
        super("new-chunks", "New Chunks", "Marks chunks the server just generated (red) and chunks that already existed (green), from flowing fluid updates.", ModuleCategory.BASE_RAID);
        this.newColor.visibleWhen(this.showNew::get);
        this.oldColor.visibleWhen(this.showOld::get);
        this.addSetting("clear", new ActionSetting("Clear", this::reset));
    }

    @Override
    protected void onEnable() {
        this.reset();
    }

    @Override
    protected void onDisable() {
        this.reset();
    }

    private void reset() {
        this.loadedAt.clear();
        this.fresh.clear();
        this.old.clear();
        this.judged.clear();
        this.shownNew.clear();
        this.shownOld.clear();
        this.trackedLevel = null;
    }

    @EventHandler
    public void onPacketApplied(PacketAppliedEvent event) {
        if (event.packet instanceof class_2672 p) {
            long key = class_1923.method_8331(p.method_11523(), p.method_11524());
            this.loadedAt.put(key, this.ticks);
            this.judged.remove(key);
        }
    }

    @EventHandler
    public void onBlockUpdate(BlockUpdateEvent event) {
        if (event.pos == null || event.newState == null) {
            return;
        }
        class_3610 fluid = event.newState.method_26227();
        if (fluid.method_15769() || fluid.method_15771()) {
            return;
        }
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null) {
            return;
        }
        double dx = event.pos.method_10263() + 0.5 - mc.field_1724.method_23317();
        double dy = event.pos.method_10264() + 0.5 - mc.field_1724.method_23318();
        double dz = event.pos.method_10260() + 0.5 - mc.field_1724.method_23321();
        double near = this.ignoreNear.get();
        if (dx * dx + dy * dy + dz * dz < near * near) {
            return; // our own bucket or a block we just broke
        }
        long key = class_1923.method_8331(event.pos.method_10263() >> 4, event.pos.method_10260() >> 4);
        if (!this.loadedAt.containsKey(key) || this.ticks - this.loadedAt.get(key) > this.window.get() * 20.0f) {
            return;
        }
        if (this.fresh.size() < MAX_CHUNKS) {
            this.fresh.add(key);
        }
        this.old.remove(key);
        this.judged.add(key);
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        if (level == null || mc.field_1724 == null) {
            this.reset();
            return;
        }
        if (level != this.trackedLevel) {
            this.reset();
            this.trackedLevel = level;
        }
        this.ticks++;
        if (this.ticks % 10 != 0) {
            return;
        }
        int pcx = mc.field_1724.method_31477() >> 4, pcz = mc.field_1724.method_31479() >> 4;
        int sim = level.method_39024() > 0 ? level.method_39024() : 5;
        int due = Math.round(this.window.get() * 20.0f);
        int budget = 6;
        var it = this.loadedAt.long2IntEntrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            long key = e.getLongKey();
            int cx = class_1923.method_8325(key), cz = class_1923.method_8332(key);
            if (!LevelUtil.isLoaded(level, cx, cz)) {
                it.remove();
                continue;
            }
            if (this.judged.contains(key) || this.ticks - e.getIntValue() < due || budget <= 0) {
                continue;
            }
            // only chunks the server actually ticks can show settling fluid
            if (Math.max(Math.abs(cx - pcx), Math.abs(cz - pcz)) > sim - 1) {
                continue;
            }
            budget--;
            this.judged.add(key);
            if (!this.fresh.contains(key) && hasFluid(level, cx, cz) && this.old.size() < MAX_CHUNKS) {
                this.old.add(key);
            }
        }
        this.shownNew.clear();
        this.shownOld.clear();
        int keep = Math.max(2, mc.field_1690.method_38521()) + 2;
        this.fresh.removeIf(k -> Math.max(Math.abs(class_1923.method_8325(k) - pcx), Math.abs(class_1923.method_8332(k) - pcz)) > keep * 4);
        this.old.removeIf(k -> Math.max(Math.abs(class_1923.method_8325(k) - pcx), Math.abs(class_1923.method_8332(k) - pcz)) > keep * 4);
        for (long k : this.fresh) {
            if (LevelUtil.isLoaded(level, class_1923.method_8325(k), class_1923.method_8332(k))) {
                this.shownNew.add(k);
            }
        }
        for (long k : this.old) {
            if (LevelUtil.isLoaded(level, class_1923.method_8325(k), class_1923.method_8332(k))) {
                this.shownOld.add(k);
            }
        }
    }

    /** A coarse look for any water or lava in the chunk (every 4th column, every 4th block). */
    private static boolean hasFluid(class_638 level, int cx, int cz) {
        class_2818 chunk = level.method_8497(cx, cz);
        if (chunk == null) {
            return false;
        }
        int bottom = level.method_31607();
        int top = Math.min(bottom + level.method_31605(), 200);
        for (int y = Math.max(bottom, -60); y < top; y += 4) {
            for (int x = 1; x < 16; x += 4) {
                for (int z = 1; z < 16; z += 4) {
                    if (!chunk.method_12234(x, y, z).method_15769()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        if (class_310.method_1551().field_1687 == null) {
            return;
        }
        if (this.showOld.get() && !this.shownOld.isEmpty()) {
            this.oldOverlay.draw(this.shownOld, this.oldColor.argb(), event.partialTick);
        }
        if (this.showNew.get() && !this.shownNew.isEmpty()) {
            this.newOverlay.draw(this.shownNew, this.newColor.argb(), event.partialTick);
        }
    }
}
