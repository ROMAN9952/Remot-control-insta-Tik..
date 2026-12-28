# إشارة (Eshara) — تطبيق التحكم بحركات اليد لهاتف POCO X7 Pro

هذا المشروع هو كود Kotlin Android الأصلي المخصّص للعمل على **POCO X7 Pro (Android 15 / HyperOS 2 / arm64-v8a)** مع إعدادات الإيماءات المخصّصة التي اخترتها.

## الطريقة الأولى (الأسهل — بدون حاسوب): بناء APK تلقائياً عبر GitHub
1. أنشئ مستودعاً جديداً (Repository) على حسابك في GitHub.
2. ارفع جميع ملفات هذا المجلد (تأكد من وجود مجلد `.github/workflows/build-apk.yml`).
3. افتح تبويب **Actions** داخل GitHub، ثم اختر **Build POCO X7 Pro APK** واضغط **Run workflow**.
4. بعد نحو 3 دقائق، نزّل ملف **Eshara-POCO-X7-Pro-APK**، وفك الضغط لتحصل على `app-debug.apk` وثبّته مباشرة على هاتفك POCO X7 Pro.

## الطريقة الثانية (محلياً): Android Studio
1. حمّل ملف نموذج MediaPipe:
   https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task
2. ضع الملف داخل `app/src/main/assets/hand_landmarker.task`.
3. افتح المشروع في Android Studio ثم اختر **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## إعدادات HyperOS 2 الضرورية بعد التثبيت على POCO X7 Pro
- الإعدادات ← التطبيقات ← إشارة ← القائمة (⋮) ← **السماح بالإعدادات المقيدة**
- الإعدادات ← إعدادات إضافية ← إمكانية الوصول ← تفعيل خدمة **إشارة**
- تفعيل **التشغيل التلقائي (Autostart)**
- ضبط **توفير البطارية** على **بلا قيود**
- قفل التطبيق داخل شاشة التطبيقات الحديثة (Recents Lock)
