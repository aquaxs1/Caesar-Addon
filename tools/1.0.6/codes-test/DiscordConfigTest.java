import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.lang.reflect.*;
import java.nio.file.*;
import net.caesar.client.discord.DiscordPresenceConfig;

public class DiscordConfigTest {
    static int fail;
    static DiscordPresenceConfig from(String json) throws Exception {
        Method m = DiscordPresenceConfig.class.getDeclaredMethod("from", JsonObject.class, Path.class);
        m.setAccessible(true);
        return (DiscordPresenceConfig) m.invoke(null, JsonParser.parseString(json).getAsJsonObject(), Path.of("config/caesar/discord.json"));
    }
    static void check(boolean ok, String what) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fail++; }
    public static void main(String[] a) throws Exception {
        DiscordPresenceConfig c = from("{}");
        check(c.applicationId.equals("1553391775840866314") && c.fallbackApplication && !c.hasButton() && c.largeImage.equals("logo") && c.largeText.equals("Caesar Client"), "empty file -> Anubis app fallback, no button");
        c = from("{\"applicationId\":\"1428000000000000001\",\"inviteUrl\":\"https://discord.gg/caesar\"}");
        check(c.applicationId.equals("1428000000000000001") && !c.fallbackApplication && c.hasButton() && c.inviteUrl.equals("https://discord.gg/caesar"), "own app id + invite -> used, button shown");
        c = from("{\"applicationId\":\"Caesar Client\",\"inviteUrl\":\"discord.gg/x\"}");
        check(c.fallbackApplication && !c.hasButton(), "app name instead of id + url without https -> fallback, no button");
        c = from("{\"applicationId\":\" 1428000000000000001 \",\"largeImage\":\"\",\"buttonLabel\":\"Join the Senate of Caesar Client Discord\"}");
        check(c.applicationId.equals("1428000000000000001") && c.largeImage.equals("logo") && c.buttonLabel.length() == 32, "trimmed id, blank image -> default, long label cut to 32");
        Method w = DiscordPresenceConfig.class.getDeclaredMethod("writeDefaults", Path.class);
        w.setAccessible(true);
        Path p = Path.of("/tmp/cz/w/codes/test/discord/caesar/discord.json");
        Files.deleteIfExists(p);
        w.invoke(null, p);
        String written = Files.readString(p);
        System.out.println(written);
        DiscordPresenceConfig d = from(written);
        check(d.fallbackApplication && !d.hasButton(), "written default file reads back as defaults");
        System.out.println(fail == 0 ? "ALL OK" : fail + " FAILED");
    }
}
