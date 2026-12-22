import { useEffect, useRef, useState, type ReactNode } from 'react';
import { AppState, Linking, Modal, PermissionsAndroid, Platform, Pressable, ScrollView, StyleSheet, Switch, ToastAndroid, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import KolaySystem, { type Report, type Status } from '../../modules/kolay-system';
import { AppIcon } from '../components/AppIcon';
import { AppPicker } from '../components/AppPicker';
import { ContactSorter } from '../components/ContactSorter';
import { ContactEntryDialog, Dialog, DialogButton, SetPinDialog, showAlert } from '../components/Dialogs';
import { ReminderDialog } from '../components/ReminderDialog';
import { WeatherPlaceDialog } from '../components/WeatherPlaceDialog';
import { Txt } from '../components/Txt';
import {
  Button,
  Chips,
  ColorSwatches,
  Divider,
  Hint,
  Icon,
  Initial,
  PercentStepper,
  Section,
  SubTitle,
  ToggleRow,
  Wrap,
  type IconName,
} from '../components/ui';
import {
  CONTACT_DISPLAYS,
  CONTACT_LAYOUTS,
  FONT_SCALES,
  HOME_BACKGROUNDS,
  HOME_TILES,
  TIMEOUTS,
  newReminderId,
  percent,
  reminderDays,
  reminderTime,
  type Profile,
  displayLabel,
  type ContactDisplay,
  type QuickContact,
  type Reminder,
} from '../profile';
import { activate, deactivate, refresh, updateProfile, useKolay } from '../store';
import { colors } from '../theme';
import { SAMPLE_WEATHERS, type Weather } from '../weather';
import { HomeScreen } from './HomeScreen';

type Update = (fn: (p: Profile) => Profile) => void;

const { CALL_PHONE, READ_CONTACTS } = PermissionsAndroid.PERMISSIONS;

/** İzinleri ister (verilmiş olanlar sorulmaz) ve durumu yeniler. */
async function requestPermissions(permissions: (typeof CALL_PHONE | typeof READ_CONTACTS)[]) {
  try {
    return await PermissionsAndroid.requestMultiple(permissions);
  } catch {
    return null;
  } finally {
    refresh();
  }
}

/** "İzin ver" düğmesi: Android artık sormuyorsa uygulamanın ayar sayfasını açar. */
async function grantPermission(permission: typeof CALL_PHONE | typeof READ_CONTACTS) {
  const result = await requestPermissions([permission]);
  if (result?.[permission] === PermissionsAndroid.RESULTS.NEVER_ASK_AGAIN) void Linking.openSettings();
}

/** Numaranın rehberdeki fotoğrafı. Hiç hata fırlatmaz: fotoğraf alınamasa da kişi eklenebilmeli. */
async function systemPhoto(number: string): Promise<string | null> {
  try {
    return await KolaySystem.getContactPhoto(number);
  } catch (e) {
    console.warn('Rehber fotoğrafı alınamadı', e);
    return null;
  }
}

/** Bakım verenin (yakının) kullandığı ayarlar ekranı. */
export function SettingsScreen() {
  const { profile, status } = useKolay();
  const insets = useSafeAreaInsets();
  const [preview, setPreview] = useState(false);
  const [previewSample, setPreviewSample] = useState<Weather | undefined>(undefined);

  // İzin ekranlarından dönünce durumu yenile.
  useEffect(() => {
    const sub = AppState.addEventListener('change', (s) => {
      if (s === 'active') refresh();
    });
    return () => sub.remove();
  }, []);

  const handle = (report: Report, failureTitle: string) => {
    if (report.failures.length > 0) {
      showAlert(failureTitle, report.failures.map((f) => `• ${f}`).join('\n'));
    }
    if (report.homeEnabled && !KolaySystem.getStatus().isDefaultHome) {
      KolaySystem.requestDefaultHome();
    }
    if (report.restoredHome) checkPreviousHomeIsBack(report.restoredHome);
  };

  const update: Update = (fn) => handle(updateProfile(fn), 'Ayar uygulanamadı');

  // Rehber izni yeni verildiyse fotoğrafı olmayan kişilere rehberdeki fotoğrafları ekle.
  const couldReadContacts = useRef(status.readContacts);
  useEffect(() => {
    const justGranted = status.readContacts && !couldReadContacts.current;
    couldReadContacts.current = status.readContacts;
    if (!justGranted) return;
    void (async () => {
      for (const { number } of profile.contacts.filter((c) => !c.photo)) {
        const photo = await systemPhoto(number);
        if (photo) {
          updateProfile((x) => ({
            ...x,
            contacts: x.contacts.map((c) => (c.number === number && !c.photo ? { ...c, photo } : c)),
          }));
        }
      }
    })();
  }, [status.readContacts, profile.contacts]);

  const onActivate = async () => {
    const st = KolaySystem.getStatus();
    if (st.needsWriteSettings && !st.writeSettings) {
      showAlert(
        'İzin gerekli',
        'Yazı boyutu, parlaklık gibi ayarları değiştirebilmek için "Sistem ayarlarını değiştirme" iznini ' +
          'açmanız gerekiyor.\n\nAçılan ekranda Kolay Telefon için izni açın, sonra geri dönüp tekrar ' +
          "AKTİFLEŞTİR'e basın.",
        [
          { text: 'Vazgeç', cancel: true },
          { text: 'İzin ekranını aç', onPress: () => KolaySystem.openWriteSettings() },
        ],
      );
      return;
    }
    if (profile.simpleHomeOn && !st.callPhone && (profile.contacts.length > 0 || (profile.sosButtonOn && profile.emergencyContact))) {
      await requestPermissions([CALL_PHONE]);
    }
    handle(activate(), 'Bazı ayarlar uygulanamadı');
  };

  const onDeactivate = () =>
    showAlert('Kolay mod kapatılsın mı?', 'Telefon, Kolay mod açılmadan önceki ayarlarına geri dönecek.', [
      { text: 'Vazgeç', cancel: true },
      { text: 'Evet, kapat', onPress: () => handle(deactivate(), 'Bazı ayarlar eski haline döndürülemedi') },
    ]);

  return (
    // Üst boşluk kaydırılmayan kapta: içerik kaydırılınca durum çubuğunun altına girmez.
    <View style={[styles.screen, { paddingTop: insets.top }]}>
      <ScrollView contentContainerStyle={[styles.content, { paddingTop: 8, paddingBottom: insets.bottom + 32 }]}>
        <Txt style={styles.appTitle}>Kolay Telefon</Txt>

        <ActivationCard active={status.active} onActivate={onActivate} onDeactivate={onDeactivate} />

        {!status.active && status.pendingRestore.length > 0 ? (
          <View style={[styles.notice, { backgroundColor: colors.redContainer }]}>
            <Txt style={styles.noticeTitle}>Bazı ayarlar henüz eski haline dönmedi</Txt>
            <Txt style={styles.body}>{status.pendingRestore.join(', ')}</Txt>
            <Hint>Gerekli izni verip tekrar deneyin.</Hint>
            <Button kind="tonal" title="Tekrar dene" onPress={() => handle(deactivate(), 'Bazı ayarlar eski haline döndürülemedi')} />
          </View>
        ) : null}

        {status.active && profile.simpleHomeOn && !status.isDefaultHome ? (
          <View style={[styles.notice, { backgroundColor: colors.primaryContainer }]}>
            <Txt style={styles.noticeTitle}>Basit ana ekran henüz varsayılan değil</Txt>
            <Txt style={styles.body}>Ana ekran tuşuna basınca Kolay Telefon açılsın diye onu varsayılan ana ekran yapın.</Txt>
            <Wrap>
              <Button title="Varsayılan yap" onPress={() => KolaySystem.requestDefaultHome()} />
              <Button kind="text" title="Ayarlardan seç" onPress={() => KolaySystem.openHomeSettings()} />
            </Wrap>
          </View>
        ) : null}

        <PermissionsSection status={status} simpleHomeOn={profile.simpleHomeOn} />
        <DisplaySection p={profile} update={update} />
        <SoundSection p={profile} update={update} />
        <RemindersSection p={profile} status={status} update={update} />
        <HomeSection
          p={profile}
          update={update}
          onPreview={(sample) => {
            setPreviewSample(sample);
            setPreview(true);
          }}
        />

        <View style={[styles.notice, { backgroundColor: colors.card, flexDirection: 'row', gap: 12 }]}>
          <Icon name="info" />
          <Txt style={[styles.body, { flex: 1 }]}>
            {'Kolay mod açılırken telefonun o anki ayarları kaydedilir. KAPAT\'a basınca hepsi eski haline döner.\n\n' +
              'Önemli: Uygulamayı silmeden önce Kolay modu kapatın; aksi halde değiştirilen ayarlar telefonda öyle kalır.'}
          </Txt>
        </View>
      </ScrollView>

      <Modal
        visible={preview}
        animationType="slide"
        statusBarTranslucent
        navigationBarTranslucent
        onRequestClose={() => setPreview(false)}
      >
        <HomeScreen preview sample={previewSample} onExitPreview={() => setPreview(false)} />
      </Modal>
    </View>
  );
}

/**
 * Basit ana ekran kapatılınca sistem genelde önceki ana ekrana kendiliğinden döner. Dönmediyse
 * (ör. önceden üçüncü parti bir ana ekran kullanılıyordu) kullanıcıya yol gösterir. Normal bir
 * uygulama varsayılan ana ekranı kendisi seçemez.
 */
function checkPreviousHomeIsBack(previous: string) {
  setTimeout(() => {
    refresh();
    const label = KolaySystem.getAppLabel(previous);
    if (!label) return; // uygulama kaldırılmış
    if (KolaySystem.getStatus().defaultHomePackage === previous) return;
    showAlert(
      'Eski ana ekranı seçin',
      `Telefon önceden "${label}" ana ekranını kullanıyordu. Açılacak ekrandan onu tekrar varsayılan ana ekran yapabilirsiniz.`,
      [
        { text: 'Daha sonra', cancel: true },
        { text: 'Ana ekran ayarlarını aç', onPress: () => KolaySystem.openHomeSettings() },
      ],
    );
  }, 700);
}

// ---------------------------------------------------------------------------------------------
// Üst kartlar
// ---------------------------------------------------------------------------------------------

function ActivationCard(props: { active: boolean; onActivate: () => void; onDeactivate: () => void }) {
  const { active } = props;
  return (
    <View style={[styles.activation, { backgroundColor: active ? colors.greenContainer : colors.card }]}>
      <View style={styles.activationHeader}>
        <Icon name={active ? 'check-circle' : 'power-settings-new'} size={44} color={active ? colors.green : colors.textMuted} />
        <View style={{ flex: 1 }}>
          <Txt style={styles.activationTitle}>{active ? 'Kolay mod AÇIK' : 'Kolay mod KAPALI'}</Txt>
          <Txt style={styles.body}>
            {active
              ? 'Seçtiğiniz ayarlar telefona uygulandı. Aşağıda yaptığınız değişiklikler anında uygulanır.'
              : 'Telefon şu an kendi ayarlarıyla çalışıyor. Aşağıdan ayarları seçip aktifleştirin.'}
          </Txt>
        </View>
      </View>
      {active ? (
        <Button large kind="outline" title="KAPAT – Eski ayarlara dön" onPress={props.onDeactivate} />
      ) : (
        <>
          <Button large kind="green" title="AKTİFLEŞTİR" onPress={props.onActivate} />
          <Hint>Aktifleştirdiğinizde telefonun mevcut ayarları kaydedilir; kapattığınızda aynen geri yüklenir.</Hint>
        </>
      )}
    </View>
  );
}

function PermissionsSection({ status, simpleHomeOn }: { status: Status; simpleHomeOn: boolean }) {
  return (
    <Section title="İzinler">
      {status.needsWriteSettings ? (
        <PermissionRow
          icon="settings"
          title="Sistem ayarlarını değiştirme"
          subtitle="Yazı boyutu, parlaklık, ekran süresi ve döndürme için gerekli."
          granted={status.writeSettings}
          onGrant={() => KolaySystem.openWriteSettings()}
        />
      ) : null}
      {simpleHomeOn ? (
        <PermissionRow
          icon="call"
          title="Doğrudan arama"
          subtitle="Ana ekrandaki kişilere tek dokunuşla arama için. Verilmezse numara tuşlanmış olarak açılır."
          granted={status.callPhone}
          onGrant={() => void grantPermission(CALL_PHONE)}
        />
      ) : null}
      {simpleHomeOn ? (
        <PermissionRow
          icon="contacts"
          title="Rehber fotoğrafları (isteğe bağlı)"
          subtitle="Hızlı arama kişilerinin rehberde kayıtlı fotoğrafı kendiliğinden kullanılsın."
          granted={status.readContacts}
          onGrant={() => void grantPermission(READ_CONTACTS)}
        />
      ) : null}
      <PermissionRow
        icon="do-not-disturb-on"
        title="Rahatsız Etmeyin erişimi (isteğe bağlı)"
        subtitle="Telefon sessizdeyken de zil sesini açıp geri alabilmek için."
        granted={status.dndAccess}
        onGrant={() => KolaySystem.openDndSettings()}
      />
    </Section>
  );
}

function PermissionRow(props: { icon: IconName; title: string; subtitle: string; granted: boolean; onGrant: () => void }) {
  return (
    <View style={styles.permission}>
      <Icon name={props.icon} size={28} />
      <View style={{ flex: 1 }}>
        <Txt style={styles.rowTitle}>{props.title}</Txt>
        <Hint>{props.subtitle}</Hint>
      </View>
      {props.granted ? (
        <Icon name="check-circle" size={32} color={colors.green} />
      ) : (
        <Button kind="tonal" title="İzin ver" onPress={props.onGrant} />
      )}
    </View>
  );
}

// ---------------------------------------------------------------------------------------------
// Ekran ve ses
// ---------------------------------------------------------------------------------------------

function DisplaySection({ p, update }: { p: Profile; update: Update }) {
  const nearestScale = FONT_SCALES.reduce((a, b) => (Math.abs(b.value - p.fontScale) < Math.abs(a.value - p.fontScale) ? b : a));
  return (
    <Section title="Ekran">
      <ToggleRow
        icon="text-fields"
        title="Yazı boyutu"
        subtitle="Tüm uygulamalarda yazıları büyütür."
        value={p.fontScaleOn}
        onChange={(on) => update((x) => ({ ...x, fontScaleOn: on }))}
      >
        <Chips
          options={FONT_SCALES.map((s) => ({ value: s.value, label: `${s.label} ${percent(s.value * 100)}` }))}
          selected={(v) => v === nearestScale.value}
          onSelect={(v) => update((x) => ({ ...x, fontScale: v }))}
        />
        {/* Önizleme: uygulamanın kendi yazı sınırından bağımsız, gerçek boyutta. */}
        <Txt allowFontScaling={false} style={{ fontSize: 16 * p.fontScale, color: colors.text }}>
          Örnek yazı: Merhaba!
        </Txt>
      </ToggleRow>
      <Divider />
      <ToggleRow
        icon="brightness-6"
        title="Ekran parlaklığı"
        subtitle="Ekranı sabit bir parlaklıkta tutar (otomatik parlaklık kapanır)."
        value={p.brightnessOn}
        onChange={(on) => update((x) => ({ ...x, brightnessOn: on }))}
      >
        <PercentStepper value={p.brightnessPercent} onChange={(v) => update((x) => ({ ...x, brightnessPercent: v }))} />
      </ToggleRow>
      <Divider />
      <ToggleRow
        icon="timer"
        title="Ekran kapanma süresi"
        subtitle="Ekran okurken hemen kararmasın."
        value={p.screenTimeoutOn}
        onChange={(on) => update((x) => ({ ...x, screenTimeoutOn: on }))}
      >
        <Chips options={TIMEOUTS} selected={(v) => v === p.screenTimeoutMs} onSelect={(v) => update((x) => ({ ...x, screenTimeoutMs: v }))} />
      </ToggleRow>
      <Divider />
      <ToggleRow
        icon="screen-lock-portrait"
        title="Ekranı dik tut"
        subtitle="Telefon yan çevrildiğinde ekran dönmez."
        value={p.portraitLockOn}
        onChange={(on) => update((x) => ({ ...x, portraitLockOn: on }))}
      />
      <Divider />
      <ToggleRow
        icon="vibration"
        title="Dokunuşta titreşim"
        subtitle="Bir şeye dokunulduğunu hissettirir."
        value={p.hapticOn}
        onChange={(on) => update((x) => ({ ...x, hapticOn: on }))}
      />
    </Section>
  );
}

function SoundSection({ p, update }: { p: Profile; update: Update }) {
  return (
    <Section title="Ses">
      <ToggleRow
        icon="ring-volume"
        title="Zil sesi"
        subtitle="Gelen aramalar duyulsun. Sessiz / titreşim modu kapanır."
        value={p.ringVolumeOn}
        onChange={(on) => update((x) => ({ ...x, ringVolumeOn: on }))}
      >
        <PercentStepper value={p.ringVolumePercent} onChange={(v) => update((x) => ({ ...x, ringVolumePercent: v }))} />
      </ToggleRow>
      <Divider />
      <ToggleRow
        icon="phone-in-talk"
        title="Görüşme sesi"
        subtitle="Konuşurken karşı taraf daha yüksek duyulur."
        value={p.callVolumeOn}
        onChange={(on) => update((x) => ({ ...x, callVolumeOn: on }))}
      >
        <PercentStepper value={p.callVolumePercent} onChange={(v) => update((x) => ({ ...x, callVolumePercent: v }))} />
      </ToggleRow>
      <Divider />
      <ToggleRow
        icon="music-note"
        title="Medya sesi"
        subtitle="Video, müzik ve sesli mesajlar."
        value={p.mediaVolumeOn}
        onChange={(on) => update((x) => ({ ...x, mediaVolumeOn: on }))}
      >
        <PercentStepper value={p.mediaVolumePercent} onChange={(v) => update((x) => ({ ...x, mediaVolumePercent: v }))} />
      </ToggleRow>
    </Section>
  );
}

// ---------------------------------------------------------------------------------------------
// Hatırlatıcılar
// ---------------------------------------------------------------------------------------------

/** Android 13+: bildirim izni penceresi; kalıcı reddedildiyse bildirim ayarları açılır. */
async function requestNotifications() {
  if (Platform.OS === 'android' && Number(Platform.Version) >= 33) {
    const result = await PermissionsAndroid.request(PermissionsAndroid.PERMISSIONS.POST_NOTIFICATIONS);
    if (result === PermissionsAndroid.RESULTS.NEVER_ASK_AGAIN) KolaySystem.openNotificationSettings();
  } else {
    KolaySystem.openNotificationSettings();
  }
  refresh();
}

const byTime = (a: Reminder, b: Reminder) => a.hour * 60 + a.minute - (b.hour * 60 + b.minute);

function RemindersSection({ p, status, update }: { p: Profile; status: Status; update: Update }) {
  const [editing, setEditing] = useState<Reminder | null>(null);
  const isNew = editing != null && !p.reminders.some((r) => r.id === editing.id);

  const save = (r: Reminder) => {
    setEditing(null);
    update((x) => ({
      ...x,
      reminders: (x.reminders.some((y) => y.id === r.id) ? x.reminders.map((y) => (y.id === r.id ? r : y)) : [...x.reminders, r]).sort(
        byTime,
      ),
    }));
    if (!KolaySystem.getStatus().notifications) void requestNotifications();
  };

  const test = async (label: string) => {
    if (!KolaySystem.getStatus().notifications) await requestNotifications();
    KolaySystem.testReminder(label);
  };

  const has = p.reminders.length > 0;
  return (
    <Section title="Hatırlatıcılar">
      <Hint>İlaç saati gibi hatırlatmalarda alarm çalar ve ekranda büyük yazıyla gösterilir. Yalnızca Kolay mod açıkken çalar.</Hint>

      {has && !status.notifications ? (
        <PermissionNotice text="Alarmın sesli çalması için bildirim izni gerekli." onPress={() => void requestNotifications()} />
      ) : null}
      {has && status.notifications && !status.fullScreenAlarms ? (
        <PermissionNotice
          text="Telefon kilitliyken alarm penceresinin açılabilmesi için izin verin."
          onPress={() => KolaySystem.openFullScreenAlarmSettings()}
        />
      ) : null}
      {has && !status.exactAlarms ? (
        <PermissionNotice text="Alarmların tam zamanında çalması için izin verin." onPress={() => KolaySystem.openExactAlarmSettings()} />
      ) : null}

      {p.reminders.map((r) => (
        <View key={r.id} style={styles.item}>
          <Pressable
            style={[styles.reminderMain, styles.itemBody]}
            onPress={() => setEditing(r)}
            accessibilityRole="button"
            accessibilityLabel={`${reminderTime(r)} ${r.label}, düzenle`}
          >
            <Txt style={[styles.reminderTime, !r.on && { color: colors.textMuted }]}>{reminderTime(r)}</Txt>
            <View style={{ flex: 1 }}>
              <Txt style={styles.itemTitle}>{r.label}</Txt>
              <Hint>{reminderDays(r.days)}</Hint>
            </View>
          </Pressable>
          <View style={styles.itemActions}>
            <Switch
              value={r.on}
              onValueChange={(on) => update((x) => ({ ...x, reminders: x.reminders.map((y) => (y.id === r.id ? { ...y, on } : y)) }))}
              trackColor={{ true: colors.primary, false: '#79747E' }}
              thumbColor={colors.white}
              accessibilityLabel={`${r.label} açık`}
            />
            <Pressable
              onPress={() => update((x) => ({ ...x, reminders: x.reminders.filter((y) => y.id !== r.id) }))}
              style={styles.remove}
              accessibilityRole="button"
              accessibilityLabel={`${r.label} sil`}
            >
              <Icon name="delete" color={colors.textMuted} />
            </Pressable>
          </View>
        </View>
      ))}

      <Button
        kind="outline"
        icon="alarm-add"
        title="Hatırlatıcı ekle"
        onPress={() => setEditing({ id: newReminderId(), label: 'İlaç zamanı', hour: 9, minute: 0, days: [], on: true })}
      />

      {editing ? (
        <ReminderDialog initial={editing} isNew={isNew} onSave={save} onTest={(l) => void test(l)} onDismiss={() => setEditing(null)} />
      ) : null}
    </Section>
  );
}

function PermissionNotice(props: { text: string; onPress: () => void }) {
  return (
    <View style={[styles.notice, { backgroundColor: colors.redContainer, flexDirection: 'row', alignItems: 'center', gap: 12 }]}>
      <Icon name="notifications-off" color={colors.red} />
      <Txt style={[styles.body, { flex: 1 }]}>{props.text}</Txt>
      <Button kind="tonal" title="İzin ver" onPress={props.onPress} />
    </View>
  );
}

// ---------------------------------------------------------------------------------------------
// Basit ana ekran
// ---------------------------------------------------------------------------------------------

type ContactTarget = 'quick' | 'emergency';

function HomeSection({ p, update, onPreview }: { p: Profile; update: Update; onPreview: (sample?: Weather) => void }) {
  const [appPicker, setAppPicker] = useState(false);
  const [manual, setManual] = useState<ContactTarget | null>(null);
  const [pinDialog, setPinDialog] = useState(false);
  const [sorting, setSorting] = useState(false);
  const [placeDialog, setPlaceDialog] = useState(false);

  const save = (target: ContactTarget, c: QuickContact) =>
    update((x) => (target === 'quick' ? { ...x, contacts: [...x.contacts, c] } : { ...x, emergencyContact: c }));

  // Doğrudan arama ve (hızlı arama kişilerinde) rehber fotoğrafı için; verilmezse de kişi eklenir.
  const askFor = (target: ContactTarget) => requestPermissions(target === 'quick' ? [CALL_PHONE, READ_CONTACTS] : [CALL_PHONE]);

  const saveWithPhoto = async (target: ContactTarget, c: QuickContact) =>
    save(target, target === 'quick' ? { ...c, photo: await systemPhoto(c.number) } : c);

  const pick = async (target: ContactTarget) => {
    await askFor(target);
    try {
      const c = await KolaySystem.pickContact();
      if (c) await saveWithPhoto(target, c);
    } catch (e) {
      const noApp = (e as { code?: string } | null)?.code === 'NO_CONTACTS_APP';
      ToastAndroid.show(
        noApp ? 'Rehber uygulaması bulunamadı, kişiyi elle ekleyin.' : 'Kişi eklenemedi, tekrar deneyin.',
        ToastAndroid.LONG,
      );
    }
  };

  return (
    <Section title="Basit ana ekran">
      <ToggleRow
        icon="home"
        title="Basit ana ekranı kullan"
        subtitle="Büyük düğmeli, sade bir ana ekran. Kapatınca telefonun eski ana ekranı geri gelir."
        value={p.simpleHomeOn}
        onChange={(on) => update((x) => ({ ...x, simpleHomeOn: on }))}
      >
        <Button kind="outline" icon="visibility" title="Ana ekranı önizle" onPress={() => onPreview()} />

        <ToggleRow
          icon="wb-sunny"
          title="Hava durumu"
          subtitle="Ana ekranın en üstünde: şu anki sıcaklık, gökyüzü, bugünün en düşük / en yüksek sıcaklığı ve yağış uyarısı."
          value={p.weatherOn}
          onChange={(on) => update((x) => ({ ...x, weatherOn: on }))}
        >
          {p.weatherPlace ? (
            <Txt style={styles.body}>
              {'Yer: '}
              <Txt style={{ fontWeight: 'bold' }}>{p.weatherPlace.name}</Txt>
              {p.weatherPlace.detail ? ` (${p.weatherPlace.detail})` : ''}
            </Txt>
          ) : (
            <Txt style={[styles.body, { color: colors.red }]}>Yer seçilmedi: hava durumu görünmez.</Txt>
          )}
          <Wrap>
            <Button
              kind="tonal"
              icon="place"
              title={p.weatherPlace ? 'Yeri değiştir' : 'Yer seç'}
              onPress={() => setPlaceDialog(true)}
            />
          </Wrap>
          <Hint>İnternet gerekir. Bağlantı yokken son alınan bilgi gösterilir.</Hint>
        </ToggleRow>
        {p.weatherOn ? (
          <ToggleRow
            icon="gradient"
            title="Arka plan havaya göre değişsin"
            subtitle="Güneşli havada mavi gökyüzü ve güneş, yağmurda damlalar, karda kar taneleri, bulutlu havada süzülen bulutlar, gece ay ve yıldızlar. Yazılar hep okunaklı kalır."
            value={p.weatherBackgroundOn}
            onChange={(on) => update((x) => ({ ...x, weatherBackgroundOn: on }))}
          >
            <Hint>Görünümleri deneyin (örnek bilgilerle önizler):</Hint>
            <Chips
              options={SAMPLE_WEATHERS.map((s) => ({ value: s.weather, label: s.label }))}
              selected={() => false}
              onSelect={(w) => onPreview(w)}
            />
            <Hint>Telefonda “animasyonları kaldır” açıksa resim hareketsiz durur.</Hint>
          </ToggleRow>
        ) : null}

        <SubTitle>Arka plan rengi</SubTitle>
        <ColorSwatches
          options={HOME_BACKGROUNDS}
          selected={p.homeBackground}
          onSelect={(c) => update((x) => ({ ...x, homeBackground: c }))}
        />
        {p.weatherOn && p.weatherBackgroundOn ? (
          <Hint>Arka plan hava durumuna göre değişiyor; bu renk yalnızca hava durumu alınamadığında kullanılır.</Hint>
        ) : null}

        <SubTitle>Düğmeler</SubTitle>
        <Chips
          options={HOME_TILES.map((t) => ({ value: t.key, label: t.label }))}
          selected={(k) => p.homeTiles.includes(k)}
          onSelect={(k) =>
            update((x) => ({
              ...x,
              homeTiles: x.homeTiles.includes(k) ? x.homeTiles.filter((t) => t !== k) : [...x.homeTiles, k],
            }))
          }
        />

        <SubTitle>Uygulamalar</SubTitle>
        {p.apps.length === 0 ? <Hint>Henüz uygulama eklenmedi (ör. WhatsApp).</Hint> : null}
        {p.apps.map((pkg) => {
          const label = KolaySystem.getAppLabel(pkg);
          return (
            <ItemRow
              key={pkg}
              leading={<AppIcon pkg={pkg} size={36} />}
              title={label ?? pkg}
              subtitle={label ? undefined : 'Yüklü değil'}
              onRemove={() => update((x) => ({ ...x, apps: x.apps.filter((a) => a !== pkg) }))}
            />
          );
        })}
        <Button kind="outline" icon="apps" title="Uygulama ekle / çıkar" onPress={() => setAppPicker(true)} />

        <SubTitle>Hızlı arama kişileri</SubTitle>
        {p.contacts.length === 0 ? <Hint>Ana ekranda büyük düğme olarak görünür; tek dokunuşla arar.</Hint> : null}
        {p.contacts.map((c, i) => (
          <ContactRow
            key={`${c.number}-${i}`}
            contact={c}
            defaultDisplay={p.contactDisplay}
            onChange={(nc) => update((x) => ({ ...x, contacts: x.contacts.map((y, j) => (j === i ? nc : y)) }))}
            onRemove={() => update((x) => ({ ...x, contacts: x.contacts.filter((_, j) => j !== i) }))}
          />
        ))}
        <Wrap>
          <Button kind="outline" icon="contacts" title="Rehberden seç" onPress={() => pick('quick')} />
          <Button kind="outline" icon="add" title="Elle ekle" onPress={() => setManual('quick')} />
          {p.contacts.length > 1 ? <Button kind="outline" icon="apps" title="Sırala" onPress={() => setSorting(true)} /> : null}
        </Wrap>

        <SubTitle>Kişilerin dizilişi</SubTitle>
        <Chips
          options={CONTACT_LAYOUTS}
          selected={(v) => v === p.contactLayout}
          onSelect={(v) => update((x) => ({ ...x, contactLayout: v }))}
        />
        <Hint>
          {p.contactLayout === 'LIST' ? 'Kişiler alt alta, geniş düğmeler olarak görünür.' : 'Kişiler yan yana kareler olarak görünür.'}
        </Hint>

        <SubTitle>Kişi düğmesinde ne görünsün? (tüm kişiler)</SubTitle>
        <Chips
          options={CONTACT_DISPLAYS}
          selected={(v) => v === p.contactDisplay}
          onSelect={(v) =>
            // "Tümüne uygula": kişilerin ayrı seçimleri de bu seçime döner.
            update((x) => ({ ...x, contactDisplay: v, contacts: x.contacts.map((c) => ({ ...c, display: null })) }))
          }
        />
        <Hint>
          {[
            countOverrides(p) > 0
              ? `${countOverrides(p)} kişi için ayrı seçim var; buradan seçerseniz hepsine uygulanır.`
              : 'Seçim bütün kişilere uygulanır.',
            'Bir kişiyi ayrıca ayarlamak için yukarıdaki listede adına dokunun.',
            'Fotoğrafı olmayan kişinin baş harfi görünür.',
          ].join(' ')}
        </Hint>

        <ToggleRow
          icon="warning"
          title="ACİL YARDIM düğmesi"
          subtitle="Ana ekranın üstünde büyük kırmızı düğme. Basınca önce onay sorar."
          value={p.sosButtonOn}
          onChange={(on) => update((x) => ({ ...x, sosButtonOn: on }))}
        />
        {p.sosButtonOn ? (
          <>
            <SubTitle>Acil durum kişisi</SubTitle>
            {p.emergencyContact ? (
              <ItemRow
                leading={<Initial name={p.emergencyContact.name} color={colors.red} />}
                title={p.emergencyContact.name}
                subtitle={p.emergencyContact.number}
                onRemove={() => update((x) => ({ ...x, emergencyContact: null }))}
              />
            ) : (
              <Hint>Seçilmedi: ACİL YARDIM düğmesi 112'yi arar.</Hint>
            )}
            <Wrap>
              <Button kind="outline" icon="contacts" title="Rehberden seç" onPress={() => pick('emergency')} />
              <Button kind="outline" icon="edit" title="Elle gir" onPress={() => setManual('emergency')} />
            </Wrap>
          </>
        ) : null}

        <SubTitle>Ayarlar şifresi</SubTitle>
        <Hint>
          {p.settingsPin
            ? 'Şifre belirlendi. Ana ekrandan ayarlara girerken sorulur.'
            : 'Şifre yok: ana ekrandaki "Ayarlar" yazısına basılı tutan herkes bu ekranı açabilir.'}
        </Hint>
        <Wrap>
          <Button kind="outline" icon="lock" title={p.settingsPin ? 'Şifreyi değiştir' : 'Şifre belirle'} onPress={() => setPinDialog(true)} />
          {p.settingsPin ? <Button kind="text" title="Şifreyi kaldır" onPress={() => update((x) => ({ ...x, settingsPin: '' }))} /> : null}
        </Wrap>
      </ToggleRow>

      {appPicker ? (
        <AppPicker
          selected={p.apps}
          onToggle={(pkg) =>
            update((x) => ({ ...x, apps: x.apps.includes(pkg) ? x.apps.filter((a) => a !== pkg) : [...x.apps, pkg] }))
          }
          onDismiss={() => setAppPicker(false)}
        />
      ) : null}
      {sorting ? (
        <ContactSorter
          contacts={p.contacts}
          columns={CONTACT_LAYOUTS.find((l) => l.value === p.contactLayout)?.columns ?? 1}
          onDismiss={() => setSorting(false)}
          onSave={(order) => {
            setSorting(false);
            update((x) => ({ ...x, contacts: order.map((i) => x.contacts[i]) }));
          }}
        />
      ) : null}
      {manual ? (
        <ContactEntryDialog
          title={manual === 'quick' ? 'Kişi ekle' : 'Acil durum kişisi'}
          onDismiss={() => setManual(null)}
          onSave={(c) => {
            setManual(null);
            void askFor(manual).then(() => saveWithPhoto(manual, c));
          }}
        />
      ) : null}
      {placeDialog ? (
        <WeatherPlaceDialog
          onDismiss={() => setPlaceDialog(false)}
          onSelect={(place) => {
            setPlaceDialog(false);
            update((x) => ({ ...x, weatherOn: true, weatherPlace: place }));
          }}
        />
      ) : null}
      {pinDialog ? (
        <SetPinDialog
          onDismiss={() => setPinDialog(false)}
          onSave={(pin) => {
            setPinDialog(false);
            update((x) => ({ ...x, settingsPin: pin }));
          }}
        />
      ) : null}
    </Section>
  );
}

/** Kendi görünümü seçilmiş (tüm kişilerden farklı) kişi sayısı. */
const countOverrides = (p: Profile) => p.contacts.filter((c) => c.display != null && c.display !== p.contactDisplay).length;

/**
 * Hızlı arama kişisi: fotoğrafa (ya da fotoğraf düğmesine) dokununca rehberdeki fotoğraf ya da
 * galeriden bir fotoğraf seçilir;
 * adına dokununca bu kişinin ana ekranda nasıl görüneceği seçilir.
 */
function ContactRow(props: {
  contact: QuickContact;
  /** Verilirse adına dokununca bu kişinin görünümü seçilebilir (yalnızca hızlı arama kişileri). */
  defaultDisplay?: ContactDisplay;
  onChange: (c: QuickContact) => void;
  onRemove: () => void;
}) {
  const c = props.contact;
  const [choosing, setChoosing] = useState(false);
  const own = c.display != null && props.defaultDisplay != null && c.display !== props.defaultDisplay ? c.display : null;
  const choosePhoto = async () => {
    const fromContacts = await systemPhoto(c.number);
    if (!fromContacts) return pickFromGallery();
    showAlert(`${c.name} için fotoğraf`, 'Bu numaranın rehberde kayıtlı bir fotoğrafı var.', [
      { text: 'Galeriden seç', onPress: () => void pickFromGallery() },
      { text: 'Rehberdekini kullan', onPress: () => props.onChange({ ...c, photo: fromContacts }) },
    ]);
  };
  const pickFromGallery = async () => {
    try {
      const photo = await KolaySystem.pickPhoto();
      if (photo) props.onChange({ ...c, photo });
    } catch {
      ToastAndroid.show('Fotoğraf seçilemedi.', ToastAndroid.LONG);
    }
  };
  return (
    <ItemRow
      leading={
        <Pressable onPress={choosePhoto} accessibilityRole="button" accessibilityLabel={`${c.name} için fotoğraf seç`}>
          <Initial name={c.name} photo={c.photo} size={48} />
        </Pressable>
      }
      title={c.name}
      subtitle={own ? `${c.number} · ${displayLabel(own)}` : c.number}
      onPressBody={props.defaultDisplay ? () => setChoosing(true) : undefined}
      bodyLabel={`${c.name} görünümünü seç`}
      extra={
        choosing && props.defaultDisplay ? (
          <ContactDisplayDialog
            contact={c}
            defaultDisplay={props.defaultDisplay}
            onSelect={(display) => props.onChange({ ...c, display })}
            onDismiss={() => setChoosing(false)}
          />
        ) : null
      }
      action={
        c.photo ? (
          <IconButton icon="hide-image" label={`${c.name} fotoğrafını kaldır`} onPress={() => props.onChange({ ...c, photo: null })} />
        ) : (
          <IconButton icon="add-a-photo" label={`${c.name} için fotoğraf ekle`} onPress={choosePhoto} color={colors.primary} />
        )
      }
      onRemove={props.onRemove}
    />
  );
}

/** Tek kişinin görünümü: tüm kişilerle aynı ya da kendine özel. */
function ContactDisplayDialog(props: {
  contact: QuickContact;
  defaultDisplay: ContactDisplay;
  onSelect: (display: ContactDisplay | null) => void;
  onDismiss: () => void;
}) {
  const current = props.contact.display ?? null;
  const options: { value: ContactDisplay | 'ALL'; label: string }[] = [
    { value: 'ALL', label: `Tüm kişilerle aynı (${displayLabel(props.defaultDisplay)})` },
    ...CONTACT_DISPLAYS,
  ];
  return (
    <Dialog
      visible
      title={`${props.contact.name} nasıl görünsün?`}
      onDismiss={props.onDismiss}
      actions={<DialogButton title="Tamam" onPress={props.onDismiss} />}
    >
      <Chips
        options={options}
        selected={(v) => (v === 'ALL' ? current == null : v === current)}
        onSelect={(v) => props.onSelect(v === 'ALL' ? null : v)}
      />
    </Dialog>
  );
}

function IconButton(props: { icon: IconName; label: string; onPress: () => void; color?: string }) {
  return (
    <Pressable onPress={props.onPress} style={styles.remove} accessibilityRole="button" accessibilityLabel={props.label}>
      <Icon name={props.icon} color={props.color ?? colors.textMuted} />
    </Pressable>
  );
}

function ItemRow(props: {
  leading: ReactNode;
  title: string;
  subtitle?: string;
  action?: ReactNode;
  /** Ad / alt yazı alanına dokununca (ör. kişinin görünümünü seçmek). */
  onPressBody?: () => void;
  bodyLabel?: string;
  /** Satıra bağlı pencere vb. */
  extra?: ReactNode;
  onRemove: () => void;
}) {
  return (
    <View style={styles.item}>
      {props.leading}
      <Pressable
        style={styles.itemBody}
        onPress={props.onPressBody}
        disabled={!props.onPressBody}
        accessibilityRole={props.onPressBody ? 'button' : undefined}
        accessibilityLabel={props.onPressBody ? props.bodyLabel : undefined}
      >
        <Txt style={[styles.itemTitle, props.onPressBody && styles.itemTitleLink]}>{props.title}</Txt>
        {props.subtitle ? <Hint>{props.subtitle}</Hint> : null}
      </Pressable>
      {props.extra}
      <View style={styles.itemActions}>
        {props.action}
        <Pressable onPress={props.onRemove} style={styles.remove} accessibilityRole="button" accessibilityLabel={`${props.title} kaldır`}>
          <Icon name="delete" color={colors.textMuted} />
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.background },
  content: { paddingHorizontal: 16, gap: 16 },
  appTitle: { fontSize: 26, fontWeight: 'bold', color: colors.text, marginVertical: 8 },
  activation: { borderRadius: 16, padding: 20, gap: 16 },
  activationHeader: { flexDirection: 'row', alignItems: 'center', gap: 16 },
  activationTitle: { fontSize: 24, fontWeight: 'bold', color: colors.text },
  notice: { borderRadius: 16, padding: 16, gap: 8 },
  noticeTitle: { fontSize: 17, fontWeight: '600', color: colors.text },
  body: { fontSize: 15, color: colors.text, lineHeight: 21 },
  permission: { flexDirection: 'row', alignItems: 'center', gap: 16, paddingVertical: 10 },
  rowTitle: { fontSize: 17, color: colors.text, fontWeight: '500' },
  // Dar ekranda (ör. "Ekran boyutu" büyütülmüş) düğmeler alt satıra iner; ad sütunu ezilmez.
  item: { flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 12 },
  itemBody: { flex: 1, minWidth: 96 },
  itemActions: { flexDirection: 'row', alignItems: 'center', gap: 4, marginLeft: 'auto' },
  itemTitle: { fontSize: 16, color: colors.text },
  itemTitleLink: { textDecorationLine: 'underline' },
  remove: { width: 44, height: 44, alignItems: 'center', justifyContent: 'center' },
  reminderMain: { flex: 1, flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 6 },
  reminderTime: { fontSize: 26, fontWeight: 'bold', color: colors.text, minWidth: 76 },
});
