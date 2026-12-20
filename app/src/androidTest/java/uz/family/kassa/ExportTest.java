package uz.family.kassa;

import android.content.Context;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Проверка на настоящем Android: отчёт в PDF и Excel создаётся, файл можно отдать другой программе. */
@RunWith(AndroidJUnit4.class)
public class ExportTest {
    @Test
    public void pdfAndXlsx() throws Exception {
        Context test = InstrumentationRegistry.getInstrumentation().getContext();
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String json;
        try (InputStream in = test.getAssets().open("report.json")) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            json = new String(b.toByteArray(), StandardCharsets.UTF_8);
        }
        Report r = ReportJson.parse(json);
        assertEquals(82, r.rows.size());

        File pdf = new File(app.getFilesDir(), "test-report.pdf");
        try (OutputStream o = new FileOutputStream(pdf)) { AndroidPdf.write(r, o); }
        assertTrue("PDF пустой", pdf.length() > 2000);

        File xlsx = new File(app.getFilesDir(), "test-report.xlsx");
        try (OutputStream o = new FileOutputStream(xlsx)) { Xlsx.write(r, o); }
        assertTrue("XLSX пустой", xlsx.length() > 2000);

        Uri u = FileProvider.getUriForFile(app, app.getPackageName() + ".files", pdf);
        assertTrue(u.toString().startsWith("content://" + app.getPackageName() + ".files/"));
        File ext = new File(app.getExternalFilesDir(null), "x.pdf");
        try (OutputStream o = new FileOutputStream(ext)) { o.write(1); }
        FileProvider.getUriForFile(app, app.getPackageName() + ".files", ext);
    }
}
