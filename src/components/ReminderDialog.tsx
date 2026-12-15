import { useState } from 'react';
import { Pressable, ScrollView, StyleSheet, View } from 'react-native';

import { REMINDER_SUGGESTIONS, WEEK_DAYS, twoDigits, type Reminder } from '../profile';
import { colors } from '../theme';
import { Dialog, DialogButton, Field } from './Dialogs';
import { Txt } from './Txt';
import { Chips, Icon } from './ui';

/** Hatırlatıcı ekleme / düzenleme: ne hatırlatılacak, saat ve günler. */
export function ReminderDialog(props: {
  initial: Reminder;
  isNew: boolean;
  onSave: (r: Reminder) => void;
  onTest: (label: string) => void;
  onDismiss: () => void;
}) {
  const { initial } = props;
  const [label, setLabel] = useState(initial.label);
  // Önerilerden biri seçilince kontrolsüz metin alanını yeni değerle yeniden oluşturmak için.
  const [fieldKey, setFieldKey] = useState(0);
  const [hour, setHour] = useState(initial.hour);
  const [minute, setMinute] = useState(initial.minute);
  const [days, setDays] = useState(initial.days);

  const name = label.trim() || 'Hatırlatma';
  const toggleDay = (d: number) =>
    setDays((cur) => {
      const next = cur.includes(d) ? cur.filter((x) => x !== d) : [...cur, d].sort((a, b) => a - b);
      return next.length === 7 ? [] : next; // yedisi de seçiliyse "Her gün"
    });

  return (
    <Dialog
      visible
      title={props.isNew ? 'Yeni hatırlatıcı' : 'Hatırlatıcıyı düzenle'}
      onDismiss={props.onDismiss}
      actions={
        <>
          <DialogButton title="Dene" onPress={() => props.onTest(name)} />
          <DialogButton title="Vazgeç" onPress={props.onDismiss} />
          <DialogButton title="Kaydet" onPress={() => props.onSave({ ...initial, label: name, hour, minute, days })} />
        </>
      }
    >
      <ScrollView style={{ maxHeight: 440 }} contentContainerStyle={{ gap: 12 }} keyboardShouldPersistTaps="handled">
        <Field key={fieldKey} label="Ne hatırlatılsın?" defaultValue={label} onChange={setLabel} maxLength={60} />
        <Chips
          options={REMINDER_SUGGESTIONS.map((s) => ({ value: s, label: s }))}
          selected={(v) => v === label}
          onSelect={(v) => {
            setLabel(v);
            setFieldKey((k) => k + 1);
          }}
        />

        <Txt style={styles.label}>Saat</Txt>
        <View style={styles.time}>
          <Stepper label="Saat" value={hour} onUp={() => setHour((h) => (h + 1) % 24)} onDown={() => setHour((h) => (h + 23) % 24)} />
          <Txt style={styles.colon}>:</Txt>
          <Stepper
            label="Dakika"
            value={minute}
            onUp={() => setMinute((m) => (m + 5) % 60)}
            onDown={() => setMinute((m) => (m + 55) % 60)}
          />
        </View>

        <Txt style={styles.label}>Günler</Txt>
        <Chips
          options={[{ value: 0, label: 'Her gün' }, ...WEEK_DAYS]}
          selected={(v) => (v === 0 ? days.length === 0 : days.includes(v))}
          onSelect={(v) => (v === 0 ? setDays([]) : toggleDay(v))}
        />
      </ScrollView>
    </Dialog>
  );
}

/** Büyük, dokunması kolay sayı seçici: üstte artır, altta azalt. */
function Stepper(props: { label: string; value: number; onUp: () => void; onDown: () => void }) {
  return (
    <View style={styles.stepper}>
      <Pressable style={styles.stepBtn} onPress={props.onUp} accessibilityRole="button" accessibilityLabel={`${props.label} artır`}>
        <Icon name="keyboard-arrow-up" size={32} />
      </Pressable>
      <Txt style={styles.value} accessibilityLabel={`${props.label} ${props.value}`}>
        {twoDigits(props.value)}
      </Txt>
      <Pressable style={styles.stepBtn} onPress={props.onDown} accessibilityRole="button" accessibilityLabel={`${props.label} azalt`}>
        <Icon name="keyboard-arrow-down" size={32} />
      </Pressable>
    </View>
  );
}

const styles = StyleSheet.create({
  label: { fontSize: 15, fontWeight: '600', color: colors.primary },
  time: { flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 12 },
  colon: { fontSize: 40, fontWeight: 'bold', color: colors.text },
  stepper: { alignItems: 'center', gap: 4 },
  stepBtn: {
    width: 64,
    height: 48,
    borderRadius: 24,
    borderWidth: 1,
    borderColor: colors.border,
    alignItems: 'center',
    justifyContent: 'center',
  },
  value: { fontSize: 44, fontWeight: 'bold', color: colors.text, minWidth: 72, textAlign: 'center' },
});
