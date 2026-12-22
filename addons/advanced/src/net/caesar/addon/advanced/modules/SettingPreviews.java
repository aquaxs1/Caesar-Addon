package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.anubis.client.gui.GuiPalette;
import net.anubis.client.gui.ThemeImages;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.Setting;

/**
 * Picture pickers under the style settings of visual modules (Custom Totems, Sword Skins, Capes): every style is shown as a
 * picture, a click picks it. Called by SettingPreviewMixin after the menu draws a setting.
 */
public final class SettingPreviews {
    private static final Map<String, ThemeImages.Texture> TEXTURES = new HashMap<>();
    private static final Map<String, Boolean> FAILED = new HashMap<>();

    private SettingPreviews() {
    }

    public static void after(Object renderer, ClientModule module, Setting setting, float x, float w) {
        try {
            CustomTotemsModule totems = ModuleRegistry.get(CustomTotemsModule.class);
            SwordSkinsModule swords = ModuleRegistry.get(SwordSkinsModule.class);
            CapesModule capes = ModuleRegistry.get(CapesModule.class);
            CustomSkyModule sky = ModuleRegistry.get(CustomSkyModule.class);
            if (sky != null && setting == sky.skyType()) {
                sky.renderAtmosphereSettings(new GuiCalls(renderer), x, w);
            } else if (totems != null && setting == totems.style) {
                String[] ids = new String[CustomTotemsModule.STYLES.length], names = new String[ids.length];
                for (int i = 0; i < ids.length; i++) {
                    ids[i] = "totem:" + CustomTotemsModule.STYLES[i][0];
                    names[i] = CustomTotemsModule.STYLES[i][1];
                }
                grid(totems.style, ids, names, x, w, 42, 42);
            } else if (swords != null && setting == swords.style) {
                String[] ids = new String[SwordSkinsModule.STYLES.length], names = new String[ids.length];
                for (int i = 0; i < ids.length; i++) {
                    ids[i] = "sword:" + SwordSkinsModule.STYLES[i][0];
                    names[i] = SwordSkinsModule.STYLES[i][1];
                }
                grid(swords.style, ids, names, x, w, 42, 42);
            } else if (capes != null && setting == capes.style) {
                CapesModule.Style[] all = CapesModule.Style.values();
                String[] ids = new String[all.length], names = new String[all.length];
                for (int i = 0; i < all.length; i++) {
                    ids[i] = "cape:" + all[i].name();
                    names[i] = all[i].label;
                }
                grid(capes.style, ids, names, x, w, 40, 64);
            }
        } catch (Throwable ignored) {
            // a missing picture must never break the settings card
        }
    }

    private static void grid(ModeSetting mode, String[] ids, String[] names, float x, float w, float cellW, float cellH) {
        float s = Math.max(0.75f, ImGui.getIO().getDisplaySizeY() / 720.0f);
        float cw = cellW * s, ch = cellH * s, gap = 6 * s;
        int cols = Math.max(1, (int) ((w + gap) / (cw + gap)));
        float startY = ImGui.getCursorPosY() + 4 * s;
        ImDrawList dl = ImGui.getWindowDrawList();
        float wx = ImGui.getWindowPosX(), wy = ImGui.getWindowPosY() - ImGui.getScrollY();
        String hovered = null;
        for (int i = 0; i < ids.length; i++) {
            float cx = x + (i % cols) * (cw + gap), cy = startY + (i / cols) * (ch + gap);
            ImGui.setCursorPos(cx, cy);
            ImGui.pushID(ids[i]);
            if (ImGui.invisibleButton("##pick", cw, ch)) {
                mode.set(names[i]);
            }
            boolean hover = ImGui.isItemHovered();
            ImGui.popID();
            boolean sel = mode.is(names[i]);
            float ax = wx + cx, ay = wy + cy;
            dl.addRectFilled(ax, ay, ax + cw, ay + ch, hover ? 0xFF2E2727 : 0xFF1C1718, 6 * s);
            ThemeImages.Texture t = texture(ids[i]);
            if (t != null) {
                float pad = 4 * s, iw = cw - pad * 2, ih = ch - pad * 2;
                float scale = Math.min(iw / t.width(), ih / t.height());
                float dw = t.width() * scale, dh = t.height() * scale;
                float ix = ax + (cw - dw) / 2, iy = ay + (ch - dh) / 2;
                dl.addImage(t.id(), ix, iy, ix + dw, iy + dh);
            }
            if (sel) {
                dl.addRect(ax, ay, ax + cw, ay + ch, GuiPalette.accent() | 0xFF000000, 6 * s, 0, 2 * s);
            } else if (hover) {
                dl.addRect(ax, ay, ax + cw, ay + ch, 0x40FFFFFF, 6 * s);
            }
            if (hover) {
                hovered = names[i];
            }
        }
        if (hovered != null) {
            ImGui.setTooltip(hovered);
        }
        int rows = (ids.length + cols - 1) / cols;
        ImGui.setCursorPos(x, startY + rows * (ch + gap) + 2 * s);
        ImGui.dummy(1, 1);
    }

    private static ThemeImages.Texture texture(String id) {
        ThemeImages.Texture t = TEXTURES.get(id);
        if (t != null || FAILED.containsKey(id)) {
            return t;
        }
        BufferedImage img = null;
        try {
            if (id.startsWith("totem:")) {
                try (InputStream in = SettingPreviews.class.getResourceAsStream("/assets/caesar/textures/item/totem/" + id.substring(6) + ".png")) {
                    img = in == null ? null : ImageIO.read(in);
                }
            } else if (id.startsWith("sword:")) {
                try (InputStream in = SettingPreviews.class.getResourceAsStream("/assets/caesar/textures/item/sword/" + id.substring(6) + ".png")) {
                    img = in == null ? null : ImageIO.read(in);
                    if (img != null && img.getHeight() > img.getWidth()) { // animated: first frame only
                        img = img.getSubimage(0, 0, img.getWidth(), img.getWidth());
                    }
                }
            } else if (id.startsWith("cape:")) {
                img = CapeTexture.preview(CapesModule.Style.valueOf(id.substring(5)));
            }
            if (img != null) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                ImageIO.write(img, "png", out);
                t = ThemeImages.decode(out.toByteArray(), "preview " + id, img.getWidth() <= 64);
            }
        } catch (Throwable ignored) {
            t = null;
        }
        if (t == null) {
            FAILED.put(id, true);
        } else {
            TEXTURES.put(id, t);
        }
        return t;
    }
}
