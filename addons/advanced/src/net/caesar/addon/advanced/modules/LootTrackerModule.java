package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.HudPanel;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_310;
import net.minecraft.class_638;
import net.minecraft.class_7923;

/** Counts what came into your inventory this session (pickups, and optionally items taken from containers). */
public final class LootTrackerModule extends ClientModule implements HudOverlayProvider {
    private final BooleanSetting containers = this.addSetting("containers", new BooleanSetting("Count Containers", true));
    private final NumberSetting rows = this.addSetting("rows", new NumberSetting("Rows", 8.0f, 3.0f, 20.0f).step(1.0f));
    private final NumberSetting boxScale = this.addSetting("box-scale", new NumberSetting("Box Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final NumberSetting boxOpacity = this.addSetting("box-opacity", HudPanel.opacitySetting());
    private final HudPanel panel = new HudPanel(this.addSetting("box-x", HudPanel.coordinate("Box X")), this.addSetting("box-y", HudPanel.coordinate("Box Y")), this.boxScale, this.boxOpacity);

    private final Map<String, Integer> gained = new LinkedHashMap<>();
    private final Map<String, String> names = new HashMap<>();
    private Map<String, Integer> last;
    private class_638 trackedLevel;
    private long since = System.currentTimeMillis();

    public LootTrackerModule() {
        super("loot-tracker", "Loot Tracker", "Lists what came into your inventory this session, with counts.", ModuleCategory.MISC);
        this.addSetting("print", new ActionSetting("Print To Chat", this::print));
        this.addSetting("reset", new ActionSetting("Reset", this::reset));
    }

    @Override
    protected void onEnable() {
        this.last = null;
    }

    private void reset() {
        this.gained.clear();
        this.last = null;
        this.since = System.currentTimeMillis();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1687 == null || mc.field_1724 == null) {
            this.last = null;
            return;
        }
        if (mc.field_1687 != this.trackedLevel) {
            this.trackedLevel = mc.field_1687;
            this.last = null; // a world change refills the inventory from the server
        }
        if (mc.field_1724.method_29504()) {
            this.last = null;
            return;
        }
        class_1661 inv = mc.field_1724.method_31548();
        Map<String, Integer> now = new HashMap<>();
        for (int i = 0; i < inv.method_5439(); i++) {
            class_1799 stack = inv.method_5438(i);
            if (stack.method_7960()) {
                continue;
            }
            String key = class_7923.field_41178.method_10221(stack.method_7909()).method_12832();
            now.merge(key, stack.method_7947(), Integer::sum);
            if (!this.names.containsKey(key)) {
                this.names.put(key, stack.method_7964().getString());
            }
        }
        // the cursor stack in an open screen belongs to us too, so a held stack is not counted twice
        class_1799 cursor = mc.field_1724.field_7512 != null ? mc.field_1724.field_7512.method_34255() : null;
        if (cursor != null && !cursor.method_7960()) {
            now.merge(class_7923.field_41178.method_10221(cursor.method_7909()).method_12832(), cursor.method_7947(), Integer::sum);
        }
        boolean count = mc.field_1755 == null || this.containers.get();
        if (this.last != null && count) {
            for (Map.Entry<String, Integer> e : now.entrySet()) {
                int diff = e.getValue() - this.last.getOrDefault(e.getKey(), 0);
                if (diff > 0 && diff < 4096) {
                    this.gained.merge(e.getKey(), diff, Integer::sum);
                }
            }
        }
        this.last = now;
    }

    private List<Map.Entry<String, Integer>> top() {
        List<Map.Entry<String, Integer>> list = new ArrayList<>(this.gained.entrySet());
        list.sort((a, b) -> b.getValue() - a.getValue());
        return list;
    }

    private void print() {
        if (this.gained.isEmpty()) {
            ModuleChat.send(this, "Nothing picked up yet.");
            return;
        }
        for (Map.Entry<String, Integer> e : this.top()) {
            ModuleChat.send(this, "+" + e.getValue() + " " + this.names.getOrDefault(e.getKey(), e.getKey()));
        }
    }

    @Override
    public boolean isHudOverlayEnabled() {
        class_310 mc = class_310.method_1551();
        return this.isEnabled() && mc.field_1724 != null && !this.gained.isEmpty() && !mc.field_1690.field_1842;
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        List<HudPanel.Line> lines = new ArrayList<>();
        List<Map.Entry<String, Integer>> top = this.top();
        int total = 0;
        for (Map.Entry<String, Integer> e : top) total += e.getValue();
        for (int i = 0; i < Math.min(this.rows.getInt(), top.size()); i++) {
            Map.Entry<String, Integer> e = top.get(i);
            lines.add(new HudPanel.Line(0, this.names.getOrDefault(e.getKey(), e.getKey()), HudPanel.VALUE, "+" + e.getValue(), HudPanel.GOOD));
        }
        long mins = (System.currentTimeMillis() - this.since) / 60000L;
        lines.add(new HudPanel.Line(0, top.size() + " kinds, " + total + " items", HudPanel.LABEL, mins + " min", HudPanel.LABEL));
        this.panel.card(dl, "LOOT", "+" + total, 0xFFF0CB78, lines, "staff_list", screenW, screenH, 0.02f, screenH * 0.40f);
    }
}
