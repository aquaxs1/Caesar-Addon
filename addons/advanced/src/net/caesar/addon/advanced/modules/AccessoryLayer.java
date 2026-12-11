package net.caesar.addon.advanced.modules;

import net.minecraft.class_10055;
import net.minecraft.class_11659;
import net.minecraft.class_3883;
import net.minecraft.class_3887;
import net.minecraft.class_4587;
import net.minecraft.class_591;

/** Player render layer that draws the Wings & Crown accessories. Added to every player renderer by AccessoryLayerMixin. */
public final class AccessoryLayer extends class_3887<class_10055, class_591> {
    public AccessoryLayer(class_3883<class_10055, class_591> context) {
        super(context);
    }

    @Override
    public void method_4199(class_4587 matrices, class_11659 queue, int light, class_10055 state, float limbAngle, float limbDistance) {
        WingsCrownModule.render(this.method_17165(), state, matrices, queue, light);
    }
}
