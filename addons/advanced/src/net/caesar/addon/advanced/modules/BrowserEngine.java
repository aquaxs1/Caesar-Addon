package net.caesar.addon.advanced.modules;

import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.nio.ByteBuffer;
import net.dimaskama.mcef.impl.MCEFBrowserImpl;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import org.cef.CefClient;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefRequestContext;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.system.MemoryUtil;

/**
 * One Chromium page of the browser. Chromium paints on its own thread into memory; only the part of the picture that
 * changed is copied, and it goes to the graphics card when the page is shown. Also draws what MCEF leaves out: the open
 * list of a page's drop-down field.
 */
final class BrowserEngine extends MCEFBrowserImpl {
    /** A picture on its way from Chromium to the graphics card. */
    private static final class Sheet {
        private ByteBuffer pixels;
        private int w, h, x1, y1, x2, y2, texture, tw, th;

        /** Chromium's thread: takes over the changed parts. */
        synchronized void take(Rectangle[] parts, ByteBuffer from, int w, int h) {
            boolean all = this.pixels == null || w != this.w || h != this.h;
            if (all) {
                if (this.pixels != null) {
                    MemoryUtil.memFree(this.pixels);
                }
                this.pixels = MemoryUtil.memAlloc(w * h * 4);
                this.w = w;
                this.h = h;
                this.x1 = this.y1 = 0;
                this.x2 = w;
                this.y2 = h;
                MemoryUtil.memCopy(MemoryUtil.memAddress(from, 0), MemoryUtil.memAddress(this.pixels), (long) w * h * 4);
                return;
            }
            long src = MemoryUtil.memAddress(from, 0), dst = MemoryUtil.memAddress(this.pixels);
            for (Rectangle r : parts) {
                int l = Math.max(0, r.x), t = Math.max(0, r.y), right = Math.min(w, r.x + r.width), bottom = Math.min(h, r.y + r.height);
                if (right <= l || bottom <= t) {
                    continue;
                }
                for (int y = t; y < bottom; y++) {
                    long at = ((long) y * w + l) * 4;
                    MemoryUtil.memCopy(src + at, dst + at, (right - l) * 4L);
                }
                boolean none = this.x2 <= this.x1;
                this.x1 = none ? l : Math.min(this.x1, l);
                this.y1 = none ? t : Math.min(this.y1, t);
                this.x2 = none ? right : Math.max(this.x2, right);
                this.y2 = none ? bottom : Math.max(this.y2, bottom);
            }
        }

        /** Render thread: the texture with the newest picture, 0 before the first one. */
        synchronized int texture() {
            if (this.pixels == null) {
                return 0;
            }
            if (this.x2 > this.x1) {
                GlKeep.upload(() -> {
                    boolean fresh = this.texture == 0 || this.tw != this.w || this.th != this.h;
                    if (this.texture == 0) {
                        this.texture = GL11.glGenTextures();
                    }
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.texture);
                    if (fresh) {
                        Glass.filter(GL11.GL_LINEAR);
                        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, this.w, this.h, 0, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, this.pixels);
                        this.tw = this.w;
                        this.th = this.h;
                    } else {
                        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, this.w);
                        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, this.x1);
                        GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, this.y1);
                        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, this.x1, this.y1, this.x2 - this.x1, this.y2 - this.y1, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, this.pixels);
                    }
                });
                this.x1 = this.y1 = this.x2 = this.y2 = 0;
            }
            return this.texture;
        }

        synchronized void free() {
            if (this.texture != 0) {
                GL11.glDeleteTextures(this.texture);
                this.texture = 0;
            }
            if (this.pixels != null) {
                MemoryUtil.memFree(this.pixels);
                this.pixels = null;
            }
        }
    }

    final BrowserPage page;
    private final Sheet sheet = new Sheet(), listSheet = new Sheet();
    private volatile Rectangle list;
    private volatile boolean listOpen, closed;
    private volatile boolean born, focus;
    private int width = 1, height = 1, held;

    BrowserEngine(CefClient client, String url, BrowserPage page, CefRequestContext context) {
        super(client, url, false, context, null);
        this.page = page;
        this.setCloseAllowed();
    }

    /** Chromium has made the page (its thread). */
    void born() {
        this.born = true;
        this.setWindowlessFrameRate(60);
    }

    boolean ready() {
        return this.born && !this.closed;
    }

    /**
     * Only a change goes to Chromium. It answers "has the focus now", on which its Java side sets the focus again, which
     * is answered again, until the stack is full.
     */
    @Override
    public void setFocus(boolean on) {
        if (this.ready() && on != this.focus) {
            this.focus = on;
            super.setFocus(on);
        }
    }

    /** A new page starts without the focus its tab has. */
    void refocus() {
        if (this.ready() && this.focus) {
            super.setFocus(true);
        }
    }

    // ---- picture ----

    @Override
    public void onPaint(CefBrowser browser, boolean popup, Rectangle[] parts, ByteBuffer buffer, int w, int h) {
        if (!this.closed && w > 0 && h > 0) {
            (popup ? this.listSheet : this.sheet).take(parts, buffer, w, h);
        }
    }

    @Override
    public void onPopupShow(CefBrowser browser, boolean show) {
        this.listOpen = show;
        if (!show) {
            this.list = null;
        }
    }

    @Override
    public void onPopupSize(CefBrowser browser, Rectangle size) {
        this.list = new Rectangle(size);
    }

    int picture() {
        return this.closed ? 0 : this.sheet.texture();
    }

    /** Size of the last picture. */
    int pictureW() {
        return this.sheet.w;
    }

    int pictureH() {
        return this.sheet.h;
    }

    /** Where the open list of a drop-down field lies on the page, or null. */
    Rectangle list() {
        return this.listOpen ? this.list : null;
    }

    int listPicture() {
        return this.closed ? 0 : this.listSheet.texture();
    }

    void size(int w, int h) {
        if (w != this.width || h != this.height) {
            this.width = w;
            this.height = h;
            this.resize(w, h);
        }
    }

    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;
            super.close();
            this.sheet.free();
            this.listSheet.free();
        }
    }

    // ---- mouse ----

    private static int mask(int button) {
        return button == 1 ? InputEvent.BUTTON3_DOWN_MASK : button == 2 ? InputEvent.BUTTON2_DOWN_MASK : InputEvent.BUTTON1_DOWN_MASK;
    }

    private static int keys(int mods) {
        return ((mods & GLFW.GLFW_MOD_SHIFT) != 0 ? InputEvent.SHIFT_DOWN_MASK : 0) | ((mods & GLFW.GLFW_MOD_CONTROL) != 0 ? InputEvent.CTRL_DOWN_MASK : 0)
            | ((mods & GLFW.GLFW_MOD_ALT) != 0 ? InputEvent.ALT_DOWN_MASK : 0) | ((mods & GLFW.GLFW_MOD_SUPER) != 0 ? InputEvent.META_DOWN_MASK : 0);
    }

    private void mouse(int id, int x, int y, int button, int clicks, int mods) {
        // Chromium selects text and moves sliders only while the event says which button is held
        int held = 0;
        for (int b = 0; b < 3; b++) {
            held |= (this.held & 1 << b) != 0 ? mask(b) : 0;
        }
        this.sendMouseEvent(new MouseEvent(this.component, id, System.currentTimeMillis(), keys(mods) | held, x, y, clicks, false,
            button < 0 ? MouseEvent.NOBUTTON : button == 1 ? MouseEvent.BUTTON3 : button == 2 ? MouseEvent.BUTTON2 : MouseEvent.BUTTON1));
    }

    void press(int x, int y, int button, int clicks, int mods) {
        if (button >= 0 && button <= 2 && this.ready()) {
            this.held |= 1 << button;
            this.mouse(MouseEvent.MOUSE_PRESSED, x, y, button, clicks, mods);
        }
    }

    boolean holding() {
        return this.held != 0;
    }

    void release(int x, int y, int button, int mods) {
        if (button >= 0 && button <= 2 && (this.held & 1 << button) != 0) {
            this.held &= ~(1 << button);
            if (this.ready()) {
                this.mouse(MouseEvent.MOUSE_RELEASED, x, y, button, 1, mods);
            }
        }
    }

    void move(int x, int y) {
        if (this.ready()) {
            int first = (this.held & 1) != 0 ? 0 : (this.held & 2) != 0 ? 1 : (this.held & 4) != 0 ? 2 : -1;
            this.mouse(first < 0 ? MouseEvent.MOUSE_MOVED : MouseEvent.MOUSE_DRAGGED, x, y, first, 0, 0);
        }
    }

    void leave() {
        if (this.ready()) {
            this.mouse(MouseEvent.MOUSE_EXITED, -1, -1, -1, 0, 0);
        }
    }

    void wheel(int x, int y, double across, double down, int mods) {
        if (!this.ready()) {
            return;
        }
        // Chromium scrolls sideways when Shift is down
        for (int i = 0; i < 2; i++) {
            double d = i == 0 ? down : across;
            int amount = (int) Math.round(Math.abs(d) * 100);
            if (amount > 0) {
                this.sendMouseWheelEvent(new MouseWheelEvent(this.component, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(),
                    keys(mods) | (i == 1 ? InputEvent.SHIFT_DOWN_MASK : 0), x, y, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, amount, d > 0 ? 1 : -1));
            }
        }
    }

    // ---- keys ----

    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win");

    void key(class_11908 e, boolean down) {
        if (!this.ready()) {
            return;
        }
        int key = e.comp_4795();
        if (WINDOWS) {
            if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_DECIMAL) {
                return; // the digit comes as a letter; as a key it would be an arrow
            }
            KeyEvent k = new KeyEvent(this.component, down ? KeyEvent.KEY_PRESSED : KeyEvent.KEY_RELEASED, System.currentTimeMillis(), keys(e.comp_4797()), 0, (char) 0);
            if (ScanCode.put(k, e.comp_4796() & 0xFF)) {
                this.sendKeyEvent(k);
            }
        } else if (down) {
            this.onKeyPressed(e);
        } else {
            this.onKeyReleased(e);
        }
        if (down && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            // fields and forms act on the letter of the key, and the game gets none for Enter
            this.sendKeyEvent(new KeyEvent(this.component, KeyEvent.KEY_TYPED, System.currentTimeMillis(), keys(e.comp_4797()), KeyEvent.VK_UNDEFINED, '\r'));
        }
    }

    /**
     * On Windows Chromium's Java side asks a key event for its scan code, a field only the system's own events have
     * filled in; without it Backspace, Enter and the arrows do nothing.
     */
    private static final class ScanCode {
        private static final sun.misc.Unsafe UNSAFE;
        private static final long AT;

        static {
            sun.misc.Unsafe unsafe = null;
            long at = -1;
            try {
                java.lang.reflect.Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
                f.setAccessible(true);
                unsafe = (sun.misc.Unsafe) f.get(null);
                at = unsafe.objectFieldOffset(KeyEvent.class.getDeclaredField("scancode"));
            } catch (Throwable t) {
                System.err.println("[Caesar] Special keys will not work in the browser: " + t);
            }
            UNSAFE = unsafe;
            AT = at;
        }

        static boolean put(KeyEvent e, int code) {
            if (AT < 0 || code == 0) {
                return false;
            }
            UNSAFE.putLong(e, AT, code);
            return true;
        }
    }

    /** Letters go without Ctrl and Alt: with AltGr (@, €, {, ...) Windows reports both, and the page would drop the letter. */
    void letter(class_11905 e) {
        if (this.ready()) {
            for (char c : Character.toChars(e.comp_4793())) {
                this.onCharTyped(new class_11905(c, 0));
            }
        }
    }
}
