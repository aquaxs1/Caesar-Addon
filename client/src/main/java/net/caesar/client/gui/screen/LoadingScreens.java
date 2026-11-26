/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.screen;

import imgui.ImDrawList;
import imgui.ImFont;
import imgui.ImGui;
import imgui.ImGuiIO;
import java.util.Locale;
import net.caesar.client.gui.clickgui.ThemeImages;
import net.caesar.client.gui.render.RomanDraw;
import net.caesar.client.gui.screen.CaesarTitleScreen;
import net.caesar.client.imgui.ImGuiManager;
import net.caesar.client.mixin.AccessorLevelLoadingScreen;
import net.caesar.client.mixin.AccessorLoadingOverlay;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_156;
import net.minecraft.class_310;
import net.minecraft.class_3928;
import net.minecraft.class_4071;
import net.minecraft.class_424;
import net.minecraft.class_425;
import net.minecraft.class_435;
import net.minecraft.class_437;

@Environment(value=EnvType.CLIENT)
public final class LoadingScreens {
    private static final String HEAD_RESOURCE = "/assets/caesar/textures/gui/head.png";
    private static final int BACKGROUND_RGB = 722950;
    private static final float FADE_OUT_SECONDS = 0.45f;
    private static final long ORIGIN = System.nanoTime();
    private static long lastActiveAt = -1L;
    private static float lastProgress;
    private static float lastAlpha;
    private static String lastStatus;
    private static float shownFill;

    private LoadingScreens() {
    }

    public static int backgroundColor(int argb) {
        if (!CaesarTitleScreen.enabled()) {
            return argb;
        }
        return argb & 0xFF000000 | 0xB0806;
    }

    public static boolean hasWork() {
        if (!CaesarTitleScreen.enabled()) {
            return false;
        }
        if (lastActiveAt >= 0L) {
            return true;
        }
        class_310 mc = class_310.method_1551();
        return mc.method_18506() instanceof class_425 || mc.field_1755 instanceof class_3928 || mc.field_1755 instanceof class_424 || mc.field_1755 instanceof class_435;
    }

    public static void render() {
        String status;
        float progress;
        float alpha;
        if (!CaesarTitleScreen.enabled()) {
            return;
        }
        class_310 mc = class_310.method_1551();
        long now = System.nanoTime();
        class_4071 class_40712 = mc.method_18506();
        if (class_40712 instanceof class_425) {
            class_425 overlay = (class_425)class_40712;
            AccessorLoadingOverlay state = (AccessorLoadingOverlay)((Object)overlay);
            alpha = LoadingScreens.reloadAlpha(state);
            progress = state.caesar$getProgress();
            status = "Loading";
        } else {
            class_437 screen = mc.field_1755;
            if (screen instanceof class_3928) {
                class_3928 loading = (class_3928)screen;
                progress = ((AccessorLevelLoadingScreen)((Object)loading)).caesar$getProgress();
                status = "Entering world";
            } else if (screen instanceof class_424 || screen instanceof class_435) {
                progress = -1.0f;
                String title = screen.method_25440().getString();
                status = title.isBlank() ? "Loading" : title;
            } else {
                LoadingScreens.drawFadingOut(now);
                return;
            }
            alpha = 1.0f;
        }
        lastActiveAt = now;
        lastProgress = progress;
        lastStatus = status;
        lastAlpha = alpha;
        LoadingScreens.draw(alpha, progress, status, now);
    }

    private static void drawFadingOut(long now) {
        if (lastActiveAt < 0L) {
            return;
        }
        float elapsed = LoadingScreens.seconds(now - lastActiveAt);
        if (elapsed >= 0.45f) {
            lastActiveAt = -1L;
            return;
        }
        LoadingScreens.draw(lastAlpha * (1.0f - elapsed / 0.45f), lastProgress < 0.0f ? -1.0f : 1.0f, lastStatus, now);
    }

    private static float reloadAlpha(AccessorLoadingOverlay state) {
        float fadeIn;
        long millis = class_156.method_658();
        long fadeOutStart = state.caesar$getFadeOutStart();
        long fadeInStart = state.caesar$getFadeInStart();
        float fadeOut = fadeOutStart > -1L ? (float)(millis - fadeOutStart) / 1000.0f : -1.0f;
        float f = fadeIn = fadeInStart > -1L ? (float)(millis - fadeInStart) / 500.0f : -1.0f;
        if (fadeOut >= 1.0f) {
            return 1.0f - LoadingScreens.clamp01(fadeOut - 1.0f);
        }
        if (state.caesar$isFadeIn()) {
            return LoadingScreens.clamp01(fadeIn);
        }
        return 1.0f;
    }

    private static void draw(float a, float progress, String status, long now) {
        float target;
        if (a <= 0.001f) {
            return;
        }
        ImGuiIO io = ImGui.getIO();
        float sw = io.getDisplaySizeX();
        float sh = io.getDisplaySizeY();
        float s = ImGuiManager.getInstance().uiScale();
        float t = LoadingScreens.seconds(now - ORIGIN);
        float dt = Math.max(0.001f, io.getDeltaTime());
        ImDrawList dl = ImGui.getForegroundDrawList();
        dl.addRectFilledMultiColor(0.0f, 0.0f, sw, sh, RomanDraw.col(-15857145, a), RomanDraw.col(-15857145, a), RomanDraw.col(-16514302, a), RomanDraw.col(-16514302, a));
        float headSize = Math.min(sh * 0.3f, 290.0f * s);
        float sunR = headSize * 0.62f;
        float cx = sw * 0.5f;
        float cy = sh * 0.42f;
        RomanDraw.sunDisk(dl, cx, cy, sunR, t * 0.12f, s, a);
        float f = target = progress >= 0.0f ? LoadingScreens.clamp01(progress) : (float)((double)t * 0.45 % 1.0);
        shownFill = progress < 0.0f || target < shownFill ? target : (shownFill += (target - shownFill) * Math.min(1.0f, dt * 6.0f));
        ThemeImages.Texture head = RomanDraw.texture(HEAD_RESOURCE);
        float x0 = cx - headSize * 0.5f;
        float y0 = cy - headSize * 0.5f;
        float x1 = x0 + headSize;
        float y1 = y0 + headSize;
        if (head != null) {
            RomanDraw.glow(dl, cx, y1 - headSize * shownFill, headSize * 0.45f, -3653558, 0.12f * a);
            dl.addImage(head.id(), x0, y0, x1, y1, 0.0f, 0.0f, 1.0f, 1.0f, RomanDraw.col(-9743568, 0.35f * a));
            float clipTop = y1 - headSize * shownFill;
            dl.pushClipRect(x0, clipTop, x1, y1, true);
            dl.addImage(head.id(), x0, y0, x1, y1, 0.0f, 0.0f, 1.0f, 1.0f, RomanDraw.col(-1, a));
            dl.popClipRect();
        }
        ImFont big = ImGuiManager.getInstance().menuFont();
        ImFont small = ImGuiManager.getInstance().menuTagFont();
        float nameY = cy + sunR * 1.34f + 14.0f * s;
        RomanDraw.drawSpaced(dl, big, cx, nameY, "CAESAR CLIENT", 5.0f * s, -3653558, a, true);
        float bigSize = big != null ? big.getFontSize() : 24.0f * s;
        float barW = 260.0f * s;
        float barY = nameY + bigSize + 16.0f * s;
        float line = Math.max(1.0f, 1.5f * s);
        float bx = cx - barW * 0.5f;
        dl.addLine(bx, barY, bx + barW, barY, RomanDraw.col(-3653558, 0.18f * a), line);
        float end = progress >= 0.0f ? bx + barW * shownFill : bx + barW * (0.5f + 0.5f * (float)Math.sin(t * 2.2f));
        float start = progress >= 0.0f ? bx : Math.max(bx, end - barW * 0.25f);
        dl.addLine(start, barY, end, barY, RomanDraw.col(-996488, a), line);
        float d = 3.5f * s;
        dl.addQuadFilled(end, barY - d, end + d, barY, end, barY + d, end - d, barY, RomanDraw.col(-996488, a));
        String line2 = progress >= 0.0f ? status + "  \u00b7  " + Math.round(LoadingScreens.clamp01(progress) * 100.0f) + "%" : status;
        RomanDraw.drawSpaced(dl, small, cx, barY + 12.0f * s, line2.toUpperCase(Locale.ROOT), 2.0f * s, -7173214, a, false);
    }

    private static float seconds(long nanos) {
        return (float)nanos / 1.0E9f;
    }

    private static float clamp01(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }

    static {
        lastStatus = "";
    }
}
