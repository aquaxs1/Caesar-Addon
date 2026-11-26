/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.event;

import net.caesar.client.event.Event;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@FunctionalInterface
@Environment(value=EnvType.CLIENT)
public interface Listener<E extends Event> {
    public void invoke(E var1);
}
