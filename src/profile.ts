/** Kolay mod ayarları. Alan adları Kotlin tarafındaki Profile ile birebir aynı olmalı. */

/** photo: uygulamanın klasörüne kopyalanmış fotoğrafın "file://" adresi. */
/** Hava durumu için seçilen yer. detail: aynı adlı yerleri ayırmak için ilçe / il. */
export type WeatherPlace = { name: string; detail: string; lat: number; lon: number };

/** Kişi düğmesinde ne görünsün. */
export type ContactDisplay = 'BOTH' | 'NAME' | 'PHOTO';

/** display: bu kişi için ayrı seçilmiş görünüm; yoksa Profile.contactDisplay geçerlidir. */
export type QuickContact = { name: string; number: string; photo?: string | null; display?: ContactDisplay | null };

/**
 * Alarm çalan hatırlatıcı (ör. ilaç saati).
 * days: 1 = Pazartesi … 7 = Pazar; boşsa her gün.
 */
export type Reminder = { id: string; label: string; hour: number; minute: number; days: number[]; on: boolean };

/** Hızlı arama kişilerinin ana ekrandaki görünümü: isimli liste ya da yalnızca fotoğraflı ızgara. */
export type ContactLayout = 'LIST' | 'GRID2' | 'GRID3' | 'GRID4';

export type HomeTile = 'PHONE' | 'MESSAGES' | 'CAMERA' | 'GALLERY' | 'CONTACTS';

export type Profile = {
  // Ekran
  fontScaleOn: boolean;
  fontScale: number;
  brightnessOn: boolean;
  brightnessPercent: number;
  screenTimeoutOn: boolean;
  screenTimeoutMs: number;
  portraitLockOn: boolean;
  hapticOn: boolean;
  /** Kolay mod açıkken bildirim / hızlı ayarlar menüsü açılmasın (erişilebilirlik izni gerekir). */
  statusBarLockOn: boolean;
  // Ses
  ringVolumeOn: boolean;
  ringVolumePercent: number;
  callVolumeOn: boolean;
  callVolumePercent: number;
  mediaVolumeOn: boolean;
  mediaVolumePercent: number;
  // Basit ana ekran
  simpleHomeOn: boolean;
  /** Basit ana ekranın zemin rengi (#RRGGBB). */
  homeBackground: string;
  sosButtonOn: boolean;
  /** Ana ekranın en üstünde hava durumu (yer seçildiyse). */
  weatherOn: boolean;
  weatherPlace: WeatherPlace | null;
  /** Arka plan hava durumuna göre değişsin. */
  weatherBackgroundOn: boolean;
  homeTiles: HomeTile[];
  apps: string[];
  contacts: QuickContact[];
  contactLayout: ContactLayout;
  /** Tüm kişiler için görünüm (kişide ayrıca seçilmediyse). */
  contactDisplay: ContactDisplay;
  emergencyContact: QuickContact | null;
  settingsPin: string;
  // Hatırlatıcılar
  reminders: Reminder[];
};

export const HOME_TILES: { key: HomeTile; label: string }[] = [
  { key: 'PHONE', label: 'Telefon' },
  { key: 'MESSAGES', label: 'Mesajlar' },
  { key: 'CAMERA', label: 'Kamera' },
  { key: 'GALLERY', label: 'Fotoğraflar' },
  { key: 'CONTACTS', label: 'Rehber' },
];

export const CONTACT_LAYOUTS: { value: ContactLayout; label: string; columns: number }[] = [
  { value: 'LIST', label: 'Liste', columns: 1 },
  { value: 'GRID2', label: "Izgara 2'li", columns: 2 },
  { value: 'GRID3', label: "Izgara 3'lü", columns: 3 },
  { value: 'GRID4', label: "Izgara 4'lü", columns: 4 },
];

export const CONTACT_DISPLAYS: { value: ContactDisplay; label: string }[] = [
  { value: 'BOTH', label: 'İsim ve fotoğraf' },
  { value: 'NAME', label: 'Yalnızca isim' },
  { value: 'PHOTO', label: 'Yalnızca fotoğraf' },
];

/** Kişinin ana ekranda nasıl görüneceği: kendi seçimi, yoksa tüm kişiler için olan. */
export const displayOf = (c: QuickContact, p: Pick<Profile, 'contactDisplay'>): ContactDisplay => c.display ?? p.contactDisplay;

export const displayLabel = (d: ContactDisplay) => CONTACT_DISPLAYS.find((x) => x.value === d)?.label ?? '';

/**
 * Ana ekran için zemin renkleri. Ara tonlar bilerek yok: her renk ya çok açık (üstünde koyu
 * yazı) ya da çok koyu (üstünde beyaz yazı), böylece yazılar her zaman yüksek kontrastla okunur.
 */
export const HOME_BACKGROUNDS: { value: string; label: string }[] = [
  // Açık renkler
  { value: '#F6F5F0', label: 'Krem' },
  { value: '#FFFFFF', label: 'Beyaz' },
  { value: '#ECEFF1', label: 'Gri' },
  { value: '#EFE4D2', label: 'Bej' },
  { value: '#FFF1C2', label: 'Sarı' },
  { value: '#FFE2CC', label: 'Şeftali' },
  { value: '#FBE1EA', label: 'Pembe' },
  { value: '#E9E1F7', label: 'Lila' },
  { value: '#DCEBFA', label: 'Mavi' },
  { value: '#D4F1EC', label: 'Turkuaz' },
  { value: '#DCF1DF', label: 'Yeşil' },
  // Koyu renkler
  { value: '#0E2A47', label: 'Lacivert' },
  { value: '#1B4332', label: 'Koyu yeşil' },
  { value: '#5A1A2B', label: 'Bordo' },
  { value: '#36225E', label: 'Mor' },
  { value: '#2B2F33', label: 'Antrasit' },
  { value: '#000000', label: 'Siyah' },
];

/** Zemin koyu mu? (koyuysa üstündeki yazılar açık renk olmalı) */
export function isDarkColor(hex: string) {
  const n = parseInt(hex.slice(1), 16);
  const [r, g, b] = [(n >> 16) & 255, (n >> 8) & 255, n & 255];
  return 0.299 * r + 0.587 * g + 0.114 * b < 128;
}

export const WEEK_DAYS: { value: number; label: string }[] = [
  { value: 1, label: 'Pzt' },
  { value: 2, label: 'Sal' },
  { value: 3, label: 'Çar' },
  { value: 4, label: 'Per' },
  { value: 5, label: 'Cum' },
  { value: 6, label: 'Cmt' },
  { value: 7, label: 'Paz' },
];

export const REMINDER_SUGGESTIONS = ['İlaç zamanı', 'Tansiyon ilacı', 'Şeker ilacı', 'Şeker ölçümü', 'Su için'];

export const twoDigits = (v: number) => String(v).padStart(2, '0');

export function reminderTime(r: Pick<Reminder, 'hour' | 'minute'>) {
  return `${twoDigits(r.hour)}:${twoDigits(r.minute)}`;
}

/** "Her gün", "Hafta içi" ya da "Pzt, Çar, Cum" */
export function reminderDays(days: number[]) {
  if (days.length === 0 || days.length === 7) return 'Her gün';
  if (days.length === 5 && [1, 2, 3, 4, 5].every((d) => days.includes(d))) return 'Hafta içi';
  if (days.length === 2 && days.includes(6) && days.includes(7)) return 'Hafta sonu';
  return WEEK_DAYS.filter((d) => days.includes(d.value)).map((d) => d.label).join(', ');
}

export const newReminderId = () => Date.now().toString(36) + Math.random().toString(36).slice(2, 6);

export const FONT_SCALES: { value: number; label: string }[] = [
  { value: 1.0, label: 'Normal' },
  { value: 1.15, label: 'Biraz büyük' },
  { value: 1.3, label: 'Büyük' },
  { value: 1.5, label: 'Çok büyük' },
  { value: 1.8, label: 'Kocaman' },
  { value: 2.0, label: 'En büyük' },
];

export const TIMEOUTS: { value: number; label: string }[] = [
  { value: 60_000, label: '1 dk' },
  { value: 2 * 60_000, label: '2 dk' },
  { value: 5 * 60_000, label: '5 dk' },
  { value: 10 * 60_000, label: '10 dk' },
  { value: 30 * 60_000, label: '30 dk' },
];

/** Türkçe yüzde yazımı: %80 */
export const percent = (v: number) => `%${Math.round(v)}`;

export function parseProfile(json: string): Profile {
  const p = JSON.parse(json) as Profile;
  return { ...p, emergencyContact: p.emergencyContact ?? null };
}
