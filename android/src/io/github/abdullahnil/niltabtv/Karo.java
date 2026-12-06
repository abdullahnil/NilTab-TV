package io.github.abdullahnil.niltabtv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/** Uygulama kutucukları: odaklanınca büyür ve beyaz çerçeve alır. */
final class Karo {
    interface OdakDinleyici { void odak(View v, String ad); }

    private Karo() {}

    static int dp(Context c, float d) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, d, c.getResources().getDisplayMetrics()));
    }

    static FrameLayout uygulama(Context c, Uygulamalar.Uygulama u, OdakDinleyici od) {
        if (u.banner != null) {
            FrameLayout f = bos(c, 0xFF1C1F2B, u.ad, od);
            ImageView i = new ImageView(c);
            i.setImageDrawable(u.banner);
            i.setScaleType(ImageView.ScaleType.CENTER_CROP);
            f.addView(i, new FrameLayout.LayoutParams(-1, -1));
            return f;
        }
        return simgeli(c, u.simge, u.ad, ortalamaRenk(u.simge), od);
    }

    /** Simge + alttaki ad (banner'ı olmayan uygulamalar ve NilTab'ın kendi kutucukları). */
    static FrameLayout simgeli(Context c, Drawable simge, String ad, int renk, OdakDinleyici od) {
        FrameLayout f = bos(c, renk, ad, od);
        ImageView i = new ImageView(c);
        i.setImageDrawable(simge);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(c, 40), dp(c, 40), Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        ip.topMargin = dp(c, 16);
        f.addView(i, ip);
        TextView t = new TextView(c);
        t.setText(ad);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        tp.bottomMargin = dp(c, 10);
        tp.leftMargin = tp.rightMargin = dp(c, 8);
        f.addView(t, tp);
        return f;
    }

    private static FrameLayout bos(Context c, int renk, String ad, OdakDinleyici od) {
        FrameLayout f = new FrameLayout(c);
        float r = dp(c, 12);
        GradientDrawable zemin = new GradientDrawable();
        zemin.setCornerRadius(r);
        zemin.setColor(renk);
        f.setBackground(zemin);
        f.setClipToOutline(true);
        f.setFocusable(true);
        f.setClickable(true);
        f.setElevation(dp(c, 3));
        f.setContentDescription(ad);
        GradientDrawable cerceve = new GradientDrawable();
        cerceve.setCornerRadius(r);
        cerceve.setColor(Color.TRANSPARENT);
        cerceve.setStroke(dp(c, 3), Color.WHITE);
        f.setOnFocusChangeListener((v, var) -> {
            v.animate().scaleX(var ? 1.1f : 1f).scaleY(var ? 1.1f : 1f).translationZ(var ? dp(c, 10) : 0).setDuration(140).start();
            f.setForeground(var ? cerceve : null);
            if (var && od != null) od.odak(v, ad);
        });
        return f;
    }

    /** Simgenin baskın rengini koyulaştırır (banner'ı olmayan uygulamaların kutucuk zemini). */
    static int ortalamaRenk(Drawable d) {
        try {
            Bitmap b = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(b);
            d.setBounds(0, 0, 12, 12);
            d.draw(cv);
            long r = 0, g = 0, bl = 0, n = 0;
            for (int x = 0; x < 12; x++) for (int y = 0; y < 12; y++) {
                int p = b.getPixel(x, y);
                if (Color.alpha(p) < 200) continue;
                r += Color.red(p); g += Color.green(p); bl += Color.blue(p); n++;
            }
            b.recycle();
            if (n == 0) return 0xFF2A2F40;
            float[] hsv = new float[3];
            Color.RGBToHSV((int) (r / n), (int) (g / n), (int) (bl / n), hsv);
            hsv[1] = Math.min(hsv[1], 0.75f);
            hsv[2] = Math.min(hsv[2], 0.42f);
            return Color.HSVToColor(hsv);
        } catch (RuntimeException e) {
            return 0xFF2A2F40;
        }
    }

    /** NilTab'ın kendi kutucukları için çizilen sade simgeler. */
    static final class Simge extends Drawable {
        static final int ARTI = 0, IZGARA = 1, AYAR = 2;
        private final int tur;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Simge(int tur) {
            this.tur = tur;
            p.setColor(Color.WHITE);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override public void draw(Canvas c) {
            float w = getBounds().width(), h = getBounds().height(), x0 = getBounds().left, y0 = getBounds().top;
            p.setStrokeWidth(w * 0.08f);
            if (tur == ARTI) {
                c.drawLine(x0 + w * .2f, y0 + h / 2, x0 + w * .8f, y0 + h / 2, p);
                c.drawLine(x0 + w / 2, y0 + h * .2f, x0 + w / 2, y0 + h * .8f, p);
            } else if (tur == IZGARA) {
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++)
                    c.drawCircle(x0 + w * (.22f + .28f * i), y0 + h * (.22f + .28f * j), w * .075f, p);
                p.setStyle(Paint.Style.STROKE);
            } else {   // ayar: üç sürgü
                for (int i = 0; i < 3; i++) {
                    float y = y0 + h * (.25f + .25f * i), dugme = x0 + w * (i == 1 ? .65f : .35f);
                    c.drawLine(x0 + w * .15f, y, x0 + w * .85f, y, p);
                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(dugme, y, w * .09f, p);
                    p.setStyle(Paint.Style.STROKE);
                }
            }
        }

        @Override public void setAlpha(int a) { p.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter cf) { p.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
