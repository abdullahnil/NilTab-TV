# NilTab TV

[NilTab](https://github.com/abdullahnil/NilTab-Web)'ın televizyon (Google TV / Android TV) sürümü: büyük saat,
namaz vakitleri ve sıradaki vakte geri sayım, hava durumu ve kumandayla açılan büyük uygulama kısayolları.
Tek sayfa; derleme, sunucu ya da bağımlılık yok (`index.html`, `tv.css`, `tv.js`).

## Ekran

| Yer | Ne var |
|---|---|
| Sol üst | Saat (saniye isteğe bağlı), tarih, Hicri tarih |
| Sağ üst | **Sıradaki vakit** ve geri sayım (son 15 dakikada turuncu) · **Hava durumu** (şimdi, en yüksek/düşük, önümüzdeki saatler) |
| Sol alt | Günün altı vakti; içinde bulunulan vakit vurgulu, geçenler soluk |
| Sağ alt | Büyük uygulama kısayolları: YouTube, Netflix, Disney+, Prime Video, S Sport Plus, YouTube Music, tabii, Max |

NilTab'daki sağ üst arama çubuğu ve küçük web kısayolları TV'de klavyesiz kullanışsız olduğu için kaldırıldı;
yerlerine uzaktan okunabilen sıradaki vakit ve hava durumu kartları geldi.

## Kumanda

- **Yön tuşları:** uygulamalar ve ayar düğmesi arasında gezinir (en yakın öğeye geçer).
- **OK:** seçili uygulamayı açar.
- **Menü tuşu** (ya da klavyede `M`) ya da üst ortadaki ⚙ düğmesi: ayarlar. **Geri:** ayarları kapatır.

Ayarlar: şehir (hava durumu ve hesaplanan vakitler için arama), namaz vakti kaynağı, Diyanet ilçe kimliği,
arka plan (NilTab'daki resim ve videolar), saniyeleri göster. Ayarlar TV'nin tarayıcısında saklanır.

## Namaz vakitleri

1. **Diyanet:** NilTab'ın Diyanet proxy'si (`nilsaver.abdullahnil.com`) üzerinden, NilTab'daki aynı ilçe kimliğiyle
   (İzmir merkez: `9560`).
2. **Hesaplama (yedek):** proxy'ye ulaşılamazsa Aladhan, **Diyanet yöntemiyle** (method 13) şehrin koordinatlarından
   hesaplar; kartta "hesaplama" yazar. Resmi takvimden 1–2 dakika sapabilir.

> Proxy yalnızca izin verdiği adreslerden gelen istekleri kabul ediyor (`ALLOWED_ORIGINS`). NilTab TV'yi yayınladığın
> adresi (ör. `https://tv.niltab.abdullahnil.com`) sunucudaki `.env` dosyasında `ALLOWED_ORIGINS` listesine virgülle
> ekleyip proxy'yi yeniden başlatırsan resmi Diyanet vakitleri gelir. Diyanet giriş bilgileri yalnızca sunucuda durur;
> bu projede hiçbir şifre yok.

## Uygulama kısayolları nasıl çalışır?

Android TV / Google TV'de Chrome tabanlı tarayıcılar `intent:` bağlantılarıyla yüklü uygulamayı açabilir
(`LEANBACK_LAUNCHER`). Uygulama yüklü değilse ya da tarayıcı bunu desteklemiyorsa uygulamanın web sürümü açılır.
Bilgisayarda doğrudan web sürümü açılır. Liste `tv.js` dosyasının başındaki `UYGULAMALAR` dizisinde:

```js
{ ad: "Netflix", alt: "Diziler ve filmler", renk: "#b20710", paket: "com.netflix.ninja", web: "https://www.netflix.com" },
```

Paket adı TV'deki uygulamanın Android paket adıdır (Google Play'deki bağlantıda `id=` sonrası).

## Google TV'de açmak

### APK (önerilen)

[Sürümler](https://github.com/abdullahnil/NilTab-TV/releases) sayfasındaki `NilTab-TV.apk`. Uygulama Google TV ana
ekranında **NilTab TV** olarak görünür; sayfayı tam ekran açar, ekranı kapanmadan tutar.

- Kısayollar uygulamaları **doğrudan** açar; uygulama yüklü değilse Google Play sayfası açılır.
- Diyanet vakitleri proxy'nin adres kısıtlamasına takılmadan gelir (istek uygulamanın kendisinden yapılır).
- Geri tuşu: ayarlar açıksa kapatır, değilse uygulamadan çıkar. Menü tuşu: ayarlar.

**Kurmak için** (bilinmeyen kaynaklardan yükleme):
1. TV'de *Ayarlar → Sistem → Hakkında → Android TV OS yapısı*'na 7 kez basıp geliştirici seçeneklerini aç; ya da
   **Downloader** / **Send Files to TV** gibi bir uygulamayla APK'yı TV'ye gönder ve o uygulamaya
   *bilinmeyen uygulamaları yükleme* izni ver.
2. Ya da bilgisayardan: TV'de *Geliştirici seçenekleri → USB/Ağ hata ayıklama*'yı aç, sonra
   `adb connect TV_IP_ADRESI` ve `adb install -r NilTab-TV.apk`.

**Derlemek için:** `./android/build-apk.sh` (Android SDK ve Java 17+ yeterli; Gradle gerekmez). İmza anahtarı depoda
değil, `~/.local/share/niltab-tv/imza.jks`'de; güncellemeler aynı anahtarla imzalanmalı.

### Tarayıcıyla

Bir TV tarayıcısında adresi açıp yer imlerine ekle. Kısayollar Chrome tabanlı tarayıcılarda `intent:` bağlantısıyla
açılır; desteklemeyen tarayıcıda web sürümü açılır.

## Diğer

- Ekran yanmasına karşı düzen her 3 dakikada birkaç piksel kayar.
- Ölçüler ekran yüksekliğine bağlı: 720p, 1080p ve 4K'da aynı oranlarda; kenarlarda %5 güvenli alan.
- Hava durumu: Open-Meteo (15 dakikada bir). Şehir arama: Open-Meteo Geocoding.

## Yayınlama

Statik site: Cloudflare Pages / GitHub Pages'te build komutu olmadan, kök klasör yayınlanır.

## Lisans

MIT
