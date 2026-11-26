/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.module.impl.render.character.CharacterHolder;
import net.caesar.client.module.impl.render.character.WornCharacter;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_10055;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_10055.class})
public abstract class MixinCharacterAvatarRenderState
implements CharacterHolder {
    @Unique
    private WornCharacter caesar$character;
    @Unique
    private float caesar$seat;

    @Override
    public WornCharacter caesar$character() {
        return this.caesar$character;
    }

    @Override
    public void caesar$setCharacter(WornCharacter character) {
        this.caesar$character = character;
    }

    @Override
    public float caesar$seat() {
        return this.caesar$seat;
    }

    @Override
    public void caesar$setSeat(float knee) {
        this.caesar$seat = knee;
    }
}
