import { StatusBar } from 'expo-status-bar';
import { useEffect, useMemo, useState } from 'react';
import { AppState, Image, PermissionsAndroid, Pressable, ScrollView, StyleSheet, ToastAndroid, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import KolaySystem, { type Battery } from '../../modules/kolay-system';
import { AppIcon } from '../components/AppIcon';
import { Dialog, DialogButton, PinEntryDialog } from '../components/Dialogs';
import { WeatherScene } from '../components/WeatherScene';
import { MaxFontScale, Txt } from '../components/Txt';
import { Icon, initialOf, type IconName } from '../components/ui';
import {
  CONTACT_LAYOUTS,
  HOME_TILES,
  displayOf,
  isDarkColor,
  type ContactDisplay,
  type HomeTile,
  type QuickContact,
  type WeatherPlace,
} from '../profile';
import { refresh, useKolay } from '../store';
import { home } from '../theme';
import { degrees, describe, skyFor, useWeather, type Look, type Weather, type WeatherState } from '../weather';

const MONTHS = ['Ocak', 'Şubat', 'Mart', 'Nisan', 'Mayıs', 'Haziran', 'Temmuz', 'Ağustos', 'Eylül', 'Ekim', 'Kasım', 'Aralık'];
const DAYS = ['Pazar', 'Pazartesi', 'Salı', 'Çarşamba', 'Perşembe', 'Cuma', 'Cumartesi'];

const TILE_ICONS: Record<HomeTile, IconName> = {
  PHONE: 'call',
  MESSAGES: 'sms',
  CAMERA: 'photo-camera',
  GALLERY: 'photo-library',
  CONTACTS: 'contacts',
};

type Tile = { key: string; label: string; onPress: () => void } & (
  | { kind: 'builtin'; icon: IconName; color: string }
  | { kind: 'app'; pkg: string }
);

/**
 * Kişiyi arar. Doğrudan arama izni yoksa önce sorar: verilirse arama hemen başlar, verilmezse
 * numara tuş takımında açılır.
 */
async function callContact(number: string) {
  if (!KolaySystem.getStatus().callPhone) {
    try {
      await PermissionsAndroid.request(PermissionsAndroid.PERMISSIONS.CALL_PHONE);
      refresh();
    } catch {
      // İzin penceresi açılamadı: tuş takımıyla devam.
    }
  }
  KolaySystem.call(number);
}

/** Diziyi n'li satırlara böler. */
function chunk<T>(items: T[], n: number): T[][] {
  const rows: T[][] = [];
  for (let i = 0; i < items.length; i += n) rows.push(items.slice(i, i + n));
  return rows;
}

/**
 * Yaşlı kullanıcının gördüğü ana ekran: (isteğe bağlı) hava durumu, büyük saat, (isteğe bağlı) ACİL düğmesi, hızlı arama
 * kişileri (liste ya da fotoğraf ızgarası) ve büyük uygulama düğmeleri.
 */
export function HomeScreen({
  preview = false,
  sample,
  onExitPreview,
}: {
  preview?: boolean;
  /** Önizlemede örnek hava (ayarlardaki "görünümleri deneyin"). */
  sample?: Weather;
  onExitPreview?: () => void;
}) {
  const { profile } = useKolay();
  const insets = useSafeAreaInsets();
  const [askSos, setAskSos] = useState(false);
  const [askPin, setAskPin] = useState(false);

  const tiles = useMemo<Tile[]>(() => {
    const builtIns: Tile[] = HOME_TILES.filter((t) => profile.homeTiles.includes(t.key)).map((t) => ({
      kind: 'builtin',
      key: t.key,
      label: t.label,
      icon: TILE_ICONS[t.key],
      color: home.tiles[t.key],
      onPress: () => KolaySystem.openTile(t.key),
    }));
    const apps: Tile[] = profile.apps.flatMap((pkg) => {
      const label = KolaySystem.getAppLabel(pkg); // kaldırılmış uygulama: null
      return label ? [{ kind: 'app' as const, key: pkg, pkg, label, onPress: () => KolaySystem.openApp(pkg) }] : [];
    });
    return [...builtIns, ...apps];
  }, [profile.homeTiles, profile.apps]);

  const openSettings = () => {
    if (preview) onExitPreview?.();
    else if (profile.settingsPin) setAskPin(true);
    else KolaySystem.openSettings();
  };

  const rows = chunk(tiles, 2);
  const liveWeather = useWeather(profile.weatherOn ? profile.weatherPlace : null);
  const sampleState = useMemo<WeatherState | null>(
    () => (sample ? { weather: { ...sample, at: Date.now() }, failed: false } : null),
    [sample],
  );
  const weatherState = sampleState ?? liveWeather;
  const weatherPlace = profile.weatherPlace ?? (sample ? { name: 'Örnek', detail: '', lat: 0, lon: 0 } : null);
  // Hava durumuna göre zemin ve sahne (isteğe bağlı); bilgi yoksa seçilen renk.
  const sky =
    weatherState.weather && (sample || (profile.weatherOn && profile.weatherBackgroundOn)) ? skyFor(weatherState.weather) : null;
  const background = sky?.base ?? profile.homeBackground;
  const dark = isDarkColor(background);
  const ink = inkOn(background);

  // Gerçek ana ekranda durum çubuğu simgeleri ve pencere zemini de zemine uysun (önizlemede değil:
  // önizleme ayarlar ekranının içinde açılır).
  useEffect(() => {
    if (!preview) KolaySystem.setHomeBackground(sky?.base ?? null);
  }, [preview, sky?.base]);
  const columns = CONTACT_LAYOUTS.find((l) => l.value === profile.contactLayout)?.columns ?? 1;

  return (
    <MaxFontScale.Provider value={1.15}>
      {preview ? <StatusBar style={dark ? 'light' : 'dark'} /> : null}
      <View
        style={[
          styles.screen,
          { paddingTop: insets.top, backgroundColor: background },
          sky ? { experimental_backgroundImage: sky.gradient } : null,
        ]}
      >
        {sky ? <WeatherScene sky={sky} top={insets.top} /> : null}
        <ScrollView contentContainerStyle={[styles.content, { paddingTop: 12, paddingBottom: insets.bottom + 12 }]}>
          {preview ? (
            <View style={styles.preview}>
              <Txt style={styles.previewText}>
                {sample
                  ? `ÖRNEK – ${describe(sample.code, sample.isDay).text.toLocaleUpperCase('tr')}${sample.isDay ? '' : ' (GECE)'} havada ana ekran böyle görünür (bilgiler örnektir).`
                  : 'ÖNİZLEME – Kolay mod açılınca ana ekran böyle görünür.'}
              </Txt>
              <Pressable style={styles.previewButton} onPress={onExitPreview} accessibilityRole="button">
                <Txt style={styles.previewButtonText}>Kapat</Txt>
              </Pressable>
            </View>
          ) : null}

          {(profile.weatherOn || sample) && weatherPlace ? (
            <WeatherCard place={weatherPlace} state={weatherState} ink={ink} dark={dark} glass={sky != null} />
          ) : null}

          <Clock ink={ink} />

          {profile.sosButtonOn ? (
            <Pressable
              style={({ pressed }) => [styles.sos, pressed && styles.pressed]}
              onPress={() => setAskSos(true)}
              accessibilityRole="button"
            >
              <Icon name="warning" size={44} color="#fff" />
              <Txt style={styles.sosText}>ACİL YARDIM</Txt>
            </Pressable>
          ) : null}

          {columns === 1
            ? profile.contacts.map((c, i) => (
                <ContactButton
                  key={`${c.number}-${i}`}
                  contact={c}
                  display={displayOf(c, profile)}
                  onPress={() => void callContact(c.number)}
                />
              ))
            : chunk(profile.contacts, columns).map((row, r) => (
                <View key={r} style={[styles.tileRow, { gap: GRID_GAP[columns] }]}>
                  {row.map((c, i) => (
                    <ContactTile
                      key={`${c.number}-${i}`}
                      contact={c}
                      display={displayOf(c, profile)}
                      columns={columns}
                      onPress={() => void callContact(c.number)}
                    />
                  ))}
                  {Array.from({ length: columns - row.length }, (_, i) => (
                    <View key={`empty-${i}`} style={{ flex: 1 }} />
                  ))}
                </View>
              ))}

          {rows.map((row) => (
            <View key={row.map((t) => t.key).join()} style={styles.tileRow}>
              {row.map((t) => (
                <TileButton key={t.key} tile={t} />
              ))}
              {row.length === 1 ? <View style={{ flex: 1 }} /> : null}
            </View>
          ))}

          <Pressable
            style={styles.settings}
            onPress={() => ToastAndroid.show('Ayarları açmak için basılı tutun', ToastAndroid.SHORT)}
            onLongPress={openSettings}
            delayLongPress={1000}
            accessibilityRole="button"
            accessibilityHint="Ayarları açmak için basılı tutun"
          >
            <Icon name="settings" size={22} color={ink.subtle} />
            <Txt style={[styles.settingsText, { color: ink.subtle }]}>Ayarlar</Txt>
          </Pressable>
        </ScrollView>
      </View>

      {askSos ? (
        <Dialog
          visible
          big
          title="Acil yardım aransın mı?"
          onDismiss={() => setAskSos(false)}
          actions={
            <>
              <DialogButton big title="HAYIR" color={home.text} onPress={() => setAskSos(false)} />
              <DialogButton
                big
                filled
                title="EVET, ARA"
                color={home.sos}
                onPress={() => {
                  setAskSos(false);
                  KolaySystem.call(profile.emergencyContact?.number ?? '112');
                }}
              />
            </>
          }
        >
          <Txt style={{ fontSize: 22, color: home.text }}>
            {`${profile.emergencyContact?.name ?? '112 Acil Çağrı Merkezi'} aranacak.`}
          </Txt>
        </Dialog>
      ) : null}

      {askPin ? (
        <PinEntryDialog
          expected={profile.settingsPin}
          onDismiss={() => setAskPin(false)}
          onSuccess={() => {
            setAskPin(false);
            KolaySystem.openSettings();
          }}
        />
      ) : null}
    </MaxFontScale.Provider>
  );
}

// ---------------------------------------------------------------------------------------------
// Saat ve pil
// ---------------------------------------------------------------------------------------------

/** Dakika başında ve uygulamaya dönülünce güncellenen zaman. */
function useNow() {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    let timer: ReturnType<typeof setTimeout>;
    const schedule = () => {
      timer = setTimeout(() => {
        setNow(new Date());
        schedule();
      }, 60_000 - (Date.now() % 60_000) + 50);
    };
    schedule();
    const sub = AppState.addEventListener('change', (s) => {
      if (s === 'active') setNow(new Date());
    });
    return () => {
      clearTimeout(timer);
      sub.remove();
    };
  }, []);
  return now;
}

function useBattery() {
  const [battery, setBattery] = useState<Battery | null>(() => KolaySystem.getBattery());
  useEffect(() => {
    const read = () => setBattery(KolaySystem.getBattery());
    const timer = setInterval(read, 60_000);
    const sub = AppState.addEventListener('change', (s) => {
      if (s === 'active') read();
    });
    return () => {
      clearInterval(timer);
      sub.remove();
    };
  }, []);
  return battery;
}

/** Zemin rengine göre okunaklı yazı renkleri. */
type Ink = { text: string; subtle: string; ok: string; warn: string };

function inkOn(background: string): Ink {
  return isDarkColor(background)
    ? { text: '#FFFFFF', subtle: '#D6D6D6', ok: '#7BD88F', warn: '#FF8A80' }
    : { text: home.text, subtle: home.subtle, ok: home.green, warn: home.sos };
}

function Clock({ ink }: { ink: Ink }) {
  const now = useNow();
  const battery = useBattery();
  const time = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
  const date = `${now.getDate()} ${MONTHS[now.getMonth()]} ${DAYS[now.getDay()]}`;
  const low = battery != null && battery.percent <= 20 && !battery.charging;

  return (
    <View style={styles.clock}>
      <Txt style={[styles.time, { color: ink.text }]}>{time}</Txt>
      <Txt style={[styles.date, { color: ink.subtle }]}>{date}</Txt>
      {battery ? (
        <View style={styles.battery}>
          <Icon
            name={battery.charging ? 'battery-charging-full' : low ? 'battery-alert' : 'battery-full'}
            size={30}
            color={low ? ink.warn : ink.ok}
          />
          <Txt style={[styles.batteryText, { color: ink.subtle }, low && { color: ink.warn, fontWeight: 'bold' }]}>
            {`Pil %${battery.percent}${battery.charging ? ' – şarj oluyor' : low ? ' – şarj edin!' : ''}`}
          </Txt>
        </View>
      ) : null}
    </View>
  );
}

// ---------------------------------------------------------------------------------------------
// Hava durumu
// ---------------------------------------------------------------------------------------------

const hhmm = (ms: number) => {
  const d = new Date(ms);
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
};

/** Seçilen yerin şu anki hava durumu, bugünün en yüksek / en düşük sıcaklığı, yağış uyarısı. */
/** Hava simgesi; parçalı bulutluda bulutun arkasından güneş (gece ay) görünür. */
function WeatherIcon({ look, size }: { look: Look; size: number }) {
  if (!look.behind) return <Icon name={look.icon} size={size} color={look.color} />;
  return (
    <View style={{ width: size, height: size }}>
      <View style={{ position: 'absolute', right: -size * 0.04, top: -size * 0.06 }}>
        <Icon name={look.behind.icon} size={size * 0.66} color={look.behind.color} />
      </View>
      <View style={{ position: 'absolute', left: -size * 0.02, bottom: -size * 0.06 }}>
        <Icon name={look.icon} size={size * 0.86} color={look.color} />
      </View>
    </View>
  );
}

function WeatherCard(props: { place: WeatherPlace; state: WeatherState; ink: Ink; dark: boolean; glass: boolean }) {
  const { place, state, ink, dark, glass } = props;
  const { weather, failed } = state;
  // Hava sahnesi varken kart buzlu cam gibi: arkadaki gökyüzü hafifçe görünür, yazı okunaklı kalır.
  const cardStyle = [
    styles.weather,
    dark
      ? { backgroundColor: glass ? 'rgba(10,15,30,0.35)' : 'rgba(255,255,255,0.10)', borderColor: 'rgba(255,255,255,0.25)' }
      : glass
        ? { backgroundColor: 'rgba(255,255,255,0.62)', borderColor: 'rgba(255,255,255,0.9)' }
        : null,
  ];

  if (!weather) {
    return (
      <View style={cardStyle}>
        <Icon name="cloud" size={36} color={ink.subtle} />
        <Txt style={[styles.weatherSub, { color: ink.subtle, flex: 1 }]}>
          {failed ? `${place.name}: hava durumu şu an alınamıyor (internet yok).` : `${place.name}: hava durumu yükleniyor…`}
        </Txt>
      </View>
    );
  }

  const look = describe(weather.code, weather.isDay);
  const rainy = weather.rain != null && weather.rain >= 50;
  const old = Date.now() - weather.at > 60 * 60_000;
  const label =
    `Hava durumu, ${place.name}: ${degrees(weather.temp)} ${look.text}. ` +
    `Bugün en yüksek ${degrees(weather.max)}, en düşük ${degrees(weather.min)}.` +
    (rainy ? ` Yağış bekleniyor, yüzde ${weather.rain}.` : '');

  return (
    <View style={cardStyle} accessible accessibilityLabel={label}>
      <View style={styles.weatherMain}>
        <WeatherIcon look={look} size={60} />
        <Txt style={[styles.weatherTemp, { color: ink.text }]}>{degrees(weather.temp)}</Txt>
        <View style={styles.weatherBody}>
          <Txt style={[styles.weatherText, { color: ink.text }]} numberOfLines={2}>
            {look.text}
          </Txt>
          <Txt style={[styles.weatherSub, { color: ink.subtle }]} numberOfLines={2}>
            {`${place.name} · bugün ${degrees(weather.min)} ile ${degrees(weather.max)} arası`}
          </Txt>
        </View>
      </View>
      {rainy ? (
        <View style={styles.weatherRain}>
          <Icon name="umbrella" size={26} color={dark ? '#90CAF9' : '#1565C0'} />
          <Txt style={[styles.weatherRainText, { color: ink.text }]}>{`Bugün yağış bekleniyor (%${weather.rain})`}</Txt>
        </View>
      ) : null}
      {old ? <Txt style={[styles.weatherOld, { color: ink.subtle }]}>{`Son bilgi saat ${hhmm(weather.at)}`}</Txt> : null}
    </View>
  );
}

// ---------------------------------------------------------------------------------------------
// Düğmeler
// ---------------------------------------------------------------------------------------------

function avatarColor(name: string) {
  let h = 0;
  for (const ch of name) h = (h * 31 + ch.charCodeAt(0)) | 0;
  return home.avatars[Math.abs(h) % home.avatars.length];
}

function Avatar({ contact, size, radius }: { contact: QuickContact; size: number; radius: number }) {
  return contact.photo ? (
    <Image source={{ uri: contact.photo }} style={{ width: size, height: size, borderRadius: radius }} />
  ) : (
    <View style={[styles.avatar, { width: size, height: size, borderRadius: radius, backgroundColor: avatarColor(contact.name) }]}>
      <Txt style={[styles.avatarText, { fontSize: size * 0.47 }]}>{initialOf(contact.name)}</Txt>
    </View>
  );
}

/** Listedeki kişi: geniş düğme. Görünüme göre fotoğraf ve/veya isim. */
function ContactButton(props: { contact: QuickContact; display: ContactDisplay; onPress: () => void }) {
  const { contact, display } = props;
  return (
    <Pressable
      style={({ pressed }) => [styles.contact, display === 'PHOTO' && styles.contactPhotoOnly, pressed && styles.pressed]}
      onPress={props.onPress}
      accessibilityRole="button"
      accessibilityLabel={`${contact.name} ara`}
    >
      {display === 'PHOTO' ? <Avatar contact={contact} size={112} radius={24} /> : null}
      {display === 'BOTH' ? <Avatar contact={contact} size={64} radius={32} /> : null}
      {display === 'PHOTO' ? (
        <View style={{ flex: 1 }} />
      ) : (
        <View style={{ flex: 1 }}>
          <Txt style={[styles.contactName, display === 'NAME' && styles.contactNameOnly]} numberOfLines={2}>
            {contact.name}
          </Txt>
          <Txt style={styles.contactHint}>Aramak için dokunun</Txt>
        </View>
      )}
      <View style={styles.callCircle}>
        <Icon name="call" size={36} color="#fff" />
      </View>
    </Pressable>
  );
}

/** Izgara aralığı, köşe yuvarlaklığı ve yazı boyutları; sütun sayısına göre. */
const GRID_GAP: Record<number, number> = { 2: 14, 3: 12, 4: 10 };
const GRID_RADIUS: Record<number, number> = { 2: 24, 3: 20, 4: 16 };
const GRID_INITIAL: Record<number, number> = { 2: 80, 3: 56, 4: 40 };
const GRID_NAME: Record<number, number> = { 2: 28, 3: 21, 4: 16 };
const GRID_LABEL: Record<number, number> = { 2: 22, 3: 17, 4: 14 };

/**
 * Izgaradaki kişi (kare):
 * - Yalnızca fotoğraf: fotoğraf (yoksa renkli zemin üzerinde baş harf).
 * - Yalnızca isim: renkli zemin üzerinde büyük isim.
 * - İsim ve fotoğraf: fotoğraf, altında koyu şerit üzerinde isim.
 */
function ContactTile(props: { contact: QuickContact; display: ContactDisplay; columns: number; onPress: () => void }) {
  const { contact, display, columns } = props;
  return (
    <Pressable
      style={({ pressed }) => [
        styles.photoTile,
        { borderRadius: GRID_RADIUS[columns], backgroundColor: avatarColor(contact.name) },
        pressed && styles.pressed,
      ]}
      onPress={props.onPress}
      accessibilityRole="button"
      accessibilityLabel={`${contact.name} ara`}
    >
      {display === 'NAME' ? (
        <Txt
          style={[styles.tileName, { fontSize: GRID_NAME[columns], lineHeight: GRID_NAME[columns] * 1.15 }]}
          numberOfLines={columns === 4 ? 4 : 3}
          adjustsFontSizeToFit
          minimumFontScale={0.6}
        >
          {contact.name}
        </Txt>
      ) : contact.photo ? (
        <Image source={{ uri: contact.photo }} style={StyleSheet.absoluteFill} resizeMode="cover" />
      ) : (
        <Txt
          style={[
            styles.photoInitial,
            { fontSize: display === 'BOTH' ? GRID_INITIAL[columns] * 0.8 : GRID_INITIAL[columns] },
            display === 'BOTH' && { marginBottom: GRID_LABEL[columns] * 2 },
          ]}
        >
          {initialOf(contact.name)}
        </Txt>
      )}
      {display === 'BOTH' ? (
        <View style={styles.tileLabel}>
          <Txt style={[styles.tileLabelText, { fontSize: GRID_LABEL[columns], lineHeight: GRID_LABEL[columns] * 1.2 }]} numberOfLines={columns === 2 ? 2 : 1}>
            {contact.name}
          </Txt>
        </View>
      ) : null}
    </Pressable>
  );
}

function TileButton({ tile }: { tile: Tile }) {
  const isApp = tile.kind === 'app';
  return (
    <Pressable
      style={({ pressed }) => [
        styles.tile,
        isApp ? styles.appTile : { backgroundColor: tile.color },
        pressed && styles.pressed,
      ]}
      onPress={tile.onPress}
      accessibilityRole="button"
      accessibilityLabel={tile.label}
    >
      {tile.kind === 'app' ? <AppIcon pkg={tile.pkg} size={64} /> : <Icon name={tile.icon} size={64} color="#fff" />}
      <Txt style={[styles.tileText, { color: isApp ? home.text : '#fff' }]} numberOfLines={2}>
        {tile.label}
      </Txt>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: home.background },
  content: { paddingHorizontal: 16, gap: 14 },
  pressed: { opacity: 0.75 },
  preview: { flexDirection: 'row', alignItems: 'center', backgroundColor: home.preview, borderRadius: 16, padding: 12, gap: 8 },
  previewText: { flex: 1, fontSize: 16, color: home.text },
  previewButton: { backgroundColor: '#0B57D0', borderRadius: 20, paddingHorizontal: 16, paddingVertical: 10 },
  previewButtonText: { color: '#fff', fontWeight: '600', fontSize: 15 },
  clock: { alignItems: 'center' },
  time: { fontSize: 76, lineHeight: 84, fontWeight: 'bold', color: home.text },
  date: { fontSize: 26, color: home.subtle },
  battery: { flexDirection: 'row', alignItems: 'center', gap: 4, marginTop: 4 },
  batteryText: { fontSize: 22, color: home.subtle },
  sos: {
    height: 96,
    borderRadius: 24,
    backgroundColor: home.sos,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 14,
    elevation: 3,
  },
  sosText: { fontSize: 32, fontWeight: '900', color: '#fff' },
  weather: {
    borderRadius: 24,
    borderWidth: 2,
    borderColor: home.border,
    backgroundColor: home.card,
    paddingHorizontal: 16,
    paddingVertical: 12,
    flexDirection: 'row',
    flexWrap: 'wrap',
    alignItems: 'center',
    gap: 8,
  },
  weatherMain: { flexDirection: 'row', alignItems: 'center', gap: 10, flexGrow: 1, flexBasis: '100%' },
  weatherTemp: { fontSize: 52, lineHeight: 58, fontWeight: 'bold' },
  weatherBody: { flex: 1, minWidth: 110 },
  weatherText: { fontSize: 24, lineHeight: 28, fontWeight: 'bold' },
  weatherSub: { fontSize: 18, lineHeight: 23 },
  weatherRain: { flexDirection: 'row', alignItems: 'center', gap: 8, flexBasis: '100%' },
  weatherRainText: { fontSize: 20, fontWeight: 'bold', flex: 1 },
  weatherOld: { fontSize: 15, flexBasis: '100%' },
  contact: {
    minHeight: 100,
    borderRadius: 24,
    backgroundColor: home.card,
    borderWidth: 2,
    borderColor: home.border,
    flexDirection: 'row',
    alignItems: 'center',
    padding: 16,
    gap: 16,
    elevation: 1,
  },
  contactPhotoOnly: { paddingVertical: 12 },
  avatar: { alignItems: 'center', justifyContent: 'center' },
  avatarText: { fontSize: 30, fontWeight: 'bold', color: '#fff' },
  contactName: { fontSize: 28, lineHeight: 32, fontWeight: 'bold', color: home.text },
  contactNameOnly: { fontSize: 32, lineHeight: 36 },
  contactHint: { fontSize: 18, color: home.subtle },
  callCircle: { width: 64, height: 64, borderRadius: 32, backgroundColor: home.green, alignItems: 'center', justifyContent: 'center' },
  tileRow: { flexDirection: 'row', gap: 14 },
  photoTile: { flex: 1, aspectRatio: 1, overflow: 'hidden', alignItems: 'center', justifyContent: 'center', elevation: 2 },
  photoInitial: { fontWeight: 'bold', color: '#fff' },
  tileName: { fontWeight: 'bold', color: '#fff', textAlign: 'center', paddingHorizontal: 8 },
  tileLabel: {
    position: 'absolute',
    left: 0,
    right: 0,
    bottom: 0,
    paddingHorizontal: 6,
    paddingVertical: 6,
    backgroundColor: 'rgba(0,0,0,0.6)',
  },
  tileLabelText: { fontWeight: 'bold', color: '#fff', textAlign: 'center' },
  tile: { flex: 1, height: 150, borderRadius: 24, alignItems: 'center', justifyContent: 'center', padding: 10, gap: 8, elevation: 2 },
  appTile: { backgroundColor: home.card, borderWidth: 2, borderColor: home.border },
  tileText: { fontSize: 24, lineHeight: 27, fontWeight: 'bold', textAlign: 'center' },
  settings: { flexDirection: 'row', alignItems: 'center', alignSelf: 'center', gap: 6, padding: 12, marginTop: 12 },
  settingsText: { fontSize: 16, color: home.subtle },
});
