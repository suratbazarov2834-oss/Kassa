package uz.family.kassa;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import java.io.OutputStream;

/** PDF на телефоне: системный PdfDocument, шрифт телефона (кириллица есть всегда). */
final class AndroidPdf {
    private AndroidPdf() {}

    static void write(Report r, OutputStream out) throws Exception {
        // 1-й проход: сколько страниц (рисуем в черновой документ)
        PdfDocument draft = new PdfDocument();
        int total;
        try { total = PdfReport.render(r, new Sink(draft), 0); } finally { draft.close(); }
        PdfDocument doc = new PdfDocument();
        try {
            PdfReport.render(r, new Sink(doc), total);
            doc.writeTo(out);
        } finally {
            doc.close();
        }
    }

    private static final class Sink implements PdfReport.Pages {
        final PdfDocument doc;
        PdfDocument.Page page;

        Sink(PdfDocument doc) { this.doc = doc; }

        @Override
        public PdfReport.Gfx begin(int pageNo) {
            page = doc.startPage(new PdfDocument.PageInfo.Builder((int) PdfReport.W, (int) PdfReport.H, pageNo).create());
            return new G(page.getCanvas());
        }

        @Override
        public void end() {
            if (page != null) doc.finishPage(page);
            page = null;
        }
    }

    private static final class G implements PdfReport.Gfx {
        final Canvas c;
        final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        static final Typeface REG = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL);
        static final Typeface BOLD = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);

        G(Canvas c) {
            this.c = c;
            fill.setStyle(Paint.Style.FILL);
            stroke.setStyle(Paint.Style.STROKE);
        }

        private Paint font(float size, boolean bold) {
            text.setTypeface(bold ? BOLD : REG);
            text.setTextSize(size);
            return text;
        }

        @Override
        public float width(String s, float size, boolean bold) {
            return font(size, bold).measureText(s == null ? "" : s);
        }

        @Override
        public void text(String s, float x, float y, float size, boolean bold, int color, int align) {
            if (s == null || s.isEmpty()) return;
            Paint p = font(size, bold);
            p.setColor(color);
            p.setTextAlign(align == 1 ? Paint.Align.CENTER : align == 2 ? Paint.Align.RIGHT : Paint.Align.LEFT);
            c.drawText(s, x, y, p);
            p.setTextAlign(Paint.Align.LEFT);
        }

        @Override
        public void rect(float x, float y, float w, float h, float radius, int color) {
            fill.setColor(color);
            if (radius > 0) c.drawRoundRect(new RectF(x, y, x + w, y + h), radius, radius, fill);
            else c.drawRect(x, y, x + w, y + h, fill);
        }

        @Override
        public void line(float x1, float y1, float x2, float y2, float width, int color) {
            stroke.setColor(color);
            stroke.setStrokeWidth(width);
            c.drawLine(x1, y1, x2, y2, stroke);
        }
    }
}
