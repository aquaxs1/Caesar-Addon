/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.screen;

import java.nio.file.Path;
import java.util.List;
import net.caesar.client.config.HudTheme;
import net.caesar.client.config.ModuleConfigStore;
import net.caesar.client.config.ThemeStore;
import net.caesar.client.gui.clickgui.ClickGuiRenderer;
import net.caesar.client.imgui.ImGuiManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_11908;
import net.minecraft.class_2561;
import net.minecraft.class_332;
import net.minecraft.class_437;

@Environment(value=EnvType.CLIENT)
public final class ImGuiScreen
extends class_437 {
    private final ClickGuiRenderer clickGui = new ClickGuiRenderer();

    public ImGuiScreen() {
        super(class_2561.method_43470("CAESAR"));
    }

    @Override
    protected void method_25426() {
        super.method_25426();
        ImGuiManager.getInstance().activate(this.clickGui::render);
    }

    @Override
    public void method_25432() {
        super.method_25432();
        this.clickGui.handleEscape();
        ImGuiManager.getInstance().deactivate();
        ModuleConfigStore.getInstance().save();
        ThemeStore.get().save();
        HudTheme.get().save();
    }

    @Override
    public void method_25420(class_332 guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (ThemeStore.get().menuBlur.get()) {
            super.method_25420(guiGraphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void method_29638(List<Path> paths) {
        this.clickGui.onFilesDropped(paths);
    }

    @Override
    public void method_25394(class_332 graphics, int mouseX, int mouseY, float tickDelta) {
        ImGuiManager.getInstance().requestCursor(graphics);
    }

    @Override
    public boolean method_25404(class_11908 event) {
        if (event.comp_4795() == 256 && this.clickGui.handleEscape()) {
            return true;
        }
        return super.method_25404(event);
    }

    public boolean capturesKeys() {
        return this.clickGui.capturesKeys();
    }

    @Override
    public boolean method_25421() {
        return false;
    }
}
