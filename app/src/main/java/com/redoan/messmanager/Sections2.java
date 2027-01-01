package com.redoan.messmanager;

import android.content.Intent;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class Sections2 {
    static void render(MainActivity a) {
        switch (a.section) {
            case "fixed": fixed(a); break;
            case "deposits": deposits(a); break;
            case "report": report(a); break;
            case "history": history(a); break;
            case "notice": notice(a); break;
            case "export": export(a); break;
            case "electricity": electricity(a); break;
            case "settings": settings(a); break;
            case "shopping": Advanced.shopping(a); break;
            case "about": Advanced.about(a); break;
            default: a.dashboard(); break;
        }
    }
    static LinearLayout listRow(MainActivity a, int icon, int color, String title, String sub, String right, Runnable del) {
        LinearLayout row = Ui.row(a); Ui.margins(row, a, 0, 6, 0, 6);
        LinearLayout badge = Ui.col(a); badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(a.alpha(color, 35), 12, a));
        badge.setLayoutParams(Ui.lp(Ui.dp(a,40), Ui.dp(a,40)));
        badge.addView(Ui.icon(a, icon, color, 22)); row.addView(badge);
        LinearLayout mid = Ui.col(a); mid.setLayoutParams(Ui.weight()); Ui.margins(mid, a, 10, 0, 0, 0);
        mid.addView(Ui.text(a, title, 15, a.fg(), true));
        if (sub != null && !sub.isEmpty()) mid.addView(Ui.text(a, sub, 11, a.muted(), false));
        row.addView(mid);
        if (right != null) row.addView(Ui.text(a, right, 15, a.fg(), true));
        if (del != null) row.addView(a.smallIconBtn(R.drawable.ic_delete, 0xFFC62828,
            v -> a.confirm("মুছবেন?", "এই এন্ট্রি মুছে যাবে", del)));
        return row;
    }

    static void fixed(MainActivity a) {
        String m = a.month();
        LinearLayout r = Ui.row(a);
        LinearLayout c1 = a.statCard("মোট ফিক্সড", Ui.taka(a.st.fixedTotal(m)), R.drawable.ic_receipt, 0xFF1565C0);
        double share = a.st.members().isEmpty() ? 0 : a.st.fixedTotal(m) / a.st.members().size();
        LinearLayout c2 = a.statCard("মাথাপিছু", Ui.taka(share), R.drawable.ic_people, a.primary());
        Ui.margins(c1, a, 0, 6, 6, 6); Ui.margins(c2, a, 6, 6, 0, 6);
        r.addView(c1); r.addView(c2); a.content.addView(r);
        LinearLayout c = a.cardView();
        c.addView(Ui.text(a, "নতুন ফিক্সড বিল", 16, a.fg(), true));
        String[] types = {"বাড়ি ভাড়া","ইন্টারনেট","খালা","ময়লা","গ্যাস","অন্যান্য"};
        c.addView(a.label("ধরন")); PickerView type = a.picker("ধরন", Arrays.asList(types), 5); c.addView(type);
        c.addView(a.label("টাকা")); EditText amt = a.input("টাকার পরিমাণ", "", true); c.addView(amt);
        c.addView(a.label("নোট")); EditText note = a.input("নোট (ঐচ্ছিক)", "", false); c.addView(note);
        TextView fixedPreview = Ui.text(a, "", 13, a.primary(), true);
        Ui.margins(fixedPreview, a, 0, 6, 0, 0); c.addView(fixedPreview);
        Runnable updFixed = () -> { double v2 = a.parse(amt);
            int n = Math.max(1, a.st.members().size());
            fixedPreview.setText(v2 > 0
                ? "যোগ হলে মোট ফিক্সড: " + Ui.taka(a.st.fixedTotal(m) + v2)
                    + "  •  মাথাপিছু: " + Ui.taka((a.st.fixedTotal(m) + v2) / n)
                : "টাকা লিখলেই মাথাপিছু লাইভ দেখাবে"); };
        a.onText(amt, updFixed); updFixed.run();
        c.addView(a.btn("ফিক্সড বিল সেভ করুন", v -> {
            double v2 = a.parse(amt); if (v2 <= 0) { a.toast("টাকা ঠিকমতো দিন"); return; }
            try { a.st.root.optJSONArray("fixed").put(new JSONObject().put("type", types[type.getSelectedItemPosition()])
                .put("month", m).put("amount", v2).put("note", note.getText().toString().trim())); } catch (Exception ignored) {}
            a.st.log("ফিক্সড বিল যোগ: " + types[type.getSelectedItemPosition()] + " " + Ui.taka(v2));
            a.toast("ফিক্সড বিল সেভ হয়েছে"); a.render();
        }));
        a.content.addView(c);
        // extra
        LinearLayout ec = a.cardView();
        ec.addView(Ui.text(a, "এক্সট্রা বিল (নির্দিষ্ট সদস্যের জন্য)", 16, a.fg(), true));
        ec.addView(a.label("সদস্য")); PickerView mem = a.picker("সদস্য বেছে নিন", a.st.members(), 0); ec.addView(mem);
        ec.addView(a.label("বিবরণ")); EditText edesc = a.input("এক্সট্রা খরচ", "এক্সট্রা খরচ", false); ec.addView(edesc);
        ec.addView(a.label("টাকা")); EditText eamt = a.input("টাকার পরিমাণ", "", true); ec.addView(eamt);
        TextView extraPreview = Ui.text(a, "", 13, a.primary(), true);
        Ui.margins(extraPreview, a, 0, 6, 0, 0); ec.addView(extraPreview);
        Runnable updExtra = () -> { double v2 = a.parse(eamt);
            if (a.st.members().isEmpty()) { extraPreview.setText("আগে সদস্য যোগ করুন"); return; }
            String name = a.st.members().get(Math.min(mem.getSelectedItemPosition(), a.st.members().size()-1));
            double cur = a.st.perMember("extra", m, "month").containsKey(name)
                ? a.st.perMember("extra", m, "month").get(name) : 0;
            extraPreview.setText(v2 > 0
                ? name + "-এর এক্সট্রা হবে: " + Ui.taka(cur + v2) + " (এখন " + Ui.taka(cur) + ")"
                : "টাকা লিখলেই সদস্যের এক্সট্রা লাইভ দেখাবে"); };
        a.onText(eamt, updExtra); mem.setOnPickListener(i -> updExtra.run()); updExtra.run();
        ec.addView(a.btn("এক্সট্রা বিল সেভ করুন", v -> {
            double v2 = a.parse(eamt); if (v2 <= 0 || a.st.members().isEmpty()) { a.toast("টাকা ঠিকমতো দিন"); return; }
            String name = a.st.members().get(mem.getSelectedItemPosition());
            try { a.st.root.optJSONArray("extra").put(new JSONObject().put("member", name)
                .put("desc", edesc.getText().toString().trim()).put("month", m).put("amount", v2)); } catch (Exception ignored) {}
            a.st.log(name + " এক্সট্রা বিল " + Ui.taka(v2)); a.toast("এক্সট্রা বিল সেভ হয়েছে"); a.render();
        }));
        a.content.addView(ec);
        a.content.addView(a.h("ফিক্সড বিলের তালিকা"));
        LinearLayout list = a.cardView(); boolean any = false;
        JSONArray arr = a.st.root.optJSONArray("fixed");
        if (arr != null) for (int i = arr.length()-1; i >= 0; i--) { JSONObject o = arr.optJSONObject(i);
            if (o == null || !o.optString("month").equals(m)) continue; any = true; final int idx = i;
            list.addView(listRow(a, R.drawable.ic_receipt, 0xFF1565C0, o.optString("type"),
                Exporter.monthLabel(m) + (o.optString("note").isEmpty() ? "" : " • " + o.optString("note")),
                Ui.taka(o.optDouble("amount")), () -> { arr.remove(idx); a.st.log("ফিক্সড বিল মোছা হয়েছে"); a.render(); }));
        }
        if (!any) a.emptyNote(list, "কোনো ফিক্সড বিল নেই");
        a.content.addView(list);
        a.content.addView(a.h("এক্সট্রা বিলের তালিকা"));
        LinearLayout elist = a.cardView(); boolean eany = false;
        JSONArray earr = a.st.root.optJSONArray("extra");
        if (earr != null) for (int i = earr.length()-1; i >= 0; i--) { JSONObject o = earr.optJSONObject(i);
            if (o == null || !o.optString("month").equals(m)) continue; eany = true; final int idx = i;
            elist.addView(listRow(a, R.drawable.ic_people, 0xFF6A1B9A, o.optString("member"),
                o.optString("desc"), Ui.taka(o.optDouble("amount")),
                () -> { earr.remove(idx); a.st.log("এক্সট্রা বিল মোছা হয়েছে"); a.render(); }));
        }
        if (!eany) a.emptyNote(elist, "কোনো এক্সট্রা বিল নেই");
        a.content.addView(elist);
    }

    static void deposits(MainActivity a) {
        String m = a.month();
        double total = a.st.depositsTotal(m);
        LinearLayout r = Ui.row(a);
        LinearLayout c1 = a.statCard("মোট জমা", Ui.taka(total), R.drawable.ic_wallet, 0xFF1565C0);
        LinearLayout c2 = a.statCard("গড় জমা", Ui.taka(a.st.members().isEmpty() ? 0 : total / a.st.members().size()), R.drawable.ic_people, a.primary());
        Ui.margins(c1, a, 0, 6, 6, 6); Ui.margins(c2, a, 6, 6, 0, 6);
        r.addView(c1); r.addView(c2); a.content.addView(r);
        LinearLayout c = a.cardView();
        c.addView(Ui.text(a, "জমা যোগ করুন", 16, a.fg(), true));
        c.addView(a.label("সদস্য")); PickerView mem = a.picker("সদস্য বেছে নিন", a.st.members(), 0); c.addView(mem);
        c.addView(a.label("টাকা")); EditText amt = a.input("টাকার পরিমাণ", "", true); c.addView(amt);
        c.addView(a.label("তারিখ"));
        EditText date = a.input("2026-12-01", Store.today().startsWith(m) ? Store.today() : a.dateStr(1), false);
        c.addView(a.dateField(date));
        c.addView(a.label("নোট")); EditText note = a.input("নোট (ঐচ্ছিক)", "", false); c.addView(note);
        TextView depPreview = Ui.text(a, "", 13, a.primary(), true);
        Ui.margins(depPreview, a, 0, 6, 0, 0); c.addView(depPreview);
        Runnable updDep = () -> { double v2 = a.parse(amt);
            if (a.st.members().isEmpty()) { depPreview.setText("আগে সদস্য যোগ করুন"); return; }
            String name = a.st.members().get(Math.min(mem.getSelectedItemPosition(), a.st.members().size()-1));
            String d2 = date.getText().toString().trim();
            String mk = d2.length() >= 7 ? d2.substring(0,7) : m;
            double cur = a.st.perMember("deposits", mk, "date").containsKey(name)
                ? a.st.perMember("deposits", mk, "date").get(name) : 0;
            depPreview.setText(v2 > 0
                ? name + "-এর জমা হবে: " + Ui.taka(cur + v2)
                    + "  •  " + Exporter.monthLabel(mk) + " মোট জমা: " + Ui.taka(a.st.depositsTotal(mk) + v2)
                : "টাকা লিখলেই জমার হিসাব লাইভ দেখাবে"); };
        a.onText(amt, updDep); a.onText(date, updDep);
        mem.setOnPickListener(i -> updDep.run()); updDep.run();
        c.addView(a.btn("জমা সেভ করুন", v -> {
            double v2 = a.parse(amt); String d = date.getText().toString().trim();
            if (v2 <= 0 || d.length() != 10 || a.st.members().isEmpty()) { a.toast("টাকা ও তারিখ ঠিকমতো দিন"); return; }
            String name = a.st.members().get(mem.getSelectedItemPosition());
            try { a.st.root.optJSONArray("deposits").put(new JSONObject().put("member", name)
                .put("amount", v2).put("date", d).put("note", note.getText().toString().trim())); } catch (Exception ignored) {}
            a.switchToDateMonth(d);
            a.st.log(name + " জমা " + Ui.taka(v2)); a.toast("জমা সেভ হয়েছে ✓ " + name + " " + Ui.taka(v2) + " (" + Store.MONTHS[a.selMonth-1] + ")"); a.render();
        }));
        a.content.addView(c);
        a.content.addView(a.h("সদস্য অনুযায়ী জমা"));
        LinearLayout pc = a.cardView();
        Map<String,Double> per = a.st.perMember("deposits", m, "date");
        double max = 0; for (double v : per.values()) max = Math.max(max, v);
        for (String name : a.st.members()) {
            double v = per.containsKey(name) ? per.get(name) : 0;
            LinearLayout row = Ui.row(a); Ui.margins(row, a, 0, 5, 0, 2);
            TextView nt = Ui.text(a, name, 14, a.fg(), false); nt.setLayoutParams(Ui.weight()); row.addView(nt);
            row.addView(Ui.text(a, Ui.taka(v), 14, a.fg(), true)); pc.addView(row);
            ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(100); pb.setProgress(max == 0 ? 0 : (int)(100 * v / max));
            pb.getProgressDrawable().setColorFilter(a.primary(), PorterDuff.Mode.SRC_IN);
            pc.addView(pb);
        }
        a.content.addView(pc);
        a.content.addView(a.h("জমার ইতিহাস"));
        LinearLayout list = a.cardView(); boolean any = false;
        JSONArray arr = a.st.root.optJSONArray("deposits");
        if (arr != null) for (int i = arr.length()-1; i >= 0; i--) { JSONObject o = arr.optJSONObject(i);
            if (o == null || !o.optString("date").startsWith(m)) continue; any = true; final int idx = i;
            list.addView(listRow(a, R.drawable.ic_wallet, 0xFF1565C0, o.optString("member"),
                o.optString("date") + (o.optString("note").isEmpty() ? "" : " • " + o.optString("note")),
                Ui.taka(o.optDouble("amount")), () -> { arr.remove(idx); a.st.log("জমা এন্ট্রি মোছা হয়েছে"); a.render(); }));
        }
        if (!any) a.emptyNote(list, "কোনো জমা নেই");
        a.content.addView(list);
    }

    static void report(MainActivity a) {
        String m = a.month();
        LinearLayout r = Ui.row(a);
        LinearLayout c1 = a.statCard("বাজার", Ui.taka(a.st.bazaarTotal(m)), R.drawable.ic_cart, 0xFFEF6C00);
        LinearLayout c2 = a.statCard("মিল রেট", "৳" + String.format(Locale.US,"%.2f",a.st.mealRate(m)), R.drawable.ic_chart, 0xFF6A1B9A);
        Ui.margins(c1, a, 0, 6, 6, 6); Ui.margins(c2, a, 6, 6, 0, 6);
        r.addView(c1); r.addView(c2); a.content.addView(r);
        a.content.addView(a.h("সদস্যদের বিস্তারিত হিসাব"));
        LinearLayout table = a.cardView();
        HorizontalScrollView hsv = new HorizontalScrollView(a);
        TableLayout tl = new TableLayout(a); tl.setStretchAllColumns(false);
        String[] heads = {"সদস্য","মিল","মিল বিল","ফিক্সড","এক্সট্রা","বিদ্যুৎ","মোট বিল","জমা","ব্যালেন্স"};
        tl.addView(tableRow(a, heads, true));
        double tBill = 0, tDep = 0, tMeals = 0;
        for (Store.Row row : a.st.report(m)) {
            tl.addView(tableRow(a, new String[]{row.name, Ui.num(row.meals), Ui.taka(row.mealBill), Ui.taka(row.fixed),
                Ui.taka(row.extra), Ui.taka(row.elec), Ui.taka(row.total), Ui.taka(row.deposit), Ui.taka(row.balance)}, false));
            tBill += row.total; tDep += row.deposit; tMeals += row.meals;
        }
        tl.addView(tableRow(a, new String[]{"মোট", Ui.num(tMeals), "", Ui.taka(a.st.fixedTotal(m)), "", "",
            Ui.taka(tBill), Ui.taka(tDep), Ui.taka(tDep - tBill)}, true));
        hsv.addView(tl); table.addView(hsv); a.content.addView(table);
        String preparedBy = a.st.setting("manager", "Developer Redoan");
        LinearLayout actions = a.cardView();
        actions.addView(Ui.text(a, "রিপোর্ট পাঠান / সেভ করুন", 16, a.fg(), true));
        actions.addView(a.btn("PDF রিপোর্ট (Downloads)", v -> a.openPdfPreview(m, preparedBy)));
        actions.addView(a.btnOutline("WhatsApp / শেয়ার", v -> Exporter.share(a, Exporter.reportText(a.st, m, preparedBy))));
        LinearLayout two = Ui.row(a);
        Button csv = a.btnOutline("Excel (CSV)", v -> Exporter.saveText(a, "mess-report-" + m + ".csv", "text/csv", Exporter.csv(a.st, m)));
        csv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(csv, a, 0, 8, 6, 4);
        Button png = a.btnOutline("ছবি (PNG)", v -> Exporter.png(a, a.st, m, preparedBy));
        png.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(png, a, 6, 8, 0, 4);
        two.addView(csv); two.addView(png); actions.addView(two);
        actions.addView(a.btnDanger("হিসাব ক্লোজ করুন (ইতিহাসে যাবে)", v -> a.confirm("মাস ক্লোজ করবেন?",
            Exporter.monthLabel(m) + " এর হিসাব ইতিহাসে সংরক্ষিত হবে", () -> {
                try { a.st.root.optJSONArray("history").put(new JSONObject().put("month", m)
                    .put("text", Exporter.reportText(a.st, m, preparedBy)).put("closedAt", Store.now())); } catch (Exception ignored) {}
                a.st.log(Exporter.monthLabel(m) + " হিসাব ক্লোজ করা হয়েছে");
                a.toast("মাস ক্লোজ হয়েছে"); a.go("history");
            })));
        a.content.addView(actions);
        // next month notice
        a.content.addView(a.h("পরের মাসের নোটিশ"));
        LinearLayout nc = a.cardView();
        nc.addView(a.label("পরের মাসের ম্যানেজার")); EditText mgr = a.input("ম্যানেজারের নাম", preparedBy, false); nc.addView(mgr);
        nc.addView(a.label("মাথাপিছু জমা (টাকা)")); EditText per = a.input("যেমন: 4000", "", true); nc.addView(per);
        nc.addView(a.label("শেষ তারিখ")); EditText last = a.input("যেমন: ৫ তারিখ", "", false); nc.addView(last);
        nc.addView(a.label("অতিরিক্ত বার্তা")); EditText extra = a.input("বার্তা (ঐচ্ছিক)", "", false); nc.addView(extra);
        TextView out = Ui.text(a, "", 14, a.fg(), false); Ui.margins(out, a, 0, 8, 0, 4);
        Runnable genNotice = () -> {
            int nm = a.selMonth == 12 ? 1 : a.selMonth + 1;
            out.setText("আসসালামু আলাইকুম। " + Store.MONTHS[nm-1] + " মাসের মেস ম্যানেজার: " + mgr.getText()
                + "। সবাইকে মাথাপিছু " + Ui.taka(a.parse(per)) + " জমা দেওয়ার অনুরোধ করা হলো"
                + (last.getText().toString().trim().isEmpty() ? "।" : ", শেষ তারিখ: " + last.getText() + "।")
                + (extra.getText().toString().trim().isEmpty() ? "" : "\n" + extra.getText())
                + "\n— Developer Redoan");
        };
        a.onText(mgr, genNotice); a.onText(per, genNotice);
        a.onText(last, genNotice); a.onText(extra, genNotice); genNotice.run();
        nc.addView(a.btn("নোটিশ তৈরি করুন", v -> genNotice.run()));
        nc.addView(out);
        nc.addView(a.btnOutline("নোটিশ শেয়ার করুন", v -> {
            if (out.getText().toString().isEmpty()) { a.toast("আগে নোটিশ তৈরি করুন"); return; }
            Exporter.share(a, out.getText().toString());
        }));
        a.content.addView(nc);
    }
    static TableRow tableRow(MainActivity a, String[] vals, boolean head) {
        TableRow tr = new TableRow(a);
        for (String v : vals) {
            TextView t = Ui.text(a, v, 13, head ? Color.WHITE : a.fg(), head);
            t.setPadding(Ui.dp(a,10), Ui.dp(a,8), Ui.dp(a,10), Ui.dp(a,8));
            if (head) t.setBackgroundColor(a.primary());
            tr.addView(t);
        }
        return tr;
    }

    static void history(MainActivity a) {
        a.content.addView(a.h("ক্লোজ করা মাসের হিসাব"));
        JSONArray arr = a.st.root.optJSONArray("history");
        if (arr == null || arr.length() == 0) {
            LinearLayout c = a.cardView(); a.emptyNote(c, "কোনো ইতিহাস নেই — মাস ক্লোজ করলে এখানে দেখাবে");
            a.content.addView(c); return;
        }
        for (int i = arr.length()-1; i >= 0; i--) { JSONObject o = arr.optJSONObject(i); if (o == null) continue;
            LinearLayout c = a.cardView();
            LinearLayout row = Ui.row(a);
            LinearLayout mid = Ui.col(a); mid.setLayoutParams(Ui.weight());
            mid.addView(Ui.text(a, Exporter.monthLabel(o.optString("month")), 16, a.fg(), true));
            mid.addView(Ui.text(a, "ক্লোজ: " + o.optString("closedAt"), 11, a.muted(), false));
            row.addView(mid);
            row.addView(a.smallIconBtn(R.drawable.ic_history, a.primary(), v -> {
                try { String mk = o.optString("month");
                    a.selYear = Integer.parseInt(mk.substring(0,4));
                    a.selMonth = Integer.parseInt(mk.substring(5,7)); a.saveSel();
                    a.toast(Exporter.monthLabel(mk) + " খোলা হয়েছে"); a.go("report");
                } catch (Exception ignored) {}
            }));
            row.addView(a.smallIconBtn(R.drawable.ic_share, a.primary(), v -> Exporter.share(a, o.optString("text"))));
            final int idx = i;
            row.addView(a.smallIconBtn(R.drawable.ic_delete, 0xFFC62828, v -> a.confirm("মুছবেন?", "এই ইতিহাস মুছে যাবে", () -> {
                arr.remove(idx); a.st.log("ইতিহাস মোছা হয়েছে"); a.render(); })));
            c.addView(row);
            TextView t = Ui.text(a, o.optString("text"), 12, a.muted(), false); Ui.margins(t, a, 0, 8, 0, 0);
            c.addView(t); a.content.addView(c);
        }
    }

    static void notice(MainActivity a) {
        LinearLayout c = a.cardView();
        c.addView(Ui.text(a, "নোটিশ প্রকাশ করুন", 16, a.fg(), true));
        String[] types = {"সাধারণ","জরুরি","টাকা সংক্রান্ত","মিল সংক্রান্ত","আনন্দের"};
        c.addView(a.label("শিরোনাম")); EditText title = a.input("নোটিশের শিরোনাম", "", false); c.addView(title);
        c.addView(a.label("বার্তা")); EditText msg = a.input("নোটিশের বার্তা", "", false); msg.setMinLines(3); c.addView(msg);
        c.addView(a.label("ধরন")); PickerView type = a.picker("ধরন", Arrays.asList(types), 0); c.addView(type);
        c.addView(a.btn("নোটিশ প্রকাশ করুন", v -> {
            if (title.getText().toString().trim().isEmpty()) { a.toast("শিরোনাম দিন"); return; }
            try { JSONArray arr = a.st.root.optJSONArray("notices");
                JSONObject o = new JSONObject().put("title", title.getText().toString().trim())
                    .put("message", msg.getText().toString().trim()).put("type", types[type.getSelectedItemPosition()])
                    .put("date", Store.today());
                JSONArray keep = new JSONArray(); keep.put(o);
                for (int i = 0; i < arr.length(); i++) keep.put(arr.opt(i));
                a.st.root.put("notices", keep);
            } catch (Exception ignored) {}
            a.st.log("নোটিশ প্রকাশ: " + title.getText()); a.toast("নোটিশ প্রকাশ হয়েছে"); a.render();
        }));
        a.content.addView(c);
        a.content.addView(a.h("নোটিশ বোর্ড"));
        JSONArray arr = a.st.root.optJSONArray("notices");
        if (arr == null || arr.length() == 0) {
            LinearLayout e = a.cardView(); a.emptyNote(e, "কোনো নোটিশ নেই"); a.content.addView(e); return;
        }
        for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.optJSONObject(i); if (o == null) continue;
            LinearLayout nc = a.cardView();
            LinearLayout row = Ui.row(a);
            row.addView(Ui.icon(a, R.drawable.ic_campaign, 0xFFAD1457, 24));
            LinearLayout mid = Ui.col(a); mid.setLayoutParams(Ui.weight()); Ui.margins(mid, a, 10, 0, 0, 0);
            mid.addView(Ui.text(a, o.optString("title"), 16, a.fg(), true));
            mid.addView(Ui.text(a, o.optString("type") + " • " + o.optString("date"), 11, a.muted(), false));
            row.addView(mid);
            row.addView(a.smallIconBtn(R.drawable.ic_share, a.primary(),
                v -> Exporter.share(a, o.optString("title") + "\n" + o.optString("message") + "\n— Developer Redoan")));
            final int idx = i;
            row.addView(a.smallIconBtn(R.drawable.ic_delete, 0xFFC62828, v -> a.confirm("মুছবেন?", "নোটিশ মুছে যাবে", () -> {
                arr.remove(idx); a.st.log("নোটিশ মোছা হয়েছে"); a.render(); })));
            nc.addView(row);
            TextView t = Ui.text(a, o.optString("message"), 14, a.muted(), false); Ui.margins(t, a, 0, 8, 0, 0);
            nc.addView(t); a.content.addView(nc);
        }
    }

    static void export(MainActivity a) {
        String m = a.month();
        LinearLayout stats = a.cardView();
        stats.addView(Ui.text(a, "ডেটা পরিসংখ্যান (" + Exporter.monthLabel(m) + ")", 16, a.fg(), true));
        int mealEntries = 0; org.json.JSONObject mo = a.st.root.optJSONObject("meals");
        if (mo != null) { java.util.Iterator<String> it = mo.keys();
            while (it.hasNext()) if (it.next().startsWith(m)) mealEntries++; }
        stats.addView(Ui.text(a, "সদস্য: " + a.st.members().size() + " জন • মোট মিল: " + Ui.num(a.st.totalMeals(m))
            + "\nমিল এন্ট্রি: " + mealEntries + " দিন"
            + "\nবাজার: " + Ui.taka(a.st.bazaarTotal(m)) + " • জমা: " + Ui.taka(a.st.depositsTotal(m))
            + "\nফিক্সড: " + Ui.taka(a.st.fixedTotal(m)) + " • মিল রেট: ৳"
            + String.format(java.util.Locale.US, "%.2f", a.st.mealRate(m)), 13, a.muted(), false));
        a.content.addView(stats);
        LinearLayout c = a.cardView();
        c.addView(Ui.text(a, "মাসিক রিপোর্ট তৈরি", 16, a.fg(), true));
        c.addView(a.label("প্রস্তুতকারক"));
        EditText by = a.input("Developer Redoan", a.st.setting("manager", "Developer Redoan"), false); c.addView(by);
        c.addView(a.btn("PDF ডাউনলোড", v -> a.openPdfPreview(m, by.getText().toString())));
        LinearLayout two = Ui.row(a);
        Button csv = a.btnOutline("Excel (CSV)", v -> Exporter.saveText(a, "mess-report-" + m + ".csv", "text/csv", Exporter.csv(a.st, m)));
        csv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)); Ui.margins(csv, a, 0, 8, 6, 4);
        Button png = a.btnOutline("ছবি (PNG)", v -> Exporter.png(a, a.st, m, by.getText().toString()));
        png.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)); Ui.margins(png, a, 6, 8, 0, 4);
        two.addView(csv); two.addView(png); c.addView(two);
        c.addView(a.btnOutline("শেয়ার করুন", v -> Exporter.share(a, Exporter.reportText(a.st, m, by.getText().toString()))));
        c.addView(a.btnOutline("প্রিন্ট করুন (PDF)", v -> a.openPdfPreview(m, by.getText().toString())));
        a.content.addView(c);
        a.content.addView(a.h("ডেটা মুছুন (দ্রুত)"));
        LinearLayout dc = a.cardView();
        dc.addView(a.btnDanger("এই মাসের মিল মুছুন", v -> a.confirm("মুছবেন?", Exporter.monthLabel(m) + " এর মিল মুছে যাবে", () -> {
            JSONObject meals = a.st.root.optJSONObject("meals");
            if (meals != null) { List<String> del = new ArrayList<>();
                Iterator<String> it = meals.keys(); while (it.hasNext()) { String d = it.next(); if (d.startsWith(m)) del.add(d); }
                for (String d : del) meals.remove(d); }
            a.st.log("মিল মোছা হয়েছে (" + m + ")"); a.render(); })));
        dc.addView(a.btnDanger("এই মাসের বাজার মুছুন", v -> clearArr(a, "bazaar", "date", m, "বাজার")));
        dc.addView(a.btnDanger("এই মাসের জমা মুছুন", v -> clearArr(a, "deposits", "date", m, "জমা")));
        dc.addView(a.btnDanger("সকল জমা মুছুন", v -> a.confirm("মুছবেন?", "সব মাসের জমা মুছে যাবে", () -> {
            try { a.st.root.put("deposits", new JSONArray()); } catch (Exception ignored) {}
            a.st.log("সকল জমা মোছা হয়েছে"); a.render(); })));
        a.content.addView(dc);
    }
    static void clearArr(MainActivity a, String arrName, String field, String m, String label) {
        a.confirm("মুছবেন?", Exporter.monthLabel(m) + " এর " + label + " মুছে যাবে", () -> {
            JSONArray arr = a.st.root.optJSONArray(arrName); JSONArray keep = new JSONArray();
            if (arr != null) for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.optJSONObject(i);
                if (o != null && !o.optString(field).startsWith(m)) keep.put(o); }
            try { a.st.root.put(arrName, keep); } catch (Exception ignored) {}
            a.st.log(label + " মোছা হয়েছে (" + m + ")"); a.render();
        });
    }

    static void electricity(MainActivity a) {
        String m = a.month();
        JSONObject e = a.st.electricity(m);
        double bill = e == null ? 0 : e.optDouble("bill");
        double units = e == null ? 0 : e.optDouble("current") - e.optDouble("previous");
        LinearLayout r = Ui.row(a);
        LinearLayout c1 = a.statCard("মোট বিল", Ui.taka(bill), R.drawable.ic_electric, 0xFFF9A825);
        LinearLayout c2 = a.statCard("মোট ইউনিট", Ui.num(units), R.drawable.ic_bolt, 0xFFEF6C00);
        Ui.margins(c1, a, 0, 6, 6, 6); Ui.margins(c2, a, 6, 6, 0, 6);
        r.addView(c1); r.addView(c2); a.content.addView(r);
        LinearLayout c = a.cardView();
        c.addView(Ui.text(a, "বিদ্যুৎ বিল সেভ করুন", 16, a.fg(), true));
        c.addView(a.label("মোট বিল (টাকা)")); EditText billIn = a.input("মোট বিল", e == null ? "" : Ui.num(bill), true); c.addView(billIn);
        c.addView(a.label("বর্তমান রিডিং")); EditText cur = a.input("বর্তমান রিডিং", e == null ? "" : Ui.num(e.optDouble("current")), true); c.addView(cur);
        c.addView(a.label("পূর্বের রিডিং")); EditText prev = a.input("পূর্বের রিডিং", e == null ? "" : Ui.num(e.optDouble("previous")), true); c.addView(prev);
        c.addView(a.label("ইউনিট রেট (ঐচ্ছিক)")); EditText rate = a.input("ইউনিট রেট", e == null ? "" : Ui.num(e.optDouble("unitRate")), true); c.addView(rate);
        CheckBox equal = new CheckBox(a); equal.setText("সমানভাবে ভাগ হবে"); equal.setTextColor(a.fg());
        equal.setChecked(e == null || e.optBoolean("equal", true)); c.addView(equal);
        c.addView(a.label("নোট")); EditText note = a.input("নোট (ঐচ্ছিক)", e == null ? "" : e.optString("note"), false); c.addView(note);
        c.addView(Ui.text(a, "ইউনিট = বর্তমান − পূর্বের রিডিং। বিল খালি থাকলে ইউনিট × রেট দিয়ে হিসাব হবে।", 12, a.muted(), false));
        TextView elecPreview = Ui.text(a, "", 13, a.primary(), true);
        Ui.margins(elecPreview, a, 0, 6, 0, 0); c.addView(elecPreview);
        Runnable updElec = () -> {
            double b2 = a.parse(billIn), cu2 = a.parse(cur), pr2 = a.parse(prev), rt2 = a.parse(rate);
            double un = cu2 - pr2;
            if (b2 <= 0 && rt2 > 0) b2 = un * rt2;
            int n = Math.max(1, a.st.members().size());
            elecPreview.setText("ইউনিট: " + Ui.num(un)
                + (un > 0 && b2 > 0 ? "  •  প্রতি ইউনিট: ৳" + String.format(Locale.US, "%.2f", b2 / un) : "")
                + (b2 > 0 ? "  •  মোট বিল: " + Ui.taka(b2) + "  •  মাথাপিছু (সমান): " + Ui.taka(b2 / n) : ""));
        };
        a.onText(billIn, updElec); a.onText(cur, updElec);
        a.onText(prev, updElec); a.onText(rate, updElec); updElec.run();
        // device inputs
        c.addView(a.label("ডিভাইস ভিত্তিক হিসাব (ফ্যান/লাইট/ল্যাপটপ/অন্যান্য সংখ্যা)"));
        Map<String,EditText[]> devInputs = new LinkedHashMap<>();
        JSONObject dev = e == null ? null : e.optJSONObject("devices");
        for (String name : a.st.members()) {
            LinearLayout row = Ui.row(a);
            TextView nt = Ui.text(a, name, 13, a.fg(), false); nt.setLayoutParams(Ui.weight()); row.addView(nt);
            JSONObject d = dev == null ? null : dev.optJSONObject(name);
            EditText[] ins = new EditText[4]; String[] keys = {"fan","light","laptop","other"};
            for (int i = 0; i < 4; i++) {
                ins[i] = a.input("0", d == null ? "" : String.valueOf(d.optInt(keys[i])), true);
                ins[i].setLayoutParams(Ui.lp(Ui.dp(a,52), ViewGroup.LayoutParams.WRAP_CONTENT));
                Ui.margins(ins[i], a, 3, 3, 0, 3); row.addView(ins[i]);
            }
            devInputs.put(name, ins); c.addView(row);
        }
        c.addView(a.btn("বিদ্যুৎ বিল সেভ করুন", v -> {
            double b = a.parse(billIn), cu = a.parse(cur), pr = a.parse(prev), rt = a.parse(rate);
            if (b <= 0 && rt > 0) b = (cu - pr) * rt;
            if (b <= 0) { a.toast("মোট বিল বা ইউনিট রেট দিন"); return; }
            try { JSONObject o = new JSONObject().put("bill", b).put("current", cu).put("previous", pr)
                    .put("unitRate", rt).put("equal", equal.isChecked()).put("note", note.getText().toString().trim())
                    .put("date", Store.today());
                JSONObject devices = new JSONObject(); String[] keys = {"fan","light","laptop","other"};
                for (Map.Entry<String,EditText[]> en : devInputs.entrySet()) {
                    JSONObject d = new JSONObject();
                    for (int i = 0; i < 4; i++) d.put(keys[i], (int) a.parse(en.getValue()[i]));
                    devices.put(en.getKey(), d);
                }
                o.put("devices", devices);
                a.st.root.optJSONObject("electricity").put(m, o);
            } catch (Exception ignored) {}
            a.st.log("বিদ্যুৎ বিল সেভ: " + Ui.taka(b)); a.toast("বিদ্যুৎ বিল সেভ হয়েছে"); a.render();
        }));
        a.content.addView(c);
        a.content.addView(a.h("সদস্য অনুযায়ী বিদ্যুৎ বিল"));
        LinearLayout list = a.cardView();
        if (e == null) a.emptyNote(list, "এই মাসের বিদ্যুৎ বিল সেভ করা নেই");
        else {
            Map<String,Double> shares = a.st.electricityShares(m);
            for (String name : a.st.members())
                list.addView(listRow(a, R.drawable.ic_electric, 0xFFF9A825, name,
                    e.optBoolean("equal", true) ? "সমান ভাগ" : "ডিভাইস অনুযায়ী",
                    Ui.taka(shares.containsKey(name) ? shares.get(name) : 0), null));
        }
        a.content.addView(list);
    }

    static void settings(MainActivity a) {
        LinearLayout info = a.cardView();
        info.addView(Ui.text(a, "মেসের তথ্য", 16, a.fg(), true));
        info.addView(a.label("মেসের নাম")); EditText messName = a.input("মেসের নাম", a.st.setting("messName",""), false); info.addView(messName);
        info.addView(a.label("বর্তমান ম্যানেজার / প্রস্তুতকারক")); EditText mgr = a.input("Developer Redoan", a.st.setting("manager","Developer Redoan"), false); info.addView(mgr);
        info.addView(a.label("যোগাযোগের ফোন")); EditText phone = a.input("ফোন নম্বর", a.st.setting("phone",""), false); info.addView(phone);
        info.addView(a.btn("তথ্য সেভ করুন", v -> {
            a.st.putSetting("messName", messName.getText().toString().trim());
            a.st.putSetting("manager", mgr.getText().toString().trim());
            a.st.putSetting("phone", phone.getText().toString().trim());
            a.st.log("মেসের তথ্য আপডেট"); a.toast("সেভ হয়েছে"); a.render();
        }));
        a.content.addView(info);
        // members
        a.content.addView(a.h("সদস্য ব্যবস্থাপনা"));
        LinearLayout mc = a.cardView();
        LinearLayout addRow = Ui.row(a);
        EditText newName = a.input("নতুন সদস্যের নাম", "", false); newName.setLayoutParams(Ui.weight());
        addRow.addView(newName);
        Button add = a.btn("যোগ করুন", v -> {
            String n = newName.getText().toString().trim();
            if (n.isEmpty()) { a.toast("নাম দিন"); return; }
            if (a.st.members().contains(n)) { a.toast("এই নাম আগেই আছে"); return; }
            a.st.root.optJSONArray("members").put(n);
            a.mealState.put(n, new int[]{0,0,0});
            a.bulkState.put(n, new int[]{0,0,0}); a.bulkDirect.put(n, "");
            a.st.log("সদস্য যোগ: " + n); a.toast(n + " যোগ হয়েছে"); a.render();
        });
        add.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)); Ui.margins(add, a, 8, 3, 0, 3); addRow.addView(add); mc.addView(addRow);
        int[] avatarColors = {0xFF1B7A43,0xFF1565C0,0xFF6A1B9A,0xFFAD1457,0xFFEF6C00,0xFF00838F};
        int idx = 0;
        for (String name : a.st.members()) {
            LinearLayout row = Ui.row(a); Ui.margins(row, a, 0, 5, 0, 5);
            row.addView(new Ui.Avatar(a, name, avatarColors[idx++ % avatarColors.length]));
            TextView nt = Ui.text(a, name, 15, a.fg(), false); nt.setLayoutParams(Ui.weight());
            Ui.margins(nt, a, 12, 0, 0, 0); row.addView(nt);
            row.addView(a.smallIconBtn(R.drawable.ic_delete, 0xFFC62828, v -> a.confirm("সদস্য মুছবেন?",
                name + " মুছে যাবেন", () -> {
                    JSONArray arr = a.st.root.optJSONArray("members");
                    for (int i = 0; i < arr.length(); i++) if (arr.optString(i).equals(name)) { arr.remove(i); break; }
                    a.mealState.remove(name); a.bulkState.remove(name); a.bulkDirect.remove(name);
                    a.st.log("সদস্য মোছা: " + name); a.toast(name + " মুছে ফেলা হয়েছে"); a.render();
                })));
            mc.addView(row);
        }
        a.content.addView(mc);
        // theme
        a.content.addView(a.h("থিম ও ডিজাইন"));
        LinearLayout tc = a.cardView();
        LinearLayout darkRow = Ui.row(a);
        TextView dt = Ui.text(a, "ডার্ক মোড", 15, a.fg(), false); dt.setLayoutParams(Ui.weight()); darkRow.addView(dt);
        Switch sw = new Switch(a); sw.setChecked(a.dark());
        sw.setOnCheckedChangeListener((b, checked) -> { a.st.putSetting("dark", checked); a.recreate(); });
        darkRow.addView(sw); tc.addView(darkRow);
        tc.addView(a.label("রঙের থিম"));
        LinearLayout swatches = Ui.row(a);
        for (int i = 0; i < MainActivity.THEMES.length; i++) {
            View dot = new View(a);
            boolean sel = (a.st.settings() == null ? 0 : a.st.settings().optInt("theme",0)) == i;
            dot.setBackground(Ui.roundStroke(MainActivity.THEMES[i], sel ? a.fg() : a.stroke(), 20, a));
            dot.setLayoutParams(Ui.lp(Ui.dp(a,40), Ui.dp(a,40))); Ui.margins(dot, a, 0, 4, 10, 4);
            final int ti = i;
            dot.setOnClickListener(v -> { a.st.putSetting("theme", ti); a.toast(MainActivity.THEME_NAMES[ti] + " থিম"); a.recreate(); });
            swatches.addView(dot);
        }
        tc.addView(swatches);
        tc.addView(a.label("PDF টেমপ্লেটের রঙ"));
        LinearLayout pdfSw = Ui.row(a);
        for (int i = 0; i < Exporter.PDF_COLORS.length; i++) {
            View dot = new View(a);
            boolean sel = (a.st.settings() == null ? 0 : a.st.settings().optInt("pdfColor",0)) == i;
            dot.setBackground(Ui.roundStroke(Exporter.PDF_COLORS[i], sel ? a.fg() : a.stroke(), 10, a));
            dot.setLayoutParams(Ui.lp(Ui.dp(a,40), Ui.dp(a,40))); Ui.margins(dot, a, 0, 4, 10, 4);
            final int ti = i;
            dot.setOnClickListener(v -> { a.st.putSetting("pdfColor", ti); a.toast("PDF রঙ সেট হয়েছে"); a.render(); });
            pdfSw.addView(dot);
        }
        tc.addView(pdfSw);
        tc.addView(a.label("থিমের নাম"));
        PickerView themeName = a.picker("রঙের থিম", Arrays.asList(MainActivity.THEME_NAMES),
            a.st.settings()==null?0:a.st.settings().optInt("theme",0));
        themeName.setOnPickListener(pos -> {
                int cur = a.st.settings()==null?0:a.st.settings().optInt("theme",0);
                if (pos != cur) { a.st.putSetting("theme", pos); a.recreate(); } });
        tc.addView(themeName);
        tc.addView(a.label("PDF টেমপ্লেট"));
        PickerView pdfName = a.picker("PDF টেমপ্লেট", Arrays.asList(Exporter.PDF_NAMES),
            a.st.settings()==null?0:a.st.settings().optInt("pdfColor",0));
        pdfName.setOnPickListener(pos -> {
                a.st.putSetting("pdfColor", pos); a.toast("PDF টেমপ্লেট সেট হয়েছে"); a.render(); });
        tc.addView(pdfName);
        tc.addView(a.label("ফন্ট সাইজ"));
        PickerView fontSize = a.picker("ফন্ট সাইজ", Arrays.asList("ছোট","সাধারণ","বড়","আরো বড়"),
            a.st.settings()==null?1:a.st.settings().optInt("fontScale",1));
        fontSize.setOnPickListener(pos -> {
                int cur = a.st.settings()==null?1:a.st.settings().optInt("fontScale",1);
                if (pos != cur) { a.st.putSetting("fontScale", pos); a.recreate(); } });
        tc.addView(fontSize);
        tc.addView(a.label("ফন্ট স্টাইল (Hind Siliguri / Noto Sans Bengali ধাঁচের সিস্টেম ফন্ট)"));
        PickerView fontFam = a.picker("ফন্ট স্টাইল", Arrays.asList("সাধারণ (Sans)","Serif","Monospace","Sans Light"),
            a.st.settings()==null?0:a.st.settings().optInt("fontFamily",0));
        fontFam.setOnPickListener(pos -> {
                int cur = a.st.settings()==null?0:a.st.settings().optInt("fontFamily",0);
                if (pos != cur) { a.st.putSetting("fontFamily", pos); a.recreate(); } });
        tc.addView(fontFam);
        tc.addView(a.label("মিলের সময়"));
        EditText mealTimes = a.input("সকাল ৭–৯ • দুপুর ১–২:৩০ • রাত ৯–১০:৩০",
            a.st.setting("mealTimes","সকাল ৭–৯ • দুপুর ১–২:৩০ • রাত ৯–১০:৩০"), false);
        tc.addView(mealTimes);
        tc.addView(a.label("মাসিক বাজেট (টাকা)"));
        double curBudget = a.st.settings()==null?0:a.st.settings().optDouble("budget",0);
        EditText budgetIn = a.input("যেমন: 60000", curBudget>0?Ui.num(curBudget):"", true);
        tc.addView(budgetIn);
        tc.addView(a.btn("ডিজাইন সেটিংস সেভ করুন", v -> {
            a.st.putSetting("mealTimes", mealTimes.getText().toString().trim());
            a.st.putSetting("budget", a.parse(budgetIn));
            a.toast("সেভ হয়েছে"); a.render();
        }));
        a.content.addView(tc);
        // security
        a.content.addView(a.h("নিরাপত্তা"));
        LinearLayout sc = a.cardView();
        boolean hasPw = !a.st.setting("password","").isEmpty();
        sc.addView(Ui.text(a, hasPw ? "পাসওয়ার্ড সেট করা আছে" : "কোনো পাসওয়ার্ড নেই — অ্যাপ সরাসরি খুলবে", 13, a.muted(), false));
        sc.addView(a.label("নতুন পাসওয়ার্ড"));
        EditText pw = a.input("নতুন পাসওয়ার্ড", "", false);
        pw.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        sc.addView(pw);
        sc.addView(a.btn("পাসওয়ার্ড পরিবর্তন", v -> {
            a.st.putSetting("password", pw.getText().toString());
            a.st.log("পাসওয়ার্ড পরিবর্তন করা হয়েছে");
            a.toast(pw.getText().toString().isEmpty() ? "পাসওয়ার্ড সরানো হয়েছে" : "পাসওয়ার্ড সেট হয়েছে");
            a.render();
        }));
        if (hasPw) sc.addView(a.btnOutline("লগআউট", v -> {
            a.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE).edit().putLong("rememberUntil", 0).apply();
            a.st.log("লগআউট করা হয়েছে"); a.section = "dashboard"; a.clearNavHistory(); a.showLock();
        }));
        a.content.addView(sc);
        // data
        a.content.addView(a.h("ডেটা ব্যবস্থাপনা"));
        LinearLayout dc = a.cardView();
        dc.addView(a.btnOutline("ডেটা ব্যাকআপ (JSON)", v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.setType("application/json"); i.putExtra(Intent.EXTRA_TITLE, "mess-backup-" + Store.today() + ".json");
            a.startActivityForResult(i, MainActivity.REQ_EXPORT);
        }));
        dc.addView(a.btnOutline("ডেটা রিস্টোর (JSON থেকে)", v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("application/json"); i.addCategory(Intent.CATEGORY_OPENABLE);
            a.startActivityForResult(i, MainActivity.REQ_IMPORT);
        }));
        dc.addView(a.label("নির্দিষ্ট মাসের ডেটা মুছুন"));
        LinearLayout delRow = Ui.row(a);
        PickerView ms = a.picker("মাস", Arrays.asList(Store.MONTHS), a.selMonth - 1); ms.setLayoutParams(Ui.weight());
        Ui.margins(ms, a, 0, 3, 8, 3); delRow.addView(ms);
        List<String> years = new ArrayList<>(); for (int y = 2024; y <= 2028; y++) years.add(String.valueOf(y));
        PickerView ys = a.picker("বছর", years, a.selYear - 2024); delRow.addView(ys);
        dc.addView(delRow);
        dc.addView(a.btnDanger("ওই মাসের হিসাব মুছুন", v -> {
            String mk = Store.mk(ys.getSelectedItemPosition() + 2024, ms.getSelectedItemPosition() + 1);
            a.confirm("মুছবেন?", Exporter.monthLabel(mk) + " এর সব হিসাব মুছে যাবে (সদস্য থাকবে)", () -> {
                a.st.deleteMonth(mk); a.st.log(Exporter.monthLabel(mk) + " হিসাব মোছা হয়েছে"); a.render(); });
        }));
        dc.addView(a.btnDanger("সব ডেটা মুছুন (সম্পূর্ণ অ্যাপ রিসেট)", v -> a.confirm("সম্পূর্ণ রিসেট?",
            "সব ডেটা মুছে ডিসেম্বর 2026-এর প্রাথমিক হিসাব ফিরে আসবে", () -> {
                a.st.resetAll(); a.st.log("অ্যাপ রিসেট করা হয়েছে"); a.toast("রিসেট হয়েছে"); a.recreate(); })));
        a.content.addView(dc);
        LinearLayout about = a.cardView(); about.setGravity(Gravity.CENTER);
        ImageView icon = new ImageView(a); icon.setImageResource(R.mipmap.ic_launcher);
        icon.setLayoutParams(Ui.lp(Ui.dp(a,64), Ui.dp(a,64))); about.addView(icon);
        TextView at = Ui.text(a, "মেস ম্যানেজার v24.0\nDeveloper Redoan", 14, a.muted(), true);
        at.setGravity(Gravity.CENTER); Ui.margins(at, a, 0, 8, 0, 0); about.addView(at);
        a.content.addView(about);
    }
}
