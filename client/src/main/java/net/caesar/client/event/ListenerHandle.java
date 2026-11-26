/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.event;

import java.util.function.Consumer;
import net.caesar.client.event.Event;
import net.caesar.client.event.EventPriority;
import net.caesar.client.event.EventType;
import net.caesar.client.event.Stage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public record ListenerHandle<E extends Event>(EventType<E> type, Stage stage, EventPriority priority, Object owner, Consumer<E> callback) {
    public void unregister() {
        this.type.unregister(this);
    }
}
