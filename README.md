# Flash Emulator Android

مشروع أولي لتطبيق Android يشغّل ألعاب SWF باستخدام Ruffle داخل WebView.

## الحالة الحالية
- واجهة Android أصلية بسيطة.
- اختيار ملف SWF من الهاتف.
- شاشة تشغيل WebView.
- مجلد مخصص لإضافة ملفات Ruffle محلياً.
- أزرار لمس تجريبية قابلة للتطوير.

**مهم:** هذا إصدار تأسيسي وليس APK جاهزاً. يجب إضافة ملفات Ruffle Web إلى `app/src/main/assets/ruffle/` قبل تشغيل ألعاب SWF. لا توجد ملفات Ruffle مضمّنة في هذه الحزمة.

## إضافة Ruffle
1. نزّل إصدار Web من Ruffle من صفحة الإصدارات الرسمية: https://github.com/ruffle-rs/ruffle/releases
2. استخرج ملفات Web وضع `ruffle.js` ومجلد/ملفات WASM المطلوبة داخل `app/src/main/assets/ruffle/`.
3. افتح المشروع في Android Studio وابنه كتطبيق.

## البناء
- Android Gradle Plugin: 8.7.3
- Gradle: 8.9
- JDK: 17
