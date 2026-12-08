package test;

import java.io.InputStream;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;

/** Lists every structure template palette entry of deepslate / infested deepslate that is not axis=y. */
public class TemplateScan {
    public static void main(String[] a) throws Exception {
        Map<String, Integer> hits = new TreeMap<>();
        int files = 0;
        try (ZipFile zip = new ZipFile(a[0])) {
            var it = zip.entries();
            while (it.hasMoreElements()) {
                ZipEntry e = it.nextElement();
                if (!e.getName().startsWith("data/minecraft/structure/") || !e.getName().endsWith(".nbt")) continue;
                files++;
                NbtCompound root;
                try (InputStream in = zip.getInputStream(e)) {
                    root = NbtIo.readCompressed(in, NbtSizeTracker.ofUnlimitedBytes());
                }
                for (String key : new String[]{"palette", "palettes"}) {
                    NbtElement el = root.get(key);
                    if (el == null) continue;
                    scan(el, e.getName(), hits);
                }
            }
        }
        System.out.println(files + " templates; rotated deepslate entries: " + hits);
    }

    static void scan(NbtElement el, String file, Map<String, Integer> hits) {
        if (el instanceof NbtList list) {
            for (NbtElement x : list) scan(x, file, hits);
        } else if (el instanceof NbtCompound c) {
            String name = c.getString("Name").orElse("");
            if (name.equals("minecraft:deepslate") || name.equals("minecraft:infested_deepslate")) {
                String axis = c.getCompound("Properties").flatMap(p -> p.getString("axis")).orElse("?");
                if (!axis.equals("y")) hits.merge(file + " " + name + " axis=" + axis, 1, Integer::sum);
            }
        }
    }
}
