package net.caesar.addon.advanced.modules;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.ptr.IntByReference;
import java.util.ArrayList;
import java.util.List;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ModeSetting;

/**
 * Hide Stream (was Anti Screenshare): asks Windows to leave the game window out of screen capture, so recordings,
 * streams and screen sharing show nothing (or a black window) where the game is. It sets the window display affinity
 * of this process's own game window and nothing else; turning the module off puts the window back to normal.
 *
 * Windows 10 version 2004 or newer is needed for "Exclude" (the window is simply missing in the capture); "Black"
 * works on older builds. Other operating systems: the module reports that it cannot do anything.
 */
public final class HideStreamModule extends ClientModule {
    private static final int WDA_NONE = 0x0, WDA_MONITOR = 0x1, WDA_EXCLUDEFROMCAPTURE = 0x11;

    private interface User32Ex extends Library {
        boolean SetWindowDisplayAffinity(WinDef.HWND hWnd, int affinity);
    }

    private final ModeSetting style = this.addSetting("style", new ModeSetting("Capture Shows", "Exclude", "Exclude", "Black"));

    private final List<WinDef.HWND> changed = new ArrayList<>();

    public HideStreamModule() {
        super("hide-stream", "Hide Stream", "Keeps the game window out of screen capture, recordings and screen sharing.", ModuleCategory.CLIENT);
        this.style.onChange(() -> {
            if (this.isEnabled()) {
                this.apply();
            }
        });
    }

    @Override
    protected void onEnable() {
        this.apply();
    }

    @Override
    protected void onDisable() {
        this.reset();
    }

    private boolean windows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private void apply() {
        if (!this.windows()) {
            ModuleChat.send(this, "Hide Stream needs Windows.");
            this.requestDisable();
            return;
        }
        try {
            User32Ex ex = Native.load("user32", User32Ex.class);
            int affinity = this.style.is("Black") ? WDA_MONITOR : WDA_EXCLUDEFROMCAPTURE;
            List<WinDef.HWND> windows = ownWindows();
            this.reset();
            int ok = 0;
            for (WinDef.HWND w : windows) {
                if (ex.SetWindowDisplayAffinity(w, affinity)) {
                    this.changed.add(w);
                    ok++;
                }
            }
            if (ok == 0) {
                ModuleChat.send(this, "Windows refused to change the capture mode (needs Windows 10 2004+ for Exclude, try Black).");
                this.requestDisable();
            }
        } catch (Throwable t) {
            ModuleChat.send(this, "Hide Stream could not talk to Windows: " + t.getClass().getSimpleName());
            this.requestDisable();
        }
    }

    private void reset() {
        if (this.changed.isEmpty() || !this.windows()) {
            this.changed.clear();
            return;
        }
        try {
            User32Ex ex = Native.load("user32", User32Ex.class);
            for (WinDef.HWND w : this.changed) {
                ex.SetWindowDisplayAffinity(w, WDA_NONE);
            }
        } catch (Throwable ignored) {
            // the window is gone or user32 is not reachable: nothing left to put back
        }
        this.changed.clear();
    }

    /** Visible top-level windows of this process (the game window is the GLFW one). */
    private static List<WinDef.HWND> ownWindows() {
        int pid = Kernel32.INSTANCE.GetCurrentProcessId();
        List<WinDef.HWND> out = new ArrayList<>();
        User32.INSTANCE.EnumWindows((hwnd, data) -> {
            IntByReference owner = new IntByReference();
            User32.INSTANCE.GetWindowThreadProcessId(hwnd, owner);
            if (owner.getValue() == pid && User32.INSTANCE.IsWindowVisible(hwnd)) {
                char[] name = new char[64];
                User32.INSTANCE.GetClassName(hwnd, name, name.length);
                if (new String(name).trim().startsWith("GLFW")) {
                    out.add(hwnd);
                }
            }
            return true;
        }, null);
        return out;
    }
}
