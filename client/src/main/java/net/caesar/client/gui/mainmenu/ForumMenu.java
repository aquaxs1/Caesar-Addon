/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import imgui.ImFont;
import java.util.List;
import net.caesar.client.gui.mainmenu.EdgeDock;
import net.caesar.client.gui.mainmenu.ForumEmblem;
import net.caesar.client.gui.mainmenu.ForumPill;
import net.caesar.client.gui.mainmenu.ForumScene;
import net.caesar.client.gui.mainmenu.LaurelWreath;
import net.caesar.client.gui.mainmenu.MenuAction;
import net.caesar.client.gui.mainmenu.MenuContext;
import net.caesar.client.gui.mainmenu.MenuIcons;
import net.caesar.client.gui.render.RomanDraw;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class ForumMenu {
    private static final float WREATH_R = 124.0f;
    private static final float HEAD_SIZE = 2.0f;
    private static final float TOP_MARGIN = 40.0f;
    private static final float NAME_GAP = 12.0f;
    private static final float ITEMS_GAP = 28.0f;
    private static final float ROW_H = 46.0f;
    private static final float QUIT_GAP = 10.0f;
    private static final float BUTTON_W = 260.0f;
    private static final float BUTTON_H = 36.0f;
    private static final float ITEM_TRACK = 1.5f;
    private static final List<MenuAction> ICONS = List.of(MenuAction.ACCOUNTS, MenuAction.LANGUAGE, MenuAction.ACCESSIBILITY, MenuAction.CAESAR, MenuAction.MODS, MenuAction.CREDITS);
    private static final float ICON_R = 9.0f;
    private static final float ICON_STEP = 34.0f;
    private static final float ICON_MARGIN = 26.0f;
    private static final int ITEM = -923950;
    private static final float ITEM_ALPHA = 0.85f;
    private static final int ICON = -4676216;

    private ForumMenu() {
    }

    public static Layout layout(float f, float f2, float f3) {
        float f4 = 124.0f * f3;
        float f5 = 20.0f * f3;
        float f6 = (float)MenuAction.MAIN.size() * 46.0f * f3 + 10.0f * f3;
        float f7 = (LaurelWreath.top() + LaurelWreath.bottom()) * f4 + 12.0f * f3 + f5 + 28.0f * f3 + f6;
        float f8 = Math.max(40.0f * f3, ForumScene.horizon(f2) - f7);
        float f9 = f8 + LaurelWreath.top() * f4;
        float f10 = f9 + LaurelWreath.bottom() * f4 + 12.0f * f3;
        return new Layout(f * 0.5f, f9, f4, f10, f10 + f5 + 28.0f * f3);
    }

    public static void render(MenuContext menuContext) {
        ImDrawList imDrawList = menuContext.bg();
        float f = menuContext.width();
        float f2 = menuContext.height();
        float f3 = menuContext.scale();
        Layout layout = ForumMenu.layout(f, f2, f3);
        ForumScene.draw(imDrawList, f, f2, f3, menuContext.time(), ForumScene.horizon(f2), layout.cx(), layout.sunY(), layout.sunR(), menuContext.lookX(), menuContext.lookY());
        LaurelWreath.back(menuContext, layout.cx(), layout.sunY(), layout.sunR());
        ForumEmblem.draw(menuContext, layout.cx(), layout.sunY(), layout.sunR() * 2.0f, layout.nameY());
        LaurelWreath.front(menuContext, layout.cx(), layout.sunY(), layout.sunR());
        float f4 = layout.itemsY();
        for (int i = 0; i < MenuAction.MAIN.size(); ++i) {
            MenuAction menuAction = MenuAction.MAIN.get(i);
            if (menuAction == MenuAction.QUIT) {
                f4 += 10.0f * f3;
            }
            ForumMenu.item(menuContext, menuAction, i, layout.cx(), f4, menuContext.intro(0.4f + (float)i * 0.08f));
            f4 += 46.0f * f3;
        }
        EdgeDock.draw(menuContext);
    }

    private static void item(MenuContext menuContext, MenuAction menuAction, int n, float f, float f2, float f3) {
        ImDrawList imDrawList = menuContext.bg();
        ImFont imFont = menuContext.menuFont();
        float f4 = menuContext.scale();
        float f5 = 260.0f * f4;
        float f6 = 36.0f * f4;
        float f7 = f - f5 * 0.5f;
        boolean bl = menuContext.enabled(menuAction);
        float f8 = f3 > 0.5f ? menuContext.control(menuAction, f7, f2, f5, f6) : menuContext.hover(menuAction, false);
        ForumPill.frame(menuContext, f7, f2, f5, f6, f8, ForumEmblem.buttonPass(menuContext, n), f3);
        String string = menuAction.label();
        float f9 = 1.5f * f4;
        float f10 = f2 + (f6 - menuContext.textHeight(imFont)) * 0.5f + (1.0f - f3) * -8.0f * f4;
        float f11 = f - menuContext.spacedWidth(imFont, string, f9) * 0.5f;
        int n2 = bl ? RomanDraw.mix(-724759, -996488, f8) : -7173214;
        float f12 = (menuAction == MenuAction.QUIT ? 0.75f + 0.25f * f8 : 0.85f + 0.14999998f * f8) * f3;
        if (bl) {
            ForumPill.halo(menuContext, imFont, f11, f10, f9, f8 * f3, string);
        }
        menuContext.spacedText(imDrawList, imFont, f11 + f4, f10 + 1.5f * f4, f9, -16777216, 0.55f * f3, string);
        menuContext.spacedText(imDrawList, imFont, f11, f10, f9, n2, f12, string);
    }

    static void icon(MenuContext menuContext, MenuAction menuAction, float f, float f2, float f3) {
        float f4 = menuContext.scale();
        float f5 = 9.0f * f4;
        float f6 = 34.0f * f4 * 0.5f;
        float f7 = f3 > 0.5f ? menuContext.control(menuAction, f - f6, f2 - f6, f6 * 2.0f, f6 * 2.0f) : menuContext.hover(menuAction, false);
        MenuIcons.draw(menuContext.bg(), menuAction, f, f2, f5, RomanDraw.col(RomanDraw.mix(-4739130, -996488, f7), f3), Math.max(1.2f, 1.5f * f4));
        if (f7 > 0.5f) {
            String string = menuAction == MenuAction.ACCOUNTS ? menuAction.label() + "  \u00b7  " + menuContext.displayName() : menuAction.label();
            menuContext.tooltip(string, Math.min(f, menuContext.width() - menuContext.textWidth(menuContext.tagFont(), string) * 0.5f - 18.0f * f4), f2 - f6 - menuContext.textHeight(menuContext.tagFont()) - 14.0f * f4);
        }
    }

    @Environment(value=EnvType.CLIENT)
    public record Layout(float cx, float sunY, float sunR, float nameY, float itemsY) {
    }
}
