package net.caesar.addon.advanced.modules;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringListSetting;
import net.minecraft.class_1268;
import net.minecraft.class_1661;
import net.minecraft.class_1713;
import net.minecraft.class_1747;
import net.minecraft.class_1799;
import net.minecraft.class_1826;
import net.minecraft.class_310;
import net.minecraft.class_3965;
import net.minecraft.class_239;
import net.minecraft.class_746;
import net.minecraft.class_7923;

/**
 * Empties the bones out of a DonutSMP spawner: opens the spawner you look at (or works on the spawner menu you opened),
 * presses "Drop Loot" on every page that holds only junk (bones, arrows) and turns the pages until the last one.
 * Pages with other loot are skipped unless "Drop Mixed Pages" is on. Runs once, or again every few minutes while you
 * stand at the spawner.
 */
public final class BoneDropperModule extends ClientModule {
    private final ModeSetting mode = this.addSetting("mode", new ModeSetting("Mode", "Drop Pages", "Drop Pages", "Throw Stacks"));
    private final StringListSetting junk = this.addSetting("junk", new StringListSetting("Junk Items", "minecraft:bone", "minecraft:arrow").itemPicker());
    private final BooleanSetting mixed = this.addSetting("mixed", new BooleanSetting("Drop Mixed Pages", false));
    private final NumberSetting delay = this.addSetting("delay", new NumberSetting("Delay (ms)", 300.0f, 100.0f, 2000.0f).step(50.0f));
    private final NumberSetting repeat = this.addSetting("repeat", new NumberSetting("Repeat Every (min)", 0.0f, 0.0f, 60.0f).step(1.0f));
    private final BooleanSetting close = this.addSetting("close", new BooleanSetting("Close Menu When Done", true));

    private final Macro macro = new Macro("Caesar Bone Dropper");
    private long nextRunAt;
    private boolean announcedWaiting;

    public BoneDropperModule() {
        super("bone-dropper", "Bone Dropper", "Drops the bones out of the spawner you look at, page by page, with its Drop Loot button.", ModuleCategory.DONUT_MACROS);
        this.mixed.visibleWhen(() -> this.mode.is("Drop Pages"));
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    @Override
    protected void onEnable() {
        this.nextRunAt = 0L;
        this.announcedWaiting = false;
    }

    @Override
    protected void onDisable() {
        this.macro.stop();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        if (me == null || mc.method_1562() == null || this.macro.running() || System.currentTimeMillis() < this.nextRunAt) {
            return;
        }
        if (spawnerMenu()) {
            this.start(false);
            return;
        }
        if (mc.field_1755 != null) {
            return;
        }
        if (!(mc.field_1765 instanceof class_3965 hit) || hit.method_17783() != class_239.class_240.field_1332
            || mc.field_1687 == null || !"minecraft:spawner".equals(class_7923.field_41175.method_10221(mc.field_1687.method_8320(hit.method_17777()).method_26204()).toString())) {
            if (this.repeat.getInt() == 0) {
                ModuleChat.send(this, ModuleChat.body().warn("Look at a spawner").text(" (or open it) to start."));
                this.setEnabled(false);
            } else if (!this.announcedWaiting) {
                this.announcedWaiting = true;
                ModuleChat.send(this, ModuleChat.body().text("Waiting until you look at a spawner."));
            }
            return;
        }
        if (me.method_5715()) {
            ModuleChat.send(this, ModuleChat.body().warn("Stop sneaking").text(" so the spawner menu can open."));
            this.later();
            return;
        }
        if (!safeHand(me)) {
            int empty = -1;
            for (int i = 0; i < 9 && empty < 0; i++) {
                if (me.method_31548().method_5438(i).method_7960()) {
                    empty = i;
                }
            }
            if (empty < 0) {
                ModuleChat.send(this, ModuleChat.body().warn("Hold an empty hand or a tool").text(": right-clicking a spawner with blocks or spawn eggs is not safe."));
                this.later();
                return;
            }
            me.method_31548().method_61496(empty);
        }
        mc.field_1761.method_2896(me, class_1268.field_5808, hit);
        me.method_6104(class_1268.field_5808);
        this.start(true);
    }

    /** Empty hand or an item that cannot be placed and is not a spawn egg. */
    private static boolean safeHand(class_746 me) {
        class_1799 held = me.method_6047();
        return held.method_7960() || !(held.method_7909() instanceof class_1747) && !(held.method_7909() instanceof class_1826);
    }

    private void later() {
        if (this.repeat.getInt() == 0) {
            this.setEnabled(false);
        } else {
            this.nextRunAt = System.currentTimeMillis() + 10000L;
        }
    }

    static boolean spawnerMenu() {
        return Menus.containerOpen() && Menus.title().contains("spawner");
    }

    private void start(boolean opened) {
        this.announcedWaiting = false;
        Set<String> junkIds = new HashSet<>();
        for (String raw : this.junk.get()) {
            String s = raw.trim().toLowerCase(Locale.ROOT);
            if (!s.isEmpty()) {
                junkIds.add(s.contains(":") ? s : "minecraft:" + s);
            }
        }
        boolean throwMode = this.mode.is("Throw Stacks");
        boolean dropMixed = this.mixed.get();
        long wait = (long) this.delay.get();
        boolean closeAfter = this.close.get();
        this.macro.start(m -> this.run(m, opened, junkIds, throwMode, dropMixed, wait, closeAfter), error -> {
            ModuleChat.send(this, error instanceof Macro.Problem ? ModuleChat.body().warn(error.getMessage()).text(".")
                : ModuleChat.body().danger("Stopped").text(": " + error));
        }, () -> {
            if (!this.isEnabled()) {
                return;
            }
            if (this.repeat.getInt() == 0) {
                this.setEnabled(false);
            } else {
                this.nextRunAt = System.currentTimeMillis() + this.repeat.getInt() * 60000L;
            }
        });
    }

    /** {junk items, other items, drop button, next button, junk stacks...} */
    private static int[] page(Set<String> junkIds) {
        List<class_1799> stacks = Menus.stacks();
        int size = stacks.size();
        int lootEnd = size >= 18 ? size - 9 : size;
        int junkItems = 0, other = 0, junkStacks = 0;
        int[] slots = new int[lootEnd];
        for (int i = 0; i < lootEnd; i++) {
            class_1799 s = stacks.get(i);
            if (s.method_7960() || Menus.isPane(s)) {
                continue;
            }
            if (junkIds.contains(Menus.id(s))) {
                junkItems += s.method_7947();
                slots[junkStacks++] = i;
            } else {
                other += s.method_7947();
            }
        }
        int drop = Menus.button(stacks, lootEnd, "drop", "dropper");
        int next = Menus.button(stacks, lootEnd, "next", "arrow");
        int[] out = new int[4 + junkStacks];
        out[0] = junkItems;
        out[1] = other;
        out[2] = drop;
        out[3] = next;
        System.arraycopy(slots, 0, out, 4, junkStacks);
        return out;
    }

    private void run(Macro m, boolean opened, Set<String> junkIds, boolean throwMode, boolean dropMixed, long wait, boolean closeAfter) {
        if (opened && !m.waitFor(BoneDropperModule::spawnerMenu, 4000L)) {
            throw new Macro.Problem("The spawner menu did not open");
        }
        m.sleep(300L);
        int dropped = 0, pages = 0, turns = 0, stale = 0, skipped = 0;
        boolean lastPage = false;
        for (int step = 0; step < 400; step++) {
            if (!m.call(BoneDropperModule::spawnerMenu)) {
                if (dropped == 0 && pages == 0) {
                    throw new Macro.Problem("The spawner menu was closed");
                }
                break;
            }
            int[] state = m.call(() -> page(junkIds));
            boolean drop = state[0] > 0 && (state[1] == 0 || dropMixed || throwMode);
            if (drop && !throwMode) {
                if (state[2] < 0) {
                    throw new Macro.Problem("This spawner menu has no Drop Loot button");
                }
                String before = m.call(Menus::fingerprint);
                m.run(() -> Menus.click(state[2], 0, class_1713.field_7790));
                if (!m.waitFor(() -> !Menus.fingerprint().equals(before), 2500L)) {
                    if (++stale >= 3) {
                        throw new Macro.Problem("The server does not react to the Drop Loot button");
                    }
                    continue;
                }
                stale = 0;
                dropped += state[0];
                pages++;
                m.sleep(wait);
                continue;
            }
            if (drop) {
                for (int i = 4; i < state.length; i++) {
                    int slot = state[i];
                    m.run(() -> Menus.click(slot, 1, class_1713.field_7795));
                    m.sleep(wait);
                }
                int[] after = m.call(() -> page(junkIds));
                if (after[0] >= state[0]) {
                    throw new Macro.Problem("The server does not let items be thrown out of this menu, use Drop Pages");
                }
                dropped += state[0] - after[0];
                pages++;
                continue;
            }
            if (state[0] > 0) {
                skipped++;
            }
            if (state[3] < 0 || turns >= 200) {
                lastPage = state[3] < 0;
                break;
            }
            String before = m.call(Menus::fingerprint);
            m.run(() -> Menus.click(state[3], 0, class_1713.field_7790));
            if (!m.waitFor(() -> !Menus.fingerprint().equals(before), 2500L)) {
                lastPage = true;
                break;
            }
            turns++;
            m.sleep(wait);
        }
        if (closeAfter) {
            m.run(Menus::closeScreen);
        }
        int total = dropped, done = pages, mixedPages = skipped;
        boolean end = lastPage;
        m.run(() -> {
            if (total == 0) {
                ModuleChat.send(this, ModuleChat.body().text(mixedPages > 0 ? "Only pages with other loot left (" + mixedPages + "), nothing dropped." : "No bones to drop in this spawner."));
            } else {
                ModuleChat.send(this, ModuleChat.body().good("Dropped " + total + " items").text(" from " + done + (done == 1 ? " page" : " pages")
                    + (mixedPages > 0 ? ", skipped " + mixedPages + " with other loot" : "") + (end ? "." : ", stopped before the last page.")));
            }
        });
    }
}
