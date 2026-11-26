/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.util.pvp;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public record Rotation(float yaw, float pitch) {
}
