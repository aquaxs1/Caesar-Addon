package net.caesar.addon.advanced.modules;

import imgui.ImDrawList;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.HudPanel;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.HudOverlayProvider;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.ActionSetting;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.module.setting.StringSetting;
import net.minecraft.class_266;
import net.minecraft.class_268;
import net.minecraft.class_269;
import net.minecraft.class_310;
import net.minecraft.class_8646;
import net.minecraft.class_9011;

/**
 * Tracks how much money you make: reads your balance from the server's sidebar every second and shows what you earn
 * per second, minute and hour. Can post the numbers to a Discord webhook every few minutes.
 */
public final class EarningsModule extends ClientModule implements HudOverlayProvider {
    private static final String FAKE_OBJECTIVE = "anubis_fs";

    private final BooleanSetting hud = this.addSetting("hud", new BooleanSetting("Show On Screen", true));
    private final StringSetting url = this.addSetting("webhook-url", new StringSetting("Webhook URL", "").hint("https://discord.com/api/webhooks/..."));
    private final NumberSetting every = this.addSetting("report-minutes", new NumberSetting("Report Every (min)", 15.0f, 0.0f, 240.0f).step(1.0f));
    private final NumberSetting boxScale = this.addSetting("box-scale", new NumberSetting("Box Scale", 1.0f, 0.5f, 2.0f).step(0.05f));
    private final NumberSetting boxOpacity = this.addSetting("box-opacity", HudPanel.opacitySetting());
    private final HudPanel panel = new HudPanel(this.addSetting("box-x", HudPanel.coordinate("Box X")), this.addSetting("box-y", HudPanel.coordinate("Box Y")), this.boxScale, this.boxOpacity);

    private double start = Double.NaN, last = Double.NaN, earned, spent;
    private long since, lastRead, lastReport;
    private double peakHour;

    public EarningsModule() {
        super("earnings", "Earnings", "Shows how much money you make per second, minute and hour, with optional Discord reports.", ModuleCategory.DONUT);
        this.url.privateValue();
        this.addSetting("report", new ActionSetting("Send Report Now", () -> this.report(true)));
        this.addSetting("reset", new ActionSetting("Reset", this::reset));
    }

    @Override
    protected void onEnable() {
        this.reset();
    }

    private void reset() {
        this.start = this.last = Double.NaN;
        this.earned = this.spent = this.peakHour = 0;
        this.since = this.lastReport = System.currentTimeMillis();
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        long now = System.currentTimeMillis();
        if (now - this.lastRead < 1000L) {
            return;
        }
        this.lastRead = now;
        double balance = readBalance();
        if (Double.isNaN(balance)) {
            return;
        }
        if (Double.isNaN(this.last)) {
            this.start = this.last = balance;
            return;
        }
        double d = balance - this.last;
        if (d > 0) {
            this.earned += d;
        } else {
            this.spent -= d;
        }
        this.last = balance;
        this.peakHour = Math.max(this.peakHour, this.perSecond() * 3600.0);
        float mins = this.every.get();
        if (mins > 0 && now - this.lastReport >= mins * 60000L) {
            this.report(false);
        }
    }

    private double elapsedSeconds() {
        return Math.max(1.0, (System.currentTimeMillis() - this.since) / 1000.0);
    }

    private double perSecond() {
        return this.earned / this.elapsedSeconds();
    }

    private void report(boolean manual) {
        this.lastReport = System.currentTimeMillis();
        if (Double.isNaN(this.last)) {
            if (manual) {
                ModuleChat.send(this, "No balance found in the sidebar yet.");
            }
            return;
        }
        double s = this.perSecond();
        String text = "**Earned:** " + AhText.money(this.earned) + " in " + duration(this.elapsedSeconds())
            + "\n**Per second:** " + AhText.money(s)
            + "\n**Per minute:** " + AhText.money(s * 60)
            + "\n**Per hour:** " + AhText.money(s * 3600)
            + "\n**Per day (at this rate):** " + AhText.money(s * 86400)
            + "\n**Spent:** " + AhText.money(this.spent) + "  |  **Net:** " + (this.earned - this.spent < 0 ? "-" : "") + AhText.money(Math.abs(this.earned - this.spent))
            + "\n**Balance:** " + AhText.money(this.last);
        Webhook.post(this.url.get(), "Earnings", text, 0x55D27A, false, manual ? msg -> ModuleChat.send(this, msg) : null);
    }

    /** Your balance from the server's sidebar (the line with a $ or "money"/"balance"), NaN if there is none. */
    static double readBalance() {
        class_310 mc = class_310.method_1551();
        if (mc.field_1687 == null) {
            return Double.NaN;
        }
        try {
            class_269 board = mc.field_1687.method_8428();
            for (class_266 obj : board.method_1151()) {
                if (FAKE_OBJECTIVE.equals(obj.method_1113())) {
                    continue; // Fake Stats' copy shows made-up numbers
                }
                boolean onSidebar = obj == board.method_1189(class_8646.field_45157);
                for (class_9011 e : board.method_1184(obj)) {
                    class_268 team = board.method_1164(e.comp_2127());
                    String line = class_268.method_1142(team, e.method_55387()).getString().toLowerCase(Locale.ROOT);
                    if (line.contains("$") || line.contains("money") || line.contains("balance")) {
                        double v = FakeStatsCommands.parse(line.replaceAll("[^0-9$.,kmbtq ]", " ").trim());
                        if (!Double.isNaN(v) && (onSidebar || line.contains("$"))) {
                            return v;
                        }
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
        return Double.NaN;
    }

    private static String duration(double secs) {
        long s = (long) secs, h = s / 3600, m = s / 60 % 60;
        return h > 0 ? h + "h " + m + "m" : m > 0 ? m + "m " + s % 60 + "s" : s + "s";
    }

    @Override
    public boolean isHudOverlayEnabled() {
        class_310 mc = class_310.method_1551();
        return this.isEnabled() && this.hud.get() && mc.field_1724 != null && !mc.field_1690.field_1842;
    }

    @Override
    public void renderHudOverlay(ImDrawList dl, float screenW, float screenH) {
        List<HudPanel.Line> lines = new ArrayList<>();
        if (Double.isNaN(this.last)) {
            lines.add(new HudPanel.Line(0, "No $ line in the sidebar", HudPanel.LABEL, "", HudPanel.LABEL));
        } else {
            double s = this.perSecond();
            lines.add(new HudPanel.Line(0, "Per second", HudPanel.LABEL, AhText.money(s), HudPanel.VALUE));
            lines.add(new HudPanel.Line(0, "Per minute", HudPanel.LABEL, AhText.money(s * 60), HudPanel.VALUE));
            lines.add(new HudPanel.Line(0, "Per hour", HudPanel.LABEL, AhText.money(s * 3600), HudPanel.GOOD));
            lines.add(new HudPanel.Line(0, "Spent", HudPanel.LABEL, AhText.money(this.spent), HudPanel.LABEL));
            lines.add(new HudPanel.Line(0, "Session", HudPanel.LABEL, duration(this.elapsedSeconds()), HudPanel.LABEL));
        }
        this.panel.card(dl, "EARNINGS", "+" + AhText.money(this.earned), 0xFF7AD255, lines, "staff_list", screenW, screenH, 0.02f, screenH * 0.55f);
    }
}
