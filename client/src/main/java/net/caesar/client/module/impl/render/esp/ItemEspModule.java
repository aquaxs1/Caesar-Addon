/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.render.esp;

import net.caesar.client.event.EventHandler;
import net.caesar.client.event.impl.Render3DEvent;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.ItemColorListSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.caesar.client.util.perf.MobilePerformance;
import net.caesar.client.util.render.TracerEngine;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1297;
import net.minecraft.class_1542;
import net.minecraft.class_1792;
import net.minecraft.class_243;
import net.minecraft.class_310;

@Environment(value=EnvType.CLIENT)
public final class ItemEspModule
extends ClientModule {
    private static ItemEspModule instance;
    private final NumberSetting sRange = this.addSetting("range", new NumberSetting("Range", 128.0f, 10.0f, 512.0f).step(1.0f));
    private final BooleanSetting sOutline = this.addSetting("outline", new BooleanSetting("Outline", true));
    private final BooleanSetting sTracers = this.addSetting("tracers", new BooleanSetting("Tracers", false));
    private final ItemColorListSetting sItemColors = this.addSetting(ItemColorListSetting.createDefault());

    public ItemEspModule() {
        super("item-esp", "Item ESP", "Highlights selected dropped items with model outlines and tracers.", ModuleCategory.RENDER);
        instance = this;
    }

    public static boolean shouldGlow(class_1297 entity) {
        class_1542 item;
        ItemEspModule module = instance;
        if (module == null || !module.isEnabled() || !module.sOutline.get()) {
            return false;
        }
        return entity instanceof class_1542 && module.wants(item = (class_1542)entity, 1.0f);
    }

    public static int glowColor(class_1297 entity) {
        ItemEspModule module = instance;
        if (module == null || !(entity instanceof class_1542)) {
            return 0xFFFFFF;
        }
        class_1542 item = (class_1542)entity;
        return module.sItemColors.colorArgb(item.method_6983().method_7909()) & 0xFFFFFF;
    }

    private boolean wants(class_1542 item, float partialTick) {
        if (item.method_31481()) {
            return false;
        }
        class_1792 kind = item.method_6983().method_7909();
        if (!this.sItemColors.isEnabled(kind)) {
            return false;
        }
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null) {
            return true;
        }
        float range = Math.max(1.0f, this.sRange.get());
        return item.method_30950(partialTick).method_1025(mc.field_1724.method_5836(partialTick)) <= (double)range * (double)range;
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        if (!this.sTracers.get() || !this.sItemColors.hasAnyEnabled()) {
            return;
        }
        class_310 mc = class_310.method_1551();
        if (mc.field_1687 == null) {
            return;
        }
        if (MobilePerformance.active()) {
            class_243 eye = mc.field_1724 == null ? null : mc.field_1724.method_5836(event.partialTick);
            float range = Math.max(1.0f, this.sRange.get());
            double rangeSq = (double)range * (double)range;
            for (class_1297 entity : mc.field_1687.method_18112()) {
                class_1792 kind;
                class_1542 item;
                if (!(entity instanceof class_1542) || (item = (class_1542)entity).method_31481() || !this.sItemColors.isEnabled(kind = item.method_6983().method_7909())) continue;
                class_243 pos = item.method_30950(event.partialTick);
                if (eye != null && !(pos.method_1025(eye) <= rangeSq)) continue;
                TracerEngine.draw(pos, this.sItemColors.colorArgb(kind));
            }
            return;
        }
        for (class_1297 entity : mc.field_1687.method_18112()) {
            class_1542 item;
            if (!(entity instanceof class_1542) || !this.wants(item = (class_1542)entity, event.partialTick)) continue;
            class_243 pos = item.method_30950(event.partialTick);
            TracerEngine.draw(pos, this.sItemColors.colorArgb(item.method_6983().method_7909()));
        }
    }
}
