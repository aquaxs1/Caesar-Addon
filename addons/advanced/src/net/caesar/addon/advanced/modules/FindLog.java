package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.LongSet;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.impl.PacketSendEvent;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1923;
import net.minecraft.class_310;
import net.minecraft.class_638;
import net.minecraft.class_642;

/**
 * Find list: every chunk that Activity Tracker, Sus Chunk Finder, Better Sus Chunk, Chunk Scanner or Base Finder
 * flags is kept with time, place, the modules that agree, their combined chance and the main reasons. "/finds" shows
 * it in chat; it is also appended to config/caesar/finds/&lt;server&gt;.csv so it survives a restart.
 *
 * Cheap on purpose: it looks once a second, only explains chunks it has not seen yet (at most a few per second), and
 * the file is written on a background thread so a flag never stalls the game.
 */
final class FindLog {
    static final FindLog INSTANCE = new FindLog();
    private static final int MAX_NEW_PER_SCAN = 6;
    /** Finds get stronger long after they were flagged: this many of the known ones are looked at again each time. */
    private static final int MAX_AGAIN_PER_SCAN = 6;
    private static final int MAX_ENTRIES = 500;
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final List<Entry> entries = new ArrayList<>();
    private final Set<String> seen = new HashSet<>();
    private final ExecutorService writer = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Caesar find log");
        t.setDaemon(true);
        return t;
    });
    private String server = "";
    private String dimension = "";
    private boolean installed;
    /** The chunk looked at again last, the next one comes after it. */
    private long lastAgain = Long.MIN_VALUE;

    private FindLog() {
    }

    static final class Entry {
        final LocalDateTime time = LocalDateTime.now();
        final String dimension;
        final int cx, cz;
        int pct;
        /** Percentage of the last line in the file. */
        int written;
        String modules;
        String reasons;

        Entry(String dimension, int cx, int cz) {
            this.dimension = dimension;
            this.cx = cx;
            this.cz = cz;
        }

        int x() { return this.cx * 16 + 8; }
        int z() { return this.cz * 16 + 8; }
    }

    synchronized void install() {
        if (this.installed) {
            return;
        }
        this.installed = true;
        PacketSendEvent.TYPE.listen(FindLog.class, this::onSend);
    }

    /** Called once a second from FlagReasons' tick. */
    void scan(FlagReasons reasons, class_310 mc, class_638 level) {
        String srv = server(mc);
        String dim = Markers.dimension(level.method_27983());
        if (!srv.equals(this.server) || !dim.equals(this.dimension)) {
            this.server = srv;
            this.dimension = dim;
            this.seen.clear();
        }
        FlagReasons.Probes probes = reasons.new Probes(false);
        int budget = MAX_NEW_PER_SCAN;
        TreeSet<Long> known = new TreeSet<>();
        for (Map.Entry<String, LongSet> e : probes.flaggedSets().entrySet()) {
            for (long key : e.getValue().toLongArray()) {
                String name = e.getKey() + "|" + key;
                if (this.seen.contains(name)) {
                    known.add(key);
                } else if (budget > 0) {
                    budget--;
                    this.seen.add(name);
                    this.record(reasons, probes, level, key, false);
                }
            }
        }
        for (int i = Math.min(MAX_AGAIN_PER_SCAN, known.size()); i > 0; i--) {
            Long next = known.higher(this.lastAgain);
            this.lastAgain = next == null ? known.first() : next;
            this.record(reasons, probes, level, this.lastAgain, true);
        }
    }

    /** again: the chunk is in the list already, only a higher percentage is news. */
    private void record(FlagReasons reasons, FlagReasons.Probes probes, class_638 level, long key, boolean again) {
        List<FlagReasons.Section> sections = reasons.evaluate(probes, level, key);
        if (sections.isEmpty() && probes.base != null) {
            // Base Finder on its own (it only joins the card when another module agrees)
            FlagReasons.Section b = FlagReasons.explainBase(probes.base, key);
            if (b != null) {
                sections = List.of(b);
            }
        }
        if (sections.isEmpty()) {
            return;
        }
        int cx = class_1923.method_8325(key), cz = class_1923.method_8332(key);
        // a base spans chunks: one entry for neighbours, updated when more modules join
        Entry entry = null;
        for (int i = this.entries.size() - 1; i >= 0 && i >= this.entries.size() - 100; i--) {
            Entry o = this.entries.get(i);
            if (o.dimension.equals(this.dimension) && Math.abs(o.cx - cx) <= 1 && Math.abs(o.cz - cz) <= 1) {
                entry = o;
                break;
            }
        }
        int pct = FlagReasons.combined(sections);
        StringBuilder mods = new StringBuilder(), why = new StringBuilder();
        for (FlagReasons.Section s : sections) {
            if (mods.length() > 0) mods.append(" + ");
            mods.append(s.title());
            for (int i = 0; i < Math.min(2, s.lines().size()); i++) {
                if (why.length() > 0) why.append("; ");
                why.append(s.lines().get(i)[0].trim());
            }
        }
        boolean fresh = entry == null;
        if (fresh) {
            entry = new Entry(this.dimension, cx, cz);
            this.entries.add(entry);
            if (this.entries.size() > MAX_ENTRIES) {
                this.entries.remove(0);
            }
        } else if (again ? pct <= entry.pct : pct < entry.pct + 10 && mods.toString().equals(entry.modules)) {
            return;
        }
        boolean line = !again || pct >= entry.written + 10 || entry.pct < PingLevel.DEFAULT && pct >= PingLevel.DEFAULT;
        entry.pct = Math.max(entry.pct, pct);
        entry.modules = mods.toString();
        entry.reasons = why.toString();
        this.offer(entry);
        if (line) {
            entry.written = entry.pct;
            this.write(entry);
        }
    }

    /** Tells the modules that wait for finds of a certain percentage; each of them knows what it had already. */
    private void offer(Entry e) {
        String server = this.server;
        RadarRecorder.note("find " + e.pct + "% " + e.x() + " " + e.z() + " " + e.modules + ": " + e.reasons);
        try {
            DiscordAlertsModule.offer(server, e);
        } catch (Throwable ignored) {
            // alerts must never break the list
        }
        try {
            RtpHuntModule.offer(e);
            AutoTunnelModule.offer(e);
        } catch (Throwable ignored) {
            // the hunt must never break the list
        }
    }

    private void write(Entry e) {
        String server = this.server;
        String line = STAMP.format(LocalDateTime.now()) + "," + e.dimension + "," + e.cx + "," + e.cz + "," + e.x() + "," + e.z() + ","
            + e.pct + ",\"" + e.modules.replace("\"", "'") + "\",\"" + e.reasons.replace("\"", "'") + "\"\n";
        this.writer.execute(() -> {
            try {
                Path file = file(server);
                Files.createDirectories(file.getParent());
                boolean head = !Files.exists(file);
                Files.writeString(file, (head ? "time,dimension,chunk_x,chunk_z,x,z,percent,modules,reasons\n" : "") + line,
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (Throwable ignored) {
                // the list must never break the game
            }
        });
    }

    private static Path file(String server) {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("finds").resolve(server.replaceAll("[^a-z0-9._-]", "_") + ".csv");
    }

    private static String server(class_310 mc) {
        class_642 entry = mc.method_1558();
        if (entry != null && entry.field_3761 != null) {
            return entry.field_3761.toLowerCase(Locale.ROOT);
        }
        return mc.method_1542() ? "singleplayer" : "unknown";
    }

    // ---- /finds ---------------------------------------------------------------------------------------------

    private void onSend(PacketSendEvent event) {
        String command = PayModule.commandOf(event.packet);
        if (command == null) {
            return;
        }
        String[] parts = command.trim().split("\\s+");
        if (parts.length == 0 || !parts[0].equalsIgnoreCase("finds")) {
            return;
        }
        event.setCancelled(true);
        class_310.method_1551().execute(() -> this.run(parts));
    }

    private void run(String[] parts) {
        String arg = parts.length > 1 ? parts[1].toLowerCase(Locale.ROOT) : "";
        switch (arg) {
            case "copy" -> this.copy();
            case "clear" -> {
                this.entries.clear();
                this.seen.clear();
                say(ModuleChat.body().good("Finds").text(": list cleared (the file keeps them)."));
            }
            case "file" -> say(ModuleChat.body().good("Finds").text(": ").value(file(this.server).toString()));
            case "help" -> say(ModuleChat.body().warn("Usage").text(": ").value("/finds [count]").text(", ").value("/finds copy").text(", ").value("/finds clear").text(", ").value("/finds file"));
            default -> {
                int count = 10;
                try {
                    if (!arg.isEmpty()) count = Math.max(1, Math.min(50, Integer.parseInt(arg)));
                } catch (NumberFormatException ignored) {
                }
                this.list(count);
            }
        }
    }

    private void list(int count) {
        if (this.entries.isEmpty()) {
            List<String> old = this.fromFile(count);
            if (old.isEmpty()) {
                say(ModuleChat.body().good("Finds").text(": nothing flagged yet on this server."));
                return;
            }
            say(ModuleChat.body().good("Finds").text(": nothing this session, last " + old.size() + " from the file:"));
            for (String line : old) {
                say(ModuleChat.body().text(line));
            }
            return;
        }
        int from = Math.max(0, this.entries.size() - count);
        say(ModuleChat.body().good("Finds").text(": " + (this.entries.size() - from) + " of " + this.entries.size() + " (newest last)"));
        for (int i = from; i < this.entries.size(); i++) {
            Entry e = this.entries.get(i);
            say(ModuleChat.body().text(CLOCK.format(e.time) + " ").value(e.pct + "%").text(" " + e.modules + " at ").value(e.x() + " " + e.z()).text(" (" + e.reasons + ")"));
        }
    }

    /** The last lines of this server's file, shortened for chat. */
    private List<String> fromFile(int count) {
        List<String> out = new ArrayList<>();
        try {
            Path file = file(this.server);
            if (!Files.exists(file)) {
                return out;
            }
            List<String> all = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = Math.max(1, all.size() - count); i < all.size(); i++) {
                String[] c = all.get(i).split(",", 9);
                if (c.length >= 8) {
                    out.add(c[0] + "  " + c[6] + "%  " + c[7].replace("\"", "") + "  (" + c[4] + " " + c[5] + ")");
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    private void copy() {
        StringBuilder sb = new StringBuilder();
        for (Entry e : this.entries) {
            sb.append(STAMP.format(e.time)).append("  ").append(e.pct).append("%  ").append(e.modules).append("  ")
                .append(e.x()).append(' ').append(e.z()).append("  ").append(e.reasons).append('\n');
        }
        class_310.method_1551().field_1774.method_1455(sb.toString());
        say(ModuleChat.body().good("Finds").text(": " + this.entries.size() + " copied to the clipboard."));
    }

    private static void say(ModuleChat.Body body) {
        ModuleChat.sendAs("Finds", body);
    }
}
