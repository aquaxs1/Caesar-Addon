package net.caesar.addon.classic.panels;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Copies the bundled background images into Anubis' backgrounds folder once, so they show in the image gallery. */
public final class BuiltinBackgrounds {
    private static final String MARKER = ".caesar-classic-1";
    private static final String[] FILES = {"Caesar Marmor.jpg", "Caesar Rotes Tuch.jpg", "Caesar Mosaik.jpg", "Caesar Gold.jpg"};
    private static volatile boolean done;

    private BuiltinBackgrounds() {
    }

    public static void seed(Path dir) {
        if (done || dir == null) return;
        done = true;
        try {
            Files.createDirectories(dir);
            Path marker = dir.resolve(MARKER);
            if (Files.exists(marker)) return;
            for (String name : FILES) {
                Path target = dir.resolve(name);
                if (Files.exists(target)) continue;
                try (InputStream in = BuiltinBackgrounds.class.getResourceAsStream("/assets/caesar_classic/backgrounds/" + name)) {
                    if (in != null) Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            Files.writeString(marker, "Remove this file to restore the Caesar background images.\n");
        } catch (Exception ignored) {
        }
    }
}
