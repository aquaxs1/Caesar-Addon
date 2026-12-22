package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import net.minecraft.class_10868;
import net.minecraft.class_310;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Frosted glass behind menu windows: the picture Minecraft has drawn so far this frame is copied into small textures
 * and scaled down and up again a few times (cheap blur), then drawn as a rounded picture under the window. Does nothing
 * when the copy is not possible; the window then only has its tint.
 */
final class FrostGlass {
    private static final int LEVELS = 4;
    private static final int[] FBO = new int[LEVELS + 1], TEX = new int[LEVELS + 1], W = new int[LEVELS + 1], H = new int[LEVELS + 1];
    private static int source;
    private static int sourceTexture = -1;
    private static int lastFrame = -1;
    private static boolean ready, broken;

    private FrostGlass() {
    }

    /** Draws the blurred world into the rounded rectangle. */
    static void draw(ImDrawList dl, float x, float y, float w, float h, float r, float alpha) {
        if (alpha <= 0.01f || w < 2 || h < 2 || !update()) {
            return;
        }
        float sw = ImGui.getIO().getDisplaySizeX(), sh = ImGui.getIO().getDisplaySizeY();
        int col = Math.round(255 * Math.min(1, alpha)) << 24 | 0xFFFFFF;
        dl.addImageRounded(TEX[1], x, y, x + w, y + h, x / sw, 1 - y / sh, (x + w) / sw, 1 - (y + h) / sh, col, r);
    }

    private static boolean update() {
        int frame = ImGui.getFrameCount();
        if (broken || frame == lastFrame) {
            return ready && !broken;
        }
        lastFrame = frame;
        ready = false;
        Object target = class_310.method_1551().method_1522().method_30277();
        if (!(target instanceof class_10868 gl)) {
            broken = true;
            return false;
        }
        int prevDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING), prevRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int prevTex = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        try {
            int w = class_310.method_1551().method_1522().field_1482, h = class_310.method_1551().method_1522().field_1481;
            if (scissor) {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }
            attach(gl.method_68427());
            resize(w, h);
            blit(source, w, h, FBO[1], W[1], H[1]);
            for (int i = 1; i < LEVELS; i++) {
                blit(FBO[i], W[i], H[i], FBO[i + 1], W[i + 1], H[i + 1]);
            }
            for (int i = LEVELS; i > 1; i--) {
                blit(FBO[i], W[i], H[i], FBO[i - 1], W[i - 1], H[i - 1]);
            }
            ready = true;
        } catch (Throwable t) {
            broken = true;
        } finally {
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevDraw);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, prevRead);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTex);
            if (scissor) {
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
            }
        }
        return ready;
    }

    private static void attach(int texture) {
        if (source == 0) {
            source = GL30.glGenFramebuffers();
        }
        if (sourceTexture != texture) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, source);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
            check();
            sourceTexture = texture;
        }
    }

    private static void resize(int w, int h) {
        for (int i = 1; i <= LEVELS; i++) {
            int lw = Math.max(1, w >> i + 1), lh = Math.max(1, h >> i + 1);
            if (TEX[i] != 0 && W[i] == lw && H[i] == lh) {
                continue;
            }
            if (TEX[i] == 0) {
                TEX[i] = GL11.glGenTextures();
                FBO[i] = GL30.glGenFramebuffers();
            }
            W[i] = lw;
            H[i] = lh;
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, TEX[i]);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB8, lw, lh, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 0x812F);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 0x812F);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, FBO[i]);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, TEX[i], 0);
            check();
        }
    }

    private static void check() {
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("blur framebuffer incomplete");
        }
    }

    private static void blit(int from, int fw, int fh, int to, int tw, int th) {
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to);
        GL30.glBlitFramebuffer(0, 0, fw, fh, 0, 0, tw, th, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
    }
}
