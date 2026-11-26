package net.caesar.addon.advanced.modules;

import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.minecraft.class_1799;
import net.minecraft.class_2371;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_9288;
import net.minecraft.class_9334;
import org.lwjgl.glfw.GLFW;

/** Shows the contents of shulker boxes (and other filled containers) as a grid when hovering them. */
public final class ShulkerPreviewModule extends ClientModule {
    private static ShulkerPreviewModule instance;

    private final BooleanSetting shiftForTooltip = this.addSetting("shift-tooltip", new BooleanSetting("Shift For Tooltip", true));
    private final BooleanSetting showTitle = this.addSetting("title", new BooleanSetting("Show Name", true));
    private final ColorSetting accent = this.addSetting("accent", new ColorSetting("Accent", 0xFFC8404A));

    public ShulkerPreviewModule() {
        super("shulker-preview", "Shulker Preview", "Shows the items inside a shulker box when you hover it in any inventory.", ModuleCategory.VISUALS);
        instance = this;
    }

    /** Draws the preview instead of the normal tooltip. Returns true when it did. */
    public static boolean draw(class_332 graphics, class_1799 stack, int mouseX, int mouseY) {
        ShulkerPreviewModule module = instance;
        if (module == null || !module.isEnabled() || stack == null || stack.method_7960()) {
            return false;
        }
        class_9288 contents = stack.method_58694(class_9334.field_49622);
        if (contents == null || !contents.method_59712().findAny().isPresent()) {
            return false;
        }
        class_310 mc = class_310.method_1551();
        if (module.shiftForTooltip.get() && shiftDown(mc)) {
            return false;
        }
        class_2371<class_1799> items = class_2371.method_10213(27, class_1799.field_8037);
        contents.method_57492(items);
        int last = 0;
        for (int i = 0; i < items.size(); ++i) {
            if (!items.get(i).method_7960()) {
                last = i;
            }
        }
        int rows = Math.max(3, last / 9 + 1);
        class_327 font = mc.field_1772;
        String title = module.showTitle.get() ? stack.method_7964().getString() : null;
        int titleH = title != null ? 12 : 0;
        int width = 9 * 18 + 8;
        int height = rows * 18 + 8 + titleH;
        if (title != null) {
            width = Math.max(width, font.method_1727(title) + 10);
        }
        int x = mouseX + 12;
        int y = mouseY - 12;
        int sw = graphics.method_51421();
        int sh = graphics.method_51443();
        if (x + width > sw - 4) {
            x = Math.max(4, mouseX - 16 - width);
        }
        y = Math.max(4, Math.min(y, sh - height - 4));
        int color = module.accent.argb() | 0xFF000000;
        graphics.method_71048();
        graphics.method_25294(x - 1, y - 1, x + width + 1, y + height + 1, Markers.fade(color, 0.9f));
        graphics.method_25294(x, y, x + width, y + height, 0xF0141016);
        int gx = x + 4;
        int gy = y + 4;
        if (title != null) {
            graphics.method_51433(font, title, x + 5, y + 4, 0xFFF0CB78, true);
            gy += titleH;
        }
        for (int i = 0; i < rows * 9 && i < items.size(); ++i) {
            int sx = gx + i % 9 * 18;
            int sy = gy + i / 9 * 18;
            graphics.method_25294(sx, sy, sx + 17, sy + 17, 0x40FFFFFF);
            class_1799 item = items.get(i);
            if (!item.method_7960()) {
                graphics.method_51427(item, sx, sy);
                graphics.method_51431(font, item, sx, sy);
            }
        }
        return true;
    }

    private static boolean shiftDown(class_310 mc) {
        long window = mc.method_22683().method_4490();
        return GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }
}
