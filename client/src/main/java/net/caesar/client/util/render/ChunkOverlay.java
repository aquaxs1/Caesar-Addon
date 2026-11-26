/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.util.render;

import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.List;
import net.caesar.client.util.perf.MobilePerformance;
import net.caesar.client.util.render.ChunkTileGeometry;
import net.caesar.client.util.render.FoglessLines;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_12175;
import net.minecraft.class_12177;
import net.minecraft.class_12180;
import net.minecraft.class_1923;
import net.minecraft.class_243;
import net.minecraft.class_9848;

@Environment(value=EnvType.CLIENT)
public final class ChunkOverlay {
    public static final double MARKER_Y = 63.0;
    private static final float EDGE_SHADE = 0.77f;
    private static final float LINE_WIDTH = 1.5f;
    private static final double CORNER_RADIUS = 2.0;
    private static final int ARC_SEGMENTS = 4;
    private static final float GROW_SECONDS = 0.3f;
    private static final float SHRINK_SECONDS = 0.25f;
    private static final float SETTLE_SECONDS = 0.25f;
    private static final float MAX_WAIT_SECONDS = 1.0f;
    private static final float RESET_GAP_SECONDS = 0.5f;
    private final Long2FloatOpenHashMap shown = new Long2FloatOpenHashMap();
    private final LongOpenHashSet pending = new LongOpenHashSet();
    private final LongOpenHashSet done = new LongOpenHashSet();
    private final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
    private final LongArrayList group = new LongArrayList();
    private final ChunkTileGeometry.Cache mobileTiles = new ChunkTileGeometry.Cache();
    private long lastNanos;
    private long pendingSince;
    private long lastAdded;

    public void draw(LongSet chunks, int fill, float partialTick) {
        boolean mobile = MobilePerformance.active();
        if (mobile) {
            this.mobileTiles.beginFrame();
        } else {
            this.mobileTiles.clear();
        }
        long now = System.nanoTime();
        float dt = this.lastNanos == 0L ? 0.0f : (float)(now - this.lastNanos) / 1.0E9f;
        this.lastNanos = now;
        if (dt > 0.5f) {
            this.shown.clear();
            this.pending.clear();
            this.mobileTiles.clear();
        }
        this.collect(chunks, now);
        this.step(chunks, dt);
        if (this.shown.isEmpty()) {
            this.mobileTiles.clear();
            return;
        }
        int edge = class_9848.method_61330(Math.min(255, class_9848.method_61320(fill) * 3 / 2), class_9848.method_61321(fill, 0.77f));
        FoglessLines lines = FoglessLines.forFrame(partialTick);
        this.done.clear();
        LongIterator keys = this.shown.keySet().iterator();
        while (keys.hasNext()) {
            long start = keys.nextLong();
            if (!this.done.add(start)) continue;
            this.drawGroup(lines, chunks, start, fill, edge);
        }
    }

    private void collect(LongSet chunks, long now) {
        LongIterator keys = chunks.iterator();
        while (keys.hasNext()) {
            long key = keys.nextLong();
            if (this.shown.containsKey(key) || this.pending.contains(key)) continue;
            if (this.pending.isEmpty()) {
                this.pendingSince = now;
            }
            this.pending.add(key);
            this.lastAdded = now;
        }
        keys = this.pending.iterator();
        while (keys.hasNext()) {
            if (chunks.contains(keys.nextLong())) continue;
            keys.remove();
        }
        if (this.pending.isEmpty()) {
            return;
        }
        if ((float)(now - this.lastAdded) / 1.0E9f < 0.25f && (float)(now - this.pendingSince) / 1.0E9f < 1.0f) {
            return;
        }
        keys = this.pending.iterator();
        while (keys.hasNext()) {
            this.shown.put(keys.nextLong(), 0.0f);
        }
        this.pending.clear();
    }

    private void step(LongSet chunks, float dt) {
        ObjectIterator<Long2FloatMap.Entry> entries = this.shown.long2FloatEntrySet().fastIterator();
        while (entries.hasNext()) {
            Long2FloatMap.Entry entry = (Long2FloatMap.Entry)entries.next();
            if (chunks.contains(entry.getLongKey())) {
                entry.setValue(Math.min(1.0f, entry.getFloatValue() + dt / 0.3f));
                continue;
            }
            float left = entry.getFloatValue() - dt / 0.25f;
            if (left <= 0.0f) {
                entries.remove();
                continue;
            }
            entry.setValue(left);
        }
    }

    private void drawGroup(FoglessLines lines, LongSet chunks, long start, int fill, int edge) {
        float progress = this.shown.get(start);
        boolean present = chunks.contains(start);
        this.group.clear();
        this.queue.enqueue(start);
        double sumX = 0.0;
        double sumZ = 0.0;
        while (!this.queue.isEmpty()) {
            long key = this.queue.dequeueLong();
            this.group.add(key);
            int cx = class_1923.method_8325(key);
            int cz = class_1923.method_8332(key);
            sumX += (double)(cx << 4) + 8.0;
            sumZ += (double)(cz << 4) + 8.0;
            this.visit(chunks, class_1923.method_8331(cx, cz - 1), progress, present);
            this.visit(chunks, class_1923.method_8331(cx, cz + 1), progress, present);
            this.visit(chunks, class_1923.method_8331(cx - 1, cz), progress, present);
            this.visit(chunks, class_1923.method_8331(cx + 1, cz), progress, present);
        }
        float size = ChunkOverlay.easeOut(progress);
        if (size <= 0.001f) {
            return;
        }
        double mx = sumX / (double)this.group.size();
        double mz = sumZ / (double)this.group.size();
        int groupFill = size >= 1.0f ? fill : ChunkOverlay.fade(fill, size);
        int groupEdge = size >= 1.0f ? edge : ChunkOverlay.fade(edge, size);
        for (int i = 0; i < this.group.size(); ++i) {
            boolean east;
            long key = this.group.getLong(i);
            int cx = class_1923.method_8325(key);
            int cz = class_1923.method_8332(key);
            double x0 = mx + ((double)(cx << 4) - mx) * (double)size;
            double z0 = mz + ((double)(cz << 4) - mz) * (double)size;
            double x1 = x0 + 16.0 * (double)size;
            double z1 = z0 + 16.0 * (double)size;
            boolean north = !this.joined(chunks, class_1923.method_8331(cx, cz - 1), progress, present);
            boolean south = !this.joined(chunks, class_1923.method_8331(cx, cz + 1), progress, present);
            boolean west = !this.joined(chunks, class_1923.method_8331(cx - 1, cz), progress, present);
            boolean bl = east = !this.joined(chunks, class_1923.method_8331(cx + 1, cz), progress, present);
            if (MobilePerformance.active() && size >= 1.0f) {
                int edgeIndex;
                int mask = (north ? 1 : 0) | (south ? 2 : 0) | (west ? 4 : 0) | (east ? 8 : 0);
                ChunkTileGeometry geometry = this.mobileTiles.get(key, x0, z0, x1, z1, 2.0 * (double)size, mask);
                for (edgeIndex = 0; edgeIndex < geometry.curves.length; edgeIndex += 2) {
                    lines.line(geometry.curves[edgeIndex], geometry.curves[edgeIndex + 1], groupEdge, 1.5f);
                }
                class_12180.method_75553(new Plane(geometry.outline, groupFill)).method_75533();
                for (edgeIndex = 0; edgeIndex < geometry.edges.length; edgeIndex += 2) {
                    lines.line(geometry.edges[edgeIndex], geometry.edges[edgeIndex + 1], groupEdge, 1.5f);
                }
                continue;
            }
            ChunkOverlay.tile(lines, x0, z0, x1, z1, 2.0 * (double)size, north, south, west, east, groupFill, groupEdge);
        }
    }

    private void visit(LongSet chunks, long key, float progress, boolean present) {
        if (this.joined(chunks, key, progress, present) && this.done.add(key)) {
            this.queue.enqueue(key);
        }
    }

    private boolean joined(LongSet chunks, long key, float progress, boolean present) {
        return this.shown.containsKey(key) && this.shown.get(key) == progress && chunks.contains(key) == present;
    }

    private static void tile(FoglessLines lines, double x0, double z0, double x1, double z1, double radius, boolean north, boolean south, boolean west, boolean east, int fill, int edge) {
        double nw = north && west ? radius : 0.0;
        double ne = north && east ? radius : 0.0;
        double se = south && east ? radius : 0.0;
        double sw = south && west ? radius : 0.0;
        ArrayList<class_243> outline = new ArrayList<class_243>(20);
        ChunkOverlay.corner(outline, lines, x0 + nw, z0 + nw, nw, 180.0, edge);
        ChunkOverlay.corner(outline, lines, x1 - ne, z0 + ne, ne, 270.0, edge);
        ChunkOverlay.corner(outline, lines, x1 - se, z1 - se, se, 0.0, edge);
        ChunkOverlay.corner(outline, lines, x0 + sw, z1 - sw, sw, 90.0, edge);
        class_12180.method_75553(new Plane(outline.toArray(new class_243[0]), fill)).method_75533();
        if (north) {
            ChunkOverlay.edge(lines, x0 + nw, z0, x1 - ne, z0, edge);
        }
        if (south) {
            ChunkOverlay.edge(lines, x0 + sw, z1, x1 - se, z1, edge);
        }
        if (west) {
            ChunkOverlay.edge(lines, x0, z0 + nw, x0, z1 - sw, edge);
        }
        if (east) {
            ChunkOverlay.edge(lines, x1, z0 + ne, x1, z1 - se, edge);
        }
    }

    private static void corner(List<class_243> outline, FoglessLines lines, double cx, double cz, double radius, double startDegrees, int edge) {
        if (radius <= 0.0) {
            outline.add(new class_243(cx, 63.0, cz));
            return;
        }
        class_243 previous = null;
        for (int i = 0; i <= 4; ++i) {
            double angle = Math.toRadians(startDegrees + 90.0 * (double)i / 4.0);
            class_243 point = new class_243(cx + Math.cos(angle) * radius, 63.0, cz + Math.sin(angle) * radius);
            outline.add(point);
            if (previous != null) {
                lines.line(previous, point, edge, 1.5f);
            }
            previous = point;
        }
    }

    private static float easeOut(float t) {
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv;
    }

    private static int fade(int color, float amount) {
        return class_9848.method_61330(Math.round((float)class_9848.method_61320(color) * amount), color);
    }

    private static void edge(FoglessLines lines, double ax, double az, double bx, double bz, int color) {
        lines.line(new class_243(ax, 63.0, az), new class_243(bx, 63.0, bz), color, 1.5f);
    }

    @Environment(value=EnvType.CLIENT)
    private record Plane(class_243[] outline, int color) implements class_12175
    {
        @Override
        public void method_75531(class_12177 primitives, float alpha) {
            primitives.method_75478(this.outline, ChunkOverlay.fade(this.color, alpha));
        }
    }
}
