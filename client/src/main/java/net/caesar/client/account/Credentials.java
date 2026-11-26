/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.account;

import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
record Credentials(String name, UUID uuid, String accessToken, String secret) {
}
