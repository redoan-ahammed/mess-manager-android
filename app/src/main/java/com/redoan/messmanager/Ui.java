package com.redoan.messmanager;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Ui {
    public static float FONT_SCALE = 1f;
    public static int FONT_FAMILY = 0; // 0 default,1 serif,2 monospace,3 sans-light
    public static Typeface typeface(boolean bold) {
        Typeface base = FONT_FAMILY==1 ? Typeface.SERIF : FONT_FAMILY==2 ? Typeface.MONOSPACE
            : FONT_FAMILY==3 ? Typeface.create("sans-serif-light", Typeface.NORMAL) : Typeface.DEFAULT;
        return bold ? Typeface.create(base, Typeface.BOLD) : base;
    }
    public static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    public static String taka(double v) { return "৳" + String.format(Locale.US, "%,.0f", v); }
    public static String num(double v) { return v == Math.floor(v) ? String.format(Locale.US, "%.0f", v) : String.format(Locale.US, "%.1f", v); }

    public static GradientDrawable round(int color, float radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(c, radiusDp)); return g;
    }
    public static GradientDrawable roundStroke(int color, int stroke, float radiusDp, Context c) {
        GradientDrawable g = round(color, radiusDp, c); g.setStroke(dp(c, 1), stroke); return g;
    }
    public static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
    public static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    public static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c); t.setText(s); t.setTextSize(size * FONT_SCALE); t.setTextColor(color);
        t.setTypeface(typeface(bold));
        t.setLineSpacing(0, 1.15f);
        return t;
    }
    public static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    public static LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); }
    public static void margins(View v, Context c, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) v.getLayoutParams();
        if (p == null) p = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(dp(c,l), dp(c,t), dp(c,r), dp(c,b)); v.setLayoutParams(p);
    }
    public static ImageView icon(Context c, int res, int tint, int sizeDp) {
        ImageView iv = new ImageView(c); iv.setImageResource(res); iv.setColorFilter(tint);
        iv.setLayoutParams(lp(dp(c,sizeDp), dp(c,sizeDp))); return iv;
    }
    public static class Donut extends View {
        double[] vals; int[] colors; String center; int textColor;
        public Donut(Context c, double[] v, int[] col, String center, int tc) { super(c); vals=v; colors=col; this.center=center; textColor=tc; }
        protected void onMeasure(int w, int h) { int s = dp(getContext(), 150); setMeasuredDimension(s, s); }
        protected void onDraw(Canvas cv) {
            float size = Math.min(getWidth(), getHeight()); float pad = dp(getContext(), 14);
            RectF rect = new RectF(pad, pad, size-pad, size-pad);
            double total = 0; for (double v : vals) total += v;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(getContext(), 20));
            if (total <= 0) { p.setColor(0xFFBDBDBD); cv.drawArc(rect, 0, 360, false, p); }
            else { float start = -90;
                for (int i = 0; i < vals.length; i++) { if (vals[i] <= 0) continue;
                    float sweep = (float)(360 * vals[i] / total); p.setColor(colors[i]);
                    cv.drawArc(rect, start, sweep - 2, false, p); start += sweep; } }
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG); tp.setColor(textColor); tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(dp(getContext(), 13)); tp.setTypeface(Typeface.DEFAULT_BOLD);
            cv.drawText(center, size/2, size/2 + dp(getContext(),5), tp);
        }
    }
    public static class Bars extends View {
        double[] vals; int color, textColor;
        public Bars(Context c, double[] v, int col, int tc) { super(c); vals=v; color=col; textColor=tc; }
        protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), dp(getContext(), 120)); }
        protected void onDraw(Canvas cv) {
            double max = 0; for (double v : vals) max = Math.max(max, v);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(color);
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG); tp.setColor(textColor); tp.setTextSize(dp(getContext(),9)); tp.setTextAlign(Paint.Align.CENTER);
            if (max <= 0) { cv.drawText("কোনো ডেটা নেই", getWidth()/2f, getHeight()/2f, tp); return; }
            float bw = (float) getWidth() / vals.length;
            for (int i = 0; i < vals.length; i++) { if (vals[i] <= 0) continue;
                float bh = (float)((getHeight() - dp(getContext(),22)) * vals[i] / max);
                RectF r = new RectF(i*bw+2, getHeight()-dp(getContext(),16)-bh, (i+1)*bw-2, getHeight()-dp(getContext(),16));
                cv.drawRoundRect(r, dp(getContext(),3), dp(getContext(),3), p);
                cv.drawText(String.valueOf(i+1), i*bw+bw/2, getHeight()-dp(getContext(),3), tp); }
        }
    }
    public static class Avatar extends View {
        String letter; int bg;
        public Avatar(Context c, String name, int bg) { super(c); letter = name.isEmpty() ? "?" : name.substring(0,1); this.bg = bg; }
        protected void onMeasure(int w, int h) { int s = dp(getContext(), 44); setMeasuredDimension(s, s); }
        protected void onDraw(Canvas cv) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(bg);
            cv.drawCircle(getWidth()/2f, getHeight()/2f, getWidth()/2f, p);
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG); tp.setColor(Color.WHITE); tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(dp(getContext(),18)); tp.setTypeface(Typeface.DEFAULT_BOLD);
            cv.drawText(letter, getWidth()/2f, getHeight()/2f + dp(getContext(),7), tp);
        }
    }

    public static class HBars extends View {
        String[] labels; double[] vals; int color, textColor;
        public HBars(Context c, String[] labels, double[] vals, int col, int tc) {
            super(c); this.labels=labels; this.vals=vals; color=col; textColor=tc; }
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(MeasureSpec.getSize(w), dp(getContext(), Math.max(40, labels.length*30))); }
        protected void onDraw(Canvas cv) {
            double max=0; for (double v:vals) max=Math.max(max,v);
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(color);
            Paint tp=new Paint(Paint.ANTI_ALIAS_FLAG); tp.setColor(textColor);
            tp.setTextSize(dp(getContext(),11)); tp.setTypeface(typeface(false));
            float labelW=dp(getContext(),74), valW=dp(getContext(),44), rowH=dp(getContext(),30);
            if (max<=0) { tp.setTextAlign(Paint.Align.CENTER);
                cv.drawText("কোনো ডেটা নেই", getWidth()/2f, getHeight()/2f, tp); return; }
            for (int i=0;i<labels.length;i++) {
                float y=i*rowH;
                tp.setTextAlign(Paint.Align.LEFT);
                cv.drawText(labels[i], 0, y+dp(getContext(),18), tp);
                float bw=(float)((getWidth()-labelW-valW)*vals[i]/max);
                RectF r=new RectF(labelW, y+dp(getContext(),5), labelW+Math.max(bw,dp(getContext(),3)), y+dp(getContext(),21));
                cv.drawRoundRect(r, dp(getContext(),7), dp(getContext(),7), p);
                cv.drawText(num(vals[i]), labelW+bw+dp(getContext(),6), y+dp(getContext(),18), tp);
            }
        }
    }
}
