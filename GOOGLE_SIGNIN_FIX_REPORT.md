# تقرير إصلاح Google Sign-In — Nawashef 3.0

## النتيجة

تم إصلاح خلل مؤكد في إعداد العميل: كان التطبيق يعرّف `default_web_client_id` محلياً كسلسلة فارغة، ما يحجب قيمة Web OAuth التي يولدها Google Services من `google-services.json`. أزيل التعريف الفارغ، وأصبحت قيمة العميل تُولّد من إعداد Firebase المطابق لـ `applicationId`.

لم يمكن إصدار APK نهائي أو إثبات تسجيل دخول فعلي في بيئة العمل الحالية. لا تُعد هذه النسخة جاهزة للإطلاق.

## السبب الجذري

- `applicationId` هو `com.aistudio.nawashef.krmxvp`، ويوجد له تطبيق Android مطابق واحد في `app/google-services.json`.
- يحتوي إدخال التطبيق المطابق على عميل Android وعميل OAuth من نوع Web.
- كان `app/src/main/res/values/firebase_applet_config.xml` يعرّف `default_web_client_id` بقيمة فارغة. هذا التعريف يتعارض مع القيمة التي يولدها مكوّن Google Services، ولذلك كانت شاشة تسجيل الدخول وميزة الدخول التلقائي تتلقيان Client ID فارغاً.
- لم يُستبدل تدفق تسجيل الدخول: ما زال Credential Manager يعيد Google ID token، ثم يمرره التطبيق إلى `FirebaseAuth.signInWithCredential`.

## الملفات التي عُدّلت

- `app/src/main/res/values/firebase_applet_config.xml`: حذف مورد Web Client ID الفارغ مع الإبقاء على إعدادات Firestore وreCAPTCHA.
- `app/src/main/java/com/example/data/firebase/AuthHelper.kt`: إضافة معالجة واضحة وآمنة لفشل الشبكة ورفض Firebase، وتسجيل نوع الخطأ فقط دون رسائل الاستثناء الخام أو الرموز. الإلغاء الصريح يبقى إلغاءً، ولا يُحوّل إلى خطأ تسجيل دخول.
- `GOOGLE_SIGNIN_FIX_REPORT.md`: هذا التقرير.

## إعدادات Firebase وOAuth

| الفحص | النتيجة |
|---|---|
| مشروع `.firebaserc` و`google-services.json` | متطابقان على مستوى معرّف المشروع |
| `applicationId` مقابل حزمة Android في JSON | يوجد تطابق واحد |
| OAuth للتطبيق المطابق | عميل Android عدد 2 وعميل Web عدد 1 |
| مورد `default_web_client_id` محلي فارغ | أزيل؛ لا يوجد الآن مورد محلي يطغى على المورد المولّد |
| بصمات SHA-1 | توجد بصمتان لعميل Android في JSON؛ لم يمكن ربطهما بشهادة APK في هذه البيئة |
| بصمات SHA-256 | غير متاحة في JSON؛ لم يمكن التحقق منها من Firebase Console |
| تفعيل Google Provider في Firebase Auth وحالة OAuth في Google Cloud | غير قابلين للتحقق دون صلاحية حساب Firebase/Google Cloud |
| Manifest وIntent Filters | النشاط الرئيسي مضبوط كنقطة تشغيل؛ تدفق Credential Manager الحالي لا يعتمد على OAuth redirect intent filter خاص |
| ProGuard/R8 | توجد قواعد إبقاء لـ Credential Manager وGoogle Identity؛ لم يمكن تنفيذ فحص R8 للبناء النهائي |
| إكمال التفضيلات | مسار التطبيق الحالي لا يعيد سؤال التفضيلات للحساب الذي لديه `onboardingCompleted` أو حالة إكمال محفوظة؛ لم يتغير هذا السلوك |

## الاختبارات والفحوص

| الاختبار | النتيجة |
|---|---|
| مطابقة JSON و`applicationId` ووجود Web OAuth وعدم وجود تجاوز فارغ | نجح فحص بنيوي محلي |
| `git diff --check` | نجح |
| اختبارات Backend | نجحت: 23 اختباراً |
| Google Sign-In الفعلي / اختيار الحساب / Firebase Auth / الجلسة / تسجيل الخروج وإعادة الدخول / الإلغاء / انقطاع الشبكة | لم تُنفّذ؛ لا يوجد جهاز أو محاكي ولا يمكن الوصول إلى خدمات Google/Firebase من هذه البيئة |
| اختبارات Android Unit | تعذّر تشغيلها؛ Gradle لم يتمكن من حل مكوّن Android Gradle Plugin بسبب تعذّر حل `dl.google.com` |
| Clean Build وLint وR8 | لم تُنفّذ بنجاح للسبب نفسه، إضافة إلى عدم توفر Android SDK |
| تثبيت APK وفحص توقيعه وسلامته | تعذّر؛ لا يوجد `adb` أو محاكي أو APK ناتج |
| OCR/الماسح وShifo/الصوت | لم يُختبرا عملياً. الشيفرة الحالية تنفذ قراءة الملصق عبر تحليل الصورة بخدمة Firebase AI، لا عبر تكامل ML Kit ظاهر في الاعتمادات؛ يعتمد Shifo على Firebase AI/Gemini وعلى SpeechRecognizer وTextToSpeech للصوت |
| فحص بدء التطبيق والتنقل والاتصال | لم يُنفّذ عملياً دون APK قابل للتشغيل |

كانت فحوص GitHub المرتبطة بالالتزام المشار إليه ناجحة للبناء/الاختبارات الموجودة هناك، لكنها سبقت هذا التعديل ولا تثبت نجاح المصادقة الفعلية أو النسخة المعدّلة.

## APK النهائي

- الحالة: **لم يُنشأ**
- الحجم: **غير متاح**
- SHA-256: **غير متاح**
- شهادة التوقيع: **لم يمكن فحصها**؛ لا يوجد keystore أو `debug.keystore` في مساحة العمل، ولا توجد متغيرات توقيع إصدار متاحة.

## العوائق والإجراء الخارجي المطلوب

1. يلزم توفير بيئة Android SDK مع `adb` ومحاكي/جهاز، وإتاحة تنزيل مكوّنات Gradle من Google Maven، ثم إعادة تشغيل clean build والاختبارات وLint.
2. يلزم من مالك Firebase/Google Cloud التحقق من تفعيل Google Provider، والتأكد من تسجيل SHA-1 وSHA-256 لشهادة debug وشهادة إصدار APK، وكذلك شهادة Play App Signing إن كان التوزيع عبر Play. بعد ذلك يُعاد تنزيل `google-services.json` عند تحديث العملاء.
3. يلزم keystore الإصدار وكلمات مروره عبر مخزن أسرار آمن لبناء APK موقّع والتحقق من بصمته. لا تضع هذه القيم في المستودع أو التقرير.
4. بعد توفير البيئة والشهادات، يجب تشغيل APK نفسه على جهاز/محاكي متصل بحساب Google، وإثبات إنشاء جلسة Firebase واستمرارها، واختبار الإلغاء وفشل الشبكة، ثم تجربة الماسح وShifo والصوت عملياً.
