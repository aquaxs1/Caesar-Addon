/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.gui.mainmenu.panels;

import imgui.ImDrawList;
import imgui.ImFont;
import java.util.List;
import net.caesar.client.gui.mainmenu.ForumWidgets;
import net.caesar.client.gui.mainmenu.MenuFrame;
import net.caesar.client.gui.render.RomanDraw;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
public final class CreditsPopup {
    private static final List<String> CREDITS = List.of("Anubis Client by 4ldenz", "jeff", "autism", "Meteor Client");
    private static final float ROW_H = 34.0f;
    private static final float DIVIDER_HALF = 56.0f;
    private static final float DIAMOND = 3.0f;
    private final ForumWidgets ui = new ForumWidgets();
    private final MenuFrame frame = new MenuFrame();
    private ForumWidgets.Dialog dialog;
    private long openedAt;

    public void open() {
        this.openedAt = System.nanoTime();
        this.dialog = new ForumWidgets.Dialog("Credits", "").content((float)CREDITS.size() * 34.0f, this::drawContent).cancel("Close");
    }

    public boolean isOpen() {
        return this.dialog != null && !this.dialog.isClosed();
    }

    public boolean keyPressed(int key) {
        if (!this.isOpen()) {
            return false;
        }
        if (key == 256) {
            this.dialog.dismiss();
        }
        return true;
    }

    public void render(ImDrawList dl, float width, float height, float scale, float dt, float mouseX, float mouseY, boolean clicked) {
        if (!this.isOpen()) {
            return;
        }
        float time = (float)(System.nanoTime() - this.openedAt) / 1.0E9f;
        this.frame.begin(dl, dl, width, height, scale, time, dt, mouseX, mouseY, clicked);
        this.ui.begin(this.frame);
        this.ui.dialog(this.dialog);
    }

    private void drawContent(ForumWidgets ui, ForumWidgets.Dialog dialog, float x, float y, float w, float h) {
        MenuFrame f = ui.frame();
        ImDrawList dl = f.bg();
        float s = f.scale();
        float a = ui.alpha();
        ImFont font = f.menuFont();
        float rowH = 34.0f * s;
        float cx = x + w * 0.5f;
        for (int i = 0; i < CREDITS.size(); ++i) {
            String name = CREDITS.get(i);
            float top = y + (float)i * rowH;
            f.text(dl, font, cx - f.textWidth(font, name) * 0.5f, top + (rowH - f.textHeight(font)) * 0.5f, -996488, a, name);
            if (i >= CREDITS.size() - 1) continue;
            CreditsPopup.divider(dl, cx, top + rowH, s, a);
        }
    }

    private static void divider(ImDrawList dl, float cx, float cy, float s, float a) {
        float half = 56.0f * s;
        float d = 3.0f * s;
        float gap = d * 2.0f;
        float th = Math.max(1.0f, s);
        int line = RomanDraw.col(-3653558, 0.4f * a);
        dl.addLine(cx - half, cy, cx - gap, cy, line, th);
        dl.addLine(cx + gap, cy, cx + half, cy, line, th);
        dl.addQuadFilled(cx, cy - d, cx + d, cy, cx, cy + d, cx - d, cy, RomanDraw.col(-3653558, 0.75f * a));
    }
}
