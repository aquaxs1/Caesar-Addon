package net.caesar.addon.advanced.modules;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Puts the extra 3D characters that ship with the client into the 3D Character folder, once each: a character the
 * player removes is not put back. The folder's own import bakes them like any uploaded model.
 * Robot: "RobotExpressive" by Tomás Laulhé (Quaternius), CC0 1.0. Aiko: "VRM1_Constraint_Twist_Sample" by pixiv Inc.,
 * VRM Public License 1.0 (redistribution and modification allowed). See NOTICE-Characters.md.
 */
public final class BundledCharacters {
    private static final String[] FILES = {"Robot.glb", "Aiko.glb"};
    private static final String RESOURCE = "/assets/caesar-addon/characters/";
    private static final String MARKER = ".bundled";

    private BundledCharacters() {
    }

    public static void install() {
        try {
            Class<?> custom = Class.forName("net.anubis.client.module.impl.render.character.CustomCharacters");
            Method folderOf = custom.getDeclaredMethod("folder");
            folderOf.setAccessible(true);
            Path folder = (Path) folderOf.invoke(null);
            Files.createDirectories(folder);
            Path marker = folder.resolve(MARKER);
            List<String> done = Files.exists(marker) ? new ArrayList<>(Files.readAllLines(marker, StandardCharsets.UTF_8)) : new ArrayList<>();
            boolean changed = false;
            for (String name : FILES) {
                if (done.contains(name)) {
                    continue;
                }
                try (InputStream in = BundledCharacters.class.getResourceAsStream(RESOURCE + name)) {
                    if (in == null) {
                        continue; // this jar has no bundled characters (addon jars)
                    }
                    Path target = folder.resolve(name);
                    if (!Files.exists(target)) {
                        Path tmp = folder.resolve("." + name + ".tmp");
                        Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
                done.add(name);
                changed = true;
            }
            if (changed) {
                Files.write(marker, done, StandardCharsets.UTF_8);
            }
        } catch (Throwable ignored) {
            // no 3D Character module in this client
        }
    }
}
