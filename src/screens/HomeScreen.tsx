import { useEffect, useMemo, useState } from 'react';
import { AppState, Pressable, ScrollView, StyleSheet, ToastAndroid, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import KolaySystem, { type Battery } from '../../modules/kolay-system';
import { AppIcon } from '../components/AppIcon';
import { Dialog, DialogButton, PinEntryDialog } from '../components/Dialogs';
import { MaxFontScale, Txt } from '../components/Txt';
import { Icon, initialOf, type IconName } from '../components/ui';
import { HOME_TILES, type HomeTile, type QuickContact } from '../profile';
import { useKolay } from '../store';
import { home } from '../theme';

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
 * Yaşlı kullanıcının gördüğü ana ekran: büyük saat, ACİL düğmesi, hızlı arama kişileri ve
 * büyük uygulama düğmeleri.
 */
export function HomeScreen({ preview = false, onExitPreview }: { preview?: boolean; onExitPreview?: () => void }) {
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

  const rows: Tile[][] = [];
  for (let i = 0; i < tiles.length; i += 2) rows.push(tiles.slice(i, i + 2));

  return (
    <MaxFontScale.Provider value={1.15}>
      <View style={[styles.screen, { paddingTop: insets.top }]}>
        <ScrollView contentContainerStyle={[styles.content, { paddingTop: 12, paddingBottom: insets.bottom + 12 }]}>
          {preview ? (
            <View style={styles.preview}>
              <Txt style={styles.previewText}>ÖNİZLEME – Kolay mod açılınca ana ekran böyle görünür.</Txt>
              <Pressable style={styles.previewButton} onPress={onExitPreview} accessibilityRole="button">
                <Txt style={styles.previewButtonText}>Kapat</Txt>
              </Pressable>
            </View>
          ) : null}

          <Clock />

          <Pressable
            style={({ pressed }) => [styles.sos, pressed && styles.pressed]}
            onPress={() => setAskSos(true)}
            accessibilityRole="button"
          >
            <Icon name="warning" size={44} color="#fff" />
            <Txt style={styles.sosText}>ACİL YARDIM</Txt>
          </Pressable>

          {profile.contacts.map((c, i) => (
            <ContactButton key={`${c.number}-${i}`} contact={c} onPress={() => KolaySystem.call(c.number)} />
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
            <Icon name="settings" size={22} color={home.subtle} />
            <Txt style={styles.settingsText}>Ayarlar</Txt>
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

function Clock() {
  const now = useNow();
  const battery = useBattery();
  const time = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
  const date = `${now.getDate()} ${MONTHS[now.getMonth()]} ${DAYS[now.getDay()]}`;
  const low = battery != null && battery.percent <= 20 && !battery.charging;

  return (
    <View style={styles.clock}>
      <Txt style={styles.time}>{time}</Txt>
      <Txt style={styles.date}>{date}</Txt>
      {battery ? (
        <View style={styles.battery}>
          <Icon
            name={battery.charging ? 'battery-charging-full' : low ? 'battery-alert' : 'battery-full'}
            size={30}
            color={low ? home.sos : home.green}
          />
          <Txt style={[styles.batteryText, low && { color: home.sos, fontWeight: 'bold' }]}>
            {`Pil %${battery.percent}${battery.charging ? ' – şarj oluyor' : low ? ' – şarj edin!' : ''}`}
          </Txt>
        </View>
      ) : null}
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

function ContactButton({ contact, onPress }: { contact: QuickContact; onPress: () => void }) {
  return (
    <Pressable
      style={({ pressed }) => [styles.contact, pressed && styles.pressed]}
      onPress={onPress}
      accessibilityRole="button"
      accessibilityLabel={`${contact.name} ara`}
    >
      <View style={[styles.avatar, { backgroundColor: avatarColor(contact.name) }]}>
        <Txt style={styles.avatarText}>{initialOf(contact.name)}</Txt>
      </View>
      <View style={{ flex: 1 }}>
        <Txt style={styles.contactName} numberOfLines={2}>
          {contact.name}
        </Txt>
        <Txt style={styles.contactHint}>Aramak için dokunun</Txt>
      </View>
      <View style={styles.callCircle}>
        <Icon name="call" size={36} color="#fff" />
      </View>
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
  avatar: { width: 64, height: 64, borderRadius: 32, alignItems: 'center', justifyContent: 'center' },
  avatarText: { fontSize: 30, fontWeight: 'bold', color: '#fff' },
  contactName: { fontSize: 28, lineHeight: 32, fontWeight: 'bold', color: home.text },
  contactHint: { fontSize: 18, color: home.subtle },
  callCircle: { width: 64, height: 64, borderRadius: 32, backgroundColor: home.green, alignItems: 'center', justifyContent: 'center' },
  tileRow: { flexDirection: 'row', gap: 14 },
  tile: { flex: 1, height: 150, borderRadius: 24, alignItems: 'center', justifyContent: 'center', padding: 10, gap: 8, elevation: 2 },
  appTile: { backgroundColor: home.card, borderWidth: 2, borderColor: home.border },
  tileText: { fontSize: 24, lineHeight: 27, fontWeight: 'bold', textAlign: 'center' },
  settings: { flexDirection: 'row', alignItems: 'center', alignSelf: 'center', gap: 6, padding: 12, marginTop: 12 },
  settingsText: { fontSize: 16, color: home.subtle },
});
