/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.misc.automation;

import net.caesar.client.event.impl.PacketSendEvent;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2828;
import net.minecraft.class_9836;

@Environment(value=EnvType.CLIENT)
public final class AirStuckModule
extends ClientModule {
    public static volatile AirStuckModule active;

    public AirStuckModule() {
        super("air-stuck", "Air Stuck", "Freezes you in place, even mid-air.", ModuleCategory.DONUT);
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    @Override
    protected void onEnable() {
        active = this;
        this.on(PacketSendEvent.TYPE, this::onPacketSend);
    }

    @Override
    protected void onDisable() {
        active = null;
    }

    private void onPacketSend(PacketSendEvent event) {
        if (event.packet instanceof class_9836 || event.packet instanceof class_2828) {
            event.setCancelled(true);
        }
    }
}
