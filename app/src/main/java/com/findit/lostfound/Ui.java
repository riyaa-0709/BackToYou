package com.findit.lostfound;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small helpers so screens can be built in code with a consistent look. */
public final class Ui {
    public static final int TEAL = Color.parseColor("#0F766E");
    public static final int CYAN = Color.parseColor("#0891B2");
    public static final int LOST_C = Color.parseColor("#B45309");
    public static final int FOUND_C = Color.parseColor("#0F766E");
    public static final int INK = Color.parseColor("#1F2937");
    public static final int MUTED = Color.parseColor("#6B7280");

    private Ui() {}

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable box(int fill, int radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static GradientDrawable outline(int fill, int stroke, int radiusDp, Context c) {
        GradientDrawable g = box(fill, radiusDp, c);
        g.setStroke(dp(c, 1), stroke);
        return g;
    }

    public static TextView text(Context c, String s, int sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    public static TextView chip(Context c, String s, int color) {
        TextView t = text(c, s, 11, color, true);
        t.setBackground(box((color & 0x00FFFFFF) | 0x1A000000, 8, c));
        t.setPadding(dp(c, 8), dp(c, 2), dp(c, 8), dp(c, 2));
        return t;
    }

    public static TextView button(Context c, String s, int color) {
        TextView t = text(c, s, 15, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(box(color, 12, c));
        t.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        t.setClickable(true);
        return t;
    }

    /** Quiet secondary button: outline and coloured text. */
    public static TextView ghost(Context c, String s, int color) {
        TextView t = text(c, s, 15, color, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(outline(Color.WHITE, Color.parseColor("#D1D5DB"), 12, c));
        t.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        t.setClickable(true);
        return t;
    }

    /** Plain white top bar with back arrow and title. */
    public static LinearLayout topBar(android.app.Activity a, String title) {
        LinearLayout h = new LinearLayout(a);
        h.setBackgroundColor(Color.WHITE);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(dp(a, 16), dp(a, 14), dp(a, 16), dp(a, 14));
        TextView back = text(a, "←", 22, INK, false);
        back.setPadding(0, 0, dp(a, 16), 0);
        back.setOnClickListener(v -> a.finish());
        h.addView(back);
        h.addView(text(a, title, 18, INK, true));
        return h;
    }

    public static LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b, Context c) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    public static Bitmap load(String path, int maxPx) {
        if (path == null) return null;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        int s = 1;
        while (o.outWidth / s > maxPx * 2 || o.outHeight / s > maxPx * 2) s *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        return BitmapFactory.decodeFile(path, o);
    }

    /** A tappable card summarising one item. */
    public static View card(Context c, Item it, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
        row.setBackground(outline(Color.WHITE, Color.parseColor("#E5E7EB"), 12, c));
        row.setLayoutParams(lp(-1, -2, 16, 0, 16, 10, c));
        row.setOnClickListener(click);
        row.setAlpha(it.resolved ? 0.55f : 1f);

        Bitmap bm = load(it.photoPath, 160);
        int tint = Color.parseColor("#F3F4F6");
        if (bm != null) {
            ImageView img = new ImageView(c);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setLayoutParams(lp(dp(c, 64), dp(c, 64), 0, 0, 12, 0, c));
            img.setImageBitmap(bm);
            img.setBackground(box(Color.LTGRAY, 12, c));
            img.setClipToOutline(true);
            row.addView(img);
        } else {
            LinearLayout holder = new LinearLayout(c);
            holder.setGravity(Gravity.CENTER);
            holder.setLayoutParams(lp(dp(c, 64), dp(c, 64), 0, 0, 12, 0, c));
            holder.setBackground(box(tint, 12, c));
            holder.addView(text(c, it.title.substring(0, 1).toUpperCase(), 22, MUTED, true));
            row.addView(holder);
        }

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(chip(c, it.isLost() ? "LOST" : "FOUND", it.isLost() ? LOST_C : FOUND_C));
        if (it.resolved) {
            TextView r = chip(c, "RETURNED", MUTED);
            r.setLayoutParams(lp(-2, -2, 6, 0, 0, 0, c));
            top.addView(r);
        }
        col.addView(top);
        TextView title = text(c, it.title, 16, INK, true);
        title.setMaxLines(1);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(0, dp(c, 4), 0, 0);
        col.addView(title);
        TextView meta = text(c, it.category + "  •  " + it.location + "  •  " + it.date, 12, MUTED, false);
        meta.setMaxLines(1);
        meta.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(meta);
        row.addView(col);
        return row;
    }
}
