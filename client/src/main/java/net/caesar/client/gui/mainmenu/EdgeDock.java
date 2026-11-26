/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import java.util.List;
import net.caesar.client.gui.mainmenu.CaesarEmblem;
import net.caesar.client.gui.mainmenu.ForumMenu;
import net.caesar.client.gui.mainmenu.MenuAction;
import net.caesar.client.gui.mainmenu.MenuContext;
import net.caesar.client.gui.render.RomanDraw;

final class EdgeDock {
    private static final List<List<MenuAction>> GROUPS = List.of(List.of(MenuAction.CAESAR, MenuAction.MODS), List.of(MenuAction.ACCOUNTS, MenuAction.LANGUAGE, MenuAction.ACCESSIBILITY), List.of(MenuAction.CREDITS));
    private static final float TRIGGER = 14.0f;
    private static final float WIDTH = 58.0f;
    private static final float STEP = 44.0f;
    private static final float GAP = 22.0f;
    private static final float PAD = 24.0f;
    private static final float ROUNDING = 14.0f;
    private static final float EASE = 10.0f;
    private static final float STAGGER = 0.07f;
    private static final int PANEL = -15463160;
    private static final int GOLD = -4676216;
    private static final int ROUND_LEFT = 80;
    private static float open;

    private EdgeDock() {
    }

    static void draw(MenuContext menuContext) {
        float f;
        float f2;
        ImDrawList imDrawList = menuContext.bg();
        float f3 = menuContext.width();
        float f4 = menuContext.height();
        float f5 = menuContext.scale();
        float f6 = menuContext.intro(0.7f);
        int n = 0;
        for (List<MenuAction> list : GROUPS) {
            n += list.size();
        }
        float f7 = 58.0f * f5;
        float f8 = ((float)(n - GROUPS.size()) * 44.0f + (float)(GROUPS.size() - 1) * 66.0f) * f5 + 48.0f * f5;
        float f9 = (f4 - f8) * 0.5f;
        float f10 = menuContext.mouseX();
        float f11 = menuContext.mouseY();
        float f12 = f3 - f7 * EdgeDock.ease(open);
        boolean bl = f10 >= f3 - 14.0f * f5;
        boolean bl2 = open > 0.05f && f10 >= f12 - 8.0f * f5 && f11 >= f9 - 8.0f * f5 && f11 <= f9 + f8 + 8.0f * f5;
        float f13 = f6 > 0.5f && (bl || bl2) ? 1.0f : 0.0f;
        float f14 = menuContext.dt() * 10.0f * (f13 > open ? 0.6f : 1.0f);
        open = f13 > open ? Math.min(f13, open + f14 * 0.5f) : Math.max(f13, open - f14 * 0.5f);
        float f15 = EdgeDock.ease(open);
        f12 = f3 - f7 * f15;
        float f16 = (1.0f - f15) * f6 * (0.3f + 0.2f * CaesarEmblem.breath(menuContext.time()));
        if (f16 > 0.01f) {
            f2 = f3 - 3.0f * f5;
            f = f9 + f8 * 0.5f;
            float f17 = f8 * 0.3f;
            imDrawList.addLine(f2, f - f17, f2, f + f17, RomanDraw.col(-4739130, f16), Math.max(1.0f, 2.0f * f5));
            imDrawList.addCircleFilled(f2 - 3.0f * f5, f, 2.2f * f5, RomanDraw.col(-4739130, f16 * 1.4f), 10);
        }
        if (f15 <= 0.01f) {
            return;
        }
        imDrawList.addRectFilled(f12, f9, f3 + 14.0f * f5, f9 + f8, RomanDraw.col(-15528422, 0.8f * f15), 14.0f * f5, 80);
        imDrawList.addRect(f12, f9, f3 + 14.0f * f5, f9 + f8, RomanDraw.col(-4739130, 0.55f * f15), 14.0f * f5, 80, Math.max(1.0f, 1.2f * f5));
        f2 = f12 + f7 * 0.5f;
        f = f9 + 24.0f * f5;
        int n2 = 0;
        for (int i = 0; i < GROUPS.size(); ++i) {
            if (i > 0) {
                float f18 = f - 44.0f * f5 + 66.0f * f5 * 0.5f;
                imDrawList.addLine(f2 - 12.0f * f5, f18, f2 + 12.0f * f5, f18, RomanDraw.col(-4739130, 0.35f * f15), Math.max(1.0f, f5));
                imDrawList.addCircleFilled(f2, f18, 1.6f * f5, RomanDraw.col(-4739130, 0.6f * f15), 8);
                f += 22.0f * f5;
            }
            for (MenuAction menuAction : GROUPS.get(i)) {
                float f19 = EdgeDock.clamp((open - (float)n2 * 0.07f) / 0.65f);
                float f20 = (1.0f - EdgeDock.ease(f19)) * 16.0f * f5;
                ForumMenu.icon(menuContext, menuAction, f2 + f20, f, EdgeDock.ease(f19) * f6);
                f += 44.0f * f5;
                ++n2;
            }
        }
    }

    private static float clamp(float f) {
        return Math.max(0.0f, Math.min(1.0f, f));
    }

    private static float ease(float f) {
        f = EdgeDock.clamp(f);
        return 1.0f - (1.0f - f) * (1.0f - f) * (1.0f - f);
    }
}
