package net.caesar.addon.advanced.modules;

import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

/**
 * What OpenGL was set to before one of our own passes, and back again afterwards: Minecraft remembers its settings and
 * does not set them again when it thinks they are still there. {@link #save} also switches blending, depth, scissor and
 * the rest off, so a pass can start drawing right away.
 */
final class GlKeep {
    private static final int[] SWITCHES = {GL11.GL_SCISSOR_TEST, GL11.GL_BLEND, GL11.GL_DEPTH_TEST, GL11.GL_CULL_FACE, GL11.GL_STENCIL_TEST};
    private final int[] view = new int[4];
    private final boolean[] on = new boolean[SWITCHES.length];
    private final ByteBuffer mask = MemoryUtil.memAlloc(4);
    private int draw, read, vao, program, unit, texture, sampler, unpack;

    private static final int[] PACKING = {GL11.GL_UNPACK_ALIGNMENT, GL11.GL_UNPACK_ROW_LENGTH, GL11.GL_UNPACK_SKIP_ROWS, GL11.GL_UNPACK_SKIP_PIXELS};

    /** Runs work that hands pixels to a texture in slot 0: plain packing, no unpack buffer; everything is put back afterwards. */
    static void upload(Runnable work) {
        int unit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D), buffer = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        int[] old = new int[PACKING.length];
        for (int i = 0; i < old.length; i++) {
            old[i] = GL11.glGetInteger(PACKING[i]);
            GL11.glPixelStorei(PACKING[i], i == 0 ? 4 : 0);
        }
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        try {
            work.run();
        } finally {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, buffer);
            for (int i = 0; i < old.length; i++) {
                GL11.glPixelStorei(PACKING[i], old[i]);
            }
            GL13.glActiveTexture(unit);
        }
    }

    /** Leaves texture slot 0 active. */
    void save() {
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, this.view);
        GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, this.mask);
        for (int i = 0; i < this.on.length; i++) {
            this.on[i] = GL11.glIsEnabled(SWITCHES[i]);
            GL11.glDisable(SWITCHES[i]);
        }
        this.draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        this.read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        this.vao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        this.program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        this.unit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        this.texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        this.sampler = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
        // new textures are made empty, not from a buffer Minecraft left bound
        this.unpack = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL11.glColorMask(true, true, true, true);
    }

    void restore() {
        GL30.glBindVertexArray(this.vao);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, this.draw);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, this.read);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.texture);
        GL33.glBindSampler(0, this.sampler);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, this.unpack);
        GL13.glActiveTexture(this.unit);
        GL20.glUseProgram(this.program);
        GL11.glViewport(this.view[0], this.view[1], this.view[2], this.view[3]);
        GL11.glColorMask(this.mask.get(0) != 0, this.mask.get(1) != 0, this.mask.get(2) != 0, this.mask.get(3) != 0);
        for (int i = 0; i < this.on.length; i++) {
            if (this.on[i]) {
                GL11.glEnable(SWITCHES[i]);
            }
        }
    }
}
