package com.redoan.messmanager;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class Advanced {
    // ---------- Shopping / bazaar checklist ----------
    static void shopping(MainActivity a) {
        LinearLayout c = a.cardView();
        c.addView(Ui.text(a, "কেনাকাটার তালিকা", 16, a.fg(), true));
        c.addView(Ui.text(a, "বাজারে যাওয়ার আগে আইটেম যোগ করুন, কেনা হলে টিক দিন।", 12, a.muted(), false));
        LinearLayout row = Ui.row(a);
        EditText item = a.input("আইটেম (যেমন: চাল ৫ কেজি)", "", false); item.setLayoutParams(Ui.weight());
        row.addView(item);
        Button add = a.btn("যোগ করুন", v -> {
            String t = item.getText().toString().trim();
            if (t.isEmpty()) { a.toast("আইটেমের নাম দিন"); return; }
            try { a.st.root.optJSONArray("shopping").put(new JSONObject()
                .put("item", t).put("done", false).put("date", Store.today())); } catch (Exception ignored) {}
            a.st.log("কেনাকাটার তালিকায় যোগ: " + t); a.render();
        });
        Ui.margins(add, a, 8, 3, 0, 3); row.addView(add); c.addView(row);
        a.content.addView(c);
        JSONArray arr = a.st.root.optJSONArray("shopping");
        int done = 0, total = arr == null ? 0 : arr.length();
        if (arr != null) for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i); if (o != null && o.optBoolean("done")) done++; }
        LinearLayout prog = a.cardView();
        prog.addView(Ui.text(a, "কেনা হয়েছে: " + done + " / " + total, 15, a.fg(), true));
        ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100); pb.setProgress(total == 0 ? 0 : done * 100 / total);
        pb.getProgressDrawable().setColorFilter(a.primary(), PorterDuff.Mode.SRC_IN);
        prog.addView(pb);
        if (done > 0) prog.addView(a.btnOutline("কেনা আইটেমগুলো সরান", v -> {
            JSONArray keep = new JSONArray();
            for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.optJSONObject(i);
                if (o != null && !o.optBoolean("done")) keep.put(o); }
            try { a.st.root.put("shopping", keep); } catch (Exception ignored) {}
            a.st.log("কেনা আইটেম সরানো হয়েছে"); a.render();
        }));
        prog.addView(a.btnOutline("তালিকা শেয়ার করুন", v -> {
            if (total == 0) { a.toast("তালিকা খালি"); return; }
            StringBuilder sb = new StringBuilder("কেনাকাটার তালিকা — মেস ম্যানেজার\n");
            for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.optJSONObject(i); if (o == null) continue;
                sb.append(o.optBoolean("done") ? "✓ " : "• ").append(o.optString("item")).append("\n"); }
            sb.append("— Developer Redoan");
            Exporter.share(a, sb.toString());
        }));
        a.content.addView(prog);
        a.content.addView(a.h("আইটেমসমূহ"));
        LinearLayout list = a.cardView();
        if (total == 0) a.emptyNote(list, "কোনো আইটেম নেই — উপরে যোগ করুন");
        else for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.optJSONObject(i); if (o == null) continue;
            final int idx = i;
            LinearLayout r = Ui.row(a); Ui.margins(r, a, 0, 5, 0, 5);
            CheckBox cb = new CheckBox(a); cb.setChecked(o.optBoolean("done"));
            cb.setOnCheckedChangeListener((b, checked) -> {
                try { o.put("done", checked); } catch (Exception ignored) {}
                a.st.save(); a.render();
            });
            r.addView(cb);
            TextView t = Ui.text(a, o.optString("item"), 15, o.optBoolean("done") ? a.muted() : a.fg(), false);
            if (o.optBoolean("done")) t.setPaintFlags(t.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            t.setLayoutParams(Ui.weight()); r.addView(t);
            r.addView(a.smallIconBtn(R.drawable.ic_delete, 0xFFC62828, v -> {
                String snap = a.st.root.toString();
                arr.remove(idx); a.st.log("কেনাকাটার আইটেম মোছা হয়েছে"); a.render();
                a.undoDialog("আইটেম মুছে গেছে", snap);
            }));
            list.addView(r);
        }
        a.content.addView(list);
    }

    // ---------- About ----------
    static void about(MainActivity a) {
        LinearLayout c = a.cardView(); c.setGravity(Gravity.CENTER);
        ImageView icon = new ImageView(a); icon.setImageResource(R.mipmap.ic_launcher);
        icon.setLayoutParams(Ui.lp(Ui.dp(a,96), Ui.dp(a,96))); c.addView(icon);
        TextView t = Ui.text(a, "মেস ম্যানেজার", 24, a.fg(), true); t.setGravity(Gravity.CENTER);
        Ui.margins(t, a, 0, 12, 0, 2); c.addView(t);
        TextView v = Ui.text(a, "Version 24.0 • Final", 13, a.muted(), false); v.setGravity(Gravity.CENTER); c.addView(v);
        TextView d = Ui.text(a, "মিল, বাজার, ফিক্সড খরচ, জমা, বিদ্যুৎ আর রিপোর্ট — মেসের পুরো হিসাব এক অ্যাপে।\n\nDeveloper Redoan", 14, a.muted(), false);
        d.setGravity(Gravity.CENTER); Ui.margins(d, a, 0, 12, 0, 6); c.addView(d);
        a.content.addView(c);
        LinearLayout f = a.cardView();
        f.addView(Ui.text(a, "যা যা আছে", 16, a.fg(), true));
        String[] feats = {"ড্যাশবোর্ড — হাইলাইট, চার্ট, বাজেট ট্র্যাকার, মাস তুলনা",
            "মিল ও বাল্ক মিল — তারিখভিত্তিক ও সরাসরি সংখ্যা এন্ট্রি, লাইভ মিল লিংক",
            "বাজার — রসিদসহ এন্ট্রি ও কেনাকাটার তালিকা",
            "ফিক্সড ও এক্সট্রা বিল, জমা, বিদ্যুৎ (সমান/ডিভাইস ভাগ)",
            "রিপোর্ট — PDF, Excel, ছবি, WhatsApp শেয়ার, মাস ক্লোজ",
            "নোটিশ, ইতিহাস, এক্সপোর্ট, ব্যাকআপ/রিস্টোর, পাসওয়ার্ড লক",
            "৮টি থিম, ৮টি PDF টেমপ্লেট, ডার্ক মোড"};
        for (String s : feats) {
            LinearLayout r = Ui.row(a); Ui.margins(r, a, 0, 4, 0, 4);
            r.addView(Ui.icon(a, R.drawable.ic_check, a.primary(), 18));
            TextView tx = Ui.text(a, s, 13, a.fg(), false); Ui.margins(tx, a, 8, 0, 0, 0); r.addView(tx);
            f.addView(r);
        }
        a.content.addView(f);
    }
}
