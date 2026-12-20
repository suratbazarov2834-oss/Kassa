package uz.family.kassa;

import java.util.ArrayList;
import java.util.List;

/** Отчёт за период: всё, что нужно для Excel и PDF (собирается в интерфейсе, приходит сюда готовым). */
public class Report {
    public String title = "Семейная касса";
    public String period = "";
    public String from = "", to = "";      // yyyy-mm-dd, пусто — без границы
    public String generated = "";
    public double inU, inD, outU, outD, exU, exD, startU, startD, endU, endD;
    public final List<Cat> cats = new ArrayList<>();
    public final List<Who> who = new ArrayList<>();
    public final List<Row> rows = new ArrayList<>();

    public static class Cat {
        public String name, cur;
        public double amount;
        public Cat(String name, String cur, double amount) { this.name = name; this.cur = cur; this.amount = amount; }
    }

    public static class Who {
        public String name;
        public double uzs, usd;
        public Who(String name, double uzs, double usd) { this.name = name; this.uzs = uzs; this.usd = usd; }
    }

    public static class Row {
        public String date = "", type = "", cat = "", who = "", note = "", cur = "UZS", cur2 = "";
        public double amount, amount2, rate;
    }

    // ---------- общие помощники для форматов ----------

    public static String typeName(String t) {
        return "in".equals(t) ? "Доход" : "out".equals(t) ? "Расход" : "Обмен";
    }

    public static String dmy(String d) {
        if (d == null || d.length() < 10) return d == null ? "" : d;
        return d.substring(8, 10) + "." + d.substring(5, 7) + "." + d.substring(0, 4);
    }

    /** 12 345 678 сум / 1 234,5 $ ; знак минуса — настоящий «−». */
    public static String money(double v, String cur) {
        return num(v, cur) + ("USD".equals(cur) ? " $" : " сум");
    }

    public static String signed(double v, String cur) {
        return (v > 0 ? "+" : "") + money(v, cur);
    }

    public static String num(double v, String cur) {
        boolean usd = "USD".equals(cur);
        boolean neg = v < 0;
        double a = Math.abs(v);
        long whole;
        String frac = "";
        if (usd) {
            long cents = Math.round(a * 100);
            whole = cents / 100;
            long c = cents % 100;
            if (c != 0) frac = "," + (c % 10 == 0 ? String.valueOf(c / 10) : String.format(java.util.Locale.US, "%02d", c));
        } else {
            whole = Math.round(a);
        }
        String w = Long.toString(whole);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < w.length(); i++) {
            if (i > 0 && (w.length() - i) % 3 == 0) sb.append('\u00A0');
            sb.append(w.charAt(i));
        }
        return (neg && (whole != 0 || !frac.isEmpty()) ? "−" : "") + sb + frac;
    }

    /** Сумма записи одной строкой: «−120 000 сум», «+3 500 000 сум», «100 $ → 1 278 000 сум». */
    public static String rowAmount(Row r) {
        if ("ex".equals(r.type)) return money(r.amount, r.cur) + " → " + money(r.amount2, r.cur2);
        return ("in".equals(r.type) ? "+" : "−") + money(r.amount, r.cur);
    }

    public boolean hasExchange() {
        return Math.abs(exU) > 0.004 || Math.abs(exD) > 0.004;
    }
}
