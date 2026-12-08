package net.caesar.addon.advanced.modules;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.class_11473;
import net.minecraft.class_11908;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_310;
import net.minecraft.class_339;
import net.minecraft.class_364;
import net.minecraft.class_4069;
import net.minecraft.class_4264;
import net.minecraft.class_437;
import net.minecraft.class_465;
import net.minecraft.class_746;
import net.minecraft.class_7923;
import net.minecraft.class_9290;
import net.minecraft.class_9334;

/** Reading and clicking server menus (chest menus and dialogs). Every method runs on the game thread. */
final class Menus {
    private Menus() {
    }

    static class_310 mc() {
        return class_310.method_1551();
    }

    static class_746 player() {
        return mc().field_1724;
    }

    /** A chest-like server menu is open (not the player's own inventory). */
    static boolean containerOpen() {
        class_310 mc = mc();
        class_746 p = mc.field_1724;
        return p != null && p.field_7512 != p.field_7498 && (mc.field_1755 instanceof class_465<?> || HiddenMenus.open());
    }

    static boolean dialogOpen() {
        return mc().field_1755 instanceof class_11473;
    }

    /** Title of whatever screen is open, small caps and colours removed, lower case. */
    static String title() {
        if (HiddenMenus.open() && HiddenMenus.title() != null) {
            return AhText.normalize(HiddenMenus.title().getString());
        }
        class_437 screen = mc().field_1755;
        return screen == null ? "" : AhText.normalize(screen.method_25440().getString());
    }

    static int syncId() {
        class_746 p = player();
        return p == null ? -1 : p.field_7512.field_7763;
    }

    /** The menu's own slots (not the player inventory part), in order. */
    static List<class_1735> slots() {
        List<class_1735> out = new ArrayList<>();
        class_746 p = player();
        if (p == null || p.field_7512 == p.field_7498) {
            return out;
        }
        for (class_1735 slot : p.field_7512.field_7761) {
            if (!(slot.field_7871 instanceof class_1661)) {
                out.add(slot);
            }
        }
        return out;
    }

    static List<class_1799> stacks() {
        List<class_1799> out = new ArrayList<>();
        for (class_1735 slot : slots()) {
            out.add(slot.method_7677());
        }
        return out;
    }

    /** Clicks the menu slot with this index (as in {@link #stacks()}). */
    static boolean click(int index, int button, class_1713 type) {
        class_310 mc = mc();
        class_746 p = mc.field_1724;
        List<class_1735> slots = slots();
        if (p == null || mc.field_1761 == null || index < 0 || index >= slots.size()) {
            return false;
        }
        class_1703 handler = p.field_7512;
        mc.field_1761.method_2906(handler.field_7763, slots.get(index).field_7874, button, type, p);
        return true;
    }

    /** Changes whenever the menu, its title or its items change. */
    static String fingerprint() {
        StringBuilder sb = new StringBuilder();
        sb.append(syncId()).append('|').append(title()).append('|');
        List<class_1799> stacks = stacks();
        for (int i = 0; i < stacks.size(); i++) {
            class_1799 s = stacks.get(i);
            if (!s.method_7960()) {
                sb.append(i).append(':').append(id(s)).append('x').append(s.method_7947()).append(':').append(s.method_7964().getString().hashCode()).append(';');
            }
        }
        return sb.toString();
    }

    /** Closes a chest menu or a dialog. */
    static void closeScreen() {
        class_310 mc = mc();
        class_746 p = mc.field_1724;
        if (HiddenMenus.open()) {
            HiddenMenus.drop(p);
        } else if (p != null && p.field_7512 != p.field_7498) {
            p.method_7346();
        } else if (mc.field_1755 instanceof class_11473 dialog) {
            dialog.method_25419();
        }
    }

    static String id(class_1799 stack) {
        return class_7923.field_41178.method_10221(stack.method_7909()).toString();
    }

    static String name(class_1799 stack) {
        return AhText.normalize(stack.method_7964().getString());
    }

    static boolean isPane(class_1799 stack) {
        return !stack.method_7960() && id(stack).endsWith("glass_pane");
    }

    /** First slot at or after "from" whose name contains the word or whose item id ends with the path, or -1. */
    static int button(List<class_1799> stacks, int from, String word, String itemPath) {
        for (int i = Math.max(0, from); i < stacks.size(); i++) {
            class_1799 s = stacks.get(i);
            if (!s.method_7960() && word != null && name(s).contains(word)) {
                return i;
            }
        }
        if (itemPath != null) {
            for (int i = Math.max(0, from); i < stacks.size(); i++) {
                class_1799 s = stacks.get(i);
                if (!s.method_7960() && id(s).endsWith(":" + itemPath)) {
                    return i;
                }
            }
        }
        return -1;
    }

    /** Lore lines as text. */
    static List<class_2561> loreLines(class_1799 stack) {
        class_9290 lore = stack.method_58694(class_9334.field_49632);
        return lore == null ? List.of() : lore.comp_2400();
    }

    /** RGB of the first coloured, non-blank part of a text line, or -1. */
    static int color(class_2561 line) {
        Optional<Integer> rgb = line.method_27658((style, text) -> {
            if (!text.isBlank() && style.method_10973() != null) {
                return Optional.of(style.method_10973().method_27716());
            }
            return Optional.empty();
        }, class_2583.field_24360);
        return rgb.orElse(-1);
    }

    /**
     * Presses the first enabled button on the open screen whose label matches one of the words (exact match first,
     * then "contains"). Works for server dialogs and for any vanilla screen with buttons.
     */
    static boolean pressButton(String... words) {
        class_437 screen = mc().field_1755;
        if (screen == null) {
            return false;
        }
        List<class_4264> buttons = new ArrayList<>();
        ArrayDeque<class_364> todo = new ArrayDeque<>(screen.method_25396());
        int guard = 0;
        while (!todo.isEmpty() && guard++ < 512) {
            class_364 e = todo.poll();
            if (e instanceof class_4264 b && ((class_339) b).field_22763 && ((class_339) b).field_22764) {
                buttons.add(b);
            }
            if (e instanceof class_4069 parent && e != screen) {
                todo.addAll(parent.method_25396());
            }
        }
        for (int pass = 0; pass < 2; pass++) {
            for (String word : words) {
                String want = AhText.key(word);
                for (class_4264 b : buttons) {
                    String label = AhText.key(((class_339) b).method_25369().getString());
                    if (pass == 0 ? label.equals(want) : !label.isEmpty() && label.contains(want)) {
                        b.method_25306(new class_11908(257, 0, 0));
                        return true;
                    }
                }
            }
        }
        return false;
    }

    static void command(String command) {
        class_746 p = player();
        if (p != null) {
            String c = command.trim();
            p.field_3944.method_45730(c.startsWith("/") ? c.substring(1) : c);
        }
    }

    /** Empty slots in the main inventory and hotbar. */
    static int freeSlots() {
        class_746 p = player();
        if (p == null) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < 36; i++) {
            if (p.method_31548().method_5438(i).method_7960()) {
                n++;
            }
        }
        return n;
    }
}
