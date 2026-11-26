/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.input;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleRevision;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class ModuleKeybinds {
    public static final int MOUSE_OFFSET = 1000;
    private static final int KEY_COUNT = 1008;
    private final boolean[] previous = new boolean[1008];
    private final boolean[] current = new boolean[1008];
    private final boolean[] sampled = new boolean[1008];
    private int[] sampledKeys = new int[1008];
    private int[] previousKeys = new int[1008];
    private int sampledCount;
    private int previousCount;
    private final Map<ClientModule, Integer> held = new IdentityHashMap<ClientModule, Integer>();
    private boolean wasAcceptingInput = true;
    private final List<ClientModule> bound = new ArrayList<ClientModule>();
    private List<ClientModule> boundFrom;
    private long boundRevision;

    public void update(List<ClientModule> modules, IntPredicate isDown, boolean acceptInput) {
        int i;
        List<ClientModule> candidates = this.boundModules(modules);
        for (int i2 = 0; i2 < this.previousCount; ++i2) {
            int key = this.previousKeys[i2];
            this.current[key] = false;
            this.sampled[key] = false;
        }
        this.sampledCount = 0;
        for (ClientModule module : candidates) {
            int key = module.keybind();
            if (this.sampled[key]) continue;
            this.current[key] = isDown.test(key);
            this.sampled[key] = true;
            this.sampledKeys[this.sampledCount++] = key;
        }
        if (!this.held.isEmpty()) {
            Iterator<Object> iterator = this.held.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry entry = (Map.Entry)iterator.next();
                ClientModule module = (ClientModule)entry.getKey();
                int key = (Integer)entry.getValue();
                if (acceptInput && module.isHoldMode() && module.keybind() == key && this.current[key]) continue;
                iterator.remove();
                module.setEnabled(false);
            }
        }
        if (acceptInput && this.wasAcceptingInput) {
            for (ClientModule module : candidates) {
                int key = module.keybind();
                if (!ModuleKeybinds.isBindable(key) || !this.current[key] || this.previous[key]) continue;
                if (module.isAction()) {
                    module.onClick();
                    continue;
                }
                if (module.isHoldMode()) {
                    module.setEnabled(true);
                    if (!module.isEnabled()) continue;
                    this.held.put(module, key);
                    continue;
                }
                module.toggle();
            }
        }
        for (i = 0; i < this.previousCount; ++i) {
            this.previous[this.previousKeys[i]] = false;
        }
        for (i = 0; i < this.sampledCount; ++i) {
            this.previous[this.sampledKeys[i]] = this.current[this.sampledKeys[i]];
        }
        int[] swap = this.previousKeys;
        this.previousKeys = this.sampledKeys;
        this.sampledKeys = swap;
        this.previousCount = this.sampledCount;
        this.wasAcceptingInput = acceptInput;
    }

    private List<ClientModule> boundModules(List<ClientModule> modules) {
        long revision = ModuleRevision.current();
        if (modules != this.boundFrom || revision != this.boundRevision) {
            this.bound.clear();
            for (ClientModule module : modules) {
                if (!ModuleKeybinds.isBindable(module.keybind())) continue;
                this.bound.add(module);
            }
            this.boundFrom = modules;
            this.boundRevision = revision;
        }
        return this.bound;
    }

    public static boolean isBindable(int key) {
        return key >= 32 && key <= 348 || key >= 1000 && key < 1008;
    }
}
