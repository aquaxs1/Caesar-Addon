package net.caesar.addon.advanced.modules;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.PacketSendEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.minecraft.class_124;
import net.minecraft.class_2561;
import net.minecraft.class_2596;
import net.minecraft.class_310;
import net.minecraft.class_5250;
import net.minecraft.class_7472;
import net.minecraft.class_9449;

/**
 * Larp Pay: turns "/pay name amount" into a purely visual payment. The command never reaches the server,
 * the confirmation is shown above the XP bar instead.
 */
public final class PayModule extends ClientModule {
    private static final Pattern NAME = Pattern.compile("\\.?[A-Za-z0-9_]{1,16}");
    private static final Pattern AMOUNT = Pattern.compile("(\\d+(?:[.,]\\d+)?)([kmbt]?)");
    private static final String[] SUFFIX = {"", "K", "M", "B", "T"};

    private final NumberSetting taxRate = this.addSetting("tax", new NumberSetting("Tax %", 2.0f, 0.0f, 25.0f).step(0.5f));
    private final NumberSetting seconds = this.addSetting("seconds", new NumberSetting("Show Seconds", 4.0f, 1.0f, 15.0f).step(0.5f));

    private final BooleanSetting chat = this.addSetting("chat", new BooleanSetting("Also Send To Chat", true));
    private final BooleanSetting deduct = this.addSetting("deduct", new BooleanSetting("Deduct From Scoreboard", true));

    private class_2561 shown;
    private long shownUntil;
    private int refresh;

    public PayModule() {
        super("pay-mod", "Pay Mod", "Visual only: /pay name amount is not sent, the payment is just shown above the XP bar.", ModuleCategory.DONUT);
    }

    @Override
    protected void onDisable() {
        this.shown = null;
    }

    /** The command text (without slash) of an outgoing command packet, or null for any other packet. */
    static String commandOf(class_2596<?> packet) {
        if (packet instanceof class_7472 p) {
            return p.comp_808();
        }
        if (packet instanceof class_9449 p) {
            return p.comp_2532();
        }
        return null;
    }

    @EventHandler
    public void onSend(PacketSendEvent event) {
        String command = commandOf(event.packet);
        if (command == null) {
            return;
        }
        String[] parts = command.trim().split("\\s+");
        if (parts.length == 0 || !parts[0].equalsIgnoreCase("pay")) {
            return;
        }
        // Any /pay is swallowed while the module is on, so no real payment can slip through.
        event.setCancelled(true);
        double[] money = parse(parts);
        class_2561 text = money == null ? usage() : this.build(parts[1], money);
        class_310 mc = class_310.method_1551();
        mc.execute(() -> {
            this.show(text);
            if (money != null && this.deduct.get()) {
                FakeStatsCommands.charge(money[0] + money[1]);
            }
        });
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        if (this.shown == null) {
            return;
        }
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 == null || mc.field_1705 == null || System.currentTimeMillis() > this.shownUntil) {
            this.shown = null;
            return;
        }
        if (++this.refresh >= 20) {
            this.refresh = 0;
            mc.field_1705.method_1758(this.shown, false);
        }
    }

    private void show(class_2561 text) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1705 == null) {
            return;
        }
        this.shown = text;
        this.shownUntil = System.currentTimeMillis() + (long) (this.seconds.get() * 1000.0f);
        this.refresh = 0;
        mc.field_1705.method_1758(text, false);
        if (this.chat.get()) {
            mc.field_1705.method_1743().method_1812(text);
        }
    }

    /** {amount, tax} for a valid "/pay name amount", otherwise null. */
    private double[] parse(String[] parts) {
        if (parts.length != 3 || !NAME.matcher(parts[1]).matches()) {
            return null;
        }
        Matcher m = AMOUNT.matcher(parts[2].toLowerCase(Locale.ROOT));
        if (!m.matches()) {
            return null;
        }
        double amount = Double.parseDouble(m.group(1).replace(',', '.'));
        switch (m.group(2)) {
            case "k" -> amount *= 1.0e3;
            case "m" -> amount *= 1.0e6;
            case "b" -> amount *= 1.0e9;
            case "t" -> amount *= 1.0e12;
            default -> { }
        }
        if (amount <= 0.0) {
            return null;
        }
        return new double[]{amount, amount * this.taxRate.get() / 100.0};
    }

    private class_2561 build(String name, double[] money) {
        double amount = money[0];
        double tax = money[1];
        class_5250 out = class_2561.method_43470("You paid ").method_27692(class_124.field_1068);
        out.method_10852(class_2561.method_43470(name).method_27692(class_124.field_1068));
        out.method_10852(class_2561.method_43470(" $").method_27692(class_124.field_1060));
        out.method_10852(class_2561.method_43470(" " + format(amount)).method_27692(class_124.field_1068));
        if (tax > 0.0) {
            out.method_10852(class_2561.method_43470(" (+").method_27692(class_124.field_1080).method_27692(class_124.field_1056));
            out.method_10852(class_2561.method_43470("$").method_27692(class_124.field_1060).method_27692(class_124.field_1056));
            out.method_10852(class_2561.method_43470(" " + format(tax) + " tax)").method_27692(class_124.field_1080).method_27692(class_124.field_1056));
        }
        return out;
    }

    private static class_2561 usage() {
        return class_2561.method_43470("Usage: /pay <player> <amount>").method_27692(class_124.field_1061);
    }

    /** 2000000 -> 2M, 40000 -> 40K, 1500 -> 1.5K, 999 -> 999. */
    static String format(double value) {
        int tier = 0;
        double v = value;
        while (v >= 1000.0 && tier < SUFFIX.length - 1) {
            v /= 1000.0;
            ++tier;
        }
        String number = String.format(Locale.ROOT, "%.2f", v);
        if (number.contains(".")) {
            number = number.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return number + SUFFIX[tier];
    }
}
