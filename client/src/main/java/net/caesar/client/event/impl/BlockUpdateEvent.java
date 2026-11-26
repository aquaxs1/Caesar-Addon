/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.event.impl;

import net.caesar.client.event.Event;
import net.caesar.client.event.EventType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2338;
import net.minecraft.class_2680;

@Environment(value=EnvType.CLIENT)
public final class BlockUpdateEvent
extends Event {
    public static final EventType<BlockUpdateEvent> TYPE = new EventType("BlockUpdateEvent");
    public class_2338 pos;
    public class_2680 oldState;
    public class_2680 newState;
    private static final BlockUpdateEvent INSTANCE = new BlockUpdateEvent();

    private BlockUpdateEvent() {
    }

    public static void dispatch(class_2338 pos, class_2680 oldState, class_2680 newState) {
        if (!TYPE.hasPreListeners()) {
            return;
        }
        BlockUpdateEvent.INSTANCE.pos = pos;
        BlockUpdateEvent.INSTANCE.oldState = oldState;
        BlockUpdateEvent.INSTANCE.newState = newState;
        TYPE.dispatch(INSTANCE);
        BlockUpdateEvent.INSTANCE.pos = null;
        BlockUpdateEvent.INSTANCE.oldState = null;
        BlockUpdateEvent.INSTANCE.newState = null;
    }
}
