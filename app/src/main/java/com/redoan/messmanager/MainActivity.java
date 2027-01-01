package com.redoan.messmanager;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    Store st;
    String section = "dashboard";
    int selYear = 2026, selMonth = 12;
    LinearLayout content, bottomNav, header;
    TextView headerTitle;
    ScrollView scroll;
    static final int[] THEMES = {0xFF1B7A43, 0xFF14532D, 0xFF1E3A8A, 0xFF7C3AED, 0xFF37474F, 0xFFEC407A, 0xFF0288D1, 0xFFF59E0B};
    static final String[] THEME_NAMES = {"Forest Green","Forest Green Dark","Midnight Blue","Sunset Violet","Charcoal Dark","Sakura Light","Ocean Breeze","Amber Gold"};
    // meal editing state
    int mealDay = 1; String mealLoadedFor = null;
    Map<String,int[]> mealState = new HashMap<>();
    // bulk state (persisted across renders)
    String bulkDate = null;
    Map<String,int[]> bulkState = new LinkedHashMap<>();
    Map<String,String> bulkDirect = new LinkedHashMap<>();
    String bulkSearch = "", memberSearch = "", bazaarSearch = "";
    TextView headerSub; TextView monthLabel;
    Button fab; int navInsetBottom = 0; String lastRenderedSection = null;
    // Back navigation: history of visited sections (top = previous section).
    final Deque<String> navHistory = new ArrayDeque<>();
    boolean locked = false;
    boolean exitSheetOpen = false;

    boolean dark() { return st.settings() != null && st.settings().optBoolean("dark", false); }
    int primary() { return THEMES[Math.abs(st.settings()==null?0:st.settings().optInt("theme",0)) % THEMES.length]; }
    int bg() { return dark() ? 0xFF121212 : 0xFFF4F7F4; }
    int card() { return dark() ? 0xFF1E1E1E : Color.WHITE; }
    int fg() { return dark() ? 0xFFF1F1F1 : 0xFF212121; }
    int muted() { return dark() ? 0xFFAAAAAA : 0xFF616161; }
    int stroke() { return dark() ? 0xFF333333 : 0xFFE3E8E3; }
    String month() { return Store.mk(selYear, selMonth); }

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        // Predictive back (Android 13+): route system back/gesture into the
        // same back stack as the hardware button. Older Android uses
        // onBackPressed() below.
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                this::onBackPressed);
        }
        st = new Store(this);
        Ui.FONT_SCALE = new float[]{0.9f,1f,1.12f,1.25f}[Math.min(3,Math.max(0,st.settings()==null?1:st.settings().optInt("fontScale",1)))];
        Ui.FONT_FAMILY = st.settings()==null?0:st.settings().optInt("fontFamily",0);
        SharedPreferences ui = getSharedPreferences("ui", MODE_PRIVATE);
        Calendar nowC = Calendar.getInstance(); selYear = ui.getInt("year", nowC.get(Calendar.YEAR)); selMonth = ui.getInt("month", nowC.get(Calendar.MONTH)+1); if (selYear<2024||selYear>2028){selYear=2026;selMonth=12;}
        if (b != null) { // recreate() (theme/dark/font) keeps page + back history
            section = b.getString("section", section);
            ArrayList<String> hist = b.getStringArrayList("navHistory");
            if (hist != null) for (int i = hist.size() - 1; i >= 0; i--) navHistory.push(hist.get(i));
            memberSearch = b.getString("memberSearch", "");
            bazaarSearch = b.getString("bazaarSearch", "");
            bulkSearch = b.getString("bulkSearch", "");
        }
        buildShell();
        if (!ui.getBoolean("welcomed", false)) {
            ui.edit().putBoolean("welcomed", true).apply();
            showWelcome();
        }
        if (needsLock()) showLock(); else render();
    }
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("section", section);
        out.putStringArrayList("navHistory", new ArrayList<>(navHistory));
        out.putString("memberSearch", memberSearch);
        out.putString("bazaarSearch", bazaarSearch);
        out.putString("bulkSearch", bulkSearch);
    }
    boolean needsLock() {
        String pw = st.setting("password", "");
        if (pw.isEmpty()) return false;
        long until = getSharedPreferences("ui", MODE_PRIVATE).getLong("rememberUntil", 0);
        return System.currentTimeMillis() > until;
    }
    void buildShell() {
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        else getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        LinearLayout root = Ui.col(this); root.setBackgroundColor(bg());
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            navInsetBottom = insets.getSystemWindowInsetBottom();
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), navInsetBottom);
            positionFab();
            return insets;
        });
        header = Ui.row(this); header.setPadding(Ui.dp(this,16), Ui.dp(this,10), Ui.dp(this,8), Ui.dp(this,10));
        GradientDrawable hg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{primary(), darken(primary())}); header.setBackground(hg);
        ImageView logo = new ImageView(this); logo.setImageResource(R.mipmap.ic_launcher);
        logo.setLayoutParams(Ui.lp(Ui.dp(this,40), Ui.dp(this,40))); header.addView(logo);
        LinearLayout titles = Ui.col(this); titles.setLayoutParams(Ui.weight());
        Ui.margins(titles, this, 10, 0, 0, 0);
        headerTitle = Ui.text(this, "মেস ম্যানেজার", 19, Color.WHITE, true); titles.addView(headerTitle);
        headerSub = Ui.text(this, "Developer Redoan", 11, 0xFFD7F0DF, false); titles.addView(headerSub);
        updateClock();
        new Handler(getMainLooper()).postDelayed(new Runnable() {
            public void run() { updateClock(); new Handler(getMainLooper()).postDelayed(this, 30000); }
        }, 30000);
        header.addView(titles);
        header.addView(headerBtn(R.drawable.ic_dark, v -> { st.putSetting("dark", !dark()); recreate(); }));
        header.addView(headerBtn(R.drawable.ic_history, v -> showActivity()));
        header.addView(headerBtn(R.drawable.ic_settings, v -> go("settings")));
        root.addView(header);
        // month bar
        LinearLayout mbar = Ui.row(this); mbar.setPadding(Ui.dp(this,16), Ui.dp(this,8), Ui.dp(this,16), Ui.dp(this,4));
        LinearLayout monthBtn = Ui.row(this);
        monthBtn.setPadding(Ui.dp(this,14), Ui.dp(this,8), Ui.dp(this,10), Ui.dp(this,8));
        monthBtn.setMinimumHeight(Ui.dp(this,52));
        monthBtn.setBackground(new RippleDrawable(
            android.content.res.ColorStateList.valueOf(alpha(primary(), 55)),
            Ui.roundStroke(card(), stroke(), 16, this), null));
        LinearLayout calBadge = Ui.col(this); calBadge.setGravity(Gravity.CENTER);
        calBadge.setBackground(Ui.round(alpha(primary(), 35), 12, this));
        calBadge.setLayoutParams(Ui.lp(Ui.dp(this,38), Ui.dp(this,38)));
        calBadge.addView(Ui.icon(this, R.drawable.ic_calendar, primary(), 22));
        monthBtn.addView(calBadge);
        LinearLayout mTitles = Ui.col(this); mTitles.setLayoutParams(Ui.weight());
        Ui.margins(mTitles, this, 10, 0, 0, 0);
        monthLabel = Ui.text(this, "", 16, fg(), true); mTitles.addView(monthLabel);
        mTitles.addView(Ui.text(this, "মাস বদলাতে ট্যাপ করুন", 11, muted(), false));
        monthBtn.addView(mTitles);
        ImageView chev = Ui.icon(this, R.drawable.ic_more, muted(), 20); chev.setRotation(90);
        monthBtn.addView(chev);
        monthBtn.setLayoutParams(Ui.weight());
        monthBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            Sheets.monthYear(this, selYear, selMonth, (y, m, d) -> {
                if (y != selYear || m != selMonth) {
                    selYear = y; selMonth = m; mealDay = 1; mealLoadedFor = null; bulkDate = null; previewMonth = null;
                    saveSel(); updateMonthLabel(); render();
                }
            });
        });
        mbar.addView(monthBtn);
        updateMonthLabel();
        root.addView(mbar);
        scroll = new ScrollView(this); scroll.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)); scroll.setFillViewport(true);
        content = Ui.col(this); content.setPadding(Ui.dp(this,14), Ui.dp(this,6), Ui.dp(this,14), Ui.dp(this,112));
        scroll.addView(content); root.addView(scroll);
        bottomNav = Ui.row(this); bottomNav.setBackgroundColor(card());
        bottomNav.setElevation(Ui.dp(this, 8));
        bottomNav.setPadding(0, Ui.dp(this,4), 0, Ui.dp(this,4));
        root.addView(bottomNav);
        FrameLayout frame = new FrameLayout(this);
        frame.addView(root);
        fab = new Button(this); fab.setText("+"); fab.setTextSize(26); fab.setTextColor(Color.WHITE);
        fab.setContentDescription("দ্রুত যোগ করুন");
        fab.setTypeface(Typeface.DEFAULT_BOLD);
        fab.setBackground(new RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x55FFFFFF), Ui.round(primary(), 30, this), null));
        fab.setElevation(Ui.dp(this, 16)); fab.setTranslationZ(Ui.dp(this, 16));
        fab.setAllCaps(false);
        fab.setLayoutParams(new FrameLayout.LayoutParams(Ui.dp(this,58), Ui.dp(this,58)));
        fab.setStateListAnimator(null);
        fab.setOnClickListener(v -> { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); quickAdd(); });
        frame.addView(fab);
        setContentView(frame);
        fab.bringToFront(); // always above bottom nav / three-dot tab
        buildBottomNav();
        bottomNav.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> positionFab());
        positionFab();
    }
    int darken(int c) { return Color.rgb((int)(Color.red(c)*0.7), (int)(Color.green(c)*0.7), (int)(Color.blue(c)*0.7)); }
    void updateMonthLabel() {
        if (monthLabel != null) monthLabel.setText(Store.MONTHS[selMonth-1] + " " + selYear);
    }
    void saveSel() { getSharedPreferences("ui", MODE_PRIVATE).edit().putInt("year", selYear).putInt("month", selMonth).apply(); }
    ImageButton headerBtn(int res, View.OnClickListener l) {
        ImageButton b = new ImageButton(this); b.setImageResource(res); b.setColorFilter(Color.WHITE);
        b.setBackground(Ui.round(0x33FFFFFF, 20, this));
        b.setLayoutParams(Ui.lp(Ui.dp(this,44), Ui.dp(this,44))); Ui.margins(b, this, 4, 0, 0, 0);
        b.setOnClickListener(l); return b;
    }
    void buildBottomNav() {
        bottomNav.removeAllViews();
        String[][] tabs = {{"dashboard","ড্যাশবোর্ড"},{"meals","মিল"},{"bazaar","বাজার"},{"deposits","জমা"},{"more","আরো"}};
        int[] icons = {R.drawable.ic_home, R.drawable.ic_restaurant, R.drawable.ic_cart, R.drawable.ic_wallet, R.drawable.ic_more};
        Set<String> moreSet = new HashSet<>(Arrays.asList("bulk","fixed","report","history","notice","export","electricity","settings","more","shopping","about","pdfpreview"));
        for (int i = 0; i < tabs.length; i++) {
            boolean active = tabs[i][0].equals(section) || (tabs[i][0].equals("more") && moreSet.contains(section));
            LinearLayout tab = Ui.col(this); tab.setGravity(Gravity.CENTER);
            tab.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tab.setPadding(0, Ui.dp(this,4), 0, Ui.dp(this,2));
            if (active) tab.setBackground(Ui.round(alpha(primary(), 28), 14, this));
            tab.addView(Ui.icon(this, icons[i], active ? primary() : muted(), 24));
            TextView t = Ui.text(this, tabs[i][1], 11, active ? primary() : muted(), active); t.setGravity(Gravity.CENTER);
            tab.addView(t);
            final String sec = tabs[i][0];
            tab.setOnClickListener(v -> go(sec));
            bottomNav.addView(tab);
        }
    }
    int alpha(int c, int a) { return Color.argb(a, Color.red(c), Color.green(c), Color.blue(c)); }
    /** FAB sits bottom-right, fully above the bottom nav (incl. three-dot tab)
     *  and above the system navigation/gesture bar on every device. */
    void positionFab() {
        if (fab == null) return;
        int navH = bottomNav != null && bottomNav.getHeight() > 0
            ? bottomNav.getHeight() : Ui.dp(this, 64);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(Ui.dp(this,58), Ui.dp(this,58));
        flp.gravity = Gravity.BOTTOM | Gravity.END;
        flp.setMargins(0, 0, Ui.dp(this,16), navInsetBottom + navH + Ui.dp(this,16));
        fab.setLayoutParams(flp);
        fab.bringToFront();
    }
    void go(String sec) {
        if (sec == null || sec.equals(section)) { render();
            if (scroll != null) scroll.post(() -> scroll.scrollTo(0, 0)); return; }
        // remember where we came from so Back steps back one page at a time
        if (navHistory.isEmpty() || !navHistory.peek().equals(section)) navHistory.push(section);
        while (navHistory.size() > 50) navHistory.removeLast();
        section = sec; render();
        if (scroll != null) scroll.post(() -> scroll.scrollTo(0, 0));
    }
    /** Navigate without pushing history (used by Back itself). */
    void goBackTo(String sec) {
        section = sec; render();
        if (scroll != null) scroll.post(() -> scroll.scrollTo(0, 0));
    }
    void clearNavHistory() { navHistory.clear(); }
    /** Clear an active search in the current section; true if one was active. */
    boolean clearActiveSearch() {
        if ("dashboard".equals(section) && !memberSearch.trim().isEmpty()) {
            memberSearch = ""; render(); return true;
        }
        if ("bazaar".equals(section) && !bazaarSearch.trim().isEmpty()) {
            bazaarSearch = ""; render(); return true;
        }
        if ("bulk".equals(section) && !bulkSearch.trim().isEmpty()) {
            bulkSearch = ""; render(); return true;
        }
        return false;
    }
    void showExitConfirm() {
        if (exitSheetOpen) return;
        exitSheetOpen = true;
        LinearLayout box = Sheets.header(this, "বের হবেন?", "মেস ম্যানেজার থেকে বের হয়ে যাবেন?");
        Dialog d = Sheets.content(this, box, new Object[][]{
            {"না, থাকুন", 1, null},
            {"হ্যাঁ, বের হন", 2, (Runnable) () -> finish()}});
        d.setOnDismissListener(dlg -> exitSheetOpen = false);
    }
    /**
     * Proper back stack (v24): sheet -> search -> previous section -> dashboard
     * -> exit confirm. Never exits straight from a sub-page.
     * Dialogs/sheets consume Back themselves; the Sheets registry check below
     * is a safety net. Manifest enables the predictive-back callback so
     * gesture back on Android 13+ routes here too.
     */
    @Override public void onBackPressed() {
        if (Sheets.dismissTop()) return;          // open sheet/dialog closes only
        if (!locked && clearActiveSearch()) return; // active search clears first
        if (!locked && !navHistory.isEmpty()) {     // previous section
            String prev = navHistory.pop();
            if (!prev.equals(section)) { goBackTo(prev); return; }
        }
        if (!locked && !"dashboard".equals(section)) { // safety: land on dashboard
            navHistory.clear(); goBackTo("dashboard"); return;
        }
        showExitConfirm();                          // root: confirm before exit
    }
    /** Live text watcher helper for dynamic previews. */
    void onText(EditText e, Runnable r) {
        e.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence c,int a,int b,int d) {}
            public void onTextChanged(CharSequence c,int a,int b,int d) { r.run(); }
            public void afterTextChanged(android.text.Editable s) {}
        });
    }
    /** If an entry is saved for another month, jump to that month so the
     *  entry is visible immediately instead of seeming to disappear. */
    void switchToDateMonth(String d) {
        try { int y = Integer.parseInt(d.substring(0,4)), m = Integer.parseInt(d.substring(5,7));
            if (y != selYear || m != selMonth) {
                selYear = y; selMonth = m; mealDay = 1; mealLoadedFor = null; bulkDate = null;
                previewMonth = null; saveSel(); updateMonthLabel();
            }
        } catch (Exception ignored) {}
    }
    /** Date field + calendar-picker button row. */
    LinearLayout dateField(EditText date) {
        LinearLayout row = Ui.row(this);
        date.setLayoutParams(Ui.weight()); row.addView(date);
        Button pick = btnOutline("তারিখ বাছুন", v -> {
            int y = selYear, mo = selMonth, d = 1;
            try { String[] p = date.getText().toString().trim().split("-");
                y = Integer.parseInt(p[0]); mo = Integer.parseInt(p[1]); d = Integer.parseInt(p[2]);
            } catch (Exception ignored) {}
            Sheets.date(this, y, mo, d, (yy, mm, dd) ->
                date.setText(String.format(Locale.US, "%04d-%02d-%02d", yy, mm, dd)));
        });
        Ui.margins(pick, this, 8, 3, 0, 3); row.addView(pick);
        return row;
    }
    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    void updateClock() {
        if (headerSub == null) return;
        String[] days = {"রবিবার","সোমবার","মঙ্গলবার","বুধবার","বৃহস্পতিবার","শুক্রবার","শনিবার"};
        Calendar c = Calendar.getInstance();
        headerSub.setText(days[c.get(Calendar.DAY_OF_WEEK)-1] + ", " + c.get(Calendar.DAY_OF_MONTH) + " "
            + Store.MONTHS[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR) + " • "
            + new java.text.SimpleDateFormat("hh:mm a", Locale.US).format(c.getTime())
            + " • Developer Redoan");
    }
    void quickAdd() {
        String[] items = {"বাজার যোগ করুন","জমা যোগ করুন","বাল্ক মিল এন্ট্রি","মিল এন্ট্রি","নোটিশ প্রকাশ","কেনাকাটার তালিকা","রিপোর্ট দেখুন"};
        String[] subs = {"আজকের বাজার খরচ","সদস্যের টাকা জমা","একসাথে সবার মিল","প্রতিদিনের মিল","সবাইকে জানান","বাজারের চেকলিস্ট","মাসের বিস্তারিত হিসাব"};
        String[] secs = {"bazaar","deposits","bulk","meals","notice","shopping","report"};
        int[] icons = {R.drawable.ic_cart, R.drawable.ic_wallet, R.drawable.ic_bolt, R.drawable.ic_restaurant,
            R.drawable.ic_campaign, R.drawable.ic_check, R.drawable.ic_chart};
        int[] colors = {0xFFEF6C00, 0xFF1565C0, 0xFFF9A825, primary(), 0xFFAD1457, 0xFF2E7D32, 0xFF6A1B9A};
        LinearLayout box = Sheets.header(this, "দ্রুত যোগ করুন", "কী যোগ করতে চান?");
        final Dialog[] ref = new Dialog[1];
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            box.addView(Sheets.optionRow(this, icons[i], colors[i], items[i], subs[i], false,
                v -> { if (ref[0] != null) ref[0].dismiss(); go(secs[idx]); }));
        }
        ref[0] = Sheets.show(this, box);
    }
    void undoDialog(String msg, String snapshot) {
        LinearLayout box = Sheets.header(this, msg, "ভুল হলে ফিরিয়ে আনতে পারবেন");
        Sheets.content(this, box, new Object[][]{
            {"ঠিক আছে", 1, null},
            {"ফিরিয়ে আনুন", 0, (Runnable) () -> {
                try { st.replace(snapshot); } catch (Exception ignored) {}
                toast("ফিরিয়ে আনা হয়েছে"); render();
            }}});
    }
    void memberProfile(Store.Row r) {
        LinearLayout v = Ui.col(this); v.setPadding(Ui.dp(this,22), Ui.dp(this,16), Ui.dp(this,22), Ui.dp(this,8));
        v.setGravity(Gravity.CENTER);
        v.addView(new Ui.Avatar(this, r.name, primary()));
        TextView t = Ui.text(this, r.name, 21, fg(), true); t.setGravity(Gravity.CENTER);
        Ui.margins(t, this, 0, 10, 0, 6); v.addView(t);
        String body = Exporter.monthLabel(month()) + " মাসের হিসাব\n"
            + "মিল: " + Ui.num(r.meals) + "  •  মিল বিল: " + Ui.taka(r.mealBill) + "\n"
            + "ফিক্সড: " + Ui.taka(r.fixed) + "  •  এক্সট্রা: " + Ui.taka(r.extra)
            + "  •  বিদ্যুৎ: " + Ui.taka(r.elec) + "\n"
            + "মোট বিল: " + Ui.taka(r.total) + "\nজমা: " + Ui.taka(r.deposit) + "\n"
            + "ব্যালেন্স: " + Ui.taka(r.balance) + (r.balance < 0 ? " (দিতে হবে)" : " (ফেরত পাবেন)");
        TextView m = Ui.text(this, body, 14, muted(), false); m.setGravity(Gravity.CENTER); v.addView(m);
        Sheets.content(this, v, new Object[][]{
            {"বন্ধ করুন", 1, null},
            {"রিমাইন্ডার শেয়ার", 0, (Runnable) () -> dueReminder(r)}});
    }
    void dueReminder(Store.Row r) {
        String text = "আসসালামু আলাইকুম " + r.name + ", " + Exporter.monthLabel(month())
            + " মাসের মেস হিসাব:\nমিল " + Ui.num(r.meals) + ", মোট বিল " + Ui.taka(r.total)
            + ", জমা " + Ui.taka(r.deposit) + "\n"
            + (r.balance < 0 ? "আপনার বকেয়া: " + Ui.taka(-r.balance) + " — অনুগ্রহ করে জমা দিন।"
                             : "আপনি ফেরত পাবেন: " + Ui.taka(r.balance) + "।")
            + "\n— " + st.setting("manager", "Developer Redoan");
        Exporter.share(this, text);
    }

    // ---------- shared widgets ----------
    LinearLayout cardView() {
        LinearLayout c = Ui.col(this); c.setBackground(Ui.roundStroke(card(), stroke(), 18, this));
        c.setElevation(Ui.dp(this, 3));
        c.setClickable(false); c.setFocusable(false); c.setPadding(Ui.dp(this,14), Ui.dp(this,12), Ui.dp(this,14), Ui.dp(this,12));
        Ui.margins(c, this, 0, 6, 0, 6); return c;
    }
    TextView h(String s) { TextView t = Ui.text(this, s, 17, fg(), true); Ui.margins(t, this, 2, 12, 0, 4); return t; }
    TextView label(String s) { TextView t = Ui.text(this, s, 13, muted(), false); Ui.margins(t, this, 0, 8, 0, 3); return t; }
    Button btn(String s, View.OnClickListener l) {
        Button b = new Button(this); b.setText(s); b.setTextColor(Color.WHITE); b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(new RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x55FFFFFF), Ui.round(primary(), 14, this), null));
        b.setAllCaps(false); b.setMinHeight(Ui.dp(this,52)); b.setStateListAnimator(null);
        b.setPadding(Ui.dp(this,14), Ui.dp(this,10), Ui.dp(this,14), Ui.dp(this,10));
        Ui.margins(b, this, 0, 8, 0, 4);
        if (l != null) b.setOnClickListener(v -> { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); l.onClick(v); });
        return b;
    }
    Button btnOutline(String s, View.OnClickListener l) {
        Button b = btn(s, l);
        b.setBackground(new RippleDrawable(
            android.content.res.ColorStateList.valueOf(alpha(primary(), 55)),
            Ui.roundStroke(card(), primary(), 14, this), null));
        b.setTextColor(primary()); return b;
    }
    Button btnDanger(String s, View.OnClickListener l) {
        Button b = btn(s, l);
        b.setBackground(new RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x55FFFFFF), Ui.round(0xFFC62828, 14, this), null));
        return b;
    }
    EditText input(String hint, String value, boolean number) {
        EditText e = new EditText(this); e.setHint(hint); e.setText(value);
        e.setTextColor(fg()); e.setHintTextColor(muted()); e.setTextSize(15);
        e.setBackground(Ui.roundStroke(dark() ? 0xFF2A2A2A : 0xFFF7F9F7, stroke(), 12, this));
        e.setPadding(Ui.dp(this,12), Ui.dp(this,10), Ui.dp(this,12), Ui.dp(this,10));
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setMinHeight(Ui.dp(this,52));
        e.setOnFocusChangeListener((v, has) -> { if (has && scroll != null)
            scroll.postDelayed(() -> scroll.smoothScrollTo(0, Math.max(0, v.getTop() - Ui.dp(this,120))), 250); });
        Ui.margins(e, this, 0, 3, 0, 3); return e;
    }
    PickerView spinner(List<String> items, int sel) { return new PickerView(this, items, sel); }
    PickerView picker(String title, List<String> items, int sel) {
        PickerView p = new PickerView(this, items, sel); p.title = title; return p;
    }
    double parse(EditText e) { try { return Double.parseDouble(e.getText().toString().trim()); } catch (Exception ex) { return 0; } }
    void confirm(String title, String msg, Runnable yes) {
        boolean danger = title.contains("মুছ") || title.contains("রিসেট");
        Sheets.confirm(this, title, msg, danger ? "মুছে ফেলুন" : "হ্যাঁ, করুন", danger, yes);
    }
    LinearLayout statCard(String title, String value, int iconRes, int color) {
        LinearLayout c = cardView(); c.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout top = Ui.row(this);
        LinearLayout badge = Ui.col(this); badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(alpha(color, 35), 12, this));
        badge.setLayoutParams(Ui.lp(Ui.dp(this,38), Ui.dp(this,38)));
        badge.addView(Ui.icon(this, iconRes, color, 22)); top.addView(badge);
        TextView t = Ui.text(this, title, 12, muted(), false); Ui.margins(t, this, 8, 0, 0, 0); top.addView(t);
        c.addView(top);
        TextView v = Ui.text(this, value, 19, fg(), true); Ui.margins(v, this, 0, 6, 0, 0); c.addView(v);
        return c;
    }
    void emptyNote(LinearLayout parent, String s) {
        TextView t = Ui.text(this, s, 14, muted(), false); t.setGravity(Gravity.CENTER);
        Ui.margins(t, this, 0, 16, 0, 16); parent.addView(t);
    }
    ImageButton smallIconBtn(int res, int tint, View.OnClickListener l) {
        ImageButton b = new ImageButton(this); b.setImageResource(res); b.setColorFilter(tint);
        b.setBackground(Ui.round(alpha(tint, 25), 10, this));
        b.setLayoutParams(Ui.lp(Ui.dp(this,44), Ui.dp(this,44))); Ui.margins(b, this, 6, 0, 0, 0);
        b.setOnClickListener(l); return b;
    }

    void render() {
        final int keepY = scroll == null ? 0 : scroll.getScrollY();
        if (!locked) { // keep shell state in sync after back navigation
            if (bottomNav != null) bottomNav.setVisibility(View.VISIBLE);
            if (fab != null) fab.setVisibility(View.VISIBLE);
        }
        buildBottomNav();
        content.removeAllViews();
        Map<String,String> titles = new HashMap<>();
        titles.put("dashboard","ড্যাশবোর্ড"); titles.put("meals","মিল"); titles.put("bulk","বাল্ক মিল");
        titles.put("bazaar","বাজার"); titles.put("fixed","ফিক্সড খরচ"); titles.put("deposits","জমা");
        titles.put("report","রিপোর্ট"); titles.put("history","ইতিহাস"); titles.put("notice","নোটিশ");
        titles.put("export","এক্সপোর্ট"); titles.put("electricity","বিদ্যুৎ বিল"); titles.put("settings","সেটিংস");
        titles.put("more","আরো"); titles.put("pdfpreview","রিপোর্ট প্রিভিউ"); titles.put("shopping","কেনাকাটার তালিকা"); titles.put("about","সম্পর্কে");
        headerTitle.setText(titles.containsKey(section) ? titles.get(section) : "মেস ম্যানেজার");
        switch (section) {
            case "dashboard": dashboard(); break;
            case "meals": meals(); break;
            case "bulk": bulk(); break;
            case "bazaar": bazaar(); break;
            case "more": more(); break;
            case "pdfpreview": pdfPreview(); break;
            default: Sections2.render(this); break;
        }
        if (!section.equals(lastRenderedSection)) {
            content.setAlpha(0f); content.setTranslationY(Ui.dp(this, 14));
            content.animate().alpha(1f).translationY(0).setDuration(260).start();
        } else { content.setAlpha(1f); content.setTranslationY(0); }
        lastRenderedSection = section;
        // in-place refresh (add/edit/delete/search/month) keeps scroll position
        if (scroll != null) scroll.post(() -> scroll.scrollTo(0, keepY));
        positionFab();
    }

    void showWelcome() {
        LinearLayout v = Ui.col(this); v.setGravity(Gravity.CENTER); v.setPadding(Ui.dp(this,24), Ui.dp(this,20), Ui.dp(this,24), Ui.dp(this,8));
        ImageView icon = new ImageView(this); icon.setImageResource(R.mipmap.ic_launcher);
        icon.setLayoutParams(Ui.lp(Ui.dp(this,84), Ui.dp(this,84))); v.addView(icon);
        TextView t = Ui.text(this, "স্বাগতম!", 24, fg(), true); t.setGravity(Gravity.CENTER); Ui.margins(t,this,0,12,0,4); v.addView(t);
        TextView m = Ui.text(this, "মেস ম্যানেজারে স্বাগতম। ডিসেম্বর 2026-এর হিসাব আগে থেকেই দেওয়া আছে — মিল, বাজার, ফিক্সড আর এক্সট্রা সহ। জমা যোগ করলেই ব্যালেন্স মিলে যাবে।\n\nDeveloper Redoan", 14, muted(), false);
        m.setGravity(Gravity.CENTER); v.addView(m);
        Sheets.content(this, v, new Object[][]{{"শুরু করুন", 0, null}});
    }
    void showLock() {
        locked = true; clearNavHistory();
        content.removeAllViews(); bottomNav.setVisibility(View.GONE);
        if (fab != null) fab.setVisibility(View.GONE);
        LinearLayout c = cardView(); c.setGravity(Gravity.CENTER);
        c.addView(Ui.icon(this, R.drawable.ic_lock, primary(), 48));
        TextView t = Ui.text(this, "পাসওয়ার্ড দিন", 20, fg(), true); t.setGravity(Gravity.CENTER); Ui.margins(t,this,0,10,0,4); c.addView(t);
        EditText pw = input("পাসওয়ার্ড", "", false);
        pw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD); c.addView(pw);
        CheckBox remember = new CheckBox(this); remember.setText("পাসওয়ার্ড ৩ দিন মনে রাখো"); remember.setTextColor(fg()); c.addView(remember);
        c.addView(btn("প্রবেশ করুন", v -> {
            if (pw.getText().toString().equals(st.setting("password", ""))) {
                if (remember.isChecked()) getSharedPreferences("ui", MODE_PRIVATE).edit()
                    .putLong("rememberUntil", System.currentTimeMillis() + 3L*24*3600*1000).apply();
                locked = false; bottomNav.setVisibility(View.VISIBLE); if (fab != null) fab.setVisibility(View.VISIBLE); st.log("লগইন করা হয়েছে"); render();
            } else toast("পাসওয়ার্ড ভুল!");
        }));
        content.addView(c);
    }
    void showActivity() {
        JSONArray a = st.root.optJSONArray("activity");
        StringBuilder sb = new StringBuilder();
        if (a != null) for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i);
            if (o != null) sb.append(o.optString("time")).append("\n").append(o.optString("text")).append("\n\n"); }
        if (sb.length() == 0) sb.append("কোনো অ্যাক্টিভিটি নেই");
        LinearLayout box = Sheets.header(this, "অ্যাক্টিভিটি লগ", "সাম্প্রতিক সব কাজের ইতিহাস");
        box.addView(Ui.text(this, sb.toString(), 14, fg(), false));
        Sheets.content(this, box, new Object[][]{{"বন্ধ করুন", 0, null}});
    }

    // ---------- Dashboard ----------
    void dashboard() {
        String m = month();
        double bazaar = st.bazaarTotal(m), fixed = st.fixedTotal(m), dep = st.depositsTotal(m);
        double meals = st.totalMeals(m), rate = st.mealRate(m);
        double extra = 0; for (double v : st.perMember("extra", m, "month").values()) extra += v;
        double elec = 0; for (double v : st.electricityShares(m).values()) elec += v;
        String most = ""; double mostV = -1;
        for (Map.Entry<String,Double> e : st.memberMeals(m).entrySet()) if (e.getValue() > mostV) { mostV = e.getValue(); most = e.getKey(); }
        LinearLayout r1 = Ui.row(this);
        LinearLayout c1 = statCard("বাজার খরচ", Ui.taka(bazaar), R.drawable.ic_cart, 0xFFEF6C00);
        LinearLayout c2 = statCard("মোট মিল", Ui.num(meals) + (mostV > 0 ? " (" + most + ")" : ""), R.drawable.ic_restaurant, primary());
        Ui.margins(c1, this, 0, 6, 6, 6); Ui.margins(c2, this, 6, 6, 0, 6);
        r1.addView(c1); r1.addView(c2); content.addView(r1);
        LinearLayout r2 = Ui.row(this);
        LinearLayout c3 = statCard("মোট জমা", Ui.taka(dep), R.drawable.ic_wallet, 0xFF1565C0);
        LinearLayout c4 = statCard("মিল রেট", "৳" + String.format(Locale.US, "%.2f", rate), R.drawable.ic_chart, 0xFF6A1B9A);
        Ui.margins(c3, this, 0, 6, 6, 6); Ui.margins(c4, this, 6, 6, 0, 6);
        r2.addView(c3); r2.addView(c4); content.addView(r2);
        double due = bazaar + fixed + extra + elec - dep;
        LinearLayout banner = cardView();
        banner.setBackground(Ui.round(due > 0 ? 0xFFC62828 : primary(), 16, this));
        TextView bt = Ui.text(this, due > 0 ? "মোট বকেয়া: " + Ui.taka(due) : "সব হিসাব মিলে গেছে", 17, Color.WHITE, true);
        banner.addView(bt);
        banner.addView(Ui.text(this, Store.MONTHS[selMonth-1] + " " + selYear + " • ফিক্সড " + Ui.taka(fixed) + " • এক্সট্রা " + Ui.taka(extra), 12, 0xFFE8F5E9, false));
        content.addView(banner);
        // charts
        content.addView(h("খরচের বিশ্লেষণ"));
        LinearLayout chartCard = cardView();
        LinearLayout chartRow = Ui.row(this);
        chartRow.addView(new Ui.Donut(this, new double[]{bazaar, fixed, extra + elec},
            new int[]{0xFFEF6C00, primary(), 0xFF6A1B9A}, Ui.taka(bazaar+fixed+extra+elec), fg()));
        LinearLayout legend = Ui.col(this); legend.setLayoutParams(Ui.weight()); Ui.margins(legend, this, 12, 0, 0, 0);
        legend.addView(legendRow(0xFFEF6C00, "বাজার " + Ui.taka(bazaar)));
        legend.addView(legendRow(primary(), "ফিক্সড " + Ui.taka(fixed)));
        legend.addView(legendRow(0xFF6A1B9A, "এক্সট্রা/বিদ্যুৎ " + Ui.taka(extra+elec)));
        chartRow.addView(legend); chartCard.addView(chartRow); content.addView(chartCard);
        content.addView(h("দৈনিক বাজার ট্রেন্ড"));
        LinearLayout trendCard = cardView();
        double[] daily = new double[31];
        JSONArray bz = st.root.optJSONArray("bazaar");
        if (bz != null) for (int i = 0; i < bz.length(); i++) { JSONObject o = bz.optJSONObject(i);
            if (o != null && o.optString("date").startsWith(m)) {
                try { int d = Integer.parseInt(o.optString("date").substring(8,10)); if (d >= 1 && d <= 31) daily[d-1] += o.optDouble("amount"); } catch (Exception ignored) {} } }
        trendCard.addView(new Ui.Bars(this, daily, primary(), muted())); content.addView(trendCard);
        // highlights + comparison + budget
        double budget = st.settings()==null?0:st.settings().optDouble("budget",0);
        double spent = bazaar + fixed + extra + elec;
        String pm = selMonth==1 ? Store.mk(selYear-1,12) : Store.mk(selYear, selMonth-1);
        double prevSpent = st.bazaarTotal(pm)+st.fixedTotal(pm);
        String mostDep=""; double mostDepV=-1;
        for (Map.Entry<String,Double> e : st.perMember("deposits", m, "date").entrySet())
            if (e.getValue()>mostDepV){mostDepV=e.getValue();mostDep=e.getKey();}
        Store.Row topSpender=null;
        for (Store.Row r0 : st.report(m)) if (topSpender==null||r0.total>topSpender.total) topSpender=r0;
        content.addView(h("হাইলাইটস"));
        LinearLayout hl = cardView();
        hl.addView(Ui.text(this, "সবচেয়ে বেশি মিল: " + most + " (" + Ui.num(Math.max(mostV,0)) + ")"
            + "\nসবচেয়ে বেশি জমা: " + (mostDepV>0? mostDep+" ("+Ui.taka(mostDepV)+")" : "—")
            + "\nগড় মিল/সদস্য: " + Ui.num(st.members().isEmpty()?0:meals/st.members().size())
            + "  •  গড় বিল/সদস্য: " + Ui.taka(st.members().isEmpty()?0:spent/st.members().size())
            + "\nসর্বোচ্চ বিল: " + (topSpender==null?"—":topSpender.name+" ("+Ui.taka(topSpender.total)+")")
            + "\nগত মাসের তুলনায় খরচ: " + (prevSpent<=0? "তথ্য নেই" :
                (spent>=prevSpent? "▲ "+Ui.taka(spent-prevSpent)+" বেশি" : "▼ "+Ui.taka(prevSpent-spent)+" কম")
                + " (গত মাস "+Ui.taka(prevSpent)+")"), 13, fg(), false));
        content.addView(hl);
        content.addView(h("বাজেট ট্র্যাকার"));
        LinearLayout bc = cardView();
        if (budget > 0) {
            bc.addView(Ui.text(this, "বাজেট " + Ui.taka(budget) + " • খরচ " + Ui.taka(spent)
                + " • বাকি " + Ui.taka(budget-spent), 14, fg(), true));
            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(100); pb.setProgress((int)Math.min(100, spent*100/budget));
            pb.getProgressDrawable().setColorFilter(spent>budget?0xFFC62828:primary(), PorterDuff.Mode.SRC_IN);
            Ui.margins(pb, this, 0, 8, 0, 4); bc.addView(pb);
            if (spent > budget) bc.addView(Ui.text(this, "বাজেট ছাড়িয়ে গেছে!", 13, 0xFFC62828, true));
        } else bc.addView(Ui.text(this, "এই মাসের বাজেট সেট করা নেই", 13, muted(), false));
        bc.addView(btnOutline("বাজেট সেট করুন", v -> {
            EditText in = input("মাসিক বাজেট (টাকা)", budget>0?Ui.num(budget):"", true);
            LinearLayout wrap = Sheets.header(this, "মাসিক বাজেট", "এই মাসে সর্বোচ্চ কত খরচ করতে চান");
            wrap.addView(in);
            Sheets.content(this, wrap, new Object[][]{
                {"বাতিল", 1, null},
                {"সেভ করুন", 0, (Runnable) () -> { st.putSetting("budget", parse(in)); toast("বাজেট সেভ হয়েছে"); render(); }}});
        }));
        content.addView(bc);
        // member meal comparison (includes direct-entry totals)
        content.addView(h("সদস্যদের মিল তুলনা"));
        LinearLayout mc2 = cardView();
        List<String> mnames = st.members(); String[] ml = mnames.toArray(new String[0]);
        double[] mv = new double[ml.length]; Map<String,Double> mmMap = st.memberMeals(m);
        for (int i=0;i<ml.length;i++) mv[i]=mmMap.containsKey(ml[i])?mmMap.get(ml[i]):0;
        mc2.addView(new Ui.HBars(this, ml, mv, primary(), muted()));
        content.addView(mc2);
        content.addView(h("মিল রেট ট্রেন্ড (শেষ ৬ মাস)"));
        LinearLayout rc = cardView();
        double[] rates = new double[6];
        for (int i=5;i>=0;i--) { int mm2=selMonth-i, yy=selYear;
            while (mm2<=0){mm2+=12;yy--;} rates[5-i]=st.mealRate(Store.mk(yy,mm2)); }
        rc.addView(new Ui.Bars(this, rates, 0xFF6A1B9A, muted()));
        rc.addView(Ui.text(this, "বর্তমান মিল রেট: ৳" + String.format(Locale.US,"%.2f",rate), 12, muted(), false));
        content.addView(rc);
        // notices
        JSONArray notices = st.root.optJSONArray("notices");
        if (notices != null && notices.length() > 0) {
            content.addView(h("নোটিশ"));
            for (int i = 0; i < Math.min(3, notices.length()); i++) { JSONObject o = notices.optJSONObject(i); if (o == null) continue;
                LinearLayout nc = cardView();
                nc.addView(Ui.text(this, o.optString("title"), 15, fg(), true));
                nc.addView(Ui.text(this, o.optString("message"), 13, muted(), false));
                content.addView(nc); }
        }
        content.addView(h("সদস্যদের হিসাব"));
        EditText search = input("সদস্য খুঁজুন...", memberSearch, false);
        content.addView(search);
        LinearLayout memberList = Ui.col(this); content.addView(memberList);
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence c,int a,int b,int d) {}
            public void onTextChanged(CharSequence c,int a,int b,int d) {
                memberSearch = c.toString(); fillMembers(memberList, m); }
            public void afterTextChanged(android.text.Editable e) {}
        });
        fillMembers(memberList, m);
        content.addView(h("সাম্প্রতিক কার্যক্রম"));
        LinearLayout ac = cardView();
        JSONArray act = st.root.optJSONArray("activity");
        if (act == null || act.length() == 0) emptyNote(ac, "কোনো কার্যক্রম নেই");
        else for (int i = 0; i < Math.min(5, act.length()); i++) { JSONObject o = act.optJSONObject(i); if (o == null) continue;
            LinearLayout row = Ui.row(this); Ui.margins(row, this, 0, 4, 0, 4);
            row.addView(Ui.icon(this, R.drawable.ic_history, primary(), 18));
            TextView t = Ui.text(this, o.optString("text") + "  •  " + o.optString("time"), 12, muted(), false);
            Ui.margins(t, this, 8, 0, 0, 0); row.addView(t); ac.addView(row); }
        content.addView(ac);
        TextView foot = Ui.text(this, "মেস ম্যানেজার v24.0 • Developer Redoan", 11, muted(), false);
        foot.setGravity(Gravity.CENTER); Ui.margins(foot, this, 0, 14, 0, 0); content.addView(foot);
    }
    void fillMembers(LinearLayout parent, String m) {
        parent.removeAllViews();
        int[] avatarColors = {0xFF1B7A43,0xFF1565C0,0xFF6A1B9A,0xFFAD1457,0xFFEF6C00,0xFF00838F};
        int idx = 0; boolean any=false;
        for (Store.Row r : st.report(m)) {
            if (!memberSearch.trim().isEmpty() && !r.name.contains(memberSearch.trim())) { idx++; continue; }
            any=true;
            LinearLayout c = cardView();
            LinearLayout row = Ui.row(this);
            row.addView(new Ui.Avatar(this, r.name, avatarColors[idx++ % avatarColors.length]));
            LinearLayout mid = Ui.col(this); mid.setLayoutParams(Ui.weight()); Ui.margins(mid, this, 12, 0, 0, 0);
            mid.addView(Ui.text(this, r.name, 16, fg(), true));
            mid.addView(Ui.text(this, "মিল " + Ui.num(r.meals) + " • মিল বিল " + Ui.taka(r.mealBill) + " • জমা " + Ui.taka(r.deposit), 12, muted(), false));
            row.addView(mid);
            LinearLayout right = Ui.col(this); right.setGravity(Gravity.END);
            right.addView(Ui.text(this, Ui.taka(Math.abs(r.balance)), 16, r.balance < 0 ? 0xFFC62828 : primary(), true));
            right.addView(Ui.text(this, r.balance < 0 ? "দিতে হবে" : "ফেরত পাবেন", 11, muted(), false));
            row.addView(right); c.addView(row);
            final Store.Row fr = r;
            c.setOnClickListener(v -> memberProfile(fr));
            parent.addView(c);
        }
        if (!any) { LinearLayout e = cardView(); emptyNote(e, "কোনো সদস্য পাওয়া যায়নি"); parent.addView(e); }
    }
    LinearLayout legendRow(int color, String s) {
        LinearLayout r = Ui.row(this); Ui.margins(r, this, 0, 5, 0, 5);
        View dot = new View(this); dot.setBackground(Ui.round(color, 6, this));
        dot.setLayoutParams(Ui.lp(Ui.dp(this,12), Ui.dp(this,12))); r.addView(dot);
        TextView t = Ui.text(this, s, 13, fg(), false); Ui.margins(t, this, 8, 0, 0, 0); r.addView(t); return r;
    }

    // ---------- More ----------
    void more() {
        String[][] items = {
            {"bulk","বাল্ক মিল","একসাথে সবার মিল এন্ট্রি"},{"fixed","ফিক্সড খরচ","ভাড়া, ইন্টারনেট, এক্সট্রা বিল"},
            {"report","রিপোর্ট","বিস্তারিত হিসাব, PDF, শেয়ার"},{"history","ইতিহাস","বন্ধ করা মাসের হিসাব"},
            {"notice","নোটিশ","নোটিশ প্রকাশ ও শেয়ার"},{"export","এক্সপোর্ট","PDF / Excel / ছবি"},
            {"electricity","বিদ্যুৎ বিল","রিডিং ও ডিভাইস অনুযায়ী ভাগ"},{"shopping","কেনাকাটার তালিকা","বাজারের চেকলিস্ট"},
            {"settings","সেটিংস","সদস্য, থিম, পাসওয়ার্ড, ব্যাকআপ"},{"about","সম্পর্কে","Developer Redoan"}};
        int[] icons = {R.drawable.ic_bolt, R.drawable.ic_receipt, R.drawable.ic_chart, R.drawable.ic_history,
            R.drawable.ic_campaign, R.drawable.ic_export, R.drawable.ic_electric, R.drawable.ic_check,
            R.drawable.ic_settings, R.drawable.ic_people};
        int[] colors = {0xFFEF6C00,0xFF1565C0,primary(),0xFF6A1B9A,0xFFAD1457,0xFF00838F,0xFFF9A825,0xFF2E7D32,0xFF37474F,0xFFB8860B};
        for (int i = 0; i < items.length; i += 2) {
            LinearLayout row = Ui.row(this);
            for (int j = i; j < Math.min(i+2, items.length); j++) {
                LinearLayout c = cardView();
                c.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                Ui.margins(c, this, j == i ? 0 : 6, 6, j == i ? 6 : 0, 6);
                LinearLayout badge = Ui.col(this); badge.setGravity(Gravity.CENTER);
                badge.setBackground(Ui.round(alpha(colors[j], 35), 14, this));
                badge.setLayoutParams(Ui.lp(Ui.dp(this,48), Ui.dp(this,48)));
                badge.addView(Ui.icon(this, icons[j], colors[j], 26)); c.addView(badge);
                TextView t = Ui.text(this, items[j][1], 16, fg(), true); Ui.margins(t, this, 0, 8, 0, 2); c.addView(t);
                c.addView(Ui.text(this, items[j][2], 12, muted(), false));
                final String sec = items[j][0];
                c.setOnClickListener(v -> go(sec));
                row.addView(c);
            }
            content.addView(row);
        }
    }

    // ---------- Meals ----------
    String dateStr(int day) { return String.format(Locale.US, "%04d-%02d-%02d", selYear, selMonth, day); }
    void loadMealState() {
        mealState.clear();
        JSONObject meals = st.root.optJSONObject("meals");
        JSONObject day = meals == null ? null : meals.optJSONObject(dateStr(mealDay));
        for (String n : st.members()) {
            JSONObject e = day == null ? null : day.optJSONObject(n);
            if (e != null && !e.has("direct")) mealState.put(n, new int[]{e.optInt("b"), e.optInt("l"), e.optInt("d")});
            else mealState.put(n, new int[]{0,0,0});
        }
    }
    void meals() {
        if (!dateStr(mealDay).equals(mealLoadedFor)) { loadMealState(); mealLoadedFor = dateStr(mealDay); }
        for (String n : st.members()) if (!mealState.containsKey(n)) mealState.put(n, new int[]{0,0,0});
        mealState.keySet().retainAll(st.members());
        content.addView(h("তারিখ বেছে নিন"));
        HorizontalScrollView hsv = new HorizontalScrollView(this); hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = Ui.row(this);
        JSONObject mealsObj = st.root.optJSONObject("meals");
        for (int d = 1; d <= 31; d++) {
            boolean has = mealsObj != null && mealsObj.has(dateStr(d));
            boolean sel = d == mealDay;
            TextView chip = Ui.text(this, String.valueOf(d) + (has ? " •" : ""), 14, sel ? Color.WHITE : fg(), sel);
            chip.setGravity(Gravity.CENTER); chip.setPadding(Ui.dp(this,12), Ui.dp(this,8), Ui.dp(this,12), Ui.dp(this,8));
            chip.setBackground(Ui.roundStroke(sel ? primary() : card(), stroke(), 12, this));
            Ui.margins(chip, this, 3, 4, 3, 4);
            final int day = d;
            chip.setOnClickListener(v -> { mealDay = day; mealLoadedFor = null; render(); });
            chips.addView(chip);
        }
        hsv.addView(chips); content.addView(hsv);
        LinearLayout info = cardView();
        info.addView(Ui.text(this, dateStr(mealDay) + " — সকাল ০.৫ • দুপুর ১ • রাত ০.৫ • ডাবল = দ্বিগুণ", 13, muted(), false));
        JSONObject dayObj = mealsObj == null ? null : mealsObj.optJSONObject(dateStr(mealDay));
        boolean direct = false;
        if (dayObj != null) { Iterator<String> it = dayObj.keys();
            while (it.hasNext()) { JSONObject e = dayObj.optJSONObject(it.next()); if (e != null && e.has("direct")) direct = true; } }
        if (direct) info.addView(Ui.text(this, "এই তারিখে সরাসরি মিল সংখ্যা এন্ট্রি আছে (বাল্ক পেজ থেকে বদলানো যাবে)", 13, 0xFFEF6C00, true));
        content.addView(info);
        LinearLayout mhelpers = Ui.row(this);
        Button allYes = btnOutline("সবাই হ্যাঁ", v -> {
            for (String n : st.members()) mealState.put(n, new int[]{1,1,1}); render(); });
        allYes.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(allYes, this, 0, 4, 4, 4); mhelpers.addView(allYes);
        Button allNo = btnOutline("সবাই না", v -> {
            for (String n : st.members()) mealState.put(n, new int[]{0,0,0}); render(); });
        allNo.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(allNo, this, 4, 4, 0, 4); mhelpers.addView(allNo);
        content.addView(mhelpers);
        String[] slots = {"সকাল","দুপুর","রাত"};
        String[] states = {"না","হ্যাঁ","ডাবল"};
        for (String name : st.members()) {
            LinearLayout c = cardView();
            c.addView(Ui.text(this, name, 15, fg(), true));
            LinearLayout row = Ui.row(this);
            for (int s = 0; s < 3; s++) {
                LinearLayout colL = Ui.col(this); colL.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                Ui.margins(colL, this, s == 0 ? 0 : 4, 4, s == 2 ? 0 : 4, 0);
                TextView lt = Ui.text(this, slots[s], 11, muted(), false); lt.setGravity(Gravity.CENTER); colL.addView(lt);
                int cur = mealState.get(name)[s];
                TextView b = Ui.text(this, states[cur], 13, cur == 0 ? muted() : Color.WHITE, true);
                b.setGravity(Gravity.CENTER); b.setPadding(0, Ui.dp(this,8), 0, Ui.dp(this,8));
                b.setBackground(Ui.roundStroke(cur == 0 ? card() : cur == 1 ? primary() : 0xFFEF6C00, stroke(), 10, this));
                final int slot = s;
                b.setOnClickListener(v -> { int nv = (mealState.get(name)[slot] + 1) % 3; mealState.get(name)[slot] = nv;
                    b.setText(states[nv]); b.setTextColor(nv == 0 ? muted() : Color.WHITE);
                    b.setBackground(Ui.roundStroke(nv == 0 ? card() : nv == 1 ? primary() : 0xFFEF6C00, stroke(), 10, this));
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); });
                colL.addView(b); row.addView(colL);
            }
            c.addView(row); content.addView(c);
        }
        content.addView(btn("মিল সেভ করুন", v -> {
            try { JSONObject mealsO = st.root.optJSONObject("meals");
                JSONObject day = new JSONObject();
                for (String n : st.members()) { int[] s = mealState.get(n);
                    if (s[0] + s[1] + s[2] > 0) day.put(n, new JSONObject().put("b",s[0]).put("l",s[1]).put("d",s[2])); }
                if (day.length() == 0) mealsO.remove(dateStr(mealDay)); else mealsO.put(dateStr(mealDay), day);
                st.log(dateStr(mealDay) + " মিল সেভ করা হয়েছে"); toast("মিল সেভ হয়েছে ✓ " + Store.MONTHS[selMonth-1] + " " + selYear); mealLoadedFor = dateStr(mealDay); render();
            } catch (Exception ignored) {}
        }));
        content.addView(btnDanger("এই তারিখের মিল মুছুন", v -> confirm("মুছবেন?", dateStr(mealDay) + " এর মিল মুছে যাবে", () -> {
            JSONObject mealsO = st.root.optJSONObject("meals"); if (mealsO != null) mealsO.remove(dateStr(mealDay));
            st.log(dateStr(mealDay) + " মিল মোছা হয়েছে"); render();
        })));
        content.addView(btnOutline("মিল রিপোর্ট শেয়ার / PDF", v -> {
            StringBuilder sb = new StringBuilder("মিল রিপোর্ট — " + Exporter.monthLabel(month()) + "\n");
            for (Map.Entry<String,Double> e : st.memberMeals(month()).entrySet())
                sb.append(e.getKey()).append(": ").append(Ui.num(e.getValue())).append(" মিল\n");
            sb.append("মোট: ").append(Ui.num(st.totalMeals(month()))).append(" মিল\nDeveloper Redoan");
            Exporter.share(this, sb.toString());
        }));
        content.addView(btnOutline("লাইভ মিল লিংক", v -> showLiveMealLink()));
        LinearLayout mealExp = Ui.row(this);
        Button mpdf = btnOutline("মিল রিপোর্ট PDF", v ->
            openPdfPreview(month(), st.setting("manager","Developer Redoan")));
        mpdf.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(mpdf, this, 0, 4, 4, 4); mealExp.addView(mpdf);
        Button mpng = btnOutline("মিল রিপোর্ট ছবি", v ->
            Exporter.png(this, st, month(), st.setting("manager","Developer Redoan")));
        mpng.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(mpng, this, 4, 4, 0, 4); mealExp.addView(mpng);
        content.addView(mealExp);
        content.addView(h("সকল তারিখের সারাংশ"));
        LinearLayout sum = cardView();
        boolean any = false;
        if (mealsObj != null) {
            List<String> dates = new ArrayList<>();
            Iterator<String> it = mealsObj.keys(); while (it.hasNext()) { String d = it.next(); if (d.startsWith(month())) dates.add(d); }
            Collections.sort(dates);
            for (String d : dates) { any = true;
                JSONObject day = mealsObj.optJSONObject(d); double tot = 0; StringBuilder who = new StringBuilder();
                if (day != null) { Iterator<String> ms = day.keys();
                    while (ms.hasNext()) { String n = ms.next(); JSONObject e = day.optJSONObject(n); if (e == null) continue;
                        double val = e.has("direct") ? e.optDouble("direct") : Store.slot(e.optInt("b"))*0.5 + Store.slot(e.optInt("l")) + Store.slot(e.optInt("d"))*0.5;
                        tot += val; who.append(n).append("(").append(Ui.num(val)).append(") "); } }
                LinearLayout row = Ui.row(this); Ui.margins(row, this, 0, 5, 0, 5);
                LinearLayout mid = Ui.col(this); mid.setLayoutParams(Ui.weight());
                mid.addView(Ui.text(this, d + " — মোট " + Ui.num(tot) + " মিল", 14, fg(), true));
                mid.addView(Ui.text(this, who.toString(), 11, muted(), false));
                row.addView(mid);
                row.addView(smallIconBtn(R.drawable.ic_delete, 0xFFC62828, v -> confirm("মুছবেন?", d + " এর মিল মুছে যাবে", () -> {
                    mealsObj.remove(d); st.log(d + " মিল মোছা হয়েছে"); render(); })));
                sum.addView(row);
            }
        }
        if (!any) emptyNote(sum, "কোনো মিল এন্ট্রি নেই");
        content.addView(sum);
    }

    void showLiveMealLink() {
        String url = "meal.html?m=" + selMonth + "&y=" + selYear;
        StringBuilder sb = new StringBuilder();
        sb.append("লাইভ মিল — ").append(Exporter.monthLabel(month())).append("\n");
        for (Map.Entry<String,Double> e : st.memberMeals(month()).entrySet())
            sb.append(e.getKey()).append(": ").append(Ui.num(e.getValue())).append(" মিল\n");
        sb.append("মোট: ").append(Ui.num(st.totalMeals(month()))).append(" মিল\n");
        sb.append("লিংক: ").append(url).append("\nDeveloper Redoan");
        LinearLayout v = Sheets.header(this, "লাইভ মিল লিংক", "সবাই এই লিংকে মিল দেখতে পারবে");
        TextView link = Ui.text(this, url, 16, primary(), true); Ui.margins(link, this, 0, 6, 0, 8); v.addView(link);
        ScrollView sv = new ScrollView(this);
        sv.addView(Ui.text(this, sb.toString(), 13, fg(), false));
        sv.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this,180)));
        v.addView(sv);
        Sheets.content(this, v, new Object[][]{
            {"বন্ধ করুন", 1, null},
            {"শেয়ার", 1, (Runnable) () -> Exporter.share(this, sb.toString())},
            {"লিংক কপি", 0, (Runnable) () -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("meal link", url));
                toast("লিংক কপি হয়েছে");
            }}});
    }

    // ---------- Bulk ----------
    void loadBulk(String date) {
        bulkDate = date; bulkState.clear(); bulkDirect.clear();
        JSONObject meals = st.root.optJSONObject("meals");
        JSONObject day = meals == null ? null : meals.optJSONObject(date);
        for (String n : st.members()) {
            JSONObject e = day == null ? null : day.optJSONObject(n);
            if (e != null && e.has("direct")) { bulkDirect.put(n, Ui.num(e.optDouble("direct"))); bulkState.put(n, new int[]{0,0,0}); }
            else if (e != null) { bulkState.put(n, new int[]{e.optInt("b"), e.optInt("l"), e.optInt("d")}); bulkDirect.put(n, ""); }
            else { bulkState.put(n, new int[]{1,1,1}); bulkDirect.put(n, ""); }
        }
    }
    double bulkMemberTotal(String n) {
        String d = bulkDirect.get(n);
        if (d != null && !d.trim().isEmpty()) { try { return Double.parseDouble(d.trim()); } catch (Exception e) { return 0; } }
        int[] s = bulkState.get(n); if (s == null) return 0;
        return Store.slot(s[0])*0.5 + Store.slot(s[1]) + Store.slot(s[2])*0.5;
    }
    void bulk() {
        if (bulkDate == null || !bulkDate.startsWith(month())) loadBulk(dateStr(1));
        for (String n : st.members()) {
            if (!bulkState.containsKey(n)) bulkState.put(n, new int[]{0,0,0});
            if (!bulkDirect.containsKey(n)) bulkDirect.put(n, "");
        }
        bulkState.keySet().retainAll(st.members());
        bulkDirect.keySet().retainAll(st.members());
        content.addView(h("বাল্ক মিল এন্ট্রি"));
        LinearLayout c = cardView();
        c.addView(label("তারিখ"));
        LinearLayout dateRow = Ui.row(this);
        EditText date = input("2026-12-01", bulkDate, false); date.setLayoutParams(Ui.weight());
        dateRow.addView(date);
        Button pick = btnOutline("তারিখ বাছুন", v -> {
            int y = selYear, mo = selMonth, d = 1;
            try { String[] p = date.getText().toString().trim().split("-");
                y = Integer.parseInt(p[0]); mo = Integer.parseInt(p[1]); d = Integer.parseInt(p[2]); } catch (Exception ignored) {}
            Sheets.date(this, y, mo, d, (yy, mm, dd) -> {
                String nd = String.format(Locale.US, "%04d-%02d-%02d", yy, mm, dd);
                loadBulk(nd); render();
            });
        });
        Ui.margins(pick, this, 8, 3, 0, 3); dateRow.addView(pick); c.addView(dateRow);
        c.addView(Ui.text(this, "সকাল ০.৫ • দুপুর ১ • রাত ০.৫ • ডাবল = দ্বিগুণ। সরাসরি সংখ্যা দিলে সেটাই গণনা হবে।", 12, muted(), false));
        // helpers
        LinearLayout helpers = Ui.row(this);
        String[] helperLabels = {"সব হ্যাঁ","সব না","সব ডাবল"};
        for (int i = 0; i < 3; i++) {
            final int val = i == 0 ? 1 : i == 1 ? 0 : 2;
            Button hb = btnOutline(helperLabels[i], v -> {
                for (String n : st.members()) { bulkState.put(n, new int[]{val,val,val}); bulkDirect.put(n, ""); }
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); render();
            });
            hb.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Ui.margins(hb, this, i==0?0:4, 8, i==2?0:4, 4); helpers.addView(hb);
        }
        c.addView(helpers);
        EditText search = input("সদস্য খুঁজুন...", bulkSearch, false); c.addView(search);
        LinearLayout listBox = Ui.col(this); c.addView(listBox);
        TextView preview = Ui.text(this, "", 15, primary(), true);
        Ui.margins(preview, this, 0, 10, 0, 4);
        Runnable updatePreview = () -> {
            double tot = 0; int cnt = 0;
            for (String n : st.members()) { double t = bulkMemberTotal(n); tot += t; if (t > 0) cnt++; }
            preview.setText("মোট প্রিভিউ: " + Ui.num(tot) + " মিল (" + cnt + " জন) — " + bulkDate);
        };
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence ch,int a,int b,int d) {}
            public void onTextChanged(CharSequence ch,int a,int b,int d) {
                bulkSearch = ch.toString(); fillBulk(listBox, updatePreview); }
            public void afterTextChanged(android.text.Editable e) {}
        });
        fillBulk(listBox, updatePreview);
        c.addView(preview); updatePreview.run();
        c.addView(btn("বাল্ক মিল সেভ করুন", v -> {
            String d = date.getText().toString().trim();
            if (!d.matches("\\d{4}-\\d{2}-\\d{2}")) { toast("তারিখ ঠিকমতো দিন (YYYY-MM-DD)"); return; }
            double tot = 0; int cnt = 0;
            for (String n : st.members()) { double t = bulkMemberTotal(n); tot += t; if (t > 0) cnt++; }
            if (cnt == 0) { toast("কারো মিল দেওয়া হয়নি"); return; }
            final double ftot = tot; final int fcnt = cnt;
            confirm("বাল্ক মিল সেভ করবেন?", d + " — মোট " + Ui.num(ftot) + " মিল, " + fcnt + " জন", () -> {
                try { JSONObject day = new JSONObject();
                    for (String n : st.members()) {
                        String dv = bulkDirect.get(n);
                        if (dv != null && !dv.trim().isEmpty())
                            day.put(n, new JSONObject().put("direct", Double.parseDouble(dv.trim())));
                        else { int[] s = bulkState.get(n);
                            if (s[0]+s[1]+s[2] > 0) day.put(n, new JSONObject().put("b",s[0]).put("l",s[1]).put("d",s[2])); }
                    }
                    st.root.optJSONObject("meals").put(d, day);
                    switchToDateMonth(d); bulkDate = d;
                    st.log(d + " বাল্ক মিল সেভ (" + Ui.num(ftot) + " মিল)");
                    toast("বাল্ক মিল সেভ হয়েছে ✓ মোট " + Ui.num(ftot) + " মিল");
                    render();
                } catch (Exception ex) { toast("সেভ হয়নি: " + ex.getMessage()); }
            });
        }));
        content.addView(c);
        // entries list
        content.addView(h("এই মাসের এন্ট্রি"));
        LinearLayout list = cardView(); boolean any = false;
        JSONObject mealsObj = st.root.optJSONObject("meals");
        if (mealsObj != null) {
            List<String> dates = new ArrayList<>();
            Iterator<String> it = mealsObj.keys(); while (it.hasNext()) { String d = it.next(); if (d.startsWith(month())) dates.add(d); }
            Collections.sort(dates);
            for (String d : dates) { any = true;
                JSONObject day = mealsObj.optJSONObject(d); double tot = 0;
                if (day != null) { Iterator<String> ms = day.keys();
                    while (ms.hasNext()) { JSONObject e = day.optJSONObject(ms.next()); if (e == null) continue;
                        tot += e.has("direct") ? e.optDouble("direct")
                            : Store.slot(e.optInt("b"))*0.5 + Store.slot(e.optInt("l")) + Store.slot(e.optInt("d"))*0.5; } }
                LinearLayout row = Ui.row(this); Ui.margins(row, this, 0, 5, 0, 5);
                TextView t = Ui.text(this, d + " — " + Ui.num(tot) + " মিল", 14, fg(), true);
                t.setLayoutParams(Ui.weight()); row.addView(t);
                row.addView(smallIconBtn(R.drawable.ic_edit, primary(), v -> {
                    loadBulk(d); toast(d + " এডিটের জন্য লোড হয়েছে"); render(); scroll.scrollTo(0,0);
                }));
                row.addView(smallIconBtn(R.drawable.ic_delete, 0xFFC62828, v -> confirm("মুছবেন?", d + " এর এন্ট্রি মুছে যাবে", () -> {
                    String snap = st.root.toString();
                    mealsObj.remove(d); st.log(d + " মিল এন্ট্রি মোছা হয়েছে"); render();
                    undoDialog(d + " এর এন্ট্রি মুছে গেছে", snap);
                })));
                list.addView(row);
            }
        }
        if (!any) emptyNote(list, "কোনো এন্ট্রি নেই");
        content.addView(list);
    }
    void fillBulk(LinearLayout parent, Runnable updatePreview) {
        parent.removeAllViews();
        String[] slots = {"সকাল","দুপুর","রাত"};
        String[] states = {"না","হ্যাঁ","ডাবল"};
        boolean any = false;
        for (String name : st.members()) {
            if (!bulkSearch.trim().isEmpty() && !name.contains(bulkSearch.trim())) continue;
            any = true;
            LinearLayout mc = Ui.col(this);
            mc.setBackground(Ui.roundStroke(dark() ? 0xFF262626 : 0xFFF7FAF7, stroke(), 14, this));
            mc.setPadding(Ui.dp(this,12), Ui.dp(this,10), Ui.dp(this,12), Ui.dp(this,10));
            Ui.margins(mc, this, 0, 5, 0, 5);
            LinearLayout head = Ui.row(this);
            TextView nt = Ui.text(this, name, 15, fg(), true); nt.setLayoutParams(Ui.weight()); head.addView(nt);
            TextView tot = Ui.text(this, Ui.num(bulkMemberTotal(name)) + " মিল", 13, primary(), true);
            head.addView(tot); mc.addView(head);
            final EditText[] directRef = new EditText[1];
            for (int s = 0; s < 3; s++) {
                LinearLayout row = Ui.row(this); Ui.margins(row, this, 0, 4, 0, 0);
                TextView lt = Ui.text(this, slots[s], 12, muted(), false);
                lt.setLayoutParams(Ui.lp(Ui.dp(this,52), ViewGroup.LayoutParams.WRAP_CONTENT)); row.addView(lt);
                TextView[] chips = new TextView[3];
                for (int k = 0; k < 3; k++) {
                    TextView chip = Ui.text(this, states[k], 13, fg(), true);
                    chip.setGravity(Gravity.CENTER); chip.setPadding(0, Ui.dp(this,9), 0, Ui.dp(this,9));
                    chip.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    Ui.margins(chip, this, k==0?0:3, 0, k==2?0:3, 0);
                    chips[k] = chip; row.addView(chip);
                }
                final int slot = s;
                Runnable paint = () -> {
                    int cur = bulkState.get(name)[slot];
                    for (int k = 0; k < 3; k++) {
                        boolean sel = k == cur;
                        chips[k].setTextColor(sel ? Color.WHITE : muted());
                        chips[k].setBackground(Ui.roundStroke(
                            sel ? (k==0 ? 0xFF9E9E9E : k==1 ? primary() : 0xFFEF6C00) : card(), stroke(), 10, this));
                    }
                };
                paint.run();
                for (int k = 0; k < 3; k++) { final int val = k;
                    chips[k].setOnClickListener(v -> {
                        bulkState.get(name)[slot] = val; bulkDirect.put(name, "");
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        if (directRef[0] != null && directRef[0].getText().length() > 0)
                            directRef[0].setText(""); // watcher updates totals live
                        paint.run(); tot.setText(Ui.num(bulkMemberTotal(name)) + " মিল");
                        updatePreview.run();
                    });
                }
                mc.addView(row);
            }
            LinearLayout drow = Ui.row(this); Ui.margins(drow, this, 0, 6, 0, 0);
            TextView dl = Ui.text(this, "সরাসরি সংখ্যা", 12, muted(), false);
            dl.setLayoutParams(Ui.lp(Ui.dp(this,86), ViewGroup.LayoutParams.WRAP_CONTENT)); drow.addView(dl);
            EditText de = input("যেমন: 43.5", bulkDirect.get(name) == null ? "" : bulkDirect.get(name), true);
            directRef[0] = de;
            de.setLayoutParams(Ui.weight());
            de.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence ch,int a,int b,int d) {}
                public void onTextChanged(CharSequence ch,int a,int b,int d) {
                    bulkDirect.put(name, ch.toString());
                    tot.setText(Ui.num(bulkMemberTotal(name)) + " মিল"); updatePreview.run(); }
                public void afterTextChanged(android.text.Editable e) {}
            });
            drow.addView(de); mc.addView(drow);
            parent.addView(mc);
        }
        if (!any) emptyNote(parent, "কোনো সদস্য পাওয়া যায়নি");
    }

    String previewMonth = null, previewBy = "Developer Redoan";
    void openPdfPreview(String monthKey, String by) { previewMonth = monthKey; previewBy = by; go("pdfpreview"); }
    void pdfPreview() {
        String m = previewMonth == null ? month() : previewMonth;
        content.addView(Ui.text(this, Exporter.monthLabel(m) + " — প্রিভিউ দেখে তারপর ডাউনলোড করুন", 14, muted(), false));
        LinearLayout page = cardView(); page.setPadding(Ui.dp(this,6),Ui.dp(this,6),Ui.dp(this,6),Ui.dp(this,6));
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(Exporter.reportBitmap(st, m, previewBy, 1190, 1684));
        iv.setAdjustViewBounds(true); iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        page.addView(iv); content.addView(page);
        content.addView(btn("PDF ডাউনলোড করুন", v -> Exporter.pdf(this, st, m, previewBy)));
        LinearLayout row = Ui.row(this);
        Button sh = btnOutline("শেয়ার", v -> Exporter.sharePdf(this, st, m, previewBy));
        sh.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(sh,this,0,4,4,4); row.addView(sh);
        Button pr = btnOutline("প্রিন্ট", v -> Exporter.printPdf(this, st, m, previewBy));
        pr.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(pr,this,4,4,0,4); row.addView(pr); content.addView(row);
        content.addView(btnOutline("ফিরে যান", v -> onBackPressed()));
    }
    // ---------- Bazaar ----------
    void bazaar() {
        LinearLayout c = cardView();
        c.addView(Ui.text(this, "বাজার যোগ করুন", 16, fg(), true));
        c.addView(label("বিবরণ")); EditText desc = input("যেমন: চাল, ডাল, তেল", "", false); c.addView(desc);
        c.addView(label("টাকা")); EditText amt = input("টাকার পরিমাণ", "", true); c.addView(amt);
        c.addView(label("তারিখ")); EditText date = input("2026-12-01", Store.today().startsWith(month()) ? Store.today() : dateStr(1), false);
        c.addView(dateField(date));
        TextView bazaarPreview = Ui.text(this, "", 13, primary(), true);
        Ui.margins(bazaarPreview, this, 0, 6, 0, 0); c.addView(bazaarPreview);
        Runnable updBazaar = () -> {
            double a2 = parse(amt); String d2 = date.getText().toString().trim();
            String mk = d2.length() >= 7 ? d2.substring(0,7) : month();
            bazaarPreview.setText(a2 > 0
                ? "যোগ হলে " + Exporter.monthLabel(mk) + " মোট বাজার হবে: "
                    + Ui.taka(st.bazaarTotal(mk) + a2) + "  •  মিল রেট বদলে যাবে"
                : "টাকা লিখলেই মোট বাজার লাইভ দেখাবে");
        };
        onText(amt, updBazaar); onText(date, updBazaar); updBazaar.run();
        c.addView(btn("বাজার যোগ করুন", v -> {
            double a = parse(amt); String d = date.getText().toString().trim();
            if (a <= 0 || d.length() != 10) { toast("টাকা ও তারিখ ঠিকমতো দিন"); return; }
            String receipt = "MKT-" + (100000 + new Random().nextInt(900000));
            try { st.root.optJSONArray("bazaar").put(new JSONObject()
                .put("desc", desc.getText().toString().trim().isEmpty() ? "বাজার" : desc.getText().toString().trim())
                .put("amount", a).put("date", d).put("receipt", receipt)); } catch (Exception ignored) {}
            switchToDateMonth(d);
            st.log("বাজার যোগ: " + Ui.taka(a) + " (" + receipt + ")");
            render(); // list + total update instantly, then receipt on top
            showReceipt(desc.getText().toString(), a, d, receipt);
        }));
        content.addView(c);
        LinearLayout total = cardView(); total.setBackground(Ui.round(primary(), 16, this));
        total.addView(Ui.text(this, "মোট বাজার (" + Store.MONTHS[selMonth-1] + " " + selYear + "): " + Ui.taka(st.bazaarTotal(month())), 16, Color.WHITE, true));
        content.addView(total);
        content.addView(h("বাজারের তালিকা"));
        EditText bsearch = input("বাজার খুঁজুন...", bazaarSearch, false); content.addView(bsearch);
        LinearLayout list = cardView();
        bsearch.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence ch,int a,int b,int d) {}
            public void onTextChanged(CharSequence ch,int a,int b,int d) {
                bazaarSearch = ch.toString(); fillBazaar(list); }
            public void afterTextChanged(android.text.Editable e) {}
        });
        fillBazaar(list);
        content.addView(list);
    }
    void fillBazaar(LinearLayout list) {
        list.removeAllViews();
        boolean any = false;
        JSONArray arr = st.root.optJSONArray("bazaar");
        if (arr != null) for (int i = arr.length() - 1; i >= 0; i--) { JSONObject o = arr.optJSONObject(i);
            if (o == null || !o.optString("date").startsWith(month())) continue;
            String q = bazaarSearch.trim();
            if (!q.isEmpty() && !(o.optString("desc").contains(q) || o.optString("date").contains(q)
                || o.optString("receipt").contains(q) || Ui.num(o.optDouble("amount")).contains(q))) continue;
            any = true;
            LinearLayout row = Ui.row(this); Ui.margins(row, this, 0, 6, 0, 6);
            LinearLayout badge = Ui.col(this); badge.setGravity(Gravity.CENTER);
            badge.setBackground(Ui.round(alpha(0xFFEF6C00, 35), 12, this));
            badge.setLayoutParams(Ui.lp(Ui.dp(this,40), Ui.dp(this,40)));
            badge.addView(Ui.icon(this, R.drawable.ic_cart, 0xFFEF6C00, 22)); row.addView(badge);
            LinearLayout mid = Ui.col(this); mid.setLayoutParams(Ui.weight()); Ui.margins(mid, this, 10, 0, 0, 0);
            mid.addView(Ui.text(this, o.optString("desc"), 15, fg(), true));
            mid.addView(Ui.text(this, o.optString("date") + " • " + o.optString("receipt"), 11, muted(), false));
            row.addView(mid);
            row.addView(Ui.text(this, Ui.taka(o.optDouble("amount")), 15, fg(), true));
            final int idx = i;
            row.addView(smallIconBtn(R.drawable.ic_delete, 0xFFC62828, v -> confirm("মুছবেন?", "এই বাজার এন্ট্রি মুছে যাবে", () -> {
                String snap = st.root.toString();
                arr.remove(idx); st.log("বাজার এন্ট্রি মোছা হয়েছে"); render();
                undoDialog("বাজার এন্ট্রি মুছে গেছে", snap); })));
            list.addView(row);
        }
        if (!any) emptyNote(list, "কোনো বাজার এন্ট্রি নেই");
    }
    void showReceipt(String desc, double amt, String date, String receipt) {
        LinearLayout v = Ui.col(this); v.setGravity(Gravity.CENTER);
        v.setPadding(Ui.dp(this,24), Ui.dp(this,18), Ui.dp(this,24), Ui.dp(this,8));
        v.addView(Ui.icon(this, R.drawable.ic_receipt, primary(), 44));
        TextView t = Ui.text(this, "বাজার রসিদ", 20, fg(), true); t.setGravity(Gravity.CENTER); Ui.margins(t,this,0,8,0,6); v.addView(t);
        String body = "রসিদ নম্বর: " + receipt + "\nবিবরণ: " + (desc.trim().isEmpty() ? "বাজার" : desc)
            + "\nটাকা: " + Ui.taka(amt) + "\nতারিখ: " + date
            + "\nমোট বাজার: " + Ui.taka(st.bazaarTotal(month())) + "\n\nDeveloper Redoan";
        TextView m = Ui.text(this, body, 14, muted(), false); m.setGravity(Gravity.CENTER); v.addView(m);
        Sheets.content(this, v, new Object[][]{
            {"শেয়ার", 1, (Runnable) () -> Exporter.share(this, body)},
            {"ঠিক আছে", 0, null}});
    }

    // SAF results for backup/restore
    static final int REQ_EXPORT = 41, REQ_IMPORT = 42;
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (req == REQ_EXPORT) {
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    os.write(st.root.toString(2).getBytes("UTF-8")); }
                toast("ব্যাকআপ সেভ হয়েছে"); st.log("JSON ব্যাকআপ নেওয়া হয়েছে");
            } else if (req == REQ_IMPORT) {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(getContentResolver().openInputStream(uri), "UTF-8"))) {
                    String line; while ((line = br.readLine()) != null) sb.append(line); }
                st.replace(sb.toString()); st.log("JSON ব্যাকআপ রিস্টোর করা হয়েছে");
                toast("রিস্টোর হয়েছে"); recreate();
            }
        } catch (Exception e) { toast("হয়নি: " + e.getMessage()); }
    }
}
