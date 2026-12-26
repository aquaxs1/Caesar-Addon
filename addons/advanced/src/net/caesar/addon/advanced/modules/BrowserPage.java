package net.caesar.addon.advanced.modules;

import java.util.Locale;
import net.minecraft.class_310;

/** One tab of the browser: an address and, once it was opened, the Chromium page that shows it. No address = start page. */
final class BrowserPage {
    private static int numbers;

    /** A page asks something: alert, confirm or prompt. answer gets the text, or null for "no". */
    record Question(String from, String text, boolean canSayNo, String preset, java.util.function.Consumer<String> answer) {
    }

    final int id = ++numbers;
    String url, title = "";
    BrowserEngine engine;
    boolean loading, back, forward, whole;
    /** Why the page could not be shown, or null. */
    String failed;
    /** Address under the mouse, for the line at the bottom. */
    String target = "";
    Question question;
    /** 0 to 1 while loading, only a guess: Chromium does not tell. */
    float progress = 1;
    long used = System.nanoTime();
    // place in the bar
    final Spring x = new Spring(0), w = new Spring(0);
    boolean placed;

    BrowserPage(String url, String title) {
        this.url = url == null ? "" : url;
        this.title = title == null ? "" : title;
    }

    boolean start() {
        return this.url.isEmpty();
    }

    /** Name for the tab; pages in scripts our font has no letters for show their address. */
    String name() {
        if (this.start()) {
            return "New Tab";
        }
        String t = SoftUi.clean(this.title).strip();
        return t.length() * 2 < this.title.strip().length() || t.isEmpty() ? BrowserStore.host(this.url) : t;
    }

    boolean secure() {
        return this.url.toLowerCase(Locale.ROOT).startsWith("https://");
    }

    /** Opens an address in this tab. */
    void open(String address) {
        if (address == null || !BrowserStore.allowed(address)) {
            return;
        }
        this.url = address;
        this.title = "";
        this.failed = null;
        this.loading = true;
        this.progress = 0.05f;
        BrowserStore.touch();
        if (this.engine != null) {
            this.engine.loadURL(address);
        }
    }

    /** Makes the Chromium page when the tab is looked at and the engine is there. */
    BrowserEngine wake(int w, int h) {
        if (this.start()) {
            return null;
        }
        if (this.engine == null) {
            this.engine = BrowserHost.create(this, w, h);
            if (this.engine != null) {
                this.loading = true;
                this.progress = 0.05f;
            }
        }
        if (this.engine != null) {
            this.engine.size(w, h);
        }
        return this.engine;
    }

    void reload() {
        this.failed = null;
        if (this.engine != null) {
            this.loading = true;
            this.progress = 0.05f;
            this.engine.loadURL(this.url);
        }
    }

    void stop() {
        if (this.engine != null) {
            this.engine.stopLoad();
        }
    }

    void back() {
        if (this.engine != null && this.back) {
            this.failed = null;
            this.engine.goBack();
        }
    }

    void forward() {
        if (this.engine != null && this.forward) {
            this.failed = null;
            this.engine.goForward();
        }
    }

    void close() {
        this.answer(null);
        if (this.engine != null) {
            this.engine.close();
            this.engine = null;
        }
    }

    void answer(String text) {
        Question q = this.question;
        this.question = null;
        if (q != null) {
            q.answer.accept(text);
        }
    }

    /** Sound goes on, painting stops. */
    void visible(boolean on) {
        if (this.engine != null && this.engine.ready()) {
            this.engine.setWindowVisibility(on);
        }
    }

    /** One frame: the loading line creeps on and finishes when the page is there. */
    void tick(float dt) {
        if (this.loading) {
            this.progress += (0.92f - this.progress) * (1 - (float) Math.exp(-dt * 0.9f));
        } else if (this.progress < 1) {
            this.progress = Math.min(1, this.progress + dt * 3.5f);
        }
    }

    static void later(Runnable r) {
        class_310.method_1551().execute(r);
    }
}
