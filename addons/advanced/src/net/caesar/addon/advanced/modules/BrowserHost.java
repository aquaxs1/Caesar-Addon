package net.caesar.addon.advanced.modules;

import java.lang.reflect.Field;
import java.util.Base64;
import java.util.concurrent.ThreadLocalRandom;
import net.dimaskama.mcef.api.MCEFApi;
import org.cef.CefClient;
import org.cef.CefSettings;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefFrame;
import org.cef.browser.CefRequestContext;
import org.cef.callback.CefBeforeDownloadCallback;
import org.cef.callback.CefCallback;
import org.cef.callback.CefContextMenuParams;
import org.cef.callback.CefDownloadItem;
import org.cef.callback.CefJSDialogCallback;
import org.cef.callback.CefMenuModel;
import org.cef.handler.CefContextMenuHandlerAdapter;
import org.cef.handler.CefDisplayHandlerAdapter;
import org.cef.handler.CefDownloadHandlerAdapter;
import org.cef.handler.CefJSDialogHandlerAdapter;
import org.cef.handler.CefLifeSpanHandlerAdapter;
import org.cef.handler.CefLoadHandler;
import org.cef.handler.CefLoadHandlerAdapter;
import org.cef.handler.CefRequestHandler;
import org.cef.handler.CefRequestHandlerAdapter;
import org.cef.misc.BoolRef;
import org.cef.network.CefCookieManager;
import org.cef.network.CefRequest;

/**
 * Starts Chromium (MCEF) and passes on what its pages report: address, name, icon, loading, errors, new windows, the
 * right mouse button, questions and downloads. Chromium calls from its own threads; everything is handed to the game's.
 */
final class BrowserHost {
    /** Marks our own messages in a page's console: the page's icon as a picture, a window it wants to open. */
    private static final String MARK = "caesar-" + Long.toHexString(ThreadLocalRandom.current().nextLong()), ICON_MARK = MARK + "-icon:", OPEN_MARK = MARK + "-open:";
    /** Paints the largest small icon a page names onto 64 x 64 pixels; Chromium decodes every format there is. */
    private static final String ICON_SCRIPT = "(function(){if(window.top!==window)return;var b=null,z=0;"
        + "document.querySelectorAll('link[rel~=\"icon\"],link[rel=\"apple-touch-icon\"]').forEach(function(l){"
        + "var s=/svg/.test(l.type+l.href)?64:parseInt((l.getAttribute('sizes')||'').split('x')[0])||(l.rel.indexOf('apple')>=0?60:16);"
        + "if(s>64)s=63;if(s>z){z=s;b=l.href}});var i=new Image();i.crossOrigin='anonymous';i.onload=function(){try{"
        + "var c=document.createElement('canvas');c.width=c.height=64;var x=c.getContext('2d');x.imageSmoothingQuality='high';"
        + "x.drawImage(i,0,0,64,64);console.log('" + ICON_MARK + "'+c.toDataURL('image/png'))}catch(e){}};i.src=b||'/favicon.ico'})()";

    /**
     * Drawn into a picture, Chromium's Java side throws new windows away without a word. So the page tells us itself:
     * window.open and links with a target of their own. What window.open returns takes an address later, as many sites do.
     */
    private static final String OPEN_SCRIPT = "(function(){var say=console.log.bind(console);function go(u){try{var a=new URL(u,document.baseURI).href;"
        + "if(/^https?:/.test(a))say('" + OPEN_MARK + "'+a)}catch(e){}}"
        + "window.open=function(u){if(u)go(u);var l={assign:go,replace:go,reload:function(){},toString:function(){return''}};Object.defineProperty(l,'href',{get:function(){return''},set:go});"
        + "var w={closed:false,close:function(){w.closed=true},focus:function(){},blur:function(){},postMessage:function(){},opener:null};"
        + "Object.defineProperty(w,'location',{get:function(){return l},set:go});return w};"
        + "window.addEventListener('click',function(e){if(e.button||e.ctrlKey||e.metaKey)return;var a=e.composedPath().find(function(n){return n.tagName==='A'&&n.href});"
        + "if(!a)return;var t=(a.target||'').toLowerCase();if(!e.shiftKey&&(!t||t==='_self'||t==='_top'||t==='_parent'))return;"
        + "if(t&&t[0]!=='_'&&document.querySelector('iframe[name=\"'+CSS.escape(a.target)+'\"]'))return;"
        + "setTimeout(function(){if(!e.defaultPrevented)go(a.href)},0)},true)})()";

    /** What happens when a page wants something the window has to show. */
    interface Window {
        void openTab(String url, boolean front);

        void menu(BrowserPage page, int x, int y, String link, String picture, String selected, boolean field);

        void say(String text, String button, Runnable action);

        boolean clickedJustNow();
    }

    static Window window;
    private static CefClient client;
    private static String error;

    private BrowserHost() {
    }

    /** Begins to download and start the engine; true once pages can be made. */
    static boolean start() {
        if (client != null) {
            return true;
        }
        if (error != null || BrowserStore.waits()) {
            return false;
        }
        try {
            MCEFApi.Initialization init = MCEFApi.initialize();
            if (init.getFuture().isCompletedExceptionally()) {
                error = "The browser could not start. Check your internet connection and start the game again; the reason is in the log.";
            } else if (init.isDone() && init.getFuture().isDone()) {
                Object api = init.getFuture().join();
                Field f = api.getClass().getDeclaredField("client");
                f.setAccessible(true);
                client = (CefClient) f.get(api);
                listen(client);
                if (BrowserStore.forgetCookies) {
                    clearCookies();
                }
            }
        } catch (Throwable t) {
            error = "The browser could not start: " + t.getMessage();
        }
        return client != null;
    }

    static String error() {
        return error;
    }

    /** Signs out of all sites. Before the engine runs it is noted and done at its start. */
    static void clearCookies() {
        if (client != null) {
            CefCookieManager.getGlobalManager().deleteCookies("", "");
        }
        BrowserStore.forgetCookies = client == null;
        BrowserStore.touch();
    }

    /** What the engine is doing before it is ready, and how far (0 to 1, less than 0 = unknown). */
    static String stage(float[] part) {
        if (BrowserStore.waits()) {
            part[0] = -1;
            return "Another game is getting the browser ready";
        }
        MCEFApi.Initialization init = MCEFApi.initialize();
        part[0] = init.getPercentage() / 100;
        return switch (init.getStage()) {
            case DOWNLOADING -> "Getting the browser ready, only this first time (about 150 MB)";
            case EXTRACTING -> "Unpacking the browser";
            default -> "Starting the browser";
        };
    }

    static BrowserEngine create(BrowserPage page, int w, int h) {
        if (!start()) {
            return null;
        }
        try {
            BrowserEngine e = new BrowserEngine(client, page.url, page, CefRequestContext.getGlobalContext());
            e.size(w, h);
            e.createImmediately();
            return e;
        } catch (Throwable t) {
            error = "The browser could not open a page: " + t.getMessage();
            return null;
        }
    }

    private static void at(CefBrowser b, java.util.function.Consumer<BrowserPage> work) {
        if (b instanceof BrowserEngine e) {
            BrowserPage.later(() -> {
                if (e.page.engine == e) {
                    work.accept(e.page);
                }
            });
        }
    }

    private static boolean main(CefFrame f) {
        return f != null && f.isMain();
    }

    private static void listen(CefClient c) {
        c.addDisplayHandler(new CefDisplayHandlerAdapter() {
            @Override
            public void onAddressChange(CefBrowser b, CefFrame f, String url) {
                if (main(f) && url != null) {
                    at(b, p -> {
                        if (BrowserStore.allowed(url) && !url.equals("about:blank")) {
                            p.url = url;
                            BrowserStore.touch();
                            if (BrowserModule.keepsHistory()) {
                                BrowserStore.visited(url, "");
                            }
                        }
                    });
                }
            }

            @Override
            public void onTitleChange(CefBrowser b, String title) {
                at(b, p -> {
                    // before a page has a name Chromium reports its address
                    p.title = title == null || BrowserStore.brief(p.url).equals(BrowserStore.brief(title)) ? "" : title;
                    if (!p.title.isEmpty()) {
                        BrowserStore.named(p.url, p.title);
                    }
                });
            }

            @Override
            public void onFullscreenModeChange(CefBrowser b, boolean on) {
                at(b, p -> p.whole = on);
            }

            @Override
            public void onStatusMessage(CefBrowser b, String text) {
                at(b, p -> p.target = text == null ? "" : text);
            }

            @Override
            public boolean onConsoleMessage(CefBrowser b, CefSettings.LogSeverity level, String text, String source, int line) {
                String lead = ICON_MARK + "data:image/png;base64,";
                if (text != null && text.startsWith(OPEN_MARK) && text.length() < 8000) {
                    at(b, p -> opens(text.substring(OPEN_MARK.length())));
                } else if (text != null && text.startsWith(lead) && text.length() < 140_000) {
                    try {
                        byte[] png = Base64.getDecoder().decode(text.substring(lead.length()));
                        at(b, p -> BrowserStore.icon(p.url, png));
                    } catch (IllegalArgumentException ignored) {
                        // not a picture
                    }
                }
                return true; // pages do not write into the game's log
            }
        });
        c.addLoadHandler(new CefLoadHandlerAdapter() {
            @Override
            public void onLoadingStateChange(CefBrowser b, boolean loading, boolean back, boolean forward) {
                at(b, p -> {
                    p.loading = loading;
                    p.back = back;
                    p.forward = forward;
                    if (loading && p.progress >= 1) {
                        p.progress = 0.05f;
                    }
                });
            }

            @Override
            public void onLoadStart(CefBrowser b, CefFrame f, CefRequest.TransitionType type) {
                f.executeJavaScript(OPEN_SCRIPT, "", 0);
                if (main(f)) {
                    at(b, p -> {
                        p.failed = null;
                        p.engine.setZoomLevel(BrowserScreen.zoomLevel());
                        p.engine.refocus();
                    });
                }
            }

            @Override
            public void onLoadEnd(CefBrowser b, CefFrame f, int status) {
                if (main(f)) {
                    f.executeJavaScript(ICON_SCRIPT, "", 0);
                    at(b, p -> {
                        p.engine.setZoomLevel(BrowserScreen.zoomLevel());
                        p.engine.refocus();
                    });
                }
            }

            @Override
            public void onLoadError(CefBrowser b, CefFrame f, CefLoadHandler.ErrorCode code, String text, String url) {
                if (main(f) && code != CefLoadHandler.ErrorCode.ERR_ABORTED) {
                    at(b, p -> {
                        p.url = BrowserStore.allowed(url) ? url : p.url;
                        p.failed = reason(code);
                    });
                }
            }
        });
        c.addLifeSpanHandler(new CefLifeSpanHandlerAdapter() {
            @Override
            public void onAfterCreated(CefBrowser b) {
                if (b instanceof BrowserEngine e) {
                    e.born();
                }
            }
        });
        c.addContextMenuHandler(new CefContextMenuHandlerAdapter() {
            @Override
            public void onBeforeContextMenu(CefBrowser b, CefFrame f, CefContextMenuParams p, CefMenuModel model) {
                model.clear();
                int x = p.getXCoord(), y = p.getYCoord();
                String link = p.getLinkUrl(), picture = p.hasImageContents() ? p.getSourceUrl() : "", text = p.getSelectionText();
                boolean field = p.isEditable();
                at(b, page -> {
                    if (window != null) {
                        window.menu(page, x, y, link == null ? "" : link, picture == null ? "" : picture, text == null ? "" : text, field);
                    }
                });
            }
        });
        c.addJSDialogHandler(new CefJSDialogHandlerAdapter() {
            @Override
            public boolean onJSDialog(CefBrowser b, String from, JSDialogType type, String text, String preset, CefJSDialogCallback answer, BoolRef suppress) {
                BrowserPage.later(() -> {
                    if (!(b instanceof BrowserEngine e) || e.page.engine != e) {
                        answer.Continue(false, "");
                        return;
                    }
                    e.page.answer(null);
                    e.page.question = new BrowserPage.Question(BrowserStore.host(from), text == null ? "" : text, type != JSDialogType.JSDIALOGTYPE_ALERT,
                        type == JSDialogType.JSDIALOGTYPE_PROMPT ? preset == null ? "" : preset : null, s -> answer.Continue(s != null, s == null ? "" : s));
                });
                return true;
            }

            /** Leaving a page never asks: the tab is closed or the address typed on purpose. */
            @Override
            public boolean onBeforeUnloadDialog(CefBrowser b, String text, boolean reload, CefJSDialogCallback answer) {
                answer.Continue(true, "");
                return true;
            }
        });
        c.addDownloadHandler(new CefDownloadHandlerAdapter() {
            /** Nothing is saved from inside the game. */
            @Override
            public boolean onBeforeDownload(CefBrowser b, CefDownloadItem item, String name, CefBeforeDownloadCallback callback) {
                String url = item.getURL();
                at(b, p -> {
                    if (window != null) {
                        window.say("Downloads only work in your own browser", "Open there", () -> BrowserScreen.outside(BrowserStore.allowed(url) ? url : p.url));
                    }
                });
                return false;
            }
        });
        c.addRequestHandler(new CefRequestHandlerAdapter() {
            /** A page cannot lead to files of this computer or to other programs. */
            @Override
            public boolean onBeforeBrowse(CefBrowser b, CefFrame f, CefRequest r, boolean gesture, boolean redirect) {
                String url = r.getURL().toLowerCase(java.util.Locale.ROOT);
                return main(f) && !BrowserStore.allowed(url) && !url.startsWith("data:") && !url.startsWith("blob:") && !url.startsWith("about:");
            }

            /** Links opened with the middle button or Ctrl: a tab in the background. */
            @Override
            public boolean onOpenURLFromTab(CefBrowser b, CefFrame f, String url, boolean gesture) {
                at(b, p -> {
                    if (window != null && gesture && BrowserStore.allowed(url)) {
                        window.openTab(url, false);
                    }
                });
                return true;
            }

            @Override
            public boolean onCertificateError(CefBrowser b, CefLoadHandler.ErrorCode code, String url, CefCallback callback) {
                at(b, p -> p.failed = "The connection is not safe: the certificate of this site is not valid.");
                return false;
            }

            @Override
            public void onRenderProcessTerminated(CefBrowser b, CefRequestHandler.TerminationStatus status, int code, String text) {
                at(b, p -> {
                    p.failed = "This page stopped working.";
                    p.loading = false;
                });
            }
        });
    }

    /** New windows become tabs; only the ones a click asked for, the others are offered. */
    private static void opens(String url) {
        if (window == null || !BrowserStore.allowed(url)) {
            return;
        }
        if (window.clickedJustNow()) {
            window.openTab(url, true);
        } else {
            window.say("Pop-up blocked: " + BrowserStore.host(url), "Open", () -> window.openTab(url, true));
        }
    }

    private static String reason(CefLoadHandler.ErrorCode code) {
        return switch (code) {
            case ERR_NAME_NOT_RESOLVED -> "There is no site with this address. Is it spelled right?";
            case ERR_INTERNET_DISCONNECTED -> "There is no internet connection.";
            case ERR_CONNECTION_REFUSED, ERR_CONNECTION_RESET, ERR_CONNECTION_CLOSED, ERR_CONNECTION_FAILED -> "The site refused the connection.";
            case ERR_CONNECTION_TIMED_OUT, ERR_TIMED_OUT -> "The site takes too long to answer.";
            default -> code.name().startsWith("ERR_CERT") || code.name().startsWith("ERR_SSL") ? "The connection to this site is not safe."
                : "The page could not be opened (" + code.name() + ").";
        };
    }
}
