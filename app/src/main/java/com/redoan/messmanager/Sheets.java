package com.redoan.messmanager;

import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Professional bottom-sheet dialogs: rounded top, drag handle, slide-up. */
public class Sheets {
    // Registry of currently-open sheets so Back can close the top one only.
    private static final java.util.Deque<Dialog> OPEN = new java.util.ArrayDeque<>();
    static boolean dismissTop() {
        while (!OPEN.isEmpty()) {
            Dialog top = OPEN.peek();
            if (top != null && top.isShowing()) { top.dismiss(); return true; }
            OPEN.pop();
        }
        return false;
    }
    public interface Pick { void onPick(int index); }
    public interface DatePick { void onPick(int y, int m, int d); }

    static GradientDrawable topRound(MainActivity a) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(a.card());
        float r = Ui.dp(a, 26);
        g.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});
        return g;
    }
    /** ScrollView that never exceeds a fraction of the screen height. */
    static class CappedScroll extends ScrollView {
        final int maxH;
        CappedScroll(MainActivity a, int maxH) { super(a); this.maxH = maxH; }
        protected void onMeasure(int w, int h) {
            int cap = MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST);
            super.onMeasure(w, cap);
        }
    }
    static Dialog show(MainActivity a, View content) {
        Dialog d = new Dialog(a, android.R.style.Theme_Translucent_NoTitleBar);
        d.setCancelable(true);              // back press closes
        d.setCanceledOnTouchOutside(true);  // dim-area tap closes
        d.setOnKeyListener((dlg, code, ev) -> {
            if (code == KeyEvent.KEYCODE_BACK && ev.getAction() == KeyEvent.ACTION_UP) {
                dlg.dismiss(); return true;
            }
            return false;
        });
        FrameLayout wrap = new FrameLayout(a);
        wrap.setBackgroundColor(0x66000000);
        wrap.setOnClickListener(v -> d.dismiss());
        int screenH = a.getResources().getDisplayMetrics().heightPixels;
        LinearLayout sheet = Ui.col(a);
        sheet.setBackground(topRound(a));
        // bottom padding gets nav-bar inset added below; base 16dp
        sheet.setPadding(Ui.dp(a,20), Ui.dp(a,6), Ui.dp(a,20), Ui.dp(a,16));
        sheet.setClickable(true);
        sheet.setOnClickListener(v -> {}); // taps on sheet never fall through to dim
        // top bar: drag handle (center) + always-visible close (✕) button (right).
        // Dragging this bar down dismisses the sheet.
        FrameLayout topBar = new FrameLayout(a);
        topBar.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a,48)));
        View handle = new View(a);
        handle.setBackground(Ui.round(a.dark() ? 0xFF555555 : 0xFFD5DDD5, 3, a));
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(Ui.dp(a,44), Ui.dp(a,5));
        hp.gravity = Gravity.CENTER; handle.setLayoutParams(hp); topBar.addView(handle);
        ImageButton close = new ImageButton(a);
        close.setImageResource(R.drawable.ic_close);
        close.setColorFilter(a.fg());
        close.setContentDescription("বন্ধ করুন");
        close.setBackground(new RippleDrawable(
            android.content.res.ColorStateList.valueOf(a.alpha(a.primary(), 60)),
            Ui.round(a.dark() ? 0xFF333333 : 0xFFEEF2EE, 24, a), null));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(Ui.dp(a,48), Ui.dp(a,48));
        cp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        close.setLayoutParams(cp);
        close.setPadding(Ui.dp(a,12), Ui.dp(a,12), Ui.dp(a,12), Ui.dp(a,12));
        close.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); d.dismiss();
        });
        topBar.addView(close);
        final float[] dragStart = {-1f};
        topBar.setOnTouchListener((v, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragStart[0] = ev.getRawY(); return true;
                case MotionEvent.ACTION_MOVE:
                    if (dragStart[0] >= 0) {
                        float dy = Math.max(0, ev.getRawY() - dragStart[0]);
                        sheet.setTranslationY(dy);
                        wrap.setBackgroundColor(Color.argb(
                            (int) Math.max(30, 102 - dy / 4), 0, 0, 0));
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float dy = dragStart[0] < 0 ? 0 : ev.getRawY() - dragStart[0];
                    dragStart[0] = -1f;
                    if (dy > Ui.dp(a, 90)) { d.dismiss(); }
                    else {
                        wrap.setBackgroundColor(0x66000000);
                        sheet.animate().translationY(0).setDuration(180).start();
                    }
                    return true;
                default: return false;
            }
        });
        sheet.addView(topBar);
        // content scrolls inside a capped area so the sheet can never
        // exceed ~85% of the screen or get clipped at the bottom
        int maxContent = (int)(screenH * 0.85f) - Ui.dp(a, 60);
        CappedScroll sv = new CappedScroll(a, Math.max(Ui.dp(a,180), maxContent));
        sv.setVerticalScrollBarEnabled(false);
        sv.setFillViewport(true);
        sv.setClipToPadding(false);
        sv.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        content.setLayoutParams(new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sv.addView(content);
        sheet.addView(sv, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM;
        sheet.setLayoutParams(lp);
        wrap.addView(sheet);
        // keep sheet content clear of the gesture/navigation bar
        wrap.setOnApplyWindowInsetsListener((v, insets) -> {
            int bottom = insets.getSystemWindowInsetBottom();
            sheet.setPadding(sheet.getPaddingLeft(), sheet.getPaddingTop(),
                sheet.getPaddingRight(), Ui.dp(a,16) + bottom);
            return insets;
        });
        d.setContentView(wrap);
        Window w = d.getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            if (android.os.Build.VERSION.SDK_INT >= 30) w.setDecorFitsSystemWindows(false);
        }
        sheet.setVisibility(View.INVISIBLE);
        OPEN.push(d);
        d.setOnDismissListener(dlg -> OPEN.remove(d));
        d.show();
        // animate from the sheet's real measured height, always ending at 0
        sheet.post(() -> {
            int hgt = sheet.getHeight();
            sheet.setTranslationY(hgt > 0 ? hgt : Ui.dp(a, 320));
            sheet.setAlpha(0f);
            sheet.setVisibility(View.VISIBLE);
            sheet.animate().translationY(0).alpha(1f).setDuration(280)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .withEndAction(() -> { sheet.setTranslationY(0); sheet.setAlpha(1f); })
                .start();
        });
        return d;
    }
    static LinearLayout header(MainActivity a, String title, String sub) {
        LinearLayout box = Ui.col(a);
        TextView t = Ui.text(a, title, 19, a.fg(), true); box.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = Ui.text(a, sub, 13, a.muted(), false);
            Ui.margins(s, a, 0, 3, 0, 8); box.addView(s);
        } else Ui.margins(t, a, 0, 0, 0, 8);
        return box;
    }
    static LinearLayout optionRow(MainActivity a, int iconRes, int color, String title,
                                  String sub, boolean selected, View.OnClickListener l) {
        LinearLayout row = Ui.row(a);
        row.setPadding(Ui.dp(a,12), Ui.dp(a,10), Ui.dp(a,12), Ui.dp(a,10));
        Ui.margins(row, a, 0, 3, 0, 3);
        row.setMinimumHeight(Ui.dp(a,56));
        GradientDrawable bg = Ui.roundStroke(selected ? a.alpha(a.primary(), 30) : a.card(),
            selected ? a.primary() : a.stroke(), 16, a);
        row.setBackground(new RippleDrawable(
            android.content.res.ColorStateList.valueOf(a.alpha(a.primary(), 60)), bg, null));
        if (iconRes != 0) {
            LinearLayout badge = Ui.col(a); badge.setGravity(Gravity.CENTER);
            badge.setBackground(Ui.round(a.alpha(color, 38), 13, a));
            badge.setLayoutParams(Ui.lp(Ui.dp(a,44), Ui.dp(a,44)));
            badge.addView(Ui.icon(a, iconRes, color, 24)); row.addView(badge);
        }
        LinearLayout mid = Ui.col(a); mid.setLayoutParams(Ui.weight());
        Ui.margins(mid, a, iconRes != 0 ? 12 : 2, 0, 0, 0);
        TextView t = Ui.text(a, title, 15, a.fg(), selected); t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END); mid.addView(t);
        if (sub != null && !sub.isEmpty()) mid.addView(Ui.text(a, sub, 12, a.muted(), false));
        row.addView(mid);
        if (selected) row.addView(Ui.icon(a, R.drawable.ic_check, a.primary(), 24));
        row.setOnClickListener(v -> { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); l.onClick(v); });
        return row;
    }
    static void picker(MainActivity a, String title, String sub, List<String> items,
                       int[] icons, int[] colors, int selected, Pick cb) {
        LinearLayout box = header(a, title, sub);
        final Dialog[] ref = new Dialog[1];
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            int icon = icons != null && i < icons.length ? icons[i] : 0;
            int color = colors != null && i < colors.length ? colors[i] : a.primary();
            box.addView(optionRow(a, icon, color, items.get(i), null, i == selected,
                v -> { if (ref[0] != null) ref[0].dismiss(); cb.onPick(idx); }));
        }
        ref[0] = show(a, box);
    }
    static void confirm(MainActivity a, String title, String msg, String yesLabel,
                        boolean danger, Runnable yes) {
        LinearLayout box = header(a, title, msg);
        LinearLayout row = Ui.row(a); Ui.margins(row, a, 0, 10, 0, 0);
        final Dialog[] ref = new Dialog[1];
        Button no = a.btnOutline("বাতিল", v -> { if (ref[0] != null) ref[0].dismiss(); });
        no.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(no, a, 0, 0, 5, 0); row.addView(no);
        Button ok = danger ? a.btnDanger(yesLabel, null) : a.btn(yesLabel, null);
        ok.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Ui.margins(ok, a, 5, 0, 0, 0);
        ok.setOnClickListener(v -> { if (ref[0] != null) ref[0].dismiss(); yes.run(); });
        row.addView(ok); box.addView(row);
        ref[0] = show(a, box);
    }
    /** Custom content sheet with action buttons. buttons: label, style(0 primary,1 outline,2 danger), action */
    static Dialog content(MainActivity a, View body, Object[][] buttons) {
        LinearLayout box = Ui.col(a); box.addView(body);
        final Dialog[] ref = new Dialog[1];
        if (buttons != null && buttons.length > 0) {
            LinearLayout row = Ui.row(a); Ui.margins(row, a, 0, 14, 0, 0);
            for (int i = 0; i < buttons.length; i++) {
                String label = (String) buttons[i][0];
                int style = (Integer) buttons[i][1];
                final Runnable act = (Runnable) buttons[i][2];
                Button b = style == 2 ? a.btnDanger(label, null)
                    : style == 1 ? a.btnOutline(label, null) : a.btn(label, null);
                b.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                Ui.margins(b, a, i == 0 ? 0 : 5, 0, i == buttons.length - 1 ? 0 : 5, 0);
                b.setOnClickListener(v -> { if (ref[0] != null) ref[0].dismiss(); if (act != null) act.run(); });
                row.addView(b);
            }
            box.addView(row);
        }
        ref[0] = show(a, box);
        return ref[0];
    }
    static void monthYear(MainActivity a, int year, int month, DatePick cb) {
        final int[] y = {year};
        LinearLayout box = header(a, "মাস বেছে নিন", "কোন মাসের হিসাব দেখবেন");
        LinearLayout stepper = Ui.row(a); stepper.setGravity(Gravity.CENTER);
        Ui.margins(stepper, a, 0, 2, 0, 10);
        TextView yearTv = Ui.text(a, String.valueOf(y[0]), 20, a.fg(), true);
        yearTv.setGravity(Gravity.CENTER); yearTv.setLayoutParams(Ui.weight());
        Button prev = a.btnOutline("‹", v -> { if (y[0] > 2024) { y[0]--; yearTv.setText(String.valueOf(y[0])); } });
        Button next = a.btnOutline("›", v -> { if (y[0] < 2028) { y[0]++; yearTv.setText(String.valueOf(y[0])); } });
        prev.setLayoutParams(Ui.lp(Ui.dp(a,52), Ui.dp(a,48)));
        next.setLayoutParams(Ui.lp(Ui.dp(a,52), Ui.dp(a,48)));
        Ui.margins(prev, a, 0, 0, 0, 0); Ui.margins(next, a, 0, 0, 0, 0);
        stepper.addView(prev); stepper.addView(yearTv); stepper.addView(next);
        box.addView(stepper);
        final Dialog[] ref = new Dialog[1];
        for (int r = 0; r < 4; r++) {
            LinearLayout row = Ui.row(a);
            for (int c = 0; c < 3; c++) {
                int m = r * 3 + c + 1;
                boolean sel = m == month && y[0] == year;
                TextView chip = Ui.text(a, Store.MONTHS[m - 1], 15, sel ? Color.WHITE : a.fg(), sel);
                chip.setGravity(Gravity.CENTER);
                chip.setMinHeight(Ui.dp(a,52));
                chip.setPadding(Ui.dp(a,4), Ui.dp(a,10), Ui.dp(a,4), Ui.dp(a,10));
                chip.setBackground(new RippleDrawable(
                    android.content.res.ColorStateList.valueOf(a.alpha(a.primary(), 70)),
                    Ui.roundStroke(sel ? a.primary() : a.card(), sel ? a.primary() : a.stroke(), 16, a), null));
                chip.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                Ui.margins(chip, a, c == 0 ? 0 : 4, 4, c == 2 ? 0 : 4, 4);
                final int fm = m;
                chip.setOnClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    if (ref[0] != null) ref[0].dismiss(); cb.onPick(y[0], fm, 1);
                });
                row.addView(chip);
            }
            box.addView(row);
        }
        ref[0] = show(a, box);
    }
    static void date(MainActivity a, int year, int month, int day, DatePick cb) {
        final int[] y = {year}, m = {month};
        LinearLayout box = header(a, "তারিখ বেছে নিন", null);
        LinearLayout gridBox = Ui.col(a);
        final Dialog[] ref = new Dialog[1];
        Runnable[] build = new Runnable[1];
        build[0] = () -> {
            gridBox.removeAllViews();
            LinearLayout stepper = Ui.row(a); stepper.setGravity(Gravity.CENTER);
            Ui.margins(stepper, a, 0, 0, 0, 8);
            TextView title = Ui.text(a, Store.MONTHS[m[0]-1] + " " + y[0], 18, a.fg(), true);
            title.setGravity(Gravity.CENTER); title.setLayoutParams(Ui.weight());
            Button prev = a.btnOutline("‹", v -> { m[0]--; if (m[0] < 1) { m[0] = 12; y[0]--; } build[0].run(); });
            Button next = a.btnOutline("›", v -> { m[0]++; if (m[0] > 12) { m[0] = 1; y[0]++; } build[0].run(); });
            prev.setLayoutParams(Ui.lp(Ui.dp(a,52), Ui.dp(a,48)));
            next.setLayoutParams(Ui.lp(Ui.dp(a,52), Ui.dp(a,48)));
            Ui.margins(prev, a, 0, 0, 0, 0); Ui.margins(next, a, 0, 0, 0, 0);
            stepper.addView(prev); stepper.addView(title); stepper.addView(next);
            gridBox.addView(stepper);
            String[] wd = {"রবি","সোম","মঙ্গল","বুধ","বৃহ","শুক্র","শনি"};
            LinearLayout wrow = Ui.row(a);
            for (String s : wd) {
                TextView t = Ui.text(a, s, 12, a.muted(), true); t.setGravity(Gravity.CENTER);
                t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                wrow.addView(t);
            }
            gridBox.addView(wrow);
            Calendar cal = Calendar.getInstance(); cal.set(y[0], m[0]-1, 1);
            int firstDow = cal.get(Calendar.DAY_OF_WEEK) - 1;
            int days = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
            Calendar today = Calendar.getInstance();
            int cell = 0;
            LinearLayout row = null;
            for (int i = 0; i < firstDow + days; i++) {
                if (cell % 7 == 0) { row = Ui.row(a); gridBox.addView(row); }
                cell++;
                if (i < firstDow) {
                    View sp = new View(a);
                    sp.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(a,48), 1f));
                    row.addView(sp); continue;
                }
                int d = i - firstDow + 1;
                boolean sel = y[0] == year && m[0] == month && d == day;
                boolean isToday = y[0] == today.get(Calendar.YEAR)
                    && m[0] == today.get(Calendar.MONTH) + 1 && d == today.get(Calendar.DAY_OF_MONTH);
                TextView chip = Ui.text(a, String.valueOf(d), 15, sel ? Color.WHITE : a.fg(), sel || isToday);
                chip.setGravity(Gravity.CENTER);
                chip.setBackground(new RippleDrawable(
                    android.content.res.ColorStateList.valueOf(a.alpha(a.primary(), 70)),
                    Ui.roundStroke(sel ? a.primary() : a.card(),
                        isToday && !sel ? a.primary() : a.stroke(), 24, a), null));
                chip.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(a,48), 1f));
                Ui.margins(chip, a, 2, 3, 2, 3);
                final int fd = d;
                chip.setOnClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    if (ref[0] != null) ref[0].dismiss(); cb.onPick(y[0], m[0], fd);
                });
                row.addView(chip);
            }
            while (cell % 7 != 0) {
                View sp = new View(a);
                sp.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(a,48), 1f));
                if (row != null) row.addView(sp); cell++;
            }
        };
        build[0].run();
        box.addView(gridBox);
        ref[0] = show(a, box);
    }
}

/** Professional picker field replacing dropdown: tap opens bottom sheet. */
class PickerView extends LinearLayout {
    List<String> items; int selected; String title = "বেছে নিন";
    TextView valueTv; Sheets.Pick listener;
    PickerView(MainActivity a, List<String> items, int sel) {
        super(a); this.items = items;
        selected = Math.max(0, Math.min(sel, Math.max(0, items.size() - 1)));
        setOrientation(HORIZONTAL); setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(Ui.dp(a,52));
        setPadding(Ui.dp(a,14), Ui.dp(a,10), Ui.dp(a,10), Ui.dp(a,10));
        setBackground(new RippleDrawable(
            android.content.res.ColorStateList.valueOf(a.alpha(a.primary(), 55)),
            Ui.roundStroke(a.dark() ? 0xFF2A2A2A : 0xFFF7F9F7, a.stroke(), 14, a), null));
        valueTv = Ui.text(a, items.isEmpty() ? "—" : items.get(selected), 15, a.fg(), false);
        valueTv.setLayoutParams(Ui.weight());
        valueTv.setMaxLines(1); valueTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        addView(valueTv);
        ImageView chev = Ui.icon(a, R.drawable.ic_more, a.muted(), 20);
        chev.setRotation(90);
        addView(chev);
        Ui.margins(this, a, 0, 3, 0, 3);
        setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            if (items.isEmpty()) { a.toast("কোনো অপশন নেই"); return; }
            Sheets.picker(a, title, null, items, null, null, selected, idx -> {
                selected = idx; valueTv.setText(items.get(idx));
                if (listener != null) listener.onPick(idx);
            });
        });
    }
    int getSelectedItemPosition() { return selected; }
    void setOnPickListener(Sheets.Pick l) { listener = l; }
}
