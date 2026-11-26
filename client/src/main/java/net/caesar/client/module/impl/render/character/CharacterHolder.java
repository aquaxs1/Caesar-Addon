/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.render.character;

import net.caesar.client.module.impl.render.character.WornCharacter;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public interface CharacterHolder {
    public WornCharacter caesar$character();

    public void caesar$setCharacter(WornCharacter var1);

    public float caesar$seat();

    public void caesar$setSeat(float var1);
}
