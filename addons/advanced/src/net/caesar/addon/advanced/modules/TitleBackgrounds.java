package net.caesar.addon.advanced.modules;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.anubis.client.gui.ThemeImages;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_156;
import net.minecraft.class_310;

/**
 * Own title screen backgrounds: pictures in config/caesar/backgrounds. "Choose Image" copies a picture there with the
 * system file dialog; the chosen one covers the style's scene (see TitleScreens.sceneDone), menu and widgets stay.
 */
final class TitleBackgrounds {
    static final String NONE = "None";
    private static String loadedName;
    private static long loadedStamp;
    private static ThemeImages.Texture loaded;
    private static boolean failed;
    private static volatile boolean choosing;

    private TitleBackgrounds() {
    }

    static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("backgrounds");
    }

    /** Picture files in the folder, sorted, with "None" first. */
    static String[] names() {
        List<String> out = new ArrayList<>();
        out.add(NONE);
        Path dir = folder();
        if (Files.isDirectory(dir)) {
            List<String> found = new ArrayList<>();
            try (DirectoryStream<Path> files = Files.newDirectoryStream(dir)) {
                for (Path f : files) {
                    String n = f.getFileName().toString();
                    if (Files.isRegularFile(f) && picture(n)) {
                        found.add(n);
                    }
                }
            } catch (Exception ignored) {
                // empty list
            }
            found.sort(String.CASE_INSENSITIVE_ORDER);
            out.addAll(found);
        }
        return out.toArray(new String[0]);
    }

    private static boolean picture(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg");
    }

    /** Texture of the named picture (render thread), reloaded when the file changes; null for none or unreadable. */
    static ThemeImages.Texture texture(String name) {
        if (name == null || NONE.equals(name)) {
            return null;
        }
        Path file = folder().resolve(name);
        long stamp;
        try {
            stamp = Files.getLastModifiedTime(file).toMillis();
        } catch (Exception e) {
            return null;
        }
        if (name.equals(loadedName) && stamp == loadedStamp) {
            return failed ? null : loaded;
        }
        loadedName = name;
        loadedStamp = stamp;
        failed = false;
        try {
            loaded = ThemeImages.decode(Files.readAllBytes(file), "title background " + name, false);
            failed = loaded == null;
        } catch (Throwable e) {
            loaded = null;
            failed = true;
        }
        return loaded;
    }

    static void openFolder() {
        try {
            Files.createDirectories(folder());
            class_156.method_668().method_60932(folder());
        } catch (Exception ignored) {
            // nothing to open
        }
    }

    /** Opens the system file dialog on its own thread; the picked picture is copied into the folder and selected. */
    static void choose(java.util.function.Consumer<String> picked) {
        if (choosing) {
            return;
        }
        choosing = true;
        Thread t = new Thread(() -> {
            try {
                String path;
                try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
                    org.lwjgl.PointerBuffer filters = stack.mallocPointer(3);
                    filters.put(stack.UTF8("*.png")).put(stack.UTF8("*.jpg")).put(stack.UTF8("*.jpeg")).flip();
                    path = org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog("Choose a title screen background", null, filters, "Pictures (png, jpg)", false);
                }
                if (path == null || path.isBlank()) {
                    return;
                }
                Path src = Path.of(path);
                Files.createDirectories(folder());
                String name = src.getFileName().toString().replaceAll("[^A-Za-z0-9._ -]", "_");
                Files.copy(src, folder().resolve(name), StandardCopyOption.REPLACE_EXISTING);
                class_310.method_1551().execute(() -> picked.accept(name));
            } catch (Throwable ignored) {
                // dialog unavailable or file unreadable
            } finally {
                choosing = false;
            }
        }, "Caesar background picker");
        t.setDaemon(true);
        t.start();
    }
}
