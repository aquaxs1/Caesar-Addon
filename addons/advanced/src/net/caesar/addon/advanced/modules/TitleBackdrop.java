package net.caesar.addon.advanced.modules;

import imgui.ImFontAtlas;
import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.gl3.ImGuiImplGl3;
import imgui.internal.ImGuiContext;
import java.lang.reflect.Field;
import net.anubis.client.gui.mainmenu.MenuContext;
import net.anubis.client.imgui.ImGuiManager;
import net.minecraft.class_10868;
import net.minecraft.class_310;
import net.minecraft.class_437;
import net.minecraft.class_442;
import net.minecraft.class_500;
import net.minecraft.class_526;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * The title screen's scene as the background of the other menus (Caesar menu, Singleplayer, Multiplayer, Options, ...)
 * instead of the client's picture (DuskBackdrop, see TitleBackdropMixin).
 *
 * The client draws its ImGui frame at the very end (before the buffer swap), on top of every Minecraft widget, so the
 * scene cannot go into that frame. It is drawn right away instead, when Minecraft asks for the menu background: a second
 * ImGui context that shares the client's fonts records only the scene, and the client's own ImGui GL3 renderer draws
 * it straight into Minecraft's main render target. Minecraft then draws its widgets (and its blur) on top, exactly as
 * it does over the vanilla panorama. Any failure switches this off for the session and the picture comes back.
 *
 * The title screen itself uses the same way ({@link #show}): with the scene inside Minecraft's frame the glass on top can
 * blur and bend it. A camera glides to another spot for every menu, so all of them seem to be in one place.
 */
public final class TitleBackdrop {
    private static final long START = System.nanoTime();
    private static ImGuiContext context;
    private static MenuContext frame;
    private static ImGuiImplGl3 renderer;
    private static boolean failed;
    private static int fbo, fboTexture = -1;
    private static long lastNanos;
    private static final Spring RIGHT = new Spring(0), UP = new Spring(0), CLOSER = new Spring(0), ROLL = new Spring(0);
    private static final float[] VIEW = new float[4];

    private TitleBackdrop() {
    }

    /** For the menus: true when the scene was drawn and the picture must be skipped. */
    public static boolean draw() {
        if (!TitleScreenModule.menuBackdrop()) {
            return false;
        }
        class_310 mc = class_310.method_1551();
        float w = Math.max(1, mc.method_22683().method_4480()), h = Math.max(1, mc.method_22683().method_4507());
        return paint((float) mc.field_1729.method_1603() / w, (float) mc.field_1729.method_1604() / h);
    }

    /** For the title screen: paints the scene and puts it behind everything in the menu's own frame. */
    static boolean show(MenuContext ctx) {
        float w = ctx.width(), h = ctx.height();
        Glass.aside(true);
        try {
            if (!paint(ctx.mouseX() / w, ctx.mouseY() / h)) {
                return false;
            }
        } finally {
            Glass.aside(false);
        }
        ctx.bg().addImage(targetTexture(), 0, 0, w, h, 0, 1, 1, 0);
        return true;
    }

    /** Where the camera stands for the open menu: right, up, closer, roll. */
    private static void camera(class_437 screen, float dt) {
        float x = 0, y = 0, z = 0, roll = 0;
        if (screen != null && !(screen instanceof class_442) && TitleScreenModule.glide()) {
            if (screen instanceof class_526) {
                x = -0.20f;
                y = 0.02f;
                z = 0.12f;
                roll = -0.014f;
            } else if (screen instanceof class_500) {
                x = 0.20f;
                y = 0.02f;
                z = 0.12f;
                roll = 0.014f;
            } else {
                // every other menu has its own direction, always the same one
                double turn = (screen.getClass().getName().hashCode() & 0xFFFF) / 65536.0 * Math.PI * 2;
                x = 0.13f * (float) Math.cos(turn);
                y = 0.05f * (float) Math.sin(turn);
                z = 0.17f;
                roll = 0.010f * (float) Math.sin(turn * 3);
            }
        }
        VIEW[0] = RIGHT.step(x, 1.5f, 1, dt);
        VIEW[1] = UP.step(y, 1.5f, 1, dt);
        VIEW[2] = CLOSER.step(z, 1.7f, 1, dt);
        VIEW[3] = ROLL.step(roll, 1.7f, 1, dt);
    }

    /** Mouse as a share of the screen. */
    private static boolean paint(float mouseX, float mouseY) {
        if (failed || TitleScreenModule.PICTURE.equals(TitleScreenModule.style())) {
            return false;
        }
        ImGuiContext main = ImGui.getCurrentContext();
        if (main == null || main.ptr == 0) {
            return false;
        }
        try {
            ImGuiIO io = ImGui.getIO();
            float dw = io.getDisplaySizeX(), dh = io.getDisplaySizeY();
            float sx = io.getDisplayFramebufferScaleX(), sy = io.getDisplayFramebufferScaleY();
            ImFontAtlas fonts = io.getFonts();
            int backend = io.getBackendFlags();
            if (dw <= 1 || dh <= 1 || fonts == null || !fonts.isBuilt()) {
                return false;
            }
            ImGuiImplGl3 gl3 = renderer();
            int target = targetTexture();
            if (gl3 == null || target <= 0) {
                return false;
            }
            if (context == null) {
                // no window is ever created in this context, so it never writes an ini file (setting IniFilename here
                // would free imgui's static default string and crash natively)
                context = ImGui.createContext(fonts);
                ImGui.setCurrentContext(main);
            }
            long now = System.nanoTime();
            float dt = lastNanos == 0 ? 1 / 60.0f : Math.max(0.001f, Math.min(0.1f, (now - lastNanos) / 1.0e9f));
            lastNanos = now;
            float time = (now - START) / 1.0e9f + 30.0f;
            float scale = scale(dh);
            camera(class_310.method_1551().field_1755, dt);
            boolean drawn;
            ImGui.setCurrentContext(context);
            try {
                ImGuiIO bio = ImGui.getIO();
                bio.setDisplaySize(dw, dh);
                bio.setDisplayFramebufferScale(sx, sy);
                bio.setDeltaTime(dt);
                bio.setBackendFlags(backend);
                bio.setMousePos(-Float.MAX_VALUE, -Float.MAX_VALUE);
                ImGui.newFrame();
                if (frame == null) {
                    frame = new MenuContext(class_310.method_1551().field_1755, () -> { }, () -> { });
                }
                frame.begin(ImGui.getBackgroundDrawList(), ImGui.getForegroundDrawList(), dw, dh, scale, time, dt, mouseX * dw, mouseY * dh, false);
                drawn = TitleScreens.backdrop(frame, VIEW);
                ImGui.render();
                if (drawn) {
                    renderInto(gl3, target);
                }
            } finally {
                ImGui.setCurrentContext(main);
            }
            return drawn;
        } catch (Throwable e) {
            failed = true;
            ImGui.setCurrentContext(main);
            return false;
        }
    }

    private static void renderInto(ImGuiImplGl3 gl3, int texture) {
        int prevDraw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int prevRead = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        if (fbo == 0 || fboTexture != texture) {
            if (fbo != 0) {
                GL30.glDeleteFramebuffers(fbo);
            }
            fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
            if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevDraw);
                GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, prevRead);
                throw new IllegalStateException("menu background framebuffer incomplete");
            }
            fboTexture = texture;
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        try {
            gl3.renderDrawData(ImGui.getDrawData());
        } finally {
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevDraw);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, prevRead);
        }
    }

    /** GL id of Minecraft's main render target colour texture (RenderTarget.getColorTexture, GlTexture.glId). */
    private static int targetTexture() {
        Object tex = class_310.method_1551().method_1522().method_30277();
        return tex instanceof class_10868 gl ? gl.method_68427() : -1;
    }

    /** The client's ImGui GL3 renderer (the private ImGuiManager field), shared so fonts and pictures resolve. */
    private static ImGuiImplGl3 renderer() throws IllegalAccessException {
        if (renderer == null) {
            Object manager = ImGuiManager.getInstance();
            for (Field f : manager.getClass().getDeclaredFields()) {
                if (ImGuiImplGl3.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    renderer = (ImGuiImplGl3) f.get(manager);
                    break;
                }
            }
        }
        return renderer;
    }

    private static float scale(float displayHeight) {
        try {
            return ImGuiManager.getInstance().uiScale();
        } catch (Throwable e) {
            return displayHeight / 1080.0f;
        }
    }
}
