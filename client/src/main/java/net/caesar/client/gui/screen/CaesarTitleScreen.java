/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.screen;

import net.caesar.client.config.ThemeStore;
import net.caesar.client.gui.screen.MainMenuRenderer;
import net.caesar.client.imgui.ImGuiManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_332;
import net.minecraft.class_442;

@Environment(value=EnvType.CLIENT)
public final class CaesarTitleScreen
extends class_442 {
    private final MainMenuRenderer menu = new MainMenuRenderer(this);

    public static boolean enabled() {
        return ThemeStore.get().customMainMenu.get();
    }

    @Override
    protected void method_25426() {
        ImGuiManager.getInstance().activate(this.menu::render);
    }

    @Override
    public void method_25393() {
    }

    @Override
    public boolean method_25404(class_11908 event) {
        return this.menu.keyPressed(event.comp_4795()) || super.method_25404(event);
    }

    @Override
    public boolean method_25402(class_11909 event, boolean doubleClick) {
        return false;
    }

    @Override
    public void method_25432() {
        super.method_25432();
        ImGuiManager.getInstance().deactivate();
    }

    @Override
    public void method_25420(class_332 graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void method_25394(class_332 graphics, int mouseX, int mouseY, float partialTick) {
        ImGuiManager.getInstance().requestCursor(graphics);
        graphics.method_73199();
    }

    @Override
    public boolean method_25422() {
        return false;
    }

    @Override
    public boolean method_25421() {
        return false;
    }
}
