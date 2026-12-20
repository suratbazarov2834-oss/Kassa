package uz.family.kassa;

import java.util.ArrayList;
import java.util.List;

/**
 * Раскладка PDF-отчёта на страницах A4 (595 × 842 pt). Рисует через Gfx — на телефоне это Canvas
 * страницы PdfDocument, в проверке на компьютере — обычная картинка. Сначала считаем страницы
 * (рисуем «вхолостую»), потом рисуем по-настоящему с «стр. X из Y».
 */
public final class PdfReport {
    private PdfReport() {}

    public interface Gfx {
        float width(String s, float size, boolean bold);
        /** y — базовая линия; align: 0 влево, 1 по центру, 2 вправо от x */
        void text(String s, float x, float y, float size, boolean bold, int color, int align);
        void rect(float x, float y, float w, float h, float radius, int color);
        void line(float x1, float y1, float x2, float y2, float width, int color);
    }

    public interface Pages {
        Gfx begin(int pageNo);
        void end();
    }

    public static final float W = 595, H = 842, M = 36, CW = W - 2 * M;
    private static final float BOTTOM = H - M - 16; // ниже — подвал
    private static final int INK = 0xFF16181D, MUT = 0xFF6B7080, LINE = 0xFFE3E0D8, NAVY = 0xFF1B2747,
            GREEN = 0xFF11795A, GREEN_BG = 0xFFE3F3EC, RED = 0xFFC03A26, RED_BG = 0xFFFBE8E4,
            VIOLET = 0xFF5146C9, GRAY_BG = 0xFFF3F1EC, ZEBRA = 0xFFF8F7F4, BAR = 0xFFF0C9C1, BAR_IN = 0xFFBFE3D3;

    /** Рисует отчёт; total — сколько всего страниц (0 при первом, подсчётном проходе). Возвращает число страниц. */
    public static int render(Report r, Pages pages, int total) {
        State s = new State(r, pages, total);
        s.newPage();
        s.header();
        s.summary();
        s.categories();
        s.who();
        s.entries();
        s.finish();
        return s.page;
    }

    private static final class State {
        final Report r;
        final Pages pages;
        final int total;
        Gfx g;
        int page = 0;
        float y;

        State(Report r, Pages pages, int total) { this.r = r; this.pages = pages; this.total = total; }

        void newPage() {
            if (g != null) { footer(); pages.end(); }
            page++;
            g = pages.begin(page);
            y = M;
            g.rect(0, 0, W, 5, 0, NAVY);
        }

        void finish() { footer(); pages.end(); g = null; }

        void footer() {
            float fy = H - M + 6;
            g.line(M, fy - 12, W - M, fy - 12, 0.5f, LINE);
            g.text(fit(r.title + " · " + r.period, CW - 90, 8, false), M, fy, 8, false, MUT, 0);
            g.text("стр. " + page + (total > 0 ? " из " + total : ""), W - M, fy, 8, false, MUT, 2);
        }

        /** Хватит ли места; нет — новая страница. */
        boolean need(float h) {
            if (y + h <= BOTTOM) return false;
            newPage();
            return true;
        }

        // ---------- шапка ----------
        void header() {
            y += 22;
            g.text(r.title, M, y, 20, true, NAVY, 0);
            g.text("Сформирован " + r.generated, W - M, y, 8.5f, false, MUT, 2);
            y += 18;
            g.text("Отчёт: " + r.period, M, y, 12, true, INK, 0);
            String range = (r.from.isEmpty() ? "с начала" : Report.dmy(r.from)) + " — " + (r.to.isEmpty() ? "по сегодня" : Report.dmy(r.to));
            g.text(range + " · записей: " + r.rows.size(), W - M, y, 9, false, MUT, 2);
            y += 14;
        }

        // ---------- итоги ----------
        void summary() {
            float gap = 8, bw = (CW - 2 * gap) / 3, bh = 54;
            box(M, bw, bh, "ДОХОДЫ", r.inU, r.inD, GREEN_BG, GREEN, false);
            box(M + bw + gap, bw, bh, "РАСХОДЫ", r.outU, r.outD, RED_BG, RED, false);
            box(M + 2 * (bw + gap), bw, bh, "РАЗНИЦА", r.inU - r.outU, r.inD - r.outD, GRAY_BG, INK, true);
            y += bh + 14;
            float cx = M + CW * 0.55f, cx2 = W - M;
            g.text("Сум", cx, y, 8.5f, true, MUT, 2);
            g.text("Доллары", cx2, y, 8.5f, true, MUT, 2);
            y += 13;
            kv("Остаток на начало периода", r.startU, r.startD, false);
            if (r.hasExchange()) kv("Обмен валюты (итог)", r.exU, r.exD, false);
            kv("Остаток на конец периода", r.endU, r.endD, true);
            y += 6;
        }

        void box(float x, float w, float h, String label, double u, double d, int bg, int color, boolean signed) {
            g.rect(x, y, w, h, 8, bg);
            g.text(label, x + 10, y + 15, 7.5f, true, color, 0);
            String a = signed ? Report.signed(u, "UZS") : Report.money(u, "UZS");
            String b = signed ? Report.signed(d, "USD") : Report.money(d, "USD");
            float size = fitSize(a, w - 20, 14, 8, true);
            g.text(a, x + 10, y + 33, size, true, signed ? (u < 0 ? RED : INK) : color, 0);
            g.text(fit(b, w - 20, 9.5f, false), x + 10, y + 47, 9.5f, false, MUT, 0);
        }

        void kv(String k, double u, double d, boolean bold) {
            g.line(M, y + 4, W - M, y + 4, 0.5f, LINE);
            g.text(k, M, y, 10, bold, INK, 0);
            g.text(Report.money(u, "UZS"), M + CW * 0.55f, y, 10, bold, INK, 2);
            g.text(Report.money(d, "USD"), W - M, y, 10, bold, INK, 2);
            y += 17;
        }

        void section(String t) {
            need(48);
            y += 14;
            g.text(t, M, y, 12.5f, true, NAVY, 0);
            y += 8;
        }

        // ---------- категории ----------
        void categories() {
            section("Расходы по категориям");
            if (r.cats.isEmpty()) { y += 12; g.text("Расходов за период нет", M, y, 9.5f, false, MUT, 0); y += 6; return; }
            for (String cur : new String[]{"UZS", "USD"}) {
                List<Report.Cat> list = new ArrayList<>();
                double tot = 0, max = 0;
                for (Report.Cat c : r.cats) if (cur.equals(c.cur)) { list.add(c); tot += c.amount; max = Math.max(max, c.amount); }
                if (list.isEmpty()) continue;
                need(30);
                y += 14;
                g.text("USD".equals(cur) ? "В долларах" : "В сумах", M, y, 8.5f, true, MUT, 0);
                y += 4;
                for (Report.Cat c : list) {
                    if (need(18)) { y += 4; }
                    y += 13;
                    float barX = M + 150, barW = CW - 150 - 150;
                    g.text(fit(c.name, 140, 9.5f, false), M, y, 9.5f, false, INK, 0);
                    g.rect(barX, y - 7, barW, 6, 3, GRAY_BG);
                    g.rect(barX, y - 7, (float) Math.max(3, barW * c.amount / max), 6, 3, BAR);
                    g.text(Report.money(c.amount, cur), W - M - 42, y, 9.5f, true, INK, 2);
                    g.text(Math.round(c.amount / tot * 100) + "%", W - M, y, 9, false, MUT, 2);
                    y += 4;
                }
            }
            y += 4;
        }

        // ---------- кто принёс ----------
        void who() {
            section("Кто сколько принёс");
            if (r.who.isEmpty()) { y += 12; g.text("Доходов за период нет", M, y, 9.5f, false, MUT, 0); y += 6; return; }
            y += 12;
            g.text("Сум", M + CW * 0.55f, y, 8.5f, true, MUT, 2);
            g.text("Доллары", W - M, y, 8.5f, true, MUT, 2);
            y += 4;
            for (Report.Who w : r.who) {
                if (need(18)) { y += 4; }
                y += 13;
                g.text(fit(w.name, CW * 0.4f, 10, false), M, y, 10, false, INK, 0);
                g.text(w.uzs != 0 ? Report.money(w.uzs, "UZS") : "—", M + CW * 0.55f, y, 10, true, GREEN, 2);
                g.text(w.usd != 0 ? Report.money(w.usd, "USD") : "—", W - M, y, 10, true, GREEN, 2);
                g.line(M, y + 4, W - M, y + 4, 0.5f, LINE);
                y += 4;
            }
            y += 4;
        }

        // ---------- все записи ----------
        static final float[] COLS = {0, 56, 104, 210, 282, 400}; // смещения колонок: дата, тип, категория, кто, сумма(до 400 вправо), описание
        static final float ROW = 17;

        void tableHead(boolean cont) {
            y += 4;
            g.rect(M, y, CW, 18, 4, GRAY_BG);
            float b = y + 12.5f;
            g.text("Дата", M + 6 + COLS[0], b, 8.5f, true, MUT, 0);
            g.text("Тип", M + 6 + COLS[1], b, 8.5f, true, MUT, 0);
            g.text("Категория", M + 6 + COLS[2], b, 8.5f, true, MUT, 0);
            g.text("Кто", M + 6 + COLS[3], b, 8.5f, true, MUT, 0);
            g.text("Сумма", M + COLS[5] - 8, b, 8.5f, true, MUT, 2);
            g.text(cont ? "Описание (продолжение)" : "Описание", M + 6 + COLS[5], b, 8.5f, true, MUT, 0);
            y += 18;
        }

        void entries() {
            section("Все записи за период (" + r.rows.size() + ")");
            if (r.rows.isEmpty()) { y += 12; g.text("Записей нет", M, y, 9.5f, false, MUT, 0); return; }
            need(18 + ROW * 2);
            tableHead(false);
            int i = 0;
            for (Report.Row x : r.rows) {
                if (y + ROW > BOTTOM) { newPage(); y += 6; tableHead(true); }
                if (i++ % 2 == 1) g.rect(M, y, CW, ROW, 0, ZEBRA);
                float b = y + 12;
                int col = "in".equals(x.type) ? GREEN : "out".equals(x.type) ? RED : VIOLET;
                g.text(Report.dmy(x.date), M + 6 + COLS[0], b, 8.5f, false, INK, 0);
                g.text(Report.typeName(x.type), M + 6 + COLS[1], b, 8.5f, false, col, 0);
                g.text(fit(x.cat, COLS[3] - COLS[2] - 10, 8.5f, false), M + 6 + COLS[2], b, 8.5f, false, INK, 0);
                g.text(fit(x.who, COLS[4] - COLS[3] - 10, 8.5f, false), M + 6 + COLS[3], b, 8.5f, false, INK, 0);
                String amt = Report.rowAmount(x);
                float amtW = COLS[5] - COLS[4] - 6;
                float sz = fitSize(amt, amtW, 9, 6.5f, true);
                g.text(fit(amt, amtW, sz, true), M + COLS[5] - 8, b, sz, true, col, 2);
                String note = x.note == null ? "" : x.note.replace('\n', ' ');
                g.text(fit(note, CW - COLS[5] - 10, 8.5f, false), M + 6 + COLS[5], b, 8.5f, false, MUT, 0);
                y += ROW;
            }
            g.line(M, y, W - M, y, 0.5f, LINE);
            // итого по таблице
            y += 14;
            if (y > BOTTOM) { newPage(); y += 14; }
            g.text("Итого доходов: " + Report.money(r.inU, "UZS") + " и " + Report.money(r.inD, "USD")
                    + " · расходов: " + Report.money(r.outU, "UZS") + " и " + Report.money(r.outD, "USD"), M, y, 8.5f, false, MUT, 0);
        }

        // ---------- текст ----------
        String fit(String s, float max, float size, boolean bold) {
            if (s == null) return "";
            if (g.width(s, size, bold) <= max) return s;
            String e = "…";
            int lo = 0, hi = s.length();
            while (lo < hi) {
                int mid = (lo + hi + 1) / 2;
                if (g.width(s.substring(0, mid) + e, size, bold) <= max) lo = mid; else hi = mid - 1;
            }
            return s.substring(0, lo).trim() + e;
        }

        float fitSize(String s, float max, float size, float min, boolean bold) {
            float z = size;
            while (z > min && g.width(s, z, bold) > max) z -= 0.5f;
            return z;
        }
    }
}
