/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.render.character;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.CopyOption;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.caesar.client.module.impl.render.character.CharacterModule;
import net.caesar.client.module.impl.render.character.gltf.CharacterBake;
import net.caesar.client.module.impl.render.character.gltf.ImageDecoder;
import net.caesar.client.module.impl.render.character.kit.BakedDesign;
import net.caesar.client.module.impl.render.character.kit.CharacterDesign;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
final class CustomCharacters {
    private static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
    private static final long MAX_FILE = 0x10000000L;
    private static final int MAX_TEXTURE = 8192;
    private static final int GLTF_MAGIC = 1179937895;
    private static final int MAX_NAME = 40;
    private static final Object FILES = new Object();
    private static volatile Map<String, Path> files = Map.of();

    private CustomCharacters() {
    }

    static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("caesar").resolve("characters");
    }

    private static Path cache() {
        return CustomCharacters.folder().resolve(".baked");
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static List<BakedDesign> scan() {
        Object object = FILES;
        synchronized (object) {
            return CustomCharacters.scanLocked();
        }
    }

    private static List<BakedDesign> scanLocked() {
        Iterable<Path> iterable;
        ArrayList<Path> arrayList = new ArrayList<Path>();
        try {
            iterable = Files.newDirectoryStream(CustomCharacters.folder(), "*.{glb,GLB}");
            try {
                for (Path object2 : iterable) {
                    if (!Files.isRegularFile(object2, new LinkOption[0])) continue;
                    arrayList.add(object2);
                }
            }
            finally {
                if (iterable != null) {
                    iterable.close();
                }
            }
        }
        catch (IOException iOException) {
            files = Map.of();
            return List.of();
        }
        arrayList.sort(null);
        iterable = new ArrayList();
        HashSet hashSet = new HashSet();
        HashMap<String, Path> hashMap = new HashMap<String, Path>();
        for (Path path : arrayList) {
            String string = path.getFileName().toString();
            string = string.substring(0, string.length() - 4);
            try {
                String iOException = CustomCharacters.idFor(path, string);
                hashSet.add(iOException);
                hashMap.put(iOException, path);
                ((ArrayList)iterable).add((BakedDesign)new BakedDesign(iOException, string, () -> CustomCharacters.open(path, string2)));
            }
            catch (IOException iOException) {
                LOGGER.warn("[Caesar] Skipping custom character {}: {}", (Object)path, (Object)iOException.toString());
            }
        }
        files = Map.copyOf(hashMap);
        CustomCharacters.prune(hashSet);
        return iterable;
    }

    private static String idFor(Path path, String string) throws IOException {
        String string2 = string + Files.size(path) + Files.getLastModifiedTime(path, new LinkOption[0]).toMillis() + "3";
        return "custom_" + CustomCharacters.slug(string) + "_" + Integer.toHexString(string2.hashCode());
    }

    private static String slug(String string) {
        String string2 = string.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return string2.isEmpty() ? "model" : (string2.length() > 32 ? string2.substring(0, 32) : string2);
    }

    private static void prune(Set<String> set) {
        try (DirectoryStream<Path> directoryStream = Files.newDirectoryStream(CustomCharacters.cache(), "*.anc");){
            for (Path path : directoryStream) {
                String string = path.getFileName().toString().replace(".anc", "");
                if (set.contains(string)) continue;
                Files.deleteIfExists(path);
            }
        }
        catch (IOException iOException) {
            // empty catch block
        }
    }

    private static synchronized InputStream open(Path path, String string) throws IOException {
        Path path2 = CustomCharacters.cache().resolve(string + ".anc");
        if (Files.exists(path2, new LinkOption[0])) {
            return Files.newInputStream(path2, new OpenOption[0]);
        }
        if (Files.size(path) > 0x10000000L) {
            throw new IOException("the file is larger than 256 MB");
        }
        String string2 = path.getFileName().toString();
        CharacterModule.baking(string2);
        long l = System.nanoTime();
        CharacterBake.Result result = CharacterBake.bake(Files.readAllBytes(path), new CharacterBake.Options(), CustomCharacters::decode);
        LOGGER.info("[Caesar] Baked custom character {} in {} ms, moving {}", string2, (System.nanoTime() - l) / 1000000L, result.limbs());
        if (result.limbs().size() < 3) {
            CharacterModule.notice(string2, result.limbs());
        }
        Files.createDirectories(CustomCharacters.cache(), new FileAttribute[0]);
        Path path3 = CustomCharacters.cache().resolve(string + ".tmp");
        Files.write(path3, result.data(), new OpenOption[0]);
        Files.move(path3, path2, StandardCopyOption.REPLACE_EXISTING);
        return new ByteArrayInputStream(result.data());
    }

    /*
     * Exception decompiling
     */
    private static ImageDecoder.Picture decode(byte[] var0) throws IOException {
        /*
         * This method has failed to decompile.  When submitting a bug report, please provide this stack trace, and (if you hold appropriate legal rights) the relevant class file.
         * 
         * org.benf.cfr.reader.util.ConfusedCFRException: Started 2 blocks at once
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.getStartingBlocks(Op04StructuredStatement.java:412)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.buildNestedBlocks(Op04StructuredStatement.java:487)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op03SimpleStatement.createInitialStructuredBlock(Op03SimpleStatement.java:736)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysisInner(CodeAnalyser.java:850)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysisOrWrapFail(CodeAnalyser.java:278)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysis(CodeAnalyser.java:201)
         *     at org.benf.cfr.reader.entities.attributes.AttributeCode.analyse(AttributeCode.java:94)
         *     at org.benf.cfr.reader.entities.Method.analyse(Method.java:531)
         *     at org.benf.cfr.reader.entities.ClassFile.analyseMid(ClassFile.java:1055)
         *     at org.benf.cfr.reader.entities.ClassFile.analyseTop(ClassFile.java:942)
         *     at org.benf.cfr.reader.Driver.doClass(Driver.java:84)
         *     at org.benf.cfr.reader.CfrDriverImpl.analyse(CfrDriverImpl.java:78)
         *     at org.benf.cfr.reader.Main.main(Main.java:54)
         */
        throw new IllegalStateException("Decompilation failed");
    }

    static boolean importable(Path path) {
        if (path == null || path.getFileName() == null) {
            return false;
        }
        String string = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return string.endsWith(".glb") || string.endsWith(".vrm");
    }

    static boolean isCustom(CharacterDesign characterDesign) {
        return characterDesign != null && files.containsKey(characterDesign.id());
    }

    static Path fileOf(CharacterDesign characterDesign) {
        return characterDesign == null ? null : files.get(characterDesign.id());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static Imported importFile(Path path, Set<String> set) throws IOException {
        CharacterBake.Result result;
        if (!CustomCharacters.importable(path)) {
            throw new IOException("only .glb and .vrm files can be used");
        }
        if (!Files.isRegularFile(path, new LinkOption[0])) {
            throw new IOException("the file doesn't exist");
        }
        long l = Files.size(path);
        if (l < 20L) {
            throw new IOException("the file is empty or cut short");
        }
        if (l > 0x10000000L) {
            throw new IOException("the file is larger than 256 MB");
        }
        byte[] byArray = Files.readAllBytes(path);
        ByteBuffer byteBuffer = ByteBuffer.wrap(byArray).order(ByteOrder.LITTLE_ENDIAN);
        if (byteBuffer.getInt(0) != 1179937895) {
            throw new IOException("not a binary glTF (.glb) file, export it as .glb");
        }
        if (byteBuffer.getInt(4) != 2) {
            throw new IOException("only glTF 2.0 files are supported");
        }
        long l2 = System.nanoTime();
        try {
            result = CharacterBake.bake(byArray, new CharacterBake.Options(), CustomCharacters::decode);
        }
        catch (IOException iOException) {
            throw iOException;
        }
        catch (OutOfMemoryError outOfMemoryError) {
            throw new IOException("the model is too big to load");
        }
        catch (RuntimeException runtimeException) {
            LOGGER.warn("[Caesar] Custom character {} failed to bake", (Object)path, (Object)runtimeException);
            throw new IOException("the model couldn't be read (" + runtimeException.getClass().getSimpleName() + "), see the log");
        }
        LOGGER.info("[Caesar] Baked uploaded character {} in {} ms, moving {}", path.getFileName(), (System.nanoTime() - l2) / 1000000L, result.limbs());
        Object object = FILES;
        synchronized (object) {
            Path path2 = CustomCharacters.folder();
            Files.createDirectories(path2, new FileAttribute[0]);
            String string = CustomCharacters.freeName(path2, CustomCharacters.baseName(path), set);
            Path path3 = path2.resolve(string + ".glb");
            Path path4 = path2.resolve("." + string + ".upload");
            Files.write(path4, byArray, new OpenOption[0]);
            try {
                Files.move(path4, path3, new CopyOption[0]);
            }
            catch (IOException iOException) {
                Files.deleteIfExists(path4);
                throw iOException;
            }
            try {
                String string2 = CustomCharacters.idFor(path3, string);
                Files.createDirectories(CustomCharacters.cache(), new FileAttribute[0]);
                Path path5 = CustomCharacters.cache().resolve(string2 + ".tmp");
                Files.write(path5, result.data(), new OpenOption[0]);
                Files.move(path5, CustomCharacters.cache().resolve(string2 + ".anc"), StandardCopyOption.REPLACE_EXISTING);
            }
            catch (IOException iOException) {
                LOGGER.warn("[Caesar] Couldn't cache baked character {}: {}", (Object)string, (Object)iOException.toString());
            }
            return new Imported(string, result.limbs());
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    static void remove(Path path) throws IOException {
        Object object = FILES;
        synchronized (object) {
            Files.deleteIfExists(path);
        }
    }

    private static String baseName(Path path) {
        String string = path.getFileName().toString();
        string = string.substring(0, string.length() - 4);
        StringBuilder stringBuilder = new StringBuilder(string.length());
        for (int i = 0; i < string.length(); ++i) {
            int n = string.charAt(i);
            stringBuilder.append((char)(Character.isLetterOrDigit((char)n) || n == 32 || n == 45 || n == 95 || n == 40 || n == 41 ? n : 95));
        }
        String string2 = stringBuilder.toString().trim().replaceAll("\\s+", " ").replaceAll("^[_ ]+", "");
        if (string2.length() > 40) {
            string2 = string2.substring(0, 40).trim();
        }
        return string2.isEmpty() ? "Character" : string2;
    }

    /*
     * WARNING - void declaration
     */
    private static String freeName(Path path, String string, Set<String> set) {
        Object object;
        HashSet<String> hashSet = new HashSet<String>();
        for (String object2 : set) {
            hashSet.add(object2.toLowerCase(Locale.ROOT));
        }
        try {
            object = Files.newDirectoryStream(path);
            try {
                Iterator iterator = object.iterator();
                while (iterator.hasNext()) {
                    Path path2 = (Path)iterator.next();
                    String string2 = path2.getFileName().toString().toLowerCase(Locale.ROOT);
                    if (!string2.endsWith(".glb")) continue;
                    hashSet.add(string2.substring(0, string2.length() - 4));
                }
            }
            finally {
                if (object != null) {
                    object.close();
                }
            }
        }
        catch (IOException iOException) {
            // empty catch block
        }
        object = string;
        int n = 2;
        while (hashSet.contains(((String)object).toLowerCase(Locale.ROOT))) {
            void var5_11;
            object = string + " " + (int)var5_11;
            ++var5_11;
        }
        return object;
    }

    @Environment(value=EnvType.CLIENT)
    record Imported(String name, List<String> limbs) {
    }
}
