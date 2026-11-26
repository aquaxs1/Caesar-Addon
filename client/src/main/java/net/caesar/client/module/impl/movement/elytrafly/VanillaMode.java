/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.movement.elytrafly;

import net.caesar.client.module.impl.movement.ElytraFlyModule;
import net.caesar.client.module.impl.movement.elytrafly.ElytraFlightMode;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class VanillaMode
extends ElytraFlightMode {
    public VanillaMode(ElytraFlyModule elytraFly) {
        super(elytraFly);
    }
}
