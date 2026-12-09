package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.List;
import net.anubis.client.chat.ModuleChat;
import net.anubis.client.event.EventHandler;
import net.anubis.client.event.Stage;
import net.anubis.client.event.impl.PacketSendEvent;
import net.anubis.client.event.impl.Render3DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.module.ClientModule;
import net.anubis.client.module.ModuleCategory;
import net.anubis.client.module.setting.BooleanSetting;
import net.anubis.client.module.setting.ColorSetting;
import net.anubis.client.module.setting.NumberSetting;
import net.anubis.client.util.FoglessLines;
import net.minecraft.class_238;
import net.minecraft.class_2596;
import net.minecraft.class_2828;
import net.minecraft.class_310;
import net.minecraft.class_634;
import net.minecraft.class_746;

/**
 * Blink: holds your outgoing movement packets while you keep moving on your own screen, then sends them in one go.
 * The server keeps you where you were; a box shows that spot. Only movement packets are held, everything else
 * (chat, clicks, attacks) goes out as normal. Held packets are never dropped: leaving the world discards them with the
 * connection, turning the module off sends them in order.
 */
public final class BlinkModule extends ClientModule {
    private final NumberSetting autoSend = this.addSetting("auto-send", new NumberSetting("Auto Send Packets", 0.0f, 0.0f, 200.0f).step(5.0f));
    private final NumberSetting maxHold = this.addSetting("max-hold", new NumberSetting("Max Hold Seconds", 8.0f, 1.0f, 30.0f).step(1.0f));
    private final BooleanSetting ghost = this.addSetting("ghost", new BooleanSetting("Show Server Position", true));
    private final ColorSetting ghostColor = this.addSetting("ghost-color", new ColorSetting("Box Color", 0xFF55AAFF));
    private final BooleanSetting trail = this.addSetting("trail", new BooleanSetting("Show Held Path", true));

    private final List<class_2596<?>> held = new ArrayList<>();
    private final List<double[]> path = new ArrayList<>();
    private volatile boolean flushing;
    private double anchorX, anchorY, anchorZ;
    private long heldSince;

    public BlinkModule() {
        super("blink", "Blink", "Holds your movement packets and sends them all at once. The box is where the server still thinks you are.", ModuleCategory.MOVEMENT);
    }

    @Override
    protected void onEnable() {
        class_746 p = class_310.method_1551().field_1724;
        if (p == null) {
            this.requestDisable();
            return;
        }
        this.reanchor(p);
    }

    @Override
    protected void onDisable() {
        this.flush();
    }

    private void reanchor(class_746 p) {
        synchronized (this.held) {
            this.path.clear();
        }
        this.anchorX = p.method_23317();
        this.anchorY = p.method_23318();
        this.anchorZ = p.method_23321();
        this.heldSince = System.currentTimeMillis();
    }

    @EventHandler
    public void onSend(PacketSendEvent event) {
        if (this.flushing || !(event.packet instanceof class_2828 move)) {
            return;
        }
        event.setCancelled(true);
        synchronized (this.held) {
            this.held.add(move);
            if (move.method_36171() && this.path.size() < 600) {
                class_746 p = class_310.method_1551().field_1724;
                if (p != null) {
                    this.path.add(new double[]{move.method_12269(p.method_23317()), move.method_12268(p.method_23318()), move.method_12274(p.method_23321())});
                }
            }
        }
    }

    @EventHandler(stage = Stage.POST)
    public void onTick(TickEvent event) {
        class_310 mc = class_310.method_1551();
        class_746 p = mc.field_1724;
        if (p == null || mc.field_1687 == null || !p.method_5805()) {
            synchronized (this.held) {
                this.held.clear();
                this.path.clear();
            }
            this.requestDisable();
            return;
        }
        int limit = this.autoSend.getInt();
        int size;
        synchronized (this.held) {
            size = this.held.size();
        }
        boolean count = limit > 0 && size >= limit;
        boolean time = System.currentTimeMillis() - this.heldSince > (long) (this.maxHold.get() * 1000.0f);
        if (count || time) {
            this.flush();
            this.reanchor(p);
        }
    }

    /** Sends everything held, oldest first. Marks itself as flushing so the send hook does not catch the packets again. */
    private void flush() {
        class_310 mc = class_310.method_1551();
        class_634 handler = mc.method_1562();
        List<class_2596<?>> out;
        synchronized (this.held) {
            out = new ArrayList<>(this.held);
            this.held.clear();
            this.path.clear();
        }
        if (handler == null || out.isEmpty()) {
            return;
        }
        this.flushing = true;
        try {
            for (class_2596<?> packet : out) {
                handler.method_52787(packet);
            }
        } finally {
            this.flushing = false;
        }
    }

    @EventHandler
    public void onRender3D(Render3DEvent event) {
        class_746 p = class_310.method_1551().field_1724;
        if (p == null) {
            return;
        }
        FoglessLines lines = FoglessLines.forFrame(event.partialTick);
        int color = this.ghostColor.argb() | 0xFF000000;
        if (this.ghost.get()) {
            double w = p.method_17681() / 2.0, h = p.method_17682();
            lines.box(new class_238(this.anchorX - w, this.anchorY, this.anchorZ - w, this.anchorX + w, this.anchorY + h, this.anchorZ + w), color, 2.0f);
        }
        if (this.trail.get()) {
            synchronized (this.held) {
                double[] prev = null;
                for (double[] at : this.path) {
                    if (prev != null) {
                        lines.line(prev[0], prev[1] + 0.05, prev[2], at[0], at[1] + 0.05, at[2], color, 1.5f);
                    }
                    prev = at;
                }
            }
        }
    }

    /** Short status for the HUD: how many packets are being held right now. */
    public int heldCount() {
        synchronized (this.held) {
            return this.held.size();
        }
    }

    static void notice(ClientModule module, String text) {
        ModuleChat.actionBar(module, ModuleChat.body().text(text));
    }
}
