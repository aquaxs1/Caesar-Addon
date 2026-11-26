package bftest;

/** Test only: Base Finder must flag a chunk from sounds below Y 0 while the player stands on the surface. */
public class SndProbe extends ScProbe {
    @Override public void onInitializeClient() { Thread t = new Thread(SndProbe::run); t.setDaemon(true); t.start(); }
    static void run() {
        sleep(Long.getLong("probe.delay", 15000));
        on(() -> { try { Class.forName("net.minecraft.class_525").getMethod("method_31130", net.minecraft.class_310.class, Runnable.class).invoke(null, mc(), (Runnable) () -> {}); } catch (Throwable e) { log("FAIL w1 " + e); } });
        sleep(8000);
        on(() -> { try { java.lang.reflect.Method m = net.minecraft.class_525.class.getDeclaredMethod("method_2736"); m.setAccessible(true); m.invoke(mc().field_1755); } catch (Throwable e) { log("FAIL w2 " + e); } });
        for (int i = 0; i < 180 && mc().field_1724 == null; i++) sleep(1000);
        sleep(6000);
        enable("Base Finder");
        sleep(4000);
        on(() -> log("player y " + mc().field_1724.method_23318()));
        String[] s = {"block.chest.open", "block.furnace.fire_crackle", "block.chest.close", "block.deepslate.break", "block.barrel.open", "block.wooden_door.open", "entity.item.pickup", "block.anvil.use", "block.chest.open", "block.stone.place"};
        for (int i = 0; i < s.length; i++) {
            cmd("execute at @p run playsound minecraft:" + s[i] + " block @a ~40 -30 ~5 4 1 0");
            sleep(1500);
        }
        sleep(3000);
        chat(); sleep(800);
        log("DONE");
    }
}
