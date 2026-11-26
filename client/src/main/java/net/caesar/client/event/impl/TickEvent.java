/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.event.impl;

import net.caesar.client.event.Event;
import net.caesar.client.event.EventType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class TickEvent
extends Event {
    public static final EventType<TickEvent> TYPE = new EventType("TickEvent");
    private static final TickEvent INSTANCE = new TickEvent();

    private TickEvent() {
    }

    public static void dispatch() {
        TYPE.dispatch(INSTANCE);
    }

    public static void dispatchPost() {
        TYPE.dispatchPost(INSTANCE);
    }
}
