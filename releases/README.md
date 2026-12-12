# حزمة تثبيت Pivot (الأجزاء المقسّمة)

تم تقسيم ملف `Pivot-debug.apk` إلى أجزاء صغيرة (`pivot_part_01.bin` .. `pivot_part_11.bin`, حجم كل جزء <= 4 ميجابايت) خارج مجلد `app/` حتى لا يتم حذفها أثناء المزامنة أو ظهور أي علامات خطأ حمراء عليها.

## استخراج ملف الـ APK محلياً (خلال ثانية واحدة)

- **على Windows:** اضغط مرتين على الملف `assemble_apk.bat` داخل هذا المجلد لينتج لك `Pivot-debug.apk`.
- **على Linux أو macOS:** شغّل:
  ```bash
  bash assemble_apk.sh
  ```
- **باستخدام Python على أي نظام:**
  ```bash
  python3 assemble_apk.py
  ```

تقوم هذه الأدوات بدمج الأجزاء والتحقق من تطابق البصمة الرقمية (`Pivot-debug.apk.sha256`) تلقائياً.

## التحميل المباشر من GitHub (بعد عمل Push)

- **بوابة التحميل:** https://enterproo1599.github.io/Enter/
- **ملف الـ APK الجاهز (Releases):** https://github.com/enterproo1599/Enter/releases/latest
- **بناءات GitHub Actions:** https://github.com/enterproo1599/Enter/actions
