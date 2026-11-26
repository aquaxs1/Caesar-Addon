/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.render.esp;

import imgui.ImDrawList;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.caesar.client.config.FriendStore;
import net.caesar.client.event.EventHandler;
import net.caesar.client.event.impl.Render3DEvent;
import net.caesar.client.gui.clickgui.GuiPalette;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.HudOverlayProvider;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.impl.misc.client.FreecamModule;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.ColorSetting;
import net.caesar.client.module.setting.ModeSetting;
import net.caesar.client.module.setting.NumberSetting;
import net.caesar.client.util.perf.MobilePerformance;
import net.caesar.client.util.render.TracerEngine;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_1297;
import net.minecraft.class_1311;
import net.minecraft.class_156;
import net.minecraft.class_1657;
import net.minecraft.class_243;
import net.minecraft.class_2583;
import net.minecraft.class_310;
import net.minecraft.class_5251;
import org.joml.Vector4f;

@Environment(value=EnvType.CLIENT)
public final class TracersModule
extends ClientModule
implements HudOverlayProvider {
    private static final double DISTANCE_COLOR_RANGE = 60.0;
    private static final float ARROW_TIP = 0.73205f;
    private static final int WHITE = 0xFFFFFF;
    private final Vector4f mobileClip = new Vector4f();
    private ArrayList<class_1297> mobileTargets;
    private final BooleanSetting players = this.addSetting("players", new BooleanSetting("Players", true));
    private final BooleanSetting animals = this.addSetting("animals", new BooleanSetting("Animals", false));
    private final BooleanSetting waterAnimals = this.addSetting("water-animals", new BooleanSetting("Water Animals", false));
    private final BooleanSetting monsters = this.addSetting("monsters", new BooleanSetting("Monsters", false));
    private final BooleanSetting ambient = this.addSetting("ambient", new BooleanSetting("Ambient", false));
    private final BooleanSetting misc = this.addSetting("misc", new BooleanSetting("Misc", false));
    private final BooleanSetting ignoreSelf = this.addSetting("ignore-self", new BooleanSetting("Ignore Self", false));
    private final BooleanSetting ignoreFriends = this.addSetting("ignore-friends", new BooleanSetting("Ignore Friends", false));
    private final BooleanSetting showInvisible = this.addSetting("show-invisible", new BooleanSetting("Show Invisible", true));
    private final ModeSetting style = this.addSetting("style", new ModeSetting("Style", "Lines", "Lines", "Offscreen"));
    private final ModeSetting target = this.addSetting("target", new ModeSetting("Target", "Body", "Head", "Body", "Feet"));
    private final BooleanSetting stem = this.addSetting("stem", new BooleanSetting("Stem", true));
    private final NumberSetting maxDistance = this.addSetting("max-distance", new NumberSetting("Max Distance", 256.0f, 0.0f, 256.0f).step(1.0f));
    private final NumberSetting distanceOffscreen = this.addSetting("distance-offscreen", new NumberSetting("Distance Offscreen", 200.0f, 0.0f, 500.0f).step(1.0f));
    private final NumberSetting sizeOffscreen = this.addSetting("size-offscreen", new NumberSetting("Size Offscreen", 10.0f, 2.0f, 50.0f).step(1.0f));
    private final BooleanSetting blinkOffscreen = this.addSetting("blink-offscreen", new BooleanSetting("Blink Offscreen", true));
    private final NumberSetting blinkOffscreenSpeed = this.addSetting("blink-offscreen-speed", new NumberSetting("Blink Offscreen Speed", 4.0f, 1.0f, 15.0f).step(1.0f));
    private final BooleanSetting distanceColors = this.addSetting("distance-colors", new BooleanSetting("Distance Colors", false));
    private final BooleanSetting friendOverride = this.addSetting("show-friend-colors", new BooleanSetting("Show Friend Colors", true));
    private final BooleanSetting teamColors = this.addSetting("team-colors", new BooleanSetting("Team Colors", true));
    private final ColorSetting friendColor = this.addSetting("friend-color", new ColorSetting("Friend Color", -16711756));
    private final ColorSetting playersColor = this.addSetting("players-colors", new ColorSetting("Players Color", 2144193997));
    private final ColorSetting animalsColor = this.addSetting("animals-color", new ColorSetting("Animals Color", 2140274577));
    private final ColorSetting waterAnimalsColor = this.addSetting("water-animals-color", new ColorSetting("Water Animals Color", 2140246527));
    private final ColorSetting monstersColor = this.addSetting("monsters-color", new ColorSetting("Monsters Color", 2147455377));
    private final ColorSetting ambientColor = this.addSetting("ambient-color", new ColorSetting("Ambient Color", 2135640907));
    private final ColorSetting miscColor = this.addSetting("misc-color", new ColorSetting("Misc Color", 2140246417));

    public TracersModule() {
        super("tracers", "Tracers", "Displays tracer lines to specified entities.", ModuleCategory.RENDER);
        this.target.visibleWhen(() -> this.style.is("Lines"));
        this.stem.visibleWhen(() -> this.style.is("Lines"));
        this.distanceOffscreen.visibleWhen(() -> this.style.is("Offscreen"));
        this.sizeOffscreen.visibleWhen(() -> this.style.is("Offscreen"));
        this.blinkOffscreen.visibleWhen(() -> this.style.is("Offscreen"));
        this.blinkOffscreenSpeed.visibleWhen(() -> this.style.is("Offscreen") && this.blinkOffscreen.get());
        this.friendOverride.visibleWhen(() -> this.distanceColors.get() && !this.ignoreFriends.get());
        this.teamColors.visibleWhen(() -> !this.distanceColors.get() && this.players.get());
        this.friendColor.visibleWhen(() -> !this.ignoreFriends.get() && this.players.get() && (!this.distanceColors.get() || this.friendOverride.get()));
        this.playersColor.visibleWhen(() -> !this.distanceColors.get() && this.players.get());
        this.animalsColor.visibleWhen(() -> !this.distanceColors.get() && this.animals.get());
        this.waterAnimalsColor.visibleWhen(() -> !this.distanceColors.get() && this.waterAnimals.get());
        this.monstersColor.visibleWhen(() -> !this.distanceColors.get() && this.monsters.get());
        this.ambientColor.visibleWhen(() -> !this.distanceColors.get() && this.ambient.get());
        this.miscColor.visibleWhen(() -> !this.distanceColors.get() && this.misc.get());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1690.field_1842 || !this.style.is("Lines")) {
            return;
        }
        boolean mobile = MobilePerformance.active();
        try {
            for (class_1297 entity : this.targets(mc)) {
                double up;
                int color = this.colorOf(mc, entity);
                class_243 feet = entity.method_30950(event.partialTick);
                double height = entity.method_5829().method_17940();
                switch (this.target.get()) {
                    case "Head": {
                        double d = height;
                        break;
                    }
                    case "Body": {
                        double d = height / 2.0;
                        break;
                    }
                    default: {
                        double d = up = 0.0;
                    }
                }
                if (mobile) {
                    TracerEngine.draw(feet.field_1352, feet.field_1351 + up, feet.field_1350, color);
                } else {
                    TracerEngine.draw(feet.method_1031(0.0, up, 0.0), color);
                }
                if (!this.stem.get()) continue;
                TracerEngine.stem(feet, height, color);
            }
        }
        finally {
            this.clearTargets();
        }
    }

    @Override
    public boolean isHudOverlayEnabled() {
        return this.isEnabled() && this.style.is("Offscreen") && !class_310.method_1551().field_1690.field_1842;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        class_310 mc = class_310.method_1551();
        float partialTick = mc.method_61966().method_60637(false);
        float blink = this.blinkOffscreen.get() ? this.blinkAlpha() : 1.0f;
        float reach = this.distanceOffscreen.get();
        float size = this.sizeOffscreen.get();
        boolean mobile = MobilePerformance.active();
        try {
            for (class_1297 entity : this.targets(mc)) {
                Vector4f clip;
                Vector4f vector4f = clip = mobile ? TracerEngine.clip(entity.method_30950(partialTick), this.mobileClip) : TracerEngine.clip(entity.method_30950(partialTick));
                if (clip == null) {
                    return;
                }
                if (clip.w > 0.0f && Math.abs(clip.x) < clip.w && Math.abs(clip.y) < clip.w) continue;
                double angle = Math.atan2(-clip.y * screenH, clip.x * screenW);
                int color = this.colorOf(mc, entity);
                int alpha = (int)((float)(color >>> 24) * blink);
                TracersModule.arrow(dl, screenW * 0.5f + reach * (float)Math.cos(angle), screenH * 0.5f + reach * (float)Math.sin(angle), size, (float)angle, GuiPalette.abgr(alpha << 24 | color & 0xFFFFFF));
            }
        }
        finally {
            this.clearTargets();
        }
    }

    @Override
    protected void onDisable() {
        this.clearTargets();
    }

    private void clearTargets() {
        if (this.mobileTargets != null) {
            this.mobileTargets.clear();
        }
    }

    private List<class_1297> targets(class_310 mc) {
        ArrayList<class_1297> result;
        if (mc.field_1687 == null || mc.field_1724 == null) {
            return List.of();
        }
        FreecamModule freecam = ModuleRegistry.get(FreecamModule.class);
        boolean skipSelf = this.ignoreSelf.get() || freecam == null || !freecam.isEnabled();
        double maxSq = (double)this.maxDistance.get() * (double)this.maxDistance.get();
        class_243 camera = mc.field_1773.method_19418().method_71156();
        double view = (double)(mc.field_1690.method_42503().method_41753() + 1) * 16.0;
        if (MobilePerformance.active()) {
            if (this.mobileTargets == null) {
                this.mobileTargets = new ArrayList();
            }
            this.mobileTargets.clear();
            result = this.mobileTargets;
        } else {
            result = new ArrayList();
        }
        for (class_1297 entity : mc.field_1687.method_18112()) {
            if (entity == mc.field_1724 && skipSelf || this.groupColor(entity) == null || entity.method_5858(mc.field_1724) > maxSq || this.ignoreFriends.get() && TracersModule.isFriend(entity) || !this.showInvisible.get() && entity.method_5767() || Math.abs(camera.field_1352 - entity.method_23317()) >= view || Math.abs(camera.field_1350 - entity.method_23321()) >= view) continue;
            result.add(entity);
        }
        return result;
    }

    private ColorSetting groupColor(class_1297 entity) {
        if (entity instanceof class_1657) {
            return this.players.get() ? this.playersColor : null;
        }
        return switch (entity.method_5864().method_5891()) {
            case class_1311.field_6294 -> {
                if (this.animals.get()) {
                    yield this.animalsColor;
                }
                yield null;
            }
            case class_1311.field_24460, class_1311.field_6300, class_1311.field_30092, class_1311.field_34447 -> {
                if (this.waterAnimals.get()) {
                    yield this.waterAnimalsColor;
                }
                yield null;
            }
            case class_1311.field_6302 -> {
                if (this.monsters.get()) {
                    yield this.monstersColor;
                }
                yield null;
            }
            case class_1311.field_6303 -> {
                if (this.ambient.get()) {
                    yield this.ambientColor;
                }
                yield null;
            }
            default -> this.misc.get() ? this.miscColor : null;
        };
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private static boolean isFriend(class_1297 entity) {
        if (!(entity instanceof class_1657)) return false;
        class_1657 player = (class_1657)entity;
        if (!FriendStore.getInstance().isFriend(player.method_7334().name())) return false;
        return true;
    }

    private int colorOf(class_310 mc, class_1297 entity) {
        boolean friend = TracersModule.isFriend(entity);
        if (this.distanceColors.get()) {
            return friend && this.friendOverride.get() ? this.friendColor.argb() : TracersModule.distanceColor(mc, entity);
        }
        if (entity instanceof class_1657) {
            class_1657 player = (class_1657)entity;
            int base = this.playersColor.argb();
            int alpha = base & 0xFF000000;
            if (friend) {
                return alpha | this.friendColor.rgb();
            }
            int team = this.teamColors.get() ? TracersModule.teamColor(player) : 0xFFFFFF;
            return team == 0xFFFFFF ? base : alpha | team;
        }
        return this.groupColor(entity).argb();
    }

    private static int distanceColor(class_310 mc, class_1297 entity) {
        double percent = mc.field_1773.method_19418().method_71156().method_1022(entity.method_33571()) / 60.0;
        if (percent > 1.0) {
            return -16711936;
        }
        int r = percent < 0.5 ? 255 : 255 - (int)(255.0 * (percent - 0.5) / 0.5);
        int g = percent < 0.5 ? (int)(255.0 * percent / 0.5) : 255;
        return 0xFF000000 | r << 16 | g << 8;
    }

    private static int teamColor(class_1657 player) {
        Int2IntOpenHashMap counts = new Int2IntOpenHashMap();
        player.method_5476().method_27658((segment, text) -> {
            class_5251 color = segment.method_10973();
            counts.addTo(color == null ? 0xFFFFFF : color.method_27716(), text.length());
            return Optional.empty();
        }, class_2583.field_24360);
        int best = 0xFFFFFF;
        int bestCount = 0;
        for (Int2IntMap.Entry entry : counts.int2IntEntrySet()) {
            if (entry.getIntValue() <= bestCount) continue;
            best = entry.getIntKey();
            bestCount = entry.getIntValue();
        }
        return best;
    }

    private float blinkAlpha() {
        double time = (double)class_156.method_658() * ((double)this.blinkOffscreenSpeed.get() / 4.0);
        return (float)Math.abs(time % 1000.0 - 500.0) / 500.0f;
    }

    private static void arrow(ImDrawList dl, float x, float y, float size, float angle, int abgr) {
        float cos = (float)Math.cos(angle);
        float sin = (float)Math.sin(angle);
        float cx = x - size * 1.26795f / 3.0f;
        if (MobilePerformance.active()) {
            float dx0 = x - size - cx;
            float dy0 = y - size - y;
            float dx1 = x + size * 0.73205f - cx;
            float dy1 = y - y;
            float dx2 = x - size - cx;
            float dy2 = y + size - y;
            dl.addTriangleFilled(cx + dx0 * cos - dy0 * sin, y + dx0 * sin + dy0 * cos, cx + dx1 * cos - dy1 * sin, y + dx1 * sin + dy1 * cos, cx + dx2 * cos - dy2 * sin, y + dx2 * sin + dy2 * cos, abgr);
            return;
        }
        float[] px = new float[]{x - size, x + size * 0.73205f, x - size};
        float[] py = new float[]{y - size, y, y + size};
        for (int i = 0; i < 3; ++i) {
            float dx = px[i] - cx;
            float dy = py[i] - y;
            px[i] = cx + dx * cos - dy * sin;
            py[i] = y + dx * sin + dy * cos;
        }
        dl.addTriangleFilled(px[0], py[0], px[1], py[1], px[2], py[2], abgr);
    }
}
