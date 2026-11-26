/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.icons;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.caesar.client.gui.clickgui.ThemeImages;
import net.caesar.client.gui.icons.GifDecoder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public final class GifAnimation {
    private static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
    private static final int MAX_SIDE = 1024;
    private static final int MAX_FRAMES = 300;
    private static final long MAX_PIXELS = 0x2000000L;
    private static final int OPTIMIZED_SIDE = 768;
    private static final long OPTIMIZED_PIXELS = 0x800000L;
    private static final int POSTER_SIDE = 256;
    private static final int QUEUE_FRAMES = 8;
    private static final long UPLOAD_BUDGET_NANOS = 2000000L;
    private static long frameUploadNanos;
    private static final ExecutorService POSTERS;
    private final String name;
    private final boolean poster;
    private final boolean optimized;
    private final BlockingQueue<GifDecoder.Frame> queue = new ArrayBlockingQueue<GifDecoder.Frame>(8);
    private final List<ThemeImages.Texture> textures = new ArrayList<ThemeImages.Texture>();
    private final int[] ends;
    private volatile boolean decoded;
    private volatile boolean cancelled;
    private volatile int decodedFramePixels;
    private long startNanos = -1L;

    private GifAnimation(String name, boolean poster, boolean optimized) {
        this.name = name;
        this.poster = poster;
        this.optimized = optimized;
        this.ends = new int[poster ? 1 : 300];
    }

    public static GifAnimation load(Path path, boolean poster, boolean optimized) {
        GifAnimation animation = new GifAnimation(path.getFileName().toString(), poster, optimized);
        if (poster) {
            POSTERS.execute(() -> animation.decode(path));
        } else {
            Thread.ofPlatform().daemon().name("Caesar GIF decoder").start(() -> animation.decode(path));
        }
        return animation;
    }

    public static void beginFrame(boolean optimized) {
        frameUploadNanos = 0L;
    }

    public long estimatedBytes() {
        long bytes = (long)this.queue.size() * (long)this.decodedFramePixels * 4L;
        for (ThemeImages.Texture texture : this.textures) {
            bytes += (long)texture.width() * (long)texture.height() * 16L / 3L;
        }
        return bytes;
    }

    public ThemeImages.Texture current() {
        boolean complete = this.decoded;
        this.upload();
        int count = this.textures.size();
        if (count == 0) {
            return null;
        }
        if (this.startNanos < 0L) {
            if (!complete || !this.queue.isEmpty()) {
                return this.textures.get(0);
            }
            this.startNanos = System.nanoTime();
        }
        long time = (System.nanoTime() - this.startNanos) / 1000000L % (long)this.ends[count - 1];
        int lo = 0;
        int hi = count - 1;
        while (lo < hi) {
            int mid = lo + hi >>> 1;
            if ((long)this.ends[mid] > time) {
                hi = mid;
                continue;
            }
            lo = mid + 1;
        }
        return this.textures.get(lo);
    }

    public boolean failed() {
        return this.decoded && this.queue.isEmpty() && this.textures.isEmpty();
    }

    public void free() {
        this.cancelled = true;
        this.queue.clear();
        for (ThemeImages.Texture texture : this.textures) {
            GL11.glDeleteTextures(texture.id());
        }
        this.textures.clear();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void decode(Path path) {
        try {
            if (this.cancelled) {
                return;
            }
            GifDecoder gif = GifDecoder.open(Files.readAllBytes(path));
            int w = gif.width();
            int h = gif.height();
            int frames = Math.min(gif.frameCount(), this.ends.length);
            int maxSide = this.poster ? 256 : (this.optimized ? 768 : 1024);
            long maxPixels = this.optimized ? 0x800000L : 0x2000000L;
            double scale = Math.min(1.0, (double)maxSide / (double)Math.max(w, h));
            if (!this.poster) {
                scale = Math.min(scale, Math.sqrt((double)maxPixels / ((double)frames * (double)w * (double)h)));
            }
            int outW = Math.max(1, (int)Math.floor((double)w * scale));
            int outH = Math.max(1, (int)Math.floor((double)h * scale));
            this.decodedFramePixels = outW * outH;
            if (!this.poster && frames < gif.frameCount()) {
                LOGGER.info("[Caesar] {} has {} frames; only the first {} will play", this.name, gif.frameCount(), frames);
            }
            if (!this.poster && outW < w) {
                LOGGER.info("[Caesar] {} ({}x{}, {} frames) plays at {}x{} to keep its memory use down", this.name, w, h, frames, outW, outH);
            }
            gif.decode(outW, outH, frames, this::offer);
        }
        catch (IOException | RuntimeException e) {
            LOGGER.warn("[Caesar] Failed to load {}", (Object)this.name, (Object)e);
        }
        finally {
            this.decoded = true;
        }
    }

    private boolean offer(GifDecoder.Frame frame) {
        int[] pixels = frame.argb();
        for (int i = 0; i < pixels.length; ++i) {
            int p = pixels[i];
            pixels[i] = p & 0xFF00FF00 | p >>> 16 & 0xFF | (p & 0xFF) << 16;
        }
        try {
            while (!this.cancelled) {
                if (!this.queue.offer(frame, 50L, TimeUnit.MILLISECONDS)) continue;
                return true;
            }
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return false;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void upload() {
        if (this.optimized && frameUploadNanos >= 2000000L) {
            return;
        }
        long start = System.nanoTime();
        try {
            GifDecoder.Frame frame;
            while (this.textures.size() < this.ends.length && (frame = (GifDecoder.Frame)this.queue.poll()) != null) {
                ByteBuffer rgba = MemoryUtil.memAlloc(frame.argb().length * 4);
                try {
                    rgba.order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(frame.argb());
                    this.textures.add(ThemeImages.fromPixels(rgba, frame.width(), frame.height(), false));
                }
                finally {
                    MemoryUtil.memFree(rgba);
                }
                int count = this.textures.size();
                this.ends[count - 1] = (count > 1 ? this.ends[count - 2] : 0) + frame.delayMs();
                long elapsed = System.nanoTime() - start;
                if (elapsed + (this.optimized ? frameUploadNanos : 0L) < 2000000L) continue;
                break;
            }
        }
        finally {
            if (this.optimized) {
                frameUploadNanos += System.nanoTime() - start;
            }
        }
    }

    static {
        POSTERS = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "Caesar GIF posters");
            thread.setDaemon(true);
            return thread;
        });
    }
}
