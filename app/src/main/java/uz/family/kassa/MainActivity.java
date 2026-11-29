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
