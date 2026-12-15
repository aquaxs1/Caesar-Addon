package net.caesar.addon.advanced.mixin;

import net.anubis.client.gui.ClickGuiRenderer;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.setting.Setting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the Settings tab and the HUD tab additions draw with the menu's own card, rows and switches. */
@Mixin(value = ClickGuiRenderer.class, remap = false)
public interface ClickGuiInvoker {
    @Invoker("beginCard")
    float[] caesar$beginCard(String id, float alpha, float view);

    @Invoker("endCard")
    void caesar$endCard();

    @Invoker("sectionLabel")
    void caesar$sectionLabel(String text, float x);

    @Invoker("settingRows")
    void caesar$settingRows(float x, float w, Setting... settings);

    @Invoker("renderSetting")
    void caesar$renderSetting(ClientModule module, Setting setting, float x, float w);

    @Invoker("renderInlineModuleToggle")
    void caesar$moduleToggle(ClientModule module, float x, float w);

    @Invoker("drawCaesarTitle")
    static void caesar$title(String text, float x, float y, boolean guard) {
        throw new AssertionError();
    }
}
