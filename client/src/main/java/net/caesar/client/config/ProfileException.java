/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.config;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class ProfileException
extends Exception {
    public ProfileException(String message) {
        super(message);
    }
}
