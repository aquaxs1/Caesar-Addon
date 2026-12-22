package net.caesar.addon.advanced.modules;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_10055;
import net.minecraft.class_11659;
import net.minecraft.class_12249;
import net.minecraft.class_1921;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_4587;
import net.minecraft.class_4608;
import net.minecraft.class_591;
import net.minecraft.class_9334;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Wings & Crown: wings on your back and a crown with glowing gems on your head. While you wear an elytra the elytra shows
 * instead of the wings. Only you see them. Ported from the Custom Accessories module of SoberClient by Violet (GPL-3.0).
 */
public final class WingsCrownModule extends ClientModule {
    private static final class_1921 LAYER = class_12249.method_75994(class_2960.method_60655("caesar", "textures/models/accessory_white.png"));
    private static final int FULL_BRIGHT = 15728880;
    private static volatile WingsCrownModule instance;

    private final BooleanSetting wings = this.addSetting("wings", new BooleanSetting("Wings", true));
    private final ModeSetting wingStyle = this.addSetting("wing-style", new ModeSetting("Wing Style", "Caesar", "Caesar", "Angel", "Demon", "Butterfly", "Energy"));
    private final NumberSetting wingSize = this.addSetting("wing-size", new NumberSetting("Wing Size (%)", 100.0f, 60.0f, 140.0f).step(5.0f));
    private final BooleanSetting animate = this.addSetting("wing-animation", new BooleanSetting("Wing Animation", true));
    private final BooleanSetting crown = this.addSetting("crown", new BooleanSetting("Crown", true));
    private final ModeSetting crownStyle = this.addSetting("crown-style", new ModeSetting("Crown Style", "Caesar", "Caesar", "Royal", "Halo", "Laurel", "Horns", "Ice", "Cat Ears"));
    private final ColorSetting crownColor = this.addSetting("crown-color", new ColorSetting("Crown Color", 0xFFE6B84A));
    private final ColorSetting gemColor = this.addSetting("gem-color", new ColorSetting("Gem Color", 0xFFD4373F));

    private final AccessoryMesh mesh = new AccessoryMesh();
    private final Map<Integer, Baked[]> wingCache = new HashMap<>();
    private Baked crownMesh;
    private String bakedStyle, bakedWings;
    private float bakedSize = -1.0f;
    private int bakedAccent, crownAccent, crownMetal;

    public WingsCrownModule() {
        super("wings-crown", "Wings & Crown", "Wings on your back and a crown on your head. With an elytra on, the elytra shows instead of the wings. Only you see them.", ModuleCategory.VISUALS);
        this.wingStyle.visibleWhen(this.wings::get);
        this.wingSize.visibleWhen(this.wings::get);
        this.animate.visibleWhen(this.wings::get);
        this.crownColor.visibleWhen(this.crown::get);
        this.crownStyle.visibleWhen(this.crown::get);
        instance = this;
    }

    private static boolean self(class_10055 state) {
        class_310 mc = class_310.method_1551();
        return mc.field_1724 != null && state.field_53528 == mc.field_1724.method_5628();
    }

    private static boolean wearsElytra(class_10055 state) {
        return state.field_53418 != null && state.field_53418.method_57826(class_9334.field_54197);
    }

    /** Called by the player render layer (AccessoryLayer) for every player that is drawn. */
    public static void render(class_591 model, class_10055 state, class_4587 matrices, class_11659 queue, int light) {
        WingsCrownModule module = instance;
        if (module == null || !module.isEnabled() || state.field_53333 || state.field_53542 || !self(state)) {
            return;
        }
        int accent = 0xFF000000 | module.gemColor.rgb();
        if (module.wings.get() && !wearsElytra(state)) {
            float raw = state.field_53411 ? Math.max(0.0f, Math.min(1.0f, (-state.field_53417 - 0.2618f) / 1.309f)) : 0.0f;
            int step = Math.round(raw * 40.0f);
            float spread = step / 40.0f;
            float size = module.wingSize.get() / 100.0f;
            String kind = module.wingStyle.get();
            if (size != module.bakedSize || !kind.equals(module.bakedWings) || accent != module.bakedAccent) {
                module.wingCache.clear();
                module.bakedSize = size;
                module.bakedWings = kind;
                module.bakedAccent = accent;
            }
            Baked[] pair = module.wingCache.computeIfAbsent(step, key -> new Baked[] {
                Baked.of(module.mesh.reset(), m -> wing(m, kind, 1, spread, size, accent)),
                Baked.of(module.mesh.reset(), m -> wing(m, kind, -1, spread, size, accent))
            });
            float flap = module.animate.get() ? (float) Math.sin(state.field_53328 * ("Butterfly".equals(kind) ? 0.22f : 0.09f)) * ("Butterfly".equals(kind) ? 0.2f : 0.05f) * (1.0f - spread) : 0.0f;
            matrices.method_22903();
            model.field_3391.method_22703(matrices);
            matrices.method_22905(0.0625f, 0.0625f, 0.0625f);
            for (int side = 1; side >= -1; side -= 2) {
                matrices.method_22903();
                matrices.method_46416(side * 1.6f, 2.4f, 2.3f);
                matrices.method_22907(new Quaternionf().rotationY(-flap * side));
                matrices.method_46416(-side * 1.6f, -2.4f, -2.3f);
                pair[side == 1 ? 0 : 1].submit(matrices, queue, light);
                matrices.method_22909();
            }
            matrices.method_22909();
        }
        if (module.crown.get()) {
            int metal = 0xFF000000 | module.crownColor.rgb();
            String style = module.crownStyle.get();
            if (module.crownMesh == null || module.crownAccent != accent || module.crownMetal != metal || !style.equals(module.bakedStyle)) {
                float[] tris = "Royal".equals(style) ? AccessoryMesh.load("models/hats/crown.bin") : "Halo".equals(style) ? AccessoryMesh.load("models/hats/halo.bin") : null;
                if (tris != null) {
                    boolean halo = "Halo".equals(style);
                    module.crownMesh = Baked.of(new AccessoryMesh(), m -> m.triangles(tris, metal, halo));
                } else {
                    module.crownMesh = Baked.of(new AccessoryMesh(), m -> {
                        switch (style) {
                            case "Laurel" -> m.laurel(metal, accent);
                            case "Horns" -> m.horns(metal, accent);
                            case "Ice" -> m.ice(metal, accent);
                            case "Cat Ears" -> m.catEars(metal, accent);
                            default -> m.crown(new Matrix4f(), accent, metal);
                        }
                    });
                }
                module.crownAccent = accent;
                module.crownMetal = metal;
                module.bakedStyle = style;
            }
            matrices.method_22903();
            model.field_3398.method_22703(matrices);
            matrices.method_22905(0.0625f, 0.0625f, 0.0625f);
            module.crownMesh.submit(matrices, queue, light);
            matrices.method_22909();
        }
    }

    private static void wing(AccessoryMesh m, String style, int side, float spread, float size, int accent) {
        switch (style) {
            case "Angel" -> m.angelWing(side, spread, size, accent);
            case "Demon" -> m.demonWing(side, spread, size, accent);
            case "Butterfly" -> m.butterflyWing(side, spread, size, accent);
            case "Energy" -> m.energyWing(side, spread, size, accent);
            default -> m.wing(new Matrix4f(), side, spread, 0.0f, size, accent);
        }
    }

    private record Baked(float[] positions, float[] normals, int[] colors, boolean[] glow, int quads) {
        static Baked of(AccessoryMesh mesh, Consumer<AccessoryMesh> build) {
            build.accept(mesh);
            int quads = mesh.quads;
            return new Baked(Arrays.copyOf(mesh.positions, quads * 12), Arrays.copyOf(mesh.normals, quads * 3), Arrays.copyOf(mesh.colors, quads), Arrays.copyOf(mesh.glow, quads), quads);
        }

        void submit(class_4587 matrices, class_11659 queue, int light) {
            queue.method_73483(matrices, LAYER, (entry, consumer) -> {
                for (int q = 0; q < this.quads; q++) {
                    int packed = this.glow[q] ? FULL_BRIGHT : light;
                    float nx = this.normals[q * 3], ny = this.normals[q * 3 + 1], nz = this.normals[q * 3 + 2];
                    for (int k = 0; k < 4; k++) {
                        int o = q * 12 + k * 3;
                        consumer.method_56824(entry, this.positions[o], this.positions[o + 1], this.positions[o + 2])
                            .method_39415(this.colors[q])
                            .method_22913(0.5f, 0.5f)
                            .method_22922(class_4608.field_21444)
                            .method_60803(packed)
                            .method_60831(entry, nx, ny, nz);
                    }
                }
            });
        }
    }
}
