package net.caesar.addon.advanced.modules;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Adds every item the Select Items window shows on the left to its list (read by reflection: the window is the client's). */
public final class ItemPickerAll {
    private ItemPickerAll() {
    }

    public static void add(Object editor) {
        try {
            Object list = get(editor, "listTarget");
            Object[] available = (Object[]) get(editor, "available");
            int count = (Integer) get(editor, "availableCount");
            if (list == null || available == null) {
                return;
            }
            Method addValue = list.getClass().getMethod("addValue", String.class);
            Field stored = null;
            for (int i = 0; i < count && i < available.length; i++) {
                Object info = available[i];
                if (info == null) {
                    continue;
                }
                if (stored == null) {
                    stored = info.getClass().getDeclaredField("stored");
                    stored.setAccessible(true);
                }
                if (!(Boolean) addValue.invoke(list, (String) stored.get(info))) {
                    break;
                }
            }
        } catch (Throwable ignored) {
            // another client version: the chip just does nothing
        }
    }

    private static Object get(Object o, String name) throws ReflectiveOperationException {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }
}
