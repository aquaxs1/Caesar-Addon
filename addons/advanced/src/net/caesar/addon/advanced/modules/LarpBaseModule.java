package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringSetting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_156;
import net.minecraft.class_11352;
import net.minecraft.class_1923;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2470;
import net.minecraft.class_2487;
import net.minecraft.class_2586;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_638;
import net.minecraft.class_7923;
import net.minecraft.class_8942;

/**
 * Larp Base: shows a schematic in the world as if it were really built. The blocks go into your own (client) copy of
 * the world, so they look exactly like real blocks: same textures, smooth lighting, light from torches and lamps,
 * chests and signs, and the same footstep and block sounds. Where the schematic has air, the real blocks inside its box
 * are hidden (e.g. the stone around an underground base), except the blocks in "Keep Blocks".
 *
 * Only you see it and nothing is sent to the server. Collisions stay the ones of the real blocks (LarpBaseMixin), so
 * walking never fights the server: you cannot walk into a hidden room that is solid stone on the server.
 */
public final class LarpBaseModule extends ClientModule {
    static final String NONE = "None";
    private static final int APPLY_PER_TICK = 40_000;
    private static final int SCAN_PER_TICK = 30_000;

    private static volatile LarpBaseModule instance;
    /** Fast check for the mixins: true while a base is placed in the current world. */
    public static volatile boolean active;
    /** Real block states we replaced, by position (asLong). Read by the collision mixin on any thread. */
    private static final ConcurrentHashMap<Long, class_2680> ORIGINALS = new ConcurrentHashMap<>();

    private final ModeSetting schematic = this.addSetting("schematic", new ModeSetting("Schematic", NONE, names()));
    private final ActionSetting choose = this.addSetting("choose", new ActionSetting("Choose Schematic...", this::choose));
    private final ActionSetting openFolder = this.addSetting("open-folder", new ActionSetting("Open Schematic Folder", LarpBaseModule::openFolder));
    private final ActionSetting reload = this.addSetting("reload", new ActionSetting("Reload List", () -> this.schematic.setModes(List.of(names()))));
    private final ActionSetting placeHere = this.addSetting("place-here", new ActionSetting("Place Here", this::placeHere));
    private final ModeSetting rotation = this.addSetting("rotation", new ModeSetting("Rotation", "0", "0", "90", "180", "270"));
    private final NumberSetting offsetX = this.addSetting("offset-x", new NumberSetting("Offset X", 0.0f, -128.0f, 128.0f).step(1.0f));
    private final NumberSetting offsetY = this.addSetting("offset-y", new NumberSetting("Offset Y", 0.0f, -128.0f, 128.0f).step(1.0f));
    private final NumberSetting offsetZ = this.addSetting("offset-z", new NumberSetting("Offset Z", 0.0f, -128.0f, 128.0f).step(1.0f));
    private final BooleanSetting hideInside = this.addSetting("hide-inside", new BooleanSetting("Hide Blocks Inside", true));
    private final StringSetting keepBlocks = this.addSetting("keep-blocks", new StringSetting("Keep Blocks", "").hint("e.g. chest, spawner, ender_chest"));
    private final StringSetting anchor = this.addSetting("anchor", new StringSetting("Anchor", ""));

    // built layout: one entry per position the base touches
    private String builtKey = "";
    private LarpSchematic loaded;
    private String loadedName = "";
    private long[] pos = new long[0];
    /** Block to show, or null = hide the real block (air). */
    private class_2680[] fake = new class_2680[0];
    private class_2487[] nbt = new class_2487[0];
    private final Long2IntOpenHashMap byPos = new Long2IntOpenHashMap();
    private final Long2ObjectOpenHashMap<IntArrayList> byChunk = new Long2ObjectOpenHashMap<>();
    private Set<String> keep = new HashSet<>();
    private class_638 world;
    private int applyCursor, scanCursor;
    private boolean firstPass;
    private volatile boolean choosing;

    public LarpBaseModule() {
        super("larp-base", "Larp Base", "Shows a schematic as if it were really built: real textures, light and block sounds, the real blocks inside are hidden. Only you see it.", ModuleCategory.VISUALS);
        this.anchor.visibleWhen(() -> false);
        this.byPos.defaultReturnValue(-1);
        instance = this;
    }

    // ---- files ----

    static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("schematics");
    }

    private static boolean schematicFile(String n) {
        n = n.toLowerCase(Locale.ROOT);
        return n.endsWith(".litematic") || n.endsWith(".schem") || n.endsWith(".nbt");
    }

    static String[] names() {
        List<String> out = new ArrayList<>();
        out.add(NONE);
        try {
            Files.createDirectories(folder());
            List<String> found = new ArrayList<>();
            try (DirectoryStream<Path> files = Files.newDirectoryStream(folder())) {
                for (Path f : files) {
                    String n = f.getFileName().toString();
                    if (Files.isRegularFile(f) && schematicFile(n)) {
                        found.add(n);
                    }
                }
            }
            found.sort(String.CASE_INSENSITIVE_ORDER);
            out.addAll(found);
        } catch (Exception ignored) {
            // empty list
        }
        return out.toArray(new String[0]);
    }

    private static void openFolder() {
        try {
            Files.createDirectories(folder());
            class_156.method_668().method_60932(folder());
        } catch (Exception ignored) {
            // nothing to open
        }
    }

    private void choose() {
        if (this.choosing) {
            return;
        }
        this.choosing = true;
        Thread t = new Thread(() -> {
            try {
                String path;
                try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
                    org.lwjgl.PointerBuffer filters = stack.mallocPointer(3);
                    filters.put(stack.UTF8("*.litematic")).put(stack.UTF8("*.schem")).put(stack.UTF8("*.nbt")).flip();
                    path = org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog("Choose a schematic", null, filters, "Schematics (litematic, schem, nbt)", false);
                }
                if (path == null || path.isBlank()) {
                    return;
                }
                Path src = Path.of(path);
                Files.createDirectories(folder());
                String name = src.getFileName().toString().replaceAll("[^A-Za-z0-9._ -]", "_");
                Files.copy(src, folder().resolve(name), StandardCopyOption.REPLACE_EXISTING);
                class_310.method_1551().execute(() -> {
                    this.schematic.setModes(List.of(names()));
                    this.schematic.set(name);
                    if (this.anchor.get().isBlank()) {
                        this.placeHere();
                    }
                });
            } catch (Throwable ignored) {
                // dialog unavailable or file unreadable
            } finally {
                this.choosing = false;
            }
        }, "Caesar schematic picker");
        t.setDaemon(true);
        t.start();
    }

    /** Puts the base around you: centred on you, its floor at your feet (plus the offsets). */
    private void placeHere() {
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || mc.field_1687 == null) {
            return;
        }
        class_2338 p = mc.field_1724.method_24515();
        String dim = mc.field_1687.method_27983().method_29177().toString();
        this.anchor.set(dim + "|" + p.method_10263() + "|" + p.method_10264() + "|" + p.method_10260());
        ModuleChat.send(this, "Base placed at " + p.method_10263() + " " + p.method_10264() + " " + p.method_10260() + ".");
    }

    // ---- lifecycle ----

    @Override
    protected void onDisable() {
        this.clear(true);
    }

    /** Puts the real blocks back (when the world is still the same) and forgets the layout. */
    private void clear(boolean restore) {
        active = false;
        class_638 w = class_310.method_1551().field_1687;
        if (restore && w != null && w == this.world) {
            for (var e : ORIGINALS.entrySet()) {
                class_2338 bp = class_2338.method_10092(e.getKey());
                if (w.method_8393(bp.method_10263() >> 4, bp.method_10260() >> 4)) {
                    w.method_8652(bp, e.getValue(), 2 | 16);
                }
            }
        }
        ORIGINALS.clear();
        this.pos = new long[0];
        this.fake = new class_2680[0];
        this.nbt = new class_2487[0];
        this.byPos.clear();
        this.byChunk.clear();
        this.builtKey = "";
        this.world = null;
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_638 w = mc.field_1687;
        if (w == null || mc.field_1724 == null) {
            if (this.world != null) {
                this.clear(false);
            }
            return;
        }
        if (w != this.world) {
            this.clear(false); // new world or dimension: its chunks come fresh from the server
            this.world = w;
        }
        String key = this.layoutKey(w);
        if (!key.equals(this.builtKey)) {
            this.clear(true);
            this.world = w;
            this.builtKey = key;
            this.build(w);
        }
        if (!active) {
            return;
        }
        if (this.firstPass) {
            int end = Math.min(this.pos.length, this.applyCursor + APPLY_PER_TICK);
            for (int i = this.applyCursor; i < end; i++) {
                this.apply(w, i);
            }
            this.applyCursor = end;
            this.firstPass = end < this.pos.length;
            return;
        }
        // keep it in place: blocks the server or a reloaded chunk put back are replaced again
        for (int n = 0; n < SCAN_PER_TICK && this.pos.length > 0; n++) {
            if (this.scanCursor >= this.pos.length) {
                this.scanCursor = 0;
            }
            this.apply(w, this.scanCursor++);
        }
    }

    private String layoutKey(class_638 w) {
        String a = this.anchor.get();
        String dim = w.method_27983().method_29177().toString();
        if (this.schematic.is(NONE) || a.isBlank() || !a.startsWith(dim + "|")) {
            return "";
        }
        return this.schematic.get() + "#" + a + "#" + this.rotation.get() + "#" + (int) this.offsetX.get() + "," + (int) this.offsetY.get()
            + "," + (int) this.offsetZ.get() + "#" + this.hideInside.get() + "#" + this.keepBlocks.get();
    }

    private void build(class_638 w) {
        if (this.builtKey.isEmpty()) {
            return;
        }
        try {
            if (this.loaded == null || !this.schematic.get().equals(this.loadedName)) {
                this.loaded = LarpSchematic.load(folder().resolve(this.schematic.get()));
                this.loadedName = this.schematic.get();
                ModuleChat.send(this, "Loaded " + this.loadedName + ": " + this.loaded.sizeX + "x" + this.loaded.sizeY + "x" + this.loaded.sizeZ
                    + ", " + this.loaded.solidCount() + " blocks.");
            }
        } catch (Throwable t) {
            this.loaded = null;
            this.loadedName = "";
            ModuleChat.send(this, "Could not read " + this.schematic.get() + ": " + t.getMessage());
            return;
        }
        this.keep = new HashSet<>();
        for (String k : this.keepBlocks.get().split("[,;\\s]+")) {
            if (!k.isBlank()) {
                String id = k.trim().toLowerCase(Locale.ROOT);
                this.keep.add(id.contains(":") ? id : "minecraft:" + id);
            }
        }
        LarpSchematic s = this.loaded;
        String[] a = this.anchor.get().split("\\|");
        int ax = Integer.parseInt(a[1]), ay = Integer.parseInt(a[2]), az = Integer.parseInt(a[3]);
        int rot = Integer.parseInt(this.rotation.get());
        class_2470 r = switch (rot) {
            case 90 -> class_2470.field_11463;
            case 180 -> class_2470.field_11464;
            case 270 -> class_2470.field_11465;
            default -> class_2470.field_11467;
        };
        boolean swap = rot == 90 || rot == 270;
        int wx = swap ? s.sizeZ : s.sizeX, wz = swap ? s.sizeX : s.sizeZ;
        int bx = ax - wx / 2 + (int) this.offsetX.get(), by = ay + (int) this.offsetY.get(), bz = az - wz / 2 + (int) this.offsetZ.get();
        int minY = w.method_31607(), maxY = w.method_31600();
        boolean hide = this.hideInside.get();
        List<Long> p = new ArrayList<>();
        List<class_2680> f = new ArrayList<>();
        List<class_2487> b = new ArrayList<>();
        for (int y = 0; y < s.sizeY; y++) {
            int yy = by + y;
            if (yy < minY || yy > maxY) {
                continue;
            }
            for (int z = 0; z < s.sizeZ; z++) {
                for (int x = 0; x < s.sizeX; x++) {
                    int idx = s.index(x, y, z);
                    class_2680 st = s.states[idx];
                    if (st == null) {
                        continue; // structure void / unknown block: the world stays as it is
                    }
                    boolean air = st.method_26215();
                    if (air && !hide) {
                        continue;
                    }
                    int rx, rz;
                    switch (rot) {
                        case 90 -> { rx = s.sizeZ - 1 - z; rz = x; }
                        case 180 -> { rx = s.sizeX - 1 - x; rz = s.sizeZ - 1 - z; }
                        case 270 -> { rx = z; rz = s.sizeX - 1 - x; }
                        default -> { rx = x; rz = z; }
                    }
                    p.add(class_2338.method_10064(bx + rx, yy, bz + rz));
                    f.add(air ? null : st.method_26186(r));
                    b.add(air ? null : s.blockEntities.get(idx));
                }
            }
        }
        int n = p.size();
        this.pos = new long[n];
        this.fake = new class_2680[n];
        this.nbt = new class_2487[n];
        this.byPos.clear();
        this.byChunk.clear();
        for (int i = 0; i < n; i++) {
            long l = p.get(i);
            this.pos[i] = l;
            this.fake[i] = f.get(i);
            this.nbt[i] = b.get(i);
            this.byPos.put(l, i);
            class_2338 bp = class_2338.method_10092(l);
            this.byChunk.computeIfAbsent(class_1923.method_8331(bp.method_10263() >> 4, bp.method_10260() >> 4), k -> new IntArrayList()).add(i);
        }
        this.applyCursor = 0;
        this.scanCursor = 0;
        this.firstPass = true;
        active = n > 0;
    }

    private boolean kept(class_2680 real) {
        return !this.keep.isEmpty() && this.keep.contains(class_7923.field_41175.method_10221(real.method_26204()).toString());
    }

    /** Brings entry i into the world if its chunk is loaded. */
    private void apply(class_638 w, int i) {
        long l = this.pos[i];
        class_2338 bp = class_2338.method_10092(l);
        if (!w.method_8393(bp.method_10263() >> 4, bp.method_10260() >> 4)) {
            return;
        }
        class_2680 cur = w.method_8320(bp);
        class_2680 want = this.fake[i];
        if (want == null) {
            // hide the real block
            if (cur.method_26215()) {
                return;
            }
            if (this.kept(cur)) {
                ORIGINALS.remove(l);
                return;
            }
            ORIGINALS.put(l, cur);
            w.method_8652(bp, class_2246.field_10124.method_9564(), 2 | 16);
            return;
        }
        if (cur == want) {
            return;
        }
        ORIGINALS.put(l, cur);
        w.method_8652(bp, want, 2 | 16);
        class_2487 data = this.nbt[i];
        if (data != null) {
            class_2586 be = w.method_8321(bp);
            if (be != null) {
                try {
                    be.method_58690(class_11352.method_71417(class_8942.field_60348, w.method_30349(), data));
                } catch (Throwable ignored) {
                    // data from another version: the block shows without it
                }
            }
        }
    }

    // ---- hooks for LarpBaseMixin ----

    /** Real block at this position when Larp Base replaced it, else null. */
    public static class_2680 original(long l) {
        return ORIGINALS.get(l);
    }

    /**
     * The server sends a block for a position of the base: remember it as the real block and keep the base block.
     * Returns true when the update was taken over (the caller cancels it).
     */
    public static boolean serverBlock(class_638 w, class_2338 bp, class_2680 state) {
        LarpBaseModule m = instance;
        if (m == null || !active || w != m.world) {
            return false;
        }
        int i = m.byPos.get(bp.method_10063());
        if (i < 0) {
            return false;
        }
        class_2680 want = m.fake[i];
        if (want == null && (state.method_26215() || m.kept(state))) {
            ORIGINALS.remove(bp.method_10063());
            return false; // nothing to hide: let it through
        }
        ORIGINALS.put(bp.method_10063(), state);
        return true;
    }

    /** A chunk arrived from the server: put the base blocks of that chunk in at once (no flash of the real ones). */
    public static void chunkLoaded(class_638 w, int cx, int cz) {
        LarpBaseModule m = instance;
        if (m == null || !active || w == null || w != m.world) {
            return;
        }
        IntArrayList list = m.byChunk.get(class_1923.method_8331(cx, cz));
        if (list == null) {
            return;
        }
        for (int k = 0; k < list.size(); k++) {
            int i = list.getInt(k);
            ORIGINALS.remove(m.pos[i]); // the chunk is fresh: its blocks are the real ones
            m.apply(w, i);
        }
    }
}
