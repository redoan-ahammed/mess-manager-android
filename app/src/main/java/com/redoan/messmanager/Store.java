package com.redoan.messmanager;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Store {
    public JSONObject root;
    private final SharedPreferences prefs;
    public static final String[] MONTHS = {"জানুয়ারি","ফেব্রুয়ারি","মার্চ","এপ্রিল","মে","জুন","জুলাই","আগস্ট","সেপ্টেম্বর","অক্টোবর","নভেম্বর","ডিসেম্বর"};

    public Store(Context c) {
        prefs = c.getSharedPreferences("mess_data", Context.MODE_PRIVATE);
        String s = prefs.getString("json", null);
        if (s == null) { root = seed(); save(); }
        else { try { root = new JSONObject(s); } catch (Exception e) { root = seed(); } }
        ensure();
    }
    void ensure() {
        String[] arrs = {"members","bazaar","fixed","extra","deposits","notices","history","activity","shopping"};
        for (String a : arrs) if (!root.has(a)) try { root.put(a, new JSONArray()); } catch (Exception ignored) {}
        String[] objs = {"meals","electricity","settings"};
        for (String o : objs) if (!root.has(o)) try { root.put(o, new JSONObject()); } catch (Exception ignored) {}
        // v16 migration defaults (keeps v15 data intact)
        try { JSONObject set = root.optJSONObject("settings");
            if (!set.has("budget")) set.put("budget", 0);
            if (!set.has("fontScale")) set.put("fontScale", 1);
            if (!set.has("fontFamily")) set.put("fontFamily", 0);
            if (!set.has("mealTimes")) set.put("mealTimes", "সকাল ৭–৯ • দুপুর ১–২:৩০ • রাত ৯–১০:৩০");
        } catch (Exception ignored) {}
        migrateMashiurDec2026Meals49();
        migrateDec2026Deposits();
        migrateDidarDec2026Deposit3560();
    }
    // v21 one-time data correction: December 2026 মশিউর meals 50 -> 49.
    // Runs once only (flag in settings); if he later edits the value back
    // to 50 it is never re-applied. Other months/members/data untouched.
    void migrateMashiurDec2026Meals49() {
        try {
            JSONObject set = root.optJSONObject("settings");
            if (set == null) return;
            if (set.optBoolean("migratedMashiurDec2026Meals49", false)) return;
            set.put("migratedMashiurDec2026Meals49", true);
            JSONObject meals = root.optJSONObject("meals");
            if (meals != null) {
                java.util.List<JSONObject> directEntries = new java.util.ArrayList<>();
                double directTotal = 0;
                Iterator<String> dates = meals.keys();
                while (dates.hasNext()) {
                    String d = dates.next();
                    if (!d.startsWith("2026-12")) continue;
                    JSONObject day = meals.optJSONObject(d);
                    if (day == null) continue;
                    JSONObject e = day.optJSONObject("মশিউর");
                    if (e != null && e.has("direct")) {
                        directEntries.add(e);
                        directTotal += e.optDouble("direct", 0);
                    }
                }
                if (!directEntries.isEmpty() && Math.abs(directTotal - 50.0) < 0.0001) {
                    // Deduct the 1-meal correction from the largest direct entry
                    // (the seed has a single entry of 50, which becomes 49).
                    JSONObject target = directEntries.get(0);
                    for (JSONObject e : directEntries)
                        if (e.optDouble("direct", 0) > target.optDouble("direct", 0)) target = e;
                    target.put("direct", target.optDouble("direct", 0) - 1.0);
                }
            }
            save();
        } catch (Exception ignored) {}
    }

    // v22 one-time: December 2026 deposits dictated by Redoan.
    // Only when December 2026 has NO deposits yet; flag-guarded so it never
    // re-applies/duplicates. If deposits already exist, skip entirely.
    static final String[][] DEC2026_DEPOSITS = {
        {"তুষার","4000"},{"রবিউল","5000"},{"মশিউর","3500"},{"ফয়সাল","3000"},
        {"নাজমুল","4000"},{"মুয়াজ","3665"},{"মেহেদী","3500"},{"আমান","4100"},
        {"রেদোয়ান","3500"},{"দিদার","3560"},{"জাহিদ","3500"},{"আলিম","3500"}};
    static JSONArray dec2026DepositsArray() throws Exception {
        JSONArray dep = new JSONArray();
        for (String[] d : DEC2026_DEPOSITS)
            dep.put(new JSONObject().put("member", d[0])
                .put("amount", Double.parseDouble(d[1]))
                .put("date", "2026-12-01").put("note", "জমা"));
        return dep;
    }
    void migrateDec2026Deposits() {
        try {
            JSONObject set = root.optJSONObject("settings");
            if (set == null) return;
            if (set.optBoolean("migratedDec2026Deposits", false)) return;
            set.put("migratedDec2026Deposits", true);
            JSONArray dep = root.optJSONArray("deposits");
            if (dep == null) { dep = new JSONArray(); root.put("deposits", dep); }
            boolean hasDec = false;
            for (int i = 0; i < dep.length(); i++) {
                JSONObject o = dep.optJSONObject(i);
                if (o != null && o.optString("date").startsWith("2026-12")) { hasDec = true; break; }
            }
            if (!hasDec) {
                JSONArray add = dec2026DepositsArray();
                for (int i = 0; i < add.length(); i++) dep.put(add.get(i));
            }
            save();
        } catch (Exception ignored) {}
    }

    // v23 one-time correction: December 2026 দিদার deposit 3500 -> 3560.
    // Only the v22-migrated entry (দিদার, 2026-12-01, note জমা, exactly 3500)
    // is updated, once, flag-guarded. Installs that had no deposits get the
    // corrected 3560 directly from migrateDec2026Deposits() above, so this
    // finds nothing to change. Other data untouched; never duplicates.
    void migrateDidarDec2026Deposit3560() {
        try {
            JSONObject set = root.optJSONObject("settings");
            if (set == null) return;
            if (set.optBoolean("migratedDidarDec2026Deposit3560", false)) return;
            set.put("migratedDidarDec2026Deposit3560", true);
            JSONArray dep = root.optJSONArray("deposits");
            if (dep != null) {
                for (int i = 0; i < dep.length(); i++) {
                    JSONObject o = dep.optJSONObject(i);
                    if (o != null && "দিদার".equals(o.optString("member"))
                            && "2026-12-01".equals(o.optString("date"))
                            && "জমা".equals(o.optString("note"))
                            && Math.abs(o.optDouble("amount", 0) - 3500.0) < 0.0001) {
                        o.put("amount", 3560.0);
                        break;
                    }
                }
            }
            save();
        } catch (Exception ignored) {}
    }
    public void save() { prefs.edit().putString("json", root.toString()).apply(); }
    public void resetAll() { root = seed(); save(); }
    public void replace(String json) throws Exception { root = new JSONObject(json); ensure(); save(); }

    JSONObject seed() {
        JSONObject r = new JSONObject();
        try {
            String[] names = {"তুষার","ফয়সাল","রেদোয়ান","জাহিদ","মুয়াজ","মেহেদী","আমান","নাজমুল","মশিউর","দিদার","রবিউল","আলিম"};
            double[] meals = {35,36,42,36.5,35,55,43.5,57,49,45.5,52,40};
            JSONArray mem = new JSONArray(); for (String n : names) mem.put(n); r.put("members", mem);
            JSONObject day = new JSONObject();
            for (int i = 0; i < names.length; i++) day.put(names[i], new JSONObject().put("direct", meals[i]));
            r.put("meals", new JSONObject().put("2026-12-01", day));
            r.put("bazaar", new JSONArray().put(new JSONObject().put("desc","মোট বাজার খরচ").put("amount",41660).put("date","2026-12-01").put("receipt","MKT-901531")));
            r.put("fixed", new JSONArray().put(new JSONObject().put("type","অন্যান্য").put("month","2026-12").put("amount",23250).put("note","ফিক্সড খরচ")));
            JSONArray ex = new JSONArray();
            for (String n : new String[]{"তুষার","রবিউল","মশিউর"})
                ex.put(new JSONObject().put("member",n).put("desc","এক্সট্রা খরচ").put("month","2026-12").put("amount",167));
            r.put("extra", ex);
            r.put("deposits", dec2026DepositsArray()); r.put("notices", new JSONArray());
            r.put("history", new JSONArray()); r.put("electricity", new JSONObject());
            r.put("settings", new JSONObject().put("messName","").put("manager","Developer Redoan").put("phone","")
                .put("dark",false).put("theme",0).put("pdfColor",0).put("password","")
                .put("migratedMashiurDec2026Meals49",true)
                .put("migratedDec2026Deposits",true)
                .put("migratedDidarDec2026Deposit3560",true));
            r.put("activity", new JSONArray().put(new JSONObject().put("time",now()).put("text","ডিসেম্বর 2026 হিসাব সেটআপ করা হয়েছে")));
        } catch (Exception ignored) {}
        return r;
    }
    public static String now() { return new SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US).format(new Date()); }
    public static String today() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }
    public void log(String text) {
        try { JSONArray a = root.getJSONArray("activity");
            a.put(0, new JSONObject().put("time", now()).put("text", text));
            while (a.length() > 100) a.remove(a.length() - 1);
        } catch (Exception ignored) {}
        save();
    }
    public List<String> members() {
        List<String> out = new ArrayList<>();
        JSONArray a = root.optJSONArray("members");
        if (a != null) for (int i = 0; i < a.length(); i++) out.add(a.optString(i));
        return out;
    }
    public JSONObject settings() { return root.optJSONObject("settings"); }
    public String setting(String k, String def) { JSONObject s = settings(); return s == null ? def : s.optString(k, def); }
    public void putSetting(String k, Object v) { try { settings().put(k, v); } catch (Exception ignored) {} save(); }

    public static String mk(int y, int m) { return String.format(Locale.US, "%04d-%02d", y, m); }

    // ---- calculations for a month key yyyy-MM ----
    public Map<String, Double> memberMeals(String month) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (String n : members()) out.put(n, 0.0);
        JSONObject meals = root.optJSONObject("meals"); if (meals == null) return out;
        Iterator<String> dates = meals.keys();
        while (dates.hasNext()) {
            String d = dates.next(); if (!d.startsWith(month)) continue;
            JSONObject day = meals.optJSONObject(d); if (day == null) continue;
            Iterator<String> ms = day.keys();
            while (ms.hasNext()) {
                String name = ms.next(); JSONObject e = day.optJSONObject(name); if (e == null) continue;
                double v;
                if (e.has("direct")) v = e.optDouble("direct", 0);
                else v = slot(e.optInt("b",0)) * 0.5 + slot(e.optInt("l",0)) * 1.0 + slot(e.optInt("d",0)) * 0.5;
                out.put(name, (out.containsKey(name) ? out.get(name) : 0) + v);
            }
        }
        return out;
    }
    static double slot(int s) { return s == 1 ? 1 : s == 2 ? 2 : 0; }
    public double totalMeals(String month) { double t = 0; for (double v : memberMeals(month).values()) t += v; return t; }
    public double sumMonth(String arr, String month, String dateField) {
        double t = 0; JSONArray a = root.optJSONArray(arr); if (a == null) return 0;
        for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i);
            if (o != null && o.optString(dateField).startsWith(month)) t += o.optDouble("amount", 0); }
        return t;
    }
    public double bazaarTotal(String m) { return sumMonth("bazaar", m, "date"); }
    public double fixedTotal(String m) { return sumMonth("fixed", m, "month"); }
    public double depositsTotal(String m) { return sumMonth("deposits", m, "date"); }
    public Map<String, Double> perMember(String arr, String month, String dateField) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (String n : members()) out.put(n, 0.0);
        JSONArray a = root.optJSONArray(arr); if (a == null) return out;
        for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o == null) continue;
            if (!o.optString(dateField).startsWith(month)) continue;
            String n = o.optString("member");
            out.put(n, (out.containsKey(n) ? out.get(n) : 0) + o.optDouble("amount", 0)); }
        return out;
    }
    public JSONObject electricity(String month) {
        JSONObject e = root.optJSONObject("electricity");
        return e == null ? null : e.optJSONObject(month);
    }
    public Map<String, Double> electricityShares(String month) {
        Map<String, Double> out = new LinkedHashMap<>();
        for (String n : members()) out.put(n, 0.0);
        JSONObject e = electricity(month); if (e == null) return out;
        double bill = e.optDouble("bill", 0);
        if (e.optBoolean("equal", true)) {
            double each = members().isEmpty() ? 0 : bill / members().size();
            for (String n : members()) out.put(n, each);
        } else {
            JSONObject dev = e.optJSONObject("devices"); double totalW = 0;
            Map<String, Double> w = new HashMap<>();
            for (String n : members()) {
                JSONObject d = dev == null ? null : dev.optJSONObject(n);
                double weight = d == null ? 0 : d.optInt("fan")*3 + d.optInt("light") + d.optInt("laptop")*2 + d.optInt("other");
                w.put(n, weight); totalW += weight;
            }
            for (String n : members()) out.put(n, totalW == 0 ? 0 : bill * w.get(n) / totalW);
        }
        return out;
    }
    public static class Row { public String name; public double meals, mealBill, fixed, extra, elec, total, deposit, balance; }
    public List<Row> report(String month) {
        Map<String, Double> mm = memberMeals(month), ex = perMember("extra", month, "month"),
            dep = perMember("deposits", month, "date"), el = electricityShares(month);
        double tm = 0; for (double v : mm.values()) tm += v;
        double rate = tm == 0 ? 0 : bazaarTotal(month) / tm;
        double fshare = members().isEmpty() ? 0 : fixedTotal(month) / members().size();
        List<Row> rows = new ArrayList<>();
        for (String n : members()) {
            Row r = new Row(); r.name = n; r.meals = mm.containsKey(n) ? mm.get(n) : 0;
            r.mealBill = r.meals * rate; r.fixed = fshare;
            r.extra = ex.containsKey(n) ? ex.get(n) : 0;
            r.elec = el.containsKey(n) ? el.get(n) : 0;
            r.total = r.mealBill + r.fixed + r.extra + r.elec;
            r.deposit = dep.containsKey(n) ? dep.get(n) : 0;
            r.balance = r.deposit - r.total;
            rows.add(r);
        }
        return rows;
    }
    public double mealRate(String month) { double tm = totalMeals(month); return tm == 0 ? 0 : bazaarTotal(month) / tm; }
    public void deleteMonth(String month) {
        try {
            JSONObject meals = root.optJSONObject("meals");
            if (meals != null) { List<String> del = new ArrayList<>();
                Iterator<String> it = meals.keys(); while (it.hasNext()) { String d = it.next(); if (d.startsWith(month)) del.add(d); }
                for (String d : del) meals.remove(d); }
            for (String[] spec : new String[][]{{"bazaar","date"},{"fixed","month"},{"extra","month"},{"deposits","date"}}) {
                JSONArray a = root.optJSONArray(spec[0]); JSONArray keep = new JSONArray();
                if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i);
                    if (o != null && !o.optString(spec[1]).startsWith(month)) keep.put(o); }
                root.put(spec[0], keep);
            }
            JSONObject e = root.optJSONObject("electricity"); if (e != null) e.remove(month);
        } catch (Exception ignored) {}
        save();
    }
}
