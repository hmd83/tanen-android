package eu.tanen.firehd8;

import android.app.Application;

import eu.tanen.firehd8.i18n.I18n;
import eu.tanen.firehd8.net.TlsEngine;
import eu.tanen.firehd8.store.LocalStore;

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
