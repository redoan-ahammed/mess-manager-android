package com.redoan.messmanager;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.widget.Toast;
import android.print.*;
import android.os.Bundle;
import java.io.*;
import java.util.*;

public class Exporter {
    public static final int[] PDF_COLORS = {0xFF1B7A43, 0xFF263238, 0xFF9E9E9E, 0xFF212121, 0xFFB8860B, 0xFF0288D1, 0xFF8D6E63, 0xFF2E7D32};
    public static final String[] PDF_NAMES = {"ক্লাসিক সাদা-সবুজ","মডার্ন ডার্ক","মিনিমাল","এলিগেন্ট কালো-গোল্ড","রয়্যাল গোল্ড","স্কাই নীল","রেট্রো ভিন্টেজ","ইকো সবুজ"};

    public static String monthLabel(String month) {
        try { int y = Integer.parseInt(month.substring(0,4)), m = Integer.parseInt(month.substring(5,7));
            return Store.MONTHS[m-1] + " " + y; } catch (Exception e) { return month; }
    }
    public static String reportText(Store st, String month, String preparedBy) {
        StringBuilder sb = new StringBuilder();
        sb.append("মেস ম্যানেজার — মাসিক রিপোর্ট\nমাস: ").append(monthLabel(month))
          .append(" | প্রস্তুতকারক: ").append(preparedBy).append("\n");
        sb.append("বাজার: ").append(Ui.taka(st.bazaarTotal(month))).append(" | ফিক্সড: ").append(Ui.taka(st.fixedTotal(month)))
          .append(" | মোট মিল: ").append(Ui.num(st.totalMeals(month)))
          .append(" | মিল রেট: ৳").append(String.format(Locale.US,"%.2f",st.mealRate(month)))
          .append(" | জমা: ").append(Ui.taka(st.depositsTotal(month))).append("\n\n");
        for (Store.Row r : st.report(month))
            sb.append(r.name).append(" — মিল ").append(Ui.num(r.meals)).append(", মোট বিল ").append(Ui.taka(r.total))
              .append(", জমা ").append(Ui.taka(r.deposit)).append(", ব্যালেন্স ").append(Ui.taka(r.balance))
              .append(r.balance < 0 ? " (দিতে হবে)" : " (ফেরত পাবেন)").append("\n");
        sb.append("\nDeveloper Redoan");
        return sb.toString();
    }
    public static String csv(Store st, String month) {
        StringBuilder sb = new StringBuilder("নাম,মিল,মিল বিল,ফিক্সড,এক্সট্রা,বিদ্যুৎ,মোট বিল,জমা,ব্যালেন্স\n");
        for (Store.Row r : st.report(month))
            sb.append(r.name).append(',').append(Ui.num(r.meals)).append(',').append(Math.round(r.mealBill)).append(',')
              .append(Math.round(r.fixed)).append(',').append(Math.round(r.extra)).append(',').append(Math.round(r.elec)).append(',')
              .append(Math.round(r.total)).append(',').append(Math.round(r.deposit)).append(',').append(Math.round(r.balance)).append('\n');
        return sb.toString();
    }
    static void save(Activity a, String name, String mime, byte[] data) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
                cv.put(MediaStore.Downloads.MIME_TYPE, mime);
                cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri = a.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) throw new IOException("insert failed");
                try (OutputStream os = a.getContentResolver().openOutputStream(uri)) { os.write(data); }
            } else {
                File f = new File(a.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), name);
                try (FileOutputStream os = new FileOutputStream(f)) { os.write(data); }
            }
            Toast.makeText(a, "Downloads-এ সেভ হয়েছে: " + name, Toast.LENGTH_LONG).show();
        } catch (Exception e) { Toast.makeText(a, "সেভ হয়নি: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
    }
    public static void saveText(Activity a, String name, String mime, String text) {
        save(a, name, mime, ("\uFEFF" + text).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    public static void share(Activity a, String text) {
        Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, text);
        a.startActivity(Intent.createChooser(i, "শেয়ার করুন"));
    }
    public static void drawReport(Canvas cv, Store st, String month, String preparedBy, float W, float H) {
        float k = W / 595f;
        int color = PDF_COLORS[Math.abs(st.settings() == null ? 0 : st.settings().optInt("pdfColor",0)) % PDF_COLORS.length];
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.WHITE); cv.drawRect(0,0,W,H,p);
        p.setColor(color); cv.drawRect(0, 0, W, 92*k, p);
        p.setColor(Color.WHITE); p.setTextSize(22*k); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextAlign(Paint.Align.CENTER);
        cv.drawText("মেস ম্যানেজার — মাসিক রিপোর্ট", W/2, 42*k, p);
        p.setTextSize(12*k); p.setTypeface(Typeface.DEFAULT);
        cv.drawText("মাস: " + monthLabel(month) + " | প্রস্তুতকারক: " + preparedBy + " | তারিখ: " + Store.today(), W/2, 68*k, p);
        p.setTextAlign(Paint.Align.LEFT); p.setColor(0xFF212121); p.setTextSize(13*k);
        float y = 125*k;
        String[] lines = {
            "মোট বাজার খরচ: " + Ui.taka(st.bazaarTotal(month)),
            "ফিক্সড খরচ: " + Ui.taka(st.fixedTotal(month)),
            "মোট মিল: " + Ui.num(st.totalMeals(month)) + "   মিল রেট: ৳" + String.format(Locale.US,"%.2f",st.mealRate(month)),
            "মোট জমা: " + Ui.taka(st.depositsTotal(month))};
        for (String l : lines) { cv.drawText(l, 40*k, y, p); y += 22*k; }
        y += 10*k;
        String[] heads = {"নাম","মিল","মিল বিল","ফিক্সড","এক্সট্রা","মোট বিল","জমা","ব্যালেন্স"};
        float[] xs0 = {40,140,185,265,330,390,465,515};
        p.setColor(color); cv.drawRect(32*k, y-18*k, 563*k, y+8*k, p);
        p.setColor(Color.WHITE); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextSize(11*k);
        for (int i = 0; i < heads.length; i++) cv.drawText(heads[i], xs0[i]*k, y, p);
        y += 26*k; p.setTypeface(Typeface.DEFAULT); p.setColor(0xFF212121);
        double totBill = 0, totDep = 0;
        for (Store.Row r : st.report(month)) {
            String[] vals = {r.name, Ui.num(r.meals), Ui.taka(r.mealBill), Ui.taka(r.fixed), Ui.taka(r.extra), Ui.taka(r.total), Ui.taka(r.deposit), Ui.taka(r.balance)};
            for (int i = 0; i < vals.length; i++) cv.drawText(vals[i], xs0[i]*k, y, p);
            totBill += r.total; totDep += r.deposit; y += 22*k;
            p.setColor(0xFFE0E0E0); cv.drawLine(32*k, y-16*k, 563*k, y-16*k, p); p.setColor(0xFF212121);
        }
        y += 6*k; p.setTypeface(Typeface.DEFAULT_BOLD);
        cv.drawText("সর্বমোট বিল: " + Ui.taka(totBill) + "   সর্বমোট জমা: " + Ui.taka(totDep) + "   বকেয়া: " + Ui.taka(totBill-totDep), 40*k, y, p);
        p.setTypeface(Typeface.DEFAULT); p.setTextAlign(Paint.Align.CENTER); p.setColor(0xFF616161); p.setTextSize(11*k);
        cv.drawText("মেস ম্যানেজার | " + monthLabel(month) + " | Developer Redoan", W/2, H-42*k, p);
    }
    public static Bitmap reportBitmap(Store st, String month, String by, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        drawReport(new Canvas(b), st, month, by, w, h); return b;
    }
    public static byte[] pdfBytes(Store st, String month, String by) {
        PdfDocument doc = new PdfDocument();
        PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(595, 842, 1).create());
        drawReport(page.getCanvas(), st, month, by, 595, 842);
        doc.finishPage(page);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try { doc.writeTo(bos); } catch (Exception ignored) {}
        doc.close(); return bos.toByteArray();
    }
    public static void pdf(Activity a, Store st, String month, String preparedBy) {
        save(a, "mess-report-" + month + ".pdf", "application/pdf", pdfBytes(st, month, preparedBy));
    }
    public static void sharePdf(Activity a, Store st, String month, String by) {
        try {
            File f = new File(a.getCacheDir(), "mess-report-" + month + ".pdf");
            try (FileOutputStream os = new FileOutputStream(f)) { os.write(pdfBytes(st, month, by)); }
            Uri uri = Uri.fromFile(f);
            Intent i = new Intent(Intent.ACTION_SEND); i.setType("application/pdf");
            i.putExtra(Intent.EXTRA_STREAM, uri); i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent.createChooser(i, "PDF শেয়ার করুন"));
        } catch (Exception e) { share(a, reportText(st, month, by)); }
    }
    public static void printPdf(Activity a, final Store st, final String month, final String by) {
        PrintManager pm = (PrintManager) a.getSystemService(Activity.PRINT_SERVICE);
        pm.print("Mess Report " + month, new PrintDocumentAdapter() {
            public void onLayout(PrintAttributes oldA, PrintAttributes newA, android.os.CancellationSignal cs, LayoutResultCallback cb, Bundle extras) {
                cb.onLayoutFinished(new PrintDocumentInfo.Builder("mess-report-" + month + ".pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(1).build(), true);
            }
            public void onWrite(android.print.PageRange[] pages, android.os.ParcelFileDescriptor dest, android.os.CancellationSignal cs, WriteResultCallback cb) {
                try { FileOutputStream os = new FileOutputStream(dest.getFileDescriptor());
                    os.write(pdfBytes(st, month, by)); os.flush();
                    cb.onWriteFinished(new android.print.PageRange[]{android.print.PageRange.ALL_PAGES});
                } catch (Exception e) { cb.onWriteFailed(e.getMessage()); }
            }
        }, null);
    }
    public static void png(Activity a, Store st, String month, String preparedBy) {
        Bitmap bmp = Bitmap.createBitmap(900, 1200, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp); cv.drawColor(Color.WHITE);
        int color = PDF_COLORS[Math.abs(st.settings() == null ? 0 : st.settings().optInt("pdfColor",0)) % PDF_COLORS.length];
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color); cv.drawRect(0, 0, 900, 130, p);
        p.setColor(Color.WHITE); p.setTextSize(36); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextAlign(Paint.Align.CENTER);
        cv.drawText("মেস ম্যানেজার — মাসিক রিপোর্ট", 450, 60, p);
        p.setTextSize(22); p.setTypeface(Typeface.DEFAULT);
        cv.drawText(monthLabel(month) + " | " + preparedBy, 450, 100, p);
        p.setTextAlign(Paint.Align.LEFT); p.setColor(0xFF212121); p.setTextSize(24);
        float y = 185;
        for (String line : reportText(st, month, preparedBy).split("\n")) {
            if (line.startsWith("মেস ম্যানেজার") || line.startsWith("মাস:")) continue;
            cv.drawText(line, 45, y, p); y += 38; if (y > 1140) break;
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
        save(a, "mess-report-" + month + ".png", "image/png", bos.toByteArray());
    }
}
