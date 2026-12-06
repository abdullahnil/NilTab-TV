package io.github.abdullahnil.niltabtv;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Kullanıcı ayarları ve küçük önbellekler (SharedPreferences). */
final class Ayar {
    /** İlk açılışta, yüklüyse ana ekrana konan uygulamalar (sırasıyla). */
    static final String[] VARSAYILAN_UYGULAMALAR = {
            "com.google.android.youtube.tv", "com.netflix.ninja", "com.disney.disneyplus",
            "com.amazon.amazonvideo.livingroom", "com.ssportplus.androidtv", "com.google.android.youtube.tvmusic",
            "com.trt.tabii.android.tv", "com.wbd.stream", "com.spotify.tv.android"};

    private final SharedPreferences p;

    Ayar(Context c) {
        p = c.getSharedPreferences("niltab", Context.MODE_PRIVATE);
    }

    // ---- konum (Diyanet'in ülke / il / ilçe kimlikleri) ----
    int ulkeId() { return p.getInt("ulke_id", 2); }
    int ilId() { return p.getInt("il_id", 540); }
    int ilceId() { return p.getInt("ilce_id", 9560); }
    String ilAd() { return p.getString("il_ad", "İzmir"); }
    String ilceAd() { return p.getString("ilce_ad", "İzmir"); }
    double enlem() { return Double.longBitsToDouble(p.getLong("enlem", Double.doubleToLongBits(38.4237))); }
    double boylam() { return Double.longBitsToDouble(p.getLong("boylam", Double.doubleToLongBits(27.1428))); }

    String konumMetni() {
        return ilceAd().equalsIgnoreCase(ilAd()) ? ilAd() : ilceAd() + ", " + ilAd();
    }

    void konumYaz(int ulke, int il, String ilAd, int ilce, String ilceAd, double enlem, double boylam) {
        p.edit().putInt("ulke_id", ulke).putInt("il_id", il).putString("il_ad", ilAd)
                .putInt("ilce_id", ilce).putString("ilce_ad", ilceAd)
                .putLong("enlem", Double.doubleToLongBits(enlem)).putLong("boylam", Double.doubleToLongBits(boylam))
                .apply();
    }

    // ---- görünüm ----
    /** "otomatik" (Diyanet, olmazsa hesaplama), "diyanet" ya da "hesap". */
    String kaynak() { return p.getString("kaynak", "otomatik"); }
    void kaynakYaz(String k) { p.edit().putString("kaynak", k).apply(); }
    boolean saniye() { return p.getBoolean("saniye", true); }
    void saniyeYaz(boolean b) { p.edit().putBoolean("saniye", b).apply(); }

    // ---- ana ekrandaki uygulamalar (paket adları, sırasıyla) ----
    boolean favorilerAyarli() { return p.contains("favoriler"); }

    List<String> favoriler() {
        List<String> l = new ArrayList<>();
        for (String s : p.getString("favoriler", "").split("\n")) if (!s.isEmpty()) l.add(s);
        return l;
    }

    void favorilerYaz(List<String> l) {
        p.edit().putString("favoriler", String.join("\n", l)).apply();
    }

    // ---- önbellek ----
    String onbellek(String anahtar) { return p.getString("ob_" + anahtar, null); }
    void onbellekYaz(String anahtar, String deger) { p.edit().putString("ob_" + anahtar, deger).apply(); }
}
