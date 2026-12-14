package net.caesar.addon.advanced.modules;

import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1799;
import net.minecraft.class_239;
import net.minecraft.class_310;
import net.minecraft.class_746;
import net.minecraft.class_7923;

/**
 * Auto Mine: keeps mining the block under your crosshair, as if you held the attack button. You still aim yourself;
 * it lets go in menus, when you look at no block, or when the tool is about to break.
 */
public final class AutoMineModule extends ClientModule {
    private final BooleanSetting onlyTools = this.addSetting("only-tools", new BooleanSetting("Only With Tools", true));
    private final NumberSetting saveTool = this.addSetting("save-tool", new NumberSetting("Stop Below Durability", 10.0f, 0.0f, 200.0f).step(1.0f));
    private boolean holding;

    public AutoMineModule() {
        super("auto-mine", "Auto Mine", "Keeps mining the block under your crosshair as if you held left click. Lets go in menus, without a block in sight or when your tool is almost broken.", ModuleCategory.MISC);
    }

    @Override
    protected void onDisable() {
        this.release();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        boolean mine = me != null && mc.field_1755 == null && mc.field_1765 != null
            && mc.field_1765.method_17783() == class_239.class_240.field_1332 && this.toolOk(me.method_6047());
        if (mine) {
            mc.field_1690.field_1886.method_23481(true);
            this.holding = true;
        } else {
            this.release();
        }
    }

    private boolean toolOk(class_1799 stack) {
        if (stack.method_7963() && stack.method_7936() - stack.method_7919() <= Math.round(this.saveTool.get())) {
            return false;
        }
        if (!this.onlyTools.get()) {
            return true;
        }
        String path = class_7923.field_41178.method_10221(stack.method_7909()).method_12832();
        return path.endsWith("_pickaxe") || path.endsWith("_shovel") || path.endsWith("_axe") || path.endsWith("_hoe") || path.equals("shears");
    }

    private void release() {
        if (this.holding) {
            this.holding = false;
            class_310.method_1551().field_1690.field_1886.method_23481(false);
        }
    }
}
