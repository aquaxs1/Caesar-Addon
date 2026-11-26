/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.module.impl.misc.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import net.caesar.client.discord.DiscordIpc;
import net.caesar.client.discord.DiscordPresenceConfig;
import net.caesar.client.event.impl.TickEvent;
import net.caesar.client.module.ClientModule;
import net.caesar.client.module.ModuleCategory;
import net.caesar.client.module.setting.BooleanSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.class_2535;
import net.minecraft.class_310;
import net.minecraft.class_634;
import net.minecraft.class_642;
import net.minecraft.class_8732;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(value=EnvType.CLIENT)
public final class DiscordPresenceModule
extends ClientModule {
    private static final Logger LOGGER = LoggerFactory.getLogger("Caesar");
    private static final String IN_MENU = "In the main menu";
    private static final String SINGLEPLAYER = "Singleplayer";
    private static final String MULTIPLAYER = "Multiplayer";
    private static final String LAN_WORLD = "LAN World";
    private static final String REALMS = "Realms";
    private static final String STATE_MENU = "Preparing the legions";
    private static final String STATE_SINGLEPLAYER = "Conquering a world";
    private static final String STATE_SERVER = "Veni, vidi, vici";
    private static final String STATE_LAN = "With fellow citizens";
    private static final String STATE_REALMS = "Conquering a Realm";
    private static final long GAME_STARTED = ProcessHandle.current().info().startInstant().orElseGet(Instant::now).getEpochSecond();
    private static final long RETRY_MIN_MS = 5000L;
    private static final long RETRY_MAX_MS = 30000L;
    private static final long IDLE_POLL_MS = 1000L;
    private static final long MIN_UPDATE_GAP_MS = 4000L;
    private static final long KEEP_ALIVE_MS = 60000L;
    private final BooleanSetting showServerIp = this.addSetting("show-server-ip", new BooleanSetting("Show Server IP", true));
    private final BooleanSetting discordButton = this.addSetting("discord-button", new BooleanSetting("Discord Button", true));
    private volatile Card card;
    private DiscordPresenceConfig config;
    private Link link;
    private class_2535 session;
    private long joinedAt;
    private boolean loggedIdle;

    public DiscordPresenceModule() {
        super("discord-presence", "Discord Presence", "Shows Caesar Client and the server you are on in your Discord status.", ModuleCategory.CLIENT);
    }

    @Override
    public boolean enabledByDefault() {
        return true;
    }

    @Override
    protected void onEnable() {
        this.config = DiscordPresenceConfig.load();
        if (this.config.applicationId.isBlank()) {
            if (!this.loggedIdle) {
                this.loggedIdle = true;
                LOGGER.info("[Caesar] Discord Presence: no Discord application id set; idle");
            }
            return;
        }
        this.session = null;
        this.card = new Card(IN_MENU, STATE_MENU, GAME_STARTED, this.discordButton.get());
        this.link = new Link(this.link, this.config);
        this.refresh();
        this.on(TickEvent.TYPE, tickEvent -> this.refresh());
        this.link.start();
    }

    @Override
    protected void onDisable() {
        if (this.link != null) {
            this.link.stop();
        }
        this.session = null;
    }

    private void refresh() {
        long l;
        String string;
        String string2;
        class_310 class_3102 = class_310.method_1551();
        class_634 class_6342 = class_3102.method_1562();
        if (class_6342 != null) {
            if (class_6342.method_48296() != this.session) {
                this.session = class_6342.method_48296();
                this.joinedAt = System.currentTimeMillis() / 1000L;
            }
            class_642 class_6422 = class_6342.method_45734();
            string2 = this.place(class_3102, class_6422);
            string = DiscordPresenceModule.state(class_3102, class_6422);
            l = this.joinedAt;
        } else {
            if (this.session != null && this.session.method_10758() && this.session.method_10744() instanceof class_8732) {
                return;
            }
            this.session = null;
            string2 = IN_MENU;
            string = STATE_MENU;
            l = GAME_STARTED;
        }
        boolean bl = this.discordButton.get();
        Card card = this.card;
        if (l != card.startedAt() || bl != card.discordButton() || !string2.equals(card.details()) || !string.equals(card.state())) {
            this.card = new Card(string2, string, l, bl);
            this.link.wake();
        }
    }

    private String place(class_310 class_3102, class_642 class_6422) {
        if (class_3102.method_1542()) {
            return SINGLEPLAYER;
        }
        if (class_6422 == null) {
            return MULTIPLAYER;
        }
        if (class_6422.method_52811()) {
            return REALMS;
        }
        if (class_6422.method_2994()) {
            return LAN_WORLD;
        }
        return this.showServerIp.get() ? class_6422.field_3761 : MULTIPLAYER;
    }

    private static String state(class_310 class_3102, class_642 class_6422) {
        if (class_3102.method_1542()) {
            return STATE_SINGLEPLAYER;
        }
        if (class_6422 != null && class_6422.method_52811()) {
            return STATE_REALMS;
        }
        if (class_6422 != null && class_6422.method_2994()) {
            return STATE_LAN;
        }
        return STATE_SERVER;
    }

    private static JsonObject activity(Card card, DiscordPresenceConfig discordPresenceConfig) {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("details", DiscordPresenceModule.fit(card.details()));
        jsonObject.addProperty("state", DiscordPresenceModule.fit(card.state()));
        JsonObject jsonObject2 = new JsonObject();
        jsonObject2.addProperty("start", card.startedAt());
        jsonObject.add("timestamps", jsonObject2);
        JsonObject jsonObject3 = new JsonObject();
        jsonObject3.addProperty("large_image", discordPresenceConfig.largeImage);
        jsonObject3.addProperty("large_text", DiscordPresenceModule.fit(discordPresenceConfig.largeText));
        jsonObject.add("assets", jsonObject3);
        if (card.discordButton() && discordPresenceConfig.hasButton()) {
            JsonObject jsonObject4 = new JsonObject();
            jsonObject4.addProperty("label", discordPresenceConfig.buttonLabel);
            jsonObject4.addProperty("url", discordPresenceConfig.inviteUrl);
            JsonArray jsonArray = new JsonArray();
            jsonArray.add(jsonObject4);
            jsonObject.add("buttons", jsonArray);
        }
        return jsonObject;
    }

    private static String fit(String string) {
        Object object;
        Object object2 = object = string == null ? "" : string;
        if (((String)object).length() > 128) {
            object = ((String)object).substring(0, 127) + "\u2026";
        }
        while (((String)object).length() < 2) {
            object = (String)object + " ";
        }
        return object;
    }

    @Environment(value=EnvType.CLIENT)
    private record Card(String details, String state, long startedAt, boolean discordButton) {
    }

    @Environment(value=EnvType.CLIENT)
    private final class Link
    implements Runnable {
        private final Thread thread = new Thread((Runnable)this, "Caesar Discord Presence");
        private volatile boolean running = true;
        private Thread previous;
        private final DiscordPresenceConfig config;
        private DiscordIpc ipc;
        private Card sent;
        private long sentAt;
        private long retryMs = 5000L;
        private String lastProblem;

        Link(Link link, DiscordPresenceConfig discordPresenceConfig) {
            this.previous = link != null ? link.thread : null;
            this.config = discordPresenceConfig;
            this.thread.setDaemon(true);
        }

        void start() {
            this.thread.start();
        }

        void wake() {
            LockSupport.unpark(this.thread);
        }

        void stop() {
            this.running = false;
            LockSupport.unpark(this.thread);
        }

        @Override
        public void run() {
            this.awaitPrevious();
            while (this.running) {
                block5: {
                    if (this.ipc == null && !this.connect()) {
                        this.pause(this.retryMs);
                        this.retryMs = Math.min(this.retryMs * 2L, 30000L);
                        continue;
                    }
                    try {
                        this.ipc.poll();
                        Card card = DiscordPresenceModule.this.card;
                        long l = System.currentTimeMillis() - this.sentAt;
                        if (this.sent != null && l < (card.equals(this.sent) ? 60000L : 4000L)) break block5;
                        this.send(card);
                    }
                    catch (IOException iOException) {
                        this.report("lost Discord", iOException);
                        this.hangUp();
                        continue;
                    }
                }
                this.pause(1000L);
            }
            if (this.ipc != null) {
                this.clear();
            }
        }

        private void awaitPrevious() {
            if (this.previous == null) {
                return;
            }
            try {
                this.previous.join();
            }
            catch (InterruptedException interruptedException) {
                this.running = false;
            }
            this.previous = null;
        }

        private boolean connect() {
            try {
                this.ipc = DiscordIpc.connect(this.config.applicationId);
            }
            catch (IOException iOException) {
                this.report("could not connect", iOException);
                return false;
            }
            if (this.ipc == null) {
                return false;
            }
            LOGGER.info("[Caesar] Discord Presence: connected to Discord (application {}{})", (Object)this.config.applicationId, (Object)(this.config.fallbackApplication ? ", the old Anubis app - see config/caesar/discord.json" : ""));
            this.retryMs = 5000L;
            this.lastProblem = null;
            this.sent = null;
            return true;
        }

        private void send(Card card) throws IOException {
            try {
                this.ipc.setActivity(DiscordPresenceModule.activity(card, this.config));
            }
            catch (DiscordIpc.RefusedException refusedException) {
                this.report("Discord refused the card", refusedException);
            }
            this.sent = card;
            this.sentAt = System.currentTimeMillis();
        }

        private void clear() {
            try {
                this.ipc.setActivity(null);
            }
            catch (IOException | DiscordIpc.RefusedException exception) {
                // empty catch block
            }
            this.hangUp();
        }

        private void hangUp() {
            this.ipc.close();
            this.ipc = null;
            this.sent = null;
        }

        private void pause(long l) {
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(l));
        }

        private void report(String string, Exception exception) {
            String string2 = string + " (" + String.valueOf(exception) + ")";
            if (string2.equals(this.lastProblem)) {
                return;
            }
            this.lastProblem = string2;
            LOGGER.warn("[Caesar] Discord Presence: {}", (Object)string2);
        }
    }
}
