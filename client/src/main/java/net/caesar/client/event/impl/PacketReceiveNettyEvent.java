/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.event.impl;

import net.caesar.client.event.CancellableEvent;
import net.caesar.client.event.PooledCancellableEventType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2596;

@Environment(value=EnvType.CLIENT)
public final class PacketReceiveNettyEvent
extends CancellableEvent {
    public static final PooledCancellableEventType<PacketReceiveNettyEvent> TYPE = new PooledCancellableEventType<PacketReceiveNettyEvent>("PacketReceiveNettyEvent", PacketReceiveNettyEvent::new, 1024);
    public class_2596<?> packet;

    private PacketReceiveNettyEvent() {
    }

    public static boolean dispatchSync(class_2596<?> packet) {
        if (!TYPE.hasPreListeners()) {
            return false;
        }
        PacketReceiveNettyEvent event = (PacketReceiveNettyEvent)PacketReceiveNettyEvent.TYPE.pool.acquire();
        event.packet = packet;
        event.resetCancellation();
        try {
            TYPE.dispatch(event);
            boolean bl = event.isCancelled();
            return bl;
        }
        finally {
            event.packet = null;
            PacketReceiveNettyEvent.TYPE.pool.release(event);
        }
    }
}
