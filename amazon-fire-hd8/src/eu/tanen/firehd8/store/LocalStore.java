package eu.tanen.firehd8.store;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.UUID;

import eu.tanen.firehd8.model.Models;

/**
 * Lightweight SharedPreferences + internal JSON file cache & offline inspection queue
 * for Amazon Fire HD 8. Avoids heavy SQLite ORMs to stay minimal in RAM.
 */
public final class LocalStore {
    public static final String DEFAULT_SERVER = "https://api.tanen.eu";
    private static final String PREFS = "tanen_firehd8_prefs";

    private final Context ctx;
    private final SharedPreferences sp;

    public LocalStore(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        this.sp = this.ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public String getServerUrl() {
        return normalizeServerUrl(sp.getString("server_url", DEFAULT_SERVER));
    }

    public void setServerUrl(String url) {
        sp.edit().putString("server_url", normalizeServerUrl(url)).commit();
    }

    public static String normalizeServerUrl(String url) {
        if (url == null) return DEFAULT_SERVER;
        String s = url.trim();
        if (s.length() == 0) return DEFAULT_SERVER;
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        if (s.endsWith("/api")) s = s.substring(0, s.length() - 4);
        if (!s.startsWith("http://") && !s.startsWith("https://")) {
            s = "https://" + s;
        }
        return s;
    }

    public String getLang() {
        return sp.getString("lang", "ar");
    }

    public void setLang(String lang) {
        sp.edit().putString("lang", lang).commit();
    }

    public void saveUser(Models.UserProfile u) {
        sp.edit()
                .putInt("user_id", u.id)
                .putString("user_name", u.name)
                .putString("user_email", u.email)
                .putString("api_token", u.apiToken)
                .putString("user_locale", u.locale)
                .commit();
    }

    public Models.UserProfile getUser() {
        String token = sp.getString("api_token", "");
        if (token == null || token.length() == 0) return null;
        Models.UserProfile u = new Models.UserProfile();
        u.id = sp.getInt("user_id", 0);
        u.name = sp.getString("user_name", "");
        u.email = sp.getString("user_email", "");
        u.apiToken = token;
        u.locale = sp.getString("user_locale", "ar");
        return u;
    }

    public void setLastEmail(String email) {
        sp.edit().putString("last_email", email == null ? "" : email).commit();
    }

    public String getLastEmail() {
        return sp.getString("last_email", "");
    }

    public void setPublicDashboardCode(String code) {
        sp.edit().putString("public_code", code == null ? "" : code.trim()).commit();
    }

    public String getPublicDashboardCode() {
        return sp.getString("public_code", "");
    }

    public void clearSession() {
        sp.edit()
                .remove("user_id")
                .remove("user_name")
                .remove("user_email")
                .remove("api_token")
                .remove("public_code")
                .commit();
    }

    public int getSelectedHiveId() {
        return sp.getInt("selected_hive_id", -1);
    }

    public void setSelectedHiveId(int id) {
        sp.edit().putInt("selected_hive_id", id).commit();
    }

    public int getSelectedDeviceId() {
        return sp.getInt("selected_device_id", -1);
    }

    public void setSelectedDeviceId(int id) {
        sp.edit().putInt("selected_device_id", id).commit();
    }

    public boolean isShortcutInstalled() {
        return sp.getBoolean("shortcut_v1", false);
    }

    public void setShortcutInstalled() {
        sp.edit().putBoolean("shortcut_v1", true).commit();
    }

    // --- Raw JSON Cache Files ---

    public void writeCache(String name, String content) {
        if (content == null) return;
        File f = new File(ctx.getFilesDir(), sanitize(name));
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(f);
            fos.write(content.getBytes("UTF-8"));
        } catch (Throwable ignored) {
        } finally {
            try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
        }
    }

    public String readCache(String name) {
        File f = new File(ctx.getFilesDir(), sanitize(name));
        if (!f.exists()) return null;
        FileInputStream fis = null;
        try {
            fis = new FileInputStream(f);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Throwable ignored) {
            return null;
        } finally {
            try { if (fis != null) fis.close(); } catch (Throwable ignored) {}
        }
    }

    public void clearAllCaches() {
        File[] files = ctx.getFilesDir().listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.getName().startsWith("cache_")) {
                    f.delete();
                }
            }
        }
    }

    // --- Offline Pending Inspections Queue ---

    public synchronized JSONArray getPendingInspections() {
        String raw = readCache("pending_inspections.json");
        if (raw == null || raw.length() == 0) return new JSONArray();
        try {
            return new JSONArray(raw);
        } catch (Throwable t) {
            return new JSONArray();
        }
    }

    public synchronized int getPendingCount() {
        return getPendingInspections().length();
    }

    public synchronized String enqueuePendingInspection(JSONObject payload, int hiveId, String hiveName) {
        JSONArray arr = getPendingInspections();
        String localId = UUID.randomUUID().toString();
        try {
            JSONObject entry = new JSONObject();
            entry.put("local_id", localId);
            entry.put("hive_id", hiveId);
            entry.put("hive_name", hiveName == null ? "" : hiveName);
            entry.put("queued_at", System.currentTimeMillis());
            entry.put("payload", payload);
            arr.put(entry);
            writeCache("pending_inspections.json", arr.toString());
        } catch (Throwable ignored) {
        }
        return localId;
    }

    public synchronized void removePendingInspection(String localId) {
        if (localId == null) return;
        JSONArray arr = getPendingInspections();
        JSONArray next = new JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.optJSONObject(i);
            if (obj != null && !localId.equals(obj.optString("local_id"))) {
                next.put(obj);
            }
        }
        writeCache("pending_inspections.json", next.toString());
    }

    private static String sanitize(String s) {
        return s.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
