package uz.family.kassa;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Настоящий файл Excel (.xlsx) без сторонних библиотек: два листа — «Итоги» и «Записи».
 * Даты — настоящие даты Excel, суммы — числа (их можно складывать и фильтровать).
 */
public final class Xlsx {
    private Xlsx() {}

    // стили (индексы в cellXfs ниже)
    private static final int S_TEXT = 0, S_HEAD = 1, S_DATE = 2, S_INT = 3, S_DEC = 4, S_TITLE = 5, S_BOLD = 6,
            S_BINT = 7, S_BDEC = 8, S_GINT = 9, S_GDEC = 10, S_RINT = 11, S_RDEC = 12, S_SUB = 13, S_WRAP = 14;

    public static void write(Report r, OutputStream os) throws Exception {
        ZipOutputStream z = new ZipOutputStream(os);
        put(z, "[Content_Types].xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                        + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                        + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                        + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                        + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                        + "<Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                        + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
                        + "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>"
                        + "</Types>");
        put(z, "_rels/.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                        + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>"
                        + "</Relationships>");
        put(z, "docProps/core.xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" xmlns:dc=\"http://purl.org/dc/elements/1.1/\">"
                        + "<dc:title>" + x(r.title + " — " + r.period) + "</dc:title><dc:creator>Семейная касса</dc:creator></cp:coreProperties>");
        int n = r.rows.size();
        put(z, "xl/workbook.xml",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                        + "<bookViews><workbookView activeTab=\"0\"/></bookViews>"
                        + "<sheets><sheet name=\"Итоги\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"Записи\" sheetId=\"2\" r:id=\"rId2\"/></sheets>"
                        + (n > 0 ? "<definedNames><definedName name=\"_xlnm._FilterDatabase\" localSheetId=\"1\" hidden=\"1\">'Записи'!$A$1:$J$" + (n + 1) + "</definedName></definedNames>" : "")
                        + "</workbook>");
        put(z, "xl/_rels/workbook.xml.rels",
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                        + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/>"
                        + "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                        + "</Relationships>");
        put(z, "xl/styles.xml", styles());
        put(z, "xl/worksheets/sheet1.xml", summarySheet(r));
        put(z, "xl/worksheets/sheet2.xml", rowsSheet(r));
        z.finish();
        z.flush();
    }

    private static String styles() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<numFmts count=\"3\"><numFmt numFmtId=\"164\" formatCode=\"#,##0\"/><numFmt numFmtId=\"165\" formatCode=\"#,##0.00\"/><numFmt numFmtId=\"166\" formatCode=\"dd.mm.yyyy\"/></numFmts>"
                + "<fonts count=\"6\">"
                + "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                + "<font><b/><sz val=\"16\"/><color rgb=\"FF1B2747\"/><name val=\"Calibri\"/></font>"
                + "<font><sz val=\"11\"/><color rgb=\"FF11795A\"/><name val=\"Calibri\"/></font>"
                + "<font><sz val=\"11\"/><color rgb=\"FFC03A26\"/><name val=\"Calibri\"/></font>"
                + "<font><sz val=\"10\"/><color rgb=\"FF6B7080\"/><name val=\"Calibri\"/></font>"
                + "</fonts>"
                + "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE9EDF5\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>"
                + "<borders count=\"2\"><border><left/><right/><top/><bottom/><diagonal/></border>"
                + "<border><left/><right/><top/><bottom style=\"thin\"><color rgb=\"FFB8C0D0\"/></bottom><diagonal/></border></borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"15\">"
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"                                                     // 0 текст
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"1\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\"/>"   // 1 шапка
                + "<xf numFmtId=\"166\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"                           // 2 дата
                + "<xf numFmtId=\"164\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"                           // 3 целое
                + "<xf numFmtId=\"165\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>"                           // 4 дробное
                + "<xf numFmtId=\"0\" fontId=\"2\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"                                     // 5 заголовок
                + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"                                     // 6 жирный
                + "<xf numFmtId=\"164\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyNumberFormat=\"1\"/>"           // 7 жирное целое
                + "<xf numFmtId=\"165\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyNumberFormat=\"1\"/>"           // 8 жирное дробное
                + "<xf numFmtId=\"164\" fontId=\"3\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyNumberFormat=\"1\"/>"           // 9 зелёное целое
                + "<xf numFmtId=\"165\" fontId=\"3\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyNumberFormat=\"1\"/>"           // 10 зелёное дробное
                + "<xf numFmtId=\"164\" fontId=\"4\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyNumberFormat=\"1\"/>"           // 11 красное целое
                + "<xf numFmtId=\"165\" fontId=\"4\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyNumberFormat=\"1\"/>"           // 12 красное дробное
                + "<xf numFmtId=\"0\" fontId=\"5\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"                                     // 13 серый
                + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyAlignment=\"1\"><alignment wrapText=\"1\" vertical=\"top\"/></xf>" // 14 перенос
                + "</cellXfs>"
                + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
                + "</styleSheet>";
    }

    // ---------- лист «Итоги» ----------

    private static String summarySheet(Report r) {
        Sheet s = new Sheet();
        s.row().str(r.title, S_TITLE);
        s.row().str("Период: " + r.period + (r.from.isEmpty() && r.to.isEmpty() ? "" :
                " (" + (r.from.isEmpty() ? "начало" : Report.dmy(r.from)) + " — " + (r.to.isEmpty() ? "сегодня" : Report.dmy(r.to)) + ")"), S_BOLD);
        s.row().str("Сформирован: " + r.generated + " · записей: " + r.rows.size(), S_SUB);
        s.row();
        s.row().str("", S_HEAD).str("Сум", S_HEAD).str("Доллары", S_HEAD);
        s.row().str("Остаток на начало").num(r.startU, S_INT).num(r.startD, S_DEC);
        s.row().str("Доходы").num(r.inU, S_GINT).num(r.inD, S_GDEC);
        s.row().str("Расходы").num(r.outU, S_RINT).num(r.outD, S_RDEC);
        s.row().str("Разница (доходы − расходы)", S_BOLD).num(r.inU - r.outU, S_BINT).num(r.inD - r.outD, S_BDEC);
        if (r.hasExchange()) s.row().str("Обмен валюты (итог)").num(r.exU, S_INT).num(r.exD, S_DEC);
        s.row().str("Остаток на конец", S_BOLD).num(r.endU, S_BINT).num(r.endD, S_BDEC);
        s.row();
        s.row().str("Расходы по категориям", S_HEAD).str("Сум", S_HEAD).str("Доллары", S_HEAD);
        java.util.LinkedHashMap<String, double[]> cats = new java.util.LinkedHashMap<>();
        for (Report.Cat c : r.cats) {
            double[] v = cats.get(c.name);
            if (v == null) { v = new double[2]; cats.put(c.name, v); }
            if ("USD".equals(c.cur)) v[1] += c.amount; else v[0] += c.amount;
        }
        if (cats.isEmpty()) s.row().str("нет расходов", S_SUB);
        for (java.util.Map.Entry<String, double[]> e : cats.entrySet())
            s.row().str(e.getKey()).numOrEmpty(e.getValue()[0], S_INT).numOrEmpty(e.getValue()[1], S_DEC);
        s.row();
        s.row().str("Кто сколько принёс", S_HEAD).str("Сум", S_HEAD).str("Доллары", S_HEAD);
        if (r.who.isEmpty()) s.row().str("нет доходов", S_SUB);
        for (Report.Who w : r.who) s.row().str(w.name).numOrEmpty(w.uzs, S_INT).numOrEmpty(w.usd, S_DEC);
        return s.xml("<cols><col min=\"1\" max=\"1\" width=\"34\" customWidth=\"1\"/><col min=\"2\" max=\"3\" width=\"18\" customWidth=\"1\"/></cols>", null, false);
    }

    // ---------- лист «Записи» ----------

    private static String rowsSheet(Report r) {
        Sheet s = new Sheet();
        s.row().str("Дата", S_HEAD).str("Тип", S_HEAD).str("Категория", S_HEAD).str("Кто", S_HEAD).str("Сумма", S_HEAD)
                .str("Валюта", S_HEAD).str("Получено", S_HEAD).str("Валюта получено", S_HEAD).str("Курс", S_HEAD).str("Описание", S_HEAD);
        for (Report.Row x : r.rows) {
            Sheet row = s.row();
            row.date(x.date).str(Report.typeName(x.type)).str(x.cat).str(x.who);
            boolean usd = "USD".equals(x.cur);
            int st = "in".equals(x.type) ? (usd ? S_GDEC : S_GINT) : "out".equals(x.type) ? (usd ? S_RDEC : S_RINT) : (usd ? S_DEC : S_INT);
            row.num(x.amount, st).str(usd ? "$" : "сум");
            if ("ex".equals(x.type)) {
                row.num(x.amount2, "USD".equals(x.cur2) ? S_DEC : S_INT).str("USD".equals(x.cur2) ? "$" : "сум").num(Math.round(x.rate), S_INT);
            } else {
                row.str("").str("").str("");
            }
            row.str(x.note, S_TEXT);
        }
        String ref = r.rows.isEmpty() ? null : "A1:J" + (r.rows.size() + 1);
        return s.xml("<cols><col min=\"1\" max=\"1\" width=\"12\" customWidth=\"1\"/><col min=\"2\" max=\"2\" width=\"9\" customWidth=\"1\"/>"
                + "<col min=\"3\" max=\"3\" width=\"20\" customWidth=\"1\"/><col min=\"4\" max=\"4\" width=\"14\" customWidth=\"1\"/>"
                + "<col min=\"5\" max=\"5\" width=\"15\" customWidth=\"1\"/><col min=\"6\" max=\"6\" width=\"8\" customWidth=\"1\"/>"
                + "<col min=\"7\" max=\"7\" width=\"15\" customWidth=\"1\"/><col min=\"8\" max=\"8\" width=\"16\" customWidth=\"1\"/>"
                + "<col min=\"9\" max=\"9\" width=\"10\" customWidth=\"1\"/><col min=\"10\" max=\"10\" width=\"44\" customWidth=\"1\"/></cols>", ref, true);
    }

    // ---------- построитель листа ----------

    private static final class Sheet {
        private final StringBuilder data = new StringBuilder();
        private int rowNo = 0, col = 0;
        private boolean open = false;

        Sheet row() {
            close();
            rowNo++;
            col = 0;
            data.append("<row r=\"").append(rowNo).append("\">");
            open = true;
            return this;
        }

        private void close() { if (open) { data.append("</row>"); open = false; } }

        private String ref() { return colName(col++) + rowNo; }

        Sheet str(String v) { return str(v, S_TEXT); }

        Sheet str(String v, int style) {
            String r = ref();
            if (v == null || v.isEmpty()) {
                if (style != S_TEXT) data.append("<c r=\"").append(r).append("\" s=\"").append(style).append("\"/>");
                return this;
            }
            data.append("<c r=\"").append(r).append("\" t=\"inlineStr\"").append(style != S_TEXT ? " s=\"" + style + "\"" : "")
                    .append("><is><t xml:space=\"preserve\">").append(x(v)).append("</t></is></c>");
            return this;
        }

        Sheet num(double v, int style) {
            String r = ref();
            data.append("<c r=\"").append(r).append("\" s=\"").append(style).append("\"><v>").append(numText(v)).append("</v></c>");
            return this;
        }

        Sheet numOrEmpty(double v, int style) {
            if (Math.abs(v) < 0.005) { col++; return this; }
            return num(v, style);
        }

        Sheet date(String ymd) {
            long serial = excelDate(ymd);
            if (serial < 0) return str(ymd);
            String r = ref();
            data.append("<c r=\"").append(r).append("\" s=\"").append(S_DATE).append("\"><v>").append(serial).append("</v></c>");
            return this;
        }

        String xml(String cols, String filterRef, boolean freeze) {
            close();
            return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                    + "<sheetViews><sheetView workbookViewId=\"0\">"
                    + (freeze ? "<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>" : "")
                    + "</sheetView></sheetViews>"
                    + "<sheetFormatPr defaultRowHeight=\"15\"/>"
                    + cols
                    + "<sheetData>" + data + "</sheetData>"
                    + (filterRef != null ? "<autoFilter ref=\"" + filterRef + "\"/>" : "")
                    + "<pageMargins left=\"0.5\" right=\"0.5\" top=\"0.6\" bottom=\"0.6\" header=\"0.3\" footer=\"0.3\"/>"
                    + "<pageSetup paperSize=\"9\" orientation=\"" + (freeze ? "landscape" : "portrait") + "\" fitToHeight=\"0\"/>"
                    + "</worksheet>";
        }
    }

    // ---------- мелочи ----------

    static String colName(int i) {
        StringBuilder sb = new StringBuilder();
        i++;
        while (i > 0) { int m = (i - 1) % 26; sb.insert(0, (char) ('A' + m)); i = (i - 1) / 26; }
        return sb.toString();
    }

    /** Число дней от 30.12.1899 — так Excel хранит даты. */
    static long excelDate(String ymd) {
        try {
            int y = Integer.parseInt(ymd.substring(0, 4)), m = Integer.parseInt(ymd.substring(5, 7)), d = Integer.parseInt(ymd.substring(8, 10));
            if (m < 1 || m > 12 || d < 1 || d > 31) return -1;
            return days(y, m, d) - days(1899, 12, 30);
        } catch (Exception e) {
            return -1;
        }
    }

    /** Дни от 01.01.1970 (без java.time — он есть только с Android 8). */
    static long days(int y, int m, int d) {
        y -= m <= 2 ? 1 : 0;
        long era = (y >= 0 ? y : y - 399) / 400;
        long yoe = y - era * 400;
        long doy = (153L * (m + (m > 2 ? -3 : 9)) + 2) / 5 + d - 1;
        long doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097 + doe - 719468;
    }

    private static String numText(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "0";
        if (v == Math.rint(v) && Math.abs(v) < 1e15) return Long.toString((long) v);
        return java.math.BigDecimal.valueOf(v).setScale(4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private static String x(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                default:
                    if (c < 0x20 && c != '\t' && c != '\n' && c != '\r') break; // недопустимые в XML символы
                    sb.append(c);
            }
        }
        return sb.toString();
    }

    private static void put(ZipOutputStream z, String name, String content) throws Exception {
        z.putNextEntry(new ZipEntry(name));
        z.write(content.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }
}
