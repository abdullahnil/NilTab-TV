package io.github.abdullahnil.niltabtv;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Yüklü bütün uygulamalar.
 * Ekleme kipi: OK ana ekrana ekler / çıkarır. Normal kip: OK açar, basılı tutmak (ya da Menü) ekler / çıkarır.
 */
public class UygulamalarActivity extends Activity {
    static final String EKLEME = "ekleme";
    private static final int SUTUN = 5;

    private Ayar ayar;
    private boolean ekleme;
    private List<String> favori;
    private TextView odakAdi;
    private GridLayout izgara;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ayar = new Ayar(this);
        ekleme = getIntent().getBooleanExtra(EKLEME, false);
        favori = ayar.favoriler();

        FrameLayout kok = new FrameLayout(this);
        kok.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF14203D, 0xFF0B0E19, 0xFF160F28}));
        LinearLayout dikey = new LinearLayout(this);
        dikey.setOrientation(LinearLayout.VERTICAL);
        dikey.setPadding(dp(48), dp(30), dp(48), 0);
        kok.addView(dikey, new FrameLayout.LayoutParams(-1, -1));

        TextView baslik = yazi(30, Color.WHITE, "sans-serif-medium");
        baslik.setText(ekleme ? "Ana ekrana uygulama ekle" : "Tüm uygulamalar");
        dikey.addView(baslik);
        TextView aciklama = yazi(14, MainActivity.SOLUK, "sans-serif");
        aciklama.setText(ekleme ? "OK ile ekle ya da çıkar; ✓ olanlar ana ekranda. Bitince Geri'ye bas."
                : "OK ile aç. Ana ekrana eklemek ya da çıkarmak için OK'a basılı tut.");
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-2, -2);
        ap.topMargin = dp(6);
        dikey.addView(aciklama, ap);
        odakAdi = yazi(18, Color.WHITE, "sans-serif-medium");
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-2, -2);
        op.topMargin = dp(14);
        dikey.addView(odakAdi, op);

        ScrollView kaydir = new ScrollView(this);
        kaydir.setClipChildren(false);
        kaydir.setClipToPadding(false);
        kaydir.setVerticalScrollBarEnabled(false);
        kaydir.setPadding(0, dp(14), 0, dp(40));
        kaydir.setFocusable(false);
        izgara = new GridLayout(this);
        izgara.setColumnCount(SUTUN);
        izgara.setClipChildren(false);
        izgara.setClipToPadding(false);
        izgara.setPadding(dp(6), 0, dp(6), 0);
        kaydir.addView(izgara);
        dikey.addView(kaydir, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(kok);

        new Thread(() -> {
            List<Uygulamalar.Uygulama> l = Uygulamalar.hepsi(this);
            h.post(() -> ciz(l));
        }).start();
    }

    private int dp(float d) { return Karo.dp(this, d); }

    private TextView yazi(float sp, int renk, String aile) {
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(renk);
        t.setTypeface(Typeface.create(aile, Typeface.NORMAL));
        return t;
    }

    private void ciz(List<Uygulamalar.Uygulama> l) {
        if (isFinishing()) return;
        // ekran genişliğine sığan 5 sütun (kenar boşlukları ve kutucuk aralıkları düşülür), 16:9
        int gen = (getResources().getDisplayMetrics().widthPixels - dp(96) - dp(12) - SUTUN * dp(20)) / SUTUN;
        int yuk = gen * 9 / 16;
        for (Uygulamalar.Uygulama u : l) {
            FrameLayout k = Karo.uygulama(this, u, (v, ad) -> odakAdi.setText(ad + (favori.contains(u.paket) ? "  ·  ana ekranda" : "")));
            TextView isaret = new TextView(this);
            isaret.setText("✓");
            isaret.setTextColor(Color.WHITE);
            isaret.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            isaret.setGravity(Gravity.CENTER);
            GradientDrawable daire = new GradientDrawable();
            daire.setShape(GradientDrawable.OVAL);
            daire.setColor(MainActivity.MAVI);
            isaret.setBackground(daire);
            FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.TOP | Gravity.END);
            ip.topMargin = ip.rightMargin = dp(6);
            k.addView(isaret, ip);
            isaret.setVisibility(favori.contains(u.paket) ? View.VISIBLE : View.GONE);

            Runnable degistir = () -> {
                if (favori.remove(u.paket)) {
                    Toast.makeText(this, u.ad + " ana ekrandan çıkarıldı", Toast.LENGTH_SHORT).show();
                } else {
                    favori.add(u.paket);
                    Toast.makeText(this, u.ad + " ana ekrana eklendi", Toast.LENGTH_SHORT).show();
                }
                ayar.favorilerYaz(favori);
                boolean var = favori.contains(u.paket);
                isaret.setVisibility(var ? View.VISIBLE : View.GONE);
                odakAdi.setText(u.ad + (var ? "  ·  ana ekranda" : ""));
            };
            if (ekleme) {
                k.setOnClickListener(v -> degistir.run());
            } else {
                k.setOnClickListener(v -> {
                    if (!Uygulamalar.ac(this, u.paket)) Toast.makeText(this, u.ad + " açılamadı", Toast.LENGTH_SHORT).show();
                });
            }
            k.setOnLongClickListener(v -> { menu(u, degistir); return true; });
            k.setOnKeyListener((v, kod, e) -> {
                if (kod == KeyEvent.KEYCODE_MENU && e.getAction() == KeyEvent.ACTION_UP) { menu(u, degistir); return true; }
                return false;
            });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = gen;
            p.height = yuk;
            p.setMargins(dp(10), dp(10), dp(10), dp(10));
            izgara.addView(k, p);
        }
        if (izgara.getChildCount() > 0) izgara.getChildAt(0).requestFocus();
    }

    private void menu(Uygulamalar.Uygulama u, Runnable degistir) {
        boolean var = favori.contains(u.paket);
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(u.ad)
                .setItems(new String[]{var ? "Ana ekrandan çıkar" : "Ana ekrana ekle", "Aç", "Uygulama bilgisi"}, (d, w) -> {
                    if (w == 0) degistir.run();
                    else if (w == 1) Uygulamalar.ac(this, u.paket);
                    else Uygulamalar.bilgi(this, u.paket);
                }).show();
    }
}
