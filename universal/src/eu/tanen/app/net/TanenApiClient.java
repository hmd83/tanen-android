package eu.tanen.app.net;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import javax.net.ssl.HttpsURLConnection;

import eu.tanen.app.i18n.I18n;
import eu.tanen.app.model.Models;
import eu.tanen.app.store.LocalStore;

public final class TanenApiClient {

    public static final class ApiException extends Exception {
        public final int statusCode;
        public final boolean networkError;

        public ApiException(int statusCode, String message, boolean networkError) {
            super(message);
            this.statusCode = statusCode;
            this.networkError = networkError;
        }
    }

    private final LocalStore store;

    public TanenApiClient(LocalStore store) {
        this.store = store;
    }

    private String apiBase() {
        return store.getServerUrl() + "/api";
    }

    private static final class HttpResult {
        int code;
        String body;
    }

    private HttpResult request(String method, String pathAndQuery, String jsonBody, boolean withAuth) throws ApiException {
        if (!LocalStore.isSecureHttpsUrl(store.getServerUrl())) {
            throw new ApiException(0, I18n.t("err_https_required"), false);
        }
        HttpsURLConnection conn = null;
        try {
            String fullUrl = apiBase() + pathAndQuery;
            conn = TlsEngine.openConnection(fullUrl);
            conn.setRequestMethod(method);
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(18000);
            conn.setUseCaches(false);
            conn.setRequestProperty("Connection", "close");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept-Language", I18n.getLang());

            if (withAuth) {
                Models.UserProfile u = store.getUser();
                if (u != null && u.apiToken != null && u.apiToken.length() > 0) {
                    conn.setRequestProperty("Authorization", "Bearer " + u.apiToken);
                }
            }

            if (jsonBody != null) {
                conn.setDoOutput(true);
                byte[] bytes = jsonBody.getBytes("UTF-8");
                conn.setFixedLengthStreamingMode(bytes.length);
                OutputStream os = conn.getOutputStream();
                os.write(bytes);
                os.flush();
                os.close();
            }

            HttpResult res = new HttpResult();
            res.code = conn.getResponseCode();
            InputStream is = res.code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            res.body = readStream(is);
            return res;
        } catch (IOException e) {
            int qIdx = pathAndQuery.indexOf('?');
            String safePath = qIdx >= 0 ? pathAndQuery.substring(0, qIdx) : pathAndQuery;
            Log.e("TanenAPI", method + " " + safePath + " failed: " + e.getClass().getSimpleName());
            throw new ApiException(0, e.getMessage() != null ? e.getMessage() : "Network error", true);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readStream(InputStream is) throws IOException {
        if (is == null) return "";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        is.close();
        return new String(bos.toByteArray(), "UTF-8");
    }

    private static String extractErrorMessage(String body, int code) {
        if (body == null || body.trim().length() == 0) return "HTTP " + code;
        String trimmed = body.trim();
        try {
            Object parsed = new JSONTokener(trimmed).nextValue();
            if (parsed instanceof JSONObject) {
                JSONObject o = (JSONObject) parsed;
                if (o.has("message")) return o.optString("message");
                if (o.has("error")) return o.optString("error");
            } else if (parsed instanceof String) {
                return (String) parsed;
            }
        } catch (Throwable ignored) {
        }
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed.length() > 140 ? trimmed.substring(0, 140) : trimmed;
    }

    // --- Authentication ---

    public Models.UserProfile login(String email, String password) throws ApiException {
        try {
            JSONObject req = new JSONObject();
            req.put("email", email);
            req.put("password", password);
            HttpResult res = request("POST", "/login", req.toString(), false);
            if (res.code == 200) {
                JSONObject obj = new JSONObject(res.body);
                Models.UserProfile u = new Models.UserProfile();
                u.id = obj.optInt("id", 0);
                u.name = obj.optString("name", email);
                u.email = obj.optString("email", email);
                u.apiToken = obj.optString("api_token", "");
                u.locale = obj.optString("locale", "ar");
                if (u.apiToken == null || u.apiToken.length() == 0 || "null".equals(u.apiToken)) {
                    throw new ApiException(res.code, "Missing api_token in login response", false);
                }
                store.saveUser(u);
                store.setLastEmail(email);
                store.setPublicDashboardCode("");
                return u;
            }
            String err = extractErrorMessage(res.body, res.code);
            if (err.contains("email_not_verified")) {
                throw new ApiException(res.code, I18n.t("err_email_not_verified"), false);
            }
            if (err.contains("invalid_user")) {
                throw new ApiException(res.code, I18n.t("err_invalid_user"), false);
            }
            throw new ApiException(res.code, err, false);
        } catch (ApiException e) {
            throw e;
        } catch (Throwable t) {
            throw new ApiException(0, t.getMessage(), false);
        }
    }

    // --- Apiaries / Locations ---

    public List<Models.Apiary> fetchLocations(boolean allowCacheFallback) throws ApiException {
        try {
            HttpResult res = request("GET", "/locations", null, true);
            if (res.code == 200) {
                store.writeCache("cache_locations.json", res.body);
                return parseLocations(res.body);
            }
            throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
        } catch (ApiException e) {
            if (allowCacheFallback) {
                String cached = store.readCache("cache_locations.json");
                if (cached != null) return parseLocations(cached);
            }
            throw e;
        }
    }

    public List<Models.Apiary> getCachedLocations() {
        String cached = store.readCache("cache_locations.json");
        return cached != null ? parseLocations(cached) : new ArrayList<Models.Apiary>();
    }

    private List<Models.Apiary> parseLocations(String json) {
        List<Models.Apiary> list = new ArrayList<Models.Apiary>();
        try {
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("locations");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    Models.Apiary a = new Models.Apiary();
                    a.id = o.optInt("id");
                    a.name = o.optString("name", "");
                    a.city = o.isNull("city") ? "" : o.optString("city", "");
                    a.countryCode = o.isNull("country_code") ? "" : o.optString("country_code", "");
                    JSONArray h = o.optJSONArray("hives");
                    a.hiveCount = h != null ? h.length() : 0;
                    list.add(a);
                }
            }
        } catch (Throwable ignored) {
        }
        return list;
    }

    // --- Hives ---

    public List<Models.HiveItem> fetchHives(boolean allowCacheFallback) throws ApiException {
        try {
            HttpResult res = request("GET", "/hives", null, true);
            if (res.code == 200) {
                store.writeCache("cache_hives.json", res.body);
                return parseHives(res.body);
            }
            if (res.code == 404) {
                store.writeCache("cache_hives.json", "{\"hives\":[]}");
                return new ArrayList<Models.HiveItem>();
            }
            throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
        } catch (ApiException e) {
            if (allowCacheFallback) {
                String cached = store.readCache("cache_hives.json");
                if (cached != null) return parseHives(cached);
            }
            throw e;
        }
    }

    public List<Models.HiveItem> getCachedHives() {
        String cached = store.readCache("cache_hives.json");
        return cached != null ? parseHives(cached) : new ArrayList<Models.HiveItem>();
    }

    private List<Models.HiveItem> parseHives(String json) {
        List<Models.HiveItem> list = new ArrayList<Models.HiveItem>();
        try {
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("hives");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    Models.HiveItem h = new Models.HiveItem();
                    h.id = o.optInt("id");
                    h.locationId = o.optInt("location_id", 0);
                    h.name = o.optString("name", "");
                    h.locationName = o.isNull("location") ? "" : o.optString("location", "");
                    h.typeName = o.isNull("type") ? "" : o.optString("type", "");
                    h.color = o.isNull("color") ? "#F0A500" : o.optString("color", "#F0A500");
                    if (!o.isNull("attention")) h.attention = o.optInt("attention");
                    if (!o.isNull("impression")) h.impression = o.optInt("impression");
                    h.inspectionCount = o.optInt("inspection_count", 0);
                    h.lastInspectionDate = o.isNull("last_inspection_date") ? "" : o.optString("last_inspection_date", "");

                    JSONObject q = o.optJSONObject("queen");
                    if (q != null) {
                        h.queenColor = q.isNull("color") ? "" : q.optString("color", "");
                        h.queenBirthDate = q.isNull("birth_date") ? "" : q.optString("birth_date", "");
                        h.queenName = q.isNull("name") ? "" : q.optString("name", "");
                    }
                    JSONArray sArr = o.optJSONArray("sensors");
                    if (sArr != null) {
                        for (int j = 0; j < sArr.length(); j++) {
                            h.deviceIds.add(sArr.optInt(j));
                        }
                    }
                    list.add(h);
                }
            }
        } catch (Throwable ignored) {
        }
        return list;
    }

    // --- Devices ---

    public List<Models.DeviceItem> fetchDevices(boolean allowCacheFallback) throws ApiException {
        try {
            HttpResult res = request("GET", "/devices", null, true);
            if (res.code == 200) {
                store.writeCache("cache_devices.json", res.body);
                return parseDevices(res.body);
            }
            if (res.code == 403 || res.code == 404) {
                store.writeCache("cache_devices.json", "[]");
                return new ArrayList<Models.DeviceItem>();
            }
            throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
        } catch (ApiException e) {
            if (allowCacheFallback) {
                String cached = store.readCache("cache_devices.json");
                if (cached != null) return parseDevices(cached);
            }
            throw e;
        }
    }

    public List<Models.DeviceItem> getCachedDevices() {
        String cached = store.readCache("cache_devices.json");
        return cached != null ? parseDevices(cached) : new ArrayList<Models.DeviceItem>();
    }

    private List<Models.DeviceItem> parseDevices(String json) {
        List<Models.DeviceItem> list = new ArrayList<Models.DeviceItem>();
        try {
            String t = json.trim();
            if (!t.startsWith("[")) return list;
            JSONArray arr = new JSONArray(t);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                Models.DeviceItem d = new Models.DeviceItem();
                d.id = o.optInt("id");
                d.hiveId = o.isNull("hive_id") ? 0 : o.optInt("hive_id", 0);
                d.name = o.optString("name", "");
                d.key = o.optString("key", "");
                d.hiveName = o.isNull("hive_name") ? "" : o.optString("hive_name", "");
                d.locationName = o.isNull("location_name") ? "" : o.optString("location_name", "");
                if (!o.isNull("battery_voltage")) d.batteryVoltage = o.optDouble("battery_voltage");
                d.lastMessageReceived = o.isNull("last_message_received") ? "" : o.optString("last_message_received", "");
                d.firmwareVersion = o.isNull("firmware_version") ? "" : o.optString("firmware_version", "");
                if (!o.isNull("measurement_interval_min")) d.measurementIntervalMin = o.optInt("measurement_interval_min");
                list.add(d);
            }
        } catch (Throwable ignored) {
        }
        return list;
    }

    // --- Sensor Last Values & Measurements ---

    public Models.SensorSnapshot fetchLastValues(int deviceId, boolean allowCacheFallback) throws ApiException {
        try {
            HttpResult res = request("GET", "/sensors/lastvalues?id=" + deviceId, null, true);
            if (res.code == 200) {
                store.writeCache("cache_last_" + deviceId + ".json", res.body);
                return parseLastValues(deviceId, res.body);
            }
            if (res.code == 404 || res.code == 500) {
                return null;
            }
            throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
        } catch (ApiException e) {
            if (allowCacheFallback) {
                String cached = store.readCache("cache_last_" + deviceId + ".json");
                if (cached != null) return parseLastValues(deviceId, cached);
            }
            throw e;
        }
    }

    public Models.SensorSnapshot getCachedLastValues(int deviceId) {
        String cached = store.readCache("cache_last_" + deviceId + ".json");
        return cached != null ? parseLastValues(deviceId, cached) : null;
    }

    private Models.SensorSnapshot parseLastValues(int deviceId, String json) {
        try {
            JSONObject o = new JSONObject(json);
            Models.SensorSnapshot s = new Models.SensorSnapshot();
            s.deviceId = deviceId;
            s.weightKg = optDoubleNullable(o, "weight_kg");
            if (s.weightKg == null) s.weightKg = optDoubleNullable(o, "weight_kg_corrected");
            if (s.weightKg == null) s.weightKg = optDoubleNullable(o, "net_weight_kg");
            s.netWeightKg = optDoubleNullable(o, "net_weight_kg");
            s.tempIn = optDoubleNullable(o, "t_i");
            if (s.tempIn == null) s.tempIn = optDoubleNullable(o, "t_0");
            s.tempOut = optDoubleNullable(o, "t");
            if (s.tempOut == null) s.tempOut = optDoubleNullable(o, "t_1");
            s.humidity = optDoubleNullable(o, "h");
            if (s.humidity == null) s.humidity = optDoubleNullable(o, "h_i");
            s.batteryV = optDoubleNullable(o, "bv");
            s.rssi = optDoubleNullable(o, "rssi");
            s.snr = optDoubleNullable(o, "snr");
            s.time = o.isNull("time") ? "" : o.optString("time", "");
            return s;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public Models.SensorSeries fetchMeasurements(int deviceId, String interval, int index, boolean allowCacheFallback) throws ApiException {
        try {
            String tz = URLEncoder.encode(TimeZone.getDefault().getID(), "UTF-8");
            StringBuilder q = new StringBuilder();
            q.append("/sensors/measurements?id=").append(deviceId)
                    .append("&interval=").append(URLEncoder.encode(interval, "UTF-8"))
                    .append("&index=").append(index)
                    .append("&relative_interval=1&weather=0&clean_weight=0")
                    .append("&timezone=").append(tz);
            if (!"hour".equals(interval)) {
                q.append("&timeGroup=").append(URLEncoder.encode(interval, "UTF-8"));
            }

            HttpResult res = request("GET", q.toString(), null, true);
            if (res.code == 200) {
                if (index == 0) {
                    store.writeCache("cache_series_" + deviceId + "_" + interval + ".json", res.body);
                }
                return parseSeries(deviceId, interval, res.body);
            }
            if (res.code == 500 || res.code == 404) {
                // Backend returns 500 "sensor-no-data-error" when no readings exist in the interval
                Models.SensorSeries empty = new Models.SensorSeries();
                empty.deviceId = deviceId;
                empty.interval = interval;
                return empty;
            }
            throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
        } catch (ApiException e) {
            if (allowCacheFallback && index == 0) {
                String cached = store.readCache("cache_series_" + deviceId + "_" + interval + ".json");
                if (cached != null) return parseSeries(deviceId, interval, cached);
            }
            throw e;
        } catch (Throwable t) {
            throw new ApiException(0, t.getMessage(), false);
        }
    }

    private Models.SensorSeries parseSeries(int deviceId, String interval, String json) {
        Models.SensorSeries ser = new Models.SensorSeries();
        ser.deviceId = deviceId;
        ser.interval = interval;
        try {
            JSONObject root = new JSONObject(json);
            ser.resolution = root.optString("resolution", "");
            JSONArray arr = root.optJSONArray("measurements");
            if (arr != null) {
                fillSeriesPoints(ser, arr);
            }
        } catch (Throwable ignored) {
        }
        return ser;
    }

    private void fillSeriesPoints(Models.SensorSeries ser, JSONArray arr) {
        double minW = Double.MAX_VALUE;
        double maxW = -Double.MAX_VALUE;
        double sumW = 0;
        int cntW = 0;
        Double firstW = null;
        Double lastW = null;

        for (int i = 0; i < arr.length(); i++) {
            JSONObject m = arr.optJSONObject(i);
            if (m == null) continue;
            Models.SensorPoint p = new Models.SensorPoint();
            p.time = m.optString("time", "");
            p.weightKg = optDoubleNullable(m, "weight_kg");
            if (p.weightKg == null) p.weightKg = optDoubleNullable(m, "weight_kg_corrected");
            if (p.weightKg == null) p.weightKg = optDoubleNullable(m, "net_weight_kg");
            p.tempIn = optDoubleNullable(m, "t_i");
            if (p.tempIn == null) p.tempIn = optDoubleNullable(m, "t_0");
            p.tempOut = optDoubleNullable(m, "t");
            if (p.tempOut == null) p.tempOut = optDoubleNullable(m, "t_1");
            p.humidity = optDoubleNullable(m, "h");
            if (p.humidity == null) p.humidity = optDoubleNullable(m, "h_i");
            p.batteryV = optDoubleNullable(m, "bv");

            ser.points.add(p);

            if (p.weightKg != null) {
                double w = p.weightKg;
                if (w < minW) minW = w;
                if (w > maxW) maxW = w;
                sumW += w;
                cntW++;
                if (firstW == null) firstW = w;
                lastW = w;
                ser.latestWeight = w;
                ser.latestTime = p.time;
            }
            if (p.tempIn != null) ser.latestTempIn = p.tempIn;
            if (p.tempOut != null) ser.latestTempOut = p.tempOut;
            if (p.humidity != null) ser.latestHumidity = p.humidity;
            if (p.batteryV != null) ser.latestBatteryV = p.batteryV;
        }

        if (cntW > 0) {
            ser.minWeight = minW;
            ser.maxWeight = maxW;
            ser.avgWeight = sumW / cntW;
            if (firstW != null && lastW != null) {
                ser.deltaWeight = lastW - firstW;
            }
        }
    }

    // --- Public Dashboard Mode ---

    public List<Models.HiveItem> fetchPublicDashboardHives(String code) throws ApiException {
        try {
            HttpResult res = request("GET", "/dashboard/" + URLEncoder.encode(code.trim(), "UTF-8"), null, false);
            if (res.code == 200) {
                JSONObject root = new JSONObject(res.body);
                List<Models.HiveItem> list = new ArrayList<Models.HiveItem>();
                JSONArray hives = root.optJSONArray("hives");
                if (hives != null) {
                    for (int i = 0; i < hives.length(); i++) {
                        JSONObject o = hives.optJSONObject(i);
                        if (o == null) continue;
                        Models.HiveItem h = new Models.HiveItem();
                        h.id = o.optInt("id");
                        h.name = o.optString("name", "");
                        h.locationName = root.optString("name", code);
                        h.deviceIds.add(h.id);
                        list.add(h);
                    }
                }
                return list;
            }
            throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
        } catch (ApiException e) {
            throw e;
        } catch (Throwable t) {
            throw new ApiException(0, t.getMessage(), false);
        }
    }

    public Models.SensorSeries fetchPublicDashboardHiveSeries(String code, int hiveId) throws ApiException {
        try {
            HttpResult res = request("GET", "/dashboard/" + URLEncoder.encode(code.trim(), "UTF-8") + "?hive_id=" + hiveId, null, false);
            if (res.code == 200) {
                JSONObject root = new JSONObject(res.body);
                Models.SensorSeries ser = new Models.SensorSeries();
                ser.deviceId = hiveId;
                JSONArray hives = root.optJSONArray("hives");
                if (hives != null && hives.length() > 0) {
                    JSONObject h = hives.optJSONObject(0);
                    ser.interval = h.optString("interval", "day");
                    JSONArray meas = h.optJSONArray("measurements");
                    if (meas != null) fillSeriesPoints(ser, meas);
                }
                return ser;
            }
            throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
        } catch (ApiException e) {
            throw e;
        } catch (Throwable t) {
            throw new ApiException(0, t.getMessage(), false);
        }
    }

    // --- Checklists & Inspections ---

    public Models.ChecklistSpec fetchDefaultChecklist(boolean allowCacheFallback) throws ApiException {
        try {
            HttpResult res = request("GET", "/inspections/lists", null, true);
            if (res.code == 200) {
                store.writeCache("cache_checklist.json", res.body);
                return parseChecklist(res.body);
            }
            throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
        } catch (ApiException e) {
            if (allowCacheFallback) {
                String cached = store.readCache("cache_checklist.json");
                if (cached != null) return parseChecklist(cached);
            }
            throw e;
        }
    }

    public Models.ChecklistSpec getCachedChecklist() {
        String cached = store.readCache("cache_checklist.json");
        return cached != null ? parseChecklist(cached) : null;
    }

    private Models.ChecklistSpec parseChecklist(String json) {
        try {
            JSONObject root = new JSONObject(json);
            JSONObject cl = root.optJSONObject("checklist");
            if (cl == null) {
                JSONArray cls = root.optJSONArray("checklists");
                if (cls != null && cls.length() > 0) cl = cls.optJSONObject(0);
            }
            if (cl == null) return null;

            Models.ChecklistSpec spec = new Models.ChecklistSpec();
            spec.id = cl.optInt("id");
            spec.name = cl.optString("name", "");
            spec.owner = cl.optBoolean("owner", true);

            JSONArray cids = cl.optJSONArray("category_ids");
            if (cids != null) {
                for (int i = 0; i < cids.length(); i++) {
                    spec.categoryIds.add(cids.optInt(i));
                }
            }
            JSONArray cats = cl.optJSONArray("categories");
            if (cats != null) {
                for (int i = 0; i < cats.length(); i++) {
                    Models.ChecklistCategory c = parseCategory(cats.optJSONObject(i));
                    if (c != null) spec.categories.add(c);
                }
            }
            return spec;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Models.ChecklistCategory parseCategory(JSONObject o) {
        if (o == null) return null;
        Models.ChecklistCategory c = new Models.ChecklistCategory();
        c.id = o.optInt("id");
        c.name = o.optString("name", "");
        c.input = o.isNull("input") ? "" : o.optString("input", "");
        c.required = o.optInt("required", 0) == 1 || o.optBoolean("required", false);
        c.description = o.isNull("description") ? "" : o.optString("description", "");
        c.unit = o.isNull("unit") ? "" : o.optString("unit", "");
        c.trans = o.optJSONObject("trans");

        JSONArray children = o.optJSONArray("children");
        if (children != null) {
            for (int i = 0; i < children.length(); i++) {
                Models.ChecklistCategory child = parseCategory(children.optJSONObject(i));
                if (child != null) c.children.add(child);
            }
        }
        return c;
    }

    public List<Models.InspectionSummary> fetchHiveInspections(int hiveId, boolean allowCacheFallback) throws ApiException {
        try {
            HttpResult res = request("GET", "/inspections/hive/" + hiveId + "?locale=" + I18n.getLang(), null, true);
            if (res.code == 200) {
                store.writeCache("cache_inspections_hive_" + hiveId + ".json", res.body);
                return parseHiveInspections(hiveId, res.body);
            }
            if (res.code == 404) {
                return new ArrayList<Models.InspectionSummary>();
            }
            throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
        } catch (ApiException e) {
            if (allowCacheFallback) {
                String cached = store.readCache("cache_inspections_hive_" + hiveId + ".json");
                if (cached != null) return parseHiveInspections(hiveId, cached);
            }
            throw e;
        }
    }

    private List<Models.InspectionSummary> parseHiveInspections(int hiveId, String json) {
        List<Models.InspectionSummary> list = new ArrayList<Models.InspectionSummary>();
        try {
            JSONObject root = new JSONObject(json);
            // CRITICAL: Backend Hive::inspection_items_by_date can return EITHER JSONArray OR paginator JSONObject { data: [...] }
            JSONArray insArr = root.optJSONArray("inspections");
            if (insArr == null) {
                JSONObject insPage = root.optJSONObject("inspections");
                if (insPage != null) {
                    insArr = insPage.optJSONArray("data");
                }
            }
            if (insArr == null) return list;

            Map<Integer, Models.InspectionSummary> byId = new HashMap<Integer, Models.InspectionSummary>();
            for (int i = 0; i < insArr.length(); i++) {
                JSONObject o = insArr.optJSONObject(i);
                if (o == null) continue;
                Models.InspectionSummary sum = new Models.InspectionSummary();
                sum.id = o.optInt("id");
                sum.hiveId = o.optInt("hive_id", hiveId);
                sum.checklistId = o.isNull("checklist_id") ? 0 : o.optInt("checklist_id", 0);
                sum.createdAt = o.optString("created_at", "");
                if (!o.isNull("impression")) sum.impression = o.optInt("impression");
                if (!o.isNull("attention")) sum.attention = o.optInt("attention");
                sum.notes = o.isNull("notes") ? "" : o.optString("notes", "");
                sum.reminder = o.isNull("reminder") ? "" : o.optString("reminder", "");
                sum.reminderDate = o.isNull("reminder_date") ? "" : o.optString("reminder_date", "");
                list.add(sum);
                byId.put(sum.id, sum);
            }

            // Map items_by_date into readable lines per inspection (items[k] aligns positionally with inspections[k])
            JSONArray rows = root.optJSONArray("items_by_date");
            if (rows != null) {
                for (int r = 0; r < rows.length(); r++) {
                    JSONObject row = rows.optJSONObject(r);
                    if (row == null) continue;
                    String rawName = row.optString("name", "");
                    String slug = rawName.toLowerCase(java.util.Locale.US).replace(' ', '_');
                    String mappedName = I18n.taxonomyKey(slug);
                    String name = !mappedName.equals(slug) ? mappedName : rawName;
                    String rowType = row.isNull("type") ? "" : row.optString("type", "");
                    JSONArray items = row.optJSONArray("items");
                    if (items == null) continue;
                    for (int k = 0; k < items.length(); k++) {
                        JSONObject item = items.optJSONObject(k);
                        if (item == null) continue;
                        int insId = item.optInt("inspection_id", 0);
                        Models.InspectionSummary target = insId > 0
                                ? byId.get(insId)
                                : (k < list.size() ? list.get(k) : null);
                        if (target != null) {
                            String val = item.isNull("val") ? item.optString("value", "") : item.optString("val", "");
                            String unit = item.isNull("unit") ? "" : item.optString("unit", "");
                            String type = item.isNull("type") ? rowType : item.optString("type", rowType);
                            if (val != null && val.length() > 0 && !"null".equals(val)) {
                                if ("boolean".equals(type)) {
                                    if ("1".equals(val) || "Yes".equalsIgnoreCase(val) || "true".equalsIgnoreCase(val)) {
                                        val = I18n.t("yes");
                                    } else if ("0".equals(val) || "No".equalsIgnoreCase(val) || "false".equalsIgnoreCase(val)) {
                                        val = I18n.t("no");
                                    }
                                }
                                String line = name + ": " + val + (unit.length() > 0 ? " " + unit : "");
                                target.itemLines.add(line);
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return list;
    }

    public JSONObject fetchInspectionDetail(int inspectionId) throws ApiException {
        HttpResult res = request("GET", "/inspections/" + inspectionId, null, true);
        if (res.code == 200) {
            try {
                return new JSONObject(res.body);
            } catch (Throwable t) {
                throw new ApiException(res.code, t.getMessage(), false);
            }
        }
        throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
    }

    public int storeInspection(JSONObject payload) throws ApiException {
        HttpResult res = request("POST", "/inspections/store", payload.toString(), true);
        if (res.code == 201 || res.code == 200) {
            try {
                return Integer.parseInt(res.body.trim().replace("\"", ""));
            } catch (Throwable ignored) {
                return 1;
            }
        }
        throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
    }

    public void deleteInspection(int inspectionId) throws ApiException {
        HttpResult res = request("DELETE", "/inspections/" + inspectionId, null, true);
        if (res.code >= 200 && res.code < 300) {
            return;
        }
        throw new ApiException(res.code, extractErrorMessage(res.body, res.code), false);
    }

    private static Double optDoubleNullable(JSONObject o, String key) {
        if (o == null || !o.has(key) || o.isNull(key)) return null;
        try {
            double v = o.getDouble(key);
            if (Double.isNaN(v) || Double.isInfinite(v)) return null;
            return v;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
