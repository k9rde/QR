<div align="center">
  <img src="docs/assets/app_icon.png" alt="قارئ الباركود — BarqScan" width="116" style="border-radius: 26px;" />
  <h1>قارئ الباركود — BarqScan</h1>
  <p><strong>تطبيق أندرويد متكامل لقراءة وصناعة رموز QR والباركود بتصميم الزجاج السائل وسلاسة 120Hz</strong></p>

  <p>
    <a href="https://github.com/k9rde/QR/releases/latest">
      <img src="https://img.shields.io/github/v/release/k9rde/QR?include_prereleases&style=for-the-badge&color=38BDF8&label=Latest%20Release" alt="Latest Release" />
    </a>
    <img src="https://img.shields.io/badge/Android-7.0%2B-2DD4BF?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+" />
    <img src="https://img.shields.io/badge/UI-Liquid%20Glass%20120Hz-A78BFA?style=for-the-badge" alt="Liquid Glass 120Hz" />
    <a href="https://k9rde.github.io/QR/QR.apk">
      <img src="https://img.shields.io/badge/Download-APK-0EA5E9?style=for-the-badge&logo=googleplay&logoColor=white" alt="Download APK" />
    </a>
  </p>
</div>

---

## نظرة عامة

**قارئ الباركود (BarqScan)** هو تطبيق أندرويد عربي بالكامل (**RTL**) يجمع بين السرعة الفائقة في قراءة جميع صيغ **QR** والباركود **1D / 2D** وبين صانع رموز احترافي، مع مزامنة سحابية آمنة عبر حساب **Google** ووضع **الضيف المحلي**، كل ذلك داخل واجهة **Liquid Glass** عصرية تمنحك تحكماً حياً بدرجة الشفافية وأداءً فائق السلاسة بتردد **120Hz**.

### روابط التحميل المباشرة
- **صفحة التحميل الرسمية (GitHub Pages):** [https://k9rde.github.io/QR/?v=1.0.0](https://k9rde.github.io/QR/?v=1.0.0)
- **تحميل ملف التطبيق مباشرة (`QR.apk`):** [https://k9rde.github.io/QR/QR.apk](https://k9rde.github.io/QR/QR.apk)
- **أحدث إصدار في GitHub Releases:** [https://github.com/k9rde/QR/releases/latest](https://github.com/k9rde/QR/releases/latest)

---

## شاشات التطبيق

<table>
  <tr>
    <td align="center" width="50%">
      <span style="color:#38BDF8;"><strong>الماسح الفوري</strong></span><br/>
      <strong>مسح سريع بالكاميرا والمعرض والوضع المتواصل</strong><br/><br/>
      <img src="docs/assets/preview_scanner.jpg" alt="شاشة الماسح الفوري" width="240" style="border-radius: 18px;" />
      <p>دعم شامل لصيغ QR و EAN و UPC و Code 128 مع فلاش، تقريب سلس، لمس للتركيز، إدخال يدوي، ومسح من الصور.</p>
    </td>
    <td align="center" width="50%">
      <span style="color:#2DD4BF;"><strong>السجل السحابي والمحلي</strong></span><br/>
      <strong>حفظ تلقائي مع البحث والفلاتر والمفضلة</strong><br/><br/>
      <img src="docs/assets/preview_history.jpg" alt="شاشة السجل الكامل" width="240" style="border-radius: 18px;" />
      <p>مزامنة فورية مع حساب Google (أو محلياً كضيف)، تصنيف ذكي، ملاحظات مخصصة، وتصدير/استيراد CSV و JSON.</p>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <span style="color:#A78BFA;"><strong>صانع الباركود و QR</strong></span><br/>
      <strong>9 قوالب جاهزة وتخصيص الألوان وتصدير PNG</strong><br/><br/>
      <img src="docs/assets/preview_generator.jpg" alt="شاشة صانع الباركود" width="240" style="border-radius: 18px;" />
      <p>إنشاء رموز للروابط، الواي فاي، جهات الاتصال، المواقع، والباركود التجاري مع حفظ تلقائي ومشاركة فورية.</p>
    </td>
    <td align="center" width="50%">
      <span style="color:#F472B6;"><strong>الإعدادات والزجاج السائل</strong></span><br/>
      <strong>تحكم مباشر بالشفافية وتحديثات داخل التطبيق</strong><br/><br/>
      <img src="docs/assets/preview_settings.jpg" alt="شاشة الإعدادات" width="240" style="border-radius: 18px;" />
      <p>شريط شفافية تفاعلي، إدارة الحساب والنسخ الاحتياطي، وفحص وتنزيل التحديثات مباشرة من داخل التطبيق.</p>
    </td>
  </tr>
</table>

---

## المميزات الأساسية

| القسم | التفاصيل |
| :--- | :--- |
| **الماسح الضوئي (CameraX + ML Kit)** | قراءة فورية لـ `QR Code`، `EAN-8/13`، `UPC-A/E`، `Code 39/93/128`، `ITF`، `Codabar`، `Data Matrix`، `Aztec`، و`PDF417` مع دعم المسح المتواصل (Batch Mode). |
| **صانع الرموز والباركود (ZXing)** | 9 قوالب جاهزة (رابط، نص، شبكة Wi-Fi، جهة اتصال vCard، هاتف، بريد، رسالة SMS، موقع جغرافي، وباركود 1D/2D) مع ألوان متعددة وحفظ كصورة PNG. |
| **المزامنة السحابية ووضع الضيف** | تسجيل دخول آمن عبر **Google** لحفظ كل رموز QR المُنشأة وسجل المسح في **Cloud Firestore** واستعادتها بعد حذف التطبيق، أو استخدام **وضع الضيف** مع النسخ الاحتياطي JSON/CSV. |
| **واجهة Liquid Glass وأداء 120Hz** | تصميم زجاجي شفاف بطبقات إضاءة محيطية، مع خيارات التحكم بالشفافية (10% إلى 85%)، التباين العالي، وتقليل الحركة. |
| **نظام التحديثات المباشر** | نافذة تحديث داخل التطبيق تعرض رقم الإصدار، الحجم، شريط تقدم التنزيل (0%–100%)، وسجل الإضافات بدون مغادرة التطبيق. |

---

## البناء التلقائي والإصدارات (GitHub Actions)

يعمل المستودع بنظام **CI/CD** متكامل عبر `.github/workflows/build-and-deploy.yml` عند كل `push` إلى `main`:
1. قراءة رقم الإصدار تلقائياً من `app/build.gradle.kts` (`versionName` و `versionCode`).
2. بناء ملف `QR.apk` وحساب حجمه وتحديث `version.json` تلقائياً.
3. نشر صفحة التحميل `docs/index.html` وملف `QR.apk` على **GitHub Pages**.
4. إنشاء أو تحديث الإصدار في قسم **GitHub Releases** وتعيينه دائماً كأحدث إصدار (**Latest**).

> لتفعيل تسجيل دخول Google والمزامنة السحابية في النسخ المبنية عبر GitHub Actions، أضف الأسرار التالية في `Settings > Secrets and variables > Actions`:
> - `GOOGLE_SERVICES_JSON`: محتوى ملف `app/google-services.json`.
> - `DEBUG_KEYSTORE_BASE64`: محتوى ملف `debug.keystore.base64` المطابق لبصمة SHA-1.

---

## للتواصل مع المطور (Contact the Developer)

<div align="center">
  <a href="https://wa.me/9647746088000">
    <img src="https://img.shields.io/badge/WhatsApp-%2B9647746088000-25D366?style=for-the-badge&logo=whatsapp&logoColor=white" alt="WhatsApp +9647746088000" />
  </a>
  &nbsp;&nbsp;
  <a href="https://instagram.com/0nusn">
    <img src="https://img.shields.io/badge/Instagram-%400nusn-E1306C?style=for-the-badge&logo=instagram&logoColor=white" alt="Instagram @0nusn" />
  </a>
</div>
