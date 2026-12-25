package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.PacketReceiveNettyEvent;
import net.anubis.client.event.impl.Render2DEvent;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.ChallengeToast;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.minecraft.class_1297;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1923;
import net.minecraft.class_1935;
import net.minecraft.class_238;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_2596;
import net.minecraft.class_2623;
import net.minecraft.class_2673;
import net.minecraft.class_2765;
import net.minecraft.class_2767;
import net.minecraft.class_310;
import net.minecraft.class_3414;
import net.minecraft.class_638;
import net.minecraft.class_6880;
import net.minecraft.class_746;
import net.minecraft.class_7923;

/**
 * Marks where sounds under the ground come from: note blocks, pistons, chests, doors, anvils and so on. It only uses
 * what the server sends to this client anyway and sends nothing itself, so it hears exactly as far as the server lets
 * it. Vanilla ranges, measured in 3D: note blocks, pistons, chests, dispensers, anvils and broken blocks 64 blocks
 * (block and level events), note block sounds 48, all other sounds 16.
 *
 * Every place is marked from its first sound on. It pings and gets a tracer once enough was heard there ("Ping & Tracer From %").
 */
public final class SoundFinderModule extends ClientModule {
    private static final int MAX_SPOTS = 256;
    private static final int MAX_QUEUE = 2000;
    private static final double MERGE = 4.0;
    private static final long SAME_SOUND_MS = 250L;
    private static final float FIND_SCORE = 6.0f;
    /** Moving this far within one tick is a teleport (RTP, home, spawn). */
    private static final double TELEPORT = 64.0;
    /** Nothing is heard from further away; such a sound was still on its way during a teleport. */
    private static final double MAX_HEARING = 128.0;
    /** Spots further away than this are forgotten. */
    private static final double KEEP_RANGE = 384.0;

    /** What a sound says about its source, and how much it counts as a sign of a base. */
    enum Kind {
        NOTE("note block", 4.0f), JUKEBOX("jukebox", 4.0f), REDSTONE("redstone", 3.0f), STORAGE("storage", 3.0f), WORK("work block", 3.0f),
        DOOR("door", 2.0f), BLOCK("block broken/placed", 1.0f), PLAYER("player", 1.5f), VILLAGER("villager", 2.0f), OTHER("other", 0.25f);

        final String label;
        final float weight;

        Kind(String label, float weight) {
            this.label = label;
            this.weight = weight;
        }
    }

    private final BooleanSetting onlyDeep = this.addSetting("only-deep", new BooleanSetting("Only Detect Under Y 0", true));
    private final NumberSetting maxY = this.addSetting("limit-y", new NumberSetting("Max Y", 320.0f, -64.0f, 320.0f).step(1.0f));
    private final NumberSetting ignoreNear = this.addSetting("ignore-near", new NumberSetting("Ignore Near Me", 6.0f, 0.0f, 24.0f).step(1.0f));
    private final BooleanSetting notes = this.addSetting("notes", new BooleanSetting("Note Blocks & Jukeboxes", true));
    private final BooleanSetting redstone = this.addSetting("redstone", new BooleanSetting("Redstone", true));
    private final BooleanSetting storage = this.addSetting("storage", new BooleanSetting("Storage", true));
    private final BooleanSetting work = this.addSetting("work", new BooleanSetting("Work Blocks", true));
    private final BooleanSetting doors = this.addSetting("doors", new BooleanSetting("Doors", true));
    private final BooleanSetting blocks = this.addSetting("blocks", new BooleanSetting("Blocks Broken & Placed", true));
    private final BooleanSetting players = this.addSetting("players", new BooleanSetting("Players", true));
    private final BooleanSetting villagers = this.addSetting("villagers", new BooleanSetting("Villagers", true));
    private final BooleanSetting other = this.addSetting("other", new BooleanSetting("Everything Else", false));
    private final NumberSetting minSounds = this.addSetting("min-sounds", new NumberSetting("Min Sounds", 1.0f, 1.0f, 20.0f).step(1.0f));
    private final NumberSetting memory = this.addSetting("memory", new NumberSetting("Memory (min)", 10.0f, 1.0f, 60.0f).step(1.0f));
    private final ColorSetting color = this.addSetting("color", new ColorSetting("Color", 0xFF62C8FF));
    private final NumberSetting ping = this.addSetting(PingLevel.ID, PingLevel.setting());
    private final BooleanSetting tracers = this.addSetting("tracers", new BooleanSetting("Tracers", true));
    private final BooleanSetting labels = this.addSetting("labels", new BooleanSetting("Labels", true));
    private final NumberSetting scale = this.addSetting("scale", new NumberSetting("Label Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Chat Alerts", true));
    private final BooleanSetting sound = this.addSetting("sound", new BooleanSetting("Sound", true));
    private final BooleanSetting reasons = this.addSetting(FlagReasons.OPTION_ID, new BooleanSetting("Show Reasons", true));

    /** Filled on the network thread, emptied once a tick. */
    private final ConcurrentLinkedQueue<Heard> queue = new ConcurrentLinkedQueue<>();
    private final AtomicInteger queued = new AtomicInteger();
    private final List<Spot> spots = new ArrayList<>();
    private volatile Long2ObjectOpenHashMap<Spot> flagged = new Long2ObjectOpenHashMap<>();
    private class_638 trackedLevel;
    private double lastX, lastZ;
    private int ticks;

    // "Check Server": what arrived since the module was turned on or the world changed
    private long since = System.currentTimeMillis();
    private int heardAll, heardBelow;
    private double lowest, farthest;

    private record Heard(Kind kind, String name, double x, double y, double z, int entity) {
    }

    public SoundFinderModule() {
        super("sound-finder", "Sound Finder", "Marks where sounds under the ground come from: note blocks, pistons, chests, doors and more.", ModuleCategory.BASE_RAID);
        BooleanSetting notifications = this.usesNotifications();
        this.sound.visibleWhen(notifications::get);
        this.scale.visibleWhen(this.labels::get);
        this.maxY.visibleWhen(() -> !this.onlyDeep.get());
        this.addSetting("print", new ActionSetting("Print Spots", this::print));
        this.addSetting("check", new ActionSetting("Check Server", this::check));
        this.addSetting("clear", new ActionSetting("Clear", this::reset));
    }

    @Override
    protected void onEnable() {
        this.reset();
        this.on(PacketReceiveNettyEvent.TYPE, this::onPacket);
    }

    @Override
    protected void onDisable() {
        this.reset();
    }

    private void reset() {
        this.queue.clear();
        this.queued.set(0);
        this.forget();
    }

    private void forget() {
        this.spots.clear();
        this.flagged = new Long2ObjectOpenHashMap<>();
        this.since = System.currentTimeMillis();
        this.heardAll = 0;
        this.heardBelow = 0;
        this.lowest = Double.MAX_VALUE;
        this.farthest = 0.0;
    }

    // ---- packets (network thread) -------------------------------------------------------------------------------

    private void onPacket(PacketReceiveNettyEvent event) {
        class_2596<?> packet = event.packet;
        Heard h = null;
        if (packet instanceof class_2767 s) {
            String id = soundId(s.method_11894());
            h = new Heard(kindOfSound(id), readable(id), s.method_11890(), s.method_11889(), s.method_11893(), -1);
        } else if (packet instanceof class_2765 s) {
            String id = soundId(s.method_11882());
            h = new Heard(kindOfSound(id), readable(id), 0.0, 0.0, 0.0, s.method_11883());
        } else if (packet instanceof class_2623 b) {
            String id = class_7923.field_41175.method_10221(b.method_11295()).method_12832();
            Kind kind = kindOfBlock(id);
            if (kind != null) {
                h = at(kind, id.replace('_', ' '), b.method_11298());
            }
        } else if (packet instanceof class_2673 w && !w.method_11533()) {
            Kind kind = kindOfLevelEvent(w.method_11532());
            if (kind != null) {
                h = at(kind, levelEventName(w.method_11532()), w.method_11531());
            }
        }
        if (h == null) {
            return;
        }
        if (this.queued.incrementAndGet() > MAX_QUEUE) {
            this.queued.decrementAndGet();
            return;
        }
        this.queue.add(h);
    }

    private static Heard at(Kind kind, String name, class_2338 pos) {
        return new Heard(kind, name, pos.method_10263() + 0.5, pos.method_10264() + 0.5, pos.method_10260() + 0.5, -1);
    }

    private static String soundId(class_6880<class_3414> sound) {
        try {
            return sound.comp_349().comp_3319().method_12832();
        } catch (Throwable t) {
            return "";
        }
    }

    /** "block.note_block.harp" -> "note block harp" */
    private static String readable(String id) {
        int dot = id.indexOf('.');
        return (dot < 0 ? id : id.substring(dot + 1)).replace('.', ' ').replace('_', ' ');
    }

    static Kind kindOfSound(String id) {
        if (id.startsWith("block.note_block")) {
            return Kind.NOTE;
        }
        if (id.startsWith("music_disc.")) {
            return Kind.JUKEBOX;
        }
        if (id.startsWith("entity.villager.")) {
            return Kind.VILLAGER;
        }
        if (id.startsWith("entity.player.") || id.startsWith("item.") || id.startsWith("entity.item_frame.") || id.startsWith("entity.armor_stand.")
                || id.startsWith("entity.generic.eat") || id.startsWith("entity.generic.drink") || id.startsWith("entity.experience_") || id.startsWith("entity.ender_pearl.")) {
            return Kind.PLAYER;
        }
        if (!id.startsWith("block.")) {
            return Kind.OTHER;
        }
        String block = id.substring(6);
        // these play on their own in natural terrain and structures
        if (has(block, "sculk", "amethyst", "dripstone", "trial_spawner", "vault", "lava", "water", "bubble_column", "fire.", "spawner", "creaking", "eyeblossom", "beehive")) {
            return Kind.OTHER;
        }
        if (has(block, "piston", "dispenser", "crafter", "comparator", "lever", "button", "pressure_plate", "tripwire", "redstone_torch", "copper_bulb")) {
            return Kind.REDSTONE;
        }
        if (has(block, "chest", "barrel", "shulker_box", "decorated_pot", "shelf", "bookshelf")) {
            return Kind.STORAGE;
        }
        if (has(block, "door", "fence_gate")) {
            return Kind.DOOR;
        }
        if (has(block, "anvil", "furnace", "smoker", "grindstone", "smithing_table", "brewing_stand", "enchantment_table", "beacon", "conduit", "respawn_anchor", "composter", "loom", "stonecutter", "cartography", "campfire", "portal")) {
            // an anvil that is placed or broken is still a work block
            return Kind.WORK;
        }
        if (block.endsWith(".break") || block.endsWith(".place")) {
            return Kind.BLOCK;
        }
        return Kind.OTHER;
    }

    /** Block events carry no sound of their own, but reach four times as far as a normal sound. */
    static Kind kindOfBlock(String id) {
        if (id.equals("note_block")) return Kind.NOTE;
        if (has(id, "piston")) return Kind.REDSTONE;
        if (has(id, "chest", "shulker_box", "decorated_pot")) return Kind.STORAGE;
        return null; // bells, spawners, end gateways: part of natural structures
    }

    static Kind kindOfLevelEvent(int id) {
        return switch (id) {
            case 1000, 1001, 1002, 1049, 1050, 1502 -> Kind.REDSTONE;
            case 1010 -> Kind.JUKEBOX;
            case 1029, 1030, 1031, 1035, 1042, 1043, 1044, 1500 -> Kind.WORK;
            case 2001, 3003, 3004, 3005 -> Kind.BLOCK;
            default -> null;
        };
    }

    private static String levelEventName(int id) {
        return switch (id) {
            case 1000, 1001, 1002 -> "dispenser";
            case 1010 -> "music";
            case 1029, 1030, 1031 -> "anvil";
            case 1035 -> "brewing stand";
            case 1042 -> "grindstone";
            case 1043 -> "lectern";
            case 1044 -> "smithing table";
            case 1049, 1050 -> "crafter";
            case 1500 -> "composter";
            case 1502 -> "redstone torch";
            case 2001 -> "block broken";
            default -> "copper";
        };
    }

    private static boolean has(String s, String... parts) {
        for (String p : parts) {
            if (s.contains(p)) {
                return true;
            }
        }
        return false;
    }

    private boolean wanted(Kind kind) {
        return switch (kind) {
            case NOTE, JUKEBOX -> this.notes.get();
            case REDSTONE -> this.redstone.get();
            case STORAGE -> this.storage.get();
            case WORK -> this.work.get();
            case DOOR -> this.doors.get();
            case BLOCK -> this.blocks.get();
            case PLAYER -> this.players.get();
            case VILLAGER -> this.villagers.get();
            case OTHER -> this.other.get();
        };
    }

    // ---- spots (game thread) ------------------------------------------------------------------------------------

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_638 level = mc.field_1687;
        class_746 me = mc.field_1724;
        if (level == null || me == null) {
            if (this.trackedLevel != null) {
                this.trackedLevel = null;
                this.reset();
            }
            return;
        }
        if (level != this.trackedLevel) {
            this.trackedLevel = level;
            this.reset();
        } else if (sq(me.method_23317() - this.lastX) + sq(me.method_23321() - this.lastZ) > TELEPORT * TELEPORT) {
            // what was heard at the old place says nothing about the new one; the queue may already hold new sounds
            this.forget();
        }
        this.lastX = me.method_23317();
        this.lastZ = me.method_23321();
        long now = System.currentTimeMillis();
        for (Heard h; (h = this.queue.poll()) != null; ) {
            this.queued.decrementAndGet();
            this.hear(level, me, h, now);
        }
        if (++this.ticks % 20 == 0) {
            long keep = (long) (this.memory.get() * 60000.0f);
            this.spots.removeIf(s -> now - s.last > keep || sq(s.x() - this.lastX) + sq(s.z() - this.lastZ) > KEEP_RANGE * KEEP_RANGE);
            Long2ObjectOpenHashMap<Spot> found = new Long2ObjectOpenHashMap<>();
            for (Spot s : this.spots) {
                if (s.score >= FIND_SCORE && s.count >= this.minSounds.getInt()) {
                    long key = class_1923.method_8331((int) Math.floor(s.x()) >> 4, (int) Math.floor(s.z()) >> 4);
                    Spot there = found.get(key);
                    if (there == null || there.score < s.score) {
                        found.put(key, s);
                    }
                }
            }
            this.flagged = found;
        }
    }

    private void hear(class_638 level, class_746 me, Heard h, long now) {
        double x = h.x, y = h.y, z = h.z;
        if (h.entity >= 0) {
            class_1297 e = level.method_8469(h.entity);
            if (e == null || e == me) {
                return;
            }
            x = e.method_23317();
            y = e.method_23318();
            z = e.method_23321();
        }
        double dx = x - me.method_23317(), dy = y - me.method_23318(), dz = z - me.method_23321();
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance <= this.ignoreNear.get() || distance > MAX_HEARING) {
            return;
        }
        this.heardAll++;
        this.farthest = Math.max(this.farthest, distance);
        this.lowest = Math.min(this.lowest, y);
        if (y < 0.0) {
            this.heardBelow++;
        }
        if (y >= (this.onlyDeep.get() ? 0.0f : this.maxY.get())) {
            return;
        }
        if (!this.wanted(h.kind)) {
            return;
        }
        Spot spot = null;
        double best = MERGE * MERGE;
        for (Spot s : this.spots) {
            double d = sq(s.x() - x) + sq(s.y() - y) + sq(s.z() - z);
            if (d <= best) {
                best = d;
                spot = s;
            }
        }
        if (spot == null) {
            if (this.spots.size() >= MAX_SPOTS) {
                this.spots.remove(this.spots.stream().min((a, b) -> Float.compare(a.score, b.score)).orElseThrow());
            }
            spot = new Spot();
            this.spots.add(spot);
        }
        if (!spot.add(h.kind, h.name, x, y, z, now)) {
            return;
        }
        if (!spot.announced && spot.count >= this.minSounds.getInt() && spot.percent() >= this.ping.getInt()) {
            spot.announced = true;
            this.alert(spot);
        }
    }

    private static double sq(double v) {
        return v * v;
    }

    private void alert(Spot s) {
        int x = (int) Math.floor(s.x()), y = (int) Math.floor(s.y()), z = (int) Math.floor(s.z());
        if (this.chat.get()) {
            ModuleChat.send(this, ModuleChat.body().warn("Heard " + s.name + " (" + s.percent() + "%)").text(" at ").coords(x, y, z).text(": " + s.summary()));
        }
        if (this.notificationsOn()) {
            ChallengeToast.addOrUpdate(new class_1799((class_1935) class_1802.field_8643), this.name(), class_2561.method_43470(s.name + ": " + x + ", " + y + ", " + z), this.sound.get());
        }
    }

    private void print() {
        List<Spot> top = this.ready();
        if (top.isEmpty()) {
            ModuleChat.send(this, "Nothing heard yet.");
            return;
        }
        long now = System.currentTimeMillis();
        for (int i = 0; i < Math.min(8, top.size()); i++) {
            Spot s = top.get(i);
            ModuleChat.send(this, ModuleChat.body().text("#" + (i + 1) + " ").coords((int) Math.floor(s.x()), (int) Math.floor(s.y()), (int) Math.floor(s.z())).text(" " + s.summary() + ", " + Markers.ago(now - s.last)));
        }
    }

    /** Tells whether this server sends sounds from below Y 0 at all, and how far down you can hear from here. */
    private void check() {
        class_746 me = class_310.method_1551().field_1724;
        if (!this.isEnabled() || me == null) {
            ModuleChat.send(this, "Turn the module on and join a server first.");
            return;
        }
        long seconds = Math.max(1L, (System.currentTimeMillis() - this.since) / 1000L);
        int y = (int) Math.floor(me.method_23318());
        ModuleChat.send(this, "Last " + (seconds < 120 ? seconds + " s" : seconds / 60 + " min") + ": " + this.heardAll + " sounds, " + this.heardBelow + " of them below Y 0."
            + (this.heardAll == 0 ? "" : " Lowest Y " + (int) Math.floor(this.lowest) + ", farthest " + Math.round(this.farthest) + " blocks."));
        ModuleChat.send(this, "From Y " + y + " a normal server lets you hear note blocks, pistons and chests down to Y " + (y - 64) + ", other sounds down to Y " + (y - 16) + ".");
    }

    private List<Spot> ready() {
        List<Spot> out = new ArrayList<>();
        for (Spot s : this.spots) {
            if (s.count >= this.minSounds.getInt()) {
                out.add(s);
            }
        }
        out.sort((a, b) -> Float.compare(b.score, a.score));
        return out;
    }

    // ---- for the reasons card and the find list -----------------------------------------------------------------

    boolean showReasons() {
        return this.reasons.get();
    }

    LongSet chunks() {
        return new LongOpenHashSet(this.flagged.keySet());
    }

    /** Score and lines for the spot in a flagged chunk, or null. */
    Spot spotIn(long chunkKey) {
        return this.flagged.get(chunkKey);
    }

    static float findScore() {
        return FIND_SCORE;
    }

    // ---- drawing ------------------------------------------------------------------------------------------------

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_310 mc = class_310.method_1551();
        if (this.spots.isEmpty() || mc.field_1687 == null || mc.field_1724 == null) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        long now = System.currentTimeMillis();
        int rgb = this.color.argb() | 0xFF000000;
        class_243 eye = Markers.eye(mc);
        class_243 from = eye == null ? null : eye.method_1019(look(mc));
        int n = 0;
        for (Spot s : this.ready()) {
            // a fresh sound flashes, an old one fades
            float fresh = Math.max(0.0f, 1.0f - (now - s.last) / 1500.0f);
            float old = 1.0f - 0.7f * Math.min(1.0f, (now - s.last) / (this.memory.get() * 60000.0f));
            int c = Shapes.withAlpha(rgb, old);
            double grow = 0.35 * fresh;
            lines.box(new class_238(s.minX - grow, s.minY - grow, s.minZ - grow, s.maxX + grow, s.maxY + grow, s.maxZ + grow), c, 2.0f + 2.0f * fresh);
            if (this.tracers.get() && from != null && s.percent() >= this.ping.getInt() && n++ < 12) {
                lines.line(from, new class_243(s.x(), s.y(), s.z()), Shapes.withAlpha(rgb, old * 0.6f), 1.5f);
            }
        }
    }

    private static class_243 look(class_310 mc) {
        return class_243.method_1030(mc.field_1773.method_19418().method_19329(), mc.field_1773.method_19418().method_19330());
    }

    @EventHandler
    public void onRender2D(Render2DEvent event) {
        if (!this.labels.get() || this.spots.isEmpty()) {
            return;
        }
        class_310 mc = class_310.method_1551();
        class_243 eye = Markers.eye(mc);
        if (eye == null) {
            return;
        }
        List<Spot> list = this.ready();
        long now = System.currentTimeMillis();
        int c = this.color.argb() | 0xFF000000;
        for (int i = Math.min(list.size(), 10) - 1; i >= 0; i--) {
            Spot s = list.get(i);
            class_243 at = new class_243(s.x(), s.maxY + 0.6, s.z());
            Markers.draw(event.graphics, mc, eye, at, s.top().label.toUpperCase(java.util.Locale.ROOT), s.count + "x",
                "Y " + (int) Math.floor(s.y()) + "  " + Markers.distance(at.method_1022(eye)) + "  " + Markers.ago(now - s.last), c, this.scale.get());
        }
    }

    /** Sounds that came from the same place. */
    static final class Spot {
        float score;
        int count;
        long last;
        boolean announced;
        String name = "";
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        private double sx, sy, sz;
        private final Map<Kind, Integer> kinds = new HashMap<>();
        private final Map<Kind, Long> lastOf = new HashMap<>();

        /** False when this is the same sound again: one note arrives as a block event and as a sound. */
        boolean add(Kind kind, String what, double x, double y, double z, long now) {
            this.last = now;
            Long before = this.lastOf.get(kind);
            if (before != null && now - before < SAME_SOUND_MS) {
                return false;
            }
            this.lastOf.put(kind, now);
            // the tenth click of the same clock says less than the first
            int seen = this.kinds.merge(kind, 1, Integer::sum);
            this.score += kind.weight / (float) Math.sqrt(seen);
            this.count++;
            if (this.name.isEmpty()) {
                this.name = what;
            }
            this.sx += x;
            this.sy += y;
            this.sz += z;
            double bx = Math.floor(x), by = Math.floor(y), bz = Math.floor(z);
            this.minX = Math.min(this.minX, bx);
            this.minY = Math.min(this.minY, by);
            this.minZ = Math.min(this.minZ, bz);
            this.maxX = Math.max(this.maxX, bx + 1);
            this.maxY = Math.max(this.maxY, by + 1);
            this.maxZ = Math.max(this.maxZ, bz + 1);
            return true;
        }

        /** How likely there is a base: one sound says little, many of several kinds a lot. */
        int percent() {
            return PingLevel.percent(this.score, FIND_SCORE);
        }

        double x() { return this.sx / this.count; }
        double y() { return this.sy / this.count; }
        double z() { return this.sz / this.count; }

        Kind top() {
            Kind best = Kind.OTHER;
            float most = 0.0f;
            for (Map.Entry<Kind, Integer> e : this.kinds.entrySet()) {
                float w = e.getValue() * e.getKey().weight;
                if (w > most) {
                    most = w;
                    best = e.getKey();
                }
            }
            return best;
        }

        List<String> parts() {
            List<Map.Entry<Kind, Integer>> list = new ArrayList<>(this.kinds.entrySet());
            list.sort((a, b) -> Float.compare(b.getValue() * b.getKey().weight, a.getValue() * a.getKey().weight));
            List<String> out = new ArrayList<>();
            for (int i = 0; i < Math.min(3, list.size()); i++) {
                out.add(list.get(i).getValue() + "x " + list.get(i).getKey().label);
            }
            return out;
        }

        String summary() {
            return String.join(", ", this.parts());
        }
    }
}
