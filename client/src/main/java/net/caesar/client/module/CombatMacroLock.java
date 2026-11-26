/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module;

import net.caesar.client.module.ClientModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class CombatMacroLock {
    private static Object holder;

    private CombatMacroLock() {
    }

    public static boolean tryAcquire(Object owner) {
        ClientModule module;
        Object object = holder;
        if (object instanceof ClientModule && !(module = (ClientModule)object).isEnabled()) {
            holder = null;
        }
        if (holder == null || holder == owner) {
            holder = owner;
            return true;
        }
        return false;
    }

    public static void release(Object owner) {
        if (holder == owner) {
            holder = null;
        }
    }

    public static boolean heldByOther(Object owner) {
        ClientModule module;
        Object object = holder;
        if (object instanceof ClientModule && !(module = (ClientModule)object).isEnabled()) {
            holder = null;
        }
        return holder != null && holder != owner;
    }
}
