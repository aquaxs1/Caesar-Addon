package net.caesar.addon.advanced.modules;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.class_10789;
import net.minecraft.class_276;
import net.minecraft.class_287;
import net.minecraft.class_290;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_6367;
import net.minecraft.class_9799;
import net.minecraft.class_9801;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * The animated skies of Custom Sky: shaders that compute the whole sky (no pictures), drawn on a cube around the
 * camera. Shaders and renderer are ported from SoberClient by Violet (GPL-3.0); only its fully computed skies are used.
 */
final class SkyShaders {
    /** Name in the menu, shader id, fog colour (0xRRGGBB). */
    static final String[][] SKIES = {
        {"Aurora", "aurora", "081624"}, {"Galaxy", "galaxy", "080512"}, {"Anime", "anime", "B8E3FF"}, {"Storm", "storm", "172942"},
        {"Blood Moon", "bloodmoon", "330806"}, {"Petal Dusk", "petaldusk", "F2B39E"}, {"Event Horizon", "eventhorizon", "05030A"},
        {"Frost Halo", "frosthalo", "C7DEF7"}, {"Firefly Night", "fireflynight", "0B1C24"}, {"Candy Clouds", "candyclouds", "FFDBE6"},
        {"Nightshade", "nightshade", "0F061C"}, {"Phantom Mist", "phantommist", "26292E"}, {"Synthwave", "synthwave", "330D3D"},
        {"Black Hole", "blackhole", "05040B"}, {"Sakura", "sakura", "DB9EA8"}, {"Underwater", "underwater", "093852"}, {"Cyberpunk", "cyberpunk", "210D2B"}};
    private static final Map<String, RenderPipeline> PIPELINES = new HashMap<>();
    private static final Set<String> BROKEN = new HashSet<>();
    private static RenderPipeline upscale;
    private static class_6367 small;
    private static GpuBuffer cube;
    private static float time = 20.0f;
    private static long last;

    private SkyShaders() {
    }

    static String[] names() {
        String[] out = new String[SKIES.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = SKIES[i][0];
        }
        return out;
    }

    private static String[] of(String name) {
        for (String[] s : SKIES) {
            if (s[0].equals(name)) {
                return s;
            }
        }
        return SKIES[0];
    }

    static float[] fog(String name, float brightness) {
        int c = Integer.parseInt(of(name)[2], 16);
        return new float[] {Math.min(1, (c >> 16 & 0xFF) / 255.0f * brightness), Math.min(1, (c >> 8 & 0xFF) / 255.0f * brightness), Math.min(1, (c & 0xFF) / 255.0f * brightness)};
    }

    private static RenderPipeline pipeline(String id) {
        return PIPELINES.computeIfAbsent(id, k -> RenderPipeline.builder()
            .withUniform("DynamicTransforms", class_10789.field_60031)
            .withUniform("Projection", class_10789.field_60031)
            .withLocation(class_2960.method_60655("caesar", "pipeline/sky_" + k))
            .withVertexShader(class_2960.method_60655("caesar", "core/sky"))
            .withFragmentShader(class_2960.method_60655("caesar", "core/sky_" + k))
            .withDepthWrite(false)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withCull(false)
            .withVertexFormat(class_290.field_1592, VertexFormat.class_5596.field_27379)
            .build());
    }

    private static RenderPipeline upscale() {
        if (upscale == null) {
            upscale = RenderPipeline.builder()
                .withLocation(class_2960.method_60655("caesar", "pipeline/sky_upscale"))
                .withVertexShader("core/screenquad")
                .withFragmentShader("core/blit_screen")
                .withSampler("InSampler")
                .withDepthWrite(false)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withVertexFormat(class_290.field_60033, VertexFormat.class_5596.field_27379)
                .build();
        }
        return upscale;
    }

    /** Draws a sky into the main picture; false when its shader does not work here (the vanilla sky stays). */
    static boolean draw(String name, float brightness, float speed, int quality) {
        String id = of(name)[1];
        long now = System.nanoTime();
        if (last != 0) {
            time = (time + Math.min(0.25f, (now - last) / 1.0e9f) * speed) % 7200.0f;
        }
        last = now;
        if (BROKEN.contains(id)) {
            return false;
        }
        try {
            RenderPipeline p = pipeline(id);
            if (!RenderSystem.getDevice().precompilePipeline(p).isValid()) {
                BROKEN.add(id);
                return false;
            }
            class_276 target = class_310.method_1551().method_1522();
            if (quality >= 100) {
                pass(p, target.method_71639(), target.method_71640(), brightness);
                return true;
            }
            // computed skies cost a lot per pixel: drawn smaller, then scaled up
            int w = Math.max(1, target.field_1482 * quality / 100), h = Math.max(1, target.field_1481 * quality / 100);
            if (small == null) {
                small = new class_6367("Caesar animated sky", w, h, false);
            } else if (small.field_1482 != w || small.field_1481 != h) {
                small.method_1234(w, h);
            }
            pass(p, small.method_71639(), null, brightness);
            try (RenderPass up = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Caesar sky upscale", target.method_71639(), OptionalInt.empty())) {
                up.setPipeline(upscale());
                RenderSystem.bindDefaultUniforms(up);
                up.bindTexture("InSampler", small.method_71639(),
                    RenderSystem.getSamplerCache().method_75293(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false));
                up.draw(0, 3);
            }
            return true;
        } catch (RuntimeException e) {
            BROKEN.add(id);
            return false;
        }
    }

    private static void pass(RenderPipeline pipeline, GpuTextureView color, GpuTextureView depth, float brightness) {
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().method_71106(RenderSystem.getModelViewMatrix(),
            new Vector4f(time, brightness, 0.0f, 0.0f), new Vector3f(0.3f, 1.0f, 0.6f), new Matrix4f());
        GpuBuffer mesh = cube();
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (RenderPass pass = depth == null ? encoder.createRenderPass(() -> "Caesar animated sky", color, OptionalInt.empty())
            : encoder.createRenderPass(() -> "Caesar animated sky", color, OptionalInt.empty(), depth, OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setVertexBuffer(0, mesh);
            pass.draw(0, 36);
        }
    }

    private static GpuBuffer cube() {
        if (cube == null) {
            int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
            try (class_9799 bytes = class_9799.method_72201(36 * class_290.field_1592.getVertexSize())) {
                class_287 b = new class_287(bytes, VertexFormat.class_5596.field_27379, class_290.field_1592);
                for (int[] f : faces) {
                    for (int k : new int[] {0, 1, 2, 2, 3, 0}) {
                        int v = f[k];
                        b.method_22912((v & 1) == 0 ? -100 : 100, (v & 2) == 0 ? -100 : 100, (v & 4) == 0 ? -100 : 100);
                    }
                }
                try (class_9801 built = b.method_60800()) {
                    cube = RenderSystem.getDevice().createBuffer(() -> "Caesar sky cube", 32, built.method_60818());
                }
            }
        }
        return cube;
    }
}
