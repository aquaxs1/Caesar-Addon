/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.render.character;

import imgui.CaesarAndroidNative;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.HashSet;
import java.util.List;
import net.caesar.client.chat.ModuleChat;
import net.caesar.client.config.FriendStore;
import net.caesar.client.event.Stage;
import net.caesar.client.event.impl.TickEvent;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.ModuleRegistry;
import net.caesar.client.module.impl.misc.client.FreecamModule;
import net.caesar.client.module.impl.render.character.CharacterCache;
import net.caesar.client.module.impl.render.character.CharacterCatalog;
import net.caesar.client.module.impl.render.character.CharacterHolder;
import net.caesar.client.module.impl.render.character.CharacterMotion;
import net.caesar.client.module.impl.render.character.CustomCharacters;
import net.caesar.client.module.impl.render.character.WornCharacter;
import net.caesar.client.module.impl.render.character.kit.CharacterDesign;
import net.caesar.client.module.impl.render.character.kit.CharacterModel;
import net.caesar.client.module.impl.render.character.kit.Detail;
import net.caesar.client.module.impl.render.cosmetic.LaurelCrownLayer;
import net.caesar.client.module.impl.render.cosmetic.LaurelCrownModule;
import net.caesar.client.module.setting.ActionSetting;
import net.caesar.client.module.setting.BooleanSetting;
import net.caesar.client.module.setting.ModeSetting;
import net.caesar.client.util.perf.MobilePerformance;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_10017;
import net.minecraft.class_10055;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_156;
import net.minecraft.class_1657;
import net.minecraft.class_310;
import net.minecraft.class_3887;
import net.minecraft.class_4507;
import net.minecraft.class_638;
import net.minecraft.class_746;
import net.minecraft.class_970;
import net.minecraft.class_972;
import net.minecraft.class_976;
import net.minecraft.class_978;
import net.minecraft.class_979;
import net.minecraft.class_983;
import net.minecraft.class_989;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public final class CharacterModule
extends ClientModule {
    private static final long FRIEND_REFRESH_NANOS = 1000000000L;
    private static final float MODEL_PIXEL = 0.05859375f;
    private static volatile CharacterModule active;
    private final ModeSetting character = this.addSetting("character", CharacterModule.characterSetting());
    private final BooleanSetting friends = this.addSetting("friends", new BooleanSetting("On Friends", false));
    private final ModeSetting detail;
    private final BooleanSetting heldItems;
    private final Int2BooleanOpenHashMap friendCache;
    private long friendsCheckedAt;
    private int scanTicks;
    private WeakReference<class_638> level;
    private long folderCheckedAt;
    private String pendingRemove;
    private long pendingRemoveAt;
    private static volatile boolean dialogOpen;
    private static volatile boolean uploading;
    private static final Logger LOGGER;

    public CharacterModule() {
        super("character-3d", "3D Character", "Replaces your player model with a 3D character.", ModuleCategory.VISUALS);
        this.detail = this.addSetting("detail", new ModeSetting("Detail", Detail.MEDIUM.label, Detail.LOW.label, Detail.MEDIUM.label, Detail.HIGH.label));
        this.heldItems = this.addSetting("held-items", new BooleanSetting("Held Items", false));
        this.friendCache = new Int2BooleanOpenHashMap();
        this.level = new WeakReference<Object>(null);
        this.addSetting("upload-character", new ActionSetting("Upload Character...", this::uploadCharacter)).visibleWhen(this::watchFolder);
        this.addSetting("remove-character", new ActionSetting("Remove Custom Character", this::removeCharacter)).visibleWhen(this::customSelected);
        this.addSetting("characters-folder", new ActionSetting("Open Characters Folder", this::openFolder));
        this.character.onChange(this::prepare);
        this.detail.onChange(this::prepare);
    }

    private static ModeSetting characterSetting() {
        CharacterCatalog.refresh();
        List<String> list = CharacterCatalog.names();
        return new ModeSetting("Character", list.get(0), list.toArray(new String[0]));
    }

    private void refreshCharacters() {
        if (CharacterCatalog.refresh()) {
            this.character.setModes(CharacterCatalog.names());
        }
    }

    private boolean watchFolder() {
        long l = System.nanoTime();
        if (l - this.folderCheckedAt > 2000000000L) {
            this.folderCheckedAt = l;
            try {
                this.refreshCharacters();
            }
            catch (RuntimeException runtimeException) {
                // empty catch block
            }
        }
        return true;
    }

    private boolean customSelected() {
        return CustomCharacters.isCustom(CharacterCatalog.byName(this.character.get()));
    }

    private void uploadCharacter() {
        if (CaesarAndroidNative.isAndroidRuntime()) {
            ModuleChat.send((ClientModule)this, ModuleChat.body().text("Put .glb files into ").value(CustomCharacters.folder().toString()).text(" to add characters"));
            return;
        }
        if (uploading || dialogOpen) {
            return;
        }
        dialogOpen = true;
        Thread thread = new Thread(() -> {
            Object object;
            String string = null;
            try {
                object = MemoryStack.stackPush();
                try {
                    PointerBuffer pointerBuffer = ((MemoryStack)object).mallocPointer(4);
                    pointerBuffer.put(((MemoryStack)object).UTF8("*.glb")).put(((MemoryStack)object).UTF8("*.GLB")).put(((MemoryStack)object).UTF8("*.vrm")).put(((MemoryStack)object).UTF8("*.VRM")).flip();
                    string = TinyFileDialogs.tinyfd_openFileDialog("Upload a 3D character", null, pointerBuffer, "3D models (*.glb, *.vrm)", false);
                }
                finally {
                    if (object != null) {
                        ((MemoryStack)object).close();
                    }
                }
            }
            catch (Throwable throwable) {
                LOGGER.warn("[Caesar] File dialog failed", throwable);
                ModuleChat.send((ClientModule)this, ModuleChat.body().danger("The file dialog couldn't be opened, use Open Characters Folder instead"));
            }
            finally {
                dialogOpen = false;
            }
            if (string == null || string.isBlank()) {
                return;
            }
            try {
                object = Path.of(string, new String[0]).toAbsolutePath();
            }
            catch (InvalidPathException invalidPathException) {
                return;
            }
            this.importNow((Path)object);
        }, "Caesar character dialog");
        thread.setDaemon(true);
        thread.start();
    }

    public static boolean importDropped(List<Path> list) {
        if (list == null) {
            return false;
        }
        for (Path path : list) {
            if (!CustomCharacters.importable(path)) continue;
            CharacterModule characterModule = ModuleRegistry.get(CharacterModule.class);
            if (characterModule == null) {
                return false;
            }
            characterModule.importAsync(path);
            return true;
        }
        return false;
    }

    private void importAsync(Path path) {
        if (uploading) {
            ModuleChat.send((ClientModule)this, ModuleChat.body().warn("Another character is still being added, wait a moment"));
            return;
        }
        Thread thread = new Thread(() -> this.importNow(path), "Caesar character import");
        thread.setDaemon(true);
        thread.start();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void importNow(Path path) {
        Object object = CharacterModule.class;
        synchronized (CharacterModule.class) {
            if (uploading) {
                ModuleChat.send((ClientModule)this, ModuleChat.body().warn("Another character is still being added, wait a moment"));
                // ** MonitorExit[var2_2] (shouldn't be in output)
                return;
            }
            uploading = true;
            // ** MonitorExit[var2_2] (shouldn't be in output)
            object = path.getFileName() == null ? path.toString() : path.getFileName().toString();
            try {
                ModuleChat.send((ClientModule)this, ModuleChat.body().text("Checking ").name((String)object).text(", big models take a few seconds"));
                HashSet<String> hashSet = new HashSet<String>(CharacterCatalog.names());
                CustomCharacters.Imported imported = CustomCharacters.importFile(path, hashSet);
                class_310.method_1551().execute(() -> this.imported(imported));
            }
            catch (Throwable throwable) {
                String string;
                String string2 = string = throwable instanceof IOException && throwable.getMessage() != null ? throwable.getMessage() : "the file couldn't be read, see the log";
                if (!(throwable instanceof IOException)) {
                    LOGGER.warn("[Caesar] Couldn't add character {}", (Object)path, (Object)throwable);
                }
                ModuleChat.send((ClientModule)this, ModuleChat.body().text("Couldn't add ").name((String)object).text(": ").danger(string));
            }
            finally {
                uploading = false;
            }
            return;
        }
    }

    private void imported(CustomCharacters.Imported imported) {
        this.refreshCharacters();
        this.character.set(imported.name());
        this.pendingRemove = null;
        ModuleChat.Body body = ModuleChat.body().good("Added ").name(imported.name());
        if (imported.limbs().isEmpty()) {
            body.text(", it has no skeleton the client recognises, so it moves as one piece");
        } else if (imported.limbs().size() < 3) {
            body.text(", it only moves its ").value(String.join((CharSequence)" and ", imported.limbs()));
        }
        if (!this.isEnabled()) {
            body.text(". Turn on 3D Character to wear it");
        }
        ModuleChat.send((ClientModule)this, body);
    }

    private void removeCharacter() {
        CharacterDesign characterDesign = CharacterCatalog.byName(this.character.get());
        Path path = CustomCharacters.fileOf(characterDesign);
        if (path == null) {
            ModuleChat.send((ClientModule)this, ModuleChat.body().warn("Only uploaded characters can be removed"));
            return;
        }
        long l = System.nanoTime();
        if (!characterDesign.id().equals(this.pendingRemove) || l - this.pendingRemoveAt > 5000000000L) {
            this.pendingRemove = characterDesign.id();
            this.pendingRemoveAt = l;
            ModuleChat.send((ClientModule)this, ModuleChat.body().text("Click again to delete ").name(path.getFileName().toString()).text(" from the characters folder"));
            return;
        }
        this.pendingRemove = null;
        try {
            CustomCharacters.remove(path);
        }
        catch (IOException iOException) {
            ModuleChat.send((ClientModule)this, ModuleChat.body().text("Couldn't remove ").name(characterDesign.name()).text(": ").danger(String.valueOf(iOException.getMessage())));
            return;
        }
        this.refreshCharacters();
        ModuleChat.send((ClientModule)this, ModuleChat.body().text("Removed ").name(characterDesign.name()));
    }

    private void openFolder() {
        Path path = CustomCharacters.folder();
        try {
            Files.createDirectories(path, new FileAttribute[0]);
        }
        catch (IOException iOException) {
            ModuleChat.send((ClientModule)this, ModuleChat.body().danger("Couldn't create ").text(path.toString()));
            return;
        }
        this.refreshCharacters();
        class_156.method_668().method_60932(path);
    }

    private void prepare() {
        if (this.isEnabled()) {
            CharacterCache.prepare(CharacterCatalog.byName(this.character.get()), this.effectiveDetail());
        }
    }

    private Detail effectiveDetail() {
        return MobilePerformance.active() ? Detail.LOW : Detail.byLabel(this.detail.get());
    }

    @Override
    protected void onEnable() {
        LaurelCrownModule laurelCrownModule = ModuleRegistry.get(LaurelCrownModule.class);
        if (laurelCrownModule != null) {
            laurelCrownModule.setEnabled(false);
        }
        CharacterCache.listen();
        this.reset();
        this.refreshCharacters();
        this.prepare();
        active = this;
        this.on(TickEvent.TYPE, Stage.POST, tickEvent -> {
            this.watchLevel();
            if (++this.scanTicks % 40 == 0) {
                this.refreshCharacters();
            }
        });
    }

    @Override
    protected void onDisable() {
        if (active == this) {
            active = null;
        }
        this.reset();
        CharacterCache.clear();
    }

    private void reset() {
        this.friendCache.clear();
        CharacterMotion.clear();
        this.level = new WeakReference<class_638>(class_310.method_1551().field_1687);
    }

    private void watchLevel() {
        class_638 class_6382 = class_310.method_1551().field_1687;
        if (this.level.get() == class_6382) {
            return;
        }
        this.reset();
        CharacterCache.releaseTextures();
    }

    public static void extract(class_1297 class_12972, class_10055 class_100552) {
        CharacterModule characterModule = active;
        WornCharacter wornCharacter = characterModule == null ? null : characterModule.resolve(class_100552);
        CharacterHolder characterHolder = (CharacterHolder)((Object)class_100552);
        characterHolder.caesar$setCharacter(wornCharacter);
        if (wornCharacter == null) {
            return;
        }
        class_1297 class_12973 = class_12972.method_5854();
        characterHolder.caesar$setSeat(class_12973 == null ? 0.0f : (class_12973 instanceof class_1309 ? 1.35f : 0.3f));
        if (class_100552.field_53338 == null) {
            return;
        }
        CharacterModel characterModel = wornCharacter.model;
        float f = characterModel.maxY * characterModel.scale - 32.0f;
        if (f > 0.0f) {
            class_100552.field_53338 = class_100552.field_53338.method_1031(0.0, f * 0.05859375f * class_100552.field_53453, 0.0);
        }
    }

    static void baking(String string) {
        CharacterModule characterModule = active;
        if (characterModule == null) {
            return;
        }
        ModuleChat.send((ClientModule)characterModule, ModuleChat.body().text("Preparing ").name(string).text(", big models take a few seconds the first time"));
    }

    static void notice(String string, List<String> list) {
        CharacterModule characterModule = active;
        if (characterModule == null) {
            return;
        }
        ModuleChat.Body body = ModuleChat.body().name(string);
        if (list.isEmpty()) {
            body.text(" has no skeleton the client recognises, so it moves as one piece");
        } else {
            body.text(" only moves its ").value(String.join((CharSequence)" and ", list)).text(", the rest of its skeleton wasn't recognised");
        }
        ModuleChat.send((ClientModule)characterModule, body);
    }

    static void failed(CharacterDesign characterDesign, Throwable throwable) {
        CharacterModule characterModule = active;
        if (characterModule == null) {
            return;
        }
        Throwable throwable2 = throwable instanceof UncheckedIOException && throwable.getCause() != null ? throwable.getCause() : throwable;
        String string = throwable2 instanceof IOException || throwable2 instanceof IllegalStateException ? throwable2.getMessage() : "the file couldn't be read, see the log";
        ModuleChat.send((ClientModule)characterModule, ModuleChat.body().text("Couldn't load ").name(characterDesign.name()).text(": ").danger(string));
    }

    static WornCharacter worn(class_10017 class_100172) {
        WornCharacter wornCharacter;
        if (class_100172 instanceof CharacterHolder) {
            CharacterHolder characterHolder = (CharacterHolder)((Object)class_100172);
            wornCharacter = characterHolder.caesar$character();
        } else {
            wornCharacter = null;
        }
        return wornCharacter;
    }

    static float seat(class_10017 class_100172) {
        float f;
        if (class_100172 instanceof CharacterHolder) {
            CharacterHolder characterHolder = (CharacterHolder)((Object)class_100172);
            f = characterHolder.caesar$seat();
        } else {
            f = 0.0f;
        }
        return f;
    }

    public static boolean hidesModel(class_10017 class_100172) {
        return CharacterModule.worn(class_100172) != null;
    }

    public static boolean hidesLayer(class_3887<?, ?> class_38872, class_10017 class_100172) {
        if (CharacterModule.worn(class_100172) == null) {
            return false;
        }
        return class_38872 instanceof class_970 || class_38872 instanceof class_972 || class_38872 instanceof class_979 || class_38872 instanceof class_4507 || class_38872 instanceof class_976 || class_38872 instanceof class_983 || class_38872 instanceof class_978 || class_38872 instanceof LaurelCrownLayer || class_38872 instanceof class_989 && !CharacterModule.showsHeldItems();
    }

    private static boolean showsHeldItems() {
        CharacterModule characterModule = active;
        return characterModule != null && characterModule.heldItems.get();
    }

    static WornCharacter firstPerson() {
        CharacterModule characterModule = active;
        if (characterModule == null) {
            return null;
        }
        class_746 class_7462 = class_310.method_1551().field_1724;
        if (class_7462 == null || class_7462.method_7325()) {
            return null;
        }
        WornCharacter wornCharacter = CharacterCache.ready(CharacterCatalog.byName(characterModule.character.get()), characterModule.effectiveDetail());
        return wornCharacter != null && wornCharacter.model.firstPersonArms ? wornCharacter : null;
    }

    private WornCharacter resolve(class_10055 class_100552) {
        if (class_100552.field_53542) {
            return null;
        }
        class_310 class_3102 = class_310.method_1551();
        if (!this.wears(class_3102, class_100552)) {
            return null;
        }
        return CharacterCache.ready(CharacterCatalog.byName(this.character.get()), this.effectiveDetail());
    }

    private boolean wears(class_310 class_3102, class_10055 class_100552) {
        class_746 class_7462 = class_3102.field_1724;
        if (class_7462 == null || class_3102.field_1687 == null) {
            return false;
        }
        if (class_100552.field_53528 == class_7462.method_5628()) {
            if (FreecamModule.active != null || !class_3102.field_1690.method_31044().method_31034()) {
                return true;
            }
            return class_3102.field_1755 != null && !class_7462.method_6113();
        }
        return this.friends.get() && this.isFriend(class_3102, class_100552.field_53528);
    }

    private boolean isFriend(class_310 class_3102, int n) {
        long l = System.nanoTime();
        if (l - this.friendsCheckedAt > 1000000000L) {
            this.friendCache.clear();
            this.friendsCheckedAt = l;
        }
        if (this.friendCache.containsKey(n)) {
            return this.friendCache.get(n);
        }
        class_1297 class_12972 = class_3102.field_1687.method_8469(n);
        boolean bl = class_12972 instanceof class_1657 && FriendStore.getInstance().isFriend(((class_1657)class_12972).method_7334().name());
        this.friendCache.put(n, bl);
        return bl;
    }

    static {
        LOGGER = LoggerFactory.getLogger("Caesar");
    }
}
