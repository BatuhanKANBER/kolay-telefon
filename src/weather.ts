import { useEffect, useState } from 'react';
import { AppState } from 'react-native';

import KolaySystem from '../modules/kolay-system';
import type { IconName } from './components/ui';
import type { WeatherPlace } from './profile';

/**
 * Hava durumu: Open-Meteo (ücretsiz, anahtar gerektirmez). Telefondan yalnızca seçilen yerin
 * koordinatları gönderilir; konum izni gerekmez.
 */

export type Weather = {
  /** Şu anki sıcaklık (°C). */
  temp: number;
  /** WMO hava kodu. */
  code: number;
  isDay: boolean;
  /** Bugünün en yüksek / en düşük sıcaklığı ve en yüksek yağış olasılığı (%). */
  max: number;
  min: number;
  rain: number | null;
  /** Bilginin alındığı an (ms). */
  at: number;
};

/** Bu süreden eski bilgi yenilenir. */
const STALE_MS = 30 * 60_000;
/** Bu süreden eski bilgi gösterilmez (yanıltmasın). */
const MAX_AGE_MS = 12 * 60 * 60_000;
const TIMEOUT_MS = 15_000;

async function getJsonOnce(url: string): Promise<any> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);
  try {
    const res = await fetch(url, { signal: controller.signal });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return await res.json();
  } finally {
    clearTimeout(timer);
  }
}

/** Bağlantı hatasında bir kez daha dener (zayıf mobil bağlantı). */
async function getJson(url: string): Promise<any> {
  try {
    return await getJsonOnce(url);
  } catch {
    await new Promise((r) => setTimeout(r, 1500));
    return getJsonOnce(url);
  }
}

/** Karşılaştırma için: küçük harf, Türkçe harfler sadeleşir ("İstanbul" = "istanbul" = "Istanbul"). */
const fold = (s: string) =>
  s
    .replace(/İ/g, 'i')
    .replace(/I/g, 'ı')
    .toLowerCase()
    .replace(/ı/g, 'i')
    .replace(/ş/g, 's')
    .replace(/ğ/g, 'g')
    .replace(/ü/g, 'u')
    .replace(/ö/g, 'o')
    .replace(/ç/g, 'c')
    .replace(/[âà]/g, 'a')
    .replace(/[îì]/g, 'i')
    .replace(/[ûù]/g, 'u');

/** "Nallıhan İlçesi" → "Nallıhan", "Bursa İli" → "Bursa". */
const shortAdmin = (s: string) => s.replace(/\s+(İlçesi|İli)$/, '');

async function geocode(name: string, count: number): Promise<WeatherPlace[]> {
  const data = await getJson(
    `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(name)}&count=${count}&language=tr&format=json`,
  );
  const results: any[] = Array.isArray(data?.results) ? data.results : [];
  const places = results
    .filter((r) => typeof r.latitude === 'number' && typeof r.longitude === 'number' && r.name)
    .map((r) => {
      const admins: string[] = [r.admin2, r.admin1].filter(Boolean).map((x) => shortAdmin(String(x)));
      const parts = admins.filter((x, i) => fold(x) !== fold(String(r.name)) && admins.indexOf(x) === i);
      if (r.country_code !== 'TR' && r.country) parts.push(String(r.country));
      const place: WeatherPlace = { name: String(r.name), detail: parts.join(', '), lat: r.latitude, lon: r.longitude };
      return { place, tr: r.country_code === 'TR' };
    });
  // Türkiye'deki yerler önce; aynı ad + aynı il / ilçe bir kez.
  const seen = new Set<string>();
  return [...places.filter((p) => p.tr), ...places.filter((p) => !p.tr)]
    .map((p) => p.place)
    .filter((p) => {
      const key = `${fold(p.name)}|${fold(p.detail)}`;
      if (seen.has(key)) return false;
      seen.add(key);
      return true;
    });
}

/**
 * Yer arama (ör. "Kadıköy"). Aynı adlı çok yer olabileceğinden ilin / ilçenin adı da yazılabilir:
 * "Kadıköy İstanbul" ya da "Kadıköy, İstanbul".
 */
export async function searchPlaces(query: string): Promise<WeatherPlace[]> {
  const q = query.trim().replace(/\s+/g, ' ');
  if (q.length < 2) return [];
  let places = await geocode(q, 20);
  const words = q.split(/[ ,]+/).filter(Boolean);
  // Tam ad bulunamadıysa: baştaki kelime(ler) yer adı, kalanlar il / ilçe.
  for (let k = words.length - 1; places.length === 0 && k >= 1; k--) {
    const rest = words.slice(k).map(fold);
    places = (await geocode(words.slice(0, k).join(' '), 100)).filter((p) => rest.every((w) => fold(p.detail).includes(w)));
  }
  return places.slice(0, 20);
}

export async function fetchWeather(place: WeatherPlace): Promise<Weather> {
  const data = await getJson(
    'https://api.open-meteo.com/v1/forecast' +
      `?latitude=${place.lat.toFixed(4)}&longitude=${place.lon.toFixed(4)}` +
      '&current=temperature_2m,weather_code,is_day' +
      '&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max' +
      '&timezone=auto&forecast_days=1',
  );
  const c = data?.current;
  const d = data?.daily;
  if (typeof c?.temperature_2m !== 'number' || typeof c?.weather_code !== 'number') throw new Error('Eksik yanıt');
  return {
    temp: c.temperature_2m,
    code: c.weather_code,
    isDay: c.is_day !== 0,
    max: d?.temperature_2m_max?.[0] ?? c.temperature_2m,
    min: d?.temperature_2m_min?.[0] ?? c.temperature_2m,
    rain: typeof d?.precipitation_probability_max?.[0] === 'number' ? d.precipitation_probability_max[0] : null,
    at: Date.now(),
  };
}

/** behind: arkada kalan ikinci simge (parçalı bulutlu: bulutun arkasında güneş / ay). */
export type Look = { text: string; icon: IconName; color: string; behind?: { icon: IconName; color: string } };

const SUN = '#F59E0B';
const MOON = '#9FA8DA';
const CLOUD = '#78909C';
const RAIN = '#1E88E5';
const SNOW = '#4FC3F7';
const STORM = '#7E57C2';

/** WMO hava kodunun Türkçe adı, simgesi ve rengi. */
export function describe(code: number, isDay: boolean): Look {
  const sky = (text: string): Look => (isDay ? { text, icon: 'wb-sunny', color: SUN } : { text, icon: 'nightlight', color: MOON });
  switch (code) {
    case 0:
      return sky(isDay ? 'Güneşli' : 'Açık');
    case 1:
      return sky('Az bulutlu');
    case 2:
      return {
        text: 'Parçalı bulutlu',
        icon: 'cloud',
        color: CLOUD,
        behind: isDay ? { icon: 'wb-sunny', color: SUN } : { icon: 'nightlight', color: MOON },
      };
    case 3:
      return { text: 'Kapalı', icon: 'cloud', color: CLOUD };
    case 45:
    case 48:
      return { text: 'Sisli', icon: 'foggy', color: CLOUD };
    case 51:
    case 53:
    case 55:
      return { text: 'Çiseliyor', icon: 'grain', color: RAIN };
    case 56:
    case 57:
      return { text: 'Dondurucu çisenti', icon: 'ac-unit', color: SNOW };
    case 61:
      return { text: 'Hafif yağmurlu', icon: 'water-drop', color: RAIN };
    case 63:
      return { text: 'Yağmurlu', icon: 'water-drop', color: RAIN };
    case 65:
      return { text: 'Şiddetli yağmur', icon: 'umbrella', color: RAIN };
    case 66:
    case 67:
      return { text: 'Dondurucu yağmur', icon: 'ac-unit', color: SNOW };
    case 71:
      return { text: 'Hafif karlı', icon: 'ac-unit', color: SNOW };
    case 73:
      return { text: 'Karlı', icon: 'ac-unit', color: SNOW };
    case 75:
      return { text: 'Yoğun kar', icon: 'ac-unit', color: SNOW };
    case 77:
      return { text: 'Kar taneleri', icon: 'ac-unit', color: SNOW };
    case 80:
      return { text: 'Hafif sağanak', icon: 'umbrella', color: RAIN };
    case 81:
      return { text: 'Sağanak yağış', icon: 'umbrella', color: RAIN };
    case 82:
      return { text: 'Şiddetli sağanak', icon: 'umbrella', color: RAIN };
    case 85:
    case 86:
      return { text: 'Kar sağanağı', icon: 'cloudy-snowing', color: SNOW };
    case 95:
      return { text: 'Gök gürültülü fırtına', icon: 'thunderstorm', color: STORM };
    case 96:
    case 99:
      return { text: 'Dolulu fırtına', icon: 'thunderstorm', color: STORM };
    default:
      return { text: 'Bulutlu', icon: 'cloud', color: CLOUD };
  }
}

/** Ana ekranda çizilen hava sahnesi. */
export type SceneKind = 'clear' | 'partly' | 'cloudy' | 'fog' | 'drizzle' | 'rain' | 'snow' | 'storm';

/** WMO kodu → sahne ve yoğunluk (0–1: hafif/orta/şiddetli yağış, yoğun kar). */
export function sceneFor(code: number): { kind: SceneKind; heavy: number } {
  if (code === 0) return { kind: 'clear', heavy: 0 };
  if (code === 1) return { kind: 'clear', heavy: 0.5 }; // az bulutlu: güneşli, tek küçük bulut
  if (code === 2) return { kind: 'partly', heavy: 0 };
  if (code === 45 || code === 48) return { kind: 'fog', heavy: 0 };
  if (code >= 51 && code <= 57) return { kind: 'drizzle', heavy: 0 };
  if (code === 61 || code === 66 || code === 80) return { kind: 'rain', heavy: 0 };
  if (code === 63 || code === 81) return { kind: 'rain', heavy: 0.5 };
  if (code === 65 || code === 67 || code === 82) return { kind: 'rain', heavy: 1 };
  if (code === 71 || code === 77 || code === 85) return { kind: 'snow', heavy: 0 };
  if (code === 73) return { kind: 'snow', heavy: 0.5 };
  if (code === 75 || code === 86) return { kind: 'snow', heavy: 1 };
  if (code >= 95) return { kind: 'storm', heavy: 1 };
  return { kind: 'cloudy', heavy: 0 };
}

/**
 * Hava durumuna göre ana ekran zemini: yukarıdan aşağı yumuşak bir geçiş. Her temanın iki rengi de
 * ya açık (üstünde koyu yazı) ya da koyu (üstünde beyaz yazı); yazılar hep okunaklı kalır (ikincil
 * yazı bile en az 4,5:1). base: üst renk; yazı rengi ve durum çubuğu simgeleri buna göre seçilir.
 */
export type Sky = { base: string; gradient: string; kind: SceneKind; heavy: number; isDay: boolean };

/** Yukarıdan aşağı renkler (2 ya da 3 durak); ilki üst renk (base). */
const DAY: Record<SceneKind, string[]> = {
  clear: ['#74BFF2', '#C4E4FA 60%', '#FFF3D6'], // güneşli: canlı mavi gökyüzü, en altta güneş ışığı (yeşile çalmadan)
  partly: ['#A8BCCC', '#E4E9EE'], // parçalı bulutlu: daha soluk, gri-mavi
  cloudy: ['#B9C3CD', '#E4E8EC'],
  fog: ['#C4CBD1', '#E8EBED'],
  drizzle: ['#A9BCCD', '#DCE4EB'],
  rain: ['#A3B7C9', '#D3DDE6'],
  snow: ['#A9BDD1', '#CBD8E5'],
  storm: ['#3A3350', '#1F1B2E'],
};
const NIGHT: Record<SceneKind, string[]> = {
  clear: ['#0B1A33', '#1E3358'],
  partly: ['#1A2638', '#2E3A4E'],
  cloudy: ['#1E2733', '#323D4A'],
  fog: ['#222A33', '#363F49'],
  drizzle: ['#18242F', '#2B3B4A'],
  rain: ['#16222E', '#2A3A4A'],
  snow: ['#26364A', '#3A4B60'],
  storm: ['#1A1626', '#2C2540'],
};

export function skyFor(w: Pick<Weather, 'code' | 'isDay'>): Sky {
  const { kind, heavy } = sceneFor(w.code);
  const stops = (w.isDay ? DAY : NIGHT)[kind];
  return { base: stops[0], gradient: `linear-gradient(to bottom, ${stops.join(', ')})`, kind, heavy, isDay: w.isDay };
}

/** Ayarlarda "görünümleri dene" için örnek havalar. */
export const SAMPLE_WEATHERS: { label: string; weather: Weather }[] = [
  { label: 'Güneşli', weather: { temp: 24, code: 0, isDay: true, max: 26, min: 15, rain: 0, at: 0 } },
  { label: 'Parçalı bulutlu', weather: { temp: 19, code: 2, isDay: true, max: 21, min: 12, rain: 10, at: 0 } },
  { label: 'Sisli', weather: { temp: 7, code: 45, isDay: true, max: 10, min: 3, rain: 20, at: 0 } },
  { label: 'Yağmurlu', weather: { temp: 12, code: 63, isDay: true, max: 14, min: 8, rain: 90, at: 0 } },
  { label: 'Karlı', weather: { temp: -2, code: 73, isDay: true, max: 0, min: -5, rain: 85, at: 0 } },
  { label: 'Fırtınalı', weather: { temp: 17, code: 95, isDay: true, max: 20, min: 13, rain: 95, at: 0 } },
  { label: 'Gece', weather: { temp: 9, code: 0, isDay: false, max: 16, min: 6, rain: 0, at: 0 } },
];

/** -0,4 → "0", 12,6 → "13" (eksi sıfır gösterilmez). */
export const degrees = (t: number) => `${Math.round(t) === 0 ? 0 : Math.round(t)}°`;

const cacheKey = (p: WeatherPlace) => `weather:${p.lat.toFixed(3)},${p.lon.toFixed(3)}`;

function readCache(p: WeatherPlace): Weather | null {
  try {
    const raw = KolaySystem.getCache(cacheKey(p));
    const w = raw ? (JSON.parse(raw) as Weather) : null;
    return w && typeof w.temp === 'number' && typeof w.at === 'number' ? w : null;
  } catch {
    return null;
  }
}

export type WeatherState = { weather: Weather | null; failed: boolean };

/**
 * Seçilen yerin hava durumu: önce son bilinen (önbellekten), sonra internetten. Ekran açıkken
 * yarım saatte bir, uygulamaya dönülünce de bilgi eskiyse yenilenir.
 */
export function useWeather(place: WeatherPlace | null): WeatherState {
  const [state, setState] = useState<WeatherState>(() => ({ weather: place ? readCache(place) : null, failed: false }));

  useEffect(() => {
    if (!place) {
      setState({ weather: null, failed: false });
      return;
    }
    let alive = true;
    let current = readCache(place);
    setState({ weather: current, failed: false });

    const refresh = async (force: boolean) => {
      if (!force && current && Date.now() - current.at < STALE_MS) return;
      try {
        const w = await fetchWeather(place);
        current = w;
        KolaySystem.setCache(cacheKey(place), JSON.stringify(w));
        if (alive) setState({ weather: w, failed: false });
      } catch {
        if (alive) setState((s) => ({ ...s, failed: true }));
      }
    };

    refresh(false);
    const timer = setInterval(() => {
      if (AppState.currentState === 'active') refresh(true);
    }, STALE_MS);
    const sub = AppState.addEventListener('change', (s) => {
      if (s === 'active') refresh(false);
    });
    return () => {
      alive = false;
      clearInterval(timer);
      sub.remove();
    };
  }, [place?.lat, place?.lon]); // eslint-disable-line react-hooks/exhaustive-deps

  const fresh = state.weather && Date.now() - state.weather.at < MAX_AGE_MS ? state.weather : null;
  return { weather: fresh, failed: state.failed };
}
