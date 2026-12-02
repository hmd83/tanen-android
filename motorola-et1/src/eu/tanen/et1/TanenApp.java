package eu.tanen.et1;

import android.app.Application;

import eu.tanen.et1.i18n.I18n;
import eu.tanen.et1.net.TlsEngine;
import eu.tanen.et1.store.LocalStore;

public class TanenApp extends Application {
    private static LocalStore store;

    @Override
    public void onCreate() {
        super.onCreate();
        // Android 4.1.1 HttpConnectionPool reuses stale keep-alive sockets after server timeout
        System.setProperty("http.keepAlive", "false");
        store = new LocalStore(this);
        I18n.setLang(store.getLang());
        TlsEngine.initAsync(this);
    }

    public static LocalStore getStore() {
        return store;
    }
}
