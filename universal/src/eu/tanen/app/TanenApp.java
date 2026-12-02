package eu.tanen.app;

import android.app.Application;

import eu.tanen.app.i18n.I18n;
import eu.tanen.app.net.TlsEngine;
import eu.tanen.app.store.LocalStore;

public class TanenApp extends Application {
    private static LocalStore store;

    @Override
    public void onCreate() {
        super.onCreate();
        store = new LocalStore(this);
        I18n.setLang(store.getLang());
        TlsEngine.initAsync(this);
    }

    public static LocalStore getStore() {
        return store;
    }
}
