package uz.family.kassa;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String FOLDER = "Семейная касса";
    private static final String DATA_FILE = "kassa.json";
    private static final int REQ_FILE = 1;
    private static final int REQ_PERM = 2;
    private static final int KEEP_BACKUPS = 30;

    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private boolean hadAccess;
    private boolean askedThisLaunch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setTextZoom(100);

        web.addJavascriptInterface(new Bridge(), "Android");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("file".equals(uri.getScheme())) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (ActivityNotFoundException ignored) {
                }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                try {
                    startActivityForResult(Intent.createChooser(i, "Выберите файл копии"), REQ_FILE);
                } catch (ActivityNotFoundException e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });

        hadAccess = hasAccess();
        web.loadUrl("file:///android_asset/index.html");
        if (!hadAccess) askAccess();
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean now = hasAccess();
        if (now && !hadAccess) {
            hadAccess = true;
            web.evaluateJavascript("window.onStorageReady && onStorageReady()", null);
        }
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.onBack ? String(onBack()) : 'false'", value -> {
            if (!"\"true\"".equals(value) && !"true".equals(value)) MainActivity.super.onBackPressed();
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
            fileCallback = null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_PERM) onResume();
    }

    /* ---------------- storage ---------------- */

    private boolean hasAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return Environment.isExternalStorageManager();
        return checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void askAccess() {
        if (askedThisLaunch || isFinishing()) return;
        askedThisLaunch = true;
        new AlertDialog.Builder(this)
                .setTitle("Доступ к папке")
                .setMessage("Касса хранится в файле в папке «Документы/" + FOLDER + "». "
                        + "Чтобы программа могла его сохранять и открывать, разрешите доступ к файлам.\n\n"
                        + "На следующем экране включите переключатель «Семейная касса» и вернитесь назад.")
                .setPositiveButton("Разрешить", (d, w) -> openPermissionScreen())
                .setNegativeButton("Позже", null)
                .show();
    }

    private void openPermissionScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
        } else {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE}, REQ_PERM);
        }
    }

    private File publicDir() {
        return new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), FOLDER);
    }

    private File privateDir() {
        File d = getExternalFilesDir(null);
        return d != null ? d : getFilesDir();
    }

    /** Folder where the cash book lives right now. */
    private File dataDir() {
        File d = hasAccess() ? publicDir() : privateDir();
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static String read(File f) throws Exception {
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[(int) f.length()];
            int off = 0, n;
            while (off < buf.length && (n = in.read(buf, off, buf.length - off)) > 0) off += n;
            return new String(buf, 0, off, StandardCharsets.UTF_8);
        }
    }

    private static void write(File f, String text) throws Exception {
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        try (OutputStream out = new FileOutputStream(tmp)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
        if (f.exists() && !f.delete()) throw new Exception("cannot replace " + f);
        if (!tmp.renameTo(f)) throw new Exception("cannot rename " + tmp);
    }

    private void dailyBackup(File dir, String json) {
        try {
            File b = new File(dir, "backups");
            if (!b.exists()) b.mkdirs();
            String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            write(new File(b, "kassa-" + day + ".json"), json);
            File[] all = b.listFiles((d, name) -> name.startsWith("kassa-") && name.endsWith(".json"));
            if (all != null && all.length > KEEP_BACKUPS) {
                Arrays.sort(all, (x, y) -> x.getName().compareTo(y.getName()));
                for (int i = 0; i < all.length - KEEP_BACKUPS; i++) all[i].delete();
            }
        } catch (Exception ignored) {
        }
    }

    private static String mime(File f) {
        return f.getName().toLowerCase(Locale.ROOT).endsWith(".pdf") ? "application/pdf"
                : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    }

    /** Строка для JSON-ответа. */
    private static String q(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 0x20) b.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
            else b.append(c);
        }
        return b.append('"').toString();
    }

    private class Bridge {
        @JavascriptInterface
        public String load() {
            try {
                File f = new File(dataDir(), DATA_FILE);
                if (f.exists()) return read(f);
                // migrate from app-private storage once access to Documents is granted
                File old = new File(privateDir(), DATA_FILE);
                if (hasAccess() && old.exists()) {
                    String s = read(old);
                    write(f, s);
                    return s;
                }
            } catch (Exception ignored) {
            }
            return "";
        }

        @JavascriptInterface
        public boolean save(String json) {
            try {
                File dir = dataDir();
                write(new File(dir, DATA_FILE), json);
                dailyBackup(dir, json);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public String saveFile(String name, String data) {
            try {
                String safe = name.replaceAll("[\\\\/:*?\"<>|]", "_");
                File dir = new File(dataDir(), "export");
                if (!dir.exists()) dir.mkdirs();
                write(new File(dir, safe), data);
                return where() + "/export/" + safe;
            } catch (Exception e) {
                return "";
            }
        }

        /**
         * Отчёт за период в Excel (.xlsx) или PDF — в папку export рядом с кассой.
         * Ответ для интерфейса: {"path": полный путь, "shown": как показать человеку} или {"error": "..."}.
         */
        @JavascriptInterface
        public String exportReport(String format, String name, String json) {
            try {
                Report r = ReportJson.parse(json);
                boolean pdf = "pdf".equals(format);
                String safe = name.replaceAll("[\\\\/:*?\"<>|]", "_");
                if (!safe.toLowerCase(Locale.ROOT).endsWith(pdf ? ".pdf" : ".xlsx")) safe += pdf ? ".pdf" : ".xlsx";
                File dir = new File(dataDir(), "export");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, safe);
                File tmp = new File(dir, safe + ".tmp");
                try (OutputStream out = new FileOutputStream(tmp)) {
                    if (pdf) AndroidPdf.write(r, out); else Xlsx.write(r, out);
                }
                if (f.exists() && !f.delete()) throw new Exception("файл занят");
                if (!tmp.renameTo(f)) throw new Exception("не удалось переименовать");
                return "{\"path\":" + q(f.getAbsolutePath()) + ",\"shown\":" + q(where() + "/export/" + safe) + "}";
            } catch (Throwable e) {
                return "{\"error\":" + q(String.valueOf(e.getMessage())) + "}";
            }
        }

        /** Открыть файл подходящей программой (Excel, Google Таблицы, просмотр PDF). false — такой программы нет. */
        @JavascriptInterface
        public boolean openFile(String path) {
            try {
                File f = new File(path);
                Uri u = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".files", f);
                Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(u, mime(f))
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                if (i.resolveActivity(getPackageManager()) == null && Build.VERSION.SDK_INT < 30) return false;
                runOnUiThread(() -> {
                    try { startActivity(i); }
                    catch (ActivityNotFoundException e) {
                        Toast.makeText(MainActivity.this, "Нет программы, чтобы открыть файл. Нажмите «Поделиться».", Toast.LENGTH_LONG).show();
                    }
                });
                return true;
            } catch (Throwable e) {
                return false;
            }
        }

        /** Отправить файл: Telegram, почта, Google Диск… */
        @JavascriptInterface
        public void shareFile(String path) {
            try {
                File f = new File(path);
                Uri u = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".files", f);
                Intent i = new Intent(Intent.ACTION_SEND).setType(mime(f)).putExtra(Intent.EXTRA_STREAM, u)
                        .putExtra(Intent.EXTRA_SUBJECT, f.getName()).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                Intent chooser = Intent.createChooser(i, "Отправить отчёт");
                chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                runOnUiThread(() -> {
                    try { startActivity(chooser); } catch (Exception ignored) { }
                });
            } catch (Throwable ignored) {
            }
        }

        @JavascriptInterface
        public boolean hasAccess() {
            return MainActivity.this.hasAccess();
        }

        @JavascriptInterface
        public String where() {
            return MainActivity.this.hasAccess() ? "Документы/" + FOLDER : "память приложения";
        }

        @JavascriptInterface
        public void askAccess() {
            runOnUiThread(MainActivity.this::openPermissionScreen);
        }
    }
}
