# NilTab TV

[NilTab](https://github.com/abdullahnil/NilTab-Web)'ın Google TV / Android TV sürümü: televizyonun **ana ekranı
(launcher)** olarak kullanılabilen bir uygulama. Büyük saat ve Hicri tarih, Diyanet namaz vakitleri ve sıradaki vakte geri
sayım, hava durumu ve senin seçip sıraladığın uygulamalar.

![NilTab TV ana ekranı](docs/ekran.jpg)

## İndir

[Sürümler](https://github.com/abdullahnil/NilTab-TV/releases/latest) sayfasındaki `NilTab-TV.apk`.

TV'ye kurmanın en kolay yolu: TV'ye **Downloader** ya da **Send Files to TV** uygulamasını kur, APK'yı onunla aç ve o
uygulamaya *bilinmeyen uygulamaları yükleme* izni ver. Bilgisayardan kurmak için TV'de *Geliştirici seçenekleri → Ağ hata
ayıklama*'yı aç (geliştirici seçenekleri: *Ayarlar → Sistem → Hakkında → Android TV OS yapısı*'na 7 kez bas):

```bash
adb connect TV_IP_ADRESI
adb install -r NilTab-TV.apk
```

## Ana ekran yapmak

NilTab TV, Android'e kendini ana ekran olarak tanıtır. Bazı TV'lerde *Ayarlar → Uygulamalar → Varsayılan uygulamalar →
Ana ekran*'dan seçmek yeterli.

**Google TV** (Chromecast, Google TV Streamer, çoğu yeni TV) ana ekran tuşunu hep kendi ana ekranına gönderir ve başka
bir ana ekran seçtirmez. Orada Google TV ana ekranını bilgisayardan kapatınca ana ekran tuşu NilTab TV'yi açar:

```bash
adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
```

Geri almak için: `adb shell pm enable com.google.android.apps.tv.launcherx`. (Eski Android TV cihazlarında paket adı
`com.google.android.tvlauncher`.) Google TV'nin öneri satırları ve hesap/profil ekranları da onunla birlikte kapanır;
TV ayarları NilTab'daki **TV ayarları** kutucuğundan açılır.

Ana ekran yapmadan da kullanılabilir: uygulamalar arasında **NilTab TV** olarak görünür.

## Ekran

- **Sol üst:** saat (isteğe bağlı saniye), Miladi ve Hicri tarih.
- **Sağ üst:** sıradaki namaz vakti ve kalan süre (son 15 dakikada turuncu); hava durumu ve sonraki saatler.
- **Orta:** günün altı vakti; içinde bulunulan vakit vurgulu, geçenler soluk.
- **Alt:** uygulamalar. Sonda *Uygulama ekle*, *Tüm uygulamalar*, *TV ayarları* ve *NilTab ayarları*.

## Uygulamaları düzenlemek

- **Eklemek:** *Uygulama ekle* → istediklerinde OK (✓ olanlar ana ekranda). *Tüm uygulamalar*'da bir uygulamanın
  üzerinde OK'a basılı tutarak da eklenir.
- **Taşımak:** uygulamanın üzerinde OK'a basılı tut (ya da Menü tuşu) → *Taşı* → ◀ ▶ → OK.
- **Kaldırmak:** aynı menüden *Ana ekrandan kaldır*. Uygulama TV'den silinmez.

İlk açılışta YouTube, Netflix, Disney+, Prime Video, S Sport Plus, YouTube Music, tabii, Max ve Spotify'dan yüklü
olanlar eklenir. TV'den kaldırılan uygulamalar ana ekrandan kendiliğinden çıkar.

## Namaz vakitleri

*NilTab ayarları → Konum*'dan ülke, il ve ilçe Diyanet'in kendi listesinden seçilir. Vakitler Diyanet İşleri
Başkanlığı'ndan, NilTab'ın sunucusu (`nilsaver.abdullahnil.com`) üzerinden gelir ve ay ay saklanır; internet kısa süre
kesilse de gösterilir. Diyanet'e ulaşılamazsa vakitler Diyanet yöntemiyle hesaplanır
([Aladhan](https://aladhan.com), `method=13`). Ayarlardan *yalnızca Diyanet* ya da *yalnızca hesaplama* seçilebilir.

Hava durumu: [Open-Meteo](https://open-meteo.com) (15 dakikada bir; konum, seçilen ilçeden bulunur).

## Diğer

- Ekran yanmasına karşı içerik birkaç dakikada bir hafifçe kayar.
- Ana ekrandayken Geri tuşu uygulamayı kapatmaz, ilk uygulamaya döner.
- İnternet izni dışında izin istemez; reklam ya da izleme yok.

## Derlemek

Gradle gerekmez; Android SDK (platform ve build-tools) ve Java 17+ yeterli:

```bash
./android/build-apk.sh        # → android/build/NilTab-TV.apk
```

Kaynak `android/src/` altında (yalnızca Android'in kendi kütüphaneleri). İmza anahtarı depoda değil,
`~/.local/share/niltab-tv/imza.jks`'de; güncellemeler TV'de eskisinin üzerine kurulabilsin diye aynı anahtarla imzalanır.

## Web sürümü

Kök klasördeki `index.html`, `tv.css` ve `tv.js`, aynı ekranın tarayıcıda açılan ilk sürümü (APK artık bunu
kullanmıyor). Statik site olarak yayınlanabilir; Diyanet vakitleri için sitenin adresi proxy'nin izinli adreslerinde
olmalı, yoksa vakitler hesaplanır.

## Lisans

MIT
