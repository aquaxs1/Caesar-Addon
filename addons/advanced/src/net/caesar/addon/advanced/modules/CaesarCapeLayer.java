package net.caesar.addon.advanced.modules;

import net.minecraft.class_10055;
import net.minecraft.class_10201;
import net.minecraft.class_11659;
import net.minecraft.class_12249;
import net.minecraft.class_1802;
import net.minecraft.class_2960;
import net.minecraft.class_3883;
import net.minecraft.class_4587;
import net.minecraft.class_4608;
import net.minecraft.class_5599;
import net.minecraft.class_5602;
import net.minecraft.class_572;
import net.minecraft.class_591;
import net.minecraft.class_972;
import net.minecraft.class_9950;

/**
 * Draws the Caesar cape on your own player with its own cape model, so it no longer depends on the skin record that
 * other client mods (cape and cosmetics mods such as NoRisk) overwrite. The vanilla cape layer stays out of the way
 * for your player while this one draws (see CapeLayerMixin). Extends the vanilla cape layer so the 3D Character keeps it.
 */
public final class CaesarCapeLayer extends class_972 {
    private final class_572<class_10055> model;

    public CaesarCapeLayer(class_3883<class_10055, class_591> context, class_5599 models, class_10201 equipment) {
        super(context, models, equipment);
        this.model = new class_9950(models.method_32072(class_5602.field_52980));
    }

    @Override
    public void method_4177(class_4587 matrices, class_11659 queue, int light, class_10055 state, float limbAngle, float limbDistance) {
        class_2960 texture = CapesModule.capeFor(state);
        if (texture == null || state.field_53333) {
            return;
        }
        if (state.field_53418 != null && state.field_53418.method_31574(class_1802.field_8833)) {
            return; // an elytra takes the cape's place
        }
        matrices.method_22903();
        if (state.field_53418 != null && !state.field_53418.method_7960()) {
            matrices.method_46416(0.0f, -0.053125f, 0.06875f); // sit on the chestplate like the vanilla cape
        }
        queue.method_73489(this.model, state, matrices, class_12249.method_75982(texture), light, class_4608.field_21444, state.field_61821, null);
        matrices.method_22909();
    }
}
