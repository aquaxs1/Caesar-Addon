package net.caesar.addon.advanced.modules;

import com.google.gson.JsonElement;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import net.anubis.client.config.ConfigProfiles;
import net.anubis.client.config.ConfigProfiles.Part;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.ModuleRevision;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.class_310;
import org.slf4j.LoggerFactory;

/**
 * Autosave Config: every change to modules, settings, HUD or theme also lands in the profile "name's Autosave Config" in
 * the Configs tab, a moment after the last change and without a message. The active profile stays what it is. The file is
 * written on its own thread; while Mod Hider hides everything nothing is saved, or the copy would hold an empty client.
 */
public final class AutosaveConfigModule extends ClientModule {
    public static final String SUFFIX = "'s Autosave Config";
    /** The client allows no apostrophe and 32 letters in a profile name; this one name is let through (ConfigProfilesMixin). */
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}" + SUFFIX);
    private static final int QUIET_TICKS = 40, LONGEST_WAIT_TICKS = 400, LOOK_TICKS = 100;

    private static AutosaveConfigModule instance;
    private static boolean listening;
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Caesar config autosave");
        t.setDaemon(true);
        return t;
    });

    private static int ticks, quiet, waiting;
    private static long seen = -1;
    private static boolean pending;
    /** What the file holds; written by the game thread when a save is queued, cleared by the writer when one fails. */
    private static volatile Map<Part, JsonElement> saved;

    public AutosaveConfigModule() {
        super("autosave-config", "Autosave Config", "Quietly saves every change into the config \"<your name>" + SUFFIX + "\" in the Configs tab.", ModuleCategory.CLIENT);
        instance = this;
        if (!listening) {
            listening = true;
            TickEvent.TYPE.listen(AutosaveConfigModule.class, e -> tick());
            ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> flush());
        }
    }

    @Override
    public boolean enabledByDefault() {
        return true;
    }

    public static boolean isAutosaveName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    static String profileName() {
        String user = class_310.method_1551().method_1548().method_1676().replaceAll("[^A-Za-z0-9_]", "");
        return (user.isEmpty() ? "Player" : user.substring(0, Math.min(16, user.length()))) + SUFFIX;
    }

    private static boolean active() {
        return instance != null && instance.isEnabled() && !ModHiderModule.hiding();
    }

    private static void tick() {
        if (!active()) {
            return;
        }
        if (++ticks < LOOK_TICKS) {
            return; // the client is still applying the saved config
        }
        long now = ModuleRevision.current();
        if (now != seen) {
            seen = now;
            quiet = 0;
            pending = true;
        } else {
            quiet++;
        }
        // HUD layout and theme have no change counter: they are compared now and then
        boolean look = ticks % LOOK_TICKS == 0;
        if (pending) {
            waiting++;
        }
        if (pending && (quiet >= QUIET_TICKS || waiting >= LONGEST_WAIT_TICKS)) {
            pending = false;
            waiting = 0;
            save(true);
        } else if (look && !pending) {
            save(false);
        }
    }

    /** Leaving the game right after a change: the last state still gets saved. */
    private static void flush() {
        try {
            if (active() && ticks >= LOOK_TICKS) {
                save(true);
            }
            WRITER.shutdown();
            WRITER.awaitTermination(3, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void save(boolean modules) {
        try {
            Map<Part, JsonElement> before = saved, state = new EnumMap<>(Part.class);
            for (Part part : new Part[]{Part.MODULES, Part.HUD, Part.THEME}) {
                state.put(part, part == Part.MODULES && !modules && before != null ? before.get(part) : Access.capture(part));
            }
            if (state.equals(before)) {
                return;
            }
            saved = state;
            String name = profileName();
            WRITER.execute(() -> {
                try {
                    Access.write(name, state);
                } catch (Throwable t) {
                    saved = null; // the next look tries again
                    LoggerFactory.getLogger("Caesar").warn("[Caesar] Autosave Config could not write '{}'", name, t);
                }
            });
        } catch (Throwable t) {
            LoggerFactory.getLogger("Caesar").warn("[Caesar] Autosave Config stopped", t);
            instance.setEnabled(false);
        }
    }

    /** The profile store writes and reads whole profiles only through private methods. */
    private static final class Access {
        private static final Method CAPTURE, READ, WRITE;
        private static final Constructor<?> CONTENTS;
        private static final Field DATA, SERVERS;

        static {
            try {
                Class<?> contents = null;
                for (Class<?> c : ConfigProfiles.class.getDeclaredClasses()) {
                    if (c.getSimpleName().equals("Contents")) {
                        contents = c;
                    }
                }
                CAPTURE = open(ConfigProfiles.class.getDeclaredMethod("capture", Part.class));
                READ = open(ConfigProfiles.class.getDeclaredMethod("read", String.class));
                WRITE = open(ConfigProfiles.class.getDeclaredMethod("write", String.class, contents));
                CONTENTS = open(contents.getDeclaredConstructor());
                DATA = open(contents.getDeclaredField("data"));
                SERVERS = open(contents.getDeclaredField("servers"));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        private static <T extends java.lang.reflect.AccessibleObject> T open(T o) {
            o.setAccessible(true);
            return o;
        }

        static JsonElement capture(Part part) throws ReflectiveOperationException {
            return (JsonElement) CAPTURE.invoke(ConfigProfiles.getInstance(), part);
        }

        @SuppressWarnings("unchecked")
        static void write(String name, Map<Part, JsonElement> state) throws ReflectiveOperationException {
            ConfigProfiles store = ConfigProfiles.getInstance();
            synchronized (store) {
                Object contents = CONTENTS.newInstance();
                Map<Part, JsonElement> data = (Map<Part, JsonElement>) DATA.get(contents);
                data.putAll(state);
                ConfigProfiles.Profile old = store.find(name);
                if (old != null) {
                    // keep what the user set for this profile: its servers, and the parts switched off or added
                    try {
                        Object was = READ.invoke(store, old.name());
                        ((List<String>) SERVERS.get(contents)).addAll((List<String>) SERVERS.get(was));
                        Map<Part, JsonElement> parts = (Map<Part, JsonElement>) DATA.get(was);
                        data.keySet().retainAll(parts.keySet());
                        parts.forEach(data::putIfAbsent);
                    } catch (InvocationTargetException e) {
                        // unreadable: it is replaced as a whole
                    }
                }
                WRITE.invoke(store, name, contents);
            }
        }
    }
}
