"use strict";
/* NilTab TV — saat, namaz vakitleri, hava durumu ve büyük uygulama kısayolları.
   Kumanda: yön tuşları gezinir, OK açar, Geri ayarları kapatır. Sunucu yok; ayarlar tarayıcıda (localStorage). */

// ------------------------------------------------------------ ayarlar

const DIYANET_API = "https://nilsaver.abdullahnil.com";   // NilTab'ın Diyanet proxy'si (izinli adreslerden çalışır)

/* Uygulama kısayolları. Android TV/Google TV'de Chrome tabanlı tarayıcılar `intent:` bağlantısıyla uygulamayı
   açar; uygulama yoksa ya da tarayıcı desteklemiyorsa web sürümü açılır. Paket adları Android TV sürümleridir. */
const UYGULAMALAR = [
  { ad: "YouTube", alt: "Videolar", renk: "#e62117", ikon: "youtube", paket: "com.google.android.youtube.tv", web: "https://www.youtube.com/tv" },
  { ad: "Netflix", alt: "Diziler ve filmler", renk: "#b20710", ikon: "film", paket: "com.netflix.ninja", web: "https://www.netflix.com" },
  { ad: "Disney+", alt: "Diziler ve filmler", renk: "#0b3d91", ikon: "yildiz", paket: "com.disney.disneyplus", web: "https://www.disneyplus.com" },
  { ad: "Prime Video", alt: "Diziler ve filmler", renk: "#00a8e1", ikon: "oynat", paket: "com.amazon.amazonvideo.livingroom", web: "https://www.primevideo.com" },
  { ad: "S Sport Plus", alt: "Canlı spor", renk: "#d7141a", ikon: "top", paket: "com.ssportplus.androidtv", web: "https://www.ssportplus.com" },
  { ad: "YouTube Music", alt: "Müzik", renk: "#c4302b", ikon: "muzik", paket: "com.google.android.youtube.tvmusic", web: "https://music.youtube.com" },
  { ad: "tabii", alt: "TRT", renk: "#2b2d42", ikon: "tv", paket: "com.trt.tabii.android.tv", web: "https://www.tabii.com" },
  { ad: "Max", alt: "Diziler ve filmler", renk: "#002be7", ikon: "elmas", paket: "com.wbd.stream", web: "https://play.max.com" },
];

/* Sade ikonlar (24×24, çizgi): markaların logoları yerine her uygulamayı çağrıştıran basit şekiller. */
const IKONLAR = {
  youtube: '<rect x="2.5" y="5" width="19" height="14" rx="4"/><path d="M10 9.2v5.6l4.8-2.8z" fill="currentColor"/>',
  film: '<rect x="4" y="3" width="16" height="18" rx="2"/><path d="M8 3v18M16 3v18M4 8h4M4 12h4M4 16h4M16 8h4M16 12h4M16 16h4"/>',
  yildiz: '<path d="M12 3.5l2.4 5 5.5.7-4 3.8 1 5.4L12 15.8 7.1 18.4l1-5.4-4-3.8 5.5-.7z"/>',
  oynat: '<circle cx="12" cy="12" r="9"/><path d="M10 8.5v7l5.5-3.5z" fill="currentColor"/>',
  top: '<circle cx="12" cy="12" r="9"/><path d="M12 7.5l3.4 2.5-1.3 4h-4.2l-1.3-4zM12 3v4.5M15.4 10l4.4-1.4M14.1 14l2.7 3.8M9.9 14l-2.7 3.8M8.6 10L4.2 8.6"/>',
  muzik: '<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="3.2"/><path d="M11 10.4v3.2l2.6-1.6z" fill="currentColor"/>',
  tv: '<rect x="3" y="6" width="18" height="12" rx="2"/><path d="M8 21h8M9 2.5l3 3.5 3-3.5"/>',
  elmas: '<path d="M6 4h12l3 5-9 11L3 9z"/><path d="M3 9h18M9 4l3 16M15 4l-3 16"/>',
};


const ARKA_PLANLAR = [
  { ad: "Gece gökyüzü", tur: "resim", yol: "https://images.unsplash.com/photo-1506318137071-a8e063b4bec0?auto=format&fit=crop&w=1920&q=75" },
  { ad: "Sisli dağ", tur: "resim", yol: "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=1920&q=75" },
  { ad: "Sessiz göl", tur: "resim", yol: "https://images.unsplash.com/photo-1439853949127-fa647821ebb0?auto=format&fit=crop&w=1920&q=75" },
  { ad: "Kuzey ışıkları", tur: "resim", yol: "https://images.unsplash.com/photo-1483347756197-71ef80e95f73?auto=format&fit=crop&w=1920&q=75" },
  { ad: "Karlı zirve", tur: "resim", yol: "https://images.unsplash.com/photo-1486873249359-2731bd6dafc7?auto=format&fit=crop&w=1920&q=75" },
  { ad: "Doğa ve orman", tur: "resim", yol: "https://images.unsplash.com/photo-1447752875215-b2761acb3c5d?auto=format&fit=crop&w=1920&q=75" },
  { ad: "Uzay (video)", tur: "video", yol: "https://assets.mixkit.co/videos/preview/mixkit-stars-in-space-background-1611-large.mp4" },
  { ad: "Samanyolu (video)", tur: "video", yol: "https://assets.mixkit.co/videos/preview/mixkit-mysterious-pale-blue-galaxy-41662-large.mp4" },
  { ad: "Düz (koyu)", tur: "yok", yol: "" },
];

const VARSAYILAN = {
  sehir: "İzmir", enlem: 38.4237, boylam: 27.1428,
  kaynak: "otomatik", diyanet: 9560, arka: 0, saniye: true,
};

let A = Object.assign({}, VARSAYILAN, (() => { try { return JSON.parse(localStorage.getItem("niltabtv") || "{}"); } catch { return {}; } })());
const kaydet = () => { try { localStorage.setItem("niltabtv", JSON.stringify(A)); } catch { /* gizli mod */ } };

const $ = (id) => document.getElementById(id);
const iki = (n) => String(n).padStart(2, "0");
const ANDROID = /Android/i.test(navigator.userAgent);

function bildir(m, ms = 3200) {
  const b = $("bildirim");
  b.textContent = m;
  b.hidden = false;
  clearTimeout(bildir.t);
  bildir.t = setTimeout(() => { b.hidden = true; }, ms);
}

// ------------------------------------------------------------ arka plan

function arkaPlan() {
  const ap = ARKA_PLANLAR[A.arka] || ARKA_PLANLAR[0];
  const resim = $("ap-resim"), video = $("ap-video");
  resim.classList.remove("hazir");
  video.classList.remove("hazir");
  video.pause();
  if (ap.tur === "resim") {
    resim.onload = () => resim.classList.add("hazir");
    resim.src = ap.yol;
  } else if (ap.tur === "video") {
    video.src = ap.yol;
    video.oncanplay = () => { video.classList.add("hazir"); video.play().catch(() => {}); };
  }
}

// ------------------------------------------------------------ saat

const GUNLER = ["Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"];
const AYLAR = ["Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"];
let sonGun = null;

function saat() {
  const s = new Date();
  $("saat-sd").textContent = `${iki(s.getHours())}:${iki(s.getMinutes())}`;
  $("saat-sn").textContent = iki(s.getSeconds());
  const gun = s.toDateString();
  if (gun !== sonGun) {
    if (sonGun !== null) namazVakitleri();      // gece yarısı: yeni günün vakitleri
    sonGun = gun;
    $("tarih").textContent = `${s.getDate()} ${AYLAR[s.getMonth()]} ${s.getFullYear()}, ${GUNLER[s.getDay()]}`;
    try {
      $("hicri").textContent = new Intl.DateTimeFormat("tr-TR-u-ca-islamic", { day: "numeric", month: "long", year: "numeric" }).format(s);
    } catch { $("hicri").textContent = ""; }
  }
  siradaki();
}

// ------------------------------------------------------------ hava durumu

const HAVA = {
  0: ["☀️", "Açık"], 1: ["🌤️", "Çoğunlukla açık"], 2: ["⛅", "Parçalı bulutlu"], 3: ["☁️", "Bulutlu"],
  45: ["🌫️", "Sisli"], 48: ["🌫️", "Kırağı sisi"], 51: ["🌦️", "Hafif çisenti"], 53: ["🌦️", "Çisenti"], 55: ["🌧️", "Yoğun çisenti"],
  56: ["🌧️", "Dondurucu çisenti"], 57: ["🌧️", "Dondurucu çisenti"], 61: ["🌧️", "Hafif yağmur"], 63: ["🌧️", "Yağmurlu"],
  65: ["🌧️", "Şiddetli yağmur"], 66: ["🌧️", "Dondurucu yağmur"], 67: ["🌧️", "Dondurucu yağmur"], 71: ["🌨️", "Hafif kar"],
  73: ["🌨️", "Kar yağışlı"], 75: ["❄️", "Yoğun kar"], 77: ["🌨️", "Kar taneleri"], 80: ["🌦️", "Hafif sağanak"], 81: ["🌦️", "Sağanak"],
  82: ["⛈️", "Şiddetli sağanak"], 85: ["🌨️", "Kar sağanağı"], 86: ["🌨️", "Yoğun kar sağanağı"], 95: ["⛈️", "Fırtına"],
  96: ["⛈️", "Dolu fırtınası"], 99: ["⛈️", "Şiddetli fırtına"],
};
const hava = (kod) => HAVA[kod] || ["⛅", "Bulutlu"];

async function havaDurumu() {
  $("hava-yer").textContent = A.sehir;
  try {
    const y = await fetch(`https://api.open-meteo.com/v1/forecast?latitude=${A.enlem}&longitude=${A.boylam}` +
      "&current=temperature_2m,weather_code,is_day&hourly=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min" +
      "&timezone=auto&forecast_days=2");
    if (!y.ok) throw new Error(y.status);
    const v = await y.json();
    const [simge, durum] = hava(v.current.weather_code);
    $("hava-simge").textContent = v.current.is_day === 0 && v.current.weather_code <= 1 ? "🌙" : simge;
    $("hava-derece").textContent = `${Math.round(v.current.temperature_2m)}°`;
    $("hava-durum").textContent = durum;
    $("hava-uc").textContent = `En yüksek ${Math.round(v.daily.temperature_2m_max[0])}° · en düşük ${Math.round(v.daily.temperature_2m_min[0])}°`;
    // sonraki 6 saat (2 saat arayla)
    const simdi = Date.now();
    const saatler = v.hourly.time.map((t, i) => ({ t: new Date(t), d: v.hourly.temperature_2m[i], k: v.hourly.weather_code[i], gun: v.hourly.is_day[i] }))
      .filter((h) => h.t.getTime() > simdi).filter((_, i) => i % 2 === 0).slice(0, 6);
    $("hava-saatlik").replaceChildren(...saatler.map((h) => {
      const d = document.createElement("div");
      const s = document.createElement("span"); s.textContent = `${iki(h.t.getHours())}:00`;
      const i = document.createElement("i"); i.textContent = h.gun === 0 && h.k <= 1 ? "🌙" : hava(h.k)[0];
      const b = document.createElement("b"); b.textContent = `${Math.round(h.d)}°`;
      d.append(s, i, b);
      return d;
    }));
  } catch (e) {
    $("hava-durum").textContent = "Hava durumu alınamadı";
  }
}

// ------------------------------------------------------------ namaz vakitleri

const VAKITLER = [["imsak", "İmsak"], ["gunes", "Güneş"], ["ogle", "Öğle"], ["ikindi", "İkindi"], ["aksam", "Akşam"], ["yatsi", "Yatsı"]];
let vakit = null;      // { imsak: "05:58", … , yarinImsak: "05:59" }

const bugunMetni = (g = new Date()) => `${iki(g.getDate())}.${iki(g.getMonth() + 1)}.${g.getFullYear()}`;

async function diyanetten() {
  const anahtar = `niltabtv_diyanet_${A.diyanet}`;
  let veri = null;
  try {
    const onbellek = JSON.parse(localStorage.getItem(anahtar) || "null");
    if (onbellek && onbellek.v.some((g) => g.gregorianDateShort === bugunMetni())) veri = onbellek.v;
  } catch { veri = null; }
  if (!veri) {
    const y = await fetch(`${DIYANET_API}/api/PrayerTime/Monthly/${encodeURIComponent(A.diyanet)}`);
    if (!y.ok) throw new Error("Diyanet " + y.status);
    const j = await y.json();
    if (!j.success) throw new Error(j.message || "Diyanet");
    veri = j.data;
    try { localStorage.setItem(anahtar, JSON.stringify({ v: veri })); } catch { /* dolu */ }
  }
  const bugun = veri.find((g) => g.gregorianDateShort === bugunMetni());
  const yarin = veri.find((g) => g.gregorianDateShort === bugunMetni(new Date(Date.now() + 864e5)));
  if (!bugun) throw new Error("Diyanet: bugün yok");
  return { imsak: bugun.fajr, gunes: bugun.sunrise, ogle: bugun.dhuhr, ikindi: bugun.asr, aksam: bugun.maghrib, yatsi: bugun.isha,
           yarinImsak: yarin ? yarin.fajr : bugun.fajr };
}

async function hesaplanan() {
  const al = async (g) => {
    const y = await fetch(`https://api.aladhan.com/v1/timings/${bugunMetni(g).replace(/\./g, "-")}?latitude=${A.enlem}&longitude=${A.boylam}&method=13`);
    if (!y.ok) throw new Error("Aladhan " + y.status);
    return (await y.json()).data.timings;
  };
  const [b, y] = await Promise.all([al(new Date()), al(new Date(Date.now() + 864e5)).catch(() => null)]);
  const kes = (s) => String(s).slice(0, 5);
  return { imsak: kes(b.Fajr), gunes: kes(b.Sunrise), ogle: kes(b.Dhuhr), ikindi: kes(b.Asr), aksam: kes(b.Maghrib), yatsi: kes(b.Isha),
           yarinImsak: kes(y ? y.Fajr : b.Fajr) };
}

async function namazVakitleri() {
  const kaynakYaz = (m) => { $("namaz-kaynak").textContent = m; };
  try {
    if (A.kaynak === "hesap") throw new Error("hesap");
    vakit = await diyanetten();
    kaynakYaz("Diyanet");
  } catch (e) {
    if (A.kaynak === "diyanet") { kaynakYaz("Diyanet'e ulaşılamadı"); vakit = null; vakitleriYaz(); return; }
    try { vakit = await hesaplanan(); kaynakYaz(`${A.sehir} · hesaplama`); }
    catch { kaynakYaz("Vakitler alınamadı"); vakit = null; }
  }
  vakitleriYaz();
}

function vakitleriYaz() {
  document.querySelectorAll(".vakit").forEach((el) => {
    el.querySelector("strong").textContent = vakit ? vakit[el.dataset.v] : "--:--";
  });
  siradaki();
}

const dakika = (s) => { const [h, m] = s.split(":").map(Number); return h * 60 + m; };

function siradaki() {
  if (!vakit) return;
  const s = new Date();
  const simdiSn = s.getHours() * 3600 + s.getMinutes() * 60 + s.getSeconds();
  let sira = VAKITLER.findIndex(([k]) => dakika(vakit[k]) * 60 > simdiSn);
  let hedefSn, ad, saatMetni;
  if (sira === -1) { hedefSn = dakika(vakit.yarinImsak) * 60 + 86400; ad = "İmsak"; saatMetni = vakit.yarinImsak; }
  else { hedefSn = dakika(vakit[VAKITLER[sira][0]]) * 60; ad = VAKITLER[sira][1]; saatMetni = vakit[VAKITLER[sira][0]]; }
  const kalan = hedefSn - simdiSn;
  $("siradaki-ad").textContent = ad;
  $("siradaki-geri").textContent = `${iki(Math.floor(kalan / 3600))}:${iki(Math.floor(kalan % 3600 / 60))}:${iki(kalan % 60)}`;
  $("siradaki-saat").textContent = `${saatMetni}'de`;
  $("siradaki").classList.toggle("yakin", kalan <= 15 * 60);
  // içinde bulunulan vakit (bir öncekisi) vurgulanır, geçenler soluk
  const simdiki = sira === -1 ? 5 : sira - 1;
  document.querySelectorAll(".vakit").forEach((el, i) => {
    el.classList.toggle("simdi", i === simdiki);
    el.classList.toggle("gecti", sira !== -1 && i < simdiki);
  });
}

// ------------------------------------------------------------ uygulamalar

function uygulamaAc(u) {
  // APK içinde: uygulama doğrudan açılır (yüklü değilse Google Play sayfası)
  if (window.NilTabAndroid && u.paket) {
    const durum = window.NilTabAndroid.uygulamaAc(u.paket, u.web);
    bildir(durum === "acildi" ? `${u.ad} açılıyor…` : `${u.ad} yüklü değil; Google Play açılıyor`);
    return;
  }
  if (ANDROID && u.paket) {
    const fallback = encodeURIComponent(u.web);
    location.href = `intent://#Intent;action=android.intent.action.MAIN;category=android.intent.category.LEANBACK_LAUNCHER;package=${u.paket};S.browser_fallback_url=${fallback};end`;
  } else {
    location.href = u.web;
  }
  bildir(`${u.ad} açılıyor…`);
}

function uygulamalariCiz() {
  $("uygulamalar").replaceChildren(...UYGULAMALAR.map((u, i) => {
    const b = document.createElement("button");
    b.className = "uygulama gezilebilir";
    b.type = "button";
    b.style.setProperty("--renk", u.renk);
    b.setAttribute("aria-label", u.ad);
    const harf = document.createElement("span"); harf.className = "u-ikon";
    harf.innerHTML = `<svg viewBox="0 0 24 24" aria-hidden="true">${IKONLAR[u.ikon] || IKONLAR.oynat}</svg>`;
    const yazi = document.createElement("span"); yazi.className = "u-yazi" + (u.ad.length > 12 ? " uzun" : ""); yazi.textContent = u.ad;
    const alt = document.createElement("span"); alt.className = "u-alt"; alt.textContent = u.alt;
    b.append(harf, yazi, alt);
    b.addEventListener("click", () => uygulamaAc(u));
    if (i === 0) b.dataset.ilk = "1";
    return b;
  }));
}

// ------------------------------------------------------------ kumanda ile gezinme (uzamsal)

function gorunurGezilebilirler() {
  const kapsam = $("ayarlar").hidden ? document : $("ayarlar");
  return [...kapsam.querySelectorAll(".gezilebilir")].filter((el) => el.offsetParent !== null || el.getClientRects().length);
}

function yondeki(kaynak, yon) {
  const k = kaynak.getBoundingClientRect();
  const kx = k.left + k.width / 2, ky = k.top + k.height / 2;
  let en = null, enPuan = Infinity;
  for (const el of gorunurGezilebilirler()) {
    if (el === kaynak) continue;
    const r = el.getBoundingClientRect();
    const x = r.left + r.width / 2, y = r.top + r.height / 2;
    const dx = x - kx, dy = y - ky;
    const ileri = { sol: -dx, sag: dx, yukari: -dy, asagi: dy }[yon];
    if (ileri <= 2) continue;
    const yan = (yon === "sol" || yon === "sag") ? Math.abs(dy) : Math.abs(dx);
    const puan = ileri + yan * 2.2;
    if (puan < enPuan) { enPuan = puan; en = el; }
  }
  return en;
}

const TUSLAR = { ArrowLeft: "sol", ArrowRight: "sag", ArrowUp: "yukari", ArrowDown: "asagi" };

document.addEventListener("keydown", (e) => {
  const yon = TUSLAR[e.key];
  const aktif = document.activeElement;
  const yaziAlani = aktif && (aktif.tagName === "INPUT" && aktif.type !== "checkbox");
  if (yon) {
    // Metin kutusunda sağ/sol imleci taşır; yukarı/aşağı alanlar arasında gezer
    if (yaziAlani && (yon === "sol" || yon === "sag")) return;
    if (aktif && aktif.tagName === "SELECT" && (yon === "yukari" || yon === "asagi") && aktif.dataset.acik === "1") return;
    e.preventDefault();
    const kaynak = gorunurGezilebilirler().includes(aktif) ? aktif : null;
    const hedef = kaynak ? yondeki(kaynak, yon) : (document.querySelector('.uygulama[data-ilk="1"]') || gorunurGezilebilirler()[0]);
    if (hedef) hedef.focus();
    return;
  }
  if (e.key === "Escape" || e.key === "GoBack" || e.key === "BrowserBack" || e.keyCode === 4 || e.keyCode === 10009) {
    if (!$("ayarlar").hidden) { e.preventDefault(); ayarlariKapat(); }
    return;
  }
  if (e.key === "ContextMenu" || e.key === "m" || e.key === "M" || e.keyCode === 82) {   // Menü tuşu
    if ($("ayarlar").hidden && !yaziAlani) { e.preventDefault(); ayarlariAc(); }
  }
});

// Fare/dokunma kullanılırsa imleci göster
document.addEventListener("mousemove", () => {
  document.body.classList.add("fare");
  clearTimeout(document.body._t);
  document.body._t = setTimeout(() => document.body.classList.remove("fare"), 4000);
});

// ------------------------------------------------------------ ayarlar penceresi

function ayarlariAc() {
  $("ay-sehir").value = A.sehir;
  $("ay-sehir-sonuc").textContent = `${A.enlem.toFixed(3)}, ${A.boylam.toFixed(3)}`;
  $("ay-kaynak").value = A.kaynak;
  $("ay-diyanet").value = A.diyanet;
  $("ay-arka").replaceChildren(...ARKA_PLANLAR.map((a, i) => new Option(a.ad, i, false, i === A.arka)));
  $("ay-saniye").checked = A.saniye;
  ayarlariAc.taslak = { sehir: A.sehir, enlem: A.enlem, boylam: A.boylam };
  $("ayarlar").hidden = false;
  $("ay-sehir").focus();
}

/* APK: Android'in Geri tuşu önce buraya sorar; ayarlar açıksa kapatır (true), değilse uygulama kapanır. */
window.niltabGeri = () => {
  if (!$("ayarlar").hidden) { ayarlariKapat(); return true; }
  return false;
};

function ayarlariKapat() {
  $("ayarlar").hidden = true;
  $("ayar-ac").focus();
}

async function sehirAra() {
  const q = $("ay-sehir").value.trim();
  if (!q) return;
  $("ay-sehir-sonuc").textContent = "Aranıyor…";
  try {
    const y = await fetch(`https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(q)}&count=1&language=tr&format=json`);
    const j = await y.json();
    const r = j.results && j.results[0];
    if (!r) { $("ay-sehir-sonuc").textContent = "Bulunamadı"; return; }
    ayarlariAc.taslak = { sehir: r.name, enlem: r.latitude, boylam: r.longitude };
    $("ay-sehir").value = r.name;
    $("ay-sehir-sonuc").textContent = `${r.name}${r.admin1 ? ", " + r.admin1 : ""}${r.country ? ", " + r.country : ""}`;
  } catch {
    $("ay-sehir-sonuc").textContent = "Arama yapılamadı";
  }
}

$("ay-sehir-ara").addEventListener("click", sehirAra);
$("ay-sehir").addEventListener("keydown", (e) => { if (e.key === "Enter") { e.preventDefault(); sehirAra(); } });
$("ayar-ac").addEventListener("click", ayarlariAc);
$("ay-kapat").addEventListener("click", ayarlariKapat);
$("ay-kaydet").addEventListener("click", () => {
  Object.assign(A, ayarlariAc.taslak, {
    kaynak: $("ay-kaynak").value,
    diyanet: parseInt($("ay-diyanet").value, 10) || VARSAYILAN.diyanet,
    arka: parseInt($("ay-arka").value, 10) || 0,
    saniye: $("ay-saniye").checked,
  });
  kaydet();
  ayarlariKapat();
  uygula();
  bildir("Ayarlar kaydedildi");
});
document.querySelectorAll("select.gezilebilir").forEach((s) => {
  s.addEventListener("focus", () => { s.dataset.acik = "0"; });
  s.addEventListener("click", () => { s.dataset.acik = s.dataset.acik === "1" ? "0" : "1"; });
  s.addEventListener("change", () => { s.dataset.acik = "0"; });
});

// ------------------------------------------------------------ ekran yanmasına karşı küçük kaydırma

let kayma = 0;
function kaydir() {
  const yer = [[0, 0], [6, -4], [-5, 5], [4, 6], [-6, -5]][kayma++ % 5];
  $("ekran").style.transform = `translate(${yer[0] / 10}vw, ${yer[1] / 10}vh)`;
}

// ------------------------------------------------------------ başlat

function uygula() {
  document.body.classList.toggle("saniyesiz", !A.saniye);
  arkaPlan();
  havaDurumu();
  namazVakitleri();
}

uygulamalariCiz();
uygula();
// Saat her saniyenin tam başında güncellenir (setInterval kayar; saniyeler atlıyormuş gibi görünür)
(function tik() {
  saat();
  setTimeout(tik, 1000 - (Date.now() % 1000) + 15);
})();
setInterval(havaDurumu, 15 * 60 * 1000);
setInterval(namazVakitleri, 3 * 60 * 60 * 1000);
setInterval(kaydir, 3 * 60 * 1000);
setTimeout(() => { const ilk = document.querySelector('.uygulama[data-ilk="1"]'); if (ilk) ilk.focus(); }, 300);
