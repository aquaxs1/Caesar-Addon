/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.event;

import java.util.function.Supplier;
import net.caesar.client.event.Event;
import net.caesar.client.event.EventPool;
import net.caesar.client.event.EventType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public class PooledEventType<E extends Event>
extends EventType<E> {
    public final EventPool<E> pool;

    public PooledEventType(Supplier<E> factory, int capacity) {
        this.pool = new EventPool<E>(factory, capacity);
    }

    public PooledEventType(String name, Supplier<E> factory, int capacity) {
        super(name);
        this.pool = new EventPool<E>(factory, capacity);
    }
}
