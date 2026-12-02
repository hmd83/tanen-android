# تطبيق طنين Tanen لتابلت Amazon Fire HD 8 (`eu.tanen.firehd8`)

نسخة مطابقة تماماً لتصميم ووظائف إصدار [Motorola ET1](../motorola-et1)، ومهيّأة خصيصاً لمواصفات **Amazon Fire HD 8** ومتوافقة مع خوادم **[tanen.eu](https://tanen.eu)** و**[beep.nl](https://beep.nl)** تحت ترخيص **Apache License 2.0**:

## التكييفات الخاصة بتابلت Fire HD 8
- **الشاشة والدقة:** `1280×800` بكسل بمقياس `tvdpi` (`213 dpi`, `density ≈ 1.331x`) مع دعم كامل للوضعين **الأفقي (`961×601 dp`) والعمودي (`601×961 dp`)** عند التدوير دون فقدان حالة الفحص أو المقياس.
- **مقاسات اللمس (`>= 60 px`):** جميع الأزرار الأساسية بحد أدنى `45–48 dp` (`60–64 px`) دون ظلال ماديّة (`elevation=0`, `stateListAnimator=null`) وبألوان `tanen.eu` عالية التباين.
- **تبويب الخلايا:** 3 أعمدة في الوضع الأفقي وعمودان في الوضع العمودي.
- **تبويب الوزن والرسم البياني (Zero-Scroll):** عرض جانبي متوازي للعدادات + الرسم البياني والأزرار في شاشة واحدة أفقية، وعرض عمودي متكامل في شاشة واحدة عمودية دون حاجة للتمرير.
- **تبويب الفحص:** تاريخ اليوم والوقت الحالي افتراضياً مع نوافذ `DatePickerDialog` / `TimePickerDialog` الفاتحة، وأزرار فحص بحجم مناسب في سطر واحد أفقي أو سطرين متناسقين عمودياً.
- **الشبكة والنظام (`minSdk=22`, `targetSdk=28`):** تشفير `TLS 1.3` عبر Conscrypt المدمج للمعماريتين (`armeabi-v7a` و `arm64-v8a`) مع دعم الترافيك المحلي غير المشفّر (`usesCleartextTraffic=true`) لمحطات TanenBase على الشبكة المحلية، وأيقونات بجميع المقاسات بما فيها `drawable-tvdpi` (`64×64`).

## البناء
```bash
./build_apk.sh
```
ينتج الحزمة الموقّعة في `TanenFireHD8.apk`.

## قاعدة USB (`udev`) على أوبونتو لتوصيل تابلت Amazon Fire HD 8 عبر ADB
إذا ظهر الجهاز بحالة `no permissions` في `adb devices -l`، أضف معرّف المورّد `1949`:
```bash
echo 'SUBSYSTEM=="usb", ATTR{idVendor}=="1949", MODE="0666", GROUP="plugdev", ENV{MTP_NO_PROBE}="1", ENV{ID_MM_DEVICE_IGNORE}="1"' | sudo tee -a /etc/udev/rules.d/51-android.rules
sudo udevadm control --reload-rules && sudo udevadm trigger
```
