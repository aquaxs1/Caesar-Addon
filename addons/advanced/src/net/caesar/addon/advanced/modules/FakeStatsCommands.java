package net.caesar.addon.advanced.modules;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventPriority;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.PacketSendEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.impl.misc.FakeStats;
import net.anubis.client.module.setting.Setting;
import net.anubis.client.module.setting.StringSetting;
import net.minecraft.class_124;
import net.minecraft.class_2561;
import net.minecraft.class_266;
import net.minecraft.class_269;
import net.minecraft.class_310;
import net.minecraft.class_8646;

/**
 * Part of Fake Stats: "/sb set money 5M" changes what your own sidebar and tab list show. "/sb set name X" also
 * renames you in your own nametag, tab list and chat through Name Protect. It drives the stat fields of
 * Fake Stats, so nothing is sent to the server. Pay Mod takes its payments off the money value. Not a module of its
 * own: install() hooks the /sb command and the sidebar refresher straight onto the event bus.
 */
public final class FakeStatsCommands {
    private static final List<String> STATS = List.of("name", "money", "shards", "kills", "deaths", "playtime", "team");
    private static final Pattern NUMBER = Pattern.compile("(\\d[\\d.,]*)([kmbtq]?)");
    private static final String FAKE_OBJECTIVE = "anubis_fs";
    private static boolean installed;
    /** True while Name Protect is on only because /sb set name switched it on. */
    private static boolean nameProtectByUs;
    private static int ticks;

    private FakeStatsCommands() {
    }

    /** Hooks /sb and the sidebar refresher onto the event bus. Called once from CaesarModules. */
    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        PacketSendEvent.TYPE.listen(FakeStatsCommands.class, FakeStatsCommands::onSend);
        TickEvent.TYPE.listen(FakeStatsCommands.class, Stage.POST, EventPriority.NORMAL, e -> {
            if (++ticks >= 10) {
                ticks = 0;
                refreshSidebar();
            }
        });
    }

    private static void onSend(PacketSendEvent event) {
        String command = PayModule.commandOf(event.packet);
        if (command == null) {
            return;
        }
        String[] parts = command.trim().split("\\s+", 4);
        if (parts.length == 0 || !parts[0].equalsIgnoreCase("sb")) {
            return;
        }
        event.setCancelled(true);
        class_310.method_1551().execute(() -> run(parts));
    }

    private static void run(String[] parts) {
        String action = parts.length > 1 ? parts[1].toLowerCase(Locale.ROOT) : "list";
        switch (action) {
            case "set" -> set(parts);
            case "reset" -> reset(parts.length > 2 ? parts[2] : null);
            case "list" -> list();
            default -> help();
        }
    }

    private static void set(String[] parts) {
        if (parts.length < 4 || parts[3].isBlank()) {
            help();
            return;
        }
        String stat = stat(parts[2]);
        StringSetting setting = stat == null ? null : setting(stat);
        if (setting == null) {
            say(ModuleChat.body().danger("Unknown stat").text(": ").value(parts[2]).text(". Use ").value(String.join(", ", STATS)).text("."));
            return;
        }
        String value = parts[3].strip();
        if (stat.equals("money") && !Double.isNaN(parse(value))) {
            value = value.toUpperCase(Locale.ROOT);
        }
        setting.set(value);
        refreshSidebar();
        if (stat.equals("name")) {
            boolean tagged = setOwnAlias(value);
            say(ModuleChat.body().good("Scoreboard").text(": ").value(stat).text(" is now ").value(value)
                    .text(tagged ? " (also nametag, tab list and chat, only on your screen)" : ""));
            return;
        }
        say(ModuleChat.body().good("Scoreboard").text(": ").value(stat).text(" is now ").value(value));
    }

    private static void reset(String which) {
        if (which == null) {
            for (String stat : STATS) {
                StringSetting setting = setting(stat);
                if (setting != null) {
                    setting.resetToDefault();
                }
            }
            resetOwnAlias();
            refreshSidebar();
            say(ModuleChat.body().good("Scoreboard").text(": all stats reset."));
            return;
        }
        String stat = stat(which);
        StringSetting setting = stat == null ? null : setting(stat);
        if (setting == null) {
            say(ModuleChat.body().danger("Unknown stat").text(": ").value(which));
            return;
        }
        setting.resetToDefault();
        if (stat.equals("name")) {
            resetOwnAlias();
        }
        refreshSidebar();
        say(ModuleChat.body().good("Scoreboard").text(": ").value(stat).text(" reset."));
    }

    private static void list() {
        ModuleChat.Body body = ModuleChat.body().good("Scoreboard").text(": ");
        boolean first = true;
        for (String stat : STATS) {
            StringSetting setting = setting(stat);
            if (setting == null) {
                continue;
            }
            if (!first) {
                body.text(", ");
            }
            first = false;
            body.text(stat + " ").value(setting.get().isBlank() ? "-" : setting.get());
        }
        say(body);
    }

    private static void help() {
        say(ModuleChat.body().warn("Usage").text(": ").value("/sb set <" + String.join("|", STATS) + "> <value>").text(", ").value("/sb reset [stat]").text(", ").value("/sb list"));
    }

    private static void say(ModuleChat.Body body) {
        ClientModule fake = fakeStats();
        if (fake == null) {
            return;
        }
        if (!fake.isEnabled()) {
            fake.setEnabled(true);
            ModuleChat.sendAlways(fake, ModuleChat.body().warn("Fake Stats was off").text(", it is switched on because the sidebar needs it."));
        }
        ModuleChat.sendAlways(fake, body);
    }

    /** Takes a payment off the money value. Returns false when there is nothing to deduct from. */
    static boolean charge(double total) {
        // The money value lives in Fake Stats.
        StringSetting setting = setting("money");
        if (setting == null) {
            return false;
        }
        String current = setting.get().strip();
        double value = parse(current);
        if (Double.isNaN(value)) {
            hint("Your scoreboard money \"" + current + "\" is not a number, so nothing was taken off. Set it with /sb set money 1B.");
            return false;
        }
        setting.set((current.startsWith("$") ? "$" : "") + PayModule.format(Math.max(0.0, value - total)));
        refreshSidebar();
        return true;
    }

    private static void hint(String text) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1705 != null) {
            mc.field_1705.method_1743().method_1812(class_2561.method_43470(text).method_27692(class_124.field_1054));
        }
    }

    /** "$1.5M", "2m", "1,234,567", "1.000.000.000", "1,5b" to a number, NaN when there is none. */
    static double parse(String text) {
        String clean = text.replace("$", "").replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        Matcher m = NUMBER.matcher(clean);
        if (!m.find()) {
            return Double.NaN;
        }
        String digits = m.group(1).replaceAll("[.,]+$", "");
        String suffix = m.group(2);
        int dots = digits.length() - digits.replace(".", "").length();
        int commas = digits.length() - digits.replace(",", "").length();
        if (dots > 0 && commas > 0) {
            boolean dotDecimal = digits.lastIndexOf('.') > digits.lastIndexOf(',');
            digits = dotDecimal ? digits.replace(",", "") : digits.replace(".", "").replace(',', '.');
        } else if (dots + commas > 1) {
            digits = digits.replace(".", "").replace(",", "");
        } else if (dots + commas == 1) {
            char sep = dots == 1 ? '.' : ',';
            int at = digits.indexOf(sep);
            boolean thousands = suffix.isEmpty() && digits.length() - at - 1 == 3;
            digits = thousands ? digits.replace(String.valueOf(sep), "") : digits.replace(sep, '.');
        }
        double value;
        try {
            value = Double.parseDouble(digits);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
        return switch (suffix) {
            case "k" -> value * 1.0e3;
            case "m" -> value * 1.0e6;
            case "b" -> value * 1.0e9;
            case "t" -> value * 1.0e12;
            case "q" -> value * 1.0e15;
            default -> value;
        };
    }

    private static String stat(String input) {
        String key = input.toLowerCase(Locale.ROOT);
        return switch (key) {
            case "balance", "bal", "$" -> "money";
            case "shard" -> "shards";
            case "kill" -> "kills";
            case "death" -> "deaths";
            case "time" -> "playtime";
            case "player", "username", "nick" -> "name";
            default -> STATS.contains(key) ? key : null;
        };
    }

    /**
     * Makes Fake Stats rewrite the sidebar with the current values. It normally does that on its own, but it can end
     * up showing its copy without following the server any more. The server objective is then looked up again.
     */
    private static void refreshSidebar() {
        class_310 mc = class_310.method_1551();
        ClientModule fake = fakeStats();
        if (mc.field_1687 == null || fake == null || !fake.isEnabled()) {
            return;
        }
        try {
            class_269 board = mc.field_1687.method_8428();
            Field field = fake.getClass().getDeclaredField("serverSidebar");
            field.setAccessible(true);
            class_266 server = (class_266) field.get(fake);
            if (server == null) {
                class_266 shown = board.method_1189(class_8646.field_45157);
                if (shown == null || !FAKE_OBJECTIVE.equals(shown.method_1113())) {
                    return;
                }
                int most = 0;
                for (class_266 objective : board.method_1151()) {
                    int rows = FAKE_OBJECTIVE.equals(objective.method_1113()) ? 0 : board.method_1184(objective).size();
                    if (rows > most) {
                        most = rows;
                        server = objective;
                    }
                }
            }
            if (server != null) {
                FakeStats.redirect(board, class_8646.field_45157, server);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // the next server update shows the value anyway
        }
    }

    /**
     * Gives the scoreboard name to Name Protect as your own alias, so the nametag above you, the tab list, chat and
     * Nametags show it too. Only your client draws it; the server and other players keep your real name. Name Protect
     * still refuses aliases that are another player's name or a staff title and says so in chat.
     */
    private static boolean setOwnAlias(String name) {
        ClientModule protect = module("name-protect");
        StringSetting alias = stringSetting(protect, "self-alias");
        if (alias == null) {
            return false;
        }
        alias.set(name);
        if (!protect.isEnabled()) {
            protect.setEnabled(true);
            nameProtectByUs = true;
        }
        return true;
    }

    /** Puts Name Protect's own alias back and switches it off again when /sb set name had switched it on. */
    private static void resetOwnAlias() {
        ClientModule protect = module("name-protect");
        StringSetting alias = stringSetting(protect, "self-alias");
        if (alias == null) {
            return;
        }
        alias.resetToDefault();
        if (nameProtectByUs && protect.isEnabled()) {
            protect.setEnabled(false);
        }
        nameProtectByUs = false;
    }

    private static ClientModule fakeStats() {
        return module("fake-stats");
    }

    private static ClientModule module(String id) {
        for (ClientModule module : ModuleRegistry.all()) {
            if (id.equals(module.id())) {
                return module;
            }
        }
        return null;
    }

    private static StringSetting setting(String stat) {
        return stringSetting(fakeStats(), stat);
    }

    private static StringSetting stringSetting(ClientModule module, String id) {
        if (module == null) {
            return null;
        }
        for (Setting setting : module.settings()) {
            if (id.equals(setting.id()) && setting instanceof StringSetting string) {
                return string;
            }
        }
        return null;
    }
}
