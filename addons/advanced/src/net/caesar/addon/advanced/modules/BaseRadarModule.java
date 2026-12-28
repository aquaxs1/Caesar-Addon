package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.PacketReceiveNettyEvent;
import net.anubis.client.event.impl.PacketSendEvent;
import net.anubis.client.event.impl.Render2DEvent;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.ChallengeToast;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.minecraft.class_10182;
import net.minecraft.class_12179;
import net.minecraft.class_12180;
import net.minecraft.class_156;
import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1309;
import net.minecraft.class_1311;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1923;
import net.minecraft.class_1935;
import net.minecraft.class_1972;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2591;
import net.minecraft.class_2596;
import net.minecraft.class_2604;
import net.minecraft.class_2626;
import net.minecraft.class_2637;
import net.minecraft.class_2672;
import net.minecraft.class_2678;
import net.minecraft.class_2680;
import net.minecraft.class_2708;
import net.minecraft.class_2724;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_2874;
import net.minecraft.class_310;
import net.minecraft.class_4184;
import net.minecraft.class_4273;
import net.minecraft.class_638;
import net.minecraft.class_6606;
import net.minecraft.class_746;
import net.minecraft.class_7923;
import net.minecraft.class_8042;
import net.minecraft.class_8589;

/**
 * Finds bases from far away, also when the server hides every block and every player of them. A base cannot hide what the server does around it: chunks near a player are
 * loaded, plants in them grow, mobs move, light is worked out again. All of that leaves marks in the packets every client gets.
 *
 * Four senses, see {@link ChunkPrint}, {@link IdClock}, {@link GrowthClock} and {@link LampScan}: the list of block states of each chunk still shows what changed since
 * the chunk was loaded, mob numbers tell whether a mob was loaded before you came, plants tell how long a chunk had company in total (also when the owner is offline), and
 * light below Y 0 shows lamps. {@link RadarField} puts them together into one place and one honest percentage.
 *
 * Where a server covers up the ground, most of that says nothing. But it leaves the topmost layers as they are, and there {@link HiddenMap} sees what players closed again: shafts under
 * a lid of grass and rooms behind hidden doors.
 *
 * Reads only what the server sends anyway, and sends nothing.
 */
public final class BaseRadarModule extends ClientModule implements HudOverlayProvider {
    private static final String ALL = "Everything", ACTIVE = "Active Bases", USED = "Old Bases";
    private static final String NEAREST = "Nearest", LIKELIEST = "Likeliest";
    private static final String CLOSED = "Closed", BOTH = "Closed And Open", OFF = "Off";
    /** Chunks beyond the ones you see in which a base can still be found. */
    static final int BEYOND = 12;
    private static final double TELEPORT = 64.0;
    /** After one of these commands a teleport brings you to a place you know, not to a find. */
    private static final Set<String> KNOWN = Set.of("home", "homes", "spawn", "afk", "hub", "lobby", "warp");
    private static final long KNOWN_MS = 20_000L;
    private static final int MAX_QUEUE = 3000;
    private static final int LOOK_TICKS = 20, LATE_CHUNKS = 12;
    /** A place counts after so many looks in a row. */
    private static final int LOOKS = 3;
    private static final long LAMP_NANOS = 1_200_000L;
    /** Light settles for a moment after a chunk arrived. */
    private static final long SETTLE_MS = 2000L;
    /** Places this close together are the same base, and closer still where both are known to the block. */
    private static final double SAME = 96.0, SAME_BLOCKS = 48.0;
    private static final double ARRIVED = 12.0;
    /** This close to an exact place you have been there, and this far off you are on your way to another one. */
    private static final double BEEN = 24.0, GONE = 48.0;
    /** So many places are looked for by their signs, and so many are shown at once. */
    private static final int MOST = 5, SHOWN = 8;
    /** So many shafts are marked in the world, the nearest ones. */
    private static final int SHAFTS = 5;
    /** Nobody takes obsidian to close a mere hole: such a shaft is worth going this many times as far. */
    private static final double GUARDED = 2.0;
    /** Below this a place is only a guess: shown on the radar, not in the world. */
    private static final double GUESS = 0.15;

    private final ModeSetting mode = this.addSetting("mode", new ModeSetting("Look For", ALL, ALL, ACTIVE, USED));
    private final NumberSetting minPercent = this.addSetting("min-percent", new NumberSetting("Ping & Tracer From %", PingLevel.DEFAULT, 20.0f, 99.0f).step(1.0f));
    private final NumberSetting minTime = this.addSetting("min-time", new NumberSetting("Old Base Min Time (min)", 30.0f, 30.0f, 300.0f).step(30.0f));
    private final ModeSetting target = this.addSetting("target", new ModeSetting("Go To", LIKELIEST, LIKELIEST, NEAREST));
    private final BooleanSetting onlyDeep = this.addSetting("only-deep", new BooleanSetting("Only Under Y 0", false));
    private final ModeSetting shaftMode = this.addSetting("shafts", new ModeSetting("Show Shafts", CLOSED, CLOSED, BOTH, OFF));
    private final BooleanSetting ignoreOwn = this.addSetting("ignore-own", new BooleanSetting("Ignore Own Places", true));
    private final BooleanSetting ignoreTorches = this.addSetting("ignore-torches", new BooleanSetting("Ignore Torches", true));
    private final BooleanSetting panel = this.addSetting("panel", new BooleanSetting("Radar Panel", true));
    private final NumberSetting panelX = this.addSetting("panel-x", new NumberSetting("Panel Position %", 50.0f, 0.0f, 100.0f).step(1.0f));
    private final NumberSetting panelY = this.addSetting("panel-y", new NumberSetting("Panel Height %", 10.0f, 0.0f, 85.0f).step(1.0f));
    private final NumberSetting panelScale = this.addSetting("panel-scale", new NumberSetting("Panel Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final NumberSetting range = this.addSetting("range", new NumberSetting("Radar Range (chunks)", 18.0f, 8.0f, 40.0f).step(1.0f));
    private final BooleanSetting showChunks = this.addSetting("show-chunks", new BooleanSetting("Show Chunks", true));
    private final NumberSetting markerY = this.addSetting("marker-y", new NumberSetting("Chunk Marker Y", 63.0f, -64.0f, 200.0f).step(1.0f));
    private final ColorSetting activeColor = this.addSetting("active-color", new ColorSetting("Active Base Color", 0xFFFF5A4F));
    private final ColorSetting usedColor = this.addSetting("used-color", new ColorSetting("Old Base Color", 0xFF4FD6A8));
    private final ColorSetting shaftColor = this.addSetting("shaft-color", new ColorSetting("Shaft Color", 0xFF5AB4FF));
    private final BooleanSetting tracer = this.addSetting("tracer", new BooleanSetting("Tracer", true));
    private final BooleanSetting labels = this.addSetting("labels", new BooleanSetting("Labels", true));
    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat Alerts", true));
    private final BooleanSetting sound = this.addSetting("sound", new BooleanSetting("Sound", true));
    private final BooleanSetting reasons = this.addSetting(FlagReasons.OPTION_ID, new BooleanSetting("Show Reasons", true));

    /** Reads the packets away from the game and network threads; its core is only touched on its own thread. */
    private static final class Desk {
        private final ExecutorService thread = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Caesar base radar");
            t.setDaemon(true);
            t.setPriority(Thread.NORM_PRIORITY - 1);
            return t;
        });
        private final AtomicInteger queued = new AtomicInteger();
        private RadarCore core;

        void run(Work work) {
            if (this.queued.incrementAndGet() > MAX_QUEUE) {
                this.queued.decrementAndGet();
                return;
            }
            try {
                this.thread.execute(() -> {
                    try {
                        if (this.core == null) {
                            this.core = new RadarCore(States.ALL);
                        }
                        work.on(this.core);
                    } catch (RuntimeException e) {
                        // one odd packet must not stop the radar
                    } finally {
                        this.queued.decrementAndGet();
                    }
                });
            } catch (RejectedExecutionException e) {
                this.queued.decrementAndGet(); // turned off meanwhile
            }
        }
    }

    /** A find you know about. first: what it was when it showed up, it is filed under that chunk because the middle moves a little while you walk. */
    private static final class Place {
        final RadarCore.Find first;
        /** For how many looks in a row it was there, up to {@link #LOOKS}, and the last of them. */
        int looks, last;
        boolean told;

        Place(RadarCore.Find first) {
            this.first = first;
        }

        long chunk() {
            return class_1923.method_8331((int) Math.floor(this.first.x()) >> 4, (int) Math.floor(this.first.z()) >> 4);
        }
    }

    private volatile Desk desk;
    private volatile RadarCore.Shot shot = RadarCore.Shot.EMPTY;
    /** The one the finds are from. */
    private RadarCore.Shot sorted = RadarCore.Shot.EMPTY;

    /** Chunks were loaded before the module was turned on: what is in them is read once from the game. */
    private boolean late;
    private volatile double netX, netZ;
    /** Until then a teleport brings you to a place of {@link #KNOWN}. */
    private volatile long knownUntil;
    /** Lowest section and number of sections of the world the next chunks belong to; the game itself switches a moment after the packet. */
    private volatile int lowest = -4, sections = 24;
    /** View distance as the server set it; the one in the video settings can be smaller. */
    private volatile int serverView = 8;
    private class_638 level;
    private int ticks;
    /** Chunks whose light still has to be looked at, with the time they arrived. */
    private final LongArrayFIFOQueue lampQueue = new LongArrayFIFOQueue();
    private final LongOpenHashSet lampSeen = new LongOpenHashSet();
    private int litChunks, darkChunks;
    private long lampStart;
    private final Map<Integer, double[]> moving = new HashMap<>();

    /** The places to show, newest state. */
    private List<RadarCore.Find> finds = List.of();
    private volatile Map<Long, RadarCore.Find> flagged = Map.of();
    private RadarCore.Find goal;
    private final List<Place> places = new ArrayList<>();
    private int look;
    /** Places you skipped and places you have been to. */
    private final List<RadarCore.Find> skipped = new ArrayList<>(), been = new ArrayList<>();
    /** Shafts to go to, the best first, and those that lead down to a find. */
    private List<ShaftMap.Shaft> shafts = List.of(), ways = List.of();
    private final List<ShaftMap.Shaft> skippedShafts = new ArrayList<>();
    private boolean leads;

    public BaseRadarModule() {
        super("base-radar", "Base Radar", "Finds bases up to 250 blocks away by what they do to the chunks around them. Where a server hides the ground it finds shafts and rooms that players closed again, which nobody sees from above.", ModuleCategory.BASE_RAID);
        BooleanSetting notifications = this.usesNotifications();
        this.sound.visibleWhen(notifications::get);
        this.minTime.visibleWhen(() -> !this.mode.is(ACTIVE));
        for (NumberSetting s : new NumberSetting[]{this.panelX, this.panelY, this.panelScale, this.range}) {
            s.visibleWhen(this.panel::get);
        }
        this.markerY.visibleWhen(this.showChunks::get);
        this.shaftColor.visibleWhen(() -> !this.shaftMode.is(OFF));
        this.ignoreTorches.onChange(this.lampSeen::clear);
        this.addSetting("next", new ActionSetting("Next Place", this::skip));
        this.addSetting("check", new ActionSetting("Check Server", this::check));
        this.addSetting("record", new ActionSetting("Record", this::record));
        this.addSetting("clear", new ActionSetting("Clear", this::clear));
    }

    // finders ping from 80 % on, not from 60 % any more. A percentage somebody chose stays.
    @Override
    public int settingsVersion() {
        return 1;
    }

    @Override
    public void migrateSettings(int from) {
        PingLevel.lift(this.minPercent);
    }

    @Override
    protected void onEnable() {
        this.restart();
        this.desk = new Desk();
        this.level = class_310.method_1551().field_1687;
        this.late = this.level != null;
        this.lateAt = 0;
        if (this.level != null) {
            this.lowest = this.level.method_31607() >> 4;
            this.sections = this.level.method_31605() >> 4;
        }
        if (class_310.method_1551().field_1724 instanceof class_746 me) {
            this.lastX = me.method_23317();
            this.lastZ = me.method_23321();
        }
        this.on(PacketReceiveNettyEvent.TYPE, e -> this.onPacket(e.packet));
        this.on(PacketSendEvent.TYPE, e -> {
            String command = PayModule.commandOf(e.packet);
            if (command != null) {
                this.knownUntil = KNOWN.contains(command.trim().toLowerCase(Locale.ROOT).split("\\s+")[0]) ? System.currentTimeMillis() + KNOWN_MS : 0L;
            }
        });
    }

    @Override
    protected void onDisable() {
        this.stopRecording(false);
        Desk d = this.desk;
        this.desk = null;
        if (d != null) {
            d.thread.shutdownNow();
        }
        this.reset();
    }

    private void reset() {
        this.shot = this.sorted = RadarCore.Shot.EMPTY;
        this.finds = List.of();
        this.flagged = Map.of();
        this.goal = null;
        this.shafts = List.of();
        this.ways = List.of();
        this.lampQueue.clear();
        this.lampSeen.clear();
        this.moving.clear();
        this.litChunks = 0;
        this.darkChunks = 0;
    }

    /** Forgets as well which places you know already. */
    private void restart() {
        this.reset();
        this.places.clear();
        this.skipped.clear();
        this.skippedShafts.clear();
        this.been.clear();
    }

    private void clear() {
        this.restart();
        long now = System.currentTimeMillis();
        this.run(c -> c.clear(now));
    }

    private void skip() {
        if (!this.shafts.isEmpty() && !this.leads) {
            ShaftMap.Shaft s = this.shafts.get(0);
            this.skippedShafts.add(s);
            RadarRecorder.note("skipped shaft " + s.x() + " " + s.z());
            this.sort();
            return;
        }
        if (this.goal == null) {
            ModuleChat.send(this, "Nothing found yet.");
            return;
        }
        this.skipped.add(this.goal);
        RadarRecorder.note("skipped " + Math.round(this.goal.x()) + " " + Math.round(this.goal.z()) + " " + this.goal.percent() + "%");
        this.goal = null;
        this.sort();
    }

    // ---- recording ----------------------------------------------------------------------------------------------

    /** A recording goes on when you are back in a world within this time. */
    private static final long AWAY_MS = 30_000L;
    private volatile RadarRecorder recorder;
    private long awaySince;

    /** Starts writing down what the server sends, or ends it. */
    private void record() {
        class_310 mc = class_310.method_1551();
        if (this.recorder != null) {
            this.stopRecording(true);
            return;
        }
        if (!this.isEnabled() || this.level == null || mc.field_1724 == null) {
            this.say(ModuleChat.body().text("Turn the module on and join a server first."));
            return;
        }
        try {
            RadarRecorder r = new RadarRecorder(this.serverView, this.level.method_39024(), this.lowest, this.sections);
            r.stand(mc.field_1724.method_23317(), mc.field_1724.method_23318(), mc.field_1724.method_23321());
            this.recorder = r;
            this.say(ModuleChat.body().good("Recording").text(" what the server sends and where you stand: blocks, light, mobs and sounds, no names and no chat. Use /rtp a few times, press Next Place at every wrong find and Record again at the end."));
        } catch (java.io.IOException e) {
            this.say(ModuleChat.body().danger("Could not write the recording").text(": " + e.getMessage()));
        }
    }

    private void say(ModuleChat.Body text) {
        ModuleChat.sendAlways(this, text);
    }

    /** open: shows the folder, for the one who pressed the button. */
    private void stopRecording(boolean open) {
        RadarRecorder r = this.recorder;
        if (r == null) {
            return;
        }
        this.recorder = null;
        r.close(() -> class_310.method_1551().execute(() -> {
            this.say(ModuleChat.body().good("Recording saved").text(" (" + Math.max(1, r.size() >> 20) + " MB" + (r.parts() > 1 ? " in " + r.parts() + " files" : "") + "): ").value("config/caesar/recordings/" + r.file.getFileName()));
            if (open) {
                class_156.method_668().method_60932(r.file.getParent());
            }
        }));
    }

    // ---- packets ------------------------------------------------------------------------------------------------

    private interface Work {
        void on(RadarCore core);
    }

    /** Hands work to the radar's own thread, in order. */
    private void run(Work work) {
        Desk d = this.desk;
        if (d != null) {
            d.run(work);
        }
    }

    /** What the core needs to know of the game's 30000 block states. Built once, on the radar's thread. */
    private static final class States {
        static final RadarStates ALL = new RadarStates(class_2248.field_10651.method_10204(), id -> {
            String text = String.valueOf((Object) class_2248.field_10651.method_10200(id)); // Block{minecraft:kelp}[age=3]
            int colon = text.indexOf(':'), end = text.indexOf('}');
            return colon < 0 || end < colon ? text : text.substring(colon + 1, end) + text.substring(end + 1);
        }, id -> class_2248.field_10651.method_10200(id) instanceof class_2680 s && s.method_31709(), id -> class_2248.field_10651.method_10200(id) instanceof class_2680 s && s.method_26216());
    }

    private void onPacket(class_2596<?> packet) {
        long now = System.currentTimeMillis();
        if (packet instanceof class_8042 bundle) { // each mob comes with its data in one of these
            for (class_2596<?> part : bundle.method_48324()) {
                this.onPacket(part);
            }
            return;
        }
        RadarRecorder rec = this.recorder;
        if (rec != null) {
            rec.packet(packet);
        }
        if (packet instanceof class_2672 chunk) {
            this.chunk(chunk, now);
        } else if (packet instanceof class_2604 mob) {
            class_1299<?> type = mob.method_11169();
            int id = mob.method_11167();
            double x = mob.method_11175(), z = mob.method_11176();
            boolean natural = comesWithChunk(type), counted = isCounted(type);
            this.run(c -> c.mob(id, natural, counted, x, z, now));
            String name = class_7923.field_41177.method_10221(type).method_12832();
            if (RadarStates.worthOf(name) > 0) {
                double y = mob.method_11174();
                this.run(c -> c.thing(name, x, y, z));
            }
        } else if (packet instanceof class_2626 block) {
            Changes changes = new Changes(this.lowest);
            changes.add(block.method_11309(), block.method_11308());
            this.run(c -> c.blocks(changes.cx, changes.cz, changes.all.toIntArray(), now));
        } else if (packet instanceof class_2637 blocks) {
            Changes changes = new Changes(this.lowest);
            blocks.method_30621(changes::add);
            this.run(c -> c.blocks(changes.cx, changes.cz, changes.all.toIntArray(), now));
        } else if (packet instanceof class_2708 position) {
            class_746 me = class_310.method_1551().field_1724;
            class_10182 to = me == null ? position.comp_3228() : class_10182.method_63639(class_10182.method_63638(me), position.comp_3228(), position.comp_3229());
            double x = to.comp_3148().field_1352, z = to.comp_3148().field_1350;
            if (rec != null) {
                rec.position(x, to.comp_3148().field_1351, z);
            }
            if (sq(x - this.netX) + sq(z - this.netZ) > TELEPORT * TELEPORT) {
                boolean known = now < this.knownUntil;
                this.run(c -> {
                    c.arrive(x, z, now);
                    if (known) {
                        c.own(x, z);
                    }
                });
            }
            this.netX = x;
            this.netZ = z;
        } else if (packet instanceof class_2678 login) {
            int id = login.comp_88();
            this.serverView = login.comp_98();
            this.height(login.comp_1727());
            if (rec != null) {
                rec.login(id, login.comp_98(), login.comp_169());
                rec.world(this.lowest, this.sections);
            }
            this.run(c -> c.login(id, now));
            this.netX = Double.MAX_VALUE;
        } else if (packet instanceof class_4273 radius) {
            this.serverView = radius.method_20206();
        } else if (packet instanceof class_2724 world) {
            this.height(world.comp_1728());
            if (rec != null) {
                rec.world(this.lowest, this.sections);
            }
            this.run(c -> c.world(now));
            this.netX = Double.MAX_VALUE;
        }
    }

    /** Changed blocks of one chunk the way {@link RadarCore#blocks} wants them, each with the state the game has there until it gets to this packet. */
    private static final class Changes {
        final IntArrayList all = new IntArrayList(3);
        private final class_638 level = class_310.method_1551().field_1687;
        private final int bottom;
        int cx, cz;

        Changes(int lowestSection) {
            this.bottom = lowestSection * 16;
        }

        void add(class_2338 at, class_2680 state) {
            this.cx = at.method_10263() >> 4;
            this.cz = at.method_10260() >> 4;
            boolean loaded = this.level != null && this.level.method_2935().method_12123(this.cx, this.cz);
            this.all.add(at.method_10264() - this.bottom << 8 | (at.method_10260() & 15) << 4 | at.method_10263() & 15);
            this.all.add(loaded ? class_2248.method_9507(this.level.method_8320(at)) : -1);
            this.all.add(class_2248.method_9507(state));
        }
    }

    private void height(class_8589 world) {
        class_2874 type = world.comp_1553().comp_349();
        this.lowest = type.comp_651() >> 4;
        this.sections = type.comp_652() >> 4;
    }

    /** Copies what is needed out of the packet; the game goes on writing into its light. */
    private void chunk(class_2672 packet, long now) {
        int lowest = this.lowest, count = this.sections;
        class_2540 buffer = packet.method_38598().method_38586();
        byte[] data = new byte[buffer.readableBytes()];
        buffer.method_52979(data);
        class_6606 light = packet.method_38599();
        long dark = dark(light.method_38601(), light.method_38606(), count) | dark(light.method_38608(), light.method_38610(), count);
        int cx = packet.method_11523(), cz = packet.method_11524();
        List<RadarCore.Spot> entities = new ArrayList<>();
        packet.method_38598().method_38587(cx, cz).accept((pos, type, tag) -> {
            if (class_2591.method_11033(type) != null) {
                entities.add(new RadarCore.Spot(pos.method_10263() + 0.5, pos.method_10264() + 0.5, pos.method_10260() + 0.5, class_2591.method_11033(type).method_12832(), 0.0));
            }
        });
        this.run(c -> c.chunk(cx, cz, data, lowest, count, dark, entities, now));
    }

    /** Sections whose light was sent though it is all zero: the server wrote into it since the chunk was loaded. The light starts one section below the world. */
    private static long dark(BitSet mask, List<byte[]> data, int sections) {
        long out = 0L;
        int n = 0;
        for (int i = mask.nextSetBit(0); i >= 0 && n < data.size(); i = mask.nextSetBit(i + 1)) {
            boolean zero = true;
            for (byte b : data.get(n++)) {
                if (b != 0) {
                    zero = false;
                    break;
                }
            }
            if (zero && i > 0 && i <= sections) {
                out |= 1L << i - 1;
            }
        }
        return out;
    }

    /** Animals and other things that are saved with the chunk and are not simply spawned next to you. */
    private static boolean comesWithChunk(class_1299<?> type) {
        return type.method_5891() == class_1311.field_6294 || type == class_1299.field_6043 || type == class_1299.field_28401 || type == class_1299.field_6120 || type == class_1299.field_6077
            || type == class_1299.field_6126 || type == class_1299.field_6096 || type == class_1299.field_6147;
    }

    /** Players and what plugins draw signs and shop figures with may carry made up numbers. */
    private static boolean isCounted(class_1299<?> type) {
        return type != class_1299.field_6097 && type != class_1299.field_6131 && type != class_1299.field_42457 && type != class_1299.field_42456 && type != class_1299.field_42460 && type != class_1299.field_42623;
    }

    // ---- every tick ---------------------------------------------------------------------------------------------

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        if (mc.field_1687 == null || me == null) {
            if (this.level != null) {
                this.level = null;
                this.reset();
                this.awaySince = System.currentTimeMillis();
            }
            // an RTP may lead to another server of the same network, that takes a moment
            if (this.recorder != null && System.currentTimeMillis() - this.awaySince > AWAY_MS) {
                this.stopRecording(false);
            }
            return;
        }
        double x = me.method_23317(), z = me.method_23321();
        long now = System.currentTimeMillis();
        if (mc.field_1687 != this.level || sq(x - this.lastX) + sq(z - this.lastZ) > TELEPORT * TELEPORT) {
            // another place: what was found at the last one does not belong here. After a short jump many chunks are still there and do not come again
            this.late = mc.field_1687 == this.level;
            this.lateAt = 0;
            if (this.late) {
                this.reset();
            } else {
                this.level = mc.field_1687;
                this.restart();
            }
        }
        this.lastX = x;
        this.lastZ = z;
        this.netX = x;
        this.netZ = z;
        this.ticks++;
        if (this.late) {
            this.late = this.readLoaded(me);
        }
        if (this.ticks % 5 == 0) {
            int sim = this.level.method_39024(), view = this.serverView;
            this.run(c -> {
                c.distances(sim, view);
                c.stand(x, z, now);
            });
            this.watchMobs(now);
        }
        this.lookAtLamps(me, now);
        RadarRecorder rec = this.recorder;
        if (rec != null && this.ticks % 20 == 0) {
            rec.stand(x, me.method_23318(), z);
            if (rec.isFull()) {
                this.stopRecording(false);
            }
        }
        if (this.ticks % LOOK_TICKS == 0) {
            this.run(c -> this.shot = c.look(System.currentTimeMillis(), 0.05, MOST));
            this.sort();
        }
    }

    private double lastX, lastZ;
    private int lateAt;

    /** Hands over some of the chunks that are there already, nearest first; false when all are done. */
    private boolean readLoaded(class_746 me) {
        int r = class_310.method_1551().field_1690.method_38521(), side = 2 * r + 1, cx = (int) Math.floor(me.method_23317()) >> 4, cz = (int) Math.floor(me.method_23321()) >> 4;
        long now = System.currentTimeMillis();
        for (int n = 0; n < LATE_CHUNKS && this.lateAt < side * side; this.lateAt++) {
            int x = cx - r + this.lateAt % side, z = cz - r + this.lateAt / side;
            if (!this.level.method_2935().method_12123(x, z) || this.shot.marks().containsKey(RadarCore.key(x, z))) {
                continue;
            }
            class_2818 chunk = this.level.method_8497(x, z);
            class_2540 buffer = new class_2540(Unpooled.buffer(1 << 16));
            for (class_2826 section : chunk.method_12006()) {
                section.method_12257(buffer);
            }
            byte[] data = new byte[buffer.readableBytes()];
            buffer.method_52979(data);
            int lowest = this.level.method_31607() >> 4, count = chunk.method_12006().length;
            this.run(c -> c.late(x, z, data, lowest, count, now));
            n++;
        }
        return this.lateAt < side * side;
    }

    /** Mobs only move where some player is close. */
    private void watchMobs(long now) {
        Map<Integer, double[]> seen = new HashMap<>();
        for (class_1297 e : this.level.method_18112()) {
            if (!(e instanceof class_1309) || e == class_310.method_1551().field_1724) {
                continue;
            }
            double[] is = {e.method_23317(), e.method_23318(), e.method_23321()}, was = this.moving.get(e.method_5628());
            seen.put(e.method_5628(), is);
            if (was != null && sq(is[0] - was[0]) + sq(is[1] - was[1]) + sq(is[2] - was[2]) > 0.01) {
                int cx = (int) Math.floor(is[0]) >> 4, cz = (int) Math.floor(is[2]) >> 4;
                this.run(c -> c.change(cx, cz, now));
            }
        }
        this.moving.clear();
        this.moving.putAll(seen);
    }

    /** Looks through the light of the chunks around, a little each tick. */
    private void lookAtLamps(class_746 me, long now) {
        if (this.lampQueue.isEmpty()) {
            if (this.ticks % 20 != 0) {
                return;
            }
            int cx = (int) Math.floor(me.method_23317()) >> 4, cz = (int) Math.floor(me.method_23321()) >> 4, r = Math.max(2, class_310.method_1551().field_1690.method_38521());
            List<int[]> next = new ArrayList<>();
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (!this.lampSeen.contains(class_1923.method_8331(cx + dx, cz + dz)) && this.level.method_2935().method_12123(cx + dx, cz + dz)) {
                        next.add(new int[]{dx, dz});
                    }
                }
            }
            next.sort(Comparator.comparingInt(c -> c[0] * c[0] + c[1] * c[1]));
            for (int[] c : next) {
                this.lampQueue.enqueue(class_1923.method_8331(cx + c[0], cz + c[1]));
            }
            this.lampStart = now + SETTLE_MS;
            return;
        }
        if (now < this.lampStart) {
            return;
        }
        long until = System.nanoTime() + LAMP_NANOS;
        while (!this.lampQueue.isEmpty() && System.nanoTime() < until) {
            long key = this.lampQueue.dequeueLong();
            int cx = class_1923.method_8325(key), cz = class_1923.method_8332(key);
            LampScan.Result result = LampScan.scan(this.level, cx, cz, 0, 13);
            if (result == null) {
                continue; // at the edge of view, its turn comes once the next chunks are there
            }
            this.lampSeen.add(key);
            if (result.deepLight()) {
                this.litChunks++;
            } else {
                this.darkChunks++;
            }
            List<RadarCore.Spot> spots = new ArrayList<>();
            for (LampScan.Light l : result.lamps(this.level, true, true, this.ignoreTorches.get())) {
                String what = this.lamp(l);
                if (what != null && !(this.ignoreTorches.get() && what.equals(RadarCore.TORCH))) {
                    spots.add(new RadarCore.Spot(l.x() + 0.5, l.y() + 0.5, l.z() + 0.5, what, 0.0));
                }
            }
            this.run(c -> c.lamps(cx, cz, spots));
        }
    }

    /** What a light says: a torch, a lamp nature does not have, or null. Measured in 6000 wild chunks: hidden light of 15 is lava or a copper bulb, 12 a bulb, 10 a soul lantern. */
    private String lamp(LampScan.Light l) {
        class_2338 at = new class_2338(l.x(), l.y(), l.z());
        if (l.hidden()) {
            // glow berries shine like torches, but only grow there
            return l.level() == 15 || this.level.method_23753(at).method_40225(class_1972.field_29218) ? null : RadarCore.TORCH;
        }
        String id = LampScan.id(this.level.method_8320(at));
        return switch (id) {
            case "torch", "wall_torch", "furnace", "blast_furnace", "smoker" -> RadarCore.TORCH;
            case "redstone_lamp", "campfire", "respawn_anchor", "light" -> null;
            default -> id.contains("copper") || id.contains("candle") ? null : id;
        };
    }

    // ---- finds --------------------------------------------------------------------------------------------------

    private boolean wanted(RadarCore.Find f) {
        RadarField.Area a = f.area();
        if (this.ignoreOwn.get() && f.own() || this.onlyDeep.get() && f.y() >= 0.0) {
            return false;
        }
        if (a.online()) {
            return !this.mode.is(USED);
        }
        // where the server hides whether somebody is around, a base may be either
        return !(f.alone() && this.mode.is(ACTIVE)) && (a.grown() >= this.minTime.get() || !f.spots().isEmpty());
    }

    private static boolean same(RadarCore.Find a, RadarCore.Find b) {
        boolean blocks = a.exact() && b.exact();
        double apart = blocks ? SAME_BLOCKS : SAME;
        return sq(a.x() - b.x()) + sq(a.z() - b.z()) < apart * apart && (!blocks || a.deep() == b.deep());
    }

    private static boolean isIn(List<RadarCore.Find> places, RadarCore.Find f) {
        return places.stream().anyMatch(p -> same(p, f));
    }

    private boolean isSure(RadarCore.Find f) {
        return f.percent() >= this.minPercent.getInt() && !isIn(this.skipped, f);
    }

    /** You were there and left again. */
    private boolean isDone(RadarCore.Find f) {
        return isIn(this.been, f) && sq(f.x() - this.lastX) + sq(f.z() - this.lastZ) > GONE * GONE;
    }

    /** Picks what to show out of the newest result, and tells about a place once it has stayed for a few looks. */
    private void sort() {
        class_746 me = class_310.method_1551().field_1724;
        if (me == null) {
            return;
        }
        this.sorted = this.shot;
        double x = me.method_23317(), z = me.method_23321();
        Comparator<RadarCore.Find> nearest = Comparator.comparingDouble(f -> sq(f.x() - x) + sq(f.z() - z));
        // what stands on the ground is there for everybody to see, what lies below it is worth more
        Comparator<RadarCore.Find> order = this.target.is(NEAREST) ? nearest : Comparator.comparing((RadarCore.Find f) -> !(f.deep() && this.isSure(f))).thenComparing(RadarCore.Find::open).thenComparing(f -> -f.percent()).thenComparing(nearest);
        this.finds = this.sorted.finds().stream().filter(f -> f.area().chance() >= GUESS && this.wanted(f)).sorted(Comparator.comparing((RadarCore.Find f) -> !this.isSure(f)).thenComparing(order)).limit(SHOWN).toList();
        for (RadarCore.Find f : this.finds) {
            // from above you see what stands on the ground, but not what lies below it
            double up = f.deep() ? f.y() - me.method_23318() : 0.0;
            if (f.exact() && sq(f.x() - x) + sq(f.z() - z) + up * up < BEEN * BEEN && !isIn(this.been, f)) {
                this.been.add(f);
            }
        }
        this.goal = this.finds.stream().filter(f -> !isIn(this.skipped, f)).min(Comparator.comparing(this::isDone)).orElse(null);
        Map<Long, RadarCore.Find> flags = new HashMap<>();
        RadarCore.Find news = null;
        this.look++;
        for (RadarCore.Find f : this.finds) {
            if (!this.isSure(f)) {
                continue;
            }
            Place p = this.places.stream().filter(o -> same(o.first, f)).findFirst().orElse(null);
            if (p == null) {
                p = new Place(f);
                this.places.add(p);
            }
            if (p.looks < LOOKS) {
                p.looks = p.last == this.look - 1 ? p.looks + 1 : 1;
                p.last = this.look;
            }
            // chunks still stream in after a teleport: a place has to stay before it counts
            if (p.looks < LOOKS) {
                continue;
            }
            flags.putIfAbsent(p.chunk(), f);
            // where many players built there would be no end to it, so above the ground only the place it leads to is told
            if (!p.told && news == null && (f.deep() || f == this.goal)) {
                p.told = true;
                news = f;
            }
        }
        this.flagged = Map.copyOf(flags);
        if (news != null) {
            this.alert(news, Math.sqrt(sq(news.x() - x) + sq(news.z() - z)));
        }
        this.shafts = this.shafts(x, z);
        this.leads = this.leads(x, z);
        this.ways = this.shaftMode.is(OFF) ? List.of() : this.sorted.passed().stream().filter(s -> this.finds.stream().anyMatch(f -> f.deep() && this.isSure(f) && s.away(f.x(), f.z()) < SAME_BLOCKS)).toList();
    }

    private List<ShaftMap.Shaft> shafts(double x, double z) {
        List<ShaftMap.Shaft> out = new ArrayList<>();
        if (!this.shaftMode.is(OFF)) {
            out.addAll(this.sorted.closed());
            out.addAll(this.ignoreOwn.get() ? List.of() : this.sorted.own());
            out.addAll(this.shaftMode.is(BOTH) ? this.sorted.open() : List.of());
        }
        out.removeIf(s -> this.skippedShafts.stream().anyMatch(s::same));
        Comparator<ShaftMap.Shaft> nearest = Comparator.comparingDouble(s -> s.away(x, z));
        out.sort(this.target.is(NEAREST) ? nearest : Comparator.comparing((ShaftMap.Shaft s) -> !s.closed()).thenComparing(s -> s.away(x, z) / (s.closed() && s.lid().contains("obsidian") ? GUARDED : 1.0)));
        return out;
    }

    /** The goal comes before the first shaft. What stands there for everybody to see was most likely raided long ago, so that has to wait until no closed shaft is left. */
    private boolean leads(double x, double z) {
        RadarCore.Find f = this.goal;
        if (f == null || !this.isSure(f) || this.isDone(f)) {
            return false;
        }
        ShaftMap.Shaft s = this.shafts.isEmpty() ? null : this.shafts.get(0);
        return s == null || (this.target.is(NEAREST) ? sq(f.x() - x) + sq(f.z() - z) <= sq(s.away(x, z)) : !(f.open() && s.closed()));
    }

    static String title(RadarCore.Find f) {
        boolean online = f.area().online();
        if (f.shut()) {
            return "Closed room";
        }
        if (f.open() && f.percent() >= PingLevel.DEFAULT) {
            return "Open base";
        }
        if (f.percent() < PingLevel.DEFAULT) {
            return online && f.area().chance() >= 0.6 ? "Someone is there" : "Maybe a base";
        }
        return online ? "Base, someone is there" : f.alone() ? "Base, nobody is there" : "Base";
    }

    /** What speaks for it, the strongest first. */
    static List<String> why(RadarCore.Find f) {
        RadarField.Area a = f.area();
        List<String> out = new ArrayList<>();
        Map<String, Integer> hidden = new LinkedHashMap<>();
        for (RadarCore.Spot s : f.spots()) {
            if (!s.open()) {
                hidden.merge(s.what().replace('_', ' '), 1, Integer::sum);
            }
        }
        if (!hidden.isEmpty()) {
            out.add("hidden here: " + list(hidden));
        }
        if (!f.built().isEmpty()) {
            out.add((f.shut() ? "closed off under the surface with " : "stands there: ") + list(f.built()));
        }
        if (a.changed() > 0) {
            out.add(a.changed() + " of " + a.seen() + " chunks changed before you came");
        }
        if (a.old() > 0) {
            out.add("mobs loaded " + (a.minutes() >= 1.5 ? time(a.minutes()) + " ago" : "before you") + " in " + a.old() + " of " + a.mobs() + " chunks");
        }
        if (a.grown() > 0.0) {
            out.add("plants had company for " + time(a.grown()) + " or more");
        }
        return out;
    }

    /** The first three of these, with how many there are. */
    private static String list(Map<String, Integer> kinds) {
        return kinds.entrySet().stream().limit(3).map(e -> e.getValue() + "x " + e.getKey()).collect(Collectors.joining(", "));
    }

    static String time(double minutes) {
        return minutes >= 90.0 ? String.format(Locale.ROOT, "%.1fh", minutes / 60.0) : Math.round(minutes) + "min";
    }

    private void alert(RadarCore.Find f, double distance) {
        int x = (int) Math.floor(f.x()), z = (int) Math.floor(f.z());
        String height = Double.isNaN(f.y()) ? "" : ", Y " + (int) Math.floor(f.y());
        List<String> why = why(f);
        if (this.chat.get()) {
            ModuleChat.send(this, ModuleChat.body().warn(title(f) + " (" + f.percent() + "%)").text(" at ").value(x + " " + z + height).text(", " + Markers.distance(distance) + " away" + (why.isEmpty() ? "" : ": " + String.join("; ", why))));
        }
        if (this.notificationsOn()) {
            ChallengeToast.addOrUpdate(new class_1799((class_1935) class_1802.field_8251), this.name(), class_2561.method_43470(title(f) + " " + f.percent() + "%: " + x + ", " + z + height), this.sound.get());
        }
    }

    /** Seen in a recording from such a server: inside rock it uncovers only 16 blocks around you, in caves, long tunnels and rooms below Y 0 up to eight chunks, and an open shaft all the way down. */
    private static final String CAVES = "Walk through caves and tunnels below Y 0, there this server shows you the most";

    /** Which of the senses work on this server. */
    private void check() {
        RadarCore.Shot s = this.shot;
        if (!this.isEnabled() || s.chunks() < 40) {
            ModuleChat.send(this, "Turn the module on, join a server and wait until the chunks around you are loaded.");
            return;
        }
        RadarCore.Tricks tricks = s.tricks();
        ModuleChat.send(this, "What this server gives away, from " + s.chunks() + " chunks:");
        ModuleChat.send(this, "Changed blocks: " + (tricks.covers() ? "the server covers up the ground, only what works or grows counts: " + s.changed() + " chunks"
            : s.changed() > 0 ? "works, " + s.changed() + " chunks changed before you came" : "nothing changed here yet, check again near other players"));
        ModuleChat.send(this, "Mob numbers: " + (s.mobs() == 0 ? "no mobs sent here" : tricks.numbers() ? "made up by the server, not used" : s.idsPerSecond() <= 0.0 ? "still measuring, " + s.mobs() + " chunks with mobs"
            : "works, " + s.old() + " of " + s.mobs() + " chunks were loaded before you"));
        ModuleChat.send(this, "Plants: " + (s.plants() == 0 ? "nothing that grows here" : (tricks.ages() ? "their age is made up by the server, only their height is used, " : "works, ") + s.plants() + " chunks tell the time, " + s.grown() + " of them were used for long"));
        int all = this.litChunks + this.darkChunks;
        ModuleChat.send(this, "Light below Y 0: " + (all < 40 ? "still looking" : this.litChunks == 0 ? "hidden by the server" : this.litChunks + " of " + all + " chunks have some"));
        ModuleChat.send(this, "Machines and storage in sight: " + (s.built() == 0 ? "none so far" : s.built() + (s.built() == 1 ? " place" : " places")));
        ModuleChat.send(this, "Shafts that players closed again: " + (s.closed().isEmpty() ? "none around here" : s.closed().size() + " around here"));
        long rooms = s.finds().stream().filter(RadarCore.Find::shut).count();
        ModuleChat.send(this, "Rooms closed off under the surface: " + (rooms == 0 ? "none around here" : rooms + " around here"));
        if (!s.looted().isEmpty()) {
            ModuleChat.send(this, "Loot drops and raided places: " + s.looted().size() + " around here, not marked");
        }
        if (tricks.covers()) {
            ModuleChat.send(this, "Open shafts: " + s.open().size() + (this.shaftMode.is(BOTH) || s.open().isEmpty() ? "" : ", not marked because somebody was down there before you"));
            ModuleChat.send(this, CAVES);
        }
        if (s.fresh() > 0) {
            ModuleChat.send(this, s.fresh() + " chunks were made just now, nobody has ever been there.");
        }
    }

    // ---- for the reasons card and the find list -----------------------------------------------------------------

    boolean showReasons() {
        return this.reasons.get();
    }

    LongSet chunks() {
        return new LongOpenHashSet(this.flagged.keySet());
    }

    RadarCore.Find findIn(long chunkKey) {
        return this.flagged.get(chunkKey);
    }

    /** The finds take this chunk and the ones around it into account. */
    boolean knows(int cx, int cz) {
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                if (!this.sorted.marks().containsKey(RadarCore.key(x, z)) && this.level != null && this.level.method_2935().method_12123(x, z)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** What is found around there stands in the open, see {@link RadarCore.Find}, or is what a loot drop or a raid left behind. */
    boolean isOpen(double x, double z) {
        List<RadarCore.Find> near = this.sorted.finds().stream().filter(f -> sq(f.x() - x) + sq(f.z() - z) < SAME_BLOCKS * SAME_BLOCKS).toList();
        boolean looted = this.sorted.looted().stream().anyMatch(k -> sq(RadarCore.keyX(k) * 16 + 8 - x) + sq(RadarCore.keyZ(k) * 16 + 8 - z) < SAME_BLOCKS * SAME_BLOCKS);
        return (looted || !near.isEmpty()) && near.stream().allMatch(RadarCore.Find::open);
    }

    // ---- drawing ------------------------------------------------------------------------------------------------

    private int color(RadarCore.Find f) {
        return (f.area().online() ? this.activeColor : this.usedColor).argb() | 0xFF000000;
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_310 mc = class_310.method_1551();
        class_243 eye = Markers.eye(mc);
        if (eye == null || this.level == null) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        double y = this.markerY.get() + 0.02;
        if (this.showChunks.get()) {
            this.drawChunks(eye, y);
        }
        this.drawShafts(lines, eye);
        for (RadarCore.Find f : this.finds) {
            if (!this.isSure(f)) {
                continue;
            }
            int rgb = this.color(f);
            boolean here = f == this.goal;
            RadarField.Area a = f.area();
            Shapes.ring(lines, a.x(), y, a.z(), Math.max(8.0, a.off()), 0, Shapes.withAlpha(rgb, here ? 0.9f : 0.5f), here ? 2.5f : 1.5f, 40);
            double bottom = Double.isNaN(f.y()) ? -64.0 : f.y();
            lines.line(new class_243(f.x(), bottom, f.z()), new class_243(f.x(), 200.0, f.z()), Shapes.withAlpha(rgb, here ? 0.8f : 0.4f), here ? 3.0f : 1.5f);
            for (RadarCore.Spot s : f.spots()) {
                double r = s.what().startsWith("light") ? 0.5 : 0.55;
                lines.box(new class_238(s.x() - r, s.y() - r, s.z() - r, s.x() + r, s.y() + r, s.z() + r), rgb, 2.0f);
            }
            if (here && this.tracer.get() && (this.leads || this.shafts.isEmpty())) {
                lines.line(ahead(eye), new class_243(f.x(), Double.isNaN(f.y()) ? y : f.y(), f.z()), Shapes.withAlpha(rgb, 0.75f), 2.0f);
            }
        }
    }

    /** Where the crosshair points, to start a tracer there. */
    private static class_243 ahead(class_243 eye) {
        class_4184 camera = class_310.method_1551().field_1773.method_19418();
        return eye.method_1019(class_243.method_1030(camera.method_19329(), camera.method_19330()));
    }

    /** A line up from each of the nearest shafts. Closed ones have a box around the lid, and around the first one, if it is open, there is the ring you have to get into. */
    private void drawShafts(FoglessLines lines, class_243 eye) {
        int rgb = this.shaftColor.argb();
        for (ShaftMap.Shaft s : this.ways) {
            lines.line(new class_243(s.x() + 0.5, s.bottom(), s.z() + 0.5), new class_243(s.x() + 0.5, 200.0, s.z() + 0.5), Shapes.withAlpha(rgb, 0.8f), 2.5f);
        }
        for (int i = 0; i < Math.min(SHAFTS, this.shafts.size()); i++) {
            ShaftMap.Shaft s = this.shafts.get(i);
            double x = s.x() + 0.5, z = s.z() + 0.5;
            lines.line(new class_243(x, s.bottom(), z), new class_243(x, 200.0, z), Shapes.withAlpha(rgb, i == 0 ? 0.8f : 0.4f), i == 0 ? 2.5f : 1.5f);
            if (s.closed()) {
                lines.box(new class_238(s.x() - 0.02, s.top() - 0.02, s.z() - 0.02, s.x() + 1.02, s.top() + 1.02, s.z() + 1.02), rgb | 0xFF000000, 2.0f);
            }
            if (i > 0) {
                continue;
            }
            if (!s.closed()) {
                Shapes.ring(lines, x, Math.max(s.top() + 1.5, Math.min(eye.field_1351 - 3.0, 200.0)), z, ShaftMap.REACH, 0, Shapes.withAlpha(rgb, 0.8f), 2.0f, 40);
            }
            if (this.tracer.get() && !this.leads) {
                lines.line(ahead(eye), new class_243(x, s.top() + 1.0, z), Shapes.withAlpha(rgb, 0.6f), 1.5f);
            }
        }
    }

    /** What the radar knows about the chunks around, as tinted squares on the ground. */
    private void drawChunks(class_243 eye, double y) {
        int px = (int) Math.floor(eye.field_1352) >> 4, pz = (int) Math.floor(eye.field_1350) >> 4, reach = 14;
        Map<Long, Integer> marks = this.shot.marks();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int mark = marks.getOrDefault(RadarCore.key(px + dx, pz + dz), 0), rgb = tint(mark);
                if (rgb == 0) {
                    continue;
                }
                double x = (px + dx) * 16.0, z = (pz + dz) * 16.0;
                class_12180.method_75541(new class_238(x + 0.5, y, z + 0.5, x + 15.5, y + 0.02, z + 15.5), class_12179.method_75537(Shapes.withAlpha(rgb, 0.45f), 1.0f, Shapes.withAlpha(rgb, 0.16f))).method_75533();
            }
        }
    }

    /** The clearest sign of a chunk; 0: nothing special. */
    private static int tint(int mark) {
        return (mark & RadarCore.LAMP) != 0 ? 0xFFE066 : (mark & RadarCore.OLD) != 0 ? 0xFF4F6E : (mark & RadarCore.CHANGED) != 0 ? 0xFF9A3C : (mark & RadarCore.GROWN) != 0 ? 0x4FD6A8 : 0;
    }

    @EventHandler
    public void onRender2D(Render2DEvent event) {
        class_310 mc = class_310.method_1551();
        class_243 eye = Markers.eye(mc);
        if (!this.labels.get() || eye == null) {
            return;
        }
        // what counts most comes first, the others leave their text out where it would cover that
        List<float[]> cards = new ArrayList<>();
        for (RadarCore.Find f : this.finds) {
            if (!this.isSure(f)) {
                continue;
            }
            double y = Double.isNaN(f.y()) ? this.markerY.get() : f.y();
            class_243 at = new class_243(f.x(), y + 1.0, f.z());
            double distance = Math.sqrt(sq(f.x() - eye.field_1352) + sq(f.z() - eye.field_1350));
            Markers.draw(event.graphics, mc, eye, at, f.shut() ? "CLOSED ROOM" : f.open() ? "OPEN BASE" : f.alone() ? "OLD BASE" : "BASE", f.percent() + "%", Markers.distance(distance) + (Double.isNaN(f.y()) ? "" : "  Y " + (int) Math.floor(f.y())) + (f.spots().isEmpty() ? "  +-" + Math.round(f.area().off()) + "m" : ""),
                this.color(f), f == this.goal ? 1.0f : 0.8f, cards);
        }
        for (ShaftMap.Shaft s : this.ways) {
            this.label(event, eye, s, "WAY DOWN", 0.8f, cards);
        }
        for (int i = 0; i < Math.min(SHAFTS, this.shafts.size()); i++) {
            this.label(event, eye, this.shafts.get(i), this.shafts.get(i).closed() ? "CLOSED SHAFT" : "SHAFT", i == 0 ? 0.8f : 0.6f, cards);
        }
    }

    private void label(Render2DEvent event, class_243 eye, ShaftMap.Shaft s, String title, float scale, List<float[]> cards) {
        Markers.draw(event.graphics, class_310.method_1551(), eye, new class_243(s.x() + 0.5, s.top() + 3.0, s.z() + 0.5), title, "Y " + (s.closed() ? s.top() : s.bottom()), Markers.distance(s.away(eye.field_1352, eye.field_1350)), this.shaftColor.argb() | 0xFF000000, scale, cards);
    }

    @Override
    public boolean isHudOverlayEnabled() {
        class_310 mc = class_310.method_1551();
        return this.isEnabled() && this.panel.get() && mc.field_1687 != null && mc.field_1724 != null && mc.field_1755 == null && !mc.field_1690.field_1842;
    }

    /** Left, top, width and height of the panel, and the size of one of its units. */
    private float[] place(float screenW, float screenH) {
        float u = screenH / 540.0f * this.panelScale.get(), w = 236.0f * u, h = 84.0f * u;
        return new float[]{(screenW - w) * this.panelX.get() / 100.0f, Math.min(screenH - h, screenH * this.panelY.get() / 100.0f), w, h, u};
    }

    /** Other cards in the middle of the screen move below the panel: the height at which a card of this size does not touch it. */
    static float below(float left, float right, float top, float height, float screenW, float screenH) {
        if (!(ModuleRegistry.get(BaseRadarModule.class) instanceof BaseRadarModule m) || !m.isHudOverlayEnabled()) {
            return top;
        }
        float[] p = m.place(screenW, screenH);
        return p[0] < right && p[0] + p[2] > left && p[1] < top + height && p[1] + p[3] > top ? p[1] + p[3] + 4.0f * p[4] : top;
    }

    /** The panel already gives the reasons for this chunk. */
    boolean tells(long chunkKey) {
        RadarCore.Find f = this.findIn(chunkKey), g = this.goal;
        return f != null && g != null && this.isHudOverlayEnabled() && same(f, g);
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        class_310 mc = class_310.method_1551();
        class_4184 camera = mc.field_1773.method_19418();
        if (camera == null || mc.field_1724 == null) {
            return;
        }
        float[] place = this.place(screenW, screenH);
        float x = place[0], y = place[1], w = place[2], h = place[3], u = place[4];
        class_243 eye = mc.field_1724.method_33571();
        float yaw = camera.method_19330();
        dl.addRectFilled(x, y, x + w, y + h, abgr(0x0D0F13, 0.80f), 8.0f * u);
        dl.addRect(x, y, x + w, y + h, abgr(0xFFFFFF, 0.07f), 8.0f * u);
        this.drawRadar(dl, x + 42.0f * u, y + 42.0f * u, 36.0f * u, eye, yaw);
        RadarRecorder rec = this.recorder;
        if (rec != null) {
            long seconds = (System.currentTimeMillis() - rec.start) / 1000L;
            dl.addCircleFilled(x + 7.0f * u, y + 8.0f * u, 2.6f * u, abgr(0xFF3B30, System.currentTimeMillis() % 1000L < 600L ? 1.0f : 0.35f), 16);
            text(dl, x + 12.0f * u, y + 4.0f * u, 7.5f * u, 0xF4F0E9, String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L));
        }
        float tx = x + 88.0f * u, right = x + w - 10.0f * u;
        RadarCore.Find f = this.goal;
        RadarCore.Shot s = this.shot;
        if (!this.shafts.isEmpty() && !this.leads) {
            ShaftMap.Shaft shaft = this.shafts.get(0);
            int rgb = this.shaftColor.argb() & 0xFFFFFF, more = this.shafts.size() - 1;
            boolean waits = f != null && this.isSure(f) && !this.isDone(f);
            text(dl, tx, y + 9.0f * u, 11.0f * u, 0xF4F0E9, shaft.closed() ? "Closed shaft" : "Shaft down to Y " + shaft.bottom());
            text(dl, tx, y + (waits ? 23.0f : 25.0f) * u, 10.0f * u, rgb, way(eye, yaw, shaft.x() + 0.5, shaft.z() + 0.5) + (shaft.closed() ? ", Y " + shaft.top() : ""));
            fit(dl, tx, right, y + (waits ? 36.0f : 40.0f) * u, 8.5f * u, 0xB4B4BE, shaft.closed() ? "Under " + (shaft.lid().isEmpty() ? "a lid" : shaft.lid()) + ", goes down past Y " + shaft.bottom() : "Pass above it to see what is inside");
            text(dl, tx, y + (waits ? 46.0f : 52.0f) * u, 7.5f * u, 0x84848E, more == 0 ? "The last one around here" : more + (more == 1 ? " more shaft" : " more shafts") + " around here");
            if (waits) {
                fit(dl, tx, right, y + 55.5f * u, 7.5f * u, this.color(f) & 0xFFFFFF, title(f) + " " + f.percent() + "%: " + way(eye, yaw, f.x(), f.z()));
            }
            this.senses(dl, tx, y + h - 17.0f * u, u, s, null);
            return;
        }
        if (f == null) {
            text(dl, tx, y + 12.0f * u, 12.5f * u, 0xF4F0E9, "Base Radar");
            boolean enough = s.chunks() >= 200;
            text(dl, tx, y + 29.0f * u, 9.5f * u, 0xB4B4BE, !enough ? "Listening..." : s.fresh() * 2 > s.chunks() ? "New land, nobody was here before" : "No base around here");
            text(dl, tx, y + 42.0f * u, 8.5f * u, 0x84848E, s.chunks() + " chunks read, " + (s.changed() + s.old() + s.built()) + " signs");
            if (enough && s.tricks().covers() && eye.field_1351 >= 0.0) {
                text(dl, tx, y + 54.0f * u, 7.5f * u, 0x84848E, "Hidden ground, try caves below Y 0");
            }
            this.senses(dl, tx, y + h - 17.0f * u, u, s, null);
            return;
        }
        int rgb = this.color(f) & 0xFFFFFF;
        String big = f.percent() + "%";
        float size = 18.0f * u, bw = ImGui.calcTextSizeX(big) * size / ImGui.getFontSize();
        text(dl, right - bw, y + 8.0f * u, size, rgb, big);
        text(dl, tx, y + 8.0f * u, 11.0f * u, 0xF4F0E9, title(f));
        double flat = Math.sqrt(sq(f.x() - eye.field_1352) + sq(f.z() - eye.field_1350)), up = Double.isNaN(f.y()) ? 0.0 : f.y() - eye.field_1351;
        boolean there = flat <= Math.max(ARRIVED, f.spots().isEmpty() ? f.area().off() : 0.0);
        String way = there ? Double.isNaN(f.y()) || Math.abs(up) < 4.0 ? "You are there" : up < 0.0 ? "Below you, " + Math.round(-up) + "m down" : "Above you, " + Math.round(up) + "m up"
            : way(eye, yaw, f.x(), f.z()) + (Double.isNaN(f.y()) ? "" : ", Y " + (int) Math.floor(f.y()));
        text(dl, tx, y + 23.0f * u, 10.0f * u, rgb, way);
        List<String> rows = rows(why(f), right - tx, 8.0f * u);
        boolean many = rows.size() > 3;
        if (many) {
            rows = rows(why(f), right - tx, 7.0f * u);
        }
        for (int i = 0; i < Math.min(many ? 4 : 3, rows.size()); i++) {
            text(dl, tx, y + (36.0f + (many ? 7.6f : 10.0f) * i) * u, (many ? 7.0f : 8.0f) * u, 0xA6A6B0, rows.get(i));
        }
        String down = this.down(f, eye, yaw);
        if (down != null && rows.size() < 3) {
            text(dl, tx, y + (36.0f + 10.0f * rows.size()) * u, 8.0f * u, this.shaftColor.argb() & 0xFFFFFF, down);
        }
        this.senses(dl, tx, y + h - 17.0f * u, u, s, f);
        float by = y + h - 5.0f * u, full = right - tx;
        dl.addRectFilled(tx, by, tx + full, by + 2.0f * u, abgr(0xFFFFFF, 0.12f), u);
        dl.addRectFilled(tx, by, tx + full * f.percent() / 100.0f, by + 2.0f * u, abgr(rgb, 1.0f), u);
    }

    /** The shaft that leads down to this find, or the next one to look into. */
    private String down(RadarCore.Find f, class_243 eye, float yaw) {
        if (f.deep()) {
            return this.ways.stream().filter(s -> s.away(f.x(), f.z()) < SAME_BLOCKS).min(Comparator.comparingDouble(s -> s.away(f.x(), f.z()))).map(s -> "Way down: shaft " + way(eye, yaw, s.x() + 0.5, s.z() + 0.5)).orElse(null);
        }
        if (this.shafts.isEmpty()) {
            return null;
        }
        ShaftMap.Shaft s = this.shafts.get(0);
        return (s.closed() ? "Closed shaft: " : "Next shaft: ") + way(eye, yaw, s.x() + 0.5, s.z() + 0.5) + (s.closed() ? "" : ", down to Y " + s.bottom());
    }

    /** How far it is and which way to turn. */
    private static String way(class_243 eye, float yaw, double x, double z) {
        double dx = x - eye.field_1352, dz = z - eye.field_1350;
        float turn = wrap((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
        return Math.round(Math.sqrt(dx * dx + dz * dz)) + "m " + (Math.abs(turn) < 15.0f ? "straight ahead" : Math.abs(turn) > 150.0f ? "behind you" : turn < 0.0f ? "to the left" : "to the right");
    }

    /** The four senses, lit when they speak for the place, and struck out when the server makes up what they would hear. */
    private void senses(ImDrawList dl, float x, float y, float u, RadarCore.Shot s, RadarCore.Find f) {
        boolean[] on = f == null ? new boolean[4] : new boolean[]{f.area().changed() > 0, f.area().old() > 0, f.area().grown() > 0.0, !f.spots().isEmpty()};
        boolean[] blocked = {s.tricks().covers(), s.tricks().numbers(), s.tricks().ages(), false};
        String[] names = {"Blocks", "Mobs", "Plants", "Builds"};
        int[] colors = {0xFF9A3C, 0xFF4F6E, 0x4FD6A8, 0xFFE066};
        for (int i = 0; i < names.length; i++) {
            float size = 7.5f * u, tw = ImGui.calcTextSizeX(names[i]) * size / ImGui.getFontSize();
            dl.addCircleFilled(x + 2.0f * u, y + 4.0f * u, 2.0f * u, abgr(on[i] ? colors[i] : 0x4A4A54, 1.0f), 12);
            text(dl, x + 6.5f * u, y, size, on[i] ? 0xE6E6EC : 0x6A6A74, names[i]);
            if (blocked[i] && !on[i]) {
                dl.addLine(x + 5.5f * u, y + 4.4f * u, x + 7.5f * u + tw, y + 4.4f * u, abgr(0x6A6A74, 1.0f), Math.max(1.0f, 0.7f * u));
            }
            x += 6.5f * u + tw + 7.0f * u;
        }
    }

    /** Round radar, up is where you look: one dot per chunk, coloured by its signs, and the places found. */
    private void drawRadar(ImDrawList dl, float cx, float cy, float r, class_243 eye, float yaw) {
        double turn = Math.toRadians(yaw), sin = Math.sin(turn), cos = Math.cos(turn);
        float scale = r / (this.range.get() * 16.0f), time = System.currentTimeMillis() % 3600L / 3600.0f;
        dl.addCircleFilled(cx, cy, r + 2.0f, abgr(0x0A1512, 0.95f), 48);
        // the sweep: a fading fan behind a turning line
        double head = time * Math.PI * 2.0;
        for (int i = 0; i < 14; i++) {
            double a = head - i * 0.07, b = a - 0.07;
            dl.addTriangleFilled(cx, cy, cx + (float) Math.sin(a) * r, cy - (float) Math.cos(a) * r, cx + (float) Math.sin(b) * r, cy - (float) Math.cos(b) * r, abgr(0x4FD6A8, 0.20f * (1.0f - i / 14.0f)));
        }
        for (int i = 1; i <= 3; i++) {
            dl.addCircle(cx, cy, r * i / 3.0f, abgr(0x4FD6A8, i == 3 ? 0.45f : 0.14f), 48, 1.0f);
        }
        float dot = Math.max(1.0f, 16.0f * scale * 0.40f);
        for (Map.Entry<Long, Integer> e : this.shot.marks().entrySet()) {
            double dx = RadarCore.keyX(e.getKey()) * 16.0 + 8.0 - eye.field_1352, dz = RadarCore.keyZ(e.getKey()) * 16.0 + 8.0 - eye.field_1350;
            float sx = (float) (-dx * cos - dz * sin) * scale, sy = (float) (dx * sin - dz * cos) * scale;
            if (sx * sx + sy * sy > (r - dot) * (r - dot)) {
                continue;
            }
            int rgb = tint(e.getValue());
            float size = rgb == 0 ? dot * 0.6f : dot;
            dl.addRectFilled(cx + sx - size, cy + sy - size, cx + sx + size, cy + sy + size, abgr(rgb == 0 ? 0x4FD6A8 : rgb, rgb == 0 ? 0.13f : 0.85f));
        }
        for (ShaftMap.Shaft s : this.shafts) {
            double dx = s.x() + 0.5 - eye.field_1352, dz = s.z() + 0.5 - eye.field_1350;
            float sx = (float) (-dx * cos - dz * sin) * scale, sy = (float) (dx * sin - dz * cos) * scale;
            if (sx * sx + sy * sy < (r - 3.0f) * (r - 3.0f)) {
                dl.addCircle(cx + sx, cy + sy, s == this.shafts.get(0) ? 3.2f : 2.2f, abgr(this.shaftColor.argb() & 0xFFFFFF, s == this.shafts.get(0) ? 1.0f : 0.75f), 12, 1.4f);
            }
        }
        for (RadarCore.Find f : this.finds) {
            double dx = f.x() - eye.field_1352, dz = f.z() - eye.field_1350;
            float sx = (float) (-dx * cos - dz * sin) * scale, sy = (float) (dx * sin - dz * cos) * scale, far = (float) Math.sqrt(sx * sx + sy * sy), most = r - 3.0f;
            if (far > most) {
                sx *= most / far;
                sy *= most / far;
            }
            boolean sure = this.isSure(f);
            int rgb = this.color(f) & 0xFFFFFF;
            float wave = System.currentTimeMillis() % 1400L / 1400.0f;
            if (sure) {
                dl.addCircle(cx + sx, cy + sy, 2.5f + wave * r * 0.22f, abgr(rgb, 1.0f - wave), 24, 1.5f);
            }
            dl.addCircleFilled(cx + sx, cy + sy, sure ? 3.0f : 2.0f, abgr(rgb, sure ? 1.0f : 0.5f), 16);
        }
        dl.addTriangleFilled(cx, cy - 4.0f, cx - 3.0f, cy + 3.0f, cx + 3.0f, cy + 3.0f, abgr(0xFFFFFF, 0.95f));
    }

    /** Text that gets smaller where it would not fit between these two. */
    private static void fit(ImDrawList dl, float x, float right, float y, float size, int rgb, String s) {
        float wide = ImGui.calcTextSizeX(s) * size / ImGui.getFontSize();
        text(dl, x, y, wide <= right - x ? size : (float) Math.floor(size * (right - x) / wide), rgb, s);
    }

    /** Breaks these sentences into rows of this width; where one goes on it starts further in. */
    private static List<String> rows(List<String> sentences, float width, float size) {
        List<String> out = new ArrayList<>();
        for (String s : sentences) {
            String row = "";
            for (String word : s.split(" ")) {
                String longer = row.isBlank() ? row + word : row + " " + word;
                if (!row.isBlank() && ImGui.calcTextSizeX(longer) * size / ImGui.getFontSize() > width) {
                    out.add(row);
                    longer = "  " + word;
                }
                row = longer;
            }
            out.add(row);
        }
        return out;
    }

    private static void text(ImDrawList dl, float x, float y, float size, int rgb, String s) {
        dl.addText(ImGui.getFont(), Math.round(size), x, y, abgr(rgb, 1.0f), s);
    }

    private static int abgr(int rgb, float alpha) {
        return Math.round(255 * Math.max(0.0f, Math.min(1.0f, alpha))) << 24 | (rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16 & 0xFF;
    }

    private static float wrap(float deg) {
        deg %= 360.0f;
        return deg >= 180.0f ? deg - 360.0f : deg < -180.0f ? deg + 360.0f : deg;
    }

    private static double sq(double v) {
        return v * v;
    }
}
