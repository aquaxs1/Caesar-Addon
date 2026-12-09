package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringSetting;
import net.anubis.client.util.FoglessLines;
import net.caesar.addon.advanced.seed.DebrisEngine;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1937;
import net.minecraft.class_1923;
import net.minecraft.class_2246;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_2791;
import net.minecraft.class_2818;
import net.minecraft.class_310;
import net.minecraft.class_638;
import net.minecraft.class_746;

/**
 * Netherite Seed Finder: type the world seed and the module rebuilds the Nether's ancient debris with the game's own
 * worldgen ({@link DebrisEngine}), then boxes every spot where debris was generated. The boxes are checked against the
 * blocks your client really has:
 * <ul>
 * <li>green: the block is ancient debris right now</li>
 * <li>orange: generated here, but your client shows something else (usually hidden by server anti-xray, or not seen yet)</li>
 * <li>grey ("Show Mined"): the block is air now, so it was mined or blown up</li>
 * </ul>
 * Plausibility: debris your client can see that the seed did not predict is counted. When most visible debris is
 * unexplained, the seed is probably wrong and the module says so. On a vanilla 1.21.11 server every generated debris
 * block of the checked chunks was predicted (about 3 % extra predictions); servers that change worldgen are not covered.
 * Works in the Nether only.
 */
public final class NetheriteSeedFinderModule extends ClientModule {
    private static final int GREEN = 0xFF40FF70, ORANGE = 0xFFFFA030, GREY = 0xFF808080;

    private final StringSetting seed = this.addSetting("seed", new StringSetting("World Seed", "").hint("number or text, like the world creation screen"));
    private final NumberSetting radius = this.addSetting("radius", new NumberSetting("Chunk Radius", 6.0f, 1.0f, 16.0f).step(1.0f));
    private final NumberSetting maxBoxes = this.addSetting("max-boxes", new NumberSetting("Max Boxes", 300.0f, 50.0f, 2000.0f).step(50.0f));
    private final NumberSetting threads = this.addSetting("threads", new NumberSetting("Worker Threads", 2.0f, 1.0f, 4.0f).step(1.0f));
    private final BooleanSetting showMined = this.addSetting("show-mined", new BooleanSetting("Show Mined", false));
    private final BooleanSetting tracers = this.addSetting("tracers", new BooleanSetting("Tracers To Nearest", true));
    private final ColorSetting presentColor = this.addSetting("present-color", new ColorSetting("Present Color", GREEN));
    private final ColorSetting hiddenColor = this.addSetting("hidden-color", new ColorSetting("Predicted Color", ORANGE));

    private enum State { PRESENT, PREDICTED, MINED }

    private record Mark(class_2338 pos, State state, double dist) {
    }

    private volatile List<Mark> marks = List.of();
    private final Map<Long, int[]> checked = new HashMap<>(); // chunk -> {real debris seen, not predicted}
    private DebrisEngine engine;
    private String lastSeed = "";
    private String status = "";
    private boolean warned, said;
    private int ticks = 19;

    public NetheriteSeedFinderModule() {
        super("netherite-seed-finder", "Netherite Seed Finder", "Enter the world seed and see where ancient debris was generated in the Nether, checked against what is still there.", ModuleCategory.DONUT);
    }

    @Override
    protected void onEnable() {
        this.ticks = 19;
        this.warned = false;
        this.said = false;
        this.checked.clear();
    }

    @Override
    protected void onDisable() {
        this.marks = List.of();
        this.checked.clear();
        this.engine = null;
        DebrisEngine.shutdown();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 p = mc.field_1724;
        class_638 world = mc.field_1687;
        if (p == null || world == null) {
            this.marks = List.of();
            return;
        }
        if (++this.ticks < 20) {
            return;
        }
        this.ticks = 0;
        if (world.method_27983() != class_1937.field_25180) {
            this.marks = List.of();
            this.say("Not in the Nether: this module only works there.");
            return;
        }
        String text = this.seed.get() == null ? "" : this.seed.get().trim();
        if (text.isEmpty()) {
            this.marks = List.of();
            this.say("Set the World Seed in the module settings.");
            return;
        }
        if (!text.equals(this.lastSeed) || this.engine == null) {
            this.lastSeed = text;
            this.checked.clear();
            this.warned = false;
            this.said = false;
            this.engine = DebrisEngine.get(DebrisEngine.parseSeed(text), FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("seed-nether"), this.threads.getInt());
        }
        DebrisEngine e = this.engine;
        if (e.error() != null) {
            this.marks = List.of();
            this.say("Seed engine failed: " + e.error());
            return;
        }
        if (!e.ready()) {
            this.say("Loading the Nether world data for this seed ...");
            return;
        }
        this.scan(p, world, e);
    }

    private void scan(class_746 p, class_638 world, DebrisEngine e) {
        int r = this.radius.getInt();
        int pcx = (int) Math.floor(p.method_23317()) >> 4, pcz = (int) Math.floor(p.method_23321()) >> 4;
        class_243 me = p.method_73189();
        List<Mark> out = new ArrayList<>();
        int waiting = 0, present = 0, mined = 0, predicted = 0, unexplained = 0, realSeen = 0;
        for (int cx = pcx - r; cx <= pcx + r; cx++) {
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                long[] list = e.debris(cx, cz);
                if (list == null) {
                    waiting++;
                    continue;
                }
                class_2818 chunk = world.method_2935().method_12126(cx, cz, false);
                for (long packed : list) {
                    class_2338 pos = class_2338.method_10092(packed);
                    State st = State.PREDICTED;
                    if (chunk != null) {
                        class_2680 real = world.method_8320(pos);
                        if (real.method_27852(class_2246.field_22109)) {
                            st = State.PRESENT;
                        } else if (real.method_26215()) {
                            st = State.MINED;
                        }
                    }
                    switch (st) {
                        case PRESENT -> present++;
                        case MINED -> mined++;
                        default -> predicted++;
                    }
                    if (st == State.MINED && !this.showMined.get()) {
                        continue;
                    }
                    out.add(new Mark(pos, st, pos.method_46558().method_1022(me)));
                }
                if (chunk != null) {
                    int[] c = this.checked.computeIfAbsent(class_1923.method_8331(cx, cz), k -> countUnexplained(chunk, list));
                    realSeen += c[0];
                    unexplained += c[1];
                }
            }
        }
        out.sort(Comparator.comparingDouble(Mark::dist));
        int max = this.maxBoxes.getInt();
        this.marks = out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
        this.status = waiting > 0 ? "calculating " + waiting + " chunks" : "ready";
        if (realSeen >= 4 && unexplained * 2 > realSeen) {
            if (!this.warned) {
                this.warned = true;
                ModuleChat.send(this, ModuleChat.body().danger("The seed does not match: ").text(unexplained + " of " + realSeen + " debris blocks you can see were not predicted."));
            }
        } else if (waiting == 0 && !this.said && present + predicted + mined > 0) {
            this.said = true;
            ModuleChat.send(this, ModuleChat.body().text("Debris around you: ").value(String.valueOf(present)).text(" there, ").value(String.valueOf(predicted)).text(" not seen yet or hidden, ").value(String.valueOf(mined)).text(" mined."));
        }
    }

    /** {real debris blocks in the chunk, those the seed did not predict}; run once per loaded chunk. */
    private static int[] countUnexplained(class_2791 chunk, long[] predicted) {
        java.util.Set<Long> set = new java.util.HashSet<>();
        for (long k : predicted) {
            set.add(k);
        }
        int real = 0, missing = 0;
        var sections = chunk.method_12006();
        int baseX = chunk.method_12004().method_8326(), baseZ = chunk.method_12004().method_8328();
        for (int i = 0; i < sections.length; i++) {
            if (sections[i] == null || sections[i].method_38292() || !sections[i].method_19523(s -> s.method_27852(class_2246.field_22109))) {
                continue;
            }
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (sections[i].method_12254(x, y, z).method_27852(class_2246.field_22109)) {
                            real++;
                            if (!set.contains(class_2338.method_10064(baseX + x, i * 16 + y, baseZ + z))) {
                                missing++;
                            }
                        }
                    }
                }
            }
        }
        return new int[]{real, missing};
    }

    private void say(String text) {
        if (!text.equals(this.status)) {
            this.status = text;
            ModuleChat.send(this, text);
        }
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        List<Mark> list = this.marks;
        class_746 p = class_310.method_1551().field_1724;
        if (list.isEmpty() || p == null) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        int green = this.presentColor.argb() | 0xFF000000, orange = this.hiddenColor.argb() | 0xFF000000;
        class_243 eye = p.method_33571();
        boolean traced = false;
        for (Mark m : list) {
            class_2338 b = m.pos();
            int color = m.state() == State.PRESENT ? green : m.state() == State.PREDICTED ? orange : GREY;
            lines.box(new class_238(b.method_10263(), b.method_10264(), b.method_10260(), b.method_10263() + 1, b.method_10264() + 1, b.method_10260() + 1), color, m.state() == State.PRESENT ? 2.5f : 1.5f);
            if (!traced && this.tracers.get() && m.state() != State.MINED) {
                traced = true;
                lines.line(eye.field_1352, eye.field_1351 - 0.2, eye.field_1350, b.method_10263() + 0.5, b.method_10264() + 0.5, b.method_10260() + 0.5, color, 1.0f);
            }
        }
    }
}
