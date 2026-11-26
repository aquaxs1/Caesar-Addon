package net.caesar.client.gui;

import net.caesar.client.gui.HudRenderer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_10799;
import net.minecraft.class_1799;
import net.minecraft.class_1935;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_7923;

/**
 * Backdrop for the two HUD editors (HudEditorScreen and the ClickGUI HUD studio).
 * Only ever draws while an editor is open: with a world loaded nothing is drawn (the live
 * game and the real vanilla HUD stay visible), without a world the title panorama plus a
 * mock vanilla HUD (hotbar, hearts, food, armor, XP, crosshair) is drawn so layouts can be
 * placed exactly as they will sit in game.
 */
@Environment(value=EnvType.CLIENT)
public final class HudPreviewBackdrop {
    private static final class_2960 HOTBAR = class_2960.method_60656((String)"hud/hotbar");
    private static final class_2960 HOTBAR_SELECTION = class_2960.method_60656((String)"hud/hotbar_selection");
    private static final class_2960 HEART_CONTAINER = class_2960.method_60656((String)"hud/heart/container");
    private static final class_2960 HEART_FULL = class_2960.method_60656((String)"hud/heart/full");
    private static final class_2960 HEART_HALF = class_2960.method_60656((String)"hud/heart/half");
    private static final class_2960 FOOD_EMPTY = class_2960.method_60656((String)"hud/food_empty");
    private static final class_2960 FOOD_FULL = class_2960.method_60656((String)"hud/food_full");
    private static final class_2960 FOOD_HALF = class_2960.method_60656((String)"hud/food_half");
    private static final class_2960 ARMOR_EMPTY = class_2960.method_60656((String)"hud/armor_empty");
    private static final class_2960 ARMOR_FULL = class_2960.method_60656((String)"hud/armor_full");
    private static final class_2960 ARMOR_HALF = class_2960.method_60656((String)"hud/armor_half");
    private static final class_2960 XP_BACKGROUND = class_2960.method_60656((String)"hud/experience_bar_background");
    private static final class_2960 XP_PROGRESS = class_2960.method_60656((String)"hud/experience_bar_progress");
    private static final class_2960 CROSSHAIR = class_2960.method_60656((String)"hud/crosshair");
    private static final String[] HOTBAR_IDS = new String[]{"netherite_sword", "bow", "ender_pearl", "golden_apple", "cooked_beef", "oak_planks", "water_bucket", "torch", "totem_of_undying"};
    private static final int[] HOTBAR_COUNTS = new int[]{1, 1, 16, 12, 48, 64, 1, 32, 1};
    private static final int HEALTH = 15;
    private static final int FOOD = 19;
    private static final int ARMOR = 15;
    private static final float XP_PROGRESS_FRACTION = 0.62f;
    private static final String XP_LEVEL = "30";
    private static class_1799[] hotbar;

    private HudPreviewBackdrop() {
    }

    /**
     * Call from ImGuiScreen#renderBackground (method_25420) first thing:
     * {@code if (HudPreviewBackdrop.drawStudioBackground(g, partialTick)) return;}
     * Returns true while the ClickGUI HUD tab is showing, so the menu blur is skipped there.
     */
    public static boolean drawStudioBackground(class_332 g, float delta) {
        if (!HudRenderer.studioPreview()) {
            return false;
        }
        HudPreviewBackdrop.draw(g, delta);
        return true;
    }

    /** Draws the editor backdrop: nothing in a world, panorama + vanilla HUD mock without one. */
    public static void draw(class_332 g, float delta) {
        class_310 mc = class_310.method_1551();
        if (g == null || mc.field_1687 != null) {
            return;
        }
        HudPreviewBackdrop.drawPanorama(g, mc);
        HudPreviewBackdrop.drawVanillaHud(g, mc);
    }

    private static void drawPanorama(class_332 g, class_310 mc) {
        try {
            mc.field_1773.method_71649().method_3317(g, g.method_51421(), g.method_51443(), true);
        }
        catch (RuntimeException failure) {
            g.method_25294(0, 0, g.method_51421(), g.method_51443(), -15659494);
        }
    }

    public static void drawVanillaHud(class_332 g, class_310 mc) {
        int width = g.method_51421();
        int height = g.method_51443();
        int center = width / 2;
        g.method_52706(class_10799.field_56883, CROSSHAIR, (width - 15) / 2, (height - 15) / 2, 15, 15);
        g.method_52706(class_10799.field_56883, HOTBAR, center - 91, height - 22, 182, 22);
        g.method_52706(class_10799.field_56883, HOTBAR_SELECTION, center - 91 - 1, height - 22 - 1, 24, 23);
        class_327 font = mc.field_1772;
        class_1799[] items = HudPreviewBackdrop.hotbar();
        for (int i = 0; i < items.length; ++i) {
            if (items[i].method_7960()) continue;
            int ix = center - 90 + i * 20 + 2;
            int iy = height - 16 - 3;
            try {
                g.method_51427(items[i], ix, iy);
                g.method_51431(font, items[i], ix, iy);
            }
            catch (RuntimeException runtimeException) {
                // item models not ready yet; skip the icon
            }
        }
        int xpY = height - 32 + 3;
        g.method_52706(class_10799.field_56883, XP_BACKGROUND, center - 91, xpY, 182, 5);
        int filled = (int)(XP_PROGRESS_FRACTION * 183.0f);
        if (filled > 0) {
            g.method_70846(class_10799.field_56883, XP_PROGRESS, 182, 5, 0, 0, center - 91, xpY, filled, 5);
        }
        int levelW = font.method_1727(XP_LEVEL);
        int lx = (width - levelW) / 2;
        int ly = height - 31 - 4;
        g.method_51433(font, XP_LEVEL, lx + 1, ly, -16777216, false);
        g.method_51433(font, XP_LEVEL, lx - 1, ly, -16777216, false);
        g.method_51433(font, XP_LEVEL, lx, ly + 1, -16777216, false);
        g.method_51433(font, XP_LEVEL, lx, ly - 1, -16777216, false);
        g.method_51433(font, XP_LEVEL, lx, ly, -8323296, false);
        int left = center - 91;
        int right = center + 91;
        int rowY = height - 39;
        for (int i = 0; i < 10; ++i) {
            int hx = left + i * 8;
            g.method_52706(class_10799.field_56883, HEART_CONTAINER, hx, rowY, 9, 9);
            int value = i * 2 + 1;
            if (value < HEALTH) {
                g.method_52706(class_10799.field_56883, HEART_FULL, hx, rowY, 9, 9);
            } else if (value == HEALTH) {
                g.method_52706(class_10799.field_56883, HEART_HALF, hx, rowY, 9, 9);
            }
            int ax = left + i * 8;
            int ay = rowY - 10;
            if (value < ARMOR) {
                g.method_52706(class_10799.field_56883, ARMOR_FULL, ax, ay, 9, 9);
            } else if (value == ARMOR) {
                g.method_52706(class_10799.field_56883, ARMOR_HALF, ax, ay, 9, 9);
            } else {
                g.method_52706(class_10799.field_56883, ARMOR_EMPTY, ax, ay, 9, 9);
            }
            int fx = right - i * 8 - 9;
            g.method_52706(class_10799.field_56883, FOOD_EMPTY, fx, rowY, 9, 9);
            if (value < FOOD) {
                g.method_52706(class_10799.field_56883, FOOD_FULL, fx, rowY, 9, 9);
            } else if (value == FOOD) {
                g.method_52706(class_10799.field_56883, FOOD_HALF, fx, rowY, 9, 9);
            }
        }
    }

    private static class_1799[] hotbar() {
        if (hotbar == null) {
            class_1799[] built = new class_1799[HOTBAR_IDS.length];
            for (int i = 0; i < built.length; ++i) {
                try {
                    built[i] = new class_1799((class_1935)class_7923.field_41178.method_63535(class_2960.method_60656((String)HOTBAR_IDS[i])), HOTBAR_COUNTS[i]);
                }
                catch (RuntimeException failure) {
                    built[i] = class_1799.field_8037;
                }
            }
            hotbar = built;
        }
        return hotbar;
    }
}
