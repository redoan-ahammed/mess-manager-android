package com.redoan.messmanager;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.widget.*;

public class SplashActivity extends Activity {
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.col(this); root.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF2E9E5B, 0xFF0E5A30}); root.setBackground(bg);
        ImageView icon = new ImageView(this); icon.setImageResource(R.mipmap.ic_launcher);
        icon.setLayoutParams(Ui.lp(Ui.dp(this,132), Ui.dp(this,132)));
        icon.setScaleX(0.7f); icon.setScaleY(0.7f); icon.setAlpha(0f);
        icon.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(650).start();
        root.addView(icon);
        TextView t = Ui.text(this, "মেস ম্যানেজার", 32, Color.WHITE, true); t.setGravity(Gravity.CENTER);
        Ui.margins(t, this, 0, 18, 0, 4); root.addView(t);
        TextView s = Ui.text(this, "মিল • বাজার • হিসাব — সব এক জায়গায়", 15, 0xFFD7F0DF, false); s.setGravity(Gravity.CENTER);
        root.addView(s);
        ProgressBar pb = new ProgressBar(this); pb.setIndeterminate(true);
        Ui.margins(pb, this, 0, 28, 0, 10); root.addView(pb);
        TextView d = Ui.text(this, "Developer Redoan", 14, 0xFFFFC107, true); d.setGravity(Gravity.CENTER);
        root.addView(d);
        setContentView(root);
        new Handler(getMainLooper()).postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;
            startActivity(new Intent(this, MainActivity.class)); finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }, 1400);
    }
}
