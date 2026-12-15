import { useState, useSyncExternalStore, type ReactNode } from 'react';
import { KeyboardAvoidingView, Modal, Pressable, StyleSheet, TextInput, View } from 'react-native';

import type { QuickContact } from '../profile';
import { colors } from '../theme';
import { Txt } from './Txt';

/** Ortak pencere kabuğu. */
export function Dialog(props: {
  visible: boolean;
  title: string;
  onDismiss: () => void;
  children?: ReactNode;
  actions: ReactNode;
  big?: boolean;
}) {
  return (
    <Modal visible={props.visible} transparent animationType="fade" onRequestClose={props.onDismiss}>
      <KeyboardAvoidingView behavior="padding" style={styles.backdrop}>
        <Pressable style={StyleSheet.absoluteFill} onPress={props.onDismiss} accessibilityLabel="Kapat" />
        <View style={styles.dialog}>
          <Txt style={[styles.title, props.big && { fontSize: 26 }]}>{props.title}</Txt>
          {props.children}
          <View style={styles.actions}>{props.actions}</View>
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

export function DialogButton(props: { title: string; onPress: () => void; disabled?: boolean; color?: string; big?: boolean; filled?: boolean }) {
  const color = props.color ?? colors.primary;
  return (
    <Pressable
      onPress={props.onPress}
      disabled={props.disabled}
      accessibilityRole="button"
      style={[
        styles.dialogButton,
        props.big && styles.dialogButtonBig,
        props.filled && { backgroundColor: color },
        props.big && !props.filled && { borderWidth: 1, borderColor: colors.border },
        props.disabled && { opacity: 0.4 },
      ]}
    >
      <Txt style={[styles.dialogButtonText, props.big && { fontSize: 22 }, { color: props.filled ? colors.white : color }]}>
        {props.title}
      </Txt>
    </Pressable>
  );
}

/**
 * Kontrolsüz metin alanı: yazılan metni yerel taraf tutar, JS yalnızca izler. Böylece yavaş
 * telefonlarda hızlı yazarken harfler kaybolmaz / yer değiştirmez.
 */
export function Field(props: {
  label: string;
  onChange: (v: string) => void;
  defaultValue?: string;
  keyboard?: 'default' | 'phone-pad' | 'number-pad';
  secure?: boolean;
  autoFocus?: boolean;
  maxLength?: number;
  /** Klavyedeki "ara / tamam" tuşu. */
  onSubmit?: () => void;
}) {
  return (
    <View style={{ gap: 4 }}>
      <Txt style={styles.label}>{props.label}</Txt>
      <TextInput
        onChangeText={props.onChange}
        defaultValue={props.defaultValue}
        maxLength={props.maxLength}
        keyboardType={props.keyboard ?? 'default'}
        secureTextEntry={props.secure}
        autoFocus={props.autoFocus}
        onSubmitEditing={props.onSubmit}
        returnKeyType={props.onSubmit ? 'search' : undefined}
        maxFontSizeMultiplier={1.2}
        accessibilityLabel={props.label}
        style={styles.input}
      />
    </View>
  );
}

/** Kişiyi elle (ad + numara) girmek için. */
export function ContactEntryDialog(props: { title: string; onSave: (c: QuickContact) => void; onDismiss: () => void }) {
  const [name, setName] = useState('');
  const [number, setNumber] = useState('');
  return (
    <Dialog
      visible
      title={props.title}
      onDismiss={props.onDismiss}
      actions={
        <>
          <DialogButton title="Vazgeç" onPress={props.onDismiss} />
          <DialogButton
            title="Kaydet"
            disabled={!number.trim()}
            onPress={() => props.onSave({ name: name.trim() || number.trim(), number: number.trim() })}
          />
        </>
      }
    >
      <Field label="Ad (ör. Ayşe – Kızım)" onChange={setName} autoFocus />
      <Field label="Telefon numarası" onChange={setNumber} keyboard="phone-pad" />
    </Dialog>
  );
}

const onlyDigits = (v: string) => v.replace(/\D/g, '').slice(0, 6);

/** Ayarlar şifresini belirlemek için (4–6 rakam, iki kez). */
export function SetPinDialog(props: { onSave: (pin: string) => void; onDismiss: () => void }) {
  const [pin, setPin] = useState('');
  const [repeat, setRepeat] = useState('');
  const matches = pin.length >= 4 && pin === repeat;
  return (
    <Dialog
      visible
      title="Ayarlar şifresi"
      onDismiss={props.onDismiss}
      actions={
        <>
          <DialogButton title="Vazgeç" onPress={props.onDismiss} />
          <DialogButton title="Kaydet" disabled={!matches} onPress={() => props.onSave(pin)} />
        </>
      }
    >
      <Txt style={styles.body}>Ana ekrandan bu ayarlara girmek için sorulur. 4–6 rakam girin.</Txt>
      <Field label="Şifre" onChange={(v) => setPin(onlyDigits(v))} keyboard="number-pad" maxLength={6} secure autoFocus />
      <Field label="Şifre (tekrar)" onChange={(v) => setRepeat(onlyDigits(v))} keyboard="number-pad" maxLength={6} secure />
      {repeat.length > 0 && !matches ? <Txt style={styles.error}>Şifreler aynı değil</Txt> : null}
    </Dialog>
  );
}

/** Ana ekrandan ayarlara girerken şifre sorar. */
export function PinEntryDialog(props: { expected: string; onSuccess: () => void; onDismiss: () => void }) {
  const [pin, setPin] = useState('');
  const [wrong, setWrong] = useState(false);
  return (
    <Dialog
      visible
      big
      title="Şifre"
      onDismiss={props.onDismiss}
      actions={
        <>
          <DialogButton title="Vazgeç" onPress={props.onDismiss} />
          <DialogButton title="Gir" onPress={() => (pin === props.expected ? props.onSuccess() : setWrong(true))} />
        </>
      }
    >
      <Field
        label="Ayarlar şifresi"
        onChange={(v) => {
          setPin(onlyDigits(v));
          setWrong(false);
        }}
        keyboard="number-pad"
        maxLength={6}
        secure
        autoFocus
      />
      {wrong ? <Txt style={styles.error}>Şifre yanlış</Txt> : null}
    </Dialog>
  );
}

// ---------------------------------------------------------------------------------------------
// Uyarı penceresi (Alert.alert yerine)
// ---------------------------------------------------------------------------------------------

export type AlertButton = { text: string; onPress?: () => void; cancel?: boolean };
type AlertRequest = { title: string; message?: string; buttons: AlertButton[] };

/**
 * Alert.alert, düğme yazılarını telefonun diline göre büyük harfe çevirir (İngilizce telefonda
 * "İZIN" gibi) ve uygulamanın yazı sınırını bilmez. Bunun yerine kendi penceremizi gösteririz.
 * Aynı anda birden fazla istek gelirse sırayla gösterilir.
 */
const alertQueue: AlertRequest[] = [];
const alertListeners = new Set<() => void>();
const notifyAlerts = () => alertListeners.forEach((l) => l());

export function showAlert(title: string, message?: string, buttons: AlertButton[] = [{ text: 'Tamam' }]) {
  alertQueue.push({ title, message, buttons });
  notifyAlerts();
}

function closeAlert() {
  alertQueue.shift();
  notifyAlerts();
}

export function AlertHost() {
  const current = useSyncExternalStore(
    (l) => {
      alertListeners.add(l);
      return () => {
        alertListeners.delete(l);
      };
    },
    () => alertQueue[0],
  );
  if (!current) return null;
  const press = (b?: AlertButton) => {
    closeAlert();
    b?.onPress?.();
  };
  return (
    <Dialog
      visible
      title={current.title}
      onDismiss={() => press(current.buttons.find((b) => b.cancel))}
      actions={current.buttons.map((b) => (
        <DialogButton key={b.text} title={b.text} onPress={() => press(b)} />
      ))}
    >
      {current.message ? <Txt style={styles.body}>{current.message}</Txt> : null}
    </Dialog>
  );
}

const styles = StyleSheet.create({
  backdrop: { flex: 1, backgroundColor: 'rgba(0,0,0,0.45)', justifyContent: 'center', padding: 24 },
  dialog: { backgroundColor: '#ECE6F0', borderRadius: 28, padding: 24, gap: 14 },
  title: { fontSize: 22, color: colors.text, fontWeight: '500' },
  body: { fontSize: 15, color: colors.textMuted, lineHeight: 21 },
  actions: { flexDirection: 'row', justifyContent: 'flex-end', flexWrap: 'wrap', gap: 8, marginTop: 4 },
  dialogButton: { paddingHorizontal: 14, paddingVertical: 10, borderRadius: 20, minHeight: 44, justifyContent: 'center' },
  dialogButtonBig: { minHeight: 64, paddingHorizontal: 22, borderRadius: 32 },
  dialogButtonText: { fontSize: 16, fontWeight: '600' },
  label: { fontSize: 14, color: colors.primary },
  input: {
    borderWidth: 1,
    borderColor: colors.textMuted,
    borderRadius: 6,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 17,
    color: colors.text,
  },
  error: { color: colors.red, fontSize: 15 },
});
