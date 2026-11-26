/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module;

import java.util.List;
import net.caesar.client.module.ClientModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public interface ModuleProvider {
    public String id();

    public List<ClientModule> createModules();
}
