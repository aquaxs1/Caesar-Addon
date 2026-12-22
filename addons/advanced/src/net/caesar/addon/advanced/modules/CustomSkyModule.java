package net.caesar.addon.advanced.modules;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.ModuleToggleEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.impl.render.AtmosphereModule;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1011;
import net.minecraft.class_10789;
import net.minecraft.class_12076;
import net.minecraft.class_12137;
import net.minecraft.class_156;
import net.minecraft.class_276;
import net.minecraft.class_287;
import net.minecraft.class_2874;
import net.minecraft.class_290;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_4184;
import net.minecraft.class_638;
import net.minecraft.class_9799;
import net.minecraft.class_9801;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/**
 * Replaces the sky with panoramas: one for the day and one for the night, blended at dusk and dawn. Four skies are built
 * in (painted on a background thread when first picked); your own go in config/caesar/skies as equirectangular PNGs (2:1,
 * the middle of the picture faces north). The sun and moon and the sunset glow stay unless turned off, the fog follows
 * the sky's horizon so far land blends in, and the night sky turns slowly with the time of day. Only you see it.
 */
public final class CustomSkyModule extends ClientModule {
    static final String VANILLA = "Vanilla";
    private static final float PI = (float) Math.PI;
    private static final int RINGS = 48;
    private static final int SEGMENTS = 96;
    private static final float RADIUS = 100.0f;
    private static final int HORIZON_STEPS = 64;
    private static final int MAX_WIDTH = 4096;
    private static final ExecutorService PAINTER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Caesar Sky Painter");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    private static volatile CustomSkyModule active;
    private static RenderPipeline pipeline;

    static final String ATMOSPHERE = "Atmosphere", PICTURES = "Pictures", ANIMATED = "Animated";
    private final ModeSetting skyType = this.addSetting("sky-type", new ModeSetting("Sky Type", ATMOSPHERE, ATMOSPHERE, ANIMATED, PICTURES));
    private final BooleanSetting shaderFixed = this.addSetting("atmosphere-shader-fixed", new BooleanSetting("Atmosphere Shader Fixed", false));
    private final ModeSetting animatedSky = this.addSetting("animated-sky", new ModeSetting("Animated Sky", "Aurora", SkyShaders.names()));
    private final NumberSetting animatedSpeed = this.addSetting("animated-speed", new NumberSetting("Animation Speed (%)", 100.0f, 0.0f, 300.0f).step(10.0f));
    private final NumberSetting animatedQuality = this.addSetting("animated-quality", new NumberSetting("Sky Quality (%)", 60.0f, 25.0f, 100.0f).step(5.0f));
    private final ModeSetting daySky = this.addSetting("day-sky", new ModeSetting("Day Sky", SkyPainter.CLEAR_DAY, modes(SkyPainter.CLEAR_DAY)));
    private final ModeSetting nightSky = this.addSetting("night-sky", new ModeSetting("Night Sky", SkyPainter.STARRY_NIGHT, modes(SkyPainter.STARRY_NIGHT)));
    private final NumberSetting brightness = this.addSetting("brightness", new NumberSetting("Brightness (%)", 100.0f, 30.0f, 150.0f).step(5.0f));
    private final BooleanSetting turn = this.addSetting("turn", new BooleanSetting("Turn Night Sky", true));
    private final BooleanSetting sunMoon = this.addSetting("sun-moon", new BooleanSetting("Sun And Moon", true));
    private final BooleanSetting glow = this.addSetting("glow", new BooleanSetting("Sunset Glow", true));
    private final BooleanSetting matchFog = this.addSetting("fog", new BooleanSetting("Match Fog", true));
    private final BooleanSetting inEnd = this.addSetting("end", new BooleanSetting("Night Sky In The End", false));
    private final ActionSetting openFolder = this.addSetting("open-folder", new ActionSetting("Open Sky Folder", this::openFolder));
    private final ActionSetting reload = this.addSetting("reload", new ActionSetting("Reload Images", this::reloadImages));

    // render thread only
    private final Map<String, Sky> skies = new HashMap<>();
    private GpuBuffer mesh;
    private int meshIndices;
    private Sky day;
    private Sky night;
    private boolean dayReady;
    private boolean nightReady;
    private boolean overworld;
    private float nightShare;
    private float dayLight = 1.0f;
    private float rainDim = 1.0f;
    private float angle;
    private int sunrise;
    private float sunSide = 1.0f;
    private volatile boolean atmosphereTurnedOn;
    private boolean ownsAtmosphere;

    public CustomSkyModule() {
        super("custom-sky", "Custom Sky", "Atmosphere: the Caesar sky with stars, milky way, aurora and glowing sun and moon. Animated: 17 moving skies such as Galaxy, Sakura or Black Hole. Pictures: panorama skies for day and night, built in or your own PNGs. Only you see it.", ModuleCategory.VISUALS);
        this.shaderFixed.visibleWhen(() -> false);
        for (Object o : this.settings()) {
            if (o != this.skyType && o != this.shaderFixed && o instanceof net.anubis.client.module.setting.Setting st && !SettingOrder.general(st)) {
                st.visibleWhen(() -> this.skyType.is(PICTURES));
            }
        }
        this.animatedSky.visibleWhen(() -> this.skyType.is(ANIMATED));
        this.animatedSpeed.visibleWhen(() -> this.skyType.is(ANIMATED));
        this.animatedQuality.visibleWhen(() -> this.skyType.is(ANIMATED));
        this.brightness.visibleWhen(() -> !this.skyType.is(ATMOSPHERE));
        this.matchFog.visibleWhen(() -> !this.skyType.is(ATMOSPHERE));
        this.skyType.onChange(this::applyType);
    }

    public ModeSetting skyType() {
        return this.skyType;
    }

    private static AtmosphereModule atmosphere() {
        return net.anubis.client.module.ModuleRegistry.get(AtmosphereModule.class);
    }

    private void applyType() {
        if (this.isEnabled()) {
            this.onEnable();
        }
    }

    /** The old separate Atmosphere module is on: Custom Sky takes it over in Atmosphere mode (Caesar Client). */
    public void adoptAtmosphere() {
        this.skyType.set(ATMOSPHERE);
        this.setEnabled(true);
    }

    /** The Atmosphere settings, drawn in the Custom Sky card right under Sky Type. */
    public void renderAtmosphereSettings(GuiCalls g, float x, float w) {
        AtmosphereModule atm = atmosphere();
        for (net.anubis.client.module.setting.Setting st : this.atmosphereSettings()) {
            if (st.isVisible()) {
                imgui.ImGui.pushID("atmosphere_" + st.id());
                g.renderSetting(atm, st, x, w);
                imgui.ImGui.popID();
            }
        }
    }

    /** Settings of the Atmosphere sky while it is chosen. HUD and message settings are Custom Sky's own. */
    java.util.List<net.anubis.client.module.setting.Setting> atmosphereSettings() {
        AtmosphereModule atm = atmosphere();
        return atm == null || !this.skyType.is(ATMOSPHERE) ? java.util.List.of() : SettingOrder.own(atm.settings());
    }

    static ClientModule atmosphereModule() {
        return atmosphere();
    }

    /** Custom Sky stands for Atmosphere in the HUD list and in the toggle messages, so it does not show up twice. */
    private static void quiet(AtmosphereModule atm) {
        for (net.anubis.client.module.setting.Setting st : atm.settings()) {
            if (SettingOrder.general(st) && st instanceof BooleanSetting b && b.get()) {
                b.set(false);
            }
        }
    }

    /** The sky shaders draw nothing on many PCs, which hid the stars and the aurora: start once on the own sky. */
    private void fixShader(AtmosphereModule atm) {
        if (this.shaderFixed.get()) {
            return;
        }
        for (net.anubis.client.module.setting.Setting st : atm.settings()) {
            if ("sky-shader".equals(st.id()) && st instanceof ModeSetting mode) {
                mode.set("Off");
            }
        }
        this.shaderFixed.set(true);
    }

    @Override
    protected void onEnable() {
        this.atmosphereTurnedOn = false;
        AtmosphereModule atm = atmosphere();
        if (this.skyType.is(ATMOSPHERE)) {
            active = null;
            if (atm != null) {
                this.fixShader(atm);
                quiet(atm);
                if (!atm.isEnabled()) {
                    atm.setEnabled(true);
                }
                this.ownsAtmosphere = true;
            }
            return;
        }
        if (atm != null && atm.isEnabled()) {
            atm.setEnabled(false);
        }
        this.ownsAtmosphere = false;
        active = this;
    }

    @Override
    protected void onDisable() {
        if (this.ownsAtmosphere) {
            AtmosphereModule atm = atmosphere();
            if (atm != null && atm.isEnabled()) {
                atm.setEnabled(false);
            }
            this.ownsAtmosphere = false;
        }
        active = null;
        this.animated = false;
        for (Sky sky : this.skies.values()) {
            sky.close();
        }
        this.skies.clear();
        this.day = null;
        this.night = null;
        this.dayReady = false;
        this.nightReady = false;
        if (this.mesh != null) {
            this.mesh.close();
            this.mesh = null;
        }
    }

    @EventHandler
    public void onToggle(ModuleToggleEvent event) {
        if (event.enabled && event.module instanceof AtmosphereModule && !this.skyType.is(ATMOSPHERE)) {
            this.atmosphereTurnedOn = true;
        }
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        if (this.atmosphereTurnedOn) {
            // Atmosphere was switched on by hand (Anubis addon): Custom Sky follows it
            this.atmosphereTurnedOn = false;
            this.skyType.set(ATMOSPHERE);
        }
    }

    // ---- settings ----

    private static String[] modes(String first) {
        List<String> list = new ArrayList<>();
        list.add(first);
        for (String name : SkyPainter.NAMES) {
            if (!name.equals(first)) {
                list.add(name);
            }
        }
        list.add(VANILLA);
        list.addAll(images());
        return list.toArray(new String[0]);
    }

    private static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("skies");
    }

    /** PNG files in the sky folder, sorted by name. */
    private static List<String> images() {
        List<String> names = new ArrayList<>();
        Path dir = folder();
        if (!Files.isDirectory(dir)) {
            return names;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir)) {
            for (Path file : files) {
                String name = file.getFileName().toString();
                if (Files.isRegularFile(file) && name.toLowerCase(Locale.ROOT).endsWith(".png")) {
                    names.add(name);
                }
            }
        } catch (Exception ignored) {
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    private void openFolder() {
        try {
            Files.createDirectories(folder());
            class_156.method_668().method_60932(folder());
        } catch (Exception failure) {
            ModuleChat.send(this, ModuleChat.body().warn("Could not open ").value(folder().toString()));
        }
    }

    private void reloadImages() {
        List<String> found = images();
        this.daySky.setModes(List.of(modes(SkyPainter.CLEAR_DAY)));
        this.nightSky.setModes(List.of(modes(SkyPainter.STARRY_NIGHT)));
        Iterator<Map.Entry<String, Sky>> it = this.skies.entrySet().iterator();
        while (it.hasNext()) {
            Sky sky = it.next().getValue();
            if (!SkyPainter.builtIn(sky.name)) {
                sky.close();
                it.remove();
            }
        }
        this.day = null;
        this.night = null;
        ModuleChat.send(this, ModuleChat.body().text("Found ").value(found.size()).text(found.size() == 1 ? " image in " : " images in ").value("config/caesar/skies"));
    }

    // ---- per frame (render thread) ----

    /** End of the sky state extraction, once a frame before the sky is drawn. */
    public static void extract(class_12076 state) {
        CustomSkyModule module = active;
        if (module != null) {
            module.read(state);
        }
    }

    /** The animated sky replaced the disc this frame (its shader works on this PC). */
    private boolean animated;

    private void read(class_12076 state) {
        if (this.skyType.is(ANIMATED)) {
            this.overworld = state.field_64464 == class_2874.class_12326.field_64386;
            this.dayReady = false;
            this.nightReady = false;
            return;
        }
        this.animated = false;
        this.day = this.pick(this.daySky.get());
        this.night = this.pick(this.nightSky.get());
        this.dayReady = this.day != null && this.day.ready(this);
        this.nightReady = this.night != null && this.night.ready(this);
        this.overworld = state.field_64464 == class_2874.class_12326.field_64386;
        if (!this.overworld) {
            this.rainDim = 1.0f;
            return;
        }
        float sunHeight = (float) Math.cos(state.field_63091);
        this.nightShare = smooth(0.15f, -0.2f, sunHeight);
        this.dayLight = 0.5f + 0.5f * smooth(-0.15f, 0.3f, sunHeight);
        this.rainDim = 1.0f - 0.45f * (1.0f - state.field_63093);
        this.angle = this.turn.get() ? state.field_63091 : 0.0f;
        this.sunrise = state.field_63095;
        this.sunSide = Math.sin(state.field_63091) > 0.0 ? -1.0f : 1.0f;
        // the oldest pick is dropped once nothing uses it, so switching through skies does not pile up textures
        if (this.skies.size() > 2) {
            Iterator<Map.Entry<String, Sky>> it = this.skies.entrySet().iterator();
            while (it.hasNext()) {
                Sky sky = it.next().getValue();
                if (sky != this.day && sky != this.night) {
                    sky.close();
                    it.remove();
                }
            }
        }
    }

    private Sky pick(String name) {
        if (VANILLA.equals(name)) {
            return null;
        }
        Sky sky = this.skies.get(name);
        if (sky == null) {
            Sky fresh = new Sky(name);
            this.skies.put(name, fresh);
            PAINTER.execute(fresh::prepare);
            sky = fresh;
        }
        return sky;
    }

    /** Sky disc, before vanilla draws it. True replaces it (both skies are pictures). */
    public static boolean replaceDisc() {
        CustomSkyModule m = active;
        if (m != null && m.overworld && m.skyType.is(ANIMATED)) {
            m.animated = SkyShaders.draw(m.animatedSky.get(), m.brightness.get() / 100.0f, m.animatedSpeed.get() / 100.0f, Math.round(m.animatedQuality.get()));
            return m.animated;
        }
        if (m == null || !m.overworld || !m.dayReady || !m.nightReady) {
            return false;
        }
        if (m.nightShare < 0.999f) {
            m.draw(m.day, 1.0f, m.dayLight, 0.0f);
        }
        if (m.nightShare > 0.001f) {
            m.draw(m.night, m.nightShare >= 0.999f ? 1.0f : m.nightShare, 1.0f, m.angle);
        }
        return true;
    }

    /** Sky disc, after vanilla drew it (one of the two skies is vanilla): fades the picture one over it. */
    public static void overlayDisc() {
        CustomSkyModule m = active;
        if (m == null || !m.overworld) {
            return;
        }
        if (m.dayReady && !m.nightReady && m.nightShare < 0.999f) {
            m.draw(m.day, 1.0f - m.nightShare, m.dayLight, 0.0f);
        } else if (m.nightReady && !m.dayReady && m.nightShare > 0.001f) {
            m.draw(m.night, m.nightShare, 1.0f, m.angle);
        }
    }

    /** The game's orange glow at sunrise and sunset stays over a picture day sky unless "Sunset Glow" is off. */
    public static boolean hideSunrise() {
        CustomSkyModule m = active;
        return m != null && m.overworld && (m.animated || m.dayReady && !m.glow.get());
    }

    public static boolean hideStars() {
        CustomSkyModule m = active;
        return m != null && m.overworld && (m.animated || m.nightReady);
    }

    public static boolean hideDarkDisc() {
        CustomSkyModule m = active;
        return m != null && m.overworld && (m.animated || m.dayReady || m.nightReady);
    }

    public static boolean hideSunAndMoon() {
        CustomSkyModule m = active;
        return m != null && m.overworld && (m.animated || !m.sunMoon.get() && (m.dayReady || m.nightReady));
    }

    /** End sky, before vanilla draws it. True replaces it with the night sky. */
    public static boolean replaceEnd() {
        CustomSkyModule m = active;
        if (m == null || !m.inEnd.get() || !m.nightReady) {
            return false;
        }
        m.draw(m.night, 1.0f, 1.0f, 0.0f);
        return true;
    }

    /** Fog colour (camera in air): leans to the sky's horizon colour in the direction you look. */
    public static void fog(class_4184 camera, class_638 level, Vector4f colour) {
        CustomSkyModule m = active;
        if (m != null && m.animated && m.matchFog.get() && level.method_8597().comp_5220() == class_2874.class_12326.field_64386) {
            float[] f = SkyShaders.fog(m.animatedSky.get(), m.brightness.get() / 100.0f);
            colour.x = mix(colour.x, f[0], 0.9f);
            colour.y = mix(colour.y, f[1], 0.9f);
            colour.z = mix(colour.z, f[2], 0.9f);
            return;
        }
        if (m == null || !m.matchFog.get() || !(m.dayReady || m.nightReady) || level.method_8597().comp_5220() != class_2874.class_12326.field_64386) {
            return;
        }
        Vector3fc look = camera.method_19335();
        float yaw = (float) Math.atan2(look.x(), -look.z());
        float k = m.brightness.get() / 100.0f * m.rainDim;
        float[] dayColour = m.dayReady ? horizon(m.day.horizon, yaw, k * m.dayLight) : new float[]{colour.x, colour.y, colour.z};
        float[] nightColour = m.nightReady ? horizon(m.night.horizon, yaw - m.angle, k) : new float[]{colour.x, colour.y, colour.z};
        float share = m.nightShare;
        float strength = 0.85f;
        colour.x = mix(colour.x, mix(dayColour[0], nightColour[0], share), strength);
        colour.y = mix(colour.y, mix(dayColour[1], nightColour[1], share), strength);
        colour.z = mix(colour.z, mix(dayColour[2], nightColour[2], share), strength);
        // with the sunset glow shown, the fog toward the sun warms up like the game's own fog, so far land matches the glow
        float glowAlpha = (m.sunrise >>> 24) / 255.0f;
        float toward = look.x() * m.sunSide;
        if (m.glow.get() && m.dayReady && glowAlpha > 0.0f && toward > 0.0f) {
            float t = Math.min(1.0f, toward * glowAlpha);
            colour.x = mix(colour.x, (m.sunrise >> 16 & 0xFF) / 255.0f, t);
            colour.y = mix(colour.y, (m.sunrise >> 8 & 0xFF) / 255.0f, t);
            colour.z = mix(colour.z, (m.sunrise & 0xFF) / 255.0f, t);
        }
    }

    private static float[] horizon(int[] table, float yaw, float k) {
        float u = yaw / (2.0f * PI) + 0.5f;
        float at = u * HORIZON_STEPS - 0.5f;
        int i = (int) Math.floor(at);
        float t = at - i;
        int a = table[Math.floorMod(i, HORIZON_STEPS)];
        int b = table[Math.floorMod(i + 1, HORIZON_STEPS)];
        return new float[]{
            mix((a >> 16 & 0xFF) / 255.0f, (b >> 16 & 0xFF) / 255.0f, t) * k,
            mix((a >> 8 & 0xFF) / 255.0f, (b >> 8 & 0xFF) / 255.0f, t) * k,
            mix((a & 0xFF) / 255.0f, (b & 0xFF) / 255.0f, t) * k};
    }

    // ---- drawing ----

    private void draw(Sky sky, float alpha, float light, float turnAngle) {
        if (sky == null || sky.view == null || alpha <= 0.001f) {
            return;
        }
        if (this.mesh == null) {
            this.buildMesh();
        }
        float k = this.brightness.get() / 100.0f * this.rainDim * light;
        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix());
        if (turnAngle != 0.0f) {
            modelView.rotateY(-turnAngle);
        }
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().method_71106(modelView, new Vector4f(k, k, k, alpha), new Vector3f(), new Matrix4f());
        class_276 target = class_310.method_1551().method_1522();
        RenderSystem.class_5590 indices = RenderSystem.getSequentialBuffer(VertexFormat.class_5596.field_27382);
        GpuBuffer indexBuffer = indices.method_68274(this.meshIndices);
        class_12137 sampler = RenderSystem.getSamplerCache().method_75293(AddressMode.REPEAT, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Caesar custom sky", target.method_71639(), OptionalInt.empty(), target.method_71640(), OptionalDouble.empty())) {
            pass.setPipeline(pipeline());
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.bindTexture("Sampler0", sky.view, sampler);
            pass.setVertexBuffer(0, this.mesh);
            pass.setIndexBuffer(indexBuffer, indices.method_31924());
            pass.drawIndexed(0, 0, this.meshIndices, 1);
        }
    }

    private static RenderPipeline pipeline() {
        if (pipeline == null) {
            pipeline = RenderPipeline.builder()
                .withUniform("DynamicTransforms", class_10789.field_60031)
                .withUniform("Projection", class_10789.field_60031)
                .withLocation(class_2960.method_60655("caesar", "pipeline/custom_sky"))
                .withVertexShader("core/position_tex_color")
                .withFragmentShader("core/position_tex_color")
                .withSampler("Sampler0")
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthWrite(false)
                .withCull(false)
                .withVertexFormat(class_290.field_1575, VertexFormat.class_5596.field_27382)
                .build();
        }
        return pipeline;
    }

    /** A sphere of quads around the camera, textured with the panorama (u = clockwise from north, v = top to bottom). */
    private void buildMesh() {
        VertexFormat format = class_290.field_1575;
        try (class_9799 bytes = class_9799.method_72201(RINGS * SEGMENTS * 4 * format.getVertexSize())) {
            class_287 builder = new class_287(bytes, VertexFormat.class_5596.field_27382, format);
            for (int ring = 0; ring < RINGS; ring++) {
                float v0 = ring / (float) RINGS;
                float v1 = (ring + 1) / (float) RINGS;
                for (int s = 0; s < SEGMENTS; s++) {
                    float u0 = s / (float) SEGMENTS;
                    float u1 = (s + 1) / (float) SEGMENTS;
                    vertex(builder, u0, v0);
                    vertex(builder, u1, v0);
                    vertex(builder, u1, v1);
                    vertex(builder, u0, v1);
                }
            }
            try (class_9801 built = builder.method_60800()) {
                this.mesh = RenderSystem.getDevice().createBuffer(() -> "Caesar custom sky", 32, built.method_60818());
                this.meshIndices = built.method_60822().comp_751();
            }
        }
    }

    private static void vertex(class_287 builder, float u, float v) {
        float pitch = (0.5f - v) * PI;
        float yaw = (u - 0.5f) * 2.0f * PI;
        float cp = (float) Math.cos(pitch);
        builder.method_22912((float) Math.sin(yaw) * cp * RADIUS, (float) Math.sin(pitch) * RADIUS, -(float) Math.cos(yaw) * cp * RADIUS).method_22913(u, v).method_39415(-1);
    }

    private static float smooth(float from, float to, float x) {
        float t = Math.max(0.0f, Math.min(1.0f, (x - from) / (to - from)));
        return t * t * (3.0f - 2.0f * t);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** One panorama: painted or loaded on the painter thread, then uploaded on the render thread. */
    private static final class Sky {
        final String name;
        private class_1011 image;
        volatile int[] horizon;
        volatile String error;
        private boolean closed;
        private boolean reported;
        GpuTexture texture;
        GpuTextureView view;

        Sky(String name) {
            this.name = name;
        }

        /** Painter thread. */
        void prepare() {
            synchronized (this) {
                if (this.closed) {
                    return;
                }
            }
            class_1011 made = null;
            try {
                if (SkyPainter.builtIn(this.name)) {
                    int w = SkyPainter.width(this.name);
                    int h = w / 2;
                    int[] px = SkyPainter.paint(this.name);
                    made = new class_1011(w, h, false);
                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) {
                            made.method_61941(x, y, px[y * w + x]);
                        }
                    }
                } else {
                    made = load(folder().resolve(this.name));
                }
                int[] table = horizonOf(made);
                synchronized (this) {
                    if (this.closed) {
                        made.close();
                        return;
                    }
                    this.horizon = table;
                    this.image = made;
                }
            } catch (Throwable failure) {
                if (made != null) {
                    made.close();
                }
                this.error = String.valueOf(failure.getMessage());
            }
        }

        /** Render thread: true once the texture is on the GPU. */
        boolean ready(CustomSkyModule owner) {
            if (this.view != null) {
                return true;
            }
            if (this.error != null) {
                if (!this.reported) {
                    this.reported = true;
                    ModuleChat.send(owner, ModuleChat.body().warn("Could not load sky ").value(this.name).text(": " + this.error));
                }
                return false;
            }
            class_1011 ready;
            synchronized (this) {
                ready = this.image;
                this.image = null;
            }
            if (ready == null) {
                return false;
            }
            try {
                GpuDevice device = RenderSystem.getDevice();
                this.texture = device.createTexture(() -> "Caesar sky " + this.name, 5, TextureFormat.RGBA8, ready.method_4307(), ready.method_4323(), 1, 1);
                this.view = device.createTextureView(this.texture);
                device.createCommandEncoder().writeToTexture(this.texture, ready);
                return true;
            } catch (RuntimeException failure) {
                this.error = String.valueOf(failure.getMessage());
                return false;
            } finally {
                ready.close();
            }
        }

        void close() {
            synchronized (this) {
                this.closed = true;
                if (this.image != null) {
                    this.image.close();
                    this.image = null;
                }
            }
            if (this.view != null) {
                this.view.close();
                this.view = null;
            }
            if (this.texture != null) {
                this.texture.close();
                this.texture = null;
            }
        }

        /** Reads a PNG; pictures wider than MAX_WIDTH are scaled down (box filter). */
        private static class_1011 load(Path file) throws Exception {
            class_1011 read;
            try (InputStream in = Files.newInputStream(file)) {
                read = class_1011.method_4309(in);
            }
            int w = read.method_4307();
            int h = read.method_4323();
            if (w <= MAX_WIDTH && h <= MAX_WIDTH / 2) {
                return read;
            }
            try {
                int step = Math.max((w + MAX_WIDTH - 1) / MAX_WIDTH, (h + MAX_WIDTH / 2 - 1) / (MAX_WIDTH / 2));
                int nw = w / step;
                int nh = h / step;
                class_1011 small = new class_1011(nw, nh, false);
                for (int y = 0; y < nh; y++) {
                    for (int x = 0; x < nw; x++) {
                        int r = 0;
                        int g = 0;
                        int b = 0;
                        for (int yy = 0; yy < step; yy++) {
                            for (int xx = 0; xx < step; xx++) {
                                int p = read.method_61940(x * step + xx, y * step + yy);
                                r += p >> 16 & 0xFF;
                                g += p >> 8 & 0xFF;
                                b += p & 0xFF;
                            }
                        }
                        int n = step * step;
                        small.method_61941(x, y, 0xFF000000 | r / n << 16 | g / n << 8 | b / n);
                    }
                }
                return small;
            } finally {
                read.close();
            }
        }

        /** Average colour just above the horizon, HORIZON_STEPS slices clockwise from north (starting at the south edge). */
        private static int[] horizonOf(class_1011 image) {
            int w = image.method_4307();
            int h = image.method_4323();
            int top = Math.max(0, (int) (h * 0.44f));
            int bottom = Math.max(top + 1, Math.min(h, (int) (h * 0.49f)));
            int[] table = new int[HORIZON_STEPS];
            for (int step = 0; step < HORIZON_STEPS; step++) {
                int from = step * w / HORIZON_STEPS;
                int to = Math.max(from + 1, (step + 1) * w / HORIZON_STEPS);
                long r = 0;
                long g = 0;
                long b = 0;
                long n = 0;
                for (int y = top; y < bottom; y += 2) {
                    for (int x = from; x < to; x += 2) {
                        int p = image.method_61940(x, y);
                        r += p >> 16 & 0xFF;
                        g += p >> 8 & 0xFF;
                        b += p & 0xFF;
                        n++;
                    }
                }
                table[step] = n == 0 ? 0 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
            }
            return table;
        }
    }
}
