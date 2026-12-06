package io.github.abdullahnil.niltabtv;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.Settings;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** TV'de yüklü, açılabilen uygulamalar. */
final class Uygulamalar {
    static final class Uygulama {
        String paket, ad;
        Drawable banner, simge;
    }

    private Uygulamalar() {}

    /** Önce TV (leanback) uygulamaları, sonra yalnızca telefon başlatıcısı olanlar; ada göre sıralı. */
    static List<Uygulama> hepsi(Context c) {
        PackageManager pm = c.getPackageManager();
        Map<String, Uygulama> m = new LinkedHashMap<>();
        topla(pm, m, Intent.CATEGORY_LEANBACK_LAUNCHER);
        topla(pm, m, Intent.CATEGORY_LAUNCHER);
        m.remove(c.getPackageName());
        List<Uygulama> l = new ArrayList<>(m.values());
        Collator k = Collator.getInstance(Veri.TR);
        Collections.sort(l, (a, b) -> k.compare(a.ad, b.ad));
        return l;
    }

    private static void topla(PackageManager pm, Map<String, Uygulama> m, String kategori) {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(kategori);
        for (ResolveInfo r : pm.queryIntentActivities(i, 0)) {
            ActivityInfo ai = r.activityInfo;
            if (ai == null || m.containsKey(ai.packageName)) continue;
            Uygulama u = new Uygulama();
            u.paket = ai.packageName;
            u.ad = String.valueOf(r.loadLabel(pm));
            u.banner = ai.loadBanner(pm);
            if (u.banner == null) u.banner = ai.applicationInfo.loadBanner(pm);
            u.simge = r.loadIcon(pm);
            m.put(u.paket, u);
        }
    }

    static Uygulama bul(List<Uygulama> l, String paket) {
        for (Uygulama u : l) if (u.paket.equals(paket)) return u;
        return null;
    }

    static boolean ac(Context c, String paket) {
        PackageManager pm = c.getPackageManager();
        Intent i = pm.getLeanbackLaunchIntentForPackage(paket);
        if (i == null) i = pm.getLaunchIntentForPackage(paket);
        if (i == null) return false;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            c.startActivity(i);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    static void bilgi(Context c, String paket) {
        try {
            c.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + paket))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException ignored) { }
    }
}
