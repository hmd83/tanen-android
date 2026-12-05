package eu.tanen.app.i18n;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import eu.tanen.app.model.Models;

public final class I18n {
    private static String currentLang = "ar";

    private static final Map<String, String> AR = new HashMap<String, String>();
    private static final Map<String, String> DE = new HashMap<String, String>();
    private static final Map<String, String> EN = new HashMap<String, String>();
    private static final Map<String, String> AR_TAXONOMY = new HashMap<String, String>();
    private static final Map<String, String> DE_TAXONOMY = new HashMap<String, String>();
    private static final Map<String, String> EN_TAXONOMY = new HashMap<String, String>();

    static {
        // --- Arabic ---
        AR.put("app_title", "Tanen");
        AR.put("tab_hives", "الخلايا");
        AR.put("tab_weight", "الوزن");
        AR.put("tab_inspect", "الفحص");
        AR.put("tab_settings", "الإعدادات");
        AR.put("lang_name", "العربية");
        AR.put("refresh", "تحديث");
        AR.put("online_tls", "TLS 1.3");
        AR.put("online_http", "متصل");
        AR.put("offline_mode", "دون اتصال");
        AR.put("pending_sync_pill", "معلّق: ");

        // Hints & Help
        AR.put("close_hint", "إغلاق ×");
        AR.put("about_btn", "؟ عن التطبيق");
        AR.put("hint_hold_tip", "\n\nتلميح: ثبّت إصبعك على أي قياس أو زر لعرض شرحه دون ملء الشاشة بالنصوص.");
        AR.put("hint_login", "سجّل دخولك بحساب منصة طنين أو أدخل رمز اللوحة العامة. يمكنك فحص اتصال التشفير TLS 1.3 لخادم api.tanen.eu قبل الدخول.");
        AR.put("hint_hives", "يعرض خلاياك ووزن الميزان والحرارة والبطارية فوراً.\n• زر «الوزن» (برتقالي): مراقبة الميزان والرسم البياني.\n• زر «الفحص»: تسجيل أو مراجعة الفحص.\n• اسحب الشاشة للأسفل لتحديث البيانات.");
        AR.put("hint_weight", "يعرض الوزن الكلي بالكيلوجرام ومقدار التغيّر، وبجانبه حرارة الحضنة والخارج والرطوبة والبطارية.\nاضغط مطولاً على أي بطاقة لعرض وقت آخر قراءة والتفاصيل.\n• اسحب الشاشة للأسفل لتحديث البيانات.");
        AR.put("hint_chart", "اختر الفترة (ساعة / يوم / أسبوع / شهر / سنة) وفعّل «\u200E°C\u200E» لإظهار منحنى الحرارة مع الوزن.\nالمس الرسم أو اسحب إصبعك أفقياً لقراءة أي نقطة.");
        AR.put("hint_inspect", "يُضبط تاريخ اليوم والوقت الحالي تلقائياً (اضغط على التاريخ أو الوقت لتغييره).\nاختر التقييم السريع أو افتح أي قسم من قائمة الفحص ثم اضغط «حفظ الفحص».");
        AR.put("ok_btn", "موافق");
        AR.put("pick_date_lbl", "اختر تاريخ الفحص");
        AR.put("pick_time_lbl", "اختر وقت الفحص");
        AR.put("reminder_date_pick", "تاريخ التذكير ▼");
        AR.put("hint_settings", "إدارة الحساب وعنوان الخادم، تبديل اللغة، وحفظ المناحل وقوائم الفحص للعمل دون إنترنت مع فحص تشفير TLS 1.3.");
        AR.put("hint_hero_weight", "آخر وزن مقاس للخلية بالكيلوجرام مع صافي التغيّر خلال الفترة المحددة.");
        AR.put("hint_brood_temp", "درجة حرارة عش الحضنة الداخلية (°C).");
        AR.put("hint_ambient_temp", "درجة حرارة الهواء الخارجي في المنحل (°C).");
        AR.put("hint_humidity", "نسبة الرطوبة المقاسة (%).");
        AR.put("hint_battery", "جهد بطارية وحدة الإرسال TanenBase بالفولت (V).");
        AR.put("hint_impression", "الانطباع العام عن قوة وحالة الطائفة: 3 ممتاز · 2 متوسط · 1 ضعيف.");
        AR.put("hint_attention", "حدّد «متابعة !» لتمييز الخلية بأنها تحتاج تدخلاً أو زيارة عاجلة.");
        AR.put("hint_status_online", "متصل بالمنصة عبر اتصال آمن.");
        AR.put("hint_status_offline", "لا يوجد اتصال حالياً — يعرض التطبيق البيانات المحفوظة محلياً ويمكن حفظ الفحوصات في قائمة الانتظار.");
        AR.put("hint_server", "عنوان خادم Tanen أو BEEP API (الافتراضي: https://api.tanen.eu أو https://api.beep.nl).");
        AR.put("hint_public_code", "إذا كان لديك رمز مشاركة عام يمكنك عرض أوزان الخلايا للقراءة فقط دون كلمة مرور.");

        // Login
        AR.put("login_title", "تسجيل الدخول");
        AR.put("login_sub", "واجهة ميدانية سريعة للتابلت");
        AR.put("server_url", "عنوان الخادم (API)");
        AR.put("email", "البريد الإلكتروني");
        AR.put("password", "كلمة المرور");
        AR.put("sign_in", "تسجيل الدخول");
        AR.put("signing_in", "جارٍ الدخول...");
        AR.put("public_code_title", "رمز اللوحة العامة");
        AR.put("public_code_hint", "رمز عام");
        AR.put("open_public_dashboard", "اللوحة العامة");
        AR.put("test_tls", "فحص TLS 1.3");
        AR.put("testing_tls", "جارٍ الفحص...");
        AR.put("tls_ok", "نجح اتصال TLS 1.3!");
        AR.put("tls_fail", "تعذّر الاتصال بالخادم:");
        AR.put("err_empty_credentials", "يرجى إدخال البريد الإلكتروني وكلمة المرور");
        AR.put("err_invalid_user", "بيانات الدخول غير صحيحة");
        AR.put("err_email_not_verified", "البريد الإلكتروني غير مفعّل بعد");
        AR.put("err_https_required", "لأمان بياناتك يُسمح باتصال HTTPS المشفّر فقط");
        AR.put("err_network", "تعذّر الوصول إلى الخادم — يتم استخدام البيانات المحفوظة محلياً إن وُجدت");

        // Hives panel
        AR.put("hives_title", "الخلايا والمناحل");
        AR.put("all_apiaries", "الكل");
        AR.put("no_hives", "لا توجد خلايا مسجّلة.");
        AR.put("needs_attention", "!");
        AR.put("btn_weight", "الوزن");
        AR.put("btn_inspect", "الفحص");
        AR.put("no_sensor", "بدون ميزان");
        AR.put("last_reading", "آخر قراءة:");
        AR.put("updated_prefix", "آخر تحديث: ");
        AR.put("last_inspect_prefix", "آخر فحص: ");
        AR.put("no_update_yet", "لا يوجد تحديث بعد");
        AR.put("time_just_now", "الآن");
        AR.put("inspections_count", "فحصاً");

        // Weight panel
        AR.put("weight_title", "الوزن والقياسات");
        AR.put("select_hive_device", "اختر الخلية / الميزان:");
        AR.put("current_weight", "الوزن الحالي");
        AR.put("unit_kg", "كجم");
        AR.put("brood_temp", "\u200Fحرارة الحضنة (\u200E°C\u200E)");
        AR.put("ambient_temp", "\u200Fحرارة الخارج (\u200E°C\u200E)");
        AR.put("brood_tag", "حضنة");
        AR.put("ambient_tag", "خارج");
        AR.put("humidity", "الرطوبة (%)");
        AR.put("battery", "البطارية (V)");
        AR.put("int_hour", "ساعة");
        AR.put("int_day", "يوم");
        AR.put("int_week", "أسبوع");
        AR.put("int_month", "شهر");
        AR.put("int_year", "سنة");
        AR.put("prev_period", "السابق");
        AR.put("next_period", "التالي");
        AR.put("now_period", "الآن");
        AR.put("toggle_temp_overlay", "\u200E°C\u200E");
        AR.put("min_lbl", "↓");
        AR.put("max_lbl", "↑");
        AR.put("avg_lbl", "Ø");
        AR.put("change_lbl", "Δ:");
        AR.put("no_chart_data", "لا توجد قراءات في هذه الفترة");
        AR.put("touch_chart_hint", "المس الرسم لأي نقطة");
        AR.put("loading_data", "جارٍ التحميل...");

        // Inspect panel
        AR.put("inspect_new_tab", "فحص جديد");
        AR.put("inspect_history_tab", "السجل");
        AR.put("select_hive", "الخلية:");
        AR.put("inspection_date", "التاريخ والوقت");
        AR.put("btn_now", "الآن");
        AR.put("btn_minus_1h", "\u200E-1\u200Eس");
        AR.put("btn_minus_1d", "\u200E-1\u200Eي");
        AR.put("general_assessment", "التقييم السريع");
        AR.put("impression_lbl", "الانطباع العام");
        AR.put("imp_good", "ممتاز");
        AR.put("imp_avg", "متوسط");
        AR.put("imp_poor", "ضعيف");
        AR.put("attention_lbl", "حالة المتابعة");
        AR.put("att_ok", "مستقرة ✓");
        AR.put("att_warn", "متابعة !");
        AR.put("notes_toggle", "+ ملاحظات / تذكير");
        AR.put("notes_toggle_open", "− ملاحظات / تذكير");
        AR.put("notes_lbl", "ملاحظات");
        AR.put("notes_hint", "ملاحظات الفحص...");
        AR.put("reminder_lbl", "تذكير");
        AR.put("reminder_hint", "تذكير للزيارة القادمة");
        AR.put("reminder_date_lbl", "YYYY-MM-DD HH:mm");
        AR.put("checklist_sections", "قائمة الفحص");
        AR.put("checklist_empty", "لا توجد بنود — احفظ التقييم والملاحظات مباشرة.");
        AR.put("filled_count", "");
        AR.put("yes", "نعم");
        AR.put("no", "لا");
        AR.put("clear", "مسح");
        AR.put("choose_option", "اختر");
        AR.put("save_inspection", "حفظ الفحص");
        AR.put("update_inspection", "تحديث الفحص");
        AR.put("cancel_edit", "إلغاء");
        AR.put("saving", "جارٍ الحفظ...");
        AR.put("saved_online", "تم حفظ الفحص في المنصة بنجاح!");
        AR.put("saved_offline", "تم الحفظ محلياً — سيُرفع عند توفر الاتصال");
        AR.put("sync_pending_btn", "مزامنة");
        AR.put("sync_done", "تمت المزامنة: ");
        AR.put("pending_badge", "بانتظار الرفع");
        AR.put("edit_btn", "تعديل");
        AR.put("delete_btn", "حذف");
        AR.put("confirm_delete", "هل تريد حذف هذا الفحص نهائياً؟");
        AR.put("no_inspections", "لا توجد فحوصات مسجلة.");
        AR.put("editing_banner", "تعديل الفحص #");

        // Settings panel
        AR.put("settings_title", "الإعدادات");
        AR.put("account_card", "الحساب والخادم");
        AR.put("user_lbl", "");
        AR.put("public_mode_lbl", "كود:");
        AR.put("language_card", "اللغة");
        AR.put("offline_sync_card", "البيانات المحلية");
        AR.put("prefetch_btn", "حفظ دون إنترنت");
        AR.put("prefetch_ok", "تم حفظ المناحل والخلايا وقوائم الفحص محلياً.");
        AR.put("tls_card", "TLS 1.3 (Conscrypt)");
        AR.put("about_card", "عن التطبيق والترخيص");
        AR.put("about_text", "واجهة أندرويد أصلية خفيفة وآمنة لمنصة طنين (github.com/hmd83/tanen-platform) بهوية tanen.eu عالية التباين.\nإصدار شامل للهواتف والأجهزة اللوحية (Android 5.0–16، API 21–36، معماريات arm64/armeabi-v7a/x86/x86_64) مع تشفير AndroidKeyStore AES-GCM ومحرك Conscrypt TLS 1.3 دون أي خدمات خلفية.\nمتوافق مع tanen.eu و beep.nl.\nالترخيص: Apache License 2.0.");
        AR.put("sign_out", "تسجيل الخروج");
        AR.put("public_view_no_inspect", "وضع اللوحة العامة (قراءة فقط).");
        AR.put("cache_summary_hives", "الخلايا:");
        AR.put("cache_summary_scales", "الموازين:");
        AR.put("cache_summary_pending", "معلّق:");

        // --- German ---
        DE.put("app_title", "Tanen");
        DE.put("tab_hives", "Völker");
        DE.put("tab_weight", "Gewicht");
        DE.put("tab_inspect", "Durchsicht");
        DE.put("tab_settings", "Einstellungen");
        DE.put("lang_name", "DE");
        DE.put("refresh", "Aktualisieren");
        DE.put("online_tls", "TLS 1.3");
        DE.put("online_http", "Online");
        DE.put("offline_mode", "Offline");
        DE.put("pending_sync_pill", "Ausstehend: ");

        DE.put("close_hint", "Schließen ×");
        DE.put("about_btn", "? Info");
        DE.put("hint_hold_tip", "\n\nTipp: Finger länger auf ein Element oder Messwert halten für Details.");
        DE.put("hint_login", "Mit Tanen-Konto anmelden oder öffentlichen Code nutzen. TLS 1.3 Verbindung zu api.tanen.eu lässt sich direkt testen.");
        DE.put("hint_hives", "Zeigt Völker und aktuelle Sensordaten.\n• Waage: Gewicht & Verlaufskurve öffnen.\n• Durchsicht: Kontrolle erfassen.\n• Zum Aktualisieren nach unten ziehen.");
        DE.put("hint_weight", "Gesamtgewicht, Temperatur, Feuchte und Batteriespannung. Karte gedrückt halten für Zeitstempel.\n• Zum Aktualisieren nach unten ziehen.");
        DE.put("hint_chart", "Zeitraum wählen und Temp °C einblenden. Diagramm berühren oder horizontal ziehen für Einzelwerte.");
        DE.put("hint_inspect", "Heutiges Datum und aktuelle Uhrzeit sind automatisch gesetzt (zum Ändern Datum oder Zeit antippen).\nSchnellbewertung wählen oder Checkliste öffnen und speichern.");
        DE.put("ok_btn", "OK");
        DE.put("pick_date_lbl", "Datum wählen");
        DE.put("pick_time_lbl", "Uhrzeit wählen");
        DE.put("reminder_date_pick", "Datum ▼");
        DE.put("hint_settings", "Konto, Server-URL, Sprache, Offline-Cache und TLS 1.3 Diagnose.");
        DE.put("hint_hero_weight", "Letztes gemessenes Stockgewicht in kg und Veränderung im Zeitraum.");
        DE.put("hint_brood_temp", "Brutraumtemperatur (°C).");
        DE.put("hint_ambient_temp", "Außentemperatur (°C).");
        DE.put("hint_humidity", "Relative Luftfeuchte (%).");
        DE.put("hint_battery", "Batteriespannung des TanenBase-Geräts (V).");
        DE.put("hint_impression", "Gesamteindruck: 3 Gut · 2 Mittel · 1 Schwach.");
        DE.put("hint_attention", "Achtung ! markiert das Volk für eine dringende Kontrolle.");
        DE.put("hint_status_online", "Verbunden über verschlüsselte Verbindung.");
        DE.put("hint_status_offline", "Keine Verbindung — lokale Daten aktiv, Durchsichten werden gepuffert.");
        DE.put("hint_server", "Tanen- oder BEEP-API-Adresse (Standard: https://api.tanen.eu oder https://api.beep.nl).");
        DE.put("hint_public_code", "Öffentlicher Lese-Code zur Anzeige ohne Passwort.");

        DE.put("login_title", "Anmelden");
        DE.put("login_sub", "Schnelle, sichere Android-Oberfläche");
        DE.put("server_url", "Server-URL (API)");
        DE.put("email", "E-Mail");
        DE.put("password", "Passwort");
        DE.put("sign_in", "Anmelden");
        DE.put("signing_in", "Anmeldung...");
        DE.put("public_code_title", "Öffentlicher Code");
        DE.put("public_code_hint", "Code (z. B. ABC123)");
        DE.put("open_public_dashboard", "Öffnen");
        DE.put("test_tls", "TLS 1.3 Test");
        DE.put("testing_tls", "Teste TLS...");
        DE.put("tls_ok", "TLS 1.3 erfolgreich!");
        DE.put("tls_fail", "Verbindung fehlgeschlagen:");
        DE.put("err_empty_credentials", "Bitte E-Mail und Passwort eingeben");
        DE.put("err_invalid_user", "Unbekannter Benutzer oder falsches Passwort");
        DE.put("err_email_not_verified", "E-Mail noch nicht bestätigt");
        DE.put("err_https_required", "Aus Sicherheitsgründen ist nur verschlüsseltes HTTPS erlaubt");
        DE.put("err_network", "Server nicht erreichbar — Offline-Cache wird genutzt");

        DE.put("hives_title", "Bienenstände & Völker");
        DE.put("all_apiaries", "Alle");
        DE.put("no_hives", "Keine Völker.");
        DE.put("needs_attention", "!");
        DE.put("btn_weight", "Waage");
        DE.put("btn_inspect", "Durchsicht");
        DE.put("no_sensor", "Kein Sensor");
        DE.put("last_reading", "Letzte Messung:");
        DE.put("updated_prefix", "Aktualisiert: ");
        DE.put("last_inspect_prefix", "Letzte Durchsicht: ");
        DE.put("no_update_yet", "Noch keine Daten");
        DE.put("time_just_now", "gerade eben");
        DE.put("inspections_count", "Durchsichten");

        DE.put("weight_title", "Waage & Messwerte");
        DE.put("select_hive_device", "Volk / TanenBase:");
        DE.put("current_weight", "Aktuelles Gewicht");
        DE.put("unit_kg", "kg");
        DE.put("brood_temp", "Brut-Temp. (°C)");
        DE.put("ambient_temp", "Außen-Temp. (°C)");
        DE.put("brood_tag", "Brut");
        DE.put("ambient_tag", "Außen");
        DE.put("humidity", "Feuchte (%)");
        DE.put("battery", "Batterie (V)");
        DE.put("int_hour", "Std");
        DE.put("int_day", "Tag");
        DE.put("int_week", "Woche");
        DE.put("int_month", "Monat");
        DE.put("int_year", "Jahr");
        DE.put("prev_period", "Zurück");
        DE.put("next_period", "Vor");
        DE.put("now_period", "Jetzt");
        DE.put("toggle_temp_overlay", "Temp °C");
        DE.put("min_lbl", "↓");
        DE.put("max_lbl", "↑");
        DE.put("avg_lbl", "Ø");
        DE.put("change_lbl", "Δ:");
        DE.put("no_chart_data", "Keine Messwerte");
        DE.put("touch_chart_hint", "Diagramm berühren");
        DE.put("loading_data", "Lädt...");

        DE.put("inspect_new_tab", "Neu");
        DE.put("inspect_history_tab", "Verlauf");
        DE.put("select_hive", "Volk:");
        DE.put("inspection_date", "Datum & Uhrzeit");
        DE.put("btn_now", "Jetzt");
        DE.put("btn_minus_1h", "-1h");
        DE.put("btn_minus_1d", "-1d");
        DE.put("general_assessment", "Schnellbewertung");
        DE.put("impression_lbl", "Gesamteindruck");
        DE.put("imp_good", "Gut");
        DE.put("imp_avg", "Mittel");
        DE.put("imp_poor", "Schwach");
        DE.put("attention_lbl", "Achtung erforderlich?");
        DE.put("att_ok", "Stabil ✓");
        DE.put("att_warn", "Achtung !");
        DE.put("notes_toggle", "+ Notiz / Erinnerung");
        DE.put("notes_toggle_open", "− Notiz / Erinnerung");
        DE.put("notes_lbl", "Notizen");
        DE.put("notes_hint", "Notizen...");
        DE.put("reminder_lbl", "Erinnerung");
        DE.put("reminder_hint", "Erinnerung (optional)");
        DE.put("reminder_date_lbl", "YYYY-MM-DD HH:mm");
        DE.put("checklist_sections", "Checkliste");
        DE.put("checklist_empty", "Keine Checkliste — Eindruck/Notizen direkt speichern.");
        DE.put("filled_count", "");
        DE.put("yes", "Ja");
        DE.put("no", "Nein");
        DE.put("clear", "Leeren");
        DE.put("choose_option", "Wählen");
        DE.put("save_inspection", "Durchsicht speichern");
        DE.put("update_inspection", "Aktualisieren");
        DE.put("cancel_edit", "Abbrechen");
        DE.put("saving", "Speichern...");
        DE.put("saved_online", "Durchsicht gespeichert!");
        DE.put("saved_offline", "Lokal gespeichert — wird später synchronisiert");
        DE.put("sync_pending_btn", "Senden");
        DE.put("sync_done", "Synchronisiert: ");
        DE.put("pending_badge", "Ausstehend");
        DE.put("edit_btn", "Bearbeiten");
        DE.put("delete_btn", "Löschen");
        DE.put("confirm_delete", "Durchsicht wirklich löschen?");
        DE.put("no_inspections", "Noch keine Durchsichten.");
        DE.put("editing_banner", "Durchsicht #");

        DE.put("settings_title", "Einstellungen");
        DE.put("account_card", "Konto & Server");
        DE.put("user_lbl", "");
        DE.put("public_mode_lbl", "Code:");
        DE.put("language_card", "Sprache");
        DE.put("offline_sync_card", "Offline-Daten");
        DE.put("prefetch_btn", "Offline sichern");
        DE.put("prefetch_ok", "Daten lokal zwischengespeichert.");
        DE.put("tls_card", "TLS 1.3 (Conscrypt)");
        DE.put("about_card", "Über & Lizenz");
        DE.put("about_text", "Schneller, sicherer Android-Client für github.com/hmd83/tanen-platform im tanen.eu-Design.\nUniversal-Version für alle Geräte (Android 5.0–16, API 21–36, arm64/armeabi-v7a/x86/x86_64) mit AndroidKeyStore-Verschlüsselung, reinem HTTPS und Conscrypt TLS 1.3.\nKompatibel mit tanen.eu und beep.nl.\nLizenz: Apache License 2.0.");
        DE.put("sign_out", "Abmelden");
        DE.put("public_view_no_inspect", "Öffentlicher Lese-Modus.");
        DE.put("cache_summary_hives", "Völker:");
        DE.put("cache_summary_scales", "Waagen:");
        DE.put("cache_summary_pending", "Offen:");

        // --- English ---
        EN.put("app_title", "Tanen");
        EN.put("tab_hives", "Hives");
        EN.put("tab_weight", "Weight");
        EN.put("tab_inspect", "Inspect");
        EN.put("tab_settings", "Settings");
        EN.put("lang_name", "EN");
        EN.put("refresh", "Refresh");
        EN.put("online_tls", "TLS 1.3");
        EN.put("online_http", "Online");
        EN.put("offline_mode", "Offline");
        EN.put("pending_sync_pill", "Queued: ");

        EN.put("close_hint", "Close ×");
        EN.put("about_btn", "? About");
        EN.put("hint_hold_tip", "\n\nTip: Press & hold any reading, card, or control for an instant explanation.");
        EN.put("hint_login", "Sign in with your Tanen Platform account or open a public code. Use TLS 1.3 Test to verify encrypted connection.");
        EN.put("hint_hives", "Displays hives with latest scale measurements.\n• Weight: live gauge & time-series chart.\n• Inspect: record & review colony checks.\n• Pull down to refresh data.");
        EN.put("hint_weight", "Live hive weight, period change, brood/ambient temperatures, humidity, and battery voltage. Hold any card for timestamp.\n• Pull down to refresh data.");
        EN.put("hint_chart", "Select interval and toggle Temp °C overlay. Touch or drag horizontally on chart to inspect exact values.");
        EN.put("hint_inspect", "Today's date and current time are selected by default (tap date or time to change).\nChoose quick assessment or open checklist sections and tap Save.");
        EN.put("ok_btn", "OK");
        EN.put("pick_date_lbl", "Select Inspection Date");
        EN.put("pick_time_lbl", "Select Inspection Time");
        EN.put("reminder_date_pick", "Date ▼");
        EN.put("hint_settings", "Account, server URL, language, offline cache prefetch, and Conscrypt TLS 1.3 diagnostics.");
        EN.put("hint_hero_weight", "Latest hive weight in kg and change across the active interval.");
        EN.put("hint_brood_temp", "Internal brood nest temperature (°C).");
        EN.put("hint_ambient_temp", "Outside ambient air temperature (°C).");
        EN.put("hint_humidity", "Measured relative humidity (%).");
        EN.put("hint_battery", "TanenBase device battery voltage (V).");
        EN.put("hint_impression", "Colony impression: 3 Good · 2 Average · 1 Poor.");
        EN.put("hint_attention", "Mark Alert ! if this hive needs urgent follow-up.");
        EN.put("hint_status_online", "Connected over encrypted API link.");
        EN.put("hint_status_offline", "Offline — showing cached data and queuing new inspections locally.");
        EN.put("hint_server", "Tanen or BEEP API server URL (default: https://api.tanen.eu or https://api.beep.nl).");
        EN.put("hint_public_code", "Read-only public dashboard share code.");

        EN.put("login_title", "Sign in");
        EN.put("login_sub", "Fast, secure Android field client");
        EN.put("server_url", "Server URL (API)");
        EN.put("email", "Email");
        EN.put("password", "Password");
        EN.put("sign_in", "Sign in");
        EN.put("signing_in", "Signing in...");
        EN.put("public_code_title", "Public Code");
        EN.put("public_code_hint", "Code (e.g. ABC123)");
        EN.put("open_public_dashboard", "Open");
        EN.put("test_tls", "TLS 1.3 Test");
        EN.put("testing_tls", "Testing TLS...");
        EN.put("tls_ok", "TLS 1.3 connected!");
        EN.put("tls_fail", "Connection failed:");
        EN.put("err_empty_credentials", "Please enter email and password");
        EN.put("err_invalid_user", "Invalid email or password");
        EN.put("err_email_not_verified", "Email is not verified yet");
        EN.put("err_https_required", "For security, only encrypted HTTPS connections are allowed");
        EN.put("err_network", "Server unreachable — using offline cache where available");

        EN.put("hives_title", "Apiaries & Hives");
        EN.put("all_apiaries", "All");
        EN.put("no_hives", "No hives found.");
        EN.put("needs_attention", "!");
        EN.put("btn_weight", "Weight");
        EN.put("btn_inspect", "Inspect");
        EN.put("no_sensor", "No scale");
        EN.put("last_reading", "Last reading:");
        EN.put("updated_prefix", "Updated ");
        EN.put("last_inspect_prefix", "Last check: ");
        EN.put("no_update_yet", "No updates yet");
        EN.put("time_just_now", "just now");
        EN.put("inspections_count", "checks");

        EN.put("weight_title", "Weight & Sensors");
        EN.put("select_hive_device", "Select Hive / Scale:");
        EN.put("current_weight", "Current Weight");
        EN.put("unit_kg", "kg");
        EN.put("brood_temp", "Brood Temp (°C)");
        EN.put("ambient_temp", "Outside Temp (°C)");
        EN.put("brood_tag", "Brood");
        EN.put("ambient_tag", "Out");
        EN.put("humidity", "Humidity (%)");
        EN.put("battery", "Battery (V)");
        EN.put("int_hour", "Hour");
        EN.put("int_day", "Day");
        EN.put("int_week", "Week");
        EN.put("int_month", "Month");
        EN.put("int_year", "Year");
        EN.put("prev_period", "Prev");
        EN.put("next_period", "Next");
        EN.put("now_period", "Now");
        EN.put("toggle_temp_overlay", "Temp °C");
        EN.put("min_lbl", "↓");
        EN.put("max_lbl", "↑");
        EN.put("avg_lbl", "Ø");
        EN.put("change_lbl", "Δ:");
        EN.put("no_chart_data", "No readings in period");
        EN.put("touch_chart_hint", "Touch chart for point");
        EN.put("loading_data", "Loading...");

        EN.put("inspect_new_tab", "New");
        EN.put("inspect_history_tab", "History");
        EN.put("select_hive", "Hive:");
        EN.put("inspection_date", "Date & Time");
        EN.put("btn_now", "Now");
        EN.put("btn_minus_1h", "-1h");
        EN.put("btn_minus_1d", "-1d");
        EN.put("general_assessment", "Quick Assessment");
        EN.put("impression_lbl", "Overall Impression");
        EN.put("imp_good", "Good");
        EN.put("imp_avg", "Average");
        EN.put("imp_poor", "Poor");
        EN.put("attention_lbl", "Urgent follow-up");
        EN.put("att_ok", "Stable ✓");
        EN.put("att_warn", "Alert !");
        EN.put("notes_toggle", "+ Notes / Reminder");
        EN.put("notes_toggle_open", "− Notes / Reminder");
        EN.put("notes_lbl", "Notes");
        EN.put("notes_hint", "Notes...");
        EN.put("reminder_lbl", "Reminder");
        EN.put("reminder_hint", "Next visit reminder");
        EN.put("reminder_date_lbl", "YYYY-MM-DD HH:mm");
        EN.put("checklist_sections", "Checklist");
        EN.put("checklist_empty", "No checklist loaded — notes & impression can still be saved.");
        EN.put("filled_count", "");
        EN.put("yes", "Yes");
        EN.put("no", "No");
        EN.put("clear", "Clear");
        EN.put("choose_option", "Select");
        EN.put("save_inspection", "Save Inspection");
        EN.put("update_inspection", "Update");
        EN.put("cancel_edit", "Cancel");
        EN.put("saving", "Saving...");
        EN.put("saved_online", "Inspection saved!");
        EN.put("saved_offline", "Saved offline — will sync when online");
        EN.put("sync_pending_btn", "Sync");
        EN.put("sync_done", "Synced: ");
        EN.put("pending_badge", "Pending sync");
        EN.put("edit_btn", "Edit");
        EN.put("delete_btn", "Delete");
        EN.put("confirm_delete", "Delete this inspection permanently?");
        EN.put("no_inspections", "No inspections yet.");
        EN.put("editing_banner", "Inspection #");

        EN.put("settings_title", "Settings");
        EN.put("account_card", "Account & Server");
        EN.put("user_lbl", "");
        EN.put("public_mode_lbl", "Code:");
        EN.put("language_card", "Language");
        EN.put("offline_sync_card", "Offline Cache");
        EN.put("prefetch_btn", "Save Offline");
        EN.put("prefetch_ok", "All field data cached offline.");
        EN.put("tls_card", "TLS 1.3 (Conscrypt)");
        EN.put("about_card", "About & License");
        EN.put("about_text", "Fast, hardened Android client for github.com/hmd83/tanen-platform using tanen.eu high-contrast styling.\nUniversal build for phones & tablets (Android 5.0–16, API 21–36, arm64/armeabi-v7a/x86/x86_64) with AndroidKeyStore AES-GCM encryption, HTTPS-only policy, Conscrypt TLS 1.3, and zero background services.\nCompatible with tanen.eu and beep.nl.\nLicense: Apache License 2.0.");
        EN.put("sign_out", "Sign out");
        EN.put("public_view_no_inspect", "Read-only public dashboard mode.");
        EN.put("cache_summary_hives", "Hives:");
        EN.put("cache_summary_scales", "Scales:");
        EN.put("cache_summary_pending", "Queued:");

        // --- Embedded Arabic Taxonomy fallback (from TanenArabicSeeder.php) ---
        AR_TAXONOMY.put("traditional", "تقليدي");
        AR_TAXONOMY.put("modern", "حديث");
        AR_TAXONOMY.put("mating_hive", "نويات التلقيح");
        AR_TAXONOMY.put("custom", "مخصص");
        AR_TAXONOMY.put("langstroth", "لانجستروث");
        AR_TAXONOMY.put("dadant", "دادانت");
        AR_TAXONOMY.put("zander", "زاندر");
        AR_TAXONOMY.put("deutsch_normalmass", "DNM ألماني");
        AR_TAXONOMY.put("beep", "TanenBase");
        AR_TAXONOMY.put("bee_colony", "طائفة النحل");
        AR_TAXONOMY.put("brood", "الحضنة");
        AR_TAXONOMY.put("status", "الحالة");
        AR_TAXONOMY.put("eggs", "بيض");
        AR_TAXONOMY.put("larvae", "يرقات");
        AR_TAXONOMY.put("pupae", "عذارى (حضنة مغلقة)");
        AR_TAXONOMY.put("all_stages", "جميع المراحل");
        AR_TAXONOMY.put("size", "الحجم / القوة");
        AR_TAXONOMY.put("colony_size", "قوة الطائفة (إطارات النحل)");
        AR_TAXONOMY.put("frames_with_bees", "إطارات مغطاة بالنحل");
        AR_TAXONOMY.put("pattern_consistency", "تجانس نمط الحضنة");
        AR_TAXONOMY.put("queen", "الملكة");
        AR_TAXONOMY.put("presence", "وجود الملكة");
        AR_TAXONOMY.put("cells", "بيوت ملكية");
        AR_TAXONOMY.put("queen_cup", "كؤوس ملكية");
        AR_TAXONOMY.put("number", "العدد");
        AR_TAXONOMY.put("removed_all", "تمت إزالة الكل");
        AR_TAXONOMY.put("swarm_cell", "بيوت تطريد");
        AR_TAXONOMY.put("supercedure_cell", "بيوت إحلال");
        AR_TAXONOMY.put("emergency_cell", "بيوت طوارئ");
        AR_TAXONOMY.put("amount_removed_cells", "البيوت المُزالة");
        AR_TAXONOMY.put("remaining_cells", "البيوت المتبقية");
        AR_TAXONOMY.put("notes", "ملاحظة");
        AR_TAXONOMY.put("introduction", "إدخال ملكة");
        AR_TAXONOMY.put("reason", "السبب الرئيسي");
        AR_TAXONOMY.put("original_queen_bee_was_intentionally_removed", "تمت إزالة الملكة الأصلية عمداً");
        AR_TAXONOMY.put("original_queen_bee_was_missing", "كانت الملكة الأصلية مفقودة");
        AR_TAXONOMY.put("queen_bee_improvement", "تحسين السلالة / الملكة");
        AR_TAXONOMY.put("method", "الطريقة");
        AR_TAXONOMY.put("queen_cage", "قفص ملكات");
        AR_TAXONOMY.put("queen_cell", "بيت ملكي");
        AR_TAXONOMY.put("splitting_colony", "تقسيم الطائفة");
        AR_TAXONOMY.put("colony_split", "تم تقسيم الطائفة");
        AR_TAXONOMY.put("uniting_colonies", "ضم الطوائف");
        AR_TAXONOMY.put("colony_united", "تم ضم الطائفة");
        AR_TAXONOMY.put("(news)paper method", "طريقة ورق الجرائد");
        AR_TAXONOMY.put("united_hive_name", "اسم الخلية المضمومة معها");
        AR_TAXONOMY.put("loss", "الفقد / الخسارة");
        AR_TAXONOMY.put("dead_bees", "نحل ميت");
        AR_TAXONOMY.put("count_of_dead_bees", "عدد النحل الميت");
        AR_TAXONOMY.put("type", "النوع");
        AR_TAXONOMY.put("drones", "ذكور");
        AR_TAXONOMY.put("worker_bees", "شغالات");
        AR_TAXONOMY.put("location", "الموقع");
        AR_TAXONOMY.put("in_hive", "داخل الخلية");
        AR_TAXONOMY.put("below_hive", "أسفل الخلية");
        AR_TAXONOMY.put("in_front_of_hive", "أمام الخلية");
        AR_TAXONOMY.put("colony_loss", "فقدان الطائفة");
        AR_TAXONOMY.put("food", "الغذاء");
        AR_TAXONOMY.put("stock", "المخزون");
        AR_TAXONOMY.put("honey", "عسل");
        AR_TAXONOMY.put("number_of_frames", "عدد الإطارات");
        AR_TAXONOMY.put("pollen", "حبوب اللقاح");
        AR_TAXONOMY.put("feeding", "التغذية");
        AR_TAXONOMY.put("pollen_substitute", "بديل حبوب اللقاح");
        AR_TAXONOMY.put("inverted_beet_sugar_syrup", "شراب سكر البنجر المحوّل");
        AR_TAXONOMY.put("frames_with_nectar", "إطار/إطارات رحيق");
        AR_TAXONOMY.put("fondant", "عجينة سكرية (كاندي)");
        AR_TAXONOMY.put("beet_sugar", "سكر البنجر");
        AR_TAXONOMY.put("frames_with_honey", "إطار/إطارات عسل");
        AR_TAXONOMY.put("high_fructose_corn_syrup", "شراب الذرة عالي الفركتوز (HFCS)");
        AR_TAXONOMY.put("sucrose_solution", "محلول سكري (سكروز)");
        AR_TAXONOMY.put("amount_volume", "الكمية (الحجم)");
        AR_TAXONOMY.put("amount_weight", "الكمية (الوزن)");
        AR_TAXONOMY.put("concentration", "التركيز");
        AR_TAXONOMY.put("disorder", "الأمراض والآفات");
        AR_TAXONOMY.put("varroa", "الفاروا");
        AR_TAXONOMY.put("count", "التعداد");
        AR_TAXONOMY.put("in_drone_brood", "في حضنة الذكور");
        AR_TAXONOMY.put("dislodged_sugar", "طريقة السكر البودرة");
        AR_TAXONOMY.put("dislodged_alcohol", "طريقة الغسل بالكحول");
        AR_TAXONOMY.put("natural_fall", "التساقط الطبيعي");
        AR_TAXONOMY.put("dislodged_soapy_water", "طريقة الماء والصابون");
        AR_TAXONOMY.put("treatment", "العلاج");
        AR_TAXONOMY.put("remedy", "المستحضر / العلاج");
        AR_TAXONOMY.put("non_chemical", "غير كيميائي");
        AR_TAXONOMY.put("heat_treatment", "المعالجة الحرارية");
        AR_TAXONOMY.put("drone_brood_removal", "إزالة حضنة الذكور");
        AR_TAXONOMY.put("essential_oil", "زيوت عطرية");
        AR_TAXONOMY.put("brood_interruption", "قطع الحضنة");
        AR_TAXONOMY.put("powdered_sugar", "سكر بودرة");
        AR_TAXONOMY.put("chemical", "كيميائي");
        AR_TAXONOMY.put("hiveclean_bienenwohl_beevital", "Hiveclean / Bienenwohl / Beevital");
        AR_TAXONOMY.put("flumethrin_containing", "مستحضر فلوميثرين");
        AR_TAXONOMY.put("thymol_containing", "مستحضر الثيمول");
        AR_TAXONOMY.put("coumaphos_containing", "مستحضر كومافوس");
        AR_TAXONOMY.put("tau_fluvalinate_containing", "مستحضر تاو-فلوفالينات");
        AR_TAXONOMY.put("amitraz_containing", "مستحضر أميتراز");
        AR_TAXONOMY.put("oxalic_acid", "حمض الأوكساليك");
        AR_TAXONOMY.put("formic_acid", "حمض الفورميك");
        AR_TAXONOMY.put("apistan", "أبيستان");
        AR_TAXONOMY.put("lactic_acid", "حمض اللاكتيك");
        AR_TAXONOMY.put("other", "أخرى");
        AR_TAXONOMY.put("production", "الإنتاج");
        AR_TAXONOMY.put("amount", "الكمية");
        AR_TAXONOMY.put("frame_with_honey_left", "إطارات العسل المتبقية");

        // --- Embedded German Taxonomy (fixes missing server trans.de entries) ---
        DE_TAXONOMY.put("traditional", "Traditionell");
        DE_TAXONOMY.put("modern", "Magazinbeute");
        DE_TAXONOMY.put("mating_hive", "Begattungskästchen");
        DE_TAXONOMY.put("custom", "Benutzerdefiniert");
        DE_TAXONOMY.put("langstroth", "Langstroth");
        DE_TAXONOMY.put("dadant", "Dadant");
        DE_TAXONOMY.put("zander", "Zander");
        DE_TAXONOMY.put("deutsch_normalmass", "DNM");
        DE_TAXONOMY.put("beep", "TanenBase");
        DE_TAXONOMY.put("bee_colony", "Bienenvolk");
        DE_TAXONOMY.put("brood", "Brut");
        DE_TAXONOMY.put("status", "Status");
        DE_TAXONOMY.put("eggs", "Eier");
        DE_TAXONOMY.put("larvae", "Larven");
        DE_TAXONOMY.put("pupae", "Puppen");
        DE_TAXONOMY.put("all_stages", "Alle Stadien");
        DE_TAXONOMY.put("size", "Größe");
        DE_TAXONOMY.put("colony_size", "Volksstärke");
        DE_TAXONOMY.put("frames_with_bees", "Rähmchen mit Bienen");
        DE_TAXONOMY.put("pattern_consistency", "Brutbild-Gleichmäßigkeit");
        DE_TAXONOMY.put("queen", "Königin");
        DE_TAXONOMY.put("presence", "Königin vorhanden");
        DE_TAXONOMY.put("cells", "Zellen");
        DE_TAXONOMY.put("queen_cup", "Spielnäpfchen");
        DE_TAXONOMY.put("number", "Anzahl");
        DE_TAXONOMY.put("removed_all", "Alle entfernt");
        DE_TAXONOMY.put("swarm_cell", "Schwarmzellen");
        DE_TAXONOMY.put("supercedure_cell", "Umweiselungszellen");
        DE_TAXONOMY.put("emergency_cell", "Nachschaffungszellen");
        DE_TAXONOMY.put("amount_removed_cells", "Entfernte Zellen");
        DE_TAXONOMY.put("remaining_cells", "Verbleibende Zellen");
        DE_TAXONOMY.put("notes", "Anmerkung");
        DE_TAXONOMY.put("introduction", "Einweiselung");
        DE_TAXONOMY.put("reason", "Hauptgrund");
        DE_TAXONOMY.put("original_queen_bee_was_intentionally_removed", "Ursprüngliche Königin absichtlich entfernt");
        DE_TAXONOMY.put("original_queen_bee_was_missing", "Ursprüngliche Königin fehlte");
        DE_TAXONOMY.put("queen_bee_improvement", "Verbesserung der Königin");
        DE_TAXONOMY.put("method", "Methode");
        DE_TAXONOMY.put("queen_cage", "Königinnenkäfig");
        DE_TAXONOMY.put("queen_cell", "Weiselzelle");
        DE_TAXONOMY.put("splitting_colony", "Volksteilung");
        DE_TAXONOMY.put("colony_split", "Volk geteilt");
        DE_TAXONOMY.put("uniting_colonies", "Völker vereinigen");
        DE_TAXONOMY.put("colony_united", "Volk vereinigt");
        DE_TAXONOMY.put("(news)paper method", "Zeitungsmethode");
        DE_TAXONOMY.put("united_hive_name", "Vereinigt mit Volk");
        DE_TAXONOMY.put("loss", "Verlust");
        DE_TAXONOMY.put("dead_bees", "Tote Bienen");
        DE_TAXONOMY.put("count_of_dead_bees", "Anzahl toter Bienen");
        DE_TAXONOMY.put("type", "Typ");
        DE_TAXONOMY.put("drones", "Drohnen");
        DE_TAXONOMY.put("worker_bees", "Arbeiterinnen");
        DE_TAXONOMY.put("location", "Ort");
        DE_TAXONOMY.put("in_hive", "Im Stock");
        DE_TAXONOMY.put("below_hive", "Unter dem Stock");
        DE_TAXONOMY.put("in_front_of_hive", "Vor dem Stock");
        DE_TAXONOMY.put("colony_loss", "Volksverlust");
        DE_TAXONOMY.put("food", "Futter");
        DE_TAXONOMY.put("stock", "Vorrat");
        DE_TAXONOMY.put("honey", "Honig");
        DE_TAXONOMY.put("number_of_frames", "Anzahl Rähmchen");
        DE_TAXONOMY.put("pollen", "Pollen");
        DE_TAXONOMY.put("feeding", "Fütterung");
        DE_TAXONOMY.put("pollen_substitute", "Pollenersatz");
        DE_TAXONOMY.put("inverted_beet_sugar_syrup", "Invertzuckersirup");
        DE_TAXONOMY.put("frames_with_nectar", "Waben mit Nektar");
        DE_TAXONOMY.put("fondant", "Futterteig");
        DE_TAXONOMY.put("beet_sugar", "Rübenzucker");
        DE_TAXONOMY.put("frames_with_honey", "Waben mit Honig");
        DE_TAXONOMY.put("high_fructose_corn_syrup", "Maissirup (HFCS)");
        DE_TAXONOMY.put("sucrose_solution", "Zuckerlösung");
        DE_TAXONOMY.put("amount_volume", "Menge (Volumen)");
        DE_TAXONOMY.put("amount_weight", "Menge (Gewicht)");
        DE_TAXONOMY.put("concentration", "Konzentration");
        DE_TAXONOMY.put("disorder", "Krankheiten & Befall");
        DE_TAXONOMY.put("varroa", "Varroa");
        DE_TAXONOMY.put("count", "Zählung");
        DE_TAXONOMY.put("in_drone_brood", "In Drohnenbrut");
        DE_TAXONOMY.put("dislodged_sugar", "Puderzucker-Methode");
        DE_TAXONOMY.put("dislodged_alcohol", "Alkohol-Probe");
        DE_TAXONOMY.put("natural_fall", "Natürlicher Totenfall");
        DE_TAXONOMY.put("dislodged_soapy_water", "Seifenwasser-Probe");
        DE_TAXONOMY.put("treatment", "Behandlung");
        DE_TAXONOMY.put("remedy", "Behandlungsmittel");
        DE_TAXONOMY.put("non_chemical", "Ohne Chemie");
        DE_TAXONOMY.put("heat_treatment", "Wärmebehandlung");
        DE_TAXONOMY.put("drone_brood_removal", "Drohnenbrut entfernt");
        DE_TAXONOMY.put("essential_oil", "Ätherische Öle");
        DE_TAXONOMY.put("brood_interruption", "Brutpause");
        DE_TAXONOMY.put("powdered_sugar", "Puderzucker");
        DE_TAXONOMY.put("chemical", "Chemie");
        DE_TAXONOMY.put("hiveclean_bienenwohl_beevital", "Hiveclean / Bienenwohl / Beevital");
        DE_TAXONOMY.put("flumethrin_containing", "Flumethrin-Präparat");
        DE_TAXONOMY.put("thymol_containing", "Thymol-Präparat");
        DE_TAXONOMY.put("coumaphos_containing", "Coumaphos-Präparat");
        DE_TAXONOMY.put("tau_fluvalinate_containing", "Tau-Fluvalinat-Präparat");
        DE_TAXONOMY.put("amitraz_containing", "Amitraz-Präparat");
        DE_TAXONOMY.put("oxalic_acid", "Oxalsäure");
        DE_TAXONOMY.put("formic_acid", "Ameisensäure");
        DE_TAXONOMY.put("apistan", "Apistan");
        DE_TAXONOMY.put("lactic_acid", "Milchsäure");
        DE_TAXONOMY.put("other", "Andere");
        DE_TAXONOMY.put("production", "Produktion");
        DE_TAXONOMY.put("amount", "Ertrag");
        DE_TAXONOMY.put("frame_with_honey_left", "Honigwaben übrig");

        // --- Embedded English Taxonomy overrides for short labels & typos ---
        EN_TAXONOMY.put("traditional", "Traditional");
        EN_TAXONOMY.put("modern", "Modern");
        EN_TAXONOMY.put("mating_hive", "Mating nuc");
        EN_TAXONOMY.put("custom", "Custom");
        EN_TAXONOMY.put("langstroth", "Langstroth");
        EN_TAXONOMY.put("dadant", "Dadant");
        EN_TAXONOMY.put("zander", "Zander");
        EN_TAXONOMY.put("deutsch_normalmass", "DNM");
        EN_TAXONOMY.put("beep", "TanenBase");
        EN_TAXONOMY.put("powdered_sugar", "Powdered sugar");
        EN_TAXONOMY.put("(news)paper method", "Newspaper method");
        EN_TAXONOMY.put("frame_with_honey_left", "Frames with honey left");
    }

    public static void setLang(String lang) {
        if ("de".equals(lang) || "en".equals(lang) || "ar".equals(lang)) {
            currentLang = lang;
        } else {
            currentLang = "ar";
        }
    }

    public static String getLang() {
        return currentLang;
    }

    public static boolean isRtl() {
        return "ar".equals(currentLang);
    }

    public static String t(String key) {
        Map<String, String> map = "de".equals(currentLang) ? DE : ("en".equals(currentLang) ? EN : AR);
        String val = map.get(key);
        if (val != null) return val;
        String fb = EN.get(key);
        return fb != null ? fb : key;
    }

    public static String categoryLabel(Models.ChecklistCategory cat) {
        if (cat == null) return "";
        if ("de".equals(currentLang) && cat.name != null) {
            String builtDe = DE_TAXONOMY.get(cat.name);
            if (builtDe != null) return builtDe;
        }
        if ("en".equals(currentLang) && cat.name != null) {
            String builtEn = EN_TAXONOMY.get(cat.name);
            if (builtEn != null) return builtEn;
        }
        if (cat.trans != null) {
            String tr = cat.trans.optString(currentLang, "");
            if (tr != null && tr.length() > 0 && !"null".equals(tr)) {
                return tr;
            }
        }
        if ("ar".equals(currentLang) && cat.name != null) {
            String builtIn = AR_TAXONOMY.get(cat.name);
            if (builtIn != null) return builtIn;
        }
        if (cat.trans != null) {
            String en = cat.trans.optString("en", "");
            if (en != null && en.length() > 0 && !"null".equals(en)) {
                return en;
            }
        }
        if (cat.name == null) return "";
        return cat.name.replace('_', ' ');
    }

    public static String taxonomyKey(String key) {
        if (key == null) return "";
        Map<String, String> m = "de".equals(currentLang) ? DE_TAXONOMY : ("en".equals(currentLang) ? EN_TAXONOMY : AR_TAXONOMY);
        String mapped = m.get(key);
        if (mapped != null) return mapped;
        return key.replace('_', ' ');
    }

    public static String formatDecimal(double value, int decimals) {
        return String.format(Locale.US, "%." + decimals + "f", value);
    }

    /** Formats a numeric reading + unit in natural reading order (LTR: "31.02 kg", RTL: "\u200F\u200E31.02\u200E كجم"). */
    public static String withUnit(String ltrNumber, String unit) {
        if (ltrNumber == null || ltrNumber.length() == 0) return "";
        if (unit == null || unit.length() == 0) return "\u200E" + ltrNumber + "\u200E";
        if (isRtl()) {
            return "\u200F\u200E" + ltrNumber + "\u200E " + unit;
        }
        return "\u200E" + ltrNumber + " " + unit + "\u200E";
    }

    /**
     * Parses UTC or offset-qualified ISO-8601 / MySQL timestamps into epoch milliseconds
     * without relying on java.time (API 26+) so Android 5.0+ (API 21+) stays supported.
     */
    public static long parseUtcTimestampMs(String raw) {
        if (raw == null) return -1L;
        String s = raw.trim();
        int len = s.length();
        if (len < 10 || s.charAt(4) != '-' || s.charAt(7) != '-') return -1L;
        try {
            int year = Integer.parseInt(s.substring(0, 4));
            int month = Integer.parseInt(s.substring(5, 7));
            int day = Integer.parseInt(s.substring(8, 10));
            if (month < 1 || month > 12 || day < 1 || day > 31) return -1L;

            int hour = 0;
            int min = 0;
            int sec = 0;
            int idx = 10;
            if (len >= 16 && (s.charAt(10) == 'T' || s.charAt(10) == ' ') && s.charAt(13) == ':') {
                hour = Integer.parseInt(s.substring(11, 13));
                min = Integer.parseInt(s.substring(14, 16));
                idx = 16;
                if (len >= 19 && s.charAt(16) == ':') {
                    sec = Integer.parseInt(s.substring(17, 19));
                    idx = 19;
                }
                if (hour < 0 || hour > 23 || min < 0 || min > 59 || sec < 0 || sec > 59) return -1L;
            }

            if (idx < len && s.charAt(idx) == '.') {
                idx++;
                while (idx < len && Character.isDigit(s.charAt(idx))) {
                    idx++;
                }
            }

            int tzOffsetMinutes = 0;
            if (idx < len) {
                char tzCh = s.charAt(idx);
                if (tzCh == '+' || tzCh == '-') {
                    int sign = (tzCh == '+') ? 1 : -1;
                    String off = s.substring(idx + 1).trim();
                    int oh = 0;
                    int om = 0;
                    if (off.length() >= 5 && off.charAt(2) == ':') {
                        oh = Integer.parseInt(off.substring(0, 2));
                        om = Integer.parseInt(off.substring(3, 5));
                    } else if (off.length() >= 4) {
                        oh = Integer.parseInt(off.substring(0, 2));
                        om = Integer.parseInt(off.substring(2, 4));
                    } else if (off.length() >= 2) {
                        oh = Integer.parseInt(off.substring(0, 2));
                    } else {
                        return -1L;
                    }
                    tzOffsetMinutes = sign * (oh * 60 + om);
                } else if (tzCh != 'Z' && tzCh != 'z') {
                    return -1L;
                }
            }

            Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            cal.clear();
            cal.set(year, month - 1, day, hour, min, sec);
            return cal.getTimeInMillis() - tzOffsetMinutes * 60_000L;
        } catch (Throwable ignored) {
            return -1L;
        }
    }

    public static String formatTimeAgo(long tsMs, long nowMs) {
        if (tsMs <= 0L) return null;
        long diffMs = nowMs - tsMs;
        if (diffMs < -120_000L) return null;
        if (diffMs < 60_000L) return t("time_just_now");

        long mins = diffMs / 60_000L;
        long hours = mins / 60L;
        long days = hours / 24L;
        long months = Math.max(1L, days / 30L);
        long years = Math.max(1L, days / 365L);

        if ("ar".equals(currentLang)) {
            if (mins < 60L) return arabicAgo(mins, "دقيقة", "دقيقتين", "دقائق", "دقيقة");
            if (hours < 24L) return arabicAgo(hours, "ساعة", "ساعتين", "ساعات", "ساعة");
            if (days < 30L) return arabicAgo(days, "يوم", "يومين", "أيام", "يوماً");
            if (days < 365L) return arabicAgo(months, "شهر", "شهرين", "أشهر", "شهراً");
            return arabicAgo(years, "سنة", "سنتين", "سنوات", "سنة");
        }
        if ("de".equals(currentLang)) {
            if (mins < 60L) return "vor " + mins + " Min.";
            if (hours < 24L) return "vor " + hours + " Std.";
            if (days < 30L) return days == 1L ? "vor 1 Tag" : ("vor " + days + " Tagen");
            if (days < 365L) return "vor " + months + " Mon.";
            return years == 1L ? "vor 1 Jahr" : ("vor " + years + " Jahren");
        }
        if (mins < 60L) return mins + " min ago";
        if (hours < 24L) return hours == 1L ? "1 hr ago" : (hours + " hrs ago");
        if (days < 30L) return days == 1L ? "1 day ago" : (days + " days ago");
        if (days < 365L) return months == 1L ? "1 mo ago" : (months + " mos ago");
        return years == 1L ? "1 yr ago" : (years + " yrs ago");
    }

    private static String arabicAgo(long n, String one, String two, String few, String many) {
        if (n <= 1L) return "منذ " + one;
        if (n == 2L) return "منذ " + two;
        if (n <= 10L) return "منذ \u200E" + n + "\u200E " + few;
        return "منذ \u200E" + n + "\u200E " + many;
    }

    public static String formatLocalShortClock(long tsMs, long nowMs) {
        Calendar tsCal = Calendar.getInstance();
        tsCal.setTimeInMillis(tsMs);
        Calendar nowCal = Calendar.getInstance();
        nowCal.setTimeInMillis(nowMs);
        boolean sameDay = tsCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
                && tsCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR);
        return new SimpleDateFormat(sameDay ? "HH:mm" : "MM-dd HH:mm", Locale.US).format(new Date(tsMs));
    }

    public static String formatLocalDateTime(long tsMs) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date(tsMs));
    }
}
