package PKG;

/**
 * Filters what the ClickGUI keybind listener captured: Backspace/Delete clear the bind like Esc,
 * and the left mouse button (plus the right one on Android, where a tap is a click) is ignored,
 * so tapping the bind chip again removes the bind instead of binding "Mouse 1".
 */
public final class KeyScan {
    private static Boolean android;

    private KeyScan() {
    }

    public static int filter(int key) {
        if (key == 259 || key == 261) {
            return 256;
        }
        if (key == 1000 || key == 1001 && isAndroid()) {
            return -1;
        }
        return key;
    }

    private static boolean isAndroid() {
        if (android == null) {
            boolean a = false;
            try {
                a = (Boolean) Class.forName("imgui.glfw.CaesarKeys").getMethod("isAndroid").invoke(null);
            } catch (Throwable ignored) {
            }
            android = a;
        }
        return android;
    }
}
