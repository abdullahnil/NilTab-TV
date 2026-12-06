package io.github.abdullahnil.niltabtv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * NilTab TV ana ekranı (launcher): saat, Hicri tarih, sıradaki namaz vakti, hava durumu ve
 * kullanıcının seçip sıraladığı uygulamalar.
 */
public class MainActivity extends Activity {

    static final int BEYAZ = Color.WHITE, SOLUK = 0xB3FFFFFF, SONUK = 0x70FFFFFF, YESIL = 0xFF2EE59D,
            TURUNCU = 0xFFFFB142, MAVI = 0xFF5AA6FF;
    private static final String[] GUNLER = {"Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"};
    private static final String[] AYLAR = {"Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos",
            "Eylül", "Ekim", "Kasım", "Aralık"};
    private static final long VAKIT_ARALIGI = 3 * 3600_000L, HAVA_ARALIGI = 15 * 60_000L;

    private Ayar ayar;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final ExecutorService is = Executors.newFixedThreadPool(2);

    private View icerik;
    private TextView saatTv, saniyeTv, tarihTv, hicriTv;
    private LinearLayout sirKart;
    private TextView sirAd, sirGeri, sirSaat, sirKaynak;
    private TextView havaSimge, havaDerece, havaDurum, havaUc, havaYer;
    private LinearLayout havaSaatlik;
    private final LinearLayout[] vakitKutu = new LinearLayout[6];
    private final TextView[] vakitSaat = new TextView[6];
    private LinearLayout satir;
    private HorizontalScrollView kaydirici;
    private TextView odakAdi, ipucu;

    private Veri.Vakitler vakit;
    private long sonVakit, sonHava;
    private String sonGun = "";
    private List<Uygulamalar.Uygulama> yuklu = new ArrayList<>();
    private List<String> favori = new ArrayList<>();
    private int tasinan = -1;    // taşınan kutucuğun sırası; -1: taşıma yok

    // ------------------------------------------------------------ yaşam döngüsü

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ayar = new Ayar(this);
        setContentView(arayuz());
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        registerReceiver(paketDinleyici, f);
        uygulamalariYukle(0);
        h.post(tik);
        h.postDelayed(kaydir, 180_000);
    }

    @Override
    protected void onResume() {
        super.onResume();
        tamEkran();
        // Uygulama seçme ekranından dönünce sıra değişmiş olabilir
        List<String> yeni = ayar.favoriler();
        if (!yuklu.isEmpty() && ayar.favorilerAyarli() && !yeni.equals(favori)) {
            View o = getCurrentFocus();
            int sira = o != null && o.getParent() == satir ? satir.indexOfChild(o) : 0;
            favori = yeni;
            satiriCiz(sira);
        }
        if (System.currentTimeMillis() - sonVakit > VAKIT_ARALIGI) vakitleriYenile();
        if (System.currentTimeMillis() - sonHava > HAVA_ARALIGI) havayiYenile();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        // Ana ekran tuşu: baştaki uygulamaya dön
        if (tasinan >= 0) tasimayiBitir();
        kaydirici.smoothScrollTo(0, 0);
        if (satir.getChildCount() > 0) satir.getChildAt(0).requestFocus();
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(paketDinleyici);
        h.removeCallbacksAndMessages(null);
        is.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean var) {
        super.onWindowFocusChanged(var);
        if (var) tamEkran();
    }

    @SuppressWarnings("deprecation")
    private void tamEkran() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    private final BroadcastReceiver paketDinleyici = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            uygulamalariYukle(-1);
        }
    };

    // ------------------------------------------------------------ arayüz

    private int dp(float d) { return Karo.dp(this, d); }

    private TextView yazi(float sp, int renk, String aile) {
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(renk);
        t.setTypeface(Typeface.create(aile, Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        t.setFontFeatureSettings("tnum");
        return t;
    }

    private GradientDrawable kartZemin(int renk, int kenar) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(16));
        g.setColor(renk);
        g.setStroke(Math.max(1, dp(1)), kenar);
        return g;
    }

    private LinearLayout kart() {
        LinearLayout k = new LinearLayout(this);
        k.setOrientation(LinearLayout.VERTICAL);
        k.setBackground(kartZemin(0x26FFFFFF, 0x1FFFFFFF));
        k.setPadding(dp(18), dp(14), dp(18), dp(14));
        return k;
    }

    private TextView baslik(String s) {
        TextView t = yazi(11, SOLUK, "sans-serif-medium");
        t.setText(s);
        t.setLetterSpacing(0.12f);
        return t;
    }

    private View arayuz() {
        FrameLayout kok = new FrameLayout(this);
        GradientDrawable zemin = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF14203D, 0xFF0B0E19, 0xFF160F28});
        kok.setBackground(zemin);
        View isik = new View(this);
        GradientDrawable parilti = new GradientDrawable();
        parilti.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        parilti.setColors(new int[]{0x402E5BB8, 0x00000000});
        parilti.setGradientRadius(dp(520));
        parilti.setGradientCenter(0.15f, 0.1f);
        isik.setBackground(parilti);
        kok.addView(isik, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout dikey = new LinearLayout(this);
        dikey.setOrientation(LinearLayout.VERTICAL);
        dikey.setPadding(dp(48), dp(30), dp(48), dp(18));
        dikey.setClipChildren(false);
        dikey.setClipToPadding(false);
        icerik = dikey;
        kok.addView(dikey, new FrameLayout.LayoutParams(-1, -1));

        // --- üst: saat (sol), sıradaki vakit ve hava durumu (sağ)
        LinearLayout ust = new LinearLayout(this);
        ust.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout sol = new LinearLayout(this);
        sol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout saatSatiri = new LinearLayout(this);
        saatTv = yazi(96, BEYAZ, "sans-serif-light");
        saatTv.setLetterSpacing(-0.02f);
        saniyeTv = yazi(30, SOLUK, "sans-serif-light");
        LinearLayout.LayoutParams snp = new LinearLayout.LayoutParams(-2, -2);
        snp.leftMargin = dp(8);
        snp.topMargin = dp(14);
        saatSatiri.addView(saatTv);
        saatSatiri.addView(saniyeTv, snp);
        sol.addView(saatSatiri);
        tarihTv = yazi(22, BEYAZ, "sans-serif-medium");
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = dp(12);
        sol.addView(tarihTv, tp);
        hicriTv = yazi(17, SOLUK, "sans-serif");
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-2, -2);
        hp.topMargin = dp(6);
        sol.addView(hicriTv, hp);
        ust.addView(sol, new LinearLayout.LayoutParams(0, -2, 1));

        sirKart = kart();
        sirKart.addView(baslik("SIRADAKİ VAKİT"));
        sirAd = yazi(26, BEYAZ, "sans-serif-medium");
        sirGeri = yazi(38, YESIL, "sans-serif-light");
        sirSaat = yazi(14, SOLUK, "sans-serif");
        sirKaynak = yazi(11, SONUK, "sans-serif");
        sirKaynak.setSingleLine(true);
        sirKaynak.setEllipsize(TextUtils.TruncateAt.END);
        ekle(sirKart, sirAd, 10);
        ekle(sirKart, sirGeri, 4);
        ekle(sirKart, sirSaat, 4);
        ekle(sirKart, sirKaynak, 8);
        ust.addView(sirKart, new LinearLayout.LayoutParams(dp(220), -2));

        LinearLayout havaKart = kart();
        LinearLayout havaBas = new LinearLayout(this);
        havaBas.addView(baslik("HAVA DURUMU"), new LinearLayout.LayoutParams(0, -2, 1));
        havaYer = yazi(12, SOLUK, "sans-serif");
        havaBas.addView(havaYer);
        havaKart.addView(havaBas);
        LinearLayout simdi = new LinearLayout(this);
        simdi.setGravity(Gravity.CENTER_VERTICAL);
        havaSimge = yazi(34, BEYAZ, "sans-serif");
        havaDerece = yazi(42, BEYAZ, "sans-serif-light");
        LinearLayout acik = new LinearLayout(this);
        acik.setOrientation(LinearLayout.VERTICAL);
        havaDurum = yazi(15, BEYAZ, "sans-serif-medium");
        havaUc = yazi(12, SOLUK, "sans-serif");
        acik.addView(havaDurum);
        ekle(acik, havaUc, 4);
        simdi.addView(havaSimge);
        LinearLayout.LayoutParams dp1 = new LinearLayout.LayoutParams(-2, -2);
        dp1.leftMargin = dp(10);
        simdi.addView(havaDerece, dp1);
        LinearLayout.LayoutParams dp2 = new LinearLayout.LayoutParams(-2, -2);
        dp2.leftMargin = dp(12);
        simdi.addView(acik, dp2);
        ekle(havaKart, simdi, 10);
        havaSaatlik = new LinearLayout(this);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(14);
        havaKart.addView(havaSaatlik, sp);
        LinearLayout.LayoutParams hk = new LinearLayout.LayoutParams(dp(290), -2);
        hk.leftMargin = dp(16);
        ust.addView(havaKart, hk);
        dikey.addView(ust);

        dikey.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1));

        // --- orta: günün vakitleri
        LinearLayout serit = new LinearLayout(this);
        for (int i = 0; i < 6; i++) {
            LinearLayout k = new LinearLayout(this);
            k.setOrientation(LinearLayout.VERTICAL);
            k.setPadding(dp(16), dp(10), dp(16), dp(10));
            k.setBackground(kartZemin(0x1AFFFFFF, 0x14FFFFFF));
            TextView ad = yazi(13, SOLUK, "sans-serif-medium");
            ad.setText(Veri.VAKIT_ADLARI[i]);
            vakitSaat[i] = yazi(26, BEYAZ, "sans-serif");
            vakitSaat[i].setText("--:--");
            k.addView(ad);
            ekle(k, vakitSaat[i], 4);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) p.leftMargin = dp(12);
            serit.addView(k, p);
            vakitKutu[i] = k;
        }
        dikey.addView(serit);

        // --- alt: uygulamalar
        LinearLayout bas = new LinearLayout(this);
        bas.setGravity(Gravity.BOTTOM);
        TextView ub = yazi(16, SOLUK, "sans-serif-medium");
        ub.setText("Uygulamalar");
        bas.addView(ub);
        odakAdi = yazi(16, BEYAZ, "sans-serif-medium");
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(0, -2, 1);
        op.leftMargin = dp(14);
        bas.addView(odakAdi, op);
        ipucu = yazi(12, SONUK, "sans-serif");
        bas.addView(ipucu);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = dp(24);
        dikey.addView(bas, bp);

        kaydirici = new HorizontalScrollView(this);
        kaydirici.setHorizontalScrollBarEnabled(false);
        kaydirici.setClipChildren(false);
        kaydirici.setClipToPadding(false);
        kaydirici.setPadding(dp(4), dp(16), dp(4), dp(14));
        kaydirici.setFocusable(false);
        satir = new LinearLayout(this);
        satir.setClipChildren(false);
        satir.setClipToPadding(false);
        kaydirici.addView(satir);
        dikey.addView(kaydirici, new LinearLayout.LayoutParams(-1, -2));
        ipucuYaz();
        return kok;
    }

    private void ekle(LinearLayout ust, View v, int ustBosluk) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.topMargin = dp(ustBosluk);
        ust.addView(v, p);
    }

    private void ipucuYaz() {
        ipucu.setText(tasinan >= 0 ? "◀ ▶ ile taşı, OK ile bitir" : "Düzenlemek için OK'a basılı tut");
        ipucu.setTextColor(tasinan >= 0 ? MAVI : SONUK);
    }

    // ------------------------------------------------------------ saat ve vakitler

    private final Runnable tik = new Runnable() {
        @Override
        public void run() {
            Calendar s = Calendar.getInstance();
            saatTv.setText(String.format(Veri.TR, "%02d:%02d", s.get(Calendar.HOUR_OF_DAY), s.get(Calendar.MINUTE)));
            saniyeTv.setVisibility(ayar.saniye() ? View.VISIBLE : View.GONE);
            saniyeTv.setText(String.format(Veri.TR, "%02d", s.get(Calendar.SECOND)));
            String gun = Veri.gun(s);
            if (!gun.equals(sonGun)) {
                sonGun = gun;
                tarihTv.setText(s.get(Calendar.DAY_OF_MONTH) + " " + AYLAR[s.get(Calendar.MONTH)] + " " + s.get(Calendar.YEAR)
                        + ", " + GUNLER[s.get(Calendar.DAY_OF_WEEK) - 1]);
                if (vakit != null && !gun.equals(vakit.gun)) vakitleriYenile();   // gece yarısı
                if (vakit == null) hicriTv.setText(Veri.hicri(s.getTime()));
            }
            siradaki(s);
            // bir sonraki saniyenin hemen başında yeniden çalış (saniyeler kaymaz)
            h.postDelayed(this, 1000 - System.currentTimeMillis() % 1000 + 10);
        }
    };

    /** Ekranın yanmaması için içerik birkaç dakikada bir hafifçe kayar. */
    private final Runnable kaydir = new Runnable() {
        private final Random r = new Random();

        @Override
        public void run() {
            icerik.animate().translationX(r.nextInt(dp(12) + 1) - dp(6)).translationY(r.nextInt(dp(8) + 1) - dp(4))
                    .setDuration(2000).start();
            h.postDelayed(this, 180_000);
        }
    };

    private void vakitleriYenile() {
        sonVakit = System.currentTimeMillis();
        String kaynak = ayar.kaynak();
        is.execute(() -> {
            Veri.Vakitler v = null;
            String hata = null;
            if (!kaynak.equals("hesap")) {
                try { v = Veri.diyanet(ayar); } catch (Exception e) { hata = "Diyanet'e ulaşılamadı"; }
            }
            if (v == null && !kaynak.equals("diyanet")) {
                try { v = Veri.hesapla(ayar); } catch (Exception e) { hata = "Vakitler alınamadı"; }
            }
            final Veri.Vakitler son = v;
            final String sonHata = hata;
            h.post(() -> {
                if (son == null) {
                    sonVakit = System.currentTimeMillis() - VAKIT_ARALIGI + 120_000;   // 2 dakika sonra yeniden dene
                    if (vakit == null) sirKaynak.setText(sonHata);
                    return;
                }
                vakit = son;
                for (int i = 0; i < 6; i++) vakitSaat[i].setText(son.saat[i]);
                hicriTv.setText(son.hicri.isEmpty() ? Veri.hicri(new java.util.Date()) : son.hicri);
                sirKaynak.setText(son.kaynak);
                siradaki(Calendar.getInstance());
            });
        });
    }

    private static int dakika(String s) {
        return Integer.parseInt(s.substring(0, 2)) * 60 + Integer.parseInt(s.substring(3, 5));
    }

    private void siradaki(Calendar s) {
        if (vakit == null) {
            sirAd.setText("—");
            sirGeri.setText("--:--:--");
            return;
        }
        int simdiSn = s.get(Calendar.HOUR_OF_DAY) * 3600 + s.get(Calendar.MINUTE) * 60 + s.get(Calendar.SECOND);
        int sira = -1;
        for (int i = 0; i < 6; i++) {
            if (dakika(vakit.saat[i]) * 60 > simdiSn) { sira = i; break; }
        }
        int hedef;
        String saat;
        if (sira == -1) {
            hedef = dakika(vakit.yarinImsak) * 60 + 86400;
            saat = vakit.yarinImsak;
            sirAd.setText(Veri.VAKIT_ADLARI[0]);
        } else {
            hedef = dakika(vakit.saat[sira]) * 60;
            saat = vakit.saat[sira];
            sirAd.setText(Veri.VAKIT_ADLARI[sira]);
        }
        int kalan = hedef - simdiSn;
        sirGeri.setText(String.format(Veri.TR, "%02d:%02d:%02d", kalan / 3600, kalan % 3600 / 60, kalan % 60));
        sirGeri.setTextColor(kalan <= 15 * 60 ? TURUNCU : YESIL);
        sirSaat.setText(saat + "'de");
        int simdiki = sira == -1 ? 5 : sira - 1;   // içinde bulunulan vakit
        for (int i = 0; i < 6; i++) {
            boolean bu = i == simdiki;
            vakitKutu[i].setBackground(bu ? kartZemin(0x4D5AA6FF, 0xCC5AA6FF) : kartZemin(0x1AFFFFFF, 0x14FFFFFF));
            vakitSaat[i].setTextColor(sira != -1 && i < simdiki ? SONUK : BEYAZ);
        }
    }

    private void havayiYenile() {
        sonHava = System.currentTimeMillis();
        havaYer.setText(ayar.konumMetni());
        is.execute(() -> {
            Veri.Hava v;
            try { v = Veri.hava(ayar); } catch (Exception e) { v = null; }
            final Veri.Hava son = v;
            h.post(() -> {
                if (son == null) {
                    sonHava = System.currentTimeMillis() - HAVA_ARALIGI + 120_000;
                    if (havaDerece.length() == 0) havaDurum.setText("Hava durumu alınamadı");
                    return;
                }
                havaSimge.setText(Veri.havaSimge(son.kod, son.gunduz));
                havaDerece.setText(son.derece + "°");
                havaDurum.setText(Veri.havaDurum(son.kod));
                havaUc.setText("En yüksek " + son.enYuksek + "° · en düşük " + son.enDusuk + "°");
                havaSaatlik.removeAllViews();
                for (int i = 0; i < son.saat.size(); i++) {
                    LinearLayout k = new LinearLayout(this);
                    k.setOrientation(LinearLayout.VERTICAL);
                    k.setGravity(Gravity.CENTER_HORIZONTAL);
                    TextView sa = yazi(11, SOLUK, "sans-serif");
                    sa.setText(son.saat.get(i));
                    TextView si = yazi(17, BEYAZ, "sans-serif");
                    si.setText(Veri.havaSimge(son.saatKod.get(i), son.saatGunduz.get(i)));
                    TextView de = yazi(15, BEYAZ, "sans-serif");
                    de.setText(son.saatDerece.get(i) + "°");
                    k.addView(sa);
                    ekle(k, si, 4);
                    ekle(k, de, 4);
                    havaSaatlik.addView(k, new LinearLayout.LayoutParams(0, -2, 1));
                }
            });
        });
    }

    // ------------------------------------------------------------ uygulamalar

    /** Yüklü uygulamaları arka planda okur, sonra satırı çizer. odak: odaklanacak kutucuk (-1: olduğu gibi). */
    private void uygulamalariYukle(int odak) {
        is.execute(() -> {
            List<Uygulamalar.Uygulama> l = Uygulamalar.hepsi(this);
            h.post(() -> {
                yuklu = l;
                if (!ayar.favorilerAyarli()) {           // ilk açılış: bilinen uygulamalardan yüklü olanlar
                    List<String> ilk = new ArrayList<>();
                    for (String p : Ayar.VARSAYILAN_UYGULAMALAR) if (Uygulamalar.bul(l, p) != null) ilk.add(p);
                    for (int i = 0; ilk.size() < 4 && i < l.size(); i++) if (!ilk.contains(l.get(i).paket)) ilk.add(l.get(i).paket);
                    ayar.favorilerYaz(ilk);
                }
                favori = ayar.favoriler();
                View o = getCurrentFocus();
                int sira = odak >= 0 ? odak : (o != null && o.getParent() == satir ? satir.indexOfChild(o) : 0);
                satiriCiz(sira);
            });
        });
    }

    private void satiriCiz(int odak) {
        // kaldırılmış uygulamaları listeden çıkar
        List<String> gecerli = new ArrayList<>();
        for (String p : favori) if (Uygulamalar.bul(yuklu, p) != null) gecerli.add(p);
        if (!gecerli.equals(favori) && !yuklu.isEmpty()) {
            favori = gecerli;
            ayar.favorilerYaz(favori);
        }
        satir.removeAllViews();
        for (int i = 0; i < favori.size(); i++) {
            Uygulamalar.Uygulama u = Uygulamalar.bul(yuklu, favori.get(i));
            if (u == null) continue;
            FrameLayout k = Karo.uygulama(this, u, this::odaklandi);
            k.setOnClickListener(v -> {
                if (!Uygulamalar.ac(this, u.paket)) Toast.makeText(this, u.ad + " açılamadı", Toast.LENGTH_SHORT).show();
            });
            k.setOnLongClickListener(v -> { menu(satir.indexOfChild(v)); return true; });
            k.setOnKeyListener((v, kod, e) -> {
                if (kod == KeyEvent.KEYCODE_MENU && e.getAction() == KeyEvent.ACTION_UP) { menu(satir.indexOfChild(v)); return true; }
                return false;
            });
            kutucukEkle(k);
        }
        FrameLayout ekle = Karo.simgeli(this, new Karo.Simge(Karo.Simge.ARTI), "Uygulama ekle", 0xFF263252, this::odaklandi);
        ekle.setOnClickListener(v -> secimEkrani(true));
        kutucukEkle(ekle);
        FrameLayout tum = Karo.simgeli(this, new Karo.Simge(Karo.Simge.IZGARA), "Tüm uygulamalar", 0xFF263252, this::odaklandi);
        tum.setOnClickListener(v -> secimEkrani(false));
        kutucukEkle(tum);
        ResolveInfo tvAyar = getPackageManager().resolveActivity(new Intent(Settings.ACTION_SETTINGS), 0);
        if (tvAyar != null) {
            FrameLayout ta = Karo.simgeli(this, tvAyar.loadIcon(getPackageManager()), "TV ayarları", 0xFF2E3445, this::odaklandi);
            ta.setOnClickListener(v -> {
                try { startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (ActivityNotFoundException ignored) { }
            });
            kutucukEkle(ta);
        }
        FrameLayout na = Karo.simgeli(this, new Karo.Simge(Karo.Simge.AYAR), "NilTab ayarları", 0xFF2E3445, this::odaklandi);
        na.setOnClickListener(v -> ayarlar());
        kutucukEkle(na);
        View hedef = satir.getChildAt(Math.max(0, Math.min(odak, satir.getChildCount() - 1)));
        if (hedef != null) hedef.post(hedef::requestFocus);
    }

    private void kutucukEkle(View k) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(176), dp(99));
        p.rightMargin = dp(18);
        satir.addView(k, p);
    }

    private void odaklandi(View v, String ad) {
        if (tasinan < 0) odakAdi.setText(ad);
    }

    private void secimEkrani(boolean ekleme) {
        startActivity(new Intent(this, UygulamalarActivity.class).putExtra(UygulamalarActivity.EKLEME, ekleme));
    }

    private AlertDialog.Builder pencere() {
        return new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert);
    }

    private void menu(int sira) {
        if (sira < 0 || sira >= favori.size()) return;
        Uygulamalar.Uygulama u = Uygulamalar.bul(yuklu, favori.get(sira));
        if (u == null) return;
        pencere().setTitle(u.ad).setItems(new String[]{"Taşı", "Ana ekrandan kaldır", "Uygulama bilgisi"}, (d, w) -> {
            if (w == 0) {
                tasinan = sira;
                odakAdi.setText(u.ad);
                ipucuYaz();
                satir.getChildAt(sira).requestFocus();
            } else if (w == 1) {
                favori.remove(sira);
                ayar.favorilerYaz(favori);
                satiriCiz(sira);
            } else {
                Uygulamalar.bilgi(this, u.paket);
            }
        }).show();
    }

    private void tasi(int yon) {
        int j = tasinan + yon;
        if (j < 0 || j >= favori.size()) return;
        Collections.swap(favori, tasinan, j);
        View v = satir.getChildAt(tasinan);
        satir.removeViewAt(tasinan);
        satir.addView(v, j);
        tasinan = j;
        v.requestFocus();
    }

    private void tasimayiBitir() {
        tasinan = -1;
        ayar.favorilerYaz(favori);
        ipucuYaz();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (tasinan >= 0) {
            int k = e.getKeyCode();
            if (e.getAction() == KeyEvent.ACTION_DOWN) {
                if (k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    tasi(k == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1);
                } else if (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_BACK
                        || k == KeyEvent.KEYCODE_BUTTON_A) {
                    tasimayiBitir();
                }
            }
            if (k != KeyEvent.KEYCODE_HOME && k != KeyEvent.KEYCODE_VOLUME_UP && k != KeyEvent.KEYCODE_VOLUME_DOWN) return true;
        }
        return super.dispatchKeyEvent(e);
    }

    /** Ana ekransa Geri tuşu uygulamayı kapatmaz. */
    @Override
    public void onBackPressed() {
        if (anaEkranBiz()) {
            kaydirici.smoothScrollTo(0, 0);
            if (satir.getChildCount() > 0) satir.getChildAt(0).requestFocus();
            return;
        }
        super.onBackPressed();
    }

    private boolean anaEkranBiz() {
        ResolveInfo r = getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && r.activityInfo != null && getPackageName().equals(r.activityInfo.packageName);
    }

    // ------------------------------------------------------------ ayarlar

    private static final String[] KAYNAKLAR = {"otomatik", "diyanet", "hesap"};
    private static final String[] KAYNAK_ADLARI = {"Diyanet, olmazsa hesaplama", "Yalnızca Diyanet", "Yalnızca hesaplama"};

    private void ayarlar() {
        int k = java.util.Arrays.asList(KAYNAKLAR).indexOf(ayar.kaynak());
        String[] ogeler = {
                "Konum: " + ayar.konumMetni(),
                "Namaz vakti kaynağı: " + KAYNAK_ADLARI[Math.max(0, k)],
                "Saniyeler: " + (ayar.saniye() ? "gösteriliyor" : "gizli"),
                "Ana ekrana uygulama ekle",
                "NilTab TV'yi ana ekran yapmak",
                "Hakkında",
        };
        pencere().setTitle("NilTab ayarları").setItems(ogeler, (d, w) -> {
            switch (w) {
                case 0: konumSec(); break;
                case 1: kaynakSec(); break;
                case 2: ayar.saniyeYaz(!ayar.saniye()); ayarlar(); break;
                case 3: secimEkrani(true); break;
                case 4: anaEkranBilgisi(); break;
                default: hakkinda();
            }
        }).show();
    }

    private void kaynakSec() {
        int k = Math.max(0, java.util.Arrays.asList(KAYNAKLAR).indexOf(ayar.kaynak()));
        pencere().setTitle("Namaz vakti kaynağı").setSingleChoiceItems(KAYNAK_ADLARI, k, (d, w) -> {
            ayar.kaynakYaz(KAYNAKLAR[w]);
            d.dismiss();
            vakitleriYenile();
        }).show();
    }

    private interface Secildi { void sec(Veri.Yer y); }

    /** Diyanet'in listesinden yer seçtirir. Türkiye listenin başına alınır. */
    private void listedenSec(String baslik, String yol, Secildi sonra) {
        Toast yukleniyor = Toast.makeText(this, "Liste alınıyor…", Toast.LENGTH_SHORT);
        yukleniyor.show();
        is.execute(() -> {
            List<Veri.Yer> l;
            try { l = Veri.yerler(yol); } catch (Exception e) { l = null; }
            final List<Veri.Yer> liste = l;
            h.post(() -> {
                yukleniyor.cancel();
                if (liste == null || liste.isEmpty()) {
                    Toast.makeText(this, "Liste alınamadı; internet bağlantısını kontrol et", Toast.LENGTH_LONG).show();
                    return;
                }
                for (int i = 0; i < liste.size(); i++) {
                    if (liste.get(i).id == 2 && yol.endsWith("Countries")) { liste.add(0, liste.remove(i)); break; }
                }
                String[] adlar = new String[liste.size()];
                for (int i = 0; i < adlar.length; i++) adlar[i] = liste.get(i).ad;
                pencere().setTitle(baslik).setItems(adlar, (d, w) -> sonra.sec(liste.get(w))).show();
            });
        });
    }

    private void konumSec() {
        listedenSec("Ülke", "/api/Place/Countries", ulke ->
                listedenSec("İl", "/api/Place/States/" + ulke.id, il ->
                        listedenSec("İlçe", "/api/Place/Cities/" + il.id, ilce -> konumKaydet(ulke, il, ilce))));
    }

    private void konumKaydet(Veri.Yer ulke, Veri.Yer il, Veri.Yer ilce) {
        is.execute(() -> {
            boolean tr = ulke.id == 2;
            double[] k = null;
            try {
                k = Veri.koordinat(ilce.ad, tr);
                if (k == null) k = Veri.koordinat(il.ad, tr);
                if (k == null && !tr) k = Veri.koordinat(ulke.ad, false);
            } catch (Exception ignored) { }
            final double[] kk = k;
            h.post(() -> {
                double en = kk != null ? kk[0] : ayar.enlem(), boy = kk != null ? kk[1] : ayar.boylam();
                ayar.konumYaz(ulke.id, il.id, il.ad, ilce.id, ilce.ad, en, boy);
                Toast.makeText(this, "Konum: " + ayar.konumMetni() + (kk == null ? " (hava durumu için konum bulunamadı)" : ""),
                        Toast.LENGTH_LONG).show();
                vakit = null;
                vakitleriYenile();
                havayiYenile();
            });
        });
    }

    private void anaEkranBilgisi() {
        String m = anaEkranBiz() ? "NilTab TV şu an ana ekranın.\n\n" : "";
        m += "Bazı cihazlarda Ayarlar › Uygulamalar › Varsayılan uygulamalar › Ana ekran'dan NilTab TV'yi seçebilirsin.\n\n"
                + "Google TV (Chromecast, Google TV Streamer vb.) ana ekran tuşunu hep kendi ana ekranına gönderir. "
                + "Orada bilgisayardan, TV'de ağ hata ayıklamasını açıp şu komutla Google TV ana ekranını kapatabilirsin; "
                + "ardından ana ekran tuşu NilTab TV'yi açar:\n\n"
                + "adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx\n\n"
                + "Geri almak için aynı komutu disable-user yerine enable ile çalıştır.";
        pencere().setTitle("Ana ekran yapmak").setMessage(m)
                .setPositiveButton("Ana ekran ayarı", (d, w) -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
                    } catch (ActivityNotFoundException e) {
                        Toast.makeText(this, "Bu cihazda ana ekran ayarı yok; yukarıdaki komutu kullan", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Kapat", null).show();
    }

    private void hakkinda() {
        pencere().setTitle("NilTab TV " + BuildConfig.SURUM)
                .setMessage("Namaz vakitleri Diyanet İşleri Başkanlığı'ndan (NilTab sunucusu üzerinden); ulaşılamazsa "
                        + "Diyanet yöntemiyle hesaplanır (Aladhan). Hava durumu: Open-Meteo.\n\n"
                        + "Uygulamaları düzenlemek için bir uygulamanın üzerinde OK'a basılı tut ya da Menü tuşuna bas.\n\n"
                        + "github.com/abdullahnil/NilTab-TV")
                .setPositiveButton("Tamam", null).show();
    }
}
