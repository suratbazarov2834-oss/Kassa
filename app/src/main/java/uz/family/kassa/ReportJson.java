package uz.family.kassa;

import org.json.JSONArray;
import org.json.JSONObject;

/** Разбор отчёта, который прислал интерфейс (JSON) — только на телефоне (org.json есть в Android). */
final class ReportJson {
    private ReportJson() {}

    static Report parse(String json) throws Exception {
        JSONObject o = new JSONObject(json);
        Report r = new Report();
        r.title = o.optString("title", r.title);
        r.period = o.optString("period", "");
        r.from = o.optString("from", "");
        r.to = o.optString("to", "");
        r.generated = o.optString("generated", "");
        r.inU = o.optDouble("inU", 0); r.inD = o.optDouble("inD", 0);
        r.outU = o.optDouble("outU", 0); r.outD = o.optDouble("outD", 0);
        r.exU = o.optDouble("exU", 0); r.exD = o.optDouble("exD", 0);
        r.startU = o.optDouble("startU", 0); r.startD = o.optDouble("startD", 0);
        r.endU = o.optDouble("endU", 0); r.endD = o.optDouble("endD", 0);
        JSONArray cats = o.optJSONArray("cats");
        if (cats != null) for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.getJSONObject(i);
            r.cats.add(new Report.Cat(c.optString("name"), c.optString("cur", "UZS"), c.optDouble("amount", 0)));
        }
        JSONArray who = o.optJSONArray("who");
        if (who != null) for (int i = 0; i < who.length(); i++) {
            JSONObject w = who.getJSONObject(i);
            r.who.add(new Report.Who(w.optString("name"), w.optDouble("uzs", 0), w.optDouble("usd", 0)));
        }
        JSONArray rows = o.optJSONArray("rows");
        if (rows != null) for (int i = 0; i < rows.length(); i++) {
            JSONObject x = rows.getJSONObject(i);
            Report.Row row = new Report.Row();
            row.date = x.optString("date");
            row.type = x.optString("type");
            row.cat = x.optString("cat");
            row.who = x.optString("who");
            row.note = x.optString("note");
            row.amount = x.optDouble("amount", 0);
            row.cur = x.optString("cur", "UZS");
            row.amount2 = x.optDouble("amount2", 0);
            row.cur2 = x.optString("cur2", "");
            row.rate = x.optDouble("rate", 0);
            r.rows.add(row);
        }
        return r;
    }
}
