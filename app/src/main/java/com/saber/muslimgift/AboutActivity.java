package com.saber.muslimgift;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import android.app.Activity;

import java.io.File;

public class AboutActivity extends Activity {
    private static final int REQ_WRITE_STORAGE = 301;
    private boolean pendingShare;
    private boolean pendingInstall;
    private TextView tvApkStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        tvApkStatus = findViewById(R.id.tvApkStatus);
        if (tvApkStatus != null) tvApkStatus.setText("لم يتم نسخ التطبيق بعد. اضغط \"نسخ التطبيق APK\" أو \"مشاركة التطبيق APK\".");

        TextView tvApp = findViewById(R.id.tvAppInfo);
        tvApp.setText(
                "سراج المسلم تطبيق أندرويد مجاني يساعد المسلم على الصلاة والأذكار اليومية.\n\n"
                + "أهم الخصائص:\n"
                + "• مواقيت صلاة دقيقة مع اختيار طريقة الحساب والمنطقة الزمنية.\n"
                + "• أذان لكل صلاة مع إمكانية صوت مختلف لكل صلاة وتنبيه قبل الأذان.\n"
                + "• مكتبة أصوات موحدة: أذانات، تكبيرات، قرآن، رمضان، أذكار؛ تنزيل/تشغيل/حذف/تعيين.\n"
                + "• تحديد الموقع عبر الإنترنت تلقائياً عند السفر، مع بقاء الخيار اليدوي وGPS.\n"
                + "• اتجاه القبلة، الأذكار، السبحة، الرقية، والمزيد.\n"
                + "• مصحف مكتوب ومسموع بالروايات وأئمة التلاوة، مع حفظ الموضع وتنزيل الآيات.\n"
                + "• واجهة مصغّرة للشاشة الرئيسية والإشعارات وشاشة القفل تعرض التاريخين والوقت والمتبقي على الصلاة والمواسم والموقع.\n\n"
                + "دليل الاستعمال السريع:\n"
                + "1) من الإعدادات: اختر الموقع (يدوي/إنترنت/GPS)، وتُحفظ التغييرات تلقائياً.\n"
                + "2) من مكتبة الأصوات: ابحث عن المؤذن، اضغط الاسم ثم اختر تشغيل/تنزيل/تعيين.\n"
                + "3) لتخصيص صوت صلاة معينة: الإعدادات > إعداد كل صلاة على حدة.\n"
                + "4) للتذكير قبل الأذان: فعّل \"تنبيه قبل الأذان\" وحدد الدقائق.\n"
                + "5) إذا لم يعمل الصوت في الخلفية: فعّل استثناء تحسين البطارية من الإعدادات.\n"
                + "6) زر الإيقاف في شاشة مواقيت الصلاة يوقف الأذان الحالي.\n\n"
                + "الأصوات المتاحة محلياً تعمل بدون إنترنت، ويمكن تنزيل الأصوات الأخرى عند الحاجة."
                + "المصحف والكتب المضافة تُفتح عبر الإنترنت عند استخدامها."
        );
        TextView tv = findViewById(R.id.tvDevInfo);
        String info = "الاسم الكامل: صابر عوض حسين أحمد الزبيري\n"
                + "اللقب: المبرمج الكفيف\n\n"
                + "• قارئ قرآن\n"
                + "• كفيف منذ الولادة\n"
                + "• بكالوريوس لغة عربية\n"
                + "• مبرمج – كاتب – منشد\n\n"
                + "الملف الشخصي:\n"
                + "خبير مكفوفين في مجال التقنية ومطور تطبيقات Android.\n\n"
                + "التخصص:\n"
                + "تطوير تطبيقات الهاتف المحمول والمواقع الإلكترونية.\n\n"
                + "الخبرة:\n"
                + "أكثر من 5 سنوات في مجال التطوير.\n\n"
                + "رسالة:\n"
                + "تطبيق سراج المسلم صُمّم ليكون رفيقاً يومياً للمسلم، مع عناية خاصة بإتاحة الوصول للمكفوفين وضعاف البصر.";
        tv.setText(info);

        bindDial(R.id.btnCall, "tel:771674355");
        bindDial(R.id.btnSms, "smsto:771674355");
        bindUrl(R.id.btnWhatsapp, "https://api.whatsapp.com/send?phone=967735656056");
        bindEmail(R.id.btnEmail, "saberawid09@gmail.com");
        bindUrl(R.id.btnYoutube, "https://youtube.com/@saberal-zubiri7742");
        bindUrl(R.id.btnFacebook, "https://www.facebook.com/profile.php?id=100012236148047");
        bindUrl(R.id.btnTiktok, "https://www.tiktok.com/@saberal_zubiry1994");
        bindUrl(R.id.btnInstagram, "https://www.instagram.com/saberawid099999563695120");
        Button saveApk = findViewById(R.id.btnSaveApk);
        if (saveApk != null) saveApk.setOnClickListener(v -> ensureStorageAccess(false, false));
        Button installApk = findViewById(R.id.btnInstallCurrentApk);
        if (installApk != null) installApk.setOnClickListener(v -> ensureStorageAccess(false, true));
        Button shareApk = findViewById(R.id.btnShareApk);
        if (shareApk != null) shareApk.setOnClickListener(v -> ensureStorageAccess(true));
        Button checkUpdate = findViewById(R.id.btnCheckUpdate);
        if (checkUpdate != null) checkUpdate.setOnClickListener(v -> UpdateManager.checkAsync(this, true, true));
        Button setUpdateUrl = findViewById(R.id.btnSetUpdateUrl);
        if (setUpdateUrl != null) setUpdateUrl.setOnClickListener(v -> showSetUpdateUrlDialog());
        Button rollback = findViewById(R.id.btnRollback);
        if (rollback != null) rollback.setOnClickListener(v -> showRollbackDialog());

        String action = getIntent().getStringExtra("apk_action");
        if ("copy".equals(action) || "share".equals(action)) {
            ensureStorageAccess("share".equals(action));
        }
        if (getIntent().getBooleanExtra("open_updates", false)) {
            showUpdateDialog();
        }
    }

    private void showUpdateDialog() {
        Prefs prefs = new Prefs(this);
        String name = prefs.getString(UpdateManager.PREF_LATEST_VERSION_NAME, UpdateManager.currentVersionName(this));
        int code = prefs.getInt(UpdateManager.PREF_LATEST_VERSION_CODE, UpdateManager.currentVersionCode(this));
        String notes = prefs.getString(UpdateManager.PREF_LATEST_NOTES, "");
        String apkUrl = prefs.getString(UpdateManager.PREF_LATEST_APK_URL, "");
        String msg = "الإصدار الحالي: " + UpdateManager.currentVersionName(this) + " (" + UpdateManager.currentVersionCode(this) + ")"
                + "\nآخر إصدار معروف: " + name + " (" + code + ")"
                + (notes == null || notes.trim().isEmpty() ? "" : "\n\nما الجديد:\n" + notes)
                + (apkUrl == null || apkUrl.trim().isEmpty() ? "\n\nلم يتم ضبط رابط APK للتحديث بعد." : "\n\nرابط التحديث جاهز.");
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this)
                .setTitle("تحديث التطبيق")
                .setMessage(msg)
                .setPositiveButton("التحقق الآن", (d, w) -> UpdateManager.checkAsync(this, true, true))
                .setNegativeButton("إغلاق", null);
        if (apkUrl != null && !apkUrl.trim().isEmpty() && code > UpdateManager.currentVersionCode(this)) {
            final String fUrl = apkUrl; final String fName = name; final int fCode = code;
            b.setNeutralButton("تنزيل/تثبيت التحديث", (d, w) -> UpdateManager.downloadAndInstall(this, fUrl, fName, fCode));
        } else {
            b.setNeutralButton("تثبيت النسخة الحالية", (d, w) -> ensureStorageAccess(false, true));
        }
        b.show();
    }

    private void showRollbackDialog() {
        final java.util.ArrayList<File> apks = UpdateManager.listDownloadedApks(this);
        if (apks.isEmpty()) {
            Toast.makeText(this, "لا توجد نسخ APK محفوظة بعد. بعد تثبيت هذا الإصدار، انسخ ملف التحديث إلى مجلد Downloads ثم ارجع إلى هذه الشاشة.", Toast.LENGTH_LONG).show();
            return;
        }
        String[] names = new String[apks.size()];
        for (int i = 0; i < apks.size(); i++) names[i] = apks.get(i).getName();
        new android.app.AlertDialog.Builder(this)
                .setTitle("ملفات التحديث/النسخ المحفوظة")
                .setItems(names, (d, which) -> UpdateManager.installApk(this, apks.get(which)))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showSetUpdateUrlDialog() {
        final Prefs prefs = new Prefs(this);
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setHint("https://example.com/update.json");
        String cur = prefs.getString(UpdateManager.PREF_UPDATE_URL, UpdateManager.DEFAULT_UPDATE_URL);
        if (cur == null || cur.trim().isEmpty()) cur = UpdateManager.DEFAULT_UPDATE_URL;
        et.setText(cur);
        new android.app.AlertDialog.Builder(this)
                .setTitle("رابط ملف التحديث (JSON)")
                .setMessage("ضع رابط update.json الذي يحتوي: versionCode, versionName, apkUrl, notes")
                .setView(et)
                .setPositiveButton("حفظ", (d, w) -> {
                    prefs.putString(UpdateManager.PREF_UPDATE_URL, et.getText().toString().trim());
                    Toast.makeText(this, "تم حفظ رابط التحديث", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void ensureStorageAccess(boolean share) {
        ensureStorageAccess(share, false);
    }

    private void ensureStorageAccess(boolean share, boolean install) {
        if (android.os.Build.VERSION.SDK_INT >= 23 && android.os.Build.VERSION.SDK_INT <= 28
                && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pendingShare = share;
            pendingInstall = install;
            requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_WRITE_STORAGE);
            Toast.makeText(this, "امنح إذن التخزين لنسخ ملف APK", Toast.LENGTH_LONG).show();
            return;
        }
        saveAndShareApk(share, install);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_WRITE_STORAGE) {
            saveAndShareApk(pendingShare, pendingInstall);
            pendingShare = false;
            pendingInstall = false;
        }
    }

    private void copyApk(File src, File out) throws Exception {
        File parent = out.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) throw new Exception("تعذر إنشاء مجلد الحفظ");
        try (java.io.FileInputStream in = new java.io.FileInputStream(src);
             java.io.FileOutputStream os = new java.io.FileOutputStream(out)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            os.flush();
        }
        if (out.length() != src.length()) throw new Exception("حجم النسخة لا يساوي حجم التطبيق");
    }

    private void saveAndShareApk(boolean share) {
        saveAndShareApk(share, false);
    }

    private void saveAndShareApk(boolean share, boolean install) {
        try {
            File src = new File(getApplicationInfo().sourceDir);
            File out = new File(new File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "SirajAlMuslim"), "siraj-al-muslim-debug.apk");
            try {
                copyApk(src, out);
            } catch (Exception publicError) {
                File fallbackDir = getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS);
                if (fallbackDir == null) fallbackDir = new File(getFilesDir(), "downloads");
                out = new File(fallbackDir, "siraj-al-muslim-debug.apk");
                copyApk(src, out);
            }
            String message = "تم نسخ التطبيق كاملاً (" + out.length() + " بايت) إلى: " + out.getAbsolutePath();
            if (tvApkStatus != null) tvApkStatus.setText(message);
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            if (share) {
                Uri uri = Uri.parse("content://" + AppFileProvider.AUTHORITY + "/external_files/" + out.getAbsolutePath());
                Intent si = new Intent(Intent.ACTION_SEND);
                si.setType("application/vnd.android.package-archive");
                si.putExtra(Intent.EXTRA_SUBJECT, "سراج المسلم APK");
                si.putExtra(Intent.EXTRA_STREAM, uri);
                si.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(si, "مشاركة تطبيق سراج المسلم APK"));
            }
            if (install) {
                if (android.os.Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
                    Intent i = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                    i.setData(Uri.parse("package:" + getPackageName()));
                    try { startActivity(i); } catch (Exception ignored) {}
                    Toast.makeText(this, "فعّل السماح بتثبيت التطبيقات من هذا التطبيق ثم اضغط تثبيت النسخة الحالية مجدداً", Toast.LENGTH_LONG).show();
                } else {
                    UpdateManager.installApk(this, out);
                }
            }
        } catch (Exception e) {
            String message = "تعذر نسخ/مشاركة/تثبيت التطبيق: " + e.getMessage();
            if (tvApkStatus != null) tvApkStatus.setText(message);
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }

    private void bindDial(int id, String uri) {
        Button b = findViewById(id);
        b.setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse(uri))); }
            catch (Exception e) { Toast.makeText(this, "تعذر فتح التطبيق", Toast.LENGTH_SHORT).show(); }
        });
    }

    private void bindUrl(int id, String url) {
        Button b = findViewById(id);
        b.setOnClickListener(v -> {
            try {
                String label = b.getText() == null ? "رابط" : b.getText().toString();
                Intent i = new Intent(this, WebViewActivity.class);
                i.putExtra("url", url);
                i.putExtra("title", label);
                startActivity(i);
            } catch (Exception e) { Toast.makeText(this, "تعذر فتح المحتوى داخل التطبيق", Toast.LENGTH_SHORT).show(); }
        });
    }

    private void bindEmail(int id, String email) {
        Button b = findViewById(id);
        b.setOnClickListener(v -> {
            try {
                Intent i = new Intent(Intent.ACTION_SENDTO);
                i.setData(Uri.parse("mailto:" + email));
                i.putExtra(Intent.EXTRA_EMAIL, new String[]{email});
                startActivity(i);
            } catch (Exception e) { Toast.makeText(this, "تعذر فتح البريد", Toast.LENGTH_SHORT).show(); }
        });
    }
}
