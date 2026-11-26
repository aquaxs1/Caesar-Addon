/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.render.world;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.caesar.client.module.impl.render.world.AtmosphereQuality;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_10789;
import net.minecraft.class_10799;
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
import org.lwjgl.BufferUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
final class AtmosphereShaderSky {
    static final String OFF = "Off";
    static final String SPACE = "Space";
    static final String NORTHERN_LIGHTS = "Northern Lights";
    static final String RINGED_PLANET = "Ringed Planet";
    static final String BLACK_HOLE = "Black Hole";
    private static final List<String> THEMES = List.of("Space", "Northern Lights", "Ringed Planet", "Black Hole");
    private static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
    private static final RenderPipeline PIPELINE = AtmosphereShaderSky.skyPipeline(-1);
    private static final RenderPipeline[] MOBILE_PIPELINES = new RenderPipeline[]{AtmosphereShaderSky.skyPipeline(0), AtmosphereShaderSky.skyPipeline(1), AtmosphereShaderSky.skyPipeline(2), AtmosphereShaderSky.skyPipeline(3)};
    private static final RenderPipeline COMPOSITE = RenderPipeline.builder(new RenderPipeline.Snippet[0]).withLocation(class_2960.method_60655("caesar", "pipeline/sky_theme_composite")).withVertexShader("core/screenquad").withFragmentShader(class_2960.method_60655("caesar", "core/sky_theme_composite")).withSampler("InSampler").withBlend(BlendFunction.TRANSLUCENT).withDepthWrite(false).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withCull(false).withVertexFormat(class_290.field_60033, VertexFormat.class_5596.field_27379).build();
    private static final int UNIFORM_SIZE = 112;
    private static final float CUBE = 10.0f;
    private static final int CUBE_INDICES = 36;
    private static final float MAX_STEP = 0.1f;
    private static final float TIME_WRAP = 4096.0f;
    private GpuBuffer cube;
    private GpuBuffer uniforms;
    private ByteBuffer uniformData;
    private class_6367 mobileTarget;
    private boolean mobileTargetFailed;
    private boolean invalidLogged;
    private float time;
    private long lastNanos;

    AtmosphereShaderSky() {
    }

    private static RenderPipeline skyPipeline(int mobileMode) {
        boolean offscreen = mobileMode >= 0;
        RenderPipeline.Builder builder = RenderPipeline.builder(class_10799.field_60125).withLocation(class_2960.method_60655("caesar", (String)(offscreen ? "pipeline/sky_theme_mobile_" + mobileMode : "pipeline/sky_theme"))).withVertexShader(class_2960.method_60655("caesar", "core/sky_theme")).withFragmentShader(class_2960.method_60655("caesar", "core/sky_theme")).withUniform("CaesarSky", class_10789.field_60031).withDepthWrite(false).withCull(false).withVertexFormat(class_290.field_1592, VertexFormat.class_5596.field_27382);
        if (offscreen) {
            builder.withShaderDefine("CAESAR_SKY_MODE", mobileMode);
        }
        return (offscreen ? builder.withoutBlend().withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST) : builder.withBlend(BlendFunction.TRANSLUCENT)).build();
    }

    boolean render(String theme, float visibility, float brightness, float speed, float stars, float effect, float band, int low, int high, int bandColor, int zenith, int horizon) {
        int height;
        RenderPipeline pipeline;
        int mode = THEMES.indexOf(theme);
        long now = System.nanoTime();
        float dt = this.lastNanos == 0L ? 0.0f : Math.min((float)(now - this.lastNanos) / 1.0E9f, 0.1f);
        this.lastNanos = now;
        this.time = (this.time + dt * speed) % 4096.0f;
        if (mode < 0 || visibility <= 0.002f) {
            return false;
        }
        GpuDevice device = RenderSystem.getDevice();
        boolean mobile = AtmosphereQuality.mobile();
        if (mobile && this.mobileTargetFailed) {
            return false;
        }
        RenderPipeline renderPipeline = pipeline = mobile ? MOBILE_PIPELINES[mode] : PIPELINE;
        if (!device.precompilePipeline(pipeline).isValid() || mobile && !device.precompilePipeline(COMPOSITE).isValid()) {
            if (!this.invalidLogged) {
                this.invalidLogged = true;
                LOGGER.warn("[Caesar] Atmosphere sky shader {} did not compile; using the gradient sky", (Object)pipeline.getFragmentShader());
            }
            return false;
        }
        class_276 target = class_310.method_1551().method_1522();
        if (target.field_1482 <= 0 || target.field_1481 <= 0) {
            return false;
        }
        int width = mobile ? AtmosphereQuality.skyWidth(target.field_1482, target.field_1481) : target.field_1482;
        int n = height = mobile ? AtmosphereQuality.skyHeight(target.field_1482, target.field_1481) : target.field_1481;
        if (this.cube == null) {
            this.cube = AtmosphereShaderSky.buildCube(device);
        }
        if (this.uniforms == null) {
            this.uniforms = device.createBuffer(() -> "Caesar sky theme settings", 136, 112L);
            this.uniformData = BufferUtils.createByteBuffer(112);
        }
        this.putVec(0, mode, visibility, this.time, brightness);
        this.putVec(16, stars, effect, band, (float)width / (float)target.field_1482);
        this.putColor(32, low);
        this.putColor(48, high);
        this.putColor(64, bandColor);
        this.putColor(80, zenith);
        this.putColor(96, horizon);
        CommandEncoder encoder = device.createCommandEncoder();
        encoder.writeToBuffer(this.uniforms.slice(), this.uniformData);
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().method_71106(RenderSystem.getModelViewStack(), new Vector4f(1.0f, 1.0f, 1.0f, 1.0f), new Vector3f(), new Matrix4f());
        RenderSystem.class_5590 indices = RenderSystem.getSequentialBuffer(VertexFormat.class_5596.field_27382);
        if (mobile) {
            try {
                if (this.mobileTarget == null) {
                    this.mobileTarget = new class_6367("Caesar mobile sky", width, height, false);
                } else if (this.mobileTarget.field_1482 != width || this.mobileTarget.field_1481 != height) {
                    this.mobileTarget.method_1234(width, height);
                }
                try (RenderPass pass = encoder.createRenderPass(() -> "Caesar mobile sky", this.mobileTarget.method_71639(), OptionalInt.of(0));){
                    this.drawSky(pass, pipeline, transforms, indices);
                }
                pass = encoder.createRenderPass(() -> "Caesar mobile sky composite", target.method_71639(), OptionalInt.empty());
                try {
                    pass.setPipeline(COMPOSITE);
                    pass.bindTexture("InSampler", this.mobileTarget.method_71639(), RenderSystem.getSamplerCache().method_75294(FilterMode.LINEAR));
                    pass.draw(0, 3);
                }
                finally {
                    if (pass != null) {
                        pass.close();
                    }
                }
                return true;
            }
            catch (RuntimeException failure) {
                this.mobileTargetFailed = true;
                this.releaseMobileTarget();
                LOGGER.warn("[Caesar] Mobile sky target unavailable; using the gradient sky", failure);
                return false;
            }
        }
        try (RenderPass pass = encoder.createRenderPass(() -> "Caesar sky theme", target.method_71639(), OptionalInt.empty(), target.method_71640(), OptionalDouble.empty());){
            this.drawSky(pass, pipeline, transforms, indices);
        }
        return true;
    }

    private void drawSky(RenderPass pass, RenderPipeline pipeline, GpuBufferSlice transforms, RenderSystem.class_5590 indices) {
        pass.setPipeline(pipeline);
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms", transforms);
        pass.setUniform("CaesarSky", this.uniforms.slice());
        pass.setVertexBuffer(0, this.cube);
        pass.setIndexBuffer(indices.method_68274(36), indices.method_31924());
        pass.drawIndexed(0, 0, 36, 1);
    }

    void close() {
        this.releaseMobileTarget();
        if (this.cube != null) {
            this.cube.close();
        }
        if (this.uniforms != null) {
            this.uniforms.close();
        }
        this.cube = null;
        this.uniforms = null;
        this.uniformData = null;
        this.lastNanos = 0L;
        this.mobileTargetFailed = false;
        this.invalidLogged = false;
    }

    private void releaseMobileTarget() {
        if (this.mobileTarget != null) {
            this.mobileTarget.method_1238();
            this.mobileTarget = null;
        }
    }

    private void putVec(int offset, float x, float y, float z, float w) {
        this.uniformData.putFloat(offset, x);
        this.uniformData.putFloat(offset + 4, y);
        this.uniformData.putFloat(offset + 8, z);
        this.uniformData.putFloat(offset + 12, w);
    }

    private void putColor(int offset, int rgb) {
        this.putVec(offset, (float)(rgb >> 16 & 0xFF) / 255.0f, (float)(rgb >> 8 & 0xFF) / 255.0f, (float)(rgb & 0xFF) / 255.0f, 1.0f);
    }

    private static GpuBuffer buildCube(GpuDevice device) {
        try (class_9799 bytes = new class_9799(24 * class_290.field_1592.getVertexSize());){
            class_287 builder = new class_287(bytes, VertexFormat.class_5596.field_27382, class_290.field_1592);
            float s = 10.0f;
            AtmosphereShaderSky.face(builder, s, -s, -s, s, s, -s, s, s, s, s, -s, s);
            AtmosphereShaderSky.face(builder, -s, -s, s, -s, s, s, -s, s, -s, -s, -s, -s);
            AtmosphereShaderSky.face(builder, -s, s, -s, -s, s, s, s, s, s, s, s, -s);
            AtmosphereShaderSky.face(builder, -s, -s, s, -s, -s, -s, s, -s, -s, s, -s, s);
            AtmosphereShaderSky.face(builder, s, -s, s, s, s, s, -s, s, s, -s, -s, s);
            AtmosphereShaderSky.face(builder, -s, -s, -s, -s, s, -s, s, s, -s, s, -s, -s);
            class_9801 mesh = builder.method_60800();
            try {
                GpuBuffer gpuBuffer = device.createBuffer(() -> "Caesar sky theme cube", 32, mesh.method_60818());
                if (mesh != null) {
                    mesh.close();
                }
                return gpuBuffer;
            }
            catch (Throwable throwable) {
                if (mesh != null) {
                    try {
                        mesh.close();
                    }
                    catch (Throwable throwable2) {
                        throwable.addSuppressed(throwable2);
                    }
                }
                throw throwable;
            }
        }
    }

    private static void face(class_287 builder, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        builder.method_22912(ax, ay, az);
        builder.method_22912(bx, by, bz);
        builder.method_22912(cx, cy, cz);
        builder.method_22912(dx, dy, dz);
    }
}
