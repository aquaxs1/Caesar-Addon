package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiMouseCursor;
import imgui.flag.ImGuiWindowFlags;
import imgui.type.ImString;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.class_2558;
import net.minecraft.class_310;

/** The game's chat beside the page: read it with its colours, open links as tabs, copy a line, write and run commands. */
final class BrowserChat {
    private static final Pattern LINK = Pattern.compile("(?i)https?://[^\\s\"<>]+|(?:www\\.|discord\\.gg/)[^\\s\"<>]+");

    /** A word at its place; link = address it opens, click = other action of the message, both null = plain. */
    private record Word(String text, int argb, float x, int row, String link, class_2558 click) {
    }

    /** A chat line broken into rows for one width. */
    private record Laid(List<Word> words, int rows, String plain) {
    }

    private static final Map<List<BrowserModule.ChatSeg>, Laid> LAID = new IdentityHashMap<>();
    private static final ImString INPUT = new ImString(256);
    private static float laidWidth;
    private static boolean grab;
    private static float at, seen;
    private static boolean pinned = true;

    private BrowserChat() {
    }

    static void draw(BrowserScreen s, float x, float y, float w, float h, float z, float a) {
        if (BrowserUi.begin("##web_chat", x, y, w, h, 22 * z, a)) {
            ImDrawList dl = ImGui.getWindowDrawList();
            float pad = 14 * z, em = 13 * z, line = 17.5f * z, head = 40 * z, foot = 52 * z;
            ModuleIcons.draw(dl, "chat", x + pad + 7 * z, y + head / 2 + z, 7 * z, BrowserUi.white(0.85f * a), 1.5f * z);
            BrowserUi.text(dl, "Chat", true, x + pad + 22 * z, y + head / 2 + z, 14.6f * z, BrowserUi.white(a));
            BrowserUi.text(dl, "Right-click copies", false, x + w - pad - SoftUi.width("Right-click copies", false, 11.4f * z), y + head / 2 + z, 11.4f * z, BrowserUi.white(0.36f * a));
            ImGui.setCursorScreenPos(x + pad, y + head);
            if (ImGui.beginChild("##web_chatlog", w - pad * 2, h - head - foot, false, ImGuiWindowFlags.NoBackground | ImGuiWindowFlags.NoScrollbar | ImGuiWindowFlags.NoScrollWithMouse)) {
                lines(s, w - pad * 2, h - head - foot, em, line, z, a);
            }
            ImGui.endChild();
            input(dl, x + 8 * z, y + h - foot + 8 * z, w - 16 * z, foot - 16 * z, z, a);
        }
        BrowserUi.end();
    }

    private static void lines(BrowserScreen s, float w, float h, float em, float line, float z, float a) {
        List<List<BrowserModule.ChatSeg>> all = BrowserModule.chatLines();
        if (laidWidth != w) {
            laidWidth = w;
            LAID.clear();
        }
        float gap = 4 * z, total = 0;
        for (List<BrowserModule.ChatSeg> l : all) {
            total += LAID.computeIfAbsent(l, k -> lay(k, w, em)).rows * line + gap;
        }
        if (LAID.size() > all.size() + 60) {
            Map<List<BrowserModule.ChatSeg>, Laid> keep = new IdentityHashMap<>();
            for (List<BrowserModule.ChatSeg> l : all) {
                keep.put(l, LAID.get(l));
            }
            LAID.keySet().retainAll(keep.keySet());
        }
        // measured from the newest line at the bottom; new lines slide in, unless someone is reading further up
        float most = Math.max(0, total - h);
        boolean over = ImGui.isWindowHovered();
        if (over && ImGui.getIO().getMouseWheel() != 0) {
            at = Math.max(0, Math.min(most, at + ImGui.getIO().getMouseWheel() * 70 * z));
            pinned = at < 2;
        }
        if (seen > 0 && total > seen && !pinned) {
            at = Math.min(most, at + total - seen);
        }
        seen = total;
        at = Math.min(at, most);
        float slide = Spring.to("web.chatAt", at, 0.26f, 1), base = Spring.to("web.chatEnd", total, 0.3f, 1);
        ImDrawList dl = ImGui.getWindowDrawList();
        float wx = ImGui.getWindowPosX(), bottom = ImGui.getWindowPosY() + h - 2 * z + slide + (total - Math.max(total - 200 * z, base)), mx = ImGui.getIO().getMousePosX(), my = ImGui.getIO().getMousePosY();
        for (int i = all.size() - 1; i >= 0; i--) {
            Laid l = LAID.get(all.get(i));
            float tall = l.rows * line + gap, top = bottom - tall;
            if (top < ImGui.getWindowPosY() + h && bottom > ImGui.getWindowPosY()) {
                boolean here = over && my >= top && my < bottom;
                float hv = here ? 1 : 0;
                if (hv > 0) {
                    SoftUi.rect(dl, wx - 6 * z, top - gap / 2, w + 12 * z, tall, 7 * z, SoftUi.fade(0x14FFFFFF, a));
                    if (ImGui.isMouseClicked(1)) {
                        class_310.method_1551().field_1774.method_1455(l.plain);
                        BrowserPanels.say("Line copied", null, null);
                        SoftUi.click();
                    }
                }
                for (Word word : l.words) {
                    float ty = top + word.row * line + line / 2, tx = wx + word.x, tw = SoftUi.width(word.text, false, em);
                    boolean link = word.link != null, hot = (link || word.click != null) && here && my >= ty - line / 2 && my < ty + line / 2 && mx >= tx && mx < tx + tw;
                    int col = link ? GuiStyles.lerp(SoftUi.accent(), 0xFFFFFFFF, hot ? 0.7f : 0.45f) : hot ? GuiStyles.lerp(word.argb, 0xFFFFFFFF, 0.5f) : word.argb;
                    // a faint shadow keeps dark chat colours readable on the glass
                    BrowserUi.text(dl, word.text, false, tx + 0.8f * z, ty + 0.8f * z, em, SoftUi.fade(0x70000000, a));
                    BrowserUi.text(dl, word.text, false, tx, ty, em, SoftUi.fade(col, a));
                    if (link || hot) {
                        dl.addLine(tx, ty + em * 0.55f, tx + tw, ty + em * 0.55f, SoftUi.abgr(SoftUi.fade(col, 0.6f * a)), Math.max(1, z));
                    }
                    if (hot) {
                        ImGui.setMouseCursor(ImGuiMouseCursor.Hand);
                        if (ImGui.isMouseClicked(0)) {
                            press(s, word);
                        }
                    }
                }
            }
            bottom = top;
        }
        if (all.isEmpty()) {
            BrowserUi.centered(dl, "No messages yet", false, wx + w / 2, ImGui.getWindowPosY() + h / 2, em, BrowserUi.white(0.45f * a));
        }
    }

    /** What a click does in the game's chat too, but commands wait in the text field for Enter instead of running at once. */
    private static void press(BrowserScreen s, Word word) {
        if (word.link != null) {
            s.openTab(word.link, true);
        } else if (word.click instanceof class_2558.class_10610 suggest) {
            write(suggest.comp_3507());
        } else if (word.click instanceof class_2558.class_10609 run) {
            String command = run.comp_3506();
            write(command.startsWith("/") ? command : "/" + command);
        } else if (word.click instanceof class_2558.class_10606 copy) {
            class_310.method_1551().field_1774.method_1455(copy.comp_3503());
            BrowserPanels.say("Copied", null, null);
        }
        SoftUi.click();
    }

    private static void write(String text) {
        INPUT.set(text);
        writing = 6;
    }

    private static Laid lay(List<BrowserModule.ChatSeg> line, float w, float em) {
        List<Word> out = new ArrayList<>();
        StringBuilder plain = new StringBuilder();
        float x = 0;
        int row = 0;
        for (BrowserModule.ChatSeg seg : line) {
            plain.append(seg.text());
            int argb = seg.rgb() < 0 ? 0xFFF2F0F0 : 0xFF000000 | seg.rgb();
            class_2558 click = seg.click();
            String target = click instanceof class_2558.class_10608 open && BrowserStore.allowed(open.comp_3505().toString()) ? open.comp_3505().toString() : null;
            if (!(click instanceof class_2558.class_10610 || click instanceof class_2558.class_10609 || click instanceof class_2558.class_10606)) {
                click = null;
            }
            for (String part : SoftUi.clean(seg.text()).split("(?<= )")) {
                String word = part;
                while (!word.isEmpty()) {
                    float tw = SoftUi.width(word, false, em), tight = SoftUi.width(word.stripTrailing(), false, em);
                    if (x + tight > w && x > 0) {
                        x = 0;
                        row++;
                    }
                    String rest = "";
                    if (tight > w) { // longer than a whole row
                        int n = Math.max(1, (int) (word.length() * w / tw) - 1);
                        rest = word.substring(n);
                        word = word.substring(0, n);
                        tw = SoftUi.width(word, false, em);
                    }
                    java.util.regex.Matcher m = LINK.matcher(part);
                    String url = target != null ? target : m.find() ? m.group().replaceAll("[.,;:!?)]+$", "") : null;
                    out.add(new Word(word, argb, x, row, url == null ? null : BrowserStore.allowed(url) ? url : "https://" + url, click));
                    x += tw;
                    word = rest;
                }
            }
        }
        return new Laid(out, row + 1, plain.toString());
    }

    private static void input(ImDrawList dl, float x, float y, float w, float h, float z, float a) {
        float em = 13.4f * z, lit = Spring.to("web.chatIn", grab, 0.3f, 1);
        Glass.tile(dl, x, y, w, h, h / 2).tint(0x22FFFFFF, 0x16FFFFFF).edge(GuiStyles.lerp(0x2AFFFFFF, SoftUi.accent(), Math.max(0, Math.min(1, lit)) * 0.6f)).mouse(0.4f).alpha(a).draw();
        if (writing > 0) {
            writing--;
            again |= writing == 4; // not in the frame of the click, that still belongs to the messages
        }
        boolean enter = BrowserUi.input("##web_chatin", "Message or /command", INPUT, x + 15 * z, y, w - 28 * z, h, em, a, again);
        again = false;
        grab = ImGui.isItemActive();
        if (writing == 1) { // the field marks everything when it gets the keyboard: typing goes on behind the text
            ImGui.getIO().addKeyEvent(ImGuiKey.End, true);
            ImGui.getIO().addKeyEvent(ImGuiKey.End, false);
        }
        if (enter) {
            send(INPUT.get());
            INPUT.set("");
            again = true;
            at = 0;
            pinned = true;
        }
    }

    private static boolean again;
    private static int writing; // frames until a command from a message is ready in the field

    private static void send(String text) {
        text = text.trim();
        class_310 mc = class_310.method_1551();
        if (text.isEmpty() || mc.field_1724 == null) {
            return;
        }
        if (text.startsWith("/")) {
            allowTypedPay(text);
            mc.field_1724.field_3944.method_45730(text.substring(1));
        } else {
            mc.field_1724.field_3944.method_45729(text);
        }
    }

    // The client's PayGuard blocks /pay that was not typed by the player.
    // This input field is typed by the player, so register it like the chat screen does.
    private static void allowTypedPay(String text) {
        try {
            Class.forName("net.anubis.client.security.PayGuard").getMethod("allowTyped", String.class).invoke(null, text);
        } catch (Throwable ignored) {
            // other build
        }
    }
}
