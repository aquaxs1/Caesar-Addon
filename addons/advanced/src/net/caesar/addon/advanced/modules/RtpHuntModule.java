package net.caesar.addon.advanced.modules;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.config.FriendStore;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.PacketReceiveEvent;
import net.anubis.client.event.impl.PacketSendEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.ChallengeToast;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ModeSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringSetting;
import net.anubis.client.util.playerbypass.AutoRtpLoop;
import net.anubis.client.util.playerbypass.RtpReply;
import net.minecraft.class_1923;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1935;
import net.minecraft.class_2535;
import net.minecraft.class_2561;
import net.minecraft.class_2596;
import net.minecraft.class_2672;
import net.minecraft.class_2824;
import net.minecraft.class_2885;
import net.minecraft.class_310;
import net.minecraft.class_5903;
import net.minecraft.class_5904;
import net.minecraft.class_634;
import net.minecraft.class_638;
import net.minecraft.class_640;
import net.minecraft.class_7439;
import net.minecraft.class_746;
import net.minecraft.class_7472;
import net.minecraft.class_7923;
import net.minecraft.class_8111;
import net.minecraft.class_8143;
import net.minecraft.class_9449;

/**
 * RTP Base Hunt: uses /rtp again and again and lets every base-finding module that is on judge each landing spot (Base
 * Finder, Base Outline, Activity Tracker, Sus Chunk Finder, Better Sus Chunk, Chunk Scanner: the same finds as the find
 * list). When a chunk near you reaches Min Percent you get the coordinates in chat, a toast, a sound and (optionally) a Discord
 * message, and the hunt stops (or keeps going). The RTP timing (server cooldowns, "don't move" countdowns, retries) is
 * the client's own Auto RTP loop. Safety: leaves the server below a health limit, reacts to players nearby and to
 * being hit by a player.
 */
public final class RtpHuntModule extends ClientModule {
    private static final String[] REGIONS = {"EU Central", "EU West", "NA East", "NA West", "Asia", "Oceania", "Nether", "Custom"};
    private static final String[] ARGS = {"eu central", "eu west", "east", "west", "asia", "oceania", "nether", ""};
    private static final double MOVED_SQ = 256.0;
    private static final long MENU_CLICK_DELAY_MS = 300L;
    private static final long MENU_FILL_MS = 2500L;
    private static final long MENU_CLAIM_MS = 4000L;

    private final ModeSetting region = this.addSetting("region", new ModeSetting("Region", "EU Central", REGIONS));
    private final StringSetting custom = this.addSetting("custom-command", new StringSetting("Custom Command", "rtp").hint("Without the slash, e.g. rtp east"));
    private final StringSetting menuItem = this.addSetting("menu-item", new StringSetting("Menu Item", "").hint("Clicked if the command opens a menu, e.g. overworld"));
    private final NumberSetting minPercent = this.addSetting("min-percent", new NumberSetting("Min Percent", PingLevel.DEFAULT, 20.0f, 99.0f).step(1.0f));
    private final BooleanSetting openBases = this.addSetting("open-bases", new BooleanSetting("Stop At Open Bases", false));
    private final NumberSetting scanTime = this.addSetting("scan-time", new NumberSetting("Scan Time (s)", 8.0f, 2.0f, 30.0f).step(0.5f));
    private final NumberSetting finderWait = this.addSetting("finder-wait", new NumberSetting("Wait For Base Finder (s)", 20.0f, 0.0f, 60.0f).step(1.0f));
    private final NumberSetting delay = this.addSetting("delay", new NumberSetting("RTP Delay (s)", 6.0f, 3.0f, 120.0f).step(0.5f));
    private final NumberSetting timeout = this.addSetting("timeout", new NumberSetting("RTP Timeout (s)", 15.0f, 3.0f, 60.0f).step(1.0f));
    private final NumberSetting maxRtps = this.addSetting("max-rtps", new NumberSetting("Max RTPs (0 = unlimited)", 0.0f, 0.0f, 1000.0f).step(1.0f));
    private final BooleanSetting dig = this.addSetting("dig-down", new BooleanSetting("Dig Down When Empty", false));
    private final NumberSetting digY = this.addSetting("dig-y", new NumberSetting("Dig To Y", -10.0f, -55.0f, 40.0f).step(1.0f));
    private final BooleanSetting keepGoing = this.addSetting("keep-going", new BooleanSetting("Keep Going After A Find", false));
    private final BooleanSetting sound = this.addSetting("sound", new BooleanSetting("Sound", true));
    private final NumberSetting hearts = this.addSetting("leave-hearts", new NumberSetting("Leave Below Hearts (0 = off)", 4.0f, 0.0f, 10.0f).step(0.5f));
    private final ModeSetting players = this.addSetting("players", new ModeSetting("Player Nearby", "Stop", "Ignore", "Stop", "Leave Server"));
    private final NumberSetting playerRange = this.addSetting("player-range", new NumberSetting("Player Range", 48.0f, 8.0f, 128.0f).step(4.0f));
    private final StringSetting url = this.addSetting("webhook-url", new StringSetting("Webhook URL", "").hint("https://discord.com/api/webhooks/..."));
    private final BooleanSetting ping = this.addSetting("ping", new BooleanSetting("Ping @everyone", false));

    private static volatile RtpHuntModule instance;
    /** Find-list entries (all base-finding modules) waiting to be checked; filled on the game thread. */
    private final java.util.ArrayDeque<FindLog.Entry> offers = new java.util.ArrayDeque<>();
    private final AutoRtpLoop loop = new AutoRtpLoop();
    private final LongOpenHashSet known = new LongOpenHashSet();
    private class_2535 link;
    private class_638 level;
    private double ax, ay, az;
    private int startChunkX, startChunkZ;
    private boolean lastTryLanded, sending, quiet, menuClicked;
    private long commandSentAt = Long.MIN_VALUE, scanEndedAt, offlineSince, menuSeenAt, lastMenuClickAt, lastBarAt, nextHitCheck;
    private volatile long userActionAt = Long.MIN_VALUE;
    /** The dig at this spot, and until when the ground around its end is checked. */
    private DigDown digging;
    private long digScanUntil;
    private int menuId = -1, ignoredMenuId = -1, menuClicks, found;
    private String lastBar = "";

    public RtpHuntModule() {
        super("rtp-hunt", "RTP Base Hunt", "Uses /rtp again and again and stops when a base-finding module rates a spot as a base.", ModuleCategory.BASE_RAID);
        instance = this;
        this.url.privateValue();
        this.custom.visibleWhen(() -> this.region.is("Custom"));
        this.playerRange.visibleWhen(() -> !this.players.is("Ignore"));
        this.ping.visibleWhen(() -> Webhook.valid(this.url.get()));
        this.digY.visibleWhen(this.dig::get);
        this.addSetting("test", new ActionSetting("Send Test", () -> Webhook.post(this.url.get(), "RTP Base Hunt",
            "RTP Base Hunt is connected. Finds will appear here.", 0xC8404A, false, msg -> ModuleChat.send(this, msg))));
    }

    @Override
    public boolean persistEnabled() {
        return false;
    }

    // 2.2.6: finders ping from 80 % on, not from 60 % any more. A percentage somebody chose stays.
    @Override
    public int settingsVersion() {
        return 1;
    }

    @Override
    public void migrateSettings(int from) {
        PingLevel.lift(this.minPercent);
    }

    @Override
    protected void onEnable() {
        this.quiet = false;
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        class_634 net = mc.method_1562();
        if (me == null || mc.field_1687 == null || net == null || !net.method_48296().method_10758()) {
            ModuleChat.sendAlways(this, ModuleChat.body().warn("Join a server first").text(", RTP Base Hunt is off."));
            this.quiet = true;
            this.requestDisable();
            return;
        }
        BaseFinderModule finder = BaseFinderModule.instance;
        if (finder == null) {
            ModuleChat.sendAlways(this, ModuleChat.body().warn("Base Finder is missing").text(", RTP Base Hunt is off."));
            this.quiet = true;
            this.requestDisable();
            return;
        }
        float limit = this.hearts.get();
        if (limit > 0.0f && me.method_6032() / 2.0f < limit) {
            ModuleChat.sendAlways(this, ModuleChat.body().warn("Heal up first").text(": the hunt leaves the server below ").value(trim(limit) + " hearts").text("."));
            this.quiet = true;
            this.requestDisable();
            return;
        }
        if (!finder.isEnabled()) {
            finder.setEnabled(true);
            ModuleChat.send(this, ModuleChat.body().text("Turned ").value("Base Finder").text(" on, it judges every spot."));
        }
        long now = System.currentTimeMillis();
        AutoRtpLoop.Config config = this.config();
        this.loop.start(now, config);
        this.link = net.method_48296();
        this.level = mc.field_1687;
        this.anchor(me);
        this.startChunkX = (int) Math.floor(me.method_23317()) >> 4;
        this.startChunkZ = (int) Math.floor(me.method_23321()) >> 4;
        this.offlineSince = 0L;
        this.lastTryLanded = false;
        this.digging = null;
        this.digScanUntil = 0L;
        this.found = 0;
        this.lastBar = "";
        this.nextHitCheck = 0L;
        this.resetMenu();
        this.known.clear();
        this.offers.clear();
        for (BaseFinderModule.Hit hit : finder.hits(1)) {
            this.known.add(hit.key());
        }
        ModuleChat.Body body = ModuleChat.body().good("RTP Base Hunt started").text(": ").value("/" + this.command()).text(", stops at a base of ")
            .value(this.minPercent.getInt() + "%").text(" or more, ").value(seconds(config.scanMs())).text(" scan per spot");
        if (config.maxRtps() > 0) {
            body.text(", max ").value(config.maxRtps()).text(" RTPs");
        }
        long cooldown = this.loop.cooldownLeft(now);
        if (cooldown > 0L) {
            body.text(", server cooldown ").value(seconds(cooldown)).text(" left");
        }
        ModuleChat.sendAlways(this, body.text("."));
    }

    @Override
    protected void onDisable() {
        boolean was = this.loop.running();
        int rtps = this.loop.landings();
        this.loop.stop();
        this.endDig();
        class_746 me = class_310.method_1551().field_1724;
        if (me != null) {
            this.closeMenu(me);
        }
        this.resetMenu();
        this.link = null;
        this.level = null;
        if (was && !this.quiet) {
            ModuleChat.sendAlways(this, ModuleChat.body().text("RTP Base Hunt stopped after ").value(rtps).text(rtps == 1 ? " RTP." : " RTPs."));
        }
    }

    private AutoRtpLoop.Config config() {
        return new AutoRtpLoop.Config(millis(this.scanTime), millis(this.delay), millis(this.timeout), this.maxRtps.getInt());
    }

    private String command() {
        int i = this.regionIndex();
        if (i >= 0 && !ARGS[i].isEmpty()) {
            return "rtp " + ARGS[i];
        }
        String text = this.custom.get() == null ? "" : this.custom.get().trim();
        while (text.startsWith("/")) {
            text = text.substring(1).trim();
        }
        return text.isEmpty() ? "rtp" : text;
    }

    private int regionIndex() {
        for (int i = 0; i < REGIONS.length; i++) {
            if (this.region.is(REGIONS[i])) {
                return i;
            }
        }
        return -1;
    }

    /** What to click if the command opens a menu: the Menu Item setting, else the region's name. */
    private String menuWanted() {
        String set = this.menuItem.get() == null ? "" : this.menuItem.get().trim();
        if (!set.isEmpty()) {
            return set;
        }
        int i = this.regionIndex();
        return i >= 0 ? ARGS[i] : "";
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        if (!this.loop.running()) {
            return;
        }
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        class_634 net = mc.method_1562();
        long now = System.currentTimeMillis();
        if (this.link == null || !this.link.method_10758() || net != null && net.method_48296() != this.link) {
            this.stop(ModuleChat.body().warn("Disconnected").text(", RTP Base Hunt stopped."), null, false);
            return;
        }
        if (me == null || mc.field_1687 == null || net == null || mc.field_1761 == null) {
            if (this.offlineSince == 0L) {
                this.offlineSince = now;
            }
            if (now - this.offlineSince > 30000L) {
                this.stop(ModuleChat.body().warn("No world for 30 s").text(", RTP Base Hunt stopped."), null, false);
            }
            return;
        }
        this.offlineSince = 0L;
        BaseFinderModule finder = BaseFinderModule.instance;
        if (finder == null || !finder.isEnabled() && !otherFinderOn()) {
            this.stop(ModuleChat.body().warn("All base-finding modules were turned off").text(", RTP Base Hunt stopped."), null, false);
            return;
        }
        if (me.method_29504()) {
            this.stop(ModuleChat.body().danger("You died").text(", RTP Base Hunt stopped."), "You died during RTP Base Hunt at **" + where(me) + "**.", true);
            return;
        }
        if (this.safety(mc, me, net)) {
            return;
        }
        AutoRtpLoop.Config config = this.config();
        boolean levelChanged = mc.field_1687 != this.level;
        if (this.digging != null && !levelChanged) {
            double dx = me.method_23317() - this.ax, dz = me.method_23321() - this.az;
            if (dx * dx + dz * dz < 9.0) {
                this.ay = me.method_23318(); // going down is not a teleport
            } else {
                this.endDig();
            }
        }
        if (levelChanged) {
            this.level = mc.field_1687;
        }
        if (levelChanged || this.moved(me)) {
            switch (this.loop.phase()) {
                case TELEPORTING -> {
                    this.anchor(me);
                    this.closeMenu(me);
                    this.resetMenu();
                    this.loop.landed(now, config);
                }
                case SCANNING -> {
                    this.anchor(me);
                    this.loop.relanded(now, config);
                }
                default -> {
                    if (this.loop.landedLate(now, config)) {
                        this.closeMenu(me);
                        this.resetMenu();
                    } else if (levelChanged) {
                        this.stop(ModuleChat.body().warn("World changed").text(", RTP Base Hunt stopped."), null, false);
                        return;
                    }
                    this.anchor(me);
                }
            }
        }
        if (now >= this.nextHitCheck) {
            this.nextHitCheck = now + 500L;
            BaseFinderModule.Hit hit = this.newHit(mc, me, finder);
            if (hit != null) {
                this.found(me, hit);
                if (!this.isEnabled()) {
                    return;
                }
            }
        }
        if (this.handleMenu(mc, me, now, config)) {
            return;
        }
        String pause = mc.field_1755 != null && !this.ourMenuOpen(mc, me) ? "a menu is open" : null;
        if (pause != null) {
            this.loop.holdUntil(now + 1000L);
        }
        if (this.digging != null) {
            this.loop.holdUntil(now + 1000L);
            if (pause == null) {
                this.digTick(mc, me, now);
            } else {
                this.digging.stop(mc);
            }
        } else if (now < this.digScanUntil) {
            this.loop.holdUntil(now + 250L);
            this.scanEndedAt = now;
        }
        int busy = finder.waiting();
        boolean waitingForFinder = this.loop.phase() == AutoRtpLoop.Phase.WAITING && this.lastTryLanded && busy > 0
            && now - this.scanEndedAt < millis(this.finderWait);
        if (waitingForFinder) {
            this.loop.holdUntil(now + 250L);
        }
        switch (this.loop.tick(now, config)) {
            case SEND -> this.send(me, net, now);
            case TIMED_OUT -> {
                this.lastTryLanded = false;
                this.closeMenu(me);
            }
            case SCAN_CLEAR -> {
                this.lastTryLanded = true;
                this.scanEndedAt = now;
                if (this.dig.get() && this.loop.landings() > 0 && "Overworld".equals(dimension()) && me.method_23318() > this.digY.get() + 1.0f) {
                    this.digging = new DigDown(this.digY.getInt(), now);
                    this.loop.holdUntil(now + 1000L);
                }
            }
            case LIMIT -> {
                this.stop(ModuleChat.body().text("Max RTPs reached (").value(config.maxRtps()).text(")" + (this.found == 0 ? ", no base found" : "") + ". RTP Base Hunt stopped."),
                    "Max RTPs reached (" + config.maxRtps() + "), " + (this.found == 0 ? "no base found." : this.found + (this.found == 1 ? " base" : " bases") + " found."), false);
                return;
            }
            case GAVE_UP -> {
                this.closeMenu(me);
                this.stop(ModuleChat.body().warn("No teleport after 5 tries").text(", check ").value("Region").text(this.region.is("Custom") ? ", " : "").text(this.region.is("Custom") ? "Custom Command" : "")
                    .text(" and ").value("Menu Item").text(". RTP Base Hunt stopped."), null, false);
                return;
            }
            default -> {
            }
        }
        this.progress(now, pause, waitingForFinder ? busy : 0, config);
    }

    private void digTick(class_310 mc, class_746 me, long now) {
        switch (this.digging.tick(mc, me, now)) {
            case DONE -> {
                this.endDig();
                this.digScanUntil = now + millis(this.scanTime);
            }
            case FAILED -> {
                ModuleChat.send(this, ModuleChat.body().text("Stopped digging at Y ").value((int) Math.floor(me.method_23318())).text(": " + this.digging.problem() + "."));
                this.endDig();
            }
            default -> {
            }
        }
    }

    private void endDig() {
        if (this.digging != null) {
            this.digging.stop(class_310.method_1551());
            this.digging = null;
        }
    }

    private void send(class_746 me, class_634 net, long now) {
        this.anchor(me);
        this.resetMenu();
        this.commandSentAt = now;
        this.sending = true;
        try {
            net.method_45730(this.command());
        } finally {
            this.sending = false;
        }
    }

    private void anchor(class_746 me) {
        this.ax = me.method_23317();
        this.ay = me.method_23318();
        this.az = me.method_23321();
    }

    private boolean moved(class_746 me) {
        double dx = me.method_23317() - this.ax, dy = me.method_23318() - this.ay, dz = me.method_23321() - this.az;
        return dx * dx + dy * dy + dz * dz > MOVED_SQ;
    }

    /** Called by the find list when an entry is new or got stronger (game thread). */
    static void offer(FindLog.Entry e) {
        RtpHuntModule m = instance;
        if (m != null && m.isEnabled() && m.loop.running()) {
            m.offers.add(e);
            if (m.offers.size() > 200) {
                m.offers.poll();
            }
        }
    }

    /** A base-finding module other than Base Finder is on. */
    private static boolean otherFinderOn() {
        return on(BaseOutlineModule.class) || on(SoundFinderModule.class) || on(LightFinderModule.class) || on(BaseRadarModule.class) || on(ActivityTrackerModule.class) || on(net.anubis.client.module.impl.render.SusChunkFinderModule.class)
            || on(net.anubis.client.module.impl.render.BetterSusChunkModule.class) || on(net.anubis.client.module.impl.render.ChunkScannerModule.class);
    }

    private static boolean on(Class<? extends ClientModule> type) {
        return net.anubis.client.module.ModuleRegistry.get(type) instanceof ClientModule m && m.isEnabled();
    }

    /** Base Radar when it is on and has a say here: bases that stand there for everybody to see do not count, others were there before. */
    private BaseRadarModule judge() {
        return !this.openBases.get() && net.anubis.client.module.ModuleRegistry.get(BaseRadarModule.class) instanceof BaseRadarModule m && m.isEnabled() ? m : null;
    }

    /** Nothing but these two saw it, and they see such bases as well. */
    private static boolean isSight(String modules) {
        return modules != null && Set.of("Base Radar", "Base Finder").containsAll(List.of(modules.split(" \\+ ")));
    }

    /** The strongest new find near you at or above Min Percent, or null. Finds at the start spot do not count. */
    private BaseFinderModule.Hit newHit(class_310 mc, class_746 me, BaseFinderModule finder) {
        int radius = mc.field_1690.method_38521() + 1;
        int cx = (int) Math.floor(me.method_23317()) >> 4;
        int cz = (int) Math.floor(me.method_23321()) >> 4;
        String dim = Markers.dimension(mc.field_1687.method_27983());
        BaseFinderModule.Hit best = null;
        BaseRadarModule judge = this.judge();
        for (Iterator<FindLog.Entry> it = this.offers.iterator(); it.hasNext();) {
            FindLog.Entry e = it.next();
            boolean seen = judge != null && isSight(e.modules);
            // it has to have read that chunk first
            if (seen && !judge.knows(e.cx, e.cz)) {
                continue;
            }
            it.remove();
            // Base Radar also finds bases that lie beyond the chunks you see
            int reach = e.modules != null && e.modules.contains("Base Radar") ? radius + BaseRadarModule.BEYOND : radius;
            if (e.pct < this.minPercent.getInt() || !e.dimension.equals(dim) || Math.abs(e.cx - cx) > reach || Math.abs(e.cz - cz) > reach) {
                continue;
            }
            if (this.loop.landings() == 0 && Math.abs(e.cx - this.startChunkX) <= reach && Math.abs(e.cz - this.startChunkZ) <= reach) {
                continue;
            }
            if (seen && judge.isOpen(e.x(), e.z())) {
                continue;
            }
            long key = class_1923.method_8331(e.cx, e.cz);
            if (this.known.contains(key) || best != null && best.percent() >= e.pct) {
                continue;
            }
            best = new BaseFinderModule.Hit(key, e.pct, e.x(), (int) Math.floor(me.method_23318()), e.z(), e.modules + (e.reasons == null || e.reasons.isEmpty() ? "" : ": " + e.reasons));
        }
        if (best != null) {
            // the neighbours of this find belong to the same spot
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    this.known.add(class_1923.method_8331((best.x() >> 4) + dx, (best.z() >> 4) + dz));
                }
            }
            return best;
        }
        if (!finder.isEnabled()) {
            return null;
        }
        for (BaseFinderModule.Hit hit : finder.hits(this.minPercent.getInt())) {
            int hx = hit.x() >> 4, hz = hit.z() >> 4;
            if (this.known.contains(hit.key()) || Math.abs(hx - cx) > radius || Math.abs(hz - cz) > radius) {
                continue;
            }
            if (this.loop.landings() == 0 && Math.abs(hx - this.startChunkX) <= radius && Math.abs(hz - this.startChunkZ) <= radius) {
                continue;
            }
            if (judge != null && (!judge.knows(hx, hz) || judge.isOpen(hit.x(), hit.z()))) {
                continue;
            }
            return hit;
        }
        return null;
    }

    private void found(class_746 me, BaseFinderModule.Hit hit) {
        this.known.add(hit.key());
        this.found++;
        int rtps = this.loop.landings();
        boolean pending = this.loop.awaitingTeleport() && !this.moved(me);
        String at = hit.x() + " " + hit.y() + " " + hit.z();
        ChallengeToast.addOrUpdate(new class_1799((class_1935) class_1802.field_8106), "RTP Base Hunt",
            class_2561.method_43470("Base " + hit.percent() + "% at " + at), this.sound.get());
        String reasons = hit.reasons() == null ? "" : hit.reasons().trim();
        this.webhook("Base found (" + hit.percent() + "%)", "**" + at + "** in the " + dimension() + " after " + rtps + (rtps == 1 ? " RTP" : " RTPs")
            + " (" + this.command() + ")." + (reasons.isEmpty() ? "" : "\nWhy: " + reasons), 0x5BC85B, true);
        ModuleChat.Body body = ModuleChat.body().good("Base " + hit.percent() + "%").text(" at ").coords(hit.x(), hit.y(), hit.z())
            .text(" after ").value(rtps).text(rtps == 1 ? " RTP" : " RTPs");
        if (this.keepGoing.get()) {
            ModuleChat.sendAlways(this, body.text(", hunting on."));
            return;
        }
        this.stop(body.text(". RTP Base Hunt stopped."), null, false);
        if (pending) {
            ModuleChat.sendAlways(this, ModuleChat.body().warn("Your /" + this.command() + " is still pending").text(": move a little to cancel it, or the server may still teleport you away."));
        }
    }

    /** Leaves below the health limit and reacts to players near you (only after the first RTP: spawn is busy). */
    private boolean safety(class_310 mc, class_746 me, class_634 net) {
        float limit = this.hearts.get();
        float hp = me.method_6032() / 2.0f;
        if (limit > 0.0f && hp > 0.0f && hp < limit) {
            this.leave(net, me, String.format(Locale.ROOT, "Health below %s hearts", trim(limit)), "Left the server", "Your health dropped below " + trim(limit) + " hearts");
            return true;
        }
        if (this.players.is("Ignore") || this.loop.landings() == 0) {
            return false;
        }
        double range = this.playerRange.get();
        FriendStore friends = FriendStore.getInstance();
        for (class_1657 p : mc.field_1687.method_18456()) {
            if (p == me || p.method_7334() == null) {
                continue;
            }
            String name = p.method_7334().name();
            double d2 = p.method_5858(me);
            if (name == null || d2 > range * range || friends != null && friends.isFriend(name)) {
                continue;
            }
            int dist = (int) Math.round(Math.sqrt(d2));
            if (this.players.is("Leave Server")) {
                this.leave(net, me, "Player nearby: " + name, "Left the server", "**" + name + "** came within " + dist + " blocks");
            } else {
                this.stop(ModuleChat.body().danger("Player nearby").text(": ").name(name).text(" (" + dist + " blocks). RTP Base Hunt stopped."),
                    "**" + name + "** is " + dist + " blocks away at **" + where(me) + "**. RTP Base Hunt stopped.", true);
            }
            return true;
        }
        return false;
    }

    private void leave(class_634 net, class_746 me, String reason, String title, String text) {
        this.webhook(title, text + " during RTP Base Hunt at **" + where(me) + "**.", 0xE05050, true);
        this.quiet = true;
        this.setEnabled(false);
        net.method_48296().method_10747(class_2561.method_43470("[RTP Base Hunt] " + reason));
    }

    /** Stops the hunt with a chat line; webhookText (may be null) also goes to Discord. */
    private void stop(ModuleChat.Body why, String webhookText, boolean urgent) {
        if (webhookText != null) {
            this.webhook("RTP Base Hunt stopped", webhookText, urgent ? 0xE05050 : 0xF0CB78, urgent);
        }
        ModuleChat.sendAlways(this, why);
        this.quiet = true;
        this.setEnabled(false);
    }

    private void webhook(String title, String text, int color, boolean urgent) {
        if (Webhook.valid(this.url.get())) {
            Webhook.post(this.url.get(), title, text, color, urgent && this.ping.get(), null);
        }
    }

    @EventHandler
    public void onPacket(PacketReceiveEvent event) {
        if (!this.loop.running()) {
            return;
        }
        class_2596<?> packet = event.packet;
        if (packet instanceof class_2672) {
            this.loop.dataArrived(System.currentTimeMillis());
        } else if (packet instanceof class_8143 damage) {
            this.onDamage(damage);
        } else if (packet instanceof class_7439 chat) {
            if (chat.comp_763() != null) {
                this.onServerText(chat.comp_763().getString(), !chat.comp_906());
            }
        } else if (packet instanceof class_5904 title) {
            if (title.comp_2281() != null) {
                this.onServerText(title.comp_2281().getString(), false);
            }
        } else if (packet instanceof class_5903 subtitle) {
            if (subtitle.comp_2280() != null) {
                this.onServerText(subtitle.comp_2280().getString(), false);
            }
        }
    }

    @EventHandler
    public void onPacketSent(PacketSendEvent event) {
        if (this.sending) {
            return;
        }
        class_2596<?> packet = event.packet;
        if (packet instanceof class_2885 || packet instanceof class_7472 || packet instanceof class_9449 || packet instanceof class_2824) {
            this.userActionAt = System.currentTimeMillis();
        }
    }

    private void onServerText(String raw, boolean chatLine) {
        long now = System.currentTimeMillis();
        boolean teleporting = this.loop.phase() == AutoRtpLoop.Phase.TELEPORTING;
        if (!teleporting && !this.loop.sentWithin(now, 5000L)) {
            return;
        }
        if (chatLine && RtpReply.looksLikePlayerChat(raw, otherPlayerNames())) {
            return;
        }
        RtpReply reply = RtpReply.parse(raw);
        boolean fresh = this.loop.sentWithin(now, 2500L);
        switch (reply.kind()) {
            case COOLDOWN -> this.loop.cooldown(now, reply.millis());
            case WARMUP -> {
                this.loop.warmup(now, reply.millis(), this.config());
                if (reply.nextUseMs() >= 0L) {
                    this.loop.nextUseIn(now, reply.nextUseMs());
                }
            }
            case CANCELLED -> this.loop.cancelled(now);
            case UNKNOWN_COMMAND -> {
                if (fresh) {
                    this.stop(ModuleChat.body().warn("The server does not know ").value("/" + this.command()).text(", pick another ").value("Region")
                        .text(". RTP Base Hunt stopped."), null, false);
                }
            }
            case NO_PERMISSION -> {
                if (fresh) {
                    this.stop(ModuleChat.body().warn("No permission for ").value("/" + this.command()).text(". RTP Base Hunt stopped."), null, false);
                }
            }
            case COMBAT -> {
                if (teleporting && fresh) {
                    this.stop(ModuleChat.body().danger("In combat").text(", RTP Base Hunt stopped."), "You are in combat. RTP Base Hunt stopped.", true);
                }
            }
            default -> {
            }
        }
    }

    private void onDamage(class_8143 packet) {
        class_310 mc = class_310.method_1551();
        class_746 me = mc.field_1724;
        if (me == null || mc.field_1687 == null || packet.comp_1267() != me.method_5628()) {
            return;
        }
        class_1297 cause = packet.comp_1269() >= 0 ? mc.field_1687.method_8469(packet.comp_1269()) : null;
        if (cause == me) {
            return;
        }
        boolean byPlayer = cause instanceof class_1657 || packet.comp_1268().method_40225(class_8111.field_42320) || packet.comp_1268().method_40225(class_8111.field_42332);
        if (!byPlayer) {
            return;
        }
        String name = cause instanceof class_1657 attacker && attacker.method_7334() != null ? attacker.method_7334().name() : "a player";
        class_634 net = mc.method_1562();
        if (this.players.is("Leave Server") && net != null) {
            this.leave(net, me, "Hit by " + name, "Left the server", "Hit by **" + name + "**");
            return;
        }
        this.stop(ModuleChat.body().danger("Hit by ").name(name).text(", RTP Base Hunt stopped."), "Hit by **" + name + "** at **" + where(me) + "**. RTP Base Hunt stopped.", true);
    }

    private static List<String> otherPlayerNames() {
        class_310 mc = class_310.method_1551();
        class_634 net = mc.method_1562();
        if (net == null) {
            return List.of();
        }
        class_746 self = mc.field_1724;
        UUID selfId = self == null ? null : self.method_5667();
        String selfName = self == null || self.method_7334() == null ? null : self.method_7334().name();
        List<String> names = new ArrayList<>();
        for (class_640 info : net.method_2880()) {
            var profile = info.method_2966();
            if (profile == null || profile.name() == null || Objects.equals(profile.id(), selfId) || profile.name().equalsIgnoreCase(selfName)) {
                continue;
            }
            names.add(profile.name());
        }
        return names;
    }

    /** Clicks the region (or Menu Item) when the RTP command opens a menu. True when the hunt stopped. */
    private boolean handleMenu(class_310 mc, class_746 me, long now, AutoRtpLoop.Config config) {
        if (this.loop.phase() != AutoRtpLoop.Phase.TELEPORTING || !Menus.containerOpen()) {
            return false;
        }
        class_1703 menu = me.field_7512;
        if (menu.field_7763 != this.menuId) {
            if (menu.field_7763 == this.ignoredMenuId) {
                return false;
            }
            if (!this.menuMayBeOurs(now)) {
                this.ignoredMenuId = menu.field_7763;
                return false;
            }
            if (this.menuClicks >= 3) {
                this.stop(ModuleChat.body().warn("The RTP menu keeps opening").text(", RTP Base Hunt stopped."), null, false);
                return true;
            }
            this.menuId = menu.field_7763;
            this.menuSeenAt = now;
            this.menuClicked = false;
            this.loop.extend(now, config);
        }
        if (this.menuClicked || now - this.menuSeenAt < MENU_CLICK_DELAY_MS) {
            return false;
        }
        List<String> names = new ArrayList<>();
        String wanted = this.menuWanted();
        int slot = findSlot(menu, wanted, names);
        if (slot < 0) {
            if (now - this.menuSeenAt < MENU_FILL_MS) {
                return false;
            }
            ModuleChat.Body why = wanted.isEmpty()
                ? ModuleChat.body().warn("The RTP command opened a menu").text(", set ").value("Menu Item").text(" to the item to click")
                : ModuleChat.body().warn("No \"" + wanted + "\" in the RTP menu").text(", set ").value("Menu Item");
            this.stop(why.text(nameList(names)).text(". RTP Base Hunt stopped."), null, false);
            return true;
        }
        mc.field_1761.method_2906(menu.field_7763, slot, 0, class_1713.field_7790, me);
        this.menuClicked = true;
        this.menuClicks++;
        this.lastMenuClickAt = now;
        this.loop.extend(now, config);
        return false;
    }

    private boolean menuMayBeOurs(long now) {
        if (this.commandSentAt == Long.MIN_VALUE || this.userActionAt >= this.commandSentAt) {
            return false;
        }
        if (now - this.commandSentAt <= MENU_CLAIM_MS) {
            return true;
        }
        return this.menuClicks > 0 && now - this.lastMenuClickAt <= MENU_CLAIM_MS;
    }

    private static int findSlot(class_1703 menu, String wanted, List<String> names) {
        List<class_1735> slots = new ArrayList<>();
        List<String> slotNames = new ArrayList<>();
        List<String> slotIds = new ArrayList<>();
        for (class_1735 slot : menu.field_7761) {
            if (slot.field_7871 instanceof class_1661) {
                break;
            }
            class_1799 stack = slot.method_7677();
            if (stack.method_7960()) {
                continue;
            }
            String name = RtpReply.normalize(stack.method_7964().getString());
            slots.add(slot);
            slotNames.add(name);
            slotIds.add(class_7923.field_41178.method_10221(stack.method_7909()).method_12832());
            if (!name.isEmpty() && !names.contains(name)) {
                names.add(name);
            }
        }
        for (String part : wanted.split(",")) {
            String text = RtpReply.normalize(part);
            if (text.isEmpty()) {
                continue;
            }
            String id = text.replace(' ', '_');
            for (int i = 0; i < slots.size(); i++) {
                if (slotNames.get(i).contains(text) || slotIds.get(i).equals(id)) {
                    return slots.get(i).field_7874;
                }
            }
        }
        return -1;
    }

    private static String nameList(List<String> names) {
        if (names.isEmpty()) {
            return "";
        }
        List<String> shown = names.size() > 10 ? names.subList(0, 10) : names;
        return " (items: " + String.join(", ", shown) + (names.size() > shown.size() ? ", ..." : "") + ")";
    }

    private boolean ourMenuOpen(class_310 mc, class_746 me) {
        return this.menuId >= 0 && Menus.containerOpen() && me.field_7512.field_7763 == this.menuId;
    }

    private void closeMenu(class_746 me) {
        if (this.menuId >= 0 && me.field_7512 != me.field_7498 && me.field_7512.field_7763 == this.menuId) {
            me.method_7346();
        }
    }

    private void resetMenu() {
        this.menuId = -1;
        this.ignoredMenuId = -1;
        this.menuClicked = false;
        this.menuClicks = 0;
    }

    private void progress(long now, String pause, int busy, AutoRtpLoop.Config config) {
        String label = "RTP Base Hunt #" + this.loop.sent() + (config.maxRtps() > 0 ? "/" + config.maxRtps() : "");
        String text;
        if (pause != null) {
            text = label + " - paused, " + pause;
        } else if (this.digging != null) {
            text = label + " - nothing up here, digging to Y " + this.digY.getInt();
        } else if (now < this.digScanUntil) {
            text = label + " - checking underground, " + seconds(this.digScanUntil - now);
        } else {
            long next = this.loop.nextSendIn(now);
            text = switch (this.loop.phase()) {
                case TELEPORTING -> label + " - teleporting...";
                case SCANNING -> label + " - checking this spot, " + seconds(this.loop.scanLeft(now));
                case WAITING -> busy > 0 ? label + " - Base Finder still checks " + busy + (busy == 1 ? " chunk" : " chunks")
                    : this.loop.cooldownLeft(now) > 0L ? label + " - server cooldown, next in " + seconds(next)
                    : this.loop.sent() == 0 ? label + " - starting" + (next >= 1000L ? " in " + seconds(next) : "")
                    : !this.lastTryLanded ? label + " - no teleport, retry in " + seconds(next)
                    : this.loop.settling(now) ? label + " - nothing yet, chunks still loading"
                    : label + " - nothing here, next RTP in " + seconds(next);
                default -> "";
            };
        }
        if (text.isEmpty() || text.equals(this.lastBar) && now - this.lastBarAt < 2000L) {
            return;
        }
        this.lastBar = text;
        this.lastBarAt = now;
        ModuleChat.actionBarAlways(this, ModuleChat.body().text(text));
    }

    private static String dimension() {
        class_638 level = class_310.method_1551().field_1687;
        String path = level == null ? "overworld" : level.method_27983().method_29177().method_12832();
        return switch (path) {
            case "the_nether" -> "Nether";
            case "the_end" -> "End";
            case "overworld" -> "Overworld";
            default -> path;
        };
    }

    private static String where(class_746 me) {
        return (int) Math.floor(me.method_23317()) + " " + (int) Math.floor(me.method_23318()) + " " + (int) Math.floor(me.method_23321());
    }

    private static String trim(float v) {
        return v == Math.floor(v) ? Integer.toString((int) v) : String.format(Locale.ROOT, "%.1f", v);
    }

    private static long millis(NumberSetting setting) {
        return Math.round((double) setting.get() * 1000.0);
    }

    private static String seconds(long ms) {
        long s = (ms + 999L) / 1000L;
        return s >= 120L ? String.format(Locale.ROOT, "%dm %ds", s / 60L, s % 60L) : s + "s";
    }
}
