/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.mixin;

import net.caesar.client.gui.mainmenu.panels.MultiplayerOverlay;
import net.caesar.client.gui.screen.CaesarTitleScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_437;
import net.minecraft.class_500;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(value=EnvType.CLIENT)
@Mixin(value={class_500.class})
public abstract class MixinMenusJoinMultiplayerScreen
extends class_437 {
    @Unique
    private MultiplayerOverlay caesar$overlay;

    protected MixinMenusJoinMultiplayerScreen(class_2561 title) {
        super(title);
    }

    @Inject(method={"method_25426"}, at={@At(value="TAIL")})
    private void caesar$addOverlay(CallbackInfo ci) {
        MultiplayerOverlay multiplayerOverlay = this.caesar$overlay = CaesarTitleScreen.enabled() ? new MultiplayerOverlay((class_500)((Object)this)) : null;
        if (this.caesar$overlay != null) {
            this.caesar$overlay.show();
        }
    }

    @Inject(method={"method_48640"}, at={@At(value="TAIL")})
    private void caesar$showOverlay(CallbackInfo ci) {
        if (this.caesar$overlay != null) {
            this.caesar$overlay.show();
        }
    }

    @Inject(method={"method_25432"}, at={@At(value="TAIL")})
    private void caesar$hideOverlay(CallbackInfo ci) {
        if (this.caesar$overlay != null) {
            this.caesar$overlay.hide();
        }
    }

    @Inject(method={"method_25404"}, at={@At(value="HEAD")}, cancellable=true)
    private void caesar$overlayKeys(class_11908 event, CallbackInfoReturnable<Boolean> cir) {
        if (this.caesar$overlay != null && this.caesar$overlay.keyPressed(event.comp_4795())) {
            cir.setReturnValue(true);
        }
    }

    @Override
    public boolean method_25402(class_11909 event, boolean doubleClick) {
        return this.caesar$takesPointer() || super.method_25402(event, doubleClick);
    }

    @Override
    public boolean method_25406(class_11909 event) {
        return this.caesar$takesPointer() || super.method_25406(event);
    }

    @Override
    public boolean method_25403(class_11909 event, double dragX, double dragY) {
        return this.caesar$takesPointer() || super.method_25403(event, dragX, dragY);
    }

    @Override
    public boolean method_25401(double mouseX, double mouseY, double scrollX, double scrollY) {
        return this.caesar$takesPointer() || super.method_25401(mouseX, mouseY, scrollX, scrollY);
    }

    @Unique
    private boolean caesar$takesPointer() {
        return this.caesar$overlay != null && this.caesar$overlay.takesPointer();
    }
}
