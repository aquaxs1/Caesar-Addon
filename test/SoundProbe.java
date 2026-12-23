package bftest;
import java.lang.reflect.*;
import java.util.*;
import static bftest.TitleProbe.*;
import static bftest.BaseProbe.*;
/** Test only: Sound Finder against a real (integrated) server: ranges, kinds, filters. */
public class SoundProbe {
    static void dump(String t) { on(() -> { try { Object m = module("Sound Finder"); List<?> l = (List<?>) get(m, "spots"); StringBuilder b = new StringBuilder();
        for (Object s : l) { Method su = s.getClass().getDeclaredMethod("summary"); su.setAccessible(true); b.append(" | ").append(get(s, "minX")).append(' ').append(get(s, "minY")).append(' ').append(get(s, "minZ")).append(" n=").append(get(s, "count")).append(" score=").append(get(s, "score")).append(' ').append(su.invoke(s)); }
        log(t + ": spots=" + l.size() + " all=" + get(m, "heardAll") + " below=" + get(m, "heardBelow") + b); Method c = m.getClass().getDeclaredMethod("reset"); c.setAccessible(true); c.invoke(m); } catch (Throwable e) { log("FAIL dump " + e); } }); sleep(200); }
    static void count(String t) { on(() -> { try { Object m = module("Sound Finder"); log(t + ": spots=" + ((List<?>) get(m, "spots")).size() + " chunks=" + ((Map<?, ?>) get(m, "flagged")).size()); } catch (Throwable e) { log("FAIL " + e); } }); sleep(100); }
    /** power a block, wait, unpower */
    static void pulse(int x, int y, int z) { cmd("setblock " + x + " " + y + " " + z + " redstone_block"); sleep(500); cmd("setblock " + x + " " + y + " " + z + " stone"); sleep(700); }
    static void run() {
        cmd("difficulty peaceful"); cmd("gamerule spawn_mobs false"); cmd("gamemode spectator Probe"); cmd("tp Probe 8 36 8 0 60"); sleep(5000);
        for (int y : new int[]{-60, -36, -23, -8}) cmd("fill 0 " + y + " 0 15 " + (y + 7) + " 15 stone");
        en("Sound Finder"); sleep(1500); dump("start");
        if (Boolean.getBoolean("probe.tp")) {
            cmd("tp Probe 8 6 8 0 60"); sleep(2500); dump("moved");
            String ch = "playsound minecraft:block.chest.open block @a ", nt = "playsound minecraft:block.note_block.harp record @a ";
            for (int i = 0; i < 4; i++) { cmd(nt + "8 -6 8"); sleep(300); } sleep(1200); count("before tp (expect 1 spot, 1 chunk)");
            cmd("tp Probe 20 6 30"); sleep(1500); count("after a 25 block step (expect 1, 1)");
            cmd(nt + "20 -6 30"); cmd("tp Probe 3000 6 3000"); sleep(150); count("right after tp (expect 0, 0)"); sleep(3000); count("3 s later (expect 0, 0)");
            cmd(nt + "3000 -6 3000"); sleep(500); count("new place (expect 1)"); dump("new place");
            cmd(ch + "3000 16 3000"); cmd(ch + "3000 -4 3000"); sleep(500); dump("only under 0 on (expect 1 at -4)");
            bool("Sound Finder", "onlyDeep", false); cmd(ch + "3000 16 3000"); cmd(ch + "3000 -4 3000"); sleep(500); dump("only under 0 off (expect 2)");
            num("Sound Finder", "maxY", 10); cmd(ch + "3000 16 3000"); cmd(ch + "3000 -4 3000"); sleep(500); dump("max y 10 (expect 1 at -4)");
            log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
        }
        if (Boolean.getBoolean("probe.look")) { cmd("setblock 8 -18 8 air"); cmd("setblock 8 -19 8 note_block"); cmd("setblock 4 -18 4 air"); cmd("setblock 4 -19 4 piston[facing=up]"); cmd("fill 0 -17 0 15 60 15 air"); cmd("tp Probe 18 -4 22 145 35"); sleep(2500); pulse(9, -19, 8); pulse(5, -19, 4); sleep(9500); pulse(9, -19, 8); sleep(10500); shot("snd2"); log("DONE"); sleep(300); Runtime.getRuntime().halt(0); }
        cmd("setblock 8 -18 8 air"); cmd("setblock 8 -19 8 note_block"); sleep(600); dump("place"); pulse(9, -19, 8); dump("note 55 below (expect note)");
        cmd("setblock 8 -32 8 air"); cmd("setblock 8 -33 8 note_block"); sleep(600); dump("place"); pulse(9, -33, 8); dump("note 69 below (expect none)");
        cmd("setblock 4 -19 4 piston[facing=up]"); cmd("setblock 4 -18 4 air"); sleep(500); dump("place"); pulse(5, -19, 4); dump("piston 55 below (expect redstone)");
        cmd("setblock 12 -19 12 dispenser[facing=up]{Items:[{Slot:0b,id:\"minecraft:stone\",count:3}]}"); sleep(500); dump("place"); pulse(13, -19, 12); dump("dispenser 55 below (expect redstone)");
        cmd("tp Probe 8 6 8 0 60"); sleep(2500); dump("moved");
        cmd("playsound minecraft:block.chest.open block @a 8 -6 8"); sleep(500); dump("chest sound 12 below (expect storage)");
        cmd("playsound minecraft:block.wooden_door.open block @a 8 -6 8"); sleep(400); cmd("playsound minecraft:entity.villager.ambient neutral @a 9 -6 8"); sleep(500); dump("door + villager (expect both)");
        cmd("playsound minecraft:entity.zombie.ambient hostile @a 8 -6 8"); cmd("playsound minecraft:block.sculk_sensor.clicking block @a 8 -6 8"); sleep(500); dump("zombie + sculk (expect none)");
        cmd("playsound minecraft:block.chest.open block @a 8 3 8"); cmd("playsound minecraft:block.chest.open block @a 8 14 8"); sleep(500); dump("near me / above Y 0 (expect none)");
        for (int i = 0; i < 6; i++) pulse(9, -19, 8);
        pulse(5, -19, 4); cmd("tp Probe 8 26 -14 0 45"); sleep(2500); pulse(9, -19, 8); pulse(5, -19, 4);
        on(() -> { try { Object m = module("Sound Finder"); for (String n : new String[]{"check", "print"}) { Method c = m.getClass().getDeclaredMethod(n); c.setAccessible(true); c.invoke(m); } log("chunks " + get(m, "flagged")); } catch (Throwable e) { log("FAIL " + e); } });
        en("Base Outline"); sleep(1500); shot("snd"); sleep(1500);
        on(() -> { try { Class<?> f = Class.forName("net.caesar.addon.advanced.modules.FindLog"); Field i = f.getDeclaredField("INSTANCE"); i.setAccessible(true); for (Object e : (List<?>) get(i.get(null), "entries")) log("find " + get(e, "modules") + " " + get(e, "pct") + "% " + get(e, "reasons")); } catch (Throwable e) { log("FAIL " + e); } });
        dump("end"); log("DONE"); sleep(300); Runtime.getRuntime().halt(0);
    }
}
