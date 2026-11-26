/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu;

import imgui.ImDrawList;
import net.caesar.client.gui.mainmenu.MenuAction;
import net.caesar.client.gui.mainmenu.RomanIcons;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class MenuIcons {
    private MenuIcons() {
    }

    public static void draw(ImDrawList dl, MenuAction action, float cx, float cy, float r, int color, float th) {
        switch (action) {
            case LANGUAGE: {
                MenuIcons.globe(dl, cx, cy, r, color, th);
                break;
            }
            case ACCESSIBILITY: {
                MenuIcons.figure(dl, cx, cy, r, color, th);
                break;
            }
            case CAESAR: {
                MenuIcons.ankh(dl, cx, cy, r, color, th);
                break;
            }
            case MODS: {
                MenuIcons.folder(dl, cx, cy, r, color, th);
                break;
            }
            case ACCOUNTS: {
                MenuIcons.person(dl, cx, cy, r, color, th);
                break;
            }
            case CREDITS: {
                MenuIcons.scroll(dl, cx, cy, r, color, th);
                break;
            }
            default: {
                dl.addCircleFilled(cx, cy, r * 0.25f, color, 12);
            }
        }
    }

    public static void person(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        RomanIcons.person(imDrawList, f, f2, f3, n, f4);
    }

    public static void ankh(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        RomanIcons.standard(imDrawList, f, f2, f3, n, f4);
    }

    public static void globe(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        RomanIcons.globe(imDrawList, f, f2, f3, n, f4);
    }

    public static void figure(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        RomanIcons.figure(imDrawList, f, f2, f3, n, f4);
    }

    public static void folder(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        RomanIcons.folder(imDrawList, f, f2, f3, n, f4);
    }

    public static void scroll(ImDrawList imDrawList, float f, float f2, float f3, int n, float f4) {
        RomanIcons.scroll(imDrawList, f, f2, f3, n, f4);
    }

    public static void ellipse(ImDrawList dl, float cx, float cy, float rx, float ry, int color, float th) {
        dl.pathClear();
        int segments = 28;
        for (int i = 0; i < segments; ++i) {
            float ang = (float)((double)i * Math.PI * 2.0 / (double)segments);
            dl.pathLineTo(cx + (float)Math.cos(ang) * rx, cy + (float)Math.sin(ang) * ry);
        }
        dl.pathStroke(color, 1, th);
    }
}
