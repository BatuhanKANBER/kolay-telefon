/** Kolay mod ayarları. Alan adları Kotlin tarafındaki Profile ile birebir aynı olmalı. */

/** photo: uygulamanın klasörüne kopyalanmış fotoğrafın "file://" adresi. */
export type QuickContact = { name: string; number: string; photo?: string | null };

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
  // Ses
  ringVolumeOn: boolean;
  ringVolumePercent: number;
  callVolumeOn: boolean;
  callVolumePercent: number;
  mediaVolumeOn: boolean;
  mediaVolumePercent: number;
  // Basit ana ekran
  simpleHomeOn: boolean;
  sosButtonOn: boolean;
  homeTiles: HomeTile[];
  apps: string[];
  contacts: QuickContact[];
  contactLayout: ContactLayout;
  emergencyContact: QuickContact | null;
  settingsPin: string;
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
