package io.github.abdullahnil.niltabtv;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** İnternetten gelen veriler: namaz vakitleri (Diyanet / Aladhan), hava durumu ve konum listeleri. */
final class Veri {
    static final String DIYANET = "https://nilsaver.abdullahnil.com";   // NilTab'ın Diyanet proxy'si
    static final Locale TR = new Locale("tr", "TR");
    static final String[] VAKIT_ADLARI = {"İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};

    private Veri() {}

    static String getir(String adres) throws IOException {
        HttpURLConnection b = (HttpURLConnection) new URL(adres).openConnection();
        b.setConnectTimeout(10000);
        b.setReadTimeout(15000);
        b.setRequestProperty("Accept", "application/json");
        b.setRequestProperty("User-Agent", "NilTabTV/" + BuildConfig.SURUM);
        try {
            int kod = b.getResponseCode();
            if (kod < 200 || kod >= 300) throw new IOException("HTTP " + kod);
            try (InputStream g = b.getInputStream()) {
                ByteArrayOutputStream c = new ByteArrayOutputStream();
                byte[] t = new byte[8192];
                int n;
                while ((n = g.read(t)) > 0) c.write(t, 0, n);
                return c.toString("UTF-8");
            }
        } finally {
            b.disconnect();
        }
    }

    static JSONObject json(String adres) throws IOException, JSONException {
        return new JSONObject(getir(adres));
    }

    static String gun(Calendar c) {
        return String.format(Locale.ROOT, "%02d.%02d.%04d", c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR));
    }

    // ------------------------------------------------------------ namaz vakitleri

    static final class Vakitler {
        final String[] saat = new String[6];   // imsak, güneş, öğle, ikindi, akşam, yatsı ("HH:mm")
        String yarinImsak;
        String hicri = "";
        String kaynak = "";
        String gun;                            // hangi günün vakitleri (dd.MM.yyyy)
    }

    private static JSONObject bul(JSONArray veri, String gun) throws JSONException {
        for (int i = 0; i < veri.length(); i++) {
            JSONObject o = veri.getJSONObject(i);
            if (gun.equals(o.optString("gregorianDateShort"))) return o;
        }
        return null;
    }

    static Vakitler diyanet(Ayar a) throws Exception {
        String anahtar = "diyanet_" + a.ilceId();
        Calendar bugun = Calendar.getInstance();
        Calendar yarin = (Calendar) bugun.clone();
        yarin.add(Calendar.DAY_OF_MONTH, 1);
        JSONArray veri = null;
        String ob = a.onbellek(anahtar);
        if (ob != null) {
            try { veri = new JSONArray(ob); } catch (JSONException e) { veri = null; }
        }
        if (veri == null || bul(veri, gun(bugun)) == null || bul(veri, gun(yarin)) == null) {
            try {
                JSONArray yeni = json(DIYANET + "/api/PrayerTime/Monthly/" + a.ilceId()).getJSONArray("data");
                a.onbellekYaz(anahtar, yeni.toString());
                veri = yeni;
            } catch (Exception e) {
                if (veri == null || bul(veri, gun(bugun)) == null) throw e;   // önbellekteki bugün yeterli
            }
        }
        JSONObject b = bul(veri, gun(bugun));
        if (b == null) throw new IOException("Diyanet: bugünün vakitleri yok");
        JSONObject y = bul(veri, gun(yarin));
        Vakitler v = new Vakitler();
        String[] alan = {"fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"};
        for (int i = 0; i < 6; i++) v.saat[i] = b.getString(alan[i]);
        v.yarinImsak = y != null ? y.getString("fajr") : v.saat[0];
        v.hicri = b.optString("hijriDateLong", "");
        v.kaynak = "Diyanet · " + a.konumMetni();
        v.gun = gun(bugun);
        return v;
    }

    private static JSONObject aladhan(Ayar a, Calendar c) throws Exception {
        String g = gun(c).replace('.', '-');
        return json("https://api.aladhan.com/v1/timings/" + g + "?latitude=" + a.enlem() + "&longitude=" + a.boylam()
                + "&method=13").getJSONObject("data").getJSONObject("timings");
    }

    static Vakitler hesapla(Ayar a) throws Exception {
        Calendar bugun = Calendar.getInstance();
        Calendar yarin = (Calendar) bugun.clone();
        yarin.add(Calendar.DAY_OF_MONTH, 1);
        JSONObject b = aladhan(a, bugun);
        JSONObject y = null;
        try { y = aladhan(a, yarin); } catch (Exception ignored) { }
        String[] alan = {"Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"};
        Vakitler v = new Vakitler();
        for (int i = 0; i < 6; i++) v.saat[i] = b.getString(alan[i]).substring(0, 5);
        v.yarinImsak = y != null ? y.getString("Fajr").substring(0, 5) : v.saat[0];
        v.hicri = hicri(new Date());
        v.kaynak = "Hesaplama · " + a.konumMetni();
        v.gun = gun(bugun);
        return v;
    }

    /** Diyanet'e ulaşılamazsa gösterilen Hicri tarih (Ümmü'l-Kurâ takvimi). */
    static String hicri(Date d) {
        try {
            android.icu.util.ULocale l = new android.icu.util.ULocale("tr_TR@calendar=islamic-umalqura");
            android.icu.text.DateFormat f = android.icu.text.DateFormat.getDateInstance(android.icu.text.DateFormat.LONG, l);
            return f.format(d);
        } catch (Throwable t) {
            return "";
        }
    }

    // ------------------------------------------------------------ hava durumu

    static final class Hava {
        int derece, kod, enYuksek, enDusuk;
        boolean gunduz;
        final List<String> saat = new ArrayList<>();
        final List<Integer> saatDerece = new ArrayList<>(), saatKod = new ArrayList<>();
        final List<Boolean> saatGunduz = new ArrayList<>();
    }

    static Hava hava(Ayar a) throws Exception {
        JSONObject v = json("https://api.open-meteo.com/v1/forecast?latitude=" + a.enlem() + "&longitude=" + a.boylam()
                + "&current=temperature_2m,weather_code,is_day&hourly=temperature_2m,weather_code,is_day"
                + "&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=2");
        Hava h = new Hava();
        JSONObject c = v.getJSONObject("current");
        h.derece = (int) Math.round(c.getDouble("temperature_2m"));
        h.kod = c.getInt("weather_code");
        h.gunduz = c.optInt("is_day", 1) == 1;
        JSONObject d = v.getJSONObject("daily");
        h.enYuksek = (int) Math.round(d.getJSONArray("temperature_2m_max").getDouble(0));
        h.enDusuk = (int) Math.round(d.getJSONArray("temperature_2m_min").getDouble(0));
        // sonraki saatler, 3 saat arayla 4 tane ("2026-12-06T15:00" biçimi metin olarak karşılaştırılabilir)
        String simdi = c.optString("time", "");
        JSONObject s = v.getJSONObject("hourly");
        JSONArray t = s.getJSONArray("time"), dr = s.getJSONArray("temperature_2m"), k = s.getJSONArray("weather_code"),
                g = s.getJSONArray("is_day");
        int sayac = 0;
        for (int i = 0; i < t.length() && h.saat.size() < 4; i++) {
            if (t.getString(i).compareTo(simdi) <= 0) continue;
            if (sayac++ % 3 != 0) continue;
            h.saat.add(t.getString(i).substring(11, 16));
            h.saatDerece.add((int) Math.round(dr.getDouble(i)));
            h.saatKod.add(k.getInt(i));
            h.saatGunduz.add(g.getInt(i) == 1);
        }
        return h;
    }

    static String havaSimge(int kod, boolean gunduz) {
        if (!gunduz && kod <= 1) return "🌙";
        if (kod == 0) return "☀️";
        if (kod == 1) return "🌤️";
        if (kod == 2) return "⛅";
        if (kod == 3) return "☁️";
        if (kod == 45 || kod == 48) return "🌫️";
        if (kod >= 51 && kod <= 53) return "🌦️";
        if (kod >= 55 && kod <= 67) return "🌧️";
        if (kod == 75) return "❄️";
        if (kod >= 71 && kod <= 77) return "🌨️";
        if (kod == 80 || kod == 81) return "🌦️";
        if (kod == 85 || kod == 86) return "🌨️";
        if (kod >= 82) return "⛈️";
        return "⛅";
    }

    static String havaDurum(int kod) {
        switch (kod) {
            case 0: return "Açık";
            case 1: return "Çoğunlukla açık";
            case 2: return "Parçalı bulutlu";
            case 3: return "Bulutlu";
            case 45: case 48: return "Sisli";
            case 51: case 53: return "Çisenti";
            case 55: case 56: case 57: return "Yoğun çisenti";
            case 61: return "Hafif yağmur";
            case 63: return "Yağmurlu";
            case 65: return "Şiddetli yağmur";
            case 66: case 67: return "Dondurucu yağmur";
            case 71: return "Hafif kar";
            case 73: case 77: return "Kar yağışlı";
            case 75: return "Yoğun kar";
            case 80: return "Hafif sağanak";
            case 81: return "Sağanak";
            case 82: return "Şiddetli sağanak";
            case 85: case 86: return "Kar sağanağı";
            case 95: return "Fırtına";
            case 96: case 99: return "Dolu fırtınası";
            default: return "Bulutlu";
        }
    }

    // ------------------------------------------------------------ konum

    static final class Yer {
        final int id;
        final String ad;
        Yer(int id, String ad) { this.id = id; this.ad = ad; }
    }

    /** "/api/Place/Countries", "/api/Place/States/2", "/api/Place/Cities/540" */
    static List<Yer> yerler(String yol) throws Exception {
        JSONArray d = json(DIYANET + yol).getJSONArray("data");
        List<Yer> l = new ArrayList<>();
        for (int i = 0; i < d.length(); i++) {
            JSONObject o = d.getJSONObject(i);
            l.add(new Yer(o.getInt("id"), baslik(o.getString("name"))));
        }
        return l;
    }

    /** Hava durumu ve hesaplama için koordinat; bulunamazsa null. */
    static double[] koordinat(String ad, boolean turkiye) throws Exception {
        JSONObject j = json("https://geocoding-api.open-meteo.com/v1/search?count=1&language=tr&format=json&name="
                + URLEncoder.encode(ad, "UTF-8") + (turkiye ? "&countryCode=TR" : ""));
        JSONArray r = j.optJSONArray("results");
        if (r == null || r.length() == 0) return null;
        JSONObject o = r.getJSONObject(0);
        return new double[]{o.getDouble("latitude"), o.getDouble("longitude")};
    }

    /** "BEYLİKDÜZÜ" → "Beylikdüzü" */
    static String baslik(String s) {
        String k = s.toLowerCase(TR);
        StringBuilder b = new StringBuilder(k.length());
        boolean bas = true;
        for (int i = 0; i < k.length(); i++) {
            char ch = k.charAt(i);
            if (Character.isLetter(ch)) {
                b.append(bas ? String.valueOf(ch).toUpperCase(TR) : String.valueOf(ch));
                bas = false;
            } else {
                b.append(ch);
                bas = true;
            }
        }
        return b.toString();
    }
}
