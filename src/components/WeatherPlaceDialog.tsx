import { useState } from 'react';
import { ActivityIndicator, Pressable, ScrollView, StyleSheet, View } from 'react-native';

import type { WeatherPlace } from '../profile';
import { colors } from '../theme';
import { searchPlaces } from '../weather';
import { Dialog, DialogButton, Field } from './Dialogs';
import { Txt } from './Txt';
import { Icon } from './ui';

/** Hava durumu için yer seçimi: il / ilçe / köy adıyla arama. */
export function WeatherPlaceDialog(props: { onSelect: (p: WeatherPlace) => void; onDismiss: () => void }) {
  const [query, setQuery] = useState('');
  const [busy, setBusy] = useState(false);
  const [results, setResults] = useState<WeatherPlace[] | null>(null);
  const [error, setError] = useState(false);

  const search = async () => {
    if (query.trim().length < 2 || busy) return;
    setBusy(true);
    setError(false);
    try {
      setResults(await searchPlaces(query));
    } catch {
      setResults(null);
      setError(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Dialog
      visible
      title="Hava durumu: yer seçin"
      onDismiss={props.onDismiss}
      actions={
        <>
          <DialogButton title="Vazgeç" onPress={props.onDismiss} />
          <DialogButton title="Ara" onPress={search} disabled={query.trim().length < 2 || busy} />
        </>
      }
    >
      <Field label="İl, ilçe ya da köy adı" onChange={setQuery} onSubmit={search} autoFocus maxLength={60} />
      <Txt style={styles.message}>Aynı adlı çok yer varsa ilini de yazın: “Kadıköy İstanbul”.</Txt>
      {busy ? <ActivityIndicator color={colors.primary} style={{ marginVertical: 8 }} /> : null}
      {error ? <Txt style={styles.message}>Aranamadı. İnternet bağlantısını kontrol edip tekrar deneyin.</Txt> : null}
      {results && results.length === 0 ? <Txt style={styles.message}>Bulunamadı. Adı farklı yazmayı deneyin.</Txt> : null}
      {results && results.length > 0 ? (
        <ScrollView style={styles.list} keyboardShouldPersistTaps="handled">
          {results.map((p) => (
            <Pressable
              key={`${p.lat},${p.lon}`}
              onPress={() => props.onSelect(p)}
              style={({ pressed }) => [styles.row, pressed && { backgroundColor: colors.card }]}
              accessibilityRole="button"
              accessibilityLabel={p.detail ? `${p.name}, ${p.detail}` : p.name}
            >
              <Icon name="place" color={colors.primary} />
              <View style={{ flex: 1 }}>
                <Txt style={styles.name}>{p.name}</Txt>
                {p.detail ? <Txt style={styles.detail}>{p.detail}</Txt> : null}
              </View>
            </Pressable>
          ))}
        </ScrollView>
      ) : null}
    </Dialog>
  );
}

const styles = StyleSheet.create({
  list: { maxHeight: 320 },
  row: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 10, paddingHorizontal: 4, borderRadius: 12 },
  name: { fontSize: 18, color: colors.text },
  detail: { fontSize: 14, color: colors.textMuted },
  message: { fontSize: 15, color: colors.textMuted },
});
